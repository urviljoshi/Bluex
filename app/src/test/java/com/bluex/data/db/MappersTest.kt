package com.bluex.data.db

import com.bluex.data.model.CoverColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class MappersTest {
    @Test
    fun trackEntityToDomainKeepsGenre() {
        val track = trackEntity(genre = "Dream pop").toDomain()

        assertEquals("Dream pop", track.genre)
    }

    @Test
    fun trackEntityToDomainKeepsAlbumOrderingFields() {
        val track = trackEntity(genre = null).toDomain()

        assertEquals(1, track.discNo)
        assertEquals(1, track.trackNo)
    }

    @Test
    fun genreProjectionToDomainUsesGenreAsStableIdentity() {
        val genre = GenreProjection(genre = "Ambient", songCount = 12).toDomain()

        assertEquals("Ambient", genre.id)
        assertEquals("Ambient", genre.name)
        assertEquals(12, genre.songCount)
    }

    @Test
    fun observeGenresQueryGroupsCaseInsensitiveGenres() {
        assertEquals(true, OBSERVE_GENRES_QUERY.contains("GROUP BY genre COLLATE NOCASE"))
        assertEquals(true, OBSERVE_GENRES_QUERY.contains("ORDER BY genre COLLATE NOCASE"))
    }

    @Test
    fun observeAlbumTracksQueryMatchesCaseInsensitiveAlbumIdentity() {
        assertEquals(true, OBSERVE_ALBUM_TRACKS_QUERY.contains("album COLLATE NOCASE = :album"))
        assertEquals(
            true,
            OBSERVE_ALBUM_TRACKS_QUERY.contains(
                "COALESCE(NULLIF(albumArtist, ''), artist) COLLATE NOCASE = :albumArtist",
            ),
        )
    }

    @Test
    fun albumQueriesGroupCaseInsensitiveAlbumIdentity() {
        assertEquals(true, OBSERVE_ALBUMS_QUERY.contains("GROUP BY album COLLATE NOCASE"))
        assertEquals(true, OBSERVE_ALBUMS_QUERY.contains("COALESCE(NULLIF(albumArtist, ''), artist) COLLATE NOCASE"))
        assertEquals(true, SEARCH_ALBUMS_QUERY.contains("GROUP BY album COLLATE NOCASE"))
        assertEquals(true, SEARCH_ALBUMS_QUERY.contains("COALESCE(NULLIF(albumArtist, ''), artist) COLLATE NOCASE"))
    }

    @Test
    fun artistQueriesGroupCaseInsensitiveArtistAndAlbumIdentity() {
        assertEquals(true, OBSERVE_ARTISTS_QUERY.contains("GROUP BY artist COLLATE NOCASE, album COLLATE NOCASE"))
        assertEquals(true, OBSERVE_ARTISTS_QUERY.contains("GROUP BY artist COLLATE NOCASE\n"))
        assertEquals(true, SEARCH_ARTISTS_QUERY.contains("GROUP BY artist COLLATE NOCASE, album COLLATE NOCASE"))
        assertEquals(true, SEARCH_ARTISTS_QUERY.contains("GROUP BY artist COLLATE NOCASE\n"))
    }

    @Test
    fun artistProjectionToDomainKeepsSongCount() {
        val artist = ArtistProjection(
            artist = "Broadcast",
            albumCount = 3,
            songCount = 37,
            artworkUri = "content://media/external/audio/albumart/9",
        ).toDomain()

        assertEquals("Broadcast", artist.name)
        assertEquals(3, artist.albumCount)
        assertEquals(37, artist.songCount)
    }

    @Test
    fun albumProjectionToDomainFallsBackToTrackArtistWhenAlbumArtistIsBlank() {
        val album = AlbumProjection(
            album = "In Rainbows",
            albumArtist = "",
            artist = "Radiohead",
            year = 2007,
            songCount = 10,
            durationMs = 42 * 60_000L,
            artworkUri = null,
        ).toDomain()

        assertEquals("Radiohead", album.artist)
        assertEquals("In Rainbows|Radiohead", album.id)
    }

    @Test
    fun albumProjectionToDomainHandlesMinimumHashCoverSeed() {
        val album = AlbumProjection(
            album = "GydZG_",
            albumArtist = null,
            artist = "Hash Edge",
            year = null,
            songCount = 1,
            durationMs = 60_000,
            artworkUri = null,
        ).toDomain()

        assertEquals(CoverColor.Gold, album.color)
    }

    @Test
    fun stableAlbumIdKeepsSimpleTitleAndArtistReadable() {
        assertEquals("In Rainbows|Radiohead", stableAlbumId("In Rainbows", "Radiohead"))
    }

    @Test
    fun stableAlbumIdEscapesSeparatorsAndBackslashes() {
        assertEquals("Late\\|Night|Tales\\\\Bonobo", stableAlbumId("Late|Night", "Tales\\Bonobo"))
    }

    @Test
    fun stableAlbumIdAvoidsSeparatorCollisions() {
        assertNotEquals(
            stableAlbumId("Late|Night", "Tales"),
            stableAlbumId("Late", "Night|Tales"),
        )
    }

    @Test
    fun formatDurationFormatsMinutesAndSeconds() {
        assertEquals("10:03", 603_000L.formatDuration())
    }

    @Test
    fun formatDurationClampsNegativeValues() {
        assertEquals("0:00", (-1_000L).formatDuration())
    }

    @Test
    fun formatAlbumDurationClampsNegativeValues() {
        assertEquals("0 min", (-60_000L).formatAlbumDuration())
    }

    @Test
    fun formatAlbumDurationShowsAtLeastOneMinuteForPositiveDurations() {
        assertEquals("1 min", 1_000L.formatAlbumDuration())
        assertEquals("1 min", 59_999L.formatAlbumDuration())
    }

    private fun trackEntity(genre: String?) = TrackEntity(
        id = 42,
        uri = "content://media/external/audio/media/42",
        title = "Svefn-g-englar",
        artist = "Sigur Ros",
        album = "Agaetis byrjun",
        albumArtist = "Sigur Ros",
        trackNo = 1,
        discNo = 1,
        durationMs = 600_000,
        year = 1999,
        genre = genre,
        artworkUri = "content://media/external/audio/albumart/7",
        folderPath = "/Music/Sigur Ros",
        dateAdded = 100,
        size = 1024,
    )
}
