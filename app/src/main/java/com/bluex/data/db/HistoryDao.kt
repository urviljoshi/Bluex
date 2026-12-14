package com.bluex.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(history: PlayHistoryEntity)

    @Query(
        """
        SELECT tracks.* FROM tracks
        INNER JOIN (
            SELECT trackId, MAX(playedAt) AS lastPlayed
            FROM play_history
            GROUP BY trackId
        ) recent ON tracks.id = recent.trackId
        WHERE tracks.missingSince IS NULL
        ORDER BY recent.lastPlayed DESC, tracks.id ASC
        LIMIT :limit
        """,
    )
    fun observeRecentlyPlayed(limit: Int = 20): Flow<List<TrackEntity>>

    @Query(
        """
        SELECT tracks.* FROM tracks
        INNER JOIN (
            SELECT trackId, COUNT(*) AS playCount, MAX(playedAt) AS lastPlayed
            FROM play_history
            GROUP BY trackId
        ) plays ON tracks.id = plays.trackId
        WHERE tracks.missingSince IS NULL
        ORDER BY plays.playCount DESC, plays.lastPlayed DESC, tracks.id ASC
        LIMIT :limit
        """,
    )
    fun observeMostPlayed(limit: Int = 20): Flow<List<TrackEntity>>
}
