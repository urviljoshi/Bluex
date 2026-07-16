package com.bluex.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bluex.data.model.Album
import com.bluex.data.model.Artist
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
fun ArtistDetailScreen(
    artist: Artist?,
    albums: List<Album>,
    tracks: List<Track>,
    playlists: List<Playlist>,
    likedTrackIds: Set<String>,
    currentTrackId: String?,
    onBack: () -> Unit,
    onAlbum: (Album) -> Unit,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onPlayTrack: (Int) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Playlist, Track) -> Unit,
    onGoToAlbum: (Track) -> Unit,
    onGoToArtist: (Track) -> Unit,
    onToggleLike: (Track) -> Unit,
) {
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
                    color = artist?.color ?: com.bluex.data.model.CoverColor.Gold,
                    artworkUri = artist?.artworkUri,
                    modifier = Modifier.size(112.dp),
                    radius = 56.dp,
                    round = true,
                )
                Text(
                    text = artist?.name ?: "Artist",
                    modifier = Modifier.padding(top = 16.dp),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = artist?.let { artistSubtitle(it.albumCount, it.songCount) }
                        ?: artistSubtitle(albums.size, tracks.size),
                    color = Dim,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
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
        if (albums.isNotEmpty()) {
            item {
                SectionLabel("Albums", small = true)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(albums, key = { it.id }) { album ->
                        ArtistAlbumTile(album = album, onClick = { onAlbum(album) })
                    }
                }
            }
        }
        item {
            SectionLabel("Songs", small = true)
        }
        if (tracks.isEmpty()) {
            item {
                Text("No songs found for this artist.", color = Dim, modifier = Modifier.padding(top = 8.dp))
            }
        } else {
            itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
                TrackRow(
                    number = index + 1,
                    title = track.title,
                    subtitle = track.album,
                    duration = track.duration,
                    color = track.color,
                    artworkUri = track.artworkUri,
                    playing = track.id == currentTrackId,
                    liked = track.id in likedTrackIds,
                    onClick = { onPlayTrack(index) },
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

@Composable
private fun ArtistAlbumTile(album: Album, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .size(width = 112.dp, height = 164.dp)
            .clickable(onClick = onClick),
    ) {
        CoverArt(color = album.color, artworkUri = album.artworkUri, modifier = Modifier.size(112.dp), radius = 10.dp)
        Text(
            text = album.title,
            modifier = Modifier.padding(top = 8.dp),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall,
        )
        Text(
            text = albumDetailSubtitle(album.year, album.songCount, album.duration),
            color = Dim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(modifier = Modifier.size(2.dp))
    }
}
