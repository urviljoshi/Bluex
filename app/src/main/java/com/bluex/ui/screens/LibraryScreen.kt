package com.bluex.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import com.bluex.data.model.Album
import com.bluex.data.model.Artist
import com.bluex.data.model.Folder
import com.bluex.data.model.Playlist
import com.bluex.data.model.SongSort
import com.bluex.data.model.Track
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bluex.ui.LibraryEmptyState
import com.bluex.ui.components.NavRow
import com.bluex.ui.components.TrackActionsDialog
import com.bluex.ui.components.TrackRow
import com.bluex.ui.theme.Dim
import com.bluex.ui.theme.Gold
import com.bluex.ui.theme.Ink
import com.bluex.ui.theme.Line

private enum class LibraryTab(val label: String) {
    Songs("Songs"),
    Albums("Albums"),
    Artists("Artists"),
    Folders("Folders"),
}

@Composable
fun LibraryScreen(
    albums: List<Album>,
    artists: List<Artist>,
    folders: List<Folder>,
    tracks: List<Track>,
    playlists: List<Playlist>,
    likedTrackIds: Set<String>,
    songSort: SongSort,
    isScanning: Boolean,
    onRescan: () -> Unit,
    onAlbum: (Album) -> Unit,
    onArtist: (Artist) -> Unit,
    onFolder: (Folder) -> Unit,
    onPlayTrackList: (List<Track>, Int) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Playlist, Track) -> Unit,
    onGoToAlbum: (Track) -> Unit,
    onGoToArtist: (Track) -> Unit,
    onToggleLike: (Track) -> Unit,
    onSongSort: (SongSort) -> Unit,
) {
    var selectedTab by remember { mutableStateOf(LibraryTab.Songs) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    var actionTrack by remember { mutableStateOf<Track?>(null) }
    val sortedTracks = remember(tracks, songSort) {
        when (songSort) {
            SongSort.TITLE -> tracks.sortedBy { it.title.lowercase() }
            SongSort.ARTIST -> tracks.sortedWith(
                compareBy<Track> { it.artist.lowercase() }.thenBy { it.title.lowercase() },
            )
            SongSort.DATE_ADDED -> tracks.sortedByDescending { it.dateAdded }
            SongSort.DURATION -> tracks.sortedByDescending { it.durationMs }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .padding(horizontal = 20.dp),
    ) {
        item {
            AppHeader(title = "Library")
        }
        if (artists.isEmpty() && tracks.isEmpty()) {
            item {
                LibraryEmptyState(
                    isScanning = isScanning,
                    lastScanCount = null,
                    error = null,
                    onRescan = onRescan,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 32.dp),
                )
            }
            return@LazyColumn
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LibraryTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    FilterChip(
                        selected = selected,
                        onClick = { selectedTab = tab },
                        label = { Text(tab.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Gold,
                            selectedLabelColor = Ink,
                            containerColor = Ink,
                            labelColor = if (selected) Ink else Dim,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = Line,
                            selectedBorderColor = Gold,
                        ),
                    )
                }
            }
        }
        when (selectedTab) {
            LibraryTab.Songs -> {
                item {
                    SongsHeader(
                        songSort = songSort,
                        sortMenuOpen = sortMenuOpen,
                        onSortMenuOpen = { sortMenuOpen = true },
                        onDismissSortMenu = { sortMenuOpen = false },
                        onSongSort = { sort ->
                            onSongSort(sort)
                            sortMenuOpen = false
                        },
                    )
                }
                itemsIndexed(sortedTracks, key = { _, track -> track.id }) { index, track ->
                    TrackRow(
                        title = track.title,
                        subtitle = "${track.artist} - ${track.album}",
                        duration = track.duration,
                        color = track.color,
                        artworkUri = track.artworkUri,
                        liked = track.id in likedTrackIds,
                        onClick = { onPlayTrackList(sortedTracks, index) },
                        onLongClick = { actionTrack = track },
                        onToggleLike = { onToggleLike(track) },
                    )
                }
            }
            LibraryTab.Albums -> {
                item { SectionLabel("Albums", small = true) }
                items(albums, key = { it.id }) { album ->
                    NavRow(
                        title = album.title,
                        subtitle = "${album.artist} - ${album.songCount} songs",
                        color = album.color,
                        artworkUri = album.artworkUri,
                        onClick = { onAlbum(album) },
                    )
                }
            }
            LibraryTab.Artists -> {
                item { SectionLabel("Artists", small = true) }
                items(artists, key = { it.id }) { artist ->
                    NavRow(
                        title = artist.name,
                        subtitle = "${artist.albumCount} albums",
                        color = artist.color,
                        artworkUri = artist.artworkUri,
                        round = true,
                        onClick = { onArtist(artist) },
                    )
                }
            }
            LibraryTab.Folders -> {
                item { SectionLabel("Folders", small = true) }
                items(folders, key = { it.id }) { folder ->
                    NavRow(
                        title = folder.name,
                        subtitle = "${folder.songCount} songs",
                        color = folder.color,
                        onClick = { onFolder(folder) },
                    )
                }
            }
        }
    }

    actionTrack?.let { track ->
        TrackActionsDialog(
            track = track,
            playlists = playlists,
            liked = track.id in likedTrackIds,
            onDismiss = { actionTrack = null },
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
            onAddToPlaylist = onAddToPlaylist,
            onGoToAlbum = onGoToAlbum,
            onGoToArtist = onGoToArtist,
            onToggleLike = onToggleLike,
        )
    }
}

@Composable
private fun SongsHeader(
    songSort: SongSort,
    sortMenuOpen: Boolean,
    onSortMenuOpen: () -> Unit,
    onDismissSortMenu: () -> Unit,
    onSongSort: (SongSort) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SectionLabel("Songs", small = true)
        Column(horizontalAlignment = Alignment.End) {
            TextButton(onClick = onSortMenuOpen) {
                Text("Sort: ${songSort.label}", color = Gold)
            }
            DropdownMenu(
                expanded = sortMenuOpen,
                onDismissRequest = onDismissSortMenu,
            ) {
                SongSort.entries.forEach { sort ->
                    DropdownMenuItem(
                        text = { Text(sort.label) },
                        onClick = { onSongSort(sort) },
                    )
                }
            }
        }
    }
}
