package com.bluex.ui.screens

import com.bluex.data.model.CoverColor
import com.bluex.data.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class SearchScreenTest {
    @Test
    fun recentSearchesShowWithEmptyQueryWhenHistoryExists() {
        assertTrue(showRecentSearches(query = "", recentSearches = listOf("radiohead")))
    }

    @Test
    fun recentSearchesHideWhileQueryIsActive() {
        assertFalse(showRecentSearches(query = "radio", recentSearches = listOf("radiohead")))
    }

    @Test
    fun recentSearchesHideWhenHistoryIsEmpty() {
        assertFalse(showRecentSearches(query = "", recentSearches = emptyList()))
    }

    @Test
    fun distinctRecentSearchesTrimsAndDropsBlankEntries() {
        assertEquals(
            listOf("Radiohead"),
            distinctRecentSearches(listOf(" Radiohead ", "   ")),
        )
    }

    @Test
    fun distinctRecentSearchesDropsCaseInsensitiveDuplicates() {
        assertEquals(
            listOf("Radiohead", "Beach House"),
            distinctRecentSearches(listOf("Radiohead", "radiohead", "Beach House", "BEACH HOUSE")),
        )
    }

    @Test
    fun distinctRecentSearchesUsesLocaleStableCaseFolding() {
        val previousLocale = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag("tr-TR"))
        try {
            assertEquals(
                listOf("I"),
                distinctRecentSearches(listOf("I", "i")),
            )
        } finally {
            Locale.setDefault(previousLocale)
        }
    }

    @Test
    fun recentlyAddedTracksSortsByNewestDate() {
        val tracks = listOf(
            track(id = "old", title = "Old", dateAdded = 1),
            track(id = "new", title = "New", dateAdded = 3),
            track(id = "middle", title = "Middle", dateAdded = 2),
        )

        assertEquals(
            listOf("new", "middle", "old"),
            recentlyAddedTracks(tracks).map { it.id },
        )
    }

    @Test
    fun recentlyAddedTracksUsesStableTieBreakers() {
        val tracks = listOf(
            track(id = "3", title = "Bloom", artist = "Radiohead", dateAdded = 10),
            track(id = "2", title = "Bloom", artist = "Beach House", dateAdded = 10),
            track(id = "1", title = "Airbag", artist = "Radiohead", dateAdded = 10),
        )

        assertEquals(
            listOf("1", "2", "3"),
            recentlyAddedTracks(tracks).map { it.id },
        )
    }

    @Test
    fun recentlyAddedTracksAppliesLimit() {
        val tracks = listOf(
            track(id = "3", title = "Three", dateAdded = 3),
            track(id = "2", title = "Two", dateAdded = 2),
            track(id = "1", title = "One", dateAdded = 1),
        )

        assertEquals(
            listOf("3", "2"),
            recentlyAddedTracks(tracks, limit = 2).map { it.id },
        )
    }

    private fun track(
        id: String,
        title: String,
        artist: String = "Artist",
        dateAdded: Long,
    ) = Track(
        id = id,
        title = title,
        artist = artist,
        album = "Album",
        duration = "0:00",
        dateAdded = dateAdded,
        color = CoverColor.Gold,
    )
}
