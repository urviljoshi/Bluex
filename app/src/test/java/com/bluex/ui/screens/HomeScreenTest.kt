package com.bluex.ui.screens

import com.bluex.data.model.Album
import com.bluex.data.model.CoverColor
import com.bluex.data.model.Track
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeScreenTest {
    @Test
    fun recentAlbumsReturnsMatchingAlbumsInRecentOrderWithoutDuplicates() {
        val inRainbows = album("In Rainbows", "Radiohead")
        val currents = album("Currents", "Tame Impala")
        val albums = listOf(inRainbows, currents)
        val recentlyPlayed = listOf(
            track("Weird Fishes", "Radiohead", "In Rainbows"),
            track("All I Need", "Radiohead", "In Rainbows"),
            track("Let It Happen", "Tame Impala", "Currents"),
        )

        assertEquals(listOf(inRainbows, currents), recentAlbums(recentlyPlayed, albums))
    }

    @Test
    fun recentAlbumsMatchesAlbumArtistWhenPresent() {
        val compilation = album("Late Night Tales", "Bonobo")
        val track = track(
            title = "Kiara",
            artist = "Bonobo",
            album = "Late Night Tales",
            albumArtist = "Bonobo",
        )

        assertEquals(listOf(compilation), recentAlbums(listOf(track), listOf(compilation)))
    }

    @Test
    fun recentlyAddedAlbumsAreNewestFirstWithoutDuplicates() {
        val inRainbows = album("In Rainbows", "Radiohead")
        val currents = album("Currents", "Tame Impala")
        val tracks = listOf(
            track("Weird Fishes", "Radiohead", "In Rainbows").copy(dateAdded = 100),
            track("Let It Happen", "Tame Impala", "Currents").copy(dateAdded = 300),
            track("Nude", "Radiohead", "In Rainbows").copy(dateAdded = 200),
        )

        assertEquals(listOf(currents, inRainbows), recentlyAddedAlbums(tracks, listOf(inRainbows, currents)))
    }

    private fun album(title: String, artist: String) = Album(
        id = "$title|$artist",
        title = title,
        artist = artist,
        year = "",
        songCount = 1,
        duration = "4 min",
        color = CoverColor.Blue,
    )

    private fun track(
        title: String,
        artist: String,
        album: String,
        albumArtist: String? = null,
    ) = Track(
        id = title,
        title = title,
        artist = artist,
        album = album,
        duration = "4:00",
        color = CoverColor.Blue,
        albumArtist = albumArtist,
    )
}
