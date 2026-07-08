package com.bluex.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bluex.data.model.Album
import com.bluex.data.model.Artist
import com.bluex.data.model.Folder
import com.bluex.data.model.PlaybackState
import com.bluex.data.model.Playlist
import com.bluex.data.model.SearchResult
import com.bluex.data.model.SongSort
import com.bluex.data.model.Track
import com.bluex.data.repo.LibraryRepository
import com.bluex.data.repo.PlaybackRepository
import com.bluex.data.repo.PlaylistRepository
import com.bluex.data.repo.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
    val lastScanCount: Int? = null,
    val error: String? = null,
    val tracks: List<Track> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val folders: List<Folder> = emptyList(),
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
    val selectedPlaylist: Playlist? = null,
    val showingLikedSongs: Boolean = false,
    val playlistDetailTracks: List<Track> = emptyList(),
    val songSort: SongSort = SongSort.TITLE,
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

    private data class PlaylistDetailTarget(
        val playlist: Playlist?,
        val likedSongs: Boolean,
    )
    private var mediaObserverJob: Job? = null

    private data class LibrarySnapshot(
        val tracks: List<Track>,
        val albums: List<Album>,
        val artists: List<Artist>,
        val folders: List<Folder>,
        val recentlyPlayed: List<Track>,
        val mostPlayed: List<Track>,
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
    )

    private val historySnapshot = combine(
        libraryRepository.recentlyPlayed,
        libraryRepository.mostPlayed,
    ) { recentlyPlayed, mostPlayed ->
        HistorySnapshot(recentlyPlayed, mostPlayed)
    }

    private val librarySnapshot = combine(
        libraryRepository.tracks,
        libraryRepository.albums,
        libraryRepository.artists,
        libraryRepository.folders,
        historySnapshot,
    ) { tracks, albums, artists, folders, history ->
        LibrarySnapshot(tracks, albums, artists, folders, history.recentlyPlayed, history.mostPlayed)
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
    ) { playback, detail, songSort ->
        PlaybackUiSnapshot(playback, detail, songSort)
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
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BluexUiState())

    fun setAudioPermission(granted: Boolean) {
        val wasGranted = localState.value.hasAudioPermission
        localState.value = localState.value.copy(hasAudioPermission = granted)
        if (granted && !wasGranted) {
            rescan()
            observeMediaChanges()
            restoreSavedQueue()
        } else if (!granted) {
            mediaObserverJob?.cancel()
            mediaObserverJob = null
        }
    }

    private fun restoreSavedQueue() {
        viewModelScope.launch {
            playbackRepository.restoreSavedQueue()
        }
    }

    private fun observeMediaChanges() {
        if (mediaObserverJob != null) return
        mediaObserverJob = viewModelScope.launch {
            libraryRepository.audioChanges.collect {
                delay(1_000)
                rescan()
            }
        }
    }

    fun rescan() {
        if (!localState.value.hasAudioPermission || localState.value.isScanning) return
        viewModelScope.launch {
            localState.value = localState.value.copy(isScanning = true, error = null)
            runCatching { libraryRepository.rescan() }
                .onSuccess { result ->
                    localState.value = if (result.completed) {
                        localState.value.copy(
                            isScanning = false,
                            lastScanCount = result.count,
                            error = null,
                        )
                    } else {
                        localState.value.copy(
                            isScanning = false,
                            error = "Could not read the device music library.",
                        )
                    }
                }
                .onFailure { throwable ->
                    localState.value = localState.value.copy(
                        isScanning = false,
                        error = throwable.message ?: "Could not scan your music library.",
                    )
                }
        }
    }

    fun playAlbum(album: Album?, shuffled: Boolean = false) {
        album ?: return
        val tracks = uiState.value.tracks.filter { it.matchesAlbum(album) }
        val queue = if (shuffled) tracks.shuffled() else tracks
        playTracks(queue, 0)
    }

    fun playTrack(track: Track) {
        val queue = uiState.value.tracks.ifEmpty { listOf(track) }
        val index = queue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        playTracks(queue, index)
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

    fun onSearchQueryChanged(query: String) {
        localState.value = localState.value.copy(searchQuery = query)
        searchJob?.cancel()
        if (query.isBlank()) {
            localState.value = localState.value.copy(searchResult = SearchResult(), isSearching = false)
            return
        }
        searchJob = viewModelScope.launch {
            localState.value = localState.value.copy(isSearching = true)
            delay(250)
            runCatching { libraryRepository.search(query, persist = false) }
                .onSuccess { result ->
                    if (localState.value.searchQuery != query) return@onSuccess
                    localState.value = localState.value.copy(
                        searchResult = result,
                        isSearching = false,
                        error = null,
                    )
                }
                .onFailure { throwable ->
                    if (throwable is CancellationException) throw throwable
                    if (localState.value.searchQuery != query) return@onFailure
                    localState.value = localState.value.copy(
                        searchResult = SearchResult(),
                        isSearching = false,
                        error = throwable.message ?: "Search failed.",
                    )
                }
        }
    }

    fun submitSearch(query: String = localState.value.searchQuery) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return
        searchJob?.cancel()
        viewModelScope.launch {
            localState.value = localState.value.copy(searchQuery = trimmed, isSearching = true)
            runCatching {
                libraryRepository.rememberSearch(trimmed)
                libraryRepository.search(trimmed, persist = false)
            }.onSuccess { result ->
                if (localState.value.searchQuery != trimmed) return@onSuccess
                localState.value = localState.value.copy(
                    searchResult = result,
                    isSearching = false,
                    error = null,
                )
            }.onFailure { throwable ->
                if (throwable is CancellationException) throw throwable
                if (localState.value.searchQuery != trimmed) return@onFailure
                localState.value = localState.value.copy(
                    searchResult = SearchResult(),
                    isSearching = false,
                    error = throwable.message ?: "Search failed.",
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
                playlistRepository.toggleLike(track)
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

    private fun Track.matchesAlbum(album: Album): Boolean {
        val effectiveAlbumArtist = albumArtist?.takeIf { it.isNotBlank() } ?: artist
        return this.album == album.title && effectiveAlbumArtist == album.artist
    }
}
