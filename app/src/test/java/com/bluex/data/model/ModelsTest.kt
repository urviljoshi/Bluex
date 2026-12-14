package com.bluex.data.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {
    @Test
    fun matchesAlbumUsesAlbumArtistWhenPresent() {
        val album = album(title = "Random Access Memories", artist = "Daft Punk")
        val track = track(
            artist = "Giorgio Moroder",
            album = "Random Access Memories",
            albumArtist = "Daft Punk",
        )

        assertTrue(track.matchesAlbum(album))
    }

    @Test
    fun matchesAlbumFallsBackToTrackArtistWhenAlbumArtistIsBlank() {
        val album = album(title = "In Rainbows", artist = "Radiohead")
        val track = track(artist = "Radiohead", album = "In Rainbows", albumArtist = "")

        assertTrue(track.matchesAlbum(album))
    }

    @Test
    fun matchesAlbumTrimsAlbumIdentityFields() {
        val album = album(title = " In Rainbows ", artist = " Radiohead ")
        val track = track(artist = "Radiohead", album = " In Rainbows ", albumArtist = " Radiohead ")

        assertTrue(track.matchesAlbum(album))
    }

    @Test
    fun matchesAlbumIgnoresCaseInAlbumIdentityFields() {
        val album = album(title = "In Rainbows", artist = "Radiohead")
        val track = track(artist = "radiohead", album = "in rainbows", albumArtist = " radiohead ")

        assertTrue(track.matchesAlbum(album))
    }

    @Test
    fun effectiveAlbumArtistTrimsAlbumArtistAndFallbackArtist() {
        assertEquals(
            "Daft Punk",
            track(artist = "Giorgio Moroder", album = "Random Access Memories", albumArtist = " Daft Punk ").effectiveAlbumArtist(),
        )
        assertEquals(
            "Radiohead",
            track(artist = " Radiohead ", album = "In Rainbows", albumArtist = "   ").effectiveAlbumArtist(),
        )
    }

    @Test
    fun matchesAlbumRejectsDifferentAlbumArtist() {
        val album = album(title = "In Rainbows", artist = "Radiohead")
        val track = track(artist = "Radiohead", album = "In Rainbows", albumArtist = "Various Artists")

        assertFalse(track.matchesAlbum(album))
    }

    @Test
    fun albumIdentityUsesEffectiveAlbumArtistWithoutSeparatorCollisions() {
        assertEquals(
            AlbumIdentity(title = "Late|Night", artist = "Tales|Bonobo"),
            track(artist = "Andreya Triana", album = "Late|Night", albumArtist = "Tales|Bonobo").albumIdentity(),
        )
        assertEquals(
            AlbumIdentity(title = "In Rainbows", artist = "Radiohead"),
            track(artist = "Radiohead", album = "In Rainbows", albumArtist = "").albumIdentity(),
        )
    }

    @Test
    fun albumTracksSortsByDiscTrackAndTitle() {
        val album = album(title = "Agaetis byrjun", artist = "Sigur Ros")
        val tracks = listOf(
            track(title = "Vidrar vel til loftarasa", artist = "Sigur Ros", album = "Agaetis byrjun", discNo = 1, trackNo = 7),
            track(title = "Svefn-g-englar", artist = "Sigur Ros", album = "Agaetis byrjun", discNo = 1, trackNo = 2),
            track(title = "Untitled", artist = "Sigur Ros", album = "Agaetis byrjun", discNo = 1, trackNo = 0),
            track(title = "Disc two", artist = "Sigur Ros", album = "Agaetis byrjun", discNo = 2, trackNo = 1),
        )

        assertEquals(
            listOf("Svefn-g-englar", "Vidrar vel til loftarasa", "Untitled", "Disc two"),
            tracks.albumTracks(album).map { it.title },
        )
    }

    @Test
    fun albumTracksUsesStableTieBreakersForDuplicateMetadata() {
        val album = album(title = "Versions", artist = "Broadcast")
        val tracks = listOf(
            track(id = "3", title = "Echo", artist = "Broadcast", album = "Versions", discNo = 1, trackNo = 1),
            track(id = "1", title = "Echo", artist = "Broadcast", album = "Versions", discNo = 1, trackNo = 1),
            track(id = "2", title = "Echo", artist = "Broadcast", album = "Versions", discNo = 1, trackNo = 1),
        )

        assertEquals(
            listOf("1", "2", "3"),
            tracks.albumTracks(album).map { it.id },
        )
    }

    @Test
    fun albumTracksIncludesCaseVariantAlbumTags() {
        val album = album(title = "In Rainbows", artist = "Radiohead")
        val tracks = listOf(
            track(id = "1", title = "Nude", artist = "Radiohead", album = "In Rainbows"),
            track(id = "2", title = "Videotape", artist = "radiohead", album = "in rainbows", albumArtist = " radiohead "),
            track(id = "3", title = "Lotus Flower", artist = "Radiohead", album = "The King of Limbs"),
        )

        assertEquals(
            listOf("1", "2"),
            tracks.albumTracks(album).map { it.id },
        )
    }

    @Test
    fun genreTracksMatchesCaseInsensitiveGroupedGenre() {
        val genre = Genre(id = "Rock", name = "Rock", songCount = 2, color = CoverColor.Ember)
        val tracks = listOf(
            track(id = "1", title = "A", artist = "Artist", album = "Album", genre = "Rock"),
            track(id = "2", title = "B", artist = "Artist", album = "Album", genre = " rock "),
            track(id = "3", title = "C", artist = "Artist", album = "Album", genre = "Pop"),
            track(id = "4", title = "D", artist = "Artist", album = "Album", genre = null),
        )

        assertEquals(
            listOf("1", "2"),
            tracks.genreTracks(genre).map { it.id },
        )
    }

    @Test
    fun genreTracksReturnsEmptyForMissingGenreSelection() {
        assertEquals(
            emptyList<Track>(),
            listOf(track(artist = "Artist", album = "Album", genre = "Rock")).genreTracks(null),
        )
    }

    @Test
    fun artistTracksMatchesCaseInsensitiveArtistName() {
        val artist = Artist(id = "Radiohead", name = "Radiohead", albumCount = 1, songCount = 2, color = CoverColor.Moss)
        val tracks = listOf(
            track(id = "1", title = "A", artist = "Radiohead", album = "Album"),
            track(id = "2", title = "B", artist = " radiohead ", album = "Album"),
            track(id = "3", title = "C", artist = "Thom Yorke", album = "Album"),
        )

        assertEquals(
            listOf("1", "2"),
            tracks.artistTracks(artist).map { it.id },
        )
    }

    @Test
    fun artistTracksReturnsEmptyForMissingArtistSelection() {
        assertEquals(
            emptyList<Track>(),
            listOf(track(artist = "Radiohead", album = "Album")).artistTracks(null),
        )
    }

    @Test
    fun playbackProgressFractionBoundsPosition() {
        assertEquals(0f, playbackProgressFraction(positionMs = -1_000, durationMs = 10_000))
        assertEquals(0.5f, playbackProgressFraction(positionMs = 5_000, durationMs = 10_000))
        assertEquals(1f, playbackProgressFraction(positionMs = 12_000, durationMs = 10_000))
        assertEquals(0f, playbackProgressFraction(positionMs = 5_000, durationMs = 0))
    }

    @Test
    fun queueIndicesFollowShuffleOrderOnlyWhenItMatchesTheQueue() {
        val queue = listOf("A", "B", "C").map { track(id = it, artist = "x", album = "y") }

        assertEquals(listOf(0, 1, 2), PlaybackState(queue = queue).queueIndicesInPlayOrder())
        assertEquals(listOf(2, 0, 1), PlaybackState(queue = queue, playOrder = listOf(2, 0, 1)).queueIndicesInPlayOrder())
        assertEquals(listOf(0, 1, 2), PlaybackState(queue = queue, playOrder = listOf(2, 0)).queueIndicesInPlayOrder())
        assertEquals(listOf(0, 1, 2), PlaybackState(queue = queue, playOrder = listOf(1, 1, 0)).queueIndicesInPlayOrder())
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
        id: String? = null,
        title: String = "Track",
        artist: String,
        album: String,
        albumArtist: String? = null,
        trackNo: Int = 1,
        discNo: Int = 1,
        genre: String? = null,
    ) = Track(
        id = id ?: "$artist|$album",
        title = title,
        artist = artist,
        album = album,
        duration = "4:00",
        color = CoverColor.Blue,
        albumArtist = albumArtist,
        trackNo = trackNo,
        discNo = discNo,
        genre = genre,
    )
}
