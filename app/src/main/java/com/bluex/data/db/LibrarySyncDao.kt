package com.bluex.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert

data class ExistingTrackRow(
    val id: Long,
    val filePath: String,
    val missingSince: Long?,
)

data class LibrarySyncPlan(
    /** Old track id -> new track id, for files MediaStore re-indexed under a new id. */
    val relinks: Map<Long, Long>,
    /** Tracks not found by this scan that were not already marked missing. */
    val newlyMissingIds: List<Long>,
)

/**
 * Decides how a MediaStore scan changes the library without losing user data.
 *
 * Tracks are never deleted because a scan did not see them: an unmounted SD card or a
 * MediaStore rebuild would otherwise cascade-delete likes, playlist entries and history.
 * Instead they are marked missing, and a file that comes back under a new id is re-linked
 * to its old row by file path.
 */
internal fun planLibrarySync(existing: List<ExistingTrackRow>, scanned: List<TrackEntity>): LibrarySyncPlan {
    val scannedIds = scanned.mapTo(HashSet(scanned.size)) { it.id }
    val existingIds = existing.mapTo(HashSet(existing.size)) { it.id }
    val goneByPath = existing
        .filter { it.id !in scannedIds && it.filePath.isNotEmpty() }
        .groupBy { it.filePath }
    val relinks = linkedMapOf<Long, Long>()
    for (row in scanned) {
        if (row.id in existingIds || row.filePath.isEmpty()) continue
        val previous = goneByPath[row.filePath]?.firstOrNull { it.id !in relinks } ?: continue
        relinks[previous.id] = row.id
    }
    val newlyMissing = existing
        .filter { it.id !in scannedIds && it.id !in relinks && it.missingSince == null }
        .map { it.id }
    return LibrarySyncPlan(relinks = relinks, newlyMissingIds = newlyMissing)
}

@Dao
abstract class LibrarySyncDao {
    /** Applies one scan atomically: upsert found tracks, re-link moved ids, mark the rest missing. */
    @Transaction
    open suspend fun applyScan(scanned: List<TrackEntity>, now: Long) {
        val plan = planLibrarySync(existingRows(), scanned)
        scanned.chunked(SQL_BATCH).forEach { upsertTracks(it) }
        plan.relinks.forEach { (oldId, newId) ->
            relinkLiked(oldId, newId)
            relinkPlaylistTracks(oldId, newId)
            relinkHistory(oldId, newId)
            relinkSavedQueue(oldId, newId)
            deleteTrack(oldId)
        }
        plan.newlyMissingIds.chunked(SQL_BATCH).forEach { markMissing(it, now) }
    }

    @Query("SELECT id, filePath, missingSince FROM tracks")
    protected abstract suspend fun existingRows(): List<ExistingTrackRow>

    @Upsert
    protected abstract suspend fun upsertTracks(tracks: List<TrackEntity>)

    @Query("UPDATE OR IGNORE liked SET trackId = :newId WHERE trackId = :oldId")
    protected abstract suspend fun relinkLiked(oldId: Long, newId: Long)

    @Query("UPDATE OR IGNORE playlist_tracks SET trackId = :newId WHERE trackId = :oldId")
    protected abstract suspend fun relinkPlaylistTracks(oldId: Long, newId: Long)

    @Query("UPDATE play_history SET trackId = :newId WHERE trackId = :oldId")
    protected abstract suspend fun relinkHistory(oldId: Long, newId: Long)

    @Query("UPDATE saved_queue_items SET trackId = :newId WHERE trackId = :oldId")
    protected abstract suspend fun relinkSavedQueue(oldId: Long, newId: Long)

    @Query("DELETE FROM tracks WHERE id = :id")
    protected abstract suspend fun deleteTrack(id: Long)

    @Query("UPDATE tracks SET missingSince = :now WHERE id IN (:ids)")
    protected abstract suspend fun markMissing(ids: List<Long>, now: Long)

    private companion object {
        // Stay under SQLite's bound-variable limit (999 on older Android versions).
        const val SQL_BATCH = 500
    }
}
