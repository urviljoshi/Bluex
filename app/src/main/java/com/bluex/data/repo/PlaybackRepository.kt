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
    startBackgroundJobs: Boolean,
) {
    val playbackState: StateFlow<PlaybackState> = playerController.playbackState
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
        startBackgroundJobs = false,
    )

    private data class PlaybackStartEvent(
        val trackId: String?,
        val isPlaying: Boolean,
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
        playerController.play(tracks, startIndex)
        persistCurrentQueue()
        tracks.getOrNull(startIndex.coerceIn(0, tracks.lastIndex))
            ?.id
            ?.toLongOrNull()
            ?.let { recordPlaybackStart(it) }
    }

    suspend fun restoreSavedQueue() {
        if (playerController.playbackState.value.queue.isNotEmpty()) return
        val tracks = savedQueueDao.queueTracks().map { it.toDomain() }
        val state = savedQueueDao.queueState()
        if (tracks.isNotEmpty()) {
            playerController.restoreQueue(
                tracks = tracks,
                startIndex = state?.currentIndex ?: 0,
                positionMs = state?.positionMs ?: 0,
                shuffle = state?.shuffle ?: false,
                repeat = state?.repeat?.toRepeatMode() ?: RepeatMode.OFF,
            )
        }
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
        playerController.seekTo(ms)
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
        playerController.playNext(track)
        persistCurrentQueue()
    }

    suspend fun addToQueue(track: Track) {
        playerController.addToQueue(track)
        persistCurrentQueue()
    }

    suspend fun removeQueueItem(index: Int) {
        playerController.removeQueueItem(index)
        if (playerController.playbackState.value.queue.isEmpty()) {
            savedQueueDao.clearQueue()
        } else {
            persistCurrentQueue()
        }
    }

    suspend fun moveQueueItem(index: Int, delta: Int) {
        playerController.moveQueueItem(index, delta)
        persistCurrentQueue()
    }

    private suspend fun persistCurrentQueue() {
        val state = playerController.playbackState.value
        if (state.queue.isNotEmpty()) {
            saveQueue(state)
        }
    }

    private fun persistSoon() {
        scope.launch {
            delay(250)
            persistCurrentQueue()
        }
    }

    private suspend fun saveQueue(state: PlaybackState) {
        val tracks = state.queue
        if (tracks.isEmpty()) return
        val boundedIndex = state.index.coerceIn(0, tracks.lastIndex)
        val savedStateKey = buildString {
            append(tracks.joinToString(",") { it.id })
            append('|')
            append(boundedIndex)
            append('|')
            append(state.positionMs / 1_000)
            append('|')
            append(state.shuffle)
            append('|')
            append(state.repeat.name)
        }
        if (savedStateKey == lastSavedStateKey) return
        lastSavedStateKey = savedStateKey
        val items = tracks.mapIndexedNotNull { index, track ->
            val trackId = track.id.toLongOrNull() ?: return@mapIndexedNotNull null
            SavedQueueItemEntity(position = index, trackId = trackId)
        }
        savedQueueDao.saveQueue(
            items = items,
            state = SavedQueueStateEntity(
                currentIndex = boundedIndex,
                positionMs = state.positionMs.coerceAtLeast(0L),
                shuffle = state.shuffle,
                repeat = state.repeat.name,
                updatedAt = System.currentTimeMillis(),
            ),
        )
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
}
