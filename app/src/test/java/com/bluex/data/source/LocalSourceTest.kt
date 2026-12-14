package com.bluex.data.source

import com.bluex.data.db.TrackEntity
import com.bluex.data.db.toDomain
import org.junit.Assert.assertEquals
import org.junit.Test

class LocalSourceTest {
    private fun mediaMetadataBuilder(track: TrackEntity?) =
        com.bluex.data.source.mediaMetadataBuilder(track?.toDomain())

    @Test
    fun mediaMetadataIncludesNotificationFields() {
        val metadata = mediaMetadataBuilder(
            TrackEntity(
                id = 7,
                uri = "content://media/external/audio/media/7",
                title = "Svefn-g-englar",
                artist = "Sigur Ros",
                album = "Agaetis byrjun",
                albumArtist = "Sigur Ros",
                trackNo = 2,
                discNo = 1,
                durationMs = 603_000,
                year = 1999,
                genre = "Post-rock",
                artworkUri = "content://media/external/audio/albumart/5",
                folderPath = "/Music/Sigur Ros",
                dateAdded = 100,
                size = 1_000,
            ),
        ).build()

        assertEquals("Svefn-g-englar", metadata.title.toString())
        assertEquals("Sigur Ros", metadata.artist.toString())
        assertEquals("Agaetis byrjun", metadata.albumTitle.toString())
        assertEquals("Sigur Ros", metadata.albumArtist.toString())
        assertEquals(603_000L, metadata.durationMs)
    }

    @Test
    fun mediaMetadataFallsBackWhenTrackIsMissing() {
        val metadata = mediaMetadataBuilder(null).build()

        assertEquals("Unknown title", metadata.title.toString())
        assertEquals("Unknown artist", metadata.artist.toString())
        assertEquals("Unknown album", metadata.albumTitle.toString())
        assertEquals(0L, metadata.durationMs)
    }

    @Test
    fun mediaMetadataTrimsTextAndFallsBackForBlankTrackFields() {
        val metadata = mediaMetadataBuilder(
            trackEntity(
                title = "   ",
                artist = " Artist ",
                album = "",
                albumArtist = "  ",
                durationMs = -1,
            ),
        ).build()

        assertEquals("Unknown title", metadata.title.toString())
        assertEquals("Artist", metadata.artist.toString())
        assertEquals("Unknown album", metadata.albumTitle.toString())
        assertEquals("Artist", metadata.albumArtist.toString())
        assertEquals(0L, metadata.durationMs)
    }

    @Test
    fun mediaMetadataFallsBackToTrackArtistWhenAlbumArtistIsBlank() {
        val metadata = mediaMetadataBuilder(
            TrackEntity(
                id = 7,
                uri = "content://media/external/audio/media/7",
                title = "Svefn-g-englar",
                artist = "Sigur Ros",
                album = "Agaetis byrjun",
                albumArtist = "",
                trackNo = 2,
                discNo = 1,
                durationMs = 603_000,
                year = 1999,
                genre = "Post-rock",
                artworkUri = null,
                folderPath = "/Music/Sigur Ros",
                dateAdded = 100,
                size = 1_000,
            ),
        )
            .build()

        assertEquals("Sigur Ros", metadata.albumArtist.toString())
    }

    @Test
    fun searchLikePatternWrapsTrimmedQuery() {
        assertEquals("%radiohead%", searchLikePattern(" radiohead "))
    }

    @Test
    fun searchLikePatternEscapesSqlLikeWildcards() {
        assertEquals("%100\\%\\_mix%", searchLikePattern("100%_mix"))
    }

    @Test
    fun searchLikePatternEscapesEscapeCharacter() {
        assertEquals("%C:\\\\Music%", searchLikePattern("C:\\Music"))
    }

    private fun trackEntity(
        title: String = "Svefn-g-englar",
        artist: String = "Sigur Ros",
        album: String = "Agaetis byrjun",
        albumArtist: String? = "Sigur Ros",
        durationMs: Long = 603_000,
    ) = TrackEntity(
        id = 7,
        uri = "content://media/external/audio/media/7",
        title = title,
        artist = artist,
        album = album,
        albumArtist = albumArtist,
        trackNo = 2,
        discNo = 1,
        durationMs = durationMs,
        year = 1999,
        genre = "Post-rock",
        artworkUri = null,
        folderPath = "/Music/Sigur Ros",
        dateAdded = 100,
        size = 1_000,
    )
}
