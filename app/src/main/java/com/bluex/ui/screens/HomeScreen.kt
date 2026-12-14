package com.bluex.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.bluex.data.model.Album
import com.bluex.data.model.Track
import com.bluex.data.model.matchesAlbum
import com.bluex.ui.LibraryEmptyState
import com.bluex.ui.components.CoverArt
import com.bluex.ui.theme.BackgroundTop
import com.bluex.ui.theme.Dim
import com.bluex.ui.theme.Gold
import com.bluex.ui.theme.Ink

@Composable
fun HomeScreen(
    albums: List<Album>,
    recentlyPlayed: List<Track>,
    recentlyAdded: List<Track>,
    isScanning: Boolean,
    scanProgressCount: Int?,
    lastScanCount: Int?,
    error: String?,
    onRescan: () -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    onAlbum: (Album) -> Unit,
    onShuffleAll: () -> Unit,
) {
    val recentAlbums = remember(recentlyPlayed, albums) { recentAlbums(recentlyPlayed, albums) }
    val newAlbums = remember(recentlyAdded, albums) { recentlyAddedAlbums(recentlyAdded, albums) }
    val songCount = recentlyAdded.size
    if (albums.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(BackgroundTop, Ink)))
                .padding(horizontal = 20.dp),
        ) {
            AppHeader(title = "Bluex", onSearch = onSearch, onSettings = onSettings)
            LibraryEmptyState(
                isScanning = isScanning,
                scanProgressCount = scanProgressCount,
                lastScanCount = lastScanCount,
                error = error,
                onRescan = onRescan,
                modifier = Modifier.weight(1f),
            )
        }
        return
    }
    // One scrolling grid so the header and rails scroll away with the albums.
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BackgroundTop, Ink))),
    ) {
        item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
            Column {
                AppHeader(title = "Bluex", onSearch = onSearch, onSettings = onSettings)
                if (songCount > 0) {
                    Button(
                        onClick = onShuffleAll,
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Shuffle all · ${countLabel(songCount, "song")}", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        if (recentAlbums.isNotEmpty()) {
            item(key = "recent", span = { GridItemSpan(maxLineSpan) }) {
                AlbumRail(label = "Recently played", albums = recentAlbums, onAlbum = onAlbum)
            }
        }
        if (newAlbums.isNotEmpty()) {
            item(key = "new", span = { GridItemSpan(maxLineSpan) }) {
                AlbumRail(label = "Recently added", albums = newAlbums, onAlbum = onAlbum)
            }
        }
        item(key = "albums-label", span = { GridItemSpan(maxLineSpan) }) {
            SectionLabel("Your albums")
        }
        items(albums, key = { it.id }) { album ->
            AlbumGridCell(album = album, onClick = { onAlbum(album) })
        }
    }
}

@Composable
private fun AlbumRail(label: String, albums: List<Album>, onAlbum: (Album) -> Unit) {
    Column {
        SectionLabel(label, small = true)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(albums, key = { it.id }) { album ->
                AlbumRailCard(album = album, onClick = { onAlbum(album) })
            }
        }
    }
}

@Composable
fun AppHeader(title: String, onSearch: (() -> Unit)? = null, onSettings: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 46.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        val text = if (title == "Bluex") {
            buildAnnotatedString {
                append("Blu")
                withStyle(SpanStyle(color = Gold, fontStyle = FontStyle.Italic)) { append("ex") }
            }
        } else {
            buildAnnotatedString { append(title) }
        }
        Text(text = text, style = MaterialTheme.typography.headlineSmall)
        if (onSearch != null || onSettings != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onSearch != null) {
                    IconButton(onClick = onSearch) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search", tint = Dim)
                    }
                }
                if (onSettings != null) {
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = Dim)
                    }
                }
            }
        } else {
            Spacer(modifier = Modifier.size(48.dp))
        }
    }
}

@Composable
fun SectionLabel(text: String, small: Boolean = false) {
    Text(
        text = if (small) text.uppercase() else text,
        modifier = Modifier.padding(top = if (small) 4.dp else 18.dp, bottom = 10.dp),
        color = if (small) Dim else MaterialTheme.colorScheme.onBackground,
        style = if (small) MaterialTheme.typography.labelSmall else MaterialTheme.typography.headlineSmall,
    )
}

/** Albums of the newest files, newest first. */
internal fun recentlyAddedAlbums(tracks: List<Track>, albums: List<Album>, limit: Int = 10): List<Album> {
    return tracks
        .sortedByDescending { it.dateAdded }
        .asSequence()
        .mapNotNull { track -> albums.firstOrNull { album -> track.matchesAlbum(album) } }
        .distinctBy { it.id }
        .take(limit)
        .toList()
}

internal fun recentAlbums(recentlyPlayed: List<Track>, albums: List<Album>): List<Album> {
    return recentlyPlayed
        .mapNotNull { track -> albums.firstOrNull { album -> track.matchesAlbum(album) } }
        .distinctBy { it.id }
        .take(8)
}
@Composable
private fun AlbumRailCard(album: Album, onClick: () -> Unit) {
    Column(modifier = Modifier.size(width = 106.dp, height = 150.dp).clickable(onClick = onClick)) {
        CoverArt(color = album.color, artworkUri = album.artworkUri, modifier = Modifier.size(106.dp), radius = 10.dp)
        Text(
            text = album.title,
            modifier = Modifier.padding(top = 8.dp),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            style = MaterialTheme.typography.bodySmall,
        )
        Text(text = album.artist, color = Dim, maxLines = 1, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun AlbumGridCell(album: Album, onClick: () -> Unit) {
    Column(modifier = Modifier.clickable(onClick = onClick)) {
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
        )
        Text(text = album.artist, color = Dim, maxLines = 1, style = MaterialTheme.typography.bodySmall)
        Spacer(modifier = Modifier.height(2.dp))
    }
}
