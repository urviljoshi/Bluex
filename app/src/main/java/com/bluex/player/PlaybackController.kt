package com.bluex.player

import com.bluex.data.model.PlaybackState
import com.bluex.data.model.RepeatMode
import com.bluex.data.model.Track
import kotlinx.coroutines.flow.StateFlow

interface PlaybackController {
    val playbackState: StateFlow<PlaybackState>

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
    fun removeQueueItem(index: Int)
    fun moveQueueItem(index: Int, delta: Int)
}
