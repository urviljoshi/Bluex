package com.bluex.ui.screens

import com.bluex.data.model.CoverColor
import com.bluex.data.model.PlaybackState
import com.bluex.data.model.RepeatMode
import com.bluex.data.model.Track
import com.bluex.data.model.playbackProgressFraction
import com.bluex.ui.components.playbackTransportEnabled
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NowPlayingScreenTest {
    @Test
    fun repeatContentDescriptionNamesEveryRepeatMode() {
        assertEquals("Repeat off", repeatContentDescription(RepeatMode.OFF))
        assertEquals("Repeat all", repeatContentDescription(RepeatMode.ALL))
        assertEquals("Repeat one", repeatContentDescription(RepeatMode.ONE))
    }

    @Test
    fun shuffleContentDescriptionIncludesState() {
        assertEquals("Shuffle off", shuffleContentDescription(enabled = false))
        assertEquals("Shuffle on", shuffleContentDescription(enabled = true))
    }

    @Test
    fun playbackProgressFractionBoundsPosition() {
        assertEquals(0f, playbackProgressFraction(positionMs = -1_000, durationMs = 10_000))
        assertEquals(0.5f, playbackProgressFraction(positionMs = 5_000, durationMs = 10_000))
        assertEquals(1f, playbackProgressFraction(positionMs = 12_000, durationMs = 10_000))
        assertEquals(0f, playbackProgressFraction(positionMs = 5_000, durationMs = 0))
    }

    @Test
    fun elapsedAndRemainingPlaybackTimeStayWithinDuration() {
        assertEquals(0L, elapsedPlaybackTime(positionMs = -1_000, durationMs = 10_000))
        assertEquals(10_000L, elapsedPlaybackTime(positionMs = 12_000, durationMs = 10_000))
        assertEquals(10_000L, remainingPlaybackTime(positionMs = -1_000, durationMs = 10_000))
        assertEquals(0L, remainingPlaybackTime(positionMs = 12_000, durationMs = 10_000))
    }

    @Test
    fun formatPlaybackTimeUsesNonNegativeMinutesAndSeconds() {
        assertEquals("0:00", formatPlaybackTime(-1_000))
        assertEquals("1:05", formatPlaybackTime(65_000))
    }

    @Test
    fun playbackTransportRequiresCurrentTrackAndQueue() {
        val track = track(id = "track-1")

        assertFalse(playbackTransportEnabled(PlaybackState()))
        assertFalse(playbackTransportEnabled(PlaybackState(current = track)))
        assertFalse(playbackTransportEnabled(PlaybackState(queue = listOf(track))))
        assertTrue(playbackTransportEnabled(PlaybackState(current = track, queue = listOf(track))))
    }

    @Test
    fun playbackTransportRequiresCurrentTrackAtPlaybackIndex() {
        val first = track(id = "track-1")
        val second = track(id = "track-2")

        assertFalse(
            playbackTransportEnabled(
                PlaybackState(current = first, queue = listOf(first, second), index = 1),
            ),
        )
        assertFalse(
            playbackTransportEnabled(
                PlaybackState(current = second, queue = listOf(first, second), index = -1),
            ),
        )
        assertTrue(
            playbackTransportEnabled(
                PlaybackState(current = second, queue = listOf(first, second), index = 1),
            ),
        )
    }

    @Test
    fun queueItemPlayingRequiresCurrentTrackAndMatchingIndex() {
        val first = track(id = "track-1")
        val second = track(id = "track-2")
        val playback = PlaybackState(current = second, queue = listOf(first, second), index = 1)

        assertFalse(queueItemPlaying(playback, index = 0, track = first))
        assertTrue(queueItemPlaying(playback, index = 1, track = second))
    }

    @Test
    fun queueItemPlayingRejectsStaleDefaultIndexWithoutCurrentTrack() {
        val track = track(id = "track-1")
        val playback = PlaybackState(queue = listOf(track), index = 0)

        assertFalse(queueItemPlaying(playback, index = 0, track = track))
    }

    private fun track(id: String): Track {
        return Track(
            id = id,
            title = "Track $id",
            artist = "Artist",
            album = "Album",
            duration = "3:00",
            color = CoverColor.Blue,
        )
    }
}
