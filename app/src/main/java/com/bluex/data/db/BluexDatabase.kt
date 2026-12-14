package com.bluex.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        TrackEntity::class,
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class,
        PlayHistoryEntity::class,
        LikedEntity::class,
        SearchHistoryEntity::class,
        SavedQueueItemEntity::class,
        SavedQueueStateEntity::class,
    ],
    version = 5,
    exportSchema = true,
)
abstract class BluexDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun historyDao(): HistoryDao
    abstract fun likedDao(): LikedDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun savedQueueDao(): SavedQueueDao
    abstract fun librarySyncDao(): LibrarySyncDao
}
