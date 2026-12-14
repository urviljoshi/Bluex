package com.bluex.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bluex.ui.LibraryEmptyState
import com.bluex.ui.components.CoverArt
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
    currentTrackId: String?,
    songSort: SongSort,
    isScanning: Boolean,
    scanProgressCount: Int?,
    lastScanCount: Int?,
    error: String?,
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
    var selectedTab by rememberSaveable { mutableStateOf(LibraryTab.Songs) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    var actionTrack by remember { mutableStateOf<Track?>(null) }
    val sortedTracks = remember(tracks, songSort) {
        sortedLibraryTracks(tracks, songSort)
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
                    scanProgressCount = scanProgressCount,
                    lastScanCount = lastScanCount,
                    error = error,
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
                        playing = track.id == currentTrackId,
                        liked = track.id in likedTrackIds,
                        onClick = { onPlayTrackList(sortedTracks, index) },
                        onLongClick = { actionTrack = track },
                        onToggleLike = { onToggleLike(track) },
                    )
                }
            }
            LibraryTab.Albums -> {
                item { SectionLabel("Albums", small = true) }
                items(albums.chunked(2), key = { row -> row.joinToString("|") { it.id } }) { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        row.forEach { album ->
                            LibraryAlbumGridCell(
                                album = album,
                                onClick = { onAlbum(album) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (row.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
            LibraryTab.Artists -> {
                item { SectionLabel("Artists", small = true) }
                items(artists, key = { it.id }) { artist ->
                    NavRow(
                        title = artist.name,
                        subtitle = artistSubtitle(artist.albumCount, artist.songCount),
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
                        subtitle = countLabel(folder.songCount, "song"),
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
private fun LibraryAlbumGridCell(
    album: Album,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.clickable(onClick = onClick)) {
        CoverArt(
            color = album.color,
            artworkUri = album.artworkUri,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
            radius = 10.dp,
        )
        Text(
            text = album.title,
            modifier = Modifier.padding(top = 8.dp),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = albumSubtitle(album.artist, album.songCount),
            color = Dim,
            maxLines = 1,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

internal fun artistSubtitle(albumCount: Int, songCount: Int): String {
    return "${countLabel(albumCount, "album")} - ${countLabel(songCount, "song")}"
}

internal fun albumSubtitle(artist: String, songCount: Int): String {
    return "$artist - ${countLabel(songCount, "song")}"
}

internal fun sortedLibraryTracks(tracks: List<Track>, songSort: SongSort): List<Track> {
    return when (songSort) {
        SongSort.TITLE -> tracks.sortedWith(
            compareBy<Track, String>(String.CASE_INSENSITIVE_ORDER) { it.title }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.artist }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.album }
                .thenBy { it.id },
        )
        SongSort.ARTIST -> tracks.sortedWith(
            compareBy<Track, String>(String.CASE_INSENSITIVE_ORDER) { it.artist }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.album }
                .thenBy { it.id },
        )
        SongSort.DATE_ADDED -> tracks.sortedWith(
            compareByDescending<Track> { it.dateAdded }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.artist }
                .thenBy { it.id },
        )
        SongSort.DURATION -> tracks.sortedWith(
            compareByDescending<Track> { it.durationMs }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.artist }
                .thenBy { it.id },
        )
    }
}

internal fun countLabel(count: Int, singular: String): String {
    val displayCount = count.coerceAtLeast(0)
    val label = if (displayCount == 1) singular else "${singular}s"
    return "$displayCount $label"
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
