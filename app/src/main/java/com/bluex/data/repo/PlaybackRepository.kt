package com.bluex.data.repo

import com.bluex.data.model.PlaybackState
import com.bluex.data.model.RepeatMode
import com.bluex.data.model.Track
import com.bluex.data.db.HistoryDao
import com.bluex.data.db.PlayHistoryEntity
import com.bluex.data.db.SavedQueueDao
import com.bluex.data.db.SavedQueueItemEntity
import com.bluex.data.db.SavedQueueStateEntity
import com.bluex.data.db.toDomain
import com.bluex.player.PlaybackController
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@Singleton
class PlaybackRepository private constructor(
    private val playerController: PlaybackController,
    private val savedQueueDao: SavedQueueDao,
    private val historyDao: HistoryDao,
    private val scope: CoroutineScope,
    private val persistDelayMs: Long,
    startBackgroundJobs: Boolean,
) {
    val playbackState: StateFlow<PlaybackState> = playerController.playbackState
    val messages: Flow<String> = playerController.messages
    private var lastSavedTrackIds: List<Long>? = null
    private var lastSavedStateKey: String? = null
    private var lastRecordedTrackId: Long? = null
    private var lastRecordedAtMs: Long = 0

    @Inject
    constructor(
        playerController: PlaybackController,
        savedQueueDao: SavedQueueDao,
        historyDao: HistoryDao,
    ) : this(
        playerController = playerController,
        savedQueueDao = savedQueueDao,
        historyDao = historyDao,
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
        persistDelayMs = 250,
        startBackgroundJobs = true,
    )

    internal constructor(
        playerController: PlaybackController,
        savedQueueDao: SavedQueueDao,
        historyDao: HistoryDao,
        scope: CoroutineScope,
    ) : this(
        playerController = playerController,
        savedQueueDao = savedQueueDao,
        historyDao = historyDao,
        scope = scope,
        persistDelayMs = 0,
        startBackgroundJobs = false,
    )

    private data class PlaybackStartEvent(
        val trackId: String?,
        val isPlaying: Boolean,
    )

    private data class QueueEditKey(
        val trackIds: List<String>,
        val index: Int,
        val currentId: String?,
    )

    init {
        if (startBackgroundJobs) {
            scope.launch {
                while (true) {
                    persistCurrentQueue()
                    delay(5_000)
                }
            }
            scope.launch {
                playbackState
                    .map { PlaybackStartEvent(it.current?.id, it.isPlaying) }
                    .distinctUntilChanged()
                    .collect { event ->
                        if (!event.isPlaying) return@collect
                        val id = event.trackId?.toLongOrNull() ?: return@collect
                        recordPlaybackStart(id)
                    }
            }
        }
    }

    suspend fun play(tracks: List<Track>, startIndex: Int = 0) {
        if (tracks.isEmpty()) return
        val boundedIndex = playbackStartIndex(tracks.size, startIndex) ?: return
        playerController.play(tracks, boundedIndex)
        persistCurrentQueue()
        tracks.getOrNull(boundedIndex)
            ?.id
            ?.toLongOrNull()
            ?.let { recordPlaybackStart(it) }
    }

    suspend fun restoreSavedQueue() {
        if (playerController.playbackState.value.queue.isNotEmpty()) return
        val tracks = savedQueueDao.queueTracks().map { it.toDomain() }
        val state = savedQueueDao.queueState()
        if (tracks.isEmpty()) {
            if (state != null) {
                savedQueueDao.clearQueue()
                forgetSavedQueue()
            }
            return
        }
        val restoredIndex = restoredQueueStartIndex(tracks.size, state?.currentIndex ?: 0)
        playerController.restoreQueue(
            tracks = tracks,
            startIndex = restoredIndex,
            positionMs = restoredQueuePositionMs(state?.positionMs ?: 0),
            shuffle = state?.shuffle ?: false,
            repeat = state?.repeat?.toRepeatMode() ?: RepeatMode.OFF,
        )
    }

    fun playPause() {
        playerController.playPause()
        persistSoon()
    }

    suspend fun next() {
        playerController.next()
        persistCurrentQueue()
    }

    suspend fun previous() {
        playerController.previous()
        persistCurrentQueue()
    }
    fun seekTo(ms: Long) {
        playerController.seekTo(restoredQueuePositionMs(ms))
        persistSoon()
    }

    fun toggleShuffle() {
        playerController.toggleShuffle()
        persistSoon()
    }

    fun cycleRepeat() {
        playerController.cycleRepeat()
        persistSoon()
    }

    suspend fun playNext(track: Track) {
        val before = playerController.playbackState.value.queueEditKey()
        playerController.playNext(track)
        persistCurrentQueueIfQueueChanged(before)
    }

    suspend fun addToQueue(track: Track) {
        val before = playerController.playbackState.value.queueEditKey()
        playerController.addToQueue(track)
        persistCurrentQueueIfQueueChanged(before)
    }

    fun skipToQueueIndex(index: Int) {
        playerController.skipToQueueIndex(index)
        persistSoon()
    }

    suspend fun removeQueueItem(index: Int) {
        val before = playerController.playbackState.value.queueEditKey()
        playerController.removeQueueItem(index)
        val state = playerController.playbackState.value
        if (state.queueEditKey() == before) return
        if (state.queue.isEmpty()) {
            savedQueueDao.clearQueue()
            forgetSavedQueue()
        } else {
            persistCurrentQueue()
        }
    }

    suspend fun moveQueueItem(index: Int, delta: Int) {
        val before = playerController.playbackState.value.queueEditKey()
        playerController.moveQueueItem(index, delta)
        persistCurrentQueueIfQueueChanged(before)
    }

    private suspend fun persistCurrentQueue() {
        val state = playerController.playbackState.value
        if (state.queue.isNotEmpty()) {
            saveQueue(state)
        }
    }

    private suspend fun persistCurrentQueueIfQueueChanged(before: QueueEditKey) {
        if (playerController.playbackState.value.queueEditKey() == before) return
        persistCurrentQueue()
    }

    private fun persistSoon() {
        scope.launch {
            delay(persistDelayMs)
            persistCurrentQueue()
        }
    }

    private fun forgetSavedQueue() {
        lastSavedTrackIds = null
        lastSavedStateKey = null
    }

    /**
     * Persists the queue. The item rows are rewritten only when the queue itself changed;
     * position, index and modes go to the single state row. Saving position every few seconds
     * used to rewrite every queue row, which is thousands of writes for a library-wide queue.
     */
    private suspend fun saveQueue(state: PlaybackState) {
        val tracks = state.queue
        if (tracks.isEmpty()) return
        val trackIds = tracks.map { track ->
            track.id.toLongOrNull() ?: run {
                savedQueueDao.clearQueue()
                forgetSavedQueue()
                return
            }
        }
        val boundedIndex = state.index.coerceIn(0, tracks.lastIndex)
        val boundedPositionMs = restoredQueuePositionMs(state.positionMs)
        val savedStateKey = "$boundedIndex|${boundedPositionMs / 1_000}|${state.shuffle}|${state.repeat.name}"
        val queueChanged = trackIds != lastSavedTrackIds
        if (!queueChanged && savedStateKey == lastSavedStateKey) return
        val stateEntity = SavedQueueStateEntity(
            currentIndex = boundedIndex,
            positionMs = boundedPositionMs,
            shuffle = state.shuffle,
            repeat = state.repeat.name,
            updatedAt = System.currentTimeMillis(),
        )
        if (queueChanged) {
            savedQueueDao.saveQueue(
                items = trackIds.mapIndexed { index, id -> SavedQueueItemEntity(position = index, trackId = id) },
                state = stateEntity,
            )
            lastSavedTrackIds = trackIds
        } else {
            savedQueueDao.saveState(stateEntity)
        }
        lastSavedStateKey = savedStateKey
    }

    private suspend fun recordPlaybackStart(trackId: Long) {
        val now = System.currentTimeMillis()
        if (lastRecordedTrackId == trackId && now - lastRecordedAtMs < 5_000) return
        lastRecordedTrackId = trackId
        lastRecordedAtMs = now
        historyDao.insert(
            PlayHistoryEntity(
                trackId = trackId,
                playedAt = now,
            ),
        )
    }

    private fun String.toRepeatMode(): RepeatMode {
        return runCatching { RepeatMode.valueOf(this) }.getOrDefault(RepeatMode.OFF)
    }

    private fun PlaybackState.queueEditKey(): QueueEditKey {
        return QueueEditKey(
            trackIds = queue.map { it.id },
            index = index,
            currentId = current?.id,
        )
    }
}

internal fun restoredQueueStartIndex(queueSize: Int, savedIndex: Int): Int {
    return if (queueSize <= 0) 0 else savedIndex.coerceIn(0, queueSize - 1)
}

internal fun restoredQueuePositionMs(savedPositionMs: Long): Long {
    return savedPositionMs.coerceAtLeast(0L)
}

internal fun playbackStartIndex(queueSize: Int, requestedIndex: Int): Int? {
    return if (queueSize <= 0) null else requestedIndex.coerceIn(0, queueSize - 1)
}
