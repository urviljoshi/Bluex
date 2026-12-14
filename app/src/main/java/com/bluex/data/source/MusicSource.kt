package com.bluex.data.source

import androidx.media3.common.MediaItem
import com.bluex.data.model.Album
import com.bluex.data.model.Artist
import com.bluex.data.model.SearchResult
import com.bluex.data.model.Track
import kotlinx.coroutines.flow.Flow

enum class SourceId {
    LOCAL,
    SUBSONIC,
}

interface MusicSource {
    val id: SourceId
    fun songs(): Flow<List<Track>>
    fun albums(): Flow<List<Album>>
    fun artists(): Flow<List<Artist>>
    suspend fun search(query: String): SearchResult
    /** Builds a playable item from an already-loaded track; must not touch the database. */
    fun mediaItem(track: Track): MediaItem
}
