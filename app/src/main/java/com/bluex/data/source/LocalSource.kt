package com.bluex.data.source

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.bluex.data.db.TrackDao
import com.bluex.data.db.toDomain
import com.bluex.data.model.Album
import com.bluex.data.model.Artist
import com.bluex.data.model.Folder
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

    override suspend fun search(query: String): SearchResult {
        if (query.isBlank()) return SearchResult()
        val trimmed = query.trim()
        return SearchResult(
            tracks = trackDao.searchTracks(trimmed).map { it.toDomain() },
            albums = trackDao.searchAlbums(trimmed).map { it.toDomain() },
            artists = trackDao.searchArtists(trimmed).map { it.toDomain() },
        )
    }

    override suspend fun mediaItem(trackId: String): MediaItem {
        val id = trackId.toLongOrNull()
        val track = id?.let { trackDao.trackById(it) }
        val metadata = MediaMetadata.Builder()
            .setTitle(track?.title ?: "Unknown title")
            .setArtist(track?.artist ?: "Unknown artist")
            .setAlbumTitle(track?.album ?: "Unknown album")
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
