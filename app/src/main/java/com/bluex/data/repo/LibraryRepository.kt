package com.bluex.data.repo

import com.bluex.data.model.Album
import com.bluex.data.model.Artist
import com.bluex.data.model.Folder
import com.bluex.data.model.SearchResult
import com.bluex.data.model.Track
import com.bluex.data.db.HistoryDao
import com.bluex.data.db.PlayHistoryEntity
import com.bluex.data.db.SearchHistoryDao
import com.bluex.data.db.SearchHistoryEntity
import com.bluex.data.db.toDomain
import com.bluex.data.scan.MediaStoreScanner
import com.bluex.data.scan.ScanResult
import com.bluex.data.source.LocalSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LibraryRepository @Inject constructor(
    private val localSource: LocalSource,
    private val scanner: MediaStoreScanner,
    private val searchHistoryDao: SearchHistoryDao,
    private val historyDao: HistoryDao,
) {
    val tracks: Flow<List<Track>> = localSource.songs()
    val albums: Flow<List<Album>> = localSource.albums()
    val artists: Flow<List<Artist>> = localSource.artists()
    val folders: Flow<List<Folder>> = localSource.folders()
    val recentlyPlayed: Flow<List<Track>> = historyDao.observeRecentlyPlayed()
        .map { rows -> rows.map { it.toDomain() } }
    val mostPlayed: Flow<List<Track>> = historyDao.observeMostPlayed()
        .map { rows -> rows.map { it.toDomain() } }
    val recentSearches: Flow<List<String>> = searchHistoryDao.observeRecentSearches()
        .map { rows -> rows.map { it.query } }
    val audioChanges: Flow<Unit> = scanner.audioChanges()

    suspend fun rescan(): ScanResult = scanner.scan()

    suspend fun search(query: String, persist: Boolean = false): SearchResult {
        val trimmed = query.trim()
        if (persist && trimmed.isNotBlank()) {
            searchHistoryDao.upsert(SearchHistoryEntity(trimmed, System.currentTimeMillis()))
        }
        return localSource.search(trimmed)
    }

    suspend fun rememberSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isNotBlank()) {
            searchHistoryDao.upsert(SearchHistoryEntity(trimmed, System.currentTimeMillis()))
        }
    }

    suspend fun removeRecentSearch(query: String) {
        searchHistoryDao.delete(query)
    }

    suspend fun recordPlayed(track: Track) {
        val trackId = track.id.toLongOrNull() ?: return
        historyDao.insert(PlayHistoryEntity(trackId = trackId, playedAt = System.currentTimeMillis()))
    }
}
