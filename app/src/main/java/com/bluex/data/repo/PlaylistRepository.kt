package com.bluex.data.repo

import com.bluex.data.db.PlaylistDao
import com.bluex.data.db.PlaylistEntity
import com.bluex.data.db.PlaylistTrackCrossRef
import com.bluex.data.db.LikedDao
import com.bluex.data.db.LikedEntity
import com.bluex.data.db.toDomain
import com.bluex.data.model.Playlist
import com.bluex.data.model.Track
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class PlaylistRepository @Inject constructor(
    private val playlistDao: PlaylistDao,
    private val likedDao: LikedDao,
) {
    val playlists: Flow<List<Playlist>> = playlistDao.observePlaylists()
        .map { rows -> rows.map { it.toDomain() } }
    val likedTrackIds: Flow<Set<String>> = likedDao.observeLikedIds()
        .map { ids -> ids.map { it.toString() }.toSet() }
    val likedCount: Flow<Int> = likedDao.observeLikedCount()
    val likedTracks: Flow<List<Track>> = likedDao.observeLikedTracks()
        .map { rows -> rows.map { it.toDomain() } }

    fun playlistTracks(playlist: Playlist): Flow<List<Track>> {
        val playlistId = playlist.id.toLongOrNull() ?: return kotlinx.coroutines.flow.flowOf(emptyList())
        return playlistDao.observePlaylistTracks(playlistId)
            .map { rows -> rows.map { it.toDomain() } }
    }

    suspend fun create(name: String) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        val now = System.currentTimeMillis()
        playlistDao.upsert(
            PlaylistEntity(
                name = trimmed,
                createdAt = now,
                updatedAt = now,
            ),
        )
    }

    suspend fun rename(id: String, name: String) {
        val playlistId = id.toLongOrNull() ?: return
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        playlistDao.rename(playlistId, trimmed, System.currentTimeMillis())
    }

    suspend fun delete(id: String) {
        val playlistId = id.toLongOrNull() ?: return
        playlistDao.delete(playlistId)
    }

    suspend fun toggleLike(track: Track) {
        val trackId = track.id.toLongOrNull() ?: return
        if (likedDao.isLiked(trackId)) {
            likedDao.delete(trackId)
        } else {
            likedDao.upsert(LikedEntity(trackId, System.currentTimeMillis()))
        }
    }

    suspend fun addTrackToPlaylist(playlist: Playlist, track: Track) {
        val playlistId = playlist.id.toLongOrNull() ?: return
        val trackId = track.id.toLongOrNull() ?: return
        if (playlistDao.containsTrack(playlistId, trackId)) return
        playlistDao.upsertCrossRef(
            PlaylistTrackCrossRef(
                playlistId = playlistId,
                trackId = trackId,
                position = playlistDao.maxPosition(playlistId) + 1,
            ),
        )
        playlistDao.touch(playlistId, System.currentTimeMillis())
    }

    suspend fun removeTrackFromPlaylist(playlist: Playlist, track: Track) {
        val playlistId = playlist.id.toLongOrNull() ?: return
        val trackId = track.id.toLongOrNull() ?: return
        playlistDao.removeTrack(playlistId, trackId)
        compactPositions(playlistId)
        playlistDao.touch(playlistId, System.currentTimeMillis())
    }

    suspend fun moveTrack(playlist: Playlist, track: Track, delta: Int) {
        val playlistId = playlist.id.toLongOrNull() ?: return
        val trackId = track.id.toLongOrNull() ?: return
        val refs = playlistDao.orderedRefs(playlistId)
        val index = refs.indexOfFirst { it.trackId == trackId }
        val targetIndex = movePlaylistTargetIndex(refs.size, index, delta) ?: return
        val current = refs[index]
        val target = refs[targetIndex]
        playlistDao.updatePosition(playlistId, current.trackId, target.position)
        playlistDao.updatePosition(playlistId, target.trackId, current.position)
        playlistDao.touch(playlistId, System.currentTimeMillis())
    }

    private suspend fun compactPositions(playlistId: Long) {
        playlistDao.orderedRefs(playlistId).forEachIndexed { index, ref ->
            if (ref.position != index) {
                playlistDao.updatePosition(playlistId, ref.trackId, index)
            }
        }
    }
}

internal fun movePlaylistTargetIndex(size: Int, index: Int, delta: Int): Int? {
    if (size <= 0 || index !in 0 until size) return null
    val targetIndex = (index + delta).coerceIn(0, size - 1)
    return targetIndex.takeIf { it != index }
}
