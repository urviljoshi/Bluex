package com.bluex.data.scan

import android.annotation.SuppressLint
import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import com.bluex.data.db.LibrarySyncDao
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

data class ParsedTrackNumber(
    val trackNo: Int,
    val discNo: Int,
)

@Singleton
class MediaStoreScanner @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val librarySyncDao: LibrarySyncDao,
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
    suspend fun scan(onProgress: (Int) -> Unit = {}): ScanResult = withContext(Dispatchers.IO) {
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val genresByAudioId = runCatching { loadGenresByAudioId() }.getOrDefault(emptyMap())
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
            mediaStoreAudioSortOrder(),
        ) ?: return@withContext ScanResult(count = rows.size, completed = false)
        cursor.use {
            while (cursor.moveToNext()) {
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID))
                val trackNoRaw = cursor.getIntOrDefault(MediaStore.Audio.Media.TRACK)
                val trackNumber = parseMediaStoreTrackNumber(trackNoRaw)
                val path = cursor.getStringOrNull(MediaStore.Audio.Media.DATA).orEmpty()
                val albumId = cursor.getLongOrDefault(MediaStore.Audio.Media.ALBUM_ID)
                rows += TrackEntity(
                    id = id,
                    uri = ContentUris.withAppendedId(collection, id).toString(),
                    title = mediaTextOrUnknown(cursor.getStringOrNull(MediaStore.Audio.Media.TITLE), "Unknown title"),
                    artist = mediaTextOrUnknown(cursor.getStringOrNull(MediaStore.Audio.Media.ARTIST), "Unknown artist"),
                    album = mediaTextOrUnknown(cursor.getStringOrNull(MediaStore.Audio.Media.ALBUM), "Unknown album"),
                    albumArtist = optionalMediaText(cursor.getStringOrNull(MediaStore.Audio.Media.ALBUM_ARTIST)),
                    trackNo = trackNumber.trackNo,
                    discNo = trackNumber.discNo,
                    durationMs = mediaNonNegativeLong(cursor.getLongOrDefault(MediaStore.Audio.Media.DURATION)),
                    year = mediaYearOrNull(cursor.getIntOrNull(MediaStore.Audio.Media.YEAR)),
                    genre = genresByAudioId[id],
                    artworkUri = albumArtworkUri(albumId, Build.VERSION.SDK_INT),
                    filePath = path,
                    folderPath = path.substringBeforeLast('/', missingDelimiterValue = ""),
                    dateAdded = mediaNonNegativeLong(cursor.getLongOrDefault(MediaStore.Audio.Media.DATE_ADDED)),
                    size = mediaNonNegativeLong(cursor.getLongOrDefault(MediaStore.Audio.Media.SIZE)),
                )
                if (rows.size == 1 || rows.size % 25 == 0) {
                    onProgress(rows.size)
                }
            }
        }
        onProgress(rows.size)
        librarySyncDao.applyScan(rows, now = System.currentTimeMillis())
        ScanResult(count = rows.size, completed = true)
    }

    @Suppress("DEPRECATION")
    private fun loadGenresByAudioId(): Map<Long, String> {
        val genresByAudioId = mutableMapOf<Long, String>()
        val genreCursor = context.contentResolver.query(
            MediaStore.Audio.Genres.EXTERNAL_CONTENT_URI,
            arrayOf(MediaStore.Audio.Genres._ID, MediaStore.Audio.Genres.NAME),
            null,
            null,
            null,
        ) ?: return emptyMap()
        genreCursor.use { genres ->
            while (genres.moveToNext()) {
                val genreId = genres.getLongOrDefault(MediaStore.Audio.Genres._ID)
                val genreName = mediaGenreOrNull(genres.getStringOrNull(MediaStore.Audio.Genres.NAME))
                    ?: continue
                val membersUri = MediaStore.Audio.Genres.Members.getContentUri("external", genreId)
                context.contentResolver.query(
                    membersUri,
                    arrayOf(MediaStore.Audio.Genres.Members.AUDIO_ID),
                    null,
                    null,
                    null,
                )?.use { members ->
                    while (members.moveToNext()) {
                        val audioId = members.getLongOrDefault(MediaStore.Audio.Genres.Members.AUDIO_ID)
                        if (audioId > 0L && audioId !in genresByAudioId) {
                            genresByAudioId[audioId] = genreName
                        }
                    }
                }
            }
        }
        return genresByAudioId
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

/**
 * Album art URI for an album id. On Android 10+ the `audio/albums/<id>` form lets Coil ask
 * MediaStore for a sized thumbnail (it reads embedded art too); the legacy `albumart` path
 * is unreliable there but is the only one that serves images on older versions.
 */
internal fun albumArtworkUri(albumId: Long, sdkInt: Int): String? {
    if (albumId <= 0L) return null
    return if (sdkInt >= 29) {
        "content://media/external/audio/albums/$albumId"
    } else {
        "content://media/external/audio/albumart/$albumId"
    }
}

internal fun parseMediaStoreTrackNumber(raw: Int): ParsedTrackNumber {
    if (raw <= 0) return ParsedTrackNumber(trackNo = 0, discNo = 1)
    if (raw < 1000) return ParsedTrackNumber(trackNo = raw, discNo = 1)
    return ParsedTrackNumber(
        trackNo = raw % 1000,
        discNo = (raw / 1000).coerceAtLeast(1),
    )
}

internal fun mediaTextOrUnknown(value: String?, fallback: String): String {
    return optionalMediaText(value) ?: fallback
}

internal fun optionalMediaText(value: String?): String? {
    return value
        ?.trim()
        ?.takeIf { it.isNotEmpty() && !it.equals(MEDIASTORE_UNKNOWN_TEXT, ignoreCase = true) }
}

internal fun mediaGenreOrNull(value: String?): String? {
    return optionalMediaText(value)
}

internal fun mediaYearOrNull(value: Int?): Int? {
    return value?.takeIf { it > 0 }
}

internal fun mediaNonNegativeLong(value: Long): Long {
    return value.coerceAtLeast(0L)
}

@SuppressLint("InlinedApi")
internal fun mediaStoreAudioSortOrder(): String {
    return listOf(
        "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC",
        "${MediaStore.Audio.Media.ARTIST} COLLATE NOCASE ASC",
        "${MediaStore.Audio.Media.ALBUM} COLLATE NOCASE ASC",
        "${MediaStore.Audio.Media._ID} ASC",
    ).joinToString(", ")
}

private const val MEDIASTORE_UNKNOWN_TEXT = "<unknown>"
