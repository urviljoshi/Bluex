package com.bluex.data.db

import com.bluex.data.model.Album
import com.bluex.data.model.Artist
import com.bluex.data.model.CoverColor
import com.bluex.data.model.Folder
import com.bluex.data.model.Playlist
import com.bluex.data.model.Track
import kotlin.math.abs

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
        color = stableCoverColor(album.ifBlank { title }),
        folderPath = folderPath,
        albumArtist = albumArtist,
    )
}

fun AlbumProjection.toDomain(): Album {
    val displayArtist = albumArtist?.takeIf { it.isNotBlank() } ?: artist
    return Album(
        id = "${album}|$displayArtist",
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

private fun Long.formatDuration(): String {
    val totalSeconds = this / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}

private fun Long.formatAlbumDuration(): String {
    val minutes = this / 60000
    return "$minutes min"
}

private fun stableCoverColor(seed: String): CoverColor {
    val values = CoverColor.entries
    return values[abs(seed.hashCode()) % values.size]
}
