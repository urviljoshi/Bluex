package com.bluex.player

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.bluex.data.model.PlaybackState
import com.bluex.data.model.RepeatMode
import com.bluex.data.model.Track
import com.bluex.data.source.LocalSource
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

@Singleton
class PlayerController @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val localSource: LocalSource,
) : PlaybackController {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val controllerMutex = Mutex()
    private val _playbackState = MutableStateFlow(PlaybackState())
    private var controller: MediaController? = null
    private var observedController: MediaController? = null
    private var queue: List<Track> = emptyList()
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    private var cachedOrderTimeline: Timeline? = null
    private var cachedOrderShuffle = false
    private var cachedPlayOrder: List<Int> = emptyList()
    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            publishState(player)
        }

        override fun onPlayerError(error: PlaybackException) {
            controller?.let(::skipMissingOrBadItem)
        }
    }

    override val playbackState: StateFlow<PlaybackState> = _playbackState
    override val messages: SharedFlow<String> = _messages

    init {
        scope.launch {
            connectedController()
            while (true) {
                controller?.let(::publishState)
                delay(500)
            }
        }
    }

    override suspend fun play(tracks: List<Track>, startIndex: Int) {
        if (tracks.isEmpty()) return
        val mediaController = connectedController()
        queue = tracks
        val boundedIndex = startIndex.coerceIn(0, tracks.lastIndex)
        val mediaItems = tracks.map(localSource::mediaItem)
        withContext(Dispatchers.Main.immediate) {
            mediaController.setMediaItems(mediaItems, boundedIndex, 0L)
            mediaController.prepare()
            mediaController.play()
            publishState(mediaController)
        }
    }

    override suspend fun restoreQueue(
        tracks: List<Track>,
        startIndex: Int,
        positionMs: Long,
        shuffle: Boolean,
        repeat: RepeatMode,
    ) {
        if (tracks.isEmpty() || queue.isNotEmpty()) return
        val mediaController = connectedController()
        queue = tracks
        val boundedIndex = startIndex.coerceIn(0, tracks.lastIndex)
        val mediaItems = tracks.map(localSource::mediaItem)
        withContext(Dispatchers.Main.immediate) {
            mediaController.setMediaItems(mediaItems, boundedIndex, boundedSeekPositionMs(positionMs))
            mediaController.shuffleModeEnabled = shuffle
            mediaController.repeatMode = repeat.toPlayerRepeatMode()
            mediaController.prepare()
            publishState(mediaController)
        }
    }

    override fun playPause() {
        val mediaController = controller ?: return
        if (mediaController.isPlaying) mediaController.pause() else mediaController.play()
        publishState(mediaController)
    }

    override fun next() {
        controller?.let {
            it.seekToNextMediaItem()
            publishState(it)
        }
    }

    override fun previous() {
        controller?.let {
            // Restarts the current track when past the first few seconds, like every other player.
            it.seekToPrevious()
            publishState(it)
        }
    }

    override fun seekTo(ms: Long) {
        controller?.let {
            it.seekTo(boundedSeekPositionMs(ms))
            publishState(it)
        }
    }

    override fun toggleShuffle() {
        controller?.let {
            it.shuffleModeEnabled = !it.shuffleModeEnabled
            publishState(it)
        }
    }

    override fun cycleRepeat() {
        controller?.let {
            it.repeatMode = when (it.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
            publishState(it)
        }
    }

    override suspend fun playNext(track: Track) {
        val mediaController = connectedController()
        val mediaItem = localSource.mediaItem(track)
        withContext(Dispatchers.Main.immediate) {
            if (queue.isEmpty()) {
                queue = listOf(track)
                mediaController.setMediaItem(mediaItem)
                mediaController.prepare()
                mediaController.play()
            } else {
                val insertionIndex = playNextInsertionIndex(queue.size, mediaController.currentMediaItemIndex)
                queue = queue.toMutableList().also { it.add(insertionIndex, track) }
                mediaController.addMediaItem(insertionIndex, mediaItem)
            }
            publishState(mediaController)
        }
    }

    override suspend fun addToQueue(track: Track) {
        val mediaController = connectedController()
        val mediaItem = localSource.mediaItem(track)
        withContext(Dispatchers.Main.immediate) {
            if (queue.isEmpty()) {
                queue = listOf(track)
                mediaController.setMediaItem(mediaItem)
                mediaController.prepare()
            } else {
                queue = queue + track
                mediaController.addMediaItem(mediaItem)
            }
            publishState(mediaController)
        }
    }

    override fun skipToQueueIndex(index: Int) {
        val mediaController = controller ?: return
        if (index !in queue.indices) return
        mediaController.seekToDefaultPosition(index)
        mediaController.play()
        publishState(mediaController)
    }

    override fun removeQueueItem(index: Int) {
        val mediaController = controller ?: return
        if (index !in queue.indices) return
        queue = queue.toMutableList().also { it.removeAt(index) }
        mediaController.removeMediaItem(index)
        publishState(mediaController)
    }

    override fun moveQueueItem(index: Int, delta: Int) {
        val mediaController = controller ?: return
        val targetIndex = moveQueueTargetIndex(queue.size, index, delta) ?: return
        queue = queue.toMutableList().also { list ->
            val item = list.removeAt(index)
            list.add(targetIndex, item)
        }
        mediaController.moveMediaItem(index, targetIndex)
        publishState(mediaController)
    }

    private fun skipMissingOrBadItem(player: Player) {
        _messages.tryEmit("Skipped a track that couldn't be played")
        val failedIndex = currentQueueIndex(queue.size, player.currentMediaItemIndex)
        val canAdvance = failedIndex
            ?.let { failedQueueItemHasNext(queue.size, it) }
            ?: player.hasNextMediaItem()
        if (failedIndex != null) {
            queue = queueAfterRemovingIndex(queue, failedIndex) ?: queue
            player.removeMediaItem(failedIndex)
        } else if (player.hasNextMediaItem()) {
            player.seekToNextMediaItem()
        }
        if (canAdvance && queue.isNotEmpty()) {
            player.prepare()
            player.play()
        } else {
            player.pause()
        }
        publishState(player)
    }

    private suspend fun connectController(): MediaController {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        return suspendCancellableCoroutine { continuation ->
            future.addListener(
                {
                    runCatching { future.get() }
                        .onSuccess { continuation.resume(it) }
                        .onFailure { continuation.resumeWithException(it) }
                },
                ContextCompat.getMainExecutor(context),
            )
            continuation.invokeOnCancellation { future.cancel(true) }
        }
    }

    private suspend fun connectedController(): MediaController {
        controller?.let { return it }
        return controllerMutex.withLock {
            controller ?: connectController().also { mediaController ->
                controller = mediaController
                observeController(mediaController)
                publishState(mediaController)
            }
        }
    }

    private fun observeController(mediaController: MediaController) {
        if (observedController === mediaController) return
        observedController?.removeListener(playerListener)
        mediaController.addListener(playerListener)
        observedController = mediaController
    }

    private fun publishState(player: Player) {
        val index = currentQueueIndex(queue.size, player.currentMediaItemIndex)
        _playbackState.value = PlaybackState(
            current = index?.let(queue::getOrNull),
            isPlaying = player.isPlaying,
            positionMs = player.currentPosition.coerceAtLeast(0L),
            durationMs = player.duration.takeIf { it > 0 } ?: 0L,
            queue = queue,
            index = index ?: 0,
            shuffle = player.shuffleModeEnabled,
            repeat = when (player.repeatMode) {
                Player.REPEAT_MODE_ALL -> RepeatMode.ALL
                Player.REPEAT_MODE_ONE -> RepeatMode.ONE
                else -> RepeatMode.OFF
            },
            playOrder = playOrder(player),
        )
    }

    /** Play order from the player's timeline; cached because it only changes with the timeline or shuffle. */
    private fun playOrder(player: Player): List<Int> {
        val timeline = player.currentTimeline
        val shuffle = player.shuffleModeEnabled
        if (timeline === cachedOrderTimeline && shuffle == cachedOrderShuffle) return cachedPlayOrder
        cachedOrderTimeline = timeline
        cachedOrderShuffle = shuffle
        cachedPlayOrder = if (!shuffle || timeline.isEmpty) emptyList() else timelinePlayOrder(timeline)
        return cachedPlayOrder
    }

    private fun RepeatMode.toPlayerRepeatMode(): Int {
        return when (this) {
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
        }
    }
}

private fun timelinePlayOrder(timeline: Timeline): List<Int> {
    val order = ArrayList<Int>(timeline.windowCount)
    var index = timeline.getFirstWindowIndex(true)
    while (index != C.INDEX_UNSET && order.size < timeline.windowCount) {
        order += index
        index = timeline.getNextWindowIndex(index, Player.REPEAT_MODE_OFF, true)
    }
    return order
}

internal fun moveQueueTargetIndex(queueSize: Int, index: Int, delta: Int): Int? {
    if (queueSize <= 0 || index !in 0 until queueSize) return null
    val targetIndex = (index.toLong() + delta.toLong())
        .coerceIn(0L, (queueSize - 1).toLong())
        .toInt()
    return targetIndex.takeIf { it != index }
}

internal fun currentQueueIndex(queueSize: Int, playerIndex: Int): Int? {
    return playerIndex.takeIf { queueSize > 0 && it in 0 until queueSize }
}

internal fun playNextInsertionIndex(queueSize: Int, playerIndex: Int): Int {
    if (queueSize <= 0) return 0
    return currentQueueIndex(queueSize, playerIndex)?.plus(1) ?: queueSize
}

internal fun <T> queueAfterRemovingIndex(queue: List<T>, index: Int): List<T>? {
    if (index !in queue.indices) return null
    return queue.toMutableList().also { it.removeAt(index) }
}

internal fun failedQueueItemHasNext(queueSize: Int, failedIndex: Int): Boolean {
    return queueSize > 0 && failedIndex in 0 until queueSize - 1
}

internal fun boundedSeekPositionMs(positionMs: Long): Long {
    return positionMs.coerceAtLeast(0L)
}
