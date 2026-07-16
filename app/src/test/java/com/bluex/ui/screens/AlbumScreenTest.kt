package com.bluex.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class AlbumScreenTest {
    @Test
    fun albumDetailSubtitleIncludesYearWhenPresent() {
        assertEquals(
            "1997 - 12 songs - 48 min",
            albumDetailSubtitle(year = "1997", songCount = 12, duration = "48 min"),
        )
    }

    @Test
    fun albumDetailSubtitleOmitsBlankYear() {
        assertEquals(
            "12 songs - 48 min",
            albumDetailSubtitle(year = "", songCount = 12, duration = "48 min"),
        )
    }

    @Test
    fun albumDetailSubtitleOmitsBlankDuration() {
        assertEquals(
            "1997 - 12 songs",
            albumDetailSubtitle(year = "1997", songCount = 12, duration = ""),
        )
    }

    @Test
    fun albumDetailSubtitleFormatsSingularSong() {
        assertEquals(
            "1997 - 1 song - 4 min",
            albumDetailSubtitle(year = "1997", songCount = 1, duration = "4 min"),
        )
    }
}
