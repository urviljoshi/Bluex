package com.bluex.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bluex.data.model.CoverColor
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
fun PlaylistDetailScreen(
    playlist: Playlist?,
    isLikedSongs: Boolean,
    tracks: List<Track>,
    playlists: List<Playlist>,
    likedTrackIds: Set<String>,
    currentTrackId: String?,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onPlayTrack: (Int) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Playlist, Track) -> Unit,
    onGoToAlbum: (Track) -> Unit,
    onGoToArtist: (Track) -> Unit,
    onToggleLike: (Track) -> Unit,
    onRemoveTrack: (Track) -> Unit,
    onMoveTrack: (Track, Int) -> Unit,
) {
    val title = if (isLikedSongs) "Liked Songs" else playlist?.name ?: "Playlist"
    val subtitle = countLabel(tracks.size, "song")
    var actionTrack by remember { mutableStateOf<Track?>(null) }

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
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Dim)
                }
            }
        }
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                CoverArt(
                    color = playlist?.color ?: CoverColor.Gold,
                    modifier = Modifier.size(132.dp),
                    radius = 12.dp,
                )
                Text(
                    text = title,
                    modifier = Modifier.padding(top = 16.dp),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(subtitle, color = Dim, style = MaterialTheme.typography.bodyMedium)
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
                    onClick = onPlayAll,
                    enabled = tracks.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(100.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Text("Play", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onShuffle,
                    enabled = tracks.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(100.dp),
                    border = BorderStroke(1.dp, Line),
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null)
                    Text("Shuffle", fontWeight = FontWeight.Bold)
                }
            }
        }
        if (tracks.isEmpty()) {
            item {
                Text(
                    text = if (isLikedSongs) "Songs you like will appear here." else "Add songs from Now Playing.",
                    color = Dim,
                    modifier = Modifier.padding(top = 20.dp),
                )
            }
        } else {
            itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TrackRow(
                        modifier = Modifier.weight(1f),
                        number = index + 1,
                        title = track.title,
                        subtitle = "${track.artist} - ${track.album}",
                        duration = track.duration,
                        color = track.color,
                        artworkUri = track.artworkUri,
                        playing = track.id == currentTrackId,
                        liked = track.id in likedTrackIds,
                        onClick = { onPlayTrack(index) },
                        onLongClick = { actionTrack = track },
                        onToggleLike = { onToggleLike(track) },
                    )
                    if (!isLikedSongs) {
                        IconButton(onClick = { onMoveTrack(track, -1) }, enabled = index > 0) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = Dim)
                        }
                        IconButton(onClick = { onMoveTrack(track, 1) }, enabled = index < tracks.lastIndex) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = Dim)
                        }
                    }
                    IconButton(onClick = { onRemoveTrack(track) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = Dim)
                    }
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
            onRemoveFromCollection = onRemoveTrack,
            removeFromCollectionLabel = if (isLikedSongs) {
                "Remove from Liked Songs"
            } else {
                "Remove from playlist"
            },
        )
    }
}
