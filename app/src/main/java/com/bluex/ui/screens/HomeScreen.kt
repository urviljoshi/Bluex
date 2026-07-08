package com.bluex.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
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
    isScanning: Boolean,
    lastScanCount: Int?,
    error: String?,
    onRescan: () -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    onAlbum: (Album) -> Unit,
    onPlayTrack: (Track) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(BackgroundTop, Ink)))
            .padding(horizontal = 20.dp),
    ) {
        AppHeader(title = "Bluex", onSearch = onSearch, onSettings = onSettings)
        if (albums.isEmpty()) {
            LibraryEmptyState(
                isScanning = isScanning,
                lastScanCount = lastScanCount,
                error = error,
                onRescan = onRescan,
                modifier = Modifier.weight(1f),
            )
            return@Column
        }
        if (recentlyPlayed.isNotEmpty()) {
            SectionLabel("Recently played", small = true)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                recentlyPlayed.take(8).forEach { track ->
                    TrackRailCard(track = track, onClick = { onPlayTrack(track) })
                }
            }
        }
        SectionLabel("Your albums")
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(albums) { album ->
                AlbumGridCell(album = album, onClick = { onAlbum(album) })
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
        text = text,
        modifier = Modifier.padding(top = if (small) 4.dp else 18.dp, bottom = 10.dp),
        color = if (small) Dim else MaterialTheme.colorScheme.onBackground,
        style = if (small) MaterialTheme.typography.labelSmall else MaterialTheme.typography.headlineSmall,
    )
}

@Composable
private fun TrackRailCard(track: Track, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .size(width = 106.dp, height = 150.dp)
            .clickable(onClick = onClick),
    ) {
        CoverArt(color = track.color, artworkUri = track.artworkUri, modifier = Modifier.size(106.dp), radius = 10.dp)
        Text(
            text = track.title,
            modifier = Modifier.padding(top = 8.dp),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            style = MaterialTheme.typography.bodySmall,
        )
        Text(text = track.artist, color = Dim, maxLines = 1, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun AlbumRailCard(album: Album, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .size(width = 106.dp, height = 150.dp)
            .clickable(onClick = onClick),
    ) {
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
