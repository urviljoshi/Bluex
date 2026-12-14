package com.bluex.data.scan

import org.junit.Assert.assertEquals
import org.junit.Test

class MediaStoreScannerTest {
    @Test
    fun parseMediaStoreTrackNumberKeepsPlainTrackNumbersOnDiscOne() {
        assertEquals(ParsedTrackNumber(trackNo = 7, discNo = 1), parseMediaStoreTrackNumber(7))
    }

    @Test
    fun parseMediaStoreTrackNumberSplitsEncodedDiscAndTrack() {
        assertEquals(ParsedTrackNumber(trackNo = 4, discNo = 2), parseMediaStoreTrackNumber(2004))
    }

    @Test
    fun parseMediaStoreTrackNumberTreatsEncodedZeroTrackAsUnknownTrackOnDisc() {
        assertEquals(ParsedTrackNumber(trackNo = 0, discNo = 1), parseMediaStoreTrackNumber(1000))
    }

    @Test
    fun parseMediaStoreTrackNumberDefaultsMissingValues() {
        assertEquals(ParsedTrackNumber(trackNo = 0, discNo = 1), parseMediaStoreTrackNumber(0))
        assertEquals(ParsedTrackNumber(trackNo = 0, discNo = 1), parseMediaStoreTrackNumber(-1))
    }

    @Test
    fun mediaTextOrUnknownTrimsTextAndFallsBackForBlankValues() {
        assertEquals("Song", mediaTextOrUnknown(" Song ", fallback = "Unknown title"))
        assertEquals("Unknown title", mediaTextOrUnknown("   ", fallback = "Unknown title"))
        assertEquals("Unknown title", mediaTextOrUnknown(null, fallback = "Unknown title"))
    }

    @Test
    fun mediaTextOrUnknownFallsBackForMediaStoreUnknownMarker() {
        assertEquals("Unknown artist", mediaTextOrUnknown("<unknown>", fallback = "Unknown artist"))
        assertEquals("Unknown album", mediaTextOrUnknown(" <UNKNOWN> ", fallback = "Unknown album"))
    }

    @Test
    fun optionalMediaTextTrimsTextAndDropsBlankValues() {
        assertEquals("Album Artist", optionalMediaText(" Album Artist "))
        assertEquals(null, optionalMediaText(" "))
        assertEquals(null, optionalMediaText(null))
    }

    @Test
    fun optionalMediaTextDropsMediaStoreUnknownMarker() {
        assertEquals(null, optionalMediaText("<unknown>"))
        assertEquals(null, optionalMediaText(" <UNKNOWN> "))
    }

    @Test
    fun mediaGenreOrNullTrimsTextAndDropsBlankValues() {
        assertEquals("Dream pop", mediaGenreOrNull(" Dream pop "))
        assertEquals(null, mediaGenreOrNull("   "))
        assertEquals(null, mediaGenreOrNull(null))
    }

    @Test
    fun mediaGenreOrNullDropsMediaStoreUnknownMarker() {
        assertEquals(null, mediaGenreOrNull("<unknown>"))
    }

    @Test
    fun mediaYearOrNullKeepsPositiveYears() {
        assertEquals(1997, mediaYearOrNull(1997))
    }

    @Test
    fun mediaYearOrNullDropsUnknownOrInvalidYears() {
        assertEquals(null, mediaYearOrNull(0))
        assertEquals(null, mediaYearOrNull(-1))
        assertEquals(null, mediaYearOrNull(null))
    }

    @Test
    fun mediaNonNegativeLongKeepsPositiveAndZeroValues() {
        assertEquals(42L, mediaNonNegativeLong(42L))
        assertEquals(0L, mediaNonNegativeLong(0L))
    }

    @Test
    fun mediaNonNegativeLongClampsNegativeValues() {
        assertEquals(0L, mediaNonNegativeLong(-1L))
    }

    @Test
    fun mediaStoreAudioSortOrderUsesStableTieBreakers() {
        assertEquals(
            "title COLLATE NOCASE ASC, artist COLLATE NOCASE ASC, album COLLATE NOCASE ASC, _id ASC",
            mediaStoreAudioSortOrder(),
        )
    }

    @Test
    fun albumArtworkUsesThumbnailUriOnAndroid10AndLegacyUriBefore() {
        assertEquals("content://media/external/audio/albums/9", albumArtworkUri(9, sdkInt = 29))
        assertEquals("content://media/external/audio/albumart/9", albumArtworkUri(9, sdkInt = 28))
        assertEquals(null, albumArtworkUri(0, sdkInt = 34))
    }
}
