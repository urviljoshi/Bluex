package com.bluex.ui.screens

import com.bluex.data.model.CoverColor
import com.bluex.data.model.SongSort
import com.bluex.data.model.Track
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryScreenTest {
    @Test
    fun artistSubtitleFormatsPluralCounts() {
        assertEquals("2 albums - 12 songs", artistSubtitle(albumCount = 2, songCount = 12))
    }

    @Test
    fun artistSubtitleFormatsSingularCounts() {
        assertEquals("1 album - 1 song", artistSubtitle(albumCount = 1, songCount = 1))
    }

    @Test
    fun albumSubtitleFormatsPluralCount() {
        assertEquals("Radiohead - 12 songs", albumSubtitle(artist = "Radiohead", songCount = 12))
    }

    @Test
    fun albumSubtitleFormatsSingularCount() {
        assertEquals("Radiohead - 1 song", albumSubtitle(artist = "Radiohead", songCount = 1))
    }

    @Test
    fun countLabelFormatsPluralAndSingular() {
        assertEquals("0 songs", countLabel(0, "song"))
        assertEquals("1 song", countLabel(1, "song"))
        assertEquals("2 songs", countLabel(2, "song"))
    }

    @Test
    fun countLabelClampsNegativeCounts() {
        assertEquals("0 songs", countLabel(-1, "song"))
    }

    @Test
    fun sortedLibraryTracksByTitleUsesStableTieBreakers() {
        val tracks = listOf(
            track(id = "3", title = "Bloom", artist = "Radiohead", album = "The King of Limbs"),
            track(id = "2", title = "Bloom", artist = "Beach House", album = "Bloom"),
            track(id = "1", title = "Airbag", artist = "Radiohead", album = "OK Computer"),
        )

        assertEquals(
            listOf("1", "2", "3"),
            sortedLibraryTracks(tracks, SongSort.TITLE).map { it.id },
        )
    }

    @Test
    fun sortedLibraryTracksByArtistThenTitle() {
        val tracks = listOf(
            track(id = "3", title = "Svefn-g-englar", artist = "Sigur Ros"),
            track(id = "2", title = "Avril 14th", artist = "Aphex Twin"),
            track(id = "1", title = "Alberto Balsalm", artist = "Aphex Twin"),
        )

        assertEquals(
            listOf("1", "2", "3"),
            sortedLibraryTracks(tracks, SongSort.ARTIST).map { it.id },
        )
    }

    @Test
    fun sortedLibraryTracksByDateAddedUsesTitleFallback() {
        val tracks = listOf(
            track(id = "3", title = "Zebra", dateAdded = 10),
            track(id = "2", title = "Myth", dateAdded = 20),
            track(id = "1", title = "Lazuli", dateAdded = 20),
        )

        assertEquals(
            listOf("1", "2", "3"),
            sortedLibraryTracks(tracks, SongSort.DATE_ADDED).map { it.id },
        )
    }

    @Test
    fun sortedLibraryTracksByDurationUsesTitleFallback() {
        val tracks = listOf(
            track(id = "3", title = "Short", durationMs = 60_000),
            track(id = "2", title = "Long B", durationMs = 300_000),
            track(id = "1", title = "Long A", durationMs = 300_000),
        )

        assertEquals(
            listOf("1", "2", "3"),
            sortedLibraryTracks(tracks, SongSort.DURATION).map { it.id },
        )
    }

    private fun track(
        id: String,
        title: String,
        artist: String = "Artist",
        album: String = "Album",
        dateAdded: Long = 0,
        durationMs: Long = 0,
    ) = Track(
        id = id,
        title = title,
        artist = artist,
        album = album,
        duration = "0:00",
        durationMs = durationMs,
        dateAdded = dateAdded,
        color = CoverColor.Gold,
    )
}
