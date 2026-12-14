package com.bluex.data.repo

import com.bluex.data.db.PlaylistDao
import com.bluex.data.db.PlaylistEntity
import com.bluex.data.db.PlaylistTrackCrossRef
import com.bluex.data.db.LikedDao
import com.bluex.data.db.LikedEntity
import com.bluex.data.db.NoTransactionRunner
import com.bluex.data.db.TransactionRunner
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
    private val transaction: TransactionRunner,
) {
    /** For tests: runs without a database transaction. */
    internal constructor(playlistDao: PlaylistDao, likedDao: LikedDao) :
        this(playlistDao, likedDao, NoTransactionRunner)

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
        val trimmed = normalizedPlaylistName(name) ?: return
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
        val trimmed = normalizedPlaylistName(name) ?: return
        val currentName = playlistDao.playlistName(playlistId) ?: return
        if (normalizedPlaylistName(currentName) == trimmed) return
        playlistDao.rename(playlistId, trimmed, System.currentTimeMillis())
    }

    suspend fun delete(id: String) {
        val playlistId = id.toLongOrNull() ?: return
        playlistDao.delete(playlistId)
    }

    suspend fun toggleLike(track: Track) {
        val trackId = track.id.toLongOrNull() ?: return
        transaction {
            if (likedDao.isLiked(trackId)) {
                likedDao.delete(trackId)
            } else {
                likedDao.upsert(LikedEntity(trackId, System.currentTimeMillis()))
            }
        }
    }

    suspend fun unlike(track: Track) {
        val trackId = track.id.toLongOrNull() ?: return
        likedDao.delete(trackId)
    }

    suspend fun addTrackToPlaylist(playlist: Playlist, track: Track) {
        val playlistId = playlist.id.toLongOrNull() ?: return
        val trackId = track.id.toLongOrNull() ?: return
        transaction {
            if (playlistDao.containsTrack(playlistId, trackId)) return@transaction
            if (playlistDao.maxPosition(playlistId) == Int.MAX_VALUE) {
                compactPositions(playlistId)
            }
            playlistDao.upsertCrossRef(
                PlaylistTrackCrossRef(
                    playlistId = playlistId,
                    trackId = trackId,
                    position = nextPlaylistPosition(playlistDao.maxPosition(playlistId)),
                ),
            )
            playlistDao.touch(playlistId, System.currentTimeMillis())
        }
    }

    suspend fun removeTrackFromPlaylist(playlist: Playlist, track: Track) {
        val playlistId = playlist.id.toLongOrNull() ?: return
        val trackId = track.id.toLongOrNull() ?: return
        transaction {
            val removed = playlistDao.removeTrack(playlistId, trackId)
            if (removed == 0) return@transaction
            compactPositions(playlistId)
            playlistDao.touch(playlistId, System.currentTimeMillis())
        }
    }

    suspend fun moveTrack(playlist: Playlist, track: Track, delta: Int) {
        val playlistId = playlist.id.toLongOrNull() ?: return
        val trackId = track.id.toLongOrNull() ?: return
        transaction {
            val refs = playlistRefsInDisplayOrder(playlistDao.orderedRefs(playlistId))
            val index = refs.indexOfFirst { it.trackId == trackId }
            val targetIndex = movePlaylistTargetIndex(refs.size, index, delta) ?: return@transaction
            val orderedRefs = if (playlistRefsNeedCompaction(refs)) {
                compactPositions(playlistId)
                playlistRefsInDisplayOrder(playlistDao.orderedRefs(playlistId))
            } else {
                refs
            }
            val current = orderedRefs[index]
            val target = orderedRefs[targetIndex]
            playlistDao.updatePosition(playlistId, current.trackId, target.position)
            playlistDao.updatePosition(playlistId, target.trackId, current.position)
            playlistDao.touch(playlistId, System.currentTimeMillis())
        }
    }

    private suspend fun compactPositions(playlistId: Long) {
        playlistRefsInDisplayOrder(playlistDao.orderedRefs(playlistId)).forEachIndexed { index, ref ->
            if (ref.position != index) {
                playlistDao.updatePosition(playlistId, ref.trackId, index)
            }
        }
    }
}

internal fun movePlaylistTargetIndex(size: Int, index: Int, delta: Int): Int? {
    if (size <= 0 || index !in 0 until size) return null
    val targetIndex = (index.toLong() + delta.toLong())
        .coerceIn(0L, (size - 1).toLong())
        .toInt()
    return targetIndex.takeIf { it != index }
}

internal fun nextPlaylistPosition(maxPosition: Int): Int {
    return (maxPosition.toLong() + 1L)
        .coerceIn(0L, Int.MAX_VALUE.toLong())
        .toInt()
}

internal fun normalizedPlaylistName(name: String): String? {
    return name.trim().takeIf { it.isNotBlank() }
}

internal fun playlistRefsInDisplayOrder(refs: List<PlaylistTrackCrossRef>): List<PlaylistTrackCrossRef> {
    return refs.sortedWith(
        compareBy<PlaylistTrackCrossRef> { it.position }
            .thenBy { it.trackId },
    )
}

internal fun playlistRefsNeedCompaction(refs: List<PlaylistTrackCrossRef>): Boolean {
    return playlistRefsInDisplayOrder(refs).withIndex().any { (index, ref) -> ref.position != index }
}
