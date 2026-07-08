package com.bluex.data.model

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val duration: String,
    val durationMs: Long = 0,
    val dateAdded: Long = 0,
    val color: CoverColor,
    val folderPath: String = "",
    val albumArtist: String? = null,
    val artworkUri: String? = null,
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

data class Artist(
    val id: String,
    val name: String,
    val albumCount: Int,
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
