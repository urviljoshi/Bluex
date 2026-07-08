package com.bluex.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bluex.data.model.Album
import com.bluex.data.model.Playlist
import com.bluex.data.model.Track
import com.bluex.ui.components.CoverArt
import com.bluex.ui.components.TrackActionsDialog
import com.bluex.ui.components.TrackRow
import com.bluex.ui.theme.Dim
import com.bluex.ui.theme.Gold
import com.bluex.ui.theme.Ink
import com.bluex.ui.theme.Line

@Composable
fun AlbumScreen(
    album: Album?,
    tracks: List<Track>,
    playlists: List<Playlist>,
    likedTrackIds: Set<String>,
    currentTrackId: String?,
    onPlayAlbum: () -> Unit,
    onShuffleAlbum: () -> Unit,
    onPlayTrack: (List<Track>, Int) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Playlist, Track) -> Unit,
    onGoToAlbum: (Track) -> Unit,
    onGoToArtist: (Track) -> Unit,
    onToggleLike: (Track) -> Unit,
    onBack: () -> Unit,
) {
    var actionTrack by remember { mutableStateOf<Track?>(null) }
    val albumTracks = if (album == null) emptyList() else tracks.filter { it.matchesAlbum(album) }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .padding(horizontal = 20.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 46.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Dim)
                }
                IconButton(onClick = {}) {
                    Icon(Icons.Rounded.MoreHoriz, contentDescription = "More", tint = Dim)
                }
            }
        }
        if (album == null) {
            item {
                Text(
                    text = "Album unavailable",
                    modifier = Modifier.padding(top = 32.dp),
                    color = Dim,
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
        } else {
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    CoverArt(color = album.color, artworkUri = album.artworkUri, modifier = Modifier.size(154.dp), radius = 12.dp)
                    Text(
                        text = album.title,
                        modifier = Modifier.padding(top = 16.dp),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(text = album.artist, color = Gold, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = albumDetailSubtitle(album.year, album.songCount, album.duration),
                        color = Dim,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(
                        onClick = onPlayAlbum,
                        enabled = albumTracks.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Text("Play", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onShuffleAlbum,
                        enabled = albumTracks.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                        border = BorderStroke(1.dp, Line),
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null)
                        Text("Shuffle", fontWeight = FontWeight.Bold)
                    }
                }
            }
            itemsIndexed(albumTracks, key = { _, track -> track.id }) { index, track ->
                TrackRow(
                    number = index + 1,
                    title = track.title,
                    subtitle = if (index == 0) track.artist else null,
                    duration = track.duration,
                    artworkUri = track.artworkUri,
                    playing = track.id == currentTrackId,
                    liked = track.id in likedTrackIds,
                    onClick = { onPlayTrack(albumTracks, index) },
                    onLongClick = { actionTrack = track },
                    onToggleLike = { onToggleLike(track) },
                )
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

private fun Track.matchesAlbum(album: Album): Boolean {
    val effectiveAlbumArtist = albumArtist?.takeIf { it.isNotBlank() } ?: artist
    return this.album == album.title && effectiveAlbumArtist == album.artist
}

internal fun albumDetailSubtitle(year: String, songCount: Int, duration: String): String {
    return listOfNotNull(
        year.takeIf { it.isNotBlank() },
        "$songCount songs",
        duration.takeIf { it.isNotBlank() },
    ).joinToString(" - ")
}
