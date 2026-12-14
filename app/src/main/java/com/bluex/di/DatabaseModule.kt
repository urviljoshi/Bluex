package com.bluex.di

import android.content.Context
import androidx.room.Room
import com.bluex.data.db.BluexDatabase
import com.bluex.data.db.MIGRATION_1_2
import com.bluex.data.db.MIGRATION_2_3
import com.bluex.data.db.MIGRATION_3_4
import com.bluex.data.db.MIGRATION_4_5
import com.bluex.data.db.TransactionRunner
import androidx.room.withTransaction
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): BluexDatabase {
        return Room.databaseBuilder(context, BluexDatabase::class.java, "bluex.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
            .fallbackToDestructiveMigration(false)
            .build()
    }

    @Provides
    fun provideTrackDao(database: BluexDatabase) = database.trackDao()

    @Provides
    fun providePlaylistDao(database: BluexDatabase) = database.playlistDao()

    @Provides
    fun provideHistoryDao(database: BluexDatabase) = database.historyDao()

    @Provides
    fun provideLikedDao(database: BluexDatabase) = database.likedDao()

    @Provides
    fun provideSearchHistoryDao(database: BluexDatabase) = database.searchHistoryDao()

    @Provides
    fun provideSavedQueueDao(database: BluexDatabase) = database.savedQueueDao()

    @Provides
    fun provideLibrarySyncDao(database: BluexDatabase) = database.librarySyncDao()

    @Provides
    @Singleton
    fun provideTransactionRunner(database: BluexDatabase): TransactionRunner = object : TransactionRunner {
        override suspend fun <R> invoke(block: suspend () -> R): R = database.withTransaction(block)
    }
}
