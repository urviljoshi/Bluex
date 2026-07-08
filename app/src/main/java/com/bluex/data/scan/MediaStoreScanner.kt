package com.bluex.data.scan

import android.annotation.SuppressLint
import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import com.bluex.data.db.TrackDao
import com.bluex.data.db.TrackEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class ScanResult(
    val count: Int,
    val completed: Boolean,
)

@Singleton
class MediaStoreScanner @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val trackDao: TrackDao,
) {
    fun audioChanges(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        context.contentResolver.registerContentObserver(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            true,
            observer,
        )
        awaitClose {
            context.contentResolver.unregisterContentObserver(observer)
        }
    }

    @SuppressLint("InlinedApi")
    suspend fun scan(): ScanResult = withContext(Dispatchers.IO) {
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ARTIST,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.ALBUM_ID,
        )
        val rows = mutableListOf<TrackEntity>()
        val cursor = context.contentResolver.query(
            collection,
            projection,
            "${MediaStore.Audio.Media.IS_MUSIC} != 0",
            null,
            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC",
        ) ?: return@withContext ScanResult(count = rows.size, completed = false)
        cursor.use {
            while (cursor.moveToNext()) {
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID))
                val trackNoRaw = cursor.getIntOrDefault(MediaStore.Audio.Media.TRACK)
                val path = cursor.getStringOrNull(MediaStore.Audio.Media.DATA).orEmpty()
                val albumId = cursor.getLongOrDefault(MediaStore.Audio.Media.ALBUM_ID)
                rows += TrackEntity(
                    id = id,
                    uri = ContentUris.withAppendedId(collection, id).toString(),
                    title = cursor.getStringOrNull(MediaStore.Audio.Media.TITLE) ?: "Unknown title",
                    artist = cursor.getStringOrNull(MediaStore.Audio.Media.ARTIST) ?: "Unknown artist",
                    album = cursor.getStringOrNull(MediaStore.Audio.Media.ALBUM) ?: "Unknown album",
                    albumArtist = cursor.getStringOrNull(MediaStore.Audio.Media.ALBUM_ARTIST),
                    trackNo = if (trackNoRaw > 1000) trackNoRaw % 1000 else trackNoRaw,
                    discNo = if (trackNoRaw > 1000) trackNoRaw / 1000 else 1,
                    durationMs = cursor.getLongOrDefault(MediaStore.Audio.Media.DURATION),
                    year = cursor.getIntOrNull(MediaStore.Audio.Media.YEAR),
                    genre = null,
                    artworkUri = albumId
                        .takeIf { it > 0L }
                        ?.let { "content://media/external/audio/albumart/$it" },
                    folderPath = path.substringBeforeLast('/', missingDelimiterValue = ""),
                    dateAdded = cursor.getLongOrDefault(MediaStore.Audio.Media.DATE_ADDED),
                    size = cursor.getLongOrDefault(MediaStore.Audio.Media.SIZE),
                )
            }
        }
        val scannedIds = rows.map { it.id }.toSet()
        val staleIds = trackDao.allIds().filterNot { it in scannedIds }
        if (rows.isNotEmpty()) trackDao.upsertAll(rows)
        if (staleIds.isNotEmpty()) trackDao.deleteIds(staleIds)
        ScanResult(count = rows.size, completed = true)
    }

    private fun android.database.Cursor.getIntOrNull(columnName: String): Int? {
        val index = getColumnIndex(columnName)
        return if (index >= 0 && !isNull(index)) getInt(index) else null
    }

    private fun android.database.Cursor.getIntOrDefault(columnName: String, defaultValue: Int = 0): Int {
        val index = getColumnIndex(columnName)
        return if (index >= 0 && !isNull(index)) getInt(index) else defaultValue
    }

    private fun android.database.Cursor.getLongOrDefault(columnName: String, defaultValue: Long = 0L): Long {
        val index = getColumnIndex(columnName)
        return if (index >= 0 && !isNull(index)) getLong(index) else defaultValue
    }

    private fun android.database.Cursor.getStringOrNull(columnName: String): String? {
        val index = getColumnIndex(columnName)
        return if (index >= 0 && !isNull(index)) getString(index) else null
    }
}
