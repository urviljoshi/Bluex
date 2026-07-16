package com.bluex.ui.components

import com.bluex.data.model.PlaybackState

internal fun playbackTransportEnabled(playback: PlaybackState): Boolean {
    val current = playback.current ?: return false
    return playback.queue.getOrNull(playback.index)?.id == current.id
}
