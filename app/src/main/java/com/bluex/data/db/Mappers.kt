package com.bluex.data.db

import com.bluex.data.model.Album
import com.bluex.data.model.Artist
import com.bluex.data.model.CoverColor
import com.bluex.data.model.Folder
import com.bluex.data.model.Genre
import com.bluex.data.model.Playlist
import com.bluex.data.model.Track

fun TrackEntity.toDomain(): Track {
    return Track(
        id = id.toString(),
        title = title,
        artist = artist,
        album = album,
        artworkUri = artworkUri,
        duration = durationMs.formatDuration(),
        durationMs = durationMs,
        dateAdded = dateAdded,
        trackNo = trackNo,
        discNo = discNo,
        color = stableCoverColor(album.ifBlank { title }),
        folderPath = folderPath,
        albumArtist = albumArtist,
        genre = genre,
        uri = uri,
    )
}

fun AlbumProjection.toDomain(): Album {
    val displayArtist = albumArtist?.takeIf { it.isNotBlank() } ?: artist
    return Album(
        id = stableAlbumId(album, displayArtist),
        title = album,
        artist = displayArtist,
        artworkUri = artworkUri,
        year = year?.toString().orEmpty(),
        songCount = songCount,
        duration = durationMs.formatAlbumDuration(),
        color = stableCoverColor(album),
    )
}

fun ArtistProjection.toDomain(): Artist {
    return Artist(
        id = artist,
        name = artist,
        albumCount = albumCount,
        songCount = songCount,
        artworkUri = artworkUri,
        color = stableCoverColor(artist),
    )
}

fun PlaylistProjection.toDomain(): Playlist {
    return Playlist(
        id = id.toString(),
        name = name,
        count = trackCount,
        color = stableCoverColor(name),
    )
}

fun FolderProjection.toDomain(): Folder {
    val displayName = folderPath.substringAfterLast('/').ifBlank { "Unknown folder" }
    return Folder(
        id = folderPath,
        name = displayName,
        path = folderPath,
        songCount = songCount,
        color = stableCoverColor(folderPath),
    )
}

fun GenreProjection.toDomain(): Genre {
    return Genre(
        id = genre,
        name = genre,
        songCount = songCount,
        color = stableCoverColor(genre),
    )
}

internal fun Long.formatDuration(): String {
    val totalSeconds = coerceAtLeast(0L) / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}

internal fun Long.formatAlbumDuration(): String {
    val durationMs = coerceAtLeast(0L)
    val minutes = if (durationMs == 0L) 0L else maxOf(1L, durationMs / 60000)
    return "$minutes min"
}

internal fun stableAlbumId(title: String, artist: String): String {
    return "${title.escapeAlbumIdPart()}|${artist.escapeAlbumIdPart()}"
}

private fun String.escapeAlbumIdPart(): String {
    return replace("\\", "\\\\").replace("|", "\\|")
}

private fun stableCoverColor(seed: String): CoverColor {
    val values = CoverColor.entries
    return values[Math.floorMod(seed.hashCode(), values.size)]
}
