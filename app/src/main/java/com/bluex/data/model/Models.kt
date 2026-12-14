package com.bluex.data.model

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val duration: String,
    val durationMs: Long = 0,
    val dateAdded: Long = 0,
    val trackNo: Int = 0,
    val discNo: Int = 1,
    val color: CoverColor,
    val folderPath: String = "",
    val albumArtist: String? = null,
    val artworkUri: String? = null,
    val genre: String? = null,
    /** Playable content URI. Lets the player build media items without a database lookup. */
    val uri: String = "",
)

data class Album(
    val id: String,
    val title: String,
    val artist: String,
    val year: String,
    val songCount: Int,
    val duration: String,
    val color: CoverColor,
    val artworkUri: String? = null,
)

data class AlbumIdentity(
    val title: String,
    val artist: String,
)

fun Track.effectiveAlbumArtist(): String {
    return albumArtist?.trim()?.takeIf { it.isNotEmpty() } ?: artist.trim()
}

fun Track.albumIdentity(): AlbumIdentity {
    return AlbumIdentity(title = album.trim(), artist = effectiveAlbumArtist())
}

fun Album.albumIdentity(): AlbumIdentity {
    return AlbumIdentity(title = title.trim(), artist = artist.trim())
}

fun Track.matchesAlbum(album: Album): Boolean {
    return this.album.trim().equals(album.title.trim(), ignoreCase = true) &&
        effectiveAlbumArtist().equals(album.artist.trim(), ignoreCase = true)
}

fun List<Track>.albumTracks(album: Album): List<Track> {
    return filter { it.matchesAlbum(album) }
        .sortedWith(
            compareBy<Track> { it.discNo.coerceAtLeast(1) }
                .thenBy { if (it.trackNo > 0) it.trackNo else Int.MAX_VALUE }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.artist }
                .thenBy { it.id },
        )
}

fun Track.matchesGenre(genre: Genre): Boolean {
    return this.genre?.trim()?.equals(genre.name.trim(), ignoreCase = true) == true
}

fun List<Track>.genreTracks(genre: Genre?): List<Track> {
    return genre?.let { selectedGenre -> filter { it.matchesGenre(selectedGenre) } } ?: emptyList()
}

fun Track.matchesArtist(artist: Artist): Boolean {
    return this.artist.trim().equals(artist.name.trim(), ignoreCase = true)
}

fun List<Track>.artistTracks(artist: Artist?): List<Track> {
    return artist?.let { selectedArtist -> filter { it.matchesArtist(selectedArtist) } } ?: emptyList()
}

data class Artist(
    val id: String,
    val name: String,
    val albumCount: Int,
    val songCount: Int,
    val color: CoverColor,
    val artworkUri: String? = null,
)

data class Playlist(
    val id: String,
    val name: String,
    val count: Int,
    val color: CoverColor,
)

data class Folder(
    val id: String,
    val name: String,
    val path: String,
    val songCount: Int,
    val color: CoverColor,
)

data class Genre(
    val id: String,
    val name: String,
    val songCount: Int,
    val color: CoverColor,
)

data class SearchResult(
    val tracks: List<Track> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
)

enum class CoverColor {
    Ember,
    Blue,
    Moss,
    Violet,
    Gold,
    Pine,
}

enum class SongSort(val label: String) {
    TITLE("Title"),
    ARTIST("Artist"),
    DATE_ADDED("Date added"),
    DURATION("Duration"),
}
