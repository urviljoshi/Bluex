package com.bluex.data.model

enum class RepeatMode {
    OFF,
    ALL,
    ONE,
}

data class PlaybackState(
    val current: Track? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val queue: List<Track> = emptyList(),
    val index: Int = 0,
    val shuffle: Boolean = false,
    val repeat: RepeatMode = RepeatMode.OFF,
    /**
     * Queue indices in the order they will actually play. Differs from `queue` order while
     * shuffle is on. Empty means natural order.
     */
    val playOrder: List<Int> = emptyList(),
)

/** Queue indices in play order, falling back to natural order when no valid shuffle order is known. */
fun PlaybackState.queueIndicesInPlayOrder(): List<Int> {
    return if (playOrder.size == queue.size && playOrder.toSet().size == queue.size) playOrder else queue.indices.toList()
}

fun playbackProgressFraction(positionMs: Long, durationMs: Long): Float {
    return if (durationMs <= 0L) 0f else (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
}
