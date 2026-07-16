package com.bluex.data.source

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.bluex.data.db.TrackDao
import com.bluex.data.db.TrackEntity
import com.bluex.data.db.toDomain
import com.bluex.data.model.Album
import com.bluex.data.model.Artist
import com.bluex.data.model.Folder
import com.bluex.data.model.Genre
import com.bluex.data.model.SearchResult
import com.bluex.data.model.Track
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalSource @Inject constructor(
    private val trackDao: TrackDao,
) : MusicSource {
    override val id = SourceId.LOCAL

    override fun songs(): Flow<List<Track>> {
        return trackDao.observeTracks().map { rows -> rows.map { it.toDomain() } }
    }

    override fun albums(): Flow<List<Album>> {
        return trackDao.observeAlbums().map { rows -> rows.map { it.toDomain() } }
    }

    override fun artists(): Flow<List<Artist>> {
        return trackDao.observeArtists().map { rows -> rows.map { it.toDomain() } }
    }

    fun folders(): Flow<List<Folder>> {
        return trackDao.observeFolders().map { rows -> rows.map { it.toDomain() } }
    }

    fun genres(): Flow<List<Genre>> {
        return trackDao.observeGenres().map { rows -> rows.map { it.toDomain() } }
    }

    override suspend fun search(query: String): SearchResult {
        if (query.isBlank()) return SearchResult()
        val pattern = searchLikePattern(query)
        return SearchResult(
            tracks = trackDao.searchTracks(pattern).map { it.toDomain() },
            albums = trackDao.searchAlbums(pattern).map { it.toDomain() },
            artists = trackDao.searchArtists(pattern).map { it.toDomain() },
        )
    }

    override suspend fun mediaItem(trackId: String): MediaItem {
        val id = trackId.toLongOrNull()
        val track = id?.let { trackDao.trackById(it) }
        val metadata = mediaMetadataBuilder(track)
            .setArtworkUri(track?.artworkUri?.let(Uri::parse))
            .build()
        return MediaItem.Builder()
            .setMediaId(trackId)
            .setUri(track?.uri ?: "")
            .setMediaMetadata(metadata)
            .build()
    }

    override suspend fun artworkUri(track: Track): Uri? {
        val id = track.id.toLongOrNull() ?: return null
        return trackDao.trackById(id)?.artworkUri?.let(Uri::parse)
    }
}

internal fun mediaMetadataBuilder(track: TrackEntity?): MediaMetadata.Builder {
    val title = mediaMetadataTextOrUnknown(track?.title, "Unknown title")
    val artist = mediaMetadataTextOrUnknown(track?.artist, "Unknown artist")
    val album = mediaMetadataTextOrUnknown(track?.album, "Unknown album")
    val albumArtist = track?.albumArtist?.trim()?.takeIf { it.isNotEmpty() } ?: track?.let { artist }
    return MediaMetadata.Builder()
        .setTitle(title)
        .setArtist(artist)
        .setAlbumTitle(album)
        .setAlbumArtist(albumArtist)
        .setDurationMs(track?.durationMs?.coerceAtLeast(0L) ?: 0L)
}

internal fun mediaMetadataTextOrUnknown(value: String?, fallback: String): String {
    return value?.trim()?.takeIf { it.isNotEmpty() } ?: fallback
}

internal fun searchLikePattern(query: String): String {
    return buildString {
        append('%')
        query.trim().forEach { char ->
            if (char == '\\' || char == '%' || char == '_') {
                append('\\')
            }
            append(char)
        }
        append('%')
    }
}
