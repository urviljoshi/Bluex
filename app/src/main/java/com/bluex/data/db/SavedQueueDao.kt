package com.bluex.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert

@Dao
abstract class SavedQueueDao {
    @Transaction
    open suspend fun saveQueue(items: List<SavedQueueItemEntity>, state: SavedQueueStateEntity) {
        clearItems()
        insertItems(items)
        upsertState(state)
    }

    /** Saves only the position/index/modes row; use when the queue items have not changed. */
    open suspend fun saveState(state: SavedQueueStateEntity) {
        upsertState(state)
    }

    @Transaction
    open suspend fun clearQueue() {
        clearItems()
        clearState()
    }

    @Query(
        """
        SELECT tracks.* FROM tracks
        INNER JOIN saved_queue_items ON tracks.id = saved_queue_items.trackId
        WHERE tracks.missingSince IS NULL
        ORDER BY saved_queue_items.position ASC
        """,
    )
    abstract suspend fun queueTracks(): List<TrackEntity>

    @Query("SELECT * FROM saved_queue_state WHERE id = 0")
    abstract suspend fun queueState(): SavedQueueStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertItems(items: List<SavedQueueItemEntity>)

    @Upsert
    protected abstract suspend fun upsertState(state: SavedQueueStateEntity)

    @Query("DELETE FROM saved_queue_items")
    protected abstract suspend fun clearItems()

    @Query("DELETE FROM saved_queue_state")
    protected abstract suspend fun clearState()
}
