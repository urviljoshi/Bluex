package com.bluex.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bluex.data.model.Album
import com.bluex.data.model.Artist
import com.bluex.data.model.Folder
import com.bluex.data.model.Genre
import com.bluex.data.model.PlaybackState
import com.bluex.data.model.Playlist
import com.bluex.data.model.SearchResult
import com.bluex.data.model.SongSort
import com.bluex.data.model.Track
import com.bluex.data.model.albumTracks
import com.bluex.data.repo.LibraryRepository
import com.bluex.data.repo.PlaybackRepository
import com.bluex.data.repo.PlaylistRepository
import com.bluex.data.repo.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class BluexUiState(
    val hasAudioPermission: Boolean = false,
    val isScanning: Boolean = false,
    val scanProgressCount: Int? = null,
    val lastScanCount: Int? = null,
    val error: String? = null,
    val tracks: List<Track> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val folders: List<Folder> = emptyList(),
    val genres: List<Genre> = emptyList(),
    val recentlyPlayed: List<Track> = emptyList(),
    val mostPlayed: List<Track> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val likedTrackIds: Set<String> = emptySet(),
    val likedCount: Int = 0,
    val playback: PlaybackState = PlaybackState(),
    val searchQuery: String = "",
    val searchResult: SearchResult = SearchResult(),
    val recentSearches: List<String> = emptyList(),
    val isSearching: Boolean = false,
    val searchError: String? = null,
    val selectedPlaylist: Playlist? = null,
    val showingLikedSongs: Boolean = false,
    val playlistDetailTracks: List<Track> = emptyList(),
    val songSort: SongSort = SongSort.TITLE,
    val reduceMotion: Boolean = false,
) {
    val isEmptyLibrary: Boolean = tracks.isEmpty() && albums.isEmpty() && artists.isEmpty()
}

@HiltViewModel
class BluexViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val playbackRepository: PlaybackRepository,
    private val playlistRepository: PlaylistRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
) : ViewModel() {
    private val localState = MutableStateFlow(BluexUiState())
    private val playlistDetailTarget = MutableStateFlow<PlaylistDetailTarget?>(null)
    private var searchJob: Job? = null
    private var scanJob: Job? = null

    private data class PlaylistDetailTarget(
        val playlist: Playlist?,
        val likedSongs: Boolean,
    )
    private var mediaObserverJob: Job? = null

    /** One-off messages for a snackbar, such as a skipped unplayable file. */
    val messages: Flow<String> = playbackRepository.messages

    private data class LibrarySnapshot(
        val tracks: List<Track>,
        val albums: List<Album>,
        val artists: List<Artist>,
        val folders: List<Folder>,
        val genres: List<Genre>,
        val recentlyPlayed: List<Track>,
        val mostPlayed: List<Track>,
    )

    private data class FolderGenreSnapshot(
        val folders: List<Folder>,
        val genres: List<Genre>,
    )

    private data class HistorySnapshot(
        val recentlyPlayed: List<Track>,
        val mostPlayed: List<Track>,
    )

    private data class CollectionSnapshot(
        val playlists: List<Playlist>,
        val likedTrackIds: Set<String>,
        val likedCount: Int,
        val recentSearches: List<String>,
    )

    private data class DetailSnapshot(
        val target: PlaylistDetailTarget?,
        val tracks: List<Track>,
    )

    private data class PlaybackUiSnapshot(
        val playback: PlaybackState,
        val detail: DetailSnapshot,
        val songSort: SongSort,
        val reduceMotion: Boolean,
    )

    private val historySnapshot = combine(
        libraryRepository.recentlyPlayed,
        libraryRepository.mostPlayed,
    ) { recentlyPlayed, mostPlayed ->
        HistorySnapshot(recentlyPlayed, mostPlayed)
    }

    private val folderGenreSnapshot = combine(
        libraryRepository.folders,
        libraryRepository.genres,
    ) { folders, genres ->
        FolderGenreSnapshot(folders, genres)
    }

    private val librarySnapshot = combine(
        libraryRepository.tracks,
        libraryRepository.albums,
        libraryRepository.artists,
        folderGenreSnapshot,
        historySnapshot,
    ) { tracks, albums, artists, folderGenres, history ->
        LibrarySnapshot(
            tracks = tracks,
            albums = albums,
            artists = artists,
            folders = folderGenres.folders,
            genres = folderGenres.genres,
            recentlyPlayed = history.recentlyPlayed,
            mostPlayed = history.mostPlayed,
        )
    }

    private val collectionSnapshot = combine(
        playlistRepository.playlists,
        playlistRepository.likedTrackIds,
        playlistRepository.likedCount,
        libraryRepository.recentSearches,
    ) { playlists, likedTrackIds, likedCount, recentSearches ->
        CollectionSnapshot(playlists, likedTrackIds, likedCount, recentSearches)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val playlistDetailTracks = playlistDetailTarget
        .flatMapLatest { target ->
            when {
                target == null -> flowOf(emptyList())
                target.likedSongs -> playlistRepository.likedTracks
                target.playlist != null -> playlistRepository.playlistTracks(target.playlist)
                else -> flowOf(emptyList())
            }
        }

    private val detailSnapshot = combine(
        playlistDetailTarget,
        playlistDetailTracks,
    ) { target, tracks ->
        DetailSnapshot(target, tracks)
    }

    private val playbackUiSnapshot = combine(
        playbackRepository.playbackState,
        detailSnapshot,
        userPreferencesRepository.songSort,
        userPreferencesRepository.reduceMotion,
    ) { playback, detail, songSort, reduceMotion ->
        PlaybackUiSnapshot(playback, detail, songSort, reduceMotion)
    }

    val uiState: StateFlow<BluexUiState> = combine(
        localState,
        librarySnapshot,
        collectionSnapshot,
        playbackUiSnapshot,
    ) { local, library, collections, playbackUi ->
        local.copy(
            tracks = library.tracks,
            albums = library.albums,
            artists = library.artists,
            folders = library.folders,
            genres = library.genres,
            recentlyPlayed = library.recentlyPlayed,
            mostPlayed = library.mostPlayed,
            playlists = collections.playlists,
            likedTrackIds = collections.likedTrackIds,
            likedCount = collections.likedCount,
            recentSearches = collections.recentSearches,
            playback = playbackUi.playback,
            selectedPlaylist = playbackUi.detail.target?.playlist,
            showingLikedSongs = playbackUi.detail.target?.likedSongs == true,
            playlistDetailTracks = playbackUi.detail.tracks,
            songSort = playbackUi.songSort,
            reduceMotion = playbackUi.reduceMotion,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BluexUiState())

    fun setAudioPermission(granted: Boolean) {
        val wasGranted = localState.value.hasAudioPermission
        localState.value = audioPermissionState(localState.value, granted)
        if (granted) {
            if (!wasGranted) {
                rescan()
                restoreSavedQueue()
            }
            observeMediaChanges()
        } else if (!granted) {
            mediaObserverJob?.cancel()
            mediaObserverJob = null
            scanJob?.cancel()
            scanJob = null
        }
    }

    private fun restoreSavedQueue() {
        viewModelScope.launch {
            playbackRepository.restoreSavedQueue()
        }
    }

    @OptIn(FlowPreview::class)
    private fun observeMediaChanges() {
        if (!shouldStartMediaObserver(mediaObserverJob?.isActive == true)) return
        mediaObserverJob = viewModelScope.launch {
            // Copying an album fires one MediaStore change per file; scan once it settles.
            libraryRepository.audioChanges
                .debounce(MEDIA_CHANGE_DEBOUNCE_MS)
                .collect { rescan() }
        }
    }

    fun rescan() {
        if (!shouldStartScan(localState.value.hasAudioPermission, localState.value.isScanning, scanJob?.isActive == true)) {
            return
        }
        localState.value = localState.value.copy(isScanning = true, scanProgressCount = 0, error = null)
        scanJob = viewModelScope.launch {
            runCatching {
                libraryRepository.rescan { count ->
                    localState.value = localState.value.copy(scanProgressCount = count)
                }
            }
                .onSuccess { result ->
                    localState.value = if (result.completed) {
                        localState.value.copy(
                            isScanning = false,
                            scanProgressCount = null,
                            lastScanCount = result.count,
                            error = null,
                        )
                    } else {
                        localState.value.copy(
                            isScanning = false,
                            scanProgressCount = null,
                            error = "Could not read the device music library.",
                        )
                    }
                }
                .onFailure { throwable ->
                    if (throwable is CancellationException) throw throwable
                    localState.value = localState.value.copy(
                        isScanning = false,
                        scanProgressCount = null,
                        error = throwable.message ?: "Could not scan your music library.",
                    )
                }
        }
    }

    fun playAlbum(album: Album?, shuffled: Boolean = false) {
        album ?: return
        val tracks = uiState.value.tracks.albumTracks(album)
        val queue = if (shuffled) tracks.shuffled() else tracks
        playTracks(queue, 0)
    }

    fun playTrack(track: Track) {
        val target = singleTrackPlaybackTarget(uiState.value.tracks, track)
        playTracks(target.queue, target.index)
    }

    fun playTrackList(tracks: List<Track>, startIndex: Int = 0) {
        playTracks(tracks, startIndex)
    }

    fun playFolder(folder: Folder) {
        val tracks = uiState.value.tracks.filter { it.folderPath == folder.path }
        playTracks(tracks, 0)
    }

    fun playPause() = playbackRepository.playPause()
    fun next() {
        viewModelScope.launch {
            playbackRepository.next()
        }
    }

    fun previous() {
        viewModelScope.launch {
            playbackRepository.previous()
        }
    }
    fun seekTo(ms: Long) = playbackRepository.seekTo(ms)
    fun toggleShuffle() = playbackRepository.toggleShuffle()
    fun cycleRepeat() = playbackRepository.cycleRepeat()

    fun setSongSort(sort: SongSort) {
        userPreferencesRepository.setSongSort(sort)
    }

    fun setReduceMotion(enabled: Boolean) {
        userPreferencesRepository.setReduceMotion(enabled)
    }

    fun onSearchQueryChanged(query: String) {
        localState.value = localState.value.copy(searchQuery = query)
        searchJob?.cancel()
        if (query.isBlank()) {
            localState.value = clearedSearchState(localState.value, query)
            return
        }
        searchJob = viewModelScope.launch {
            localState.value = localState.value.copy(isSearching = true, searchError = null)
            delay(250)
            runCatching { libraryRepository.search(query, persist = false) }
                .onSuccess { result ->
                    if (localState.value.searchQuery != query) return@onSuccess
                    localState.value = localState.value.copy(
                        searchResult = result,
                        isSearching = false,
                        searchError = null,
                    )
                }
                .onFailure { throwable ->
                    if (throwable is CancellationException) throw throwable
                    if (localState.value.searchQuery != query) return@onFailure
                    localState.value = localState.value.copy(
                        searchResult = SearchResult(),
                        isSearching = false,
                        searchError = throwable.message ?: "Search failed.",
                    )
                }
        }
    }

    fun submitSearch(query: String = localState.value.searchQuery) {
        val trimmed = query.trim()
        searchJob?.cancel()
        if (trimmed.isBlank()) {
            localState.value = clearedSearchState(localState.value, trimmed)
            return
        }
        viewModelScope.launch {
            localState.value = localState.value.copy(searchQuery = trimmed, isSearching = true, searchError = null)
            runCatching {
                libraryRepository.rememberSearch(trimmed)
                libraryRepository.search(trimmed, persist = false)
            }.onSuccess { result ->
                if (localState.value.searchQuery != trimmed) return@onSuccess
                localState.value = localState.value.copy(
                    searchResult = result,
                    isSearching = false,
                    searchError = null,
                )
            }.onFailure { throwable ->
                if (throwable is CancellationException) throw throwable
                if (localState.value.searchQuery != trimmed) return@onFailure
                localState.value = localState.value.copy(
                    searchResult = SearchResult(),
                    isSearching = false,
                    searchError = throwable.message ?: "Search failed.",
                )
            }
        }
    }

    fun removeRecentSearch(query: String) {
        viewModelScope.launch {
            libraryRepository.removeRecentSearch(query)
        }
    }

    fun createPlaylist(name: String) {
        viewModelScope.launch {
            playlistRepository.create(name)
        }
    }

    fun deletePlaylist(playlist: Playlist) {
        viewModelScope.launch {
            playlistRepository.delete(playlist.id)
        }
    }

    fun renamePlaylist(playlist: Playlist, name: String) {
        viewModelScope.launch {
            playlistRepository.rename(playlist.id, name)
        }
    }

    fun toggleLike(track: Track) {
        viewModelScope.launch {
            playlistRepository.toggleLike(track)
        }
    }

    fun addTrackToPlaylist(playlist: Playlist, track: Track) {
        viewModelScope.launch {
            playlistRepository.addTrackToPlaylist(playlist, track)
        }
    }

    fun playNext(track: Track) {
        viewModelScope.launch {
            playbackRepository.playNext(track)
        }
    }

    fun addToQueue(track: Track) {
        viewModelScope.launch {
            playbackRepository.addToQueue(track)
        }
    }

    fun openPlaylistDetail(playlist: Playlist) {
        playlistDetailTarget.value = PlaylistDetailTarget(playlist = playlist, likedSongs = false)
    }

    fun openLikedSongs() {
        playlistDetailTarget.value = PlaylistDetailTarget(playlist = null, likedSongs = true)
    }

    fun closePlaylistDetail() {
        playlistDetailTarget.value = null
    }

    fun playPlaylistDetail(startIndex: Int = 0) {
        playTracks(uiState.value.playlistDetailTracks, startIndex)
    }

    fun shufflePlaylistDetail() {
        playTracks(uiState.value.playlistDetailTracks.shuffled(), 0)
    }

    fun removeFromPlaylistDetail(track: Track) {
        val state = uiState.value
        viewModelScope.launch {
            if (state.showingLikedSongs) {
                playlistRepository.unlike(track)
            } else {
                state.selectedPlaylist?.let { playlistRepository.removeTrackFromPlaylist(it, track) }
            }
        }
    }

    fun movePlaylistDetailTrack(track: Track, delta: Int) {
        val playlist = uiState.value.selectedPlaylist ?: return
        viewModelScope.launch {
            playlistRepository.moveTrack(playlist, track, delta)
        }
    }

    fun playQueueIndex(index: Int) = playbackRepository.skipToQueueIndex(index)

    fun removeQueueItem(index: Int) {
        viewModelScope.launch {
            playbackRepository.removeQueueItem(index)
        }
    }

    fun moveQueueItem(index: Int, delta: Int) {
        viewModelScope.launch {
            playbackRepository.moveQueueItem(index, delta)
        }
    }

    private fun playTracks(tracks: List<Track>, startIndex: Int) {
        if (tracks.isEmpty()) return
        viewModelScope.launch {
            val boundedIndex = startIndex.coerceIn(0, tracks.lastIndex)
            playbackRepository.play(tracks, boundedIndex)
        }
    }
}

private const val MEDIA_CHANGE_DEBOUNCE_MS = 2_000L

internal fun shouldStartScan(hasAudioPermission: Boolean, isScanning: Boolean, scanJobActive: Boolean): Boolean {
    return hasAudioPermission && !isScanning && !scanJobActive
}

internal fun shouldStartMediaObserver(mediaObserverJobActive: Boolean): Boolean {
    return !mediaObserverJobActive
}

internal fun audioPermissionState(state: BluexUiState, granted: Boolean): BluexUiState {
    return if (granted) {
        state.copy(hasAudioPermission = true)
    } else {
        state.copy(
            hasAudioPermission = false,
            isScanning = false,
            scanProgressCount = null,
        )
    }
}

internal fun clearedSearchState(state: BluexUiState, query: String): BluexUiState {
    return state.copy(
        searchQuery = query,
        searchResult = SearchResult(),
        isSearching = false,
        searchError = null,
    )
}

data class PlaybackTarget(
    val queue: List<Track>,
    val index: Int,
)

internal fun singleTrackPlaybackTarget(libraryTracks: List<Track>, track: Track): PlaybackTarget {
    val libraryIndex = libraryTracks.indexOfFirst { it.id == track.id }
    return if (libraryIndex >= 0) {
        PlaybackTarget(queue = libraryTracks, index = libraryIndex)
    } else {
        PlaybackTarget(queue = listOf(track), index = 0)
    }
}
