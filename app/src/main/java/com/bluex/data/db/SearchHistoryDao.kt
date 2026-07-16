package com.bluex.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC, query COLLATE NOCASE ASC LIMIT 10")
    fun observeRecentSearches(): Flow<List<SearchHistoryEntity>>

    @Upsert
    suspend fun upsert(search: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE LOWER(TRIM(query)) = LOWER(TRIM(:query))")
    suspend fun delete(query: String)

    @Query("DELETE FROM search_history")
    suspend fun clear()
}
