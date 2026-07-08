package com.bluex.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.bluex.data.model.Track
import com.bluex.ui.components.BottomTabs
import com.bluex.ui.components.MiniPlayer
import com.bluex.ui.screens.CollectionDetailScreen
import com.bluex.ui.screens.AlbumScreen
import com.bluex.ui.screens.HomeScreen
import com.bluex.ui.screens.LibraryScreen
import com.bluex.ui.screens.NowPlayingScreen
import com.bluex.ui.screens.PlaylistDetailScreen
import com.bluex.ui.screens.PlaylistsScreen
import com.bluex.ui.screens.SearchScreen
import com.bluex.ui.screens.SettingsScreen
import com.bluex.ui.theme.Ink
import com.bluex.ui.theme.Dim
import com.bluex.ui.theme.Gold
import com.bluex.ui.theme.Line

enum class Screen {
    Home,
    Settings,
    Search,
    Library,
    ArtistDetail,
    FolderDetail,
    Playlists,
    PlaylistDetail,
    Album,
    NowPlaying,
}

@Composable
fun BluexApp(
    openNowPlayingRequest: Boolean = false,
    onOpenNowPlayingRequestHandled: () -> Unit = {},
    viewModel: BluexViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val audioPermission = if (Build.VERSION.SDK_INT >= 33) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.setAudioPermission(granted)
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

    var screen by remember { mutableStateOf(Screen.Home) }
    var previousTopLevel by remember { mutableStateOf(Screen.Home) }
    var selectedAlbum by remember { mutableStateOf<com.bluex.data.model.Album?>(null) }
    var selectedArtist by remember { mutableStateOf<com.bluex.data.model.Artist?>(null) }
    var selectedFolder by remember { mutableStateOf<com.bluex.data.model.Folder?>(null) }

    fun sourceScreenForDetail(): Screen {
        return if (
            screen == Screen.Album ||
            screen == Screen.ArtistDetail ||
            screen == Screen.FolderDetail ||
            screen == Screen.PlaylistDetail
        ) {
            previousTopLevel
        } else {
            screen
        }
    }

    fun goToTrackAlbum(track: Track) {
        val albumArtist = track.albumArtist?.takeIf { it.isNotBlank() } ?: track.artist
        val album = uiState.albums.firstOrNull {
            it.title == track.album && it.artist == albumArtist
        } ?: return
        selectedAlbum = album
        previousTopLevel = sourceScreenForDetail()
        screen = Screen.Album
    }

    fun goToTrackArtist(track: Track) {
        val artist = uiState.artists.firstOrNull { it.name == track.artist } ?: return
        selectedArtist = artist
        previousTopLevel = sourceScreenForDetail()
        screen = Screen.ArtistDetail
    }

    LaunchedEffect(openNowPlayingRequest) {
        if (openNowPlayingRequest) {
            if (screen != Screen.NowPlaying) {
                previousTopLevel = screen
                screen = Screen.NowPlaying
            }
            onOpenNowPlayingRequestHandled()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        if (screen == Screen.NowPlaying) {
            NowPlayingScreen(
                playback = uiState.playback,
                playlists = uiState.playlists,
                isCurrentLiked = uiState.playback.current?.id in uiState.likedTrackIds,
                onCollapse = { screen = previousTopLevel },
                onPlayPause = viewModel::playPause,
                onNext = viewModel::next,
                onPrevious = viewModel::previous,
                onSeek = viewModel::seekTo,
                onShuffle = viewModel::toggleShuffle,
                onRepeat = viewModel::cycleRepeat,
                onToggleLike = viewModel::toggleLike,
                onAddToPlaylist = viewModel::addTrackToPlaylist,
                onPlayQueueIndex = { index -> viewModel.playTrackList(uiState.playback.queue, index) },
                onRemoveQueueIndex = viewModel::removeQueueItem,
                onMoveQueueIndex = viewModel::moveQueueItem,
            )
        } else if (!uiState.hasAudioPermission) {
            PermissionGate(
                onGrant = { permissionLauncher.launch(audioPermission) },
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
                    Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                        MiniPlayer(
                            playback = uiState.playback,
                            onOpenNowPlaying = {
                                previousTopLevel = screen
                                screen = Screen.NowPlaying
                            },
                            onPlayPause = viewModel::playPause,
                            onNext = viewModel::next,
                        )
                        BottomTabs(
                            current = if (
                                screen == Screen.Album ||
                                screen == Screen.Settings ||
                                screen == Screen.PlaylistDetail ||
                                screen == Screen.ArtistDetail ||
                                screen == Screen.FolderDetail
                            ) previousTopLevel else screen,
                            onSelect = {
                                previousTopLevel = it
                                screen = it
                            },
                        )
                    }
                },
            ) { paddingValues ->
                Box(modifier = Modifier.padding(paddingValues)) {
                    when (screen) {
                        Screen.Home -> HomeScreen(
                            albums = uiState.albums,
                            recentlyPlayed = uiState.recentlyPlayed,
                            isScanning = uiState.isScanning,
                            lastScanCount = uiState.lastScanCount,
                            error = uiState.error,
                            onRescan = viewModel::rescan,
                            onSearch = {
                                previousTopLevel = Screen.Search
                                screen = Screen.Search
                            },
                            onSettings = {
                                previousTopLevel = Screen.Home
                                screen = Screen.Settings
                            },
                            onAlbum = {
                                selectedAlbum = it
                                screen = Screen.Album
                            },
                            onPlayTrack = viewModel::playTrack,
                        )
                        Screen.Settings -> SettingsScreen(
                            isScanning = uiState.isScanning,
                            lastScanCount = uiState.lastScanCount,
                            songCount = uiState.tracks.size,
                            albumCount = uiState.albums.size,
                            artistCount = uiState.artists.size,
                            folderCount = uiState.folders.size,
                            onBack = { screen = previousTopLevel },
                            onRescan = viewModel::rescan,
                        )
                        Screen.Search -> SearchScreen(
                            query = uiState.searchQuery,
                            result = uiState.searchResult,
                            recentSearches = uiState.recentSearches,
                            tracks = uiState.tracks,
                            albums = uiState.albums,
                            artists = uiState.artists,
                            folders = uiState.folders,
                            mostPlayed = uiState.mostPlayed,
                            playlists = uiState.playlists,
                            likedTrackIds = uiState.likedTrackIds,
                            isSearching = uiState.isSearching,
                            onQueryChange = viewModel::onSearchQueryChanged,
                            onSubmit = viewModel::submitSearch,
                            onRemoveRecent = viewModel::removeRecentSearch,
                            onAlbum = {
                                selectedAlbum = it
                                previousTopLevel = Screen.Search
                                screen = Screen.Album
                            },
                            onArtist = {
                                selectedArtist = it
                                previousTopLevel = Screen.Search
                                screen = Screen.ArtistDetail
                            },
                            onFolder = {
                                selectedFolder = it
                                previousTopLevel = Screen.Search
                                screen = Screen.FolderDetail
                            },
                            onPlayTrack = viewModel::playTrack,
                            onPlayNext = viewModel::playNext,
                            onAddToQueue = viewModel::addToQueue,
                            onAddToPlaylist = viewModel::addTrackToPlaylist,
                            onGoToAlbum = ::goToTrackAlbum,
                            onGoToArtist = ::goToTrackArtist,
                            onToggleLike = viewModel::toggleLike,
                        )
                        Screen.Library -> LibraryScreen(
                            albums = uiState.albums,
                            artists = uiState.artists,
                            folders = uiState.folders,
                            tracks = uiState.tracks,
                            playlists = uiState.playlists,
                            likedTrackIds = uiState.likedTrackIds,
                            songSort = uiState.songSort,
                            isScanning = uiState.isScanning,
                            onRescan = viewModel::rescan,
                            onAlbum = {
                                selectedAlbum = it
                                previousTopLevel = Screen.Library
                                screen = Screen.Album
                            },
                            onArtist = {
                                selectedArtist = it
                                previousTopLevel = Screen.Library
                                screen = Screen.ArtistDetail
                            },
                            onFolder = {
                                selectedFolder = it
                                previousTopLevel = Screen.Library
                                screen = Screen.FolderDetail
                            },
                            onPlayTrackList = viewModel::playTrackList,
                            onPlayNext = viewModel::playNext,
                            onAddToQueue = viewModel::addToQueue,
                            onAddToPlaylist = viewModel::addTrackToPlaylist,
                            onGoToAlbum = ::goToTrackAlbum,
                            onGoToArtist = ::goToTrackArtist,
                            onToggleLike = viewModel::toggleLike,
                            onSongSort = viewModel::setSongSort,
                        )
                        Screen.ArtistDetail -> {
                            val artist = selectedArtist
                            val tracks = uiState.tracks.filter { it.artist == artist?.name }
                            CollectionDetailScreen(
                                title = artist?.name ?: "Artist",
                                subtitle = "${tracks.size} songs",
                                tracks = tracks,
                                playlists = uiState.playlists,
                                likedTrackIds = uiState.likedTrackIds,
                                onBack = { screen = previousTopLevel },
                                onPlayAll = { viewModel.playTrackList(tracks, 0) },
                                onShuffle = { viewModel.playTrackList(tracks.shuffled(), 0) },
                                onPlayTrack = { index -> viewModel.playTrackList(tracks, index) },
                                onPlayNext = viewModel::playNext,
                                onAddToQueue = viewModel::addToQueue,
                                onAddToPlaylist = viewModel::addTrackToPlaylist,
                                onGoToAlbum = ::goToTrackAlbum,
                                onGoToArtist = ::goToTrackArtist,
                                onToggleLike = viewModel::toggleLike,
                            )
                        }
                        Screen.FolderDetail -> {
                            val folder = selectedFolder
                            val tracks = uiState.tracks.filter { it.folderPath == folder?.path }
                            CollectionDetailScreen(
                                title = folder?.name ?: "Folder",
                                subtitle = folder?.path ?: "${tracks.size} songs",
                                tracks = tracks,
                                playlists = uiState.playlists,
                                likedTrackIds = uiState.likedTrackIds,
                                onBack = { screen = Screen.Library },
                                onPlayAll = { viewModel.playTrackList(tracks, 0) },
                                onShuffle = { viewModel.playTrackList(tracks.shuffled(), 0) },
                                onPlayTrack = { index -> viewModel.playTrackList(tracks, index) },
                                onPlayNext = viewModel::playNext,
                                onAddToQueue = viewModel::addToQueue,
                                onAddToPlaylist = viewModel::addTrackToPlaylist,
                                onGoToAlbum = ::goToTrackAlbum,
                                onGoToArtist = ::goToTrackArtist,
                                onToggleLike = viewModel::toggleLike,
                            )
                        }
                        Screen.Playlists -> PlaylistsScreen(
                            playlists = uiState.playlists,
                            likedCount = uiState.likedCount,
                            onCreatePlaylist = viewModel::createPlaylist,
                            onRenamePlaylist = viewModel::renamePlaylist,
                            onDeletePlaylist = viewModel::deletePlaylist,
                            onOpenPlaylist = {
                                viewModel.openPlaylistDetail(it)
                                previousTopLevel = Screen.Playlists
                                screen = Screen.PlaylistDetail
                            },
                            onOpenLikedSongs = {
                                viewModel.openLikedSongs()
                                previousTopLevel = Screen.Playlists
                                screen = Screen.PlaylistDetail
                            },
                        )
                        Screen.PlaylistDetail -> PlaylistDetailScreen(
                            playlist = uiState.selectedPlaylist,
                            isLikedSongs = uiState.showingLikedSongs,
                            tracks = uiState.playlistDetailTracks,
                            playlists = uiState.playlists,
                            likedTrackIds = uiState.likedTrackIds,
                            onBack = {
                                viewModel.closePlaylistDetail()
                                screen = Screen.Playlists
                            },
                            onPlayAll = { viewModel.playPlaylistDetail() },
                            onShuffle = viewModel::shufflePlaylistDetail,
                            onPlayTrack = viewModel::playPlaylistDetail,
                            onPlayNext = viewModel::playNext,
                            onAddToQueue = viewModel::addToQueue,
                            onAddToPlaylist = viewModel::addTrackToPlaylist,
                            onGoToAlbum = ::goToTrackAlbum,
                            onGoToArtist = ::goToTrackArtist,
                            onToggleLike = viewModel::toggleLike,
                            onRemoveTrack = viewModel::removeFromPlaylistDetail,
                            onMoveTrack = viewModel::movePlaylistDetailTrack,
                        )
                        Screen.Album -> AlbumScreen(
                            album = selectedAlbum,
                            tracks = uiState.tracks,
                            playlists = uiState.playlists,
                            likedTrackIds = uiState.likedTrackIds,
                            currentTrackId = uiState.playback.current?.id,
                            onPlayAlbum = { viewModel.playAlbum(selectedAlbum, shuffled = false) },
                            onShuffleAlbum = { viewModel.playAlbum(selectedAlbum, shuffled = true) },
                            onPlayTrack = viewModel::playTrackList,
                            onPlayNext = viewModel::playNext,
                            onAddToQueue = viewModel::addToQueue,
                            onAddToPlaylist = viewModel::addTrackToPlaylist,
                            onGoToAlbum = ::goToTrackAlbum,
                            onGoToArtist = ::goToTrackArtist,
                            onToggleLike = viewModel::toggleLike,
                            onBack = { screen = previousTopLevel },
                        )
                        Screen.NowPlaying -> Unit
                    }
                }
            }
        }
    }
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
        } else {
            Text("No songs found yet", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Text(
                text = error ?: lastScanCount?.let { "Last scan found $it songs." } ?: "Add MP3, M4A, or FLAC files to this device, then rescan.",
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
