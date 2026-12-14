package com.bluex.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface LikedDao {
    @Query("SELECT * FROM liked")
    fun observeLiked(): Flow<List<LikedEntity>>

    @Query(
        """
        SELECT tracks.* FROM tracks
        INNER JOIN liked ON tracks.id = liked.trackId
        WHERE tracks.missingSince IS NULL
        ORDER BY liked.likedAt DESC, tracks.id ASC
        """,
    )
    fun observeLikedTracks(): Flow<List<TrackEntity>>

    @Query("SELECT trackId FROM liked")
    fun observeLikedIds(): Flow<List<Long>>

    @Query("SELECT COUNT(*) FROM liked INNER JOIN tracks ON tracks.id = liked.trackId WHERE tracks.missingSince IS NULL")
    fun observeLikedCount(): Flow<Int>

    @Upsert
    suspend fun upsert(liked: LikedEntity)

    @Query("DELETE FROM liked WHERE trackId = :trackId")
    suspend fun delete(trackId: Long)

    @Query("SELECT EXISTS(SELECT 1 FROM liked WHERE trackId = :trackId)")
    suspend fun isLiked(trackId: Long): Boolean
}
