package com.bluex.player

import com.bluex.data.model.PlaybackState
import com.bluex.data.model.RepeatMode
import com.bluex.data.model.Track
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow

interface PlaybackController {
    val playbackState: StateFlow<PlaybackState>

    /** One-off user-facing messages, such as a skipped unplayable file. */
    val messages: Flow<String> get() = emptyFlow()

    suspend fun play(tracks: List<Track>, startIndex: Int = 0)
    suspend fun restoreQueue(
        tracks: List<Track>,
        startIndex: Int = 0,
        positionMs: Long = 0,
        shuffle: Boolean = false,
        repeat: RepeatMode = RepeatMode.OFF,
    )

    fun playPause()
    fun next()
    fun previous()
    fun seekTo(ms: Long)
    fun toggleShuffle()
    fun cycleRepeat()
    suspend fun playNext(track: Track)
    suspend fun addToQueue(track: Track)
    /** Jumps to a queue entry without rebuilding the queue, so the shuffle order is kept. */
    fun skipToQueueIndex(index: Int)
    fun removeQueueItem(index: Int)
    fun moveQueueItem(index: Int, delta: Int)
}
