package com.bluex.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.PermissionChecker
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bluex.data.model.Album
import com.bluex.data.model.Artist
import com.bluex.data.model.Folder
import com.bluex.data.model.Genre
import com.bluex.data.model.Track
import com.bluex.data.model.artistTracks
import com.bluex.data.model.genreTracks
import com.bluex.data.model.matchesAlbum
import com.bluex.data.model.matchesArtist
import com.bluex.ui.components.BottomTabs
import com.bluex.ui.components.MiniPlayer
import com.bluex.ui.screens.AlbumScreen
import com.bluex.ui.screens.ArtistDetailScreen
import com.bluex.ui.screens.CollectionDetailScreen
import com.bluex.ui.screens.HomeScreen
import com.bluex.ui.screens.LibraryScreen
import com.bluex.ui.screens.NowPlayingScreen
import com.bluex.ui.screens.PlaylistDetailScreen
import com.bluex.ui.screens.PlaylistsScreen
import com.bluex.ui.screens.SearchScreen
import com.bluex.ui.screens.SettingsScreen
import com.bluex.ui.screens.countLabel
import com.bluex.ui.theme.Dim
import com.bluex.ui.theme.Gold
import com.bluex.ui.theme.Ink
import com.bluex.ui.theme.Line
import com.bluex.ui.theme.Surface

/** The four top-level tabs. */
enum class Screen {
    Home,
    Search,
    Library,
    Playlists,
}

/** A destination on the back stack. The bottom entry is always a [Tab]. */
internal sealed interface Route {
    val key: String

    data class Tab(val tab: Screen) : Route {
        override val key: String get() = "tab:${tab.name}"
    }

    data object Settings : Route {
        override val key: String = "settings"
    }

    data class AlbumDetail(val album: Album) : Route {
        override val key: String get() = "album:${album.id}"
    }

    data class ArtistDetail(val artist: Artist) : Route {
        override val key: String get() = "artist:${artist.id}"
    }

    data class FolderDetail(val folder: Folder) : Route {
        override val key: String get() = "folder:${folder.id}"
    }

    data class GenreDetail(val genre: Genre) : Route {
        override val key: String get() = "genre:${genre.id}"
    }

    data object PlaylistDetail : Route {
        override val key: String = "playlist"
    }
}

/**
 * A small back stack. System back pops detail screens, then returns to Home, then leaves the
 * app. Each entry keeps its scroll position and tab selection while it is on the stack.
 */
@Stable
internal class AppNavigator(private val onRemoved: (route: Route, entryKey: String) -> Unit = { _, _ -> }) {
    val stack = mutableStateListOf<Route>(Route.Tab(Screen.Home))

    val current: Route get() = stack.last()
    val currentEntryKey: String get() = entryKey(stack.lastIndex)
    val tab: Screen get() = (stack.first() as Route.Tab).tab
    val canGoBack: Boolean get() = stack.size > 1 || tab != Screen.Home

    fun push(route: Route) {
        if (stack.last() == route) return
        stack.add(route)
    }

    /** Returns false when there is nothing left to go back to (the system should handle it). */
    fun back(): Boolean {
        return when {
            stack.size > 1 -> {
                removeTop()
                true
            }
            tab != Screen.Home -> {
                selectTab(Screen.Home)
                true
            }
            else -> false
        }
    }

    /** Switches tab; selecting the current tab again pops back to its root. */
    fun selectTab(tab: Screen) {
        while (stack.size > 1) removeTop()
        if (this.tab != tab) stack[0] = Route.Tab(tab)
    }

    private fun removeTop() {
        val index = stack.lastIndex
        val route = stack.removeAt(index)
        onRemoved(route, "${route.key}#$index")
    }

    private fun entryKey(index: Int): String = "${stack[index].key}#$index"
}

@Composable
fun BluexApp(
    openNowPlayingRequest: Boolean = false,
    onOpenNowPlayingRequestHandled: () -> Unit = {},
    viewModel: BluexViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val audioPermission = audioPermissionForSdk(Build.VERSION.SDK_INT)
    val permissionsToRequest = listOfNotNull(
        audioPermission,
        notificationPermissionForSdk(Build.VERSION.SDK_INT),
    ).toTypedArray()
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        viewModel.setAudioPermission(grants[audioPermission] == true)
    }

    fun refreshAudioPermission() {
        val granted = ContextCompat.checkSelfPermission(context, audioPermission) == PermissionChecker.PERMISSION_GRANTED
        viewModel.setAudioPermission(granted)
    }

    LaunchedEffect(audioPermission) {
        refreshAudioPermission()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        refreshAudioPermission()
    }

    val stateHolder = rememberSaveableStateHolder()
    val navigator = remember {
        AppNavigator { route, entryKey ->
            // Tab roots keep their state across tab switches; detail screens start fresh next time.
            if (route !is Route.Tab) stateHolder.removeState(entryKey)
            if (route is Route.PlaylistDetail) viewModel.closePlaylistDetail()
        }
    }
    var showNowPlaying by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(openNowPlayingRequest) {
        if (openNowPlayingRequest) {
            showNowPlaying = true
            onOpenNowPlayingRequestHandled()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message -> snackbarHostState.showSnackbar(message) }
    }

    fun goToTrackAlbum(track: Track) {
        val album = uiState.albums.firstOrNull { track.matchesAlbum(it) } ?: return
        navigator.push(Route.AlbumDetail(album))
    }

    fun goToTrackArtist(track: Track) {
        val artist = uiState.artists.firstOrNull { track.matchesArtist(it) } ?: return
        navigator.push(Route.ArtistDetail(artist))
    }

    BackHandler(enabled = navigator.canGoBack && !showNowPlaying) {
        navigator.back()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        if (!uiState.hasAudioPermission) {
            PermissionGate(
                onGrant = { permissionLauncher.launch(permissionsToRequest) },
                onOpenSettings = {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        ),
                    )
                },
            )
        } else {
            Scaffold(
                containerColor = Ink,
                bottomBar = {
                    Column {
                        MiniPlayer(
                            playback = uiState.playback,
                            onOpenNowPlaying = { showNowPlaying = true },
                            onPlayPause = viewModel::playPause,
                            onNext = viewModel::next,
                            onPrevious = viewModel::previous,
                        )
                        BottomTabs(
                            current = navigator.tab,
                            onSelect = navigator::selectTab,
                        )
                    }
                },
            ) { paddingValues ->
                Box(modifier = Modifier.padding(paddingValues)) {
                    Crossfade(
                        targetState = navigator.current to navigator.currentEntryKey,
                        animationSpec = if (uiState.reduceMotion) snap() else tween(durationMillis = 180),
                        label = "screen",
                    ) { (route, entryKey) ->
                        stateHolder.SaveableStateProvider(entryKey) {
                            RouteContent(
                                route = route,
                                uiState = uiState,
                                viewModel = viewModel,
                                navigator = navigator,
                                onGoToAlbum = ::goToTrackAlbum,
                                onGoToArtist = ::goToTrackArtist,
                            )
                        }
                    }
                }
            }
        }

        // Composed after the navigation BackHandler so it takes priority while open.
        BackHandler(enabled = showNowPlaying) {
            showNowPlaying = false
        }
        AnimatedVisibility(
            visible = showNowPlaying,
            enter = if (uiState.reduceMotion) fadeIn(snap()) else slideInVertically(tween(320)) { it } + fadeIn(tween(200)),
            exit = if (uiState.reduceMotion) fadeOut(snap()) else slideOutVertically(tween(260)) { it } + fadeOut(tween(200)),
        ) {
            NowPlayingScreen(
                playback = uiState.playback,
                playlists = uiState.playlists,
                isCurrentLiked = uiState.playback.current?.id in uiState.likedTrackIds,
                reduceMotion = uiState.reduceMotion,
                onCollapse = { showNowPlaying = false },
                onPlayPause = viewModel::playPause,
                onNext = viewModel::next,
                onPrevious = viewModel::previous,
                onSeek = viewModel::seekTo,
                onShuffle = viewModel::toggleShuffle,
                onRepeat = viewModel::cycleRepeat,
                onToggleLike = viewModel::toggleLike,
                onAddToPlaylist = viewModel::addTrackToPlaylist,
                onPlayQueueIndex = viewModel::playQueueIndex,
                onRemoveQueueIndex = viewModel::removeQueueItem,
                onMoveQueueIndex = viewModel::moveQueueItem,
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 150.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = Surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(12.dp),
            )
        }
    }
}

@Composable
private fun RouteContent(
    route: Route,
    uiState: BluexUiState,
    viewModel: BluexViewModel,
    navigator: AppNavigator,
    onGoToAlbum: (Track) -> Unit,
    onGoToArtist: (Track) -> Unit,
) {
    val currentTrackId = uiState.playback.current?.id
    when (route) {
        is Route.Tab -> when (route.tab) {
            Screen.Home -> HomeScreen(
                albums = uiState.albums,
                recentlyPlayed = uiState.recentlyPlayed,
                recentlyAdded = uiState.tracks,
                isScanning = uiState.isScanning,
                scanProgressCount = uiState.scanProgressCount,
                lastScanCount = uiState.lastScanCount,
                error = uiState.error,
                onRescan = viewModel::rescan,
                onSearch = { navigator.selectTab(Screen.Search) },
                onSettings = { navigator.push(Route.Settings) },
                onAlbum = { navigator.push(Route.AlbumDetail(it)) },
                onShuffleAll = { viewModel.playTrackList(uiState.tracks.shuffled(), 0) },
            )
            Screen.Search -> SearchScreen(
                query = uiState.searchQuery,
                result = uiState.searchResult,
                recentSearches = uiState.recentSearches,
                tracks = uiState.tracks,
                albums = uiState.albums,
                artists = uiState.artists,
                folders = uiState.folders,
                genres = uiState.genres,
                mostPlayed = uiState.mostPlayed,
                playlists = uiState.playlists,
                likedTrackIds = uiState.likedTrackIds,
                currentTrackId = currentTrackId,
                isSearching = uiState.isSearching,
                searchError = uiState.searchError,
                onQueryChange = viewModel::onSearchQueryChanged,
                onSubmit = viewModel::submitSearch,
                onRemoveRecent = viewModel::removeRecentSearch,
                onAlbum = { navigator.push(Route.AlbumDetail(it)) },
                onArtist = { navigator.push(Route.ArtistDetail(it)) },
                onFolder = { navigator.push(Route.FolderDetail(it)) },
                onGenre = { navigator.push(Route.GenreDetail(it)) },
                onPlayTrackList = viewModel::playTrackList,
                onPlayNext = viewModel::playNext,
                onAddToQueue = viewModel::addToQueue,
                onAddToPlaylist = viewModel::addTrackToPlaylist,
                onGoToAlbum = onGoToAlbum,
                onGoToArtist = onGoToArtist,
                onToggleLike = viewModel::toggleLike,
            )
            Screen.Library -> LibraryScreen(
                albums = uiState.albums,
                artists = uiState.artists,
                folders = uiState.folders,
                tracks = uiState.tracks,
                playlists = uiState.playlists,
                likedTrackIds = uiState.likedTrackIds,
                currentTrackId = currentTrackId,
                songSort = uiState.songSort,
                isScanning = uiState.isScanning,
                scanProgressCount = uiState.scanProgressCount,
                lastScanCount = uiState.lastScanCount,
                error = uiState.error,
                onRescan = viewModel::rescan,
                onAlbum = { navigator.push(Route.AlbumDetail(it)) },
                onArtist = { navigator.push(Route.ArtistDetail(it)) },
                onFolder = { navigator.push(Route.FolderDetail(it)) },
                onPlayTrackList = viewModel::playTrackList,
                onPlayNext = viewModel::playNext,
                onAddToQueue = viewModel::addToQueue,
                onAddToPlaylist = viewModel::addTrackToPlaylist,
                onGoToAlbum = onGoToAlbum,
                onGoToArtist = onGoToArtist,
                onToggleLike = viewModel::toggleLike,
                onSongSort = viewModel::setSongSort,
            )
            Screen.Playlists -> PlaylistsScreen(
                playlists = uiState.playlists,
                likedCount = uiState.likedCount,
                onCreatePlaylist = viewModel::createPlaylist,
                onRenamePlaylist = viewModel::renamePlaylist,
                onDeletePlaylist = viewModel::deletePlaylist,
                onOpenPlaylist = {
                    viewModel.openPlaylistDetail(it)
                    navigator.push(Route.PlaylistDetail)
                },
                onOpenLikedSongs = {
                    viewModel.openLikedSongs()
                    navigator.push(Route.PlaylistDetail)
                },
            )
        }
        Route.Settings -> SettingsScreen(
            isScanning = uiState.isScanning,
            scanProgressCount = uiState.scanProgressCount,
            lastScanCount = uiState.lastScanCount,
            songCount = uiState.tracks.size,
            albumCount = uiState.albums.size,
            artistCount = uiState.artists.size,
            folderCount = uiState.folders.size,
            reduceMotion = uiState.reduceMotion,
            onBack = { navigator.back() },
            onRescan = viewModel::rescan,
            onReduceMotion = viewModel::setReduceMotion,
        )
        is Route.ArtistDetail -> {
            val tracks = remember(uiState.tracks, route.artist) { uiState.tracks.artistTracks(route.artist) }
            val albums = remember(uiState.albums, tracks) {
                uiState.albums.filter { album -> tracks.any { it.matchesAlbum(album) } }
            }
            ArtistDetailScreen(
                artist = route.artist,
                albums = albums,
                tracks = tracks,
                playlists = uiState.playlists,
                likedTrackIds = uiState.likedTrackIds,
                currentTrackId = currentTrackId,
                onBack = { navigator.back() },
                onAlbum = { navigator.push(Route.AlbumDetail(it)) },
                onPlayAll = { viewModel.playTrackList(tracks, 0) },
                onShuffle = { viewModel.playTrackList(tracks.shuffled(), 0) },
                onPlayTrack = { index -> viewModel.playTrackList(tracks, index) },
                onPlayNext = viewModel::playNext,
                onAddToQueue = viewModel::addToQueue,
                onAddToPlaylist = viewModel::addTrackToPlaylist,
                onGoToAlbum = onGoToAlbum,
                onGoToArtist = onGoToArtist,
                onToggleLike = viewModel::toggleLike,
            )
        }
        is Route.FolderDetail -> {
            val folder = route.folder
            val tracks = remember(uiState.tracks, folder) { uiState.tracks.filter { it.folderPath == folder.path } }
            CollectionDetailScreen(
                title = folder.name,
                subtitle = folder.path,
                tracks = tracks,
                playlists = uiState.playlists,
                likedTrackIds = uiState.likedTrackIds,
                currentTrackId = currentTrackId,
                onBack = { navigator.back() },
                onPlayAll = { viewModel.playTrackList(tracks, 0) },
                onShuffle = { viewModel.playTrackList(tracks.shuffled(), 0) },
                onPlayTrack = { index -> viewModel.playTrackList(tracks, index) },
                onPlayNext = viewModel::playNext,
                onAddToQueue = viewModel::addToQueue,
                onAddToPlaylist = viewModel::addTrackToPlaylist,
                onGoToAlbum = onGoToAlbum,
                onGoToArtist = onGoToArtist,
                onToggleLike = viewModel::toggleLike,
            )
        }
        is Route.GenreDetail -> {
            val tracks = remember(uiState.tracks, route.genre) { uiState.tracks.genreTracks(route.genre) }
            CollectionDetailScreen(
                title = route.genre.name,
                subtitle = countLabel(tracks.size, "song"),
                tracks = tracks,
                playlists = uiState.playlists,
                likedTrackIds = uiState.likedTrackIds,
                currentTrackId = currentTrackId,
                onBack = { navigator.back() },
                onPlayAll = { viewModel.playTrackList(tracks, 0) },
                onShuffle = { viewModel.playTrackList(tracks.shuffled(), 0) },
                onPlayTrack = { index -> viewModel.playTrackList(tracks, index) },
                onPlayNext = viewModel::playNext,
                onAddToQueue = viewModel::addToQueue,
                onAddToPlaylist = viewModel::addTrackToPlaylist,
                onGoToAlbum = onGoToAlbum,
                onGoToArtist = onGoToArtist,
                onToggleLike = viewModel::toggleLike,
            )
        }
        Route.PlaylistDetail -> PlaylistDetailScreen(
            playlist = uiState.selectedPlaylist,
            isLikedSongs = uiState.showingLikedSongs,
            tracks = uiState.playlistDetailTracks,
            playlists = uiState.playlists,
            likedTrackIds = uiState.likedTrackIds,
            currentTrackId = currentTrackId,
            onBack = { navigator.back() },
            onPlayAll = { viewModel.playPlaylistDetail() },
            onShuffle = viewModel::shufflePlaylistDetail,
            onPlayTrack = viewModel::playPlaylistDetail,
            onPlayNext = viewModel::playNext,
            onAddToQueue = viewModel::addToQueue,
            onAddToPlaylist = viewModel::addTrackToPlaylist,
            onGoToAlbum = onGoToAlbum,
            onGoToArtist = onGoToArtist,
            onToggleLike = viewModel::toggleLike,
            onRemoveTrack = viewModel::removeFromPlaylistDetail,
            onMoveTrack = viewModel::movePlaylistDetailTrack,
        )
        is Route.AlbumDetail -> {
            val album = route.album
            AlbumScreen(
                album = album,
                tracks = uiState.tracks,
                playlists = uiState.playlists,
                likedTrackIds = uiState.likedTrackIds,
                currentTrackId = currentTrackId,
                onPlayAlbum = { viewModel.playAlbum(album, shuffled = false) },
                onShuffleAlbum = { viewModel.playAlbum(album, shuffled = true) },
                onPlayTrack = viewModel::playTrackList,
                onPlayNext = viewModel::playNext,
                onAddToQueue = viewModel::addToQueue,
                onAddToPlaylist = viewModel::addTrackToPlaylist,
                onGoToAlbum = onGoToAlbum,
                onGoToArtist = onGoToArtist,
                onToggleLike = viewModel::toggleLike,
                onBack = { navigator.back() },
            )
        }
    }
}

internal fun audioPermissionForSdk(sdkInt: Int): String {
    return if (sdkInt >= 33) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
}

internal fun notificationPermissionForSdk(sdkInt: Int): String? {
    return if (sdkInt >= 33) Manifest.permission.POST_NOTIFICATIONS else null
}

@Composable
private fun PermissionGate(onGrant: () -> Unit, onOpenSettings: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = Gold, modifier = Modifier.padding(bottom = 18.dp))
        Text("Bluex needs access to your audio files", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Text(
            "Grant access so Bluex can scan songs already stored on this phone.",
            color = Dim,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 10.dp, bottom = 24.dp),
        )
        Button(
            onClick = onGrant,
            shape = RoundedCornerShape(100.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink),
        ) {
            Text("Grant access")
        }
        OutlinedButton(
            onClick = onOpenSettings,
            shape = RoundedCornerShape(100.dp),
            border = BorderStroke(1.dp, Line),
            modifier = Modifier.padding(top = 10.dp),
        ) {
            Text("Open app settings", color = Gold)
        }
    }
}

@Composable
fun LibraryEmptyState(
    isScanning: Boolean,
    scanProgressCount: Int? = null,
    lastScanCount: Int?,
    error: String?,
    onRescan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        if (isScanning) {
            CircularProgressIndicator(color = Gold, modifier = Modifier.padding(bottom = 18.dp))
            Text("Scanning your music...", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            scanProgressCount?.let { count ->
                Text(
                    "${countLabel(count, "song")} found",
                    color = Dim,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        } else {
            Text("No songs found yet", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Text(
                text = error ?: lastScanCount?.let { "Last scan found ${countLabel(it, "song")}." } ?: "Add MP3, M4A, or FLAC files to this device, then rescan.",
                color = if (error == null) Dim else MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 10.dp, bottom = 22.dp),
            )
            OutlinedButton(
                onClick = onRescan,
                shape = RoundedCornerShape(100.dp),
                border = BorderStroke(1.dp, Line),
            ) {
                Text("Rescan library", color = Gold)
            }
        }
    }
}
