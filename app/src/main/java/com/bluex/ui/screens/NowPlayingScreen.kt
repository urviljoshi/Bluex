package com.bluex.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bluex.data.model.PlaybackState
import com.bluex.data.model.Playlist
import com.bluex.data.model.RepeatMode
import com.bluex.data.model.Track
import com.bluex.ui.components.NavRow
import com.bluex.ui.components.TrackRow
import com.bluex.ui.components.Turntable
import com.bluex.ui.theme.BackgroundTop
import com.bluex.ui.theme.Dim
import com.bluex.ui.theme.Gold
import com.bluex.ui.theme.GoldDark
import com.bluex.ui.theme.Ink

@Composable
fun NowPlayingScreen(
    playback: PlaybackState,
    playlists: List<Playlist>,
    isCurrentLiked: Boolean,
    onCollapse: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onToggleLike: (Track) -> Unit,
    onAddToPlaylist: (Playlist, Track) -> Unit,
    onPlayQueueIndex: (Int) -> Unit,
    onRemoveQueueIndex: (Int) -> Unit,
    onMoveQueueIndex: (Int, Int) -> Unit,
) {
    val current = playback.current
    var showPlaylistPicker by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BackgroundTop, Ink)))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 46.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onCollapse) {
                Icon(Icons.Rounded.ExpandMore, contentDescription = "Collapse", tint = GoldDark)
            }
            Text(
                "Turntable",
                color = GoldDark,
                fontWeight = FontWeight.Bold,
                letterSpacing = MaterialTheme.typography.labelSmall.letterSpacing,
                style = MaterialTheme.typography.labelSmall,
            )
            IconButton(onClick = { showPlaylistPicker = current != null }) {
                Icon(Icons.Rounded.MoreHoriz, contentDescription = "More", tint = GoldDark)
            }
        }
        Spacer(modifier = Modifier.height(32.dp))
        Turntable(isPlaying = playback.isPlaying)
        Spacer(modifier = Modifier.height(24.dp))
        Text(current?.title ?: "Nothing playing", style = MaterialTheme.typography.headlineSmall)
        Text(
            current?.let { "${it.artist} - ${it.album}" } ?: "Pick a song from your library",
            color = GoldDark,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(modifier = Modifier.height(24.dp))
        ProgressBar(playback = playback, onSeek = onSeek)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 12.dp)) {
            IconButton(
                onClick = { current?.let(onToggleLike) },
                enabled = current != null,
            ) {
                Icon(
                    if (isCurrentLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isCurrentLiked) "Unlike" else "Like",
                    tint = if (isCurrentLiked) Gold else GoldDark,
                )
            }
            IconButton(
                onClick = { showPlaylistPicker = current != null },
                enabled = current != null,
            ) {
                Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = "Add to playlist", tint = GoldDark)
            }
            IconButton(
                onClick = { showQueue = playback.queue.isNotEmpty() },
                enabled = playback.queue.isNotEmpty(),
            ) {
                Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "Queue", tint = GoldDark)
            }
        }
        Spacer(modifier = Modifier.height(28.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onShuffle) {
                Icon(
                    Icons.Rounded.Shuffle,
                    contentDescription = "Shuffle",
                    tint = if (playback.shuffle) Gold else MaterialTheme.colorScheme.onSurface,
                )
            }
            IconButton(onClick = onPrevious) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = MaterialTheme.colorScheme.onSurface)
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(Gold, GoldDark)))
                    .padding(18.dp),
                contentAlignment = Alignment.Center,
            ) {
                IconButton(onClick = onPlayPause) {
                    Icon(
                        if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playback.isPlaying) "Pause" else "Play",
                        tint = Ink,
                    )
                }
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = MaterialTheme.colorScheme.onSurface)
            }
            IconButton(onClick = onRepeat) {
                Icon(
                    Icons.Rounded.Repeat,
                    contentDescription = "Repeat",
                    tint = if (playback.repeat != RepeatMode.OFF) Gold else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
    if (showPlaylistPicker && current != null) {
        AddToPlaylistDialog(
            playlists = playlists,
            track = current,
            onDismiss = { showPlaylistPicker = false },
            onAdd = { playlist, track ->
                onAddToPlaylist(playlist, track)
                showPlaylistPicker = false
            },
        )
    }
    if (showQueue) {
        QueueDialog(
            playback = playback,
            onDismiss = { showQueue = false },
            onPlayIndex = { index ->
                onPlayQueueIndex(index)
                showQueue = false
            },
            onRemoveIndex = onRemoveQueueIndex,
            onMoveIndex = onMoveQueueIndex,
        )
    }
}

@Composable
private fun AddToPlaylistDialog(
    playlists: List<Playlist>,
    track: Track,
    onDismiss: () -> Unit,
    onAdd: (Playlist, Track) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to playlist") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (playlists.isEmpty()) {
                    Text("Create a playlist first, then add this track.", color = GoldDark)
                } else {
                    playlists.forEach { playlist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            NavRow(
                                title = playlist.name,
                                subtitle = "${playlist.count} songs",
                                color = playlist.color,
                            )
                            IconButton(onClick = { onAdd(playlist, track) }) {
                                Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = "Add", tint = Gold)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        },
        containerColor = com.bluex.ui.theme.Surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun QueueDialog(
    playback: PlaybackState,
    onDismiss: () -> Unit,
    onPlayIndex: (Int) -> Unit,
    onRemoveIndex: (Int) -> Unit,
    onMoveIndex: (Int, Int) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Queue") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                playback.queue.forEachIndexed { index, track ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TrackRow(
                            modifier = Modifier.weight(1f),
                            number = index + 1,
                            title = track.title,
                            subtitle = "${track.artist} - ${track.album}",
                            duration = track.duration,
                            color = track.color,
                            artworkUri = track.artworkUri,
                            playing = index == playback.index,
                            onClick = { onPlayIndex(index) },
                        )
                        IconButton(onClick = { onMoveIndex(index, -1) }, enabled = index > 0) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = Dim)
                        }
                        IconButton(onClick = { onMoveIndex(index, 1) }, enabled = index < playback.queue.lastIndex) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = Dim)
                        }
                        IconButton(onClick = { onRemoveIndex(index) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Remove from queue", tint = Dim)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        },
        containerColor = com.bluex.ui.theme.Surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun ProgressBar(playback: PlaybackState, onSeek: (Long) -> Unit) {
    val fraction = if (playback.durationMs <= 0L) 0f else (playback.positionMs.toFloat() / playback.durationMs).coerceIn(0f, 1f)
    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = fraction,
            onValueChange = { value -> onSeek((playback.durationMs * value).toLong()) },
            enabled = playback.durationMs > 0L,
            colors = SliderDefaults.colors(
                thumbColor = Gold,
                activeTrackColor = Gold,
                inactiveTrackColor = Dim.copy(alpha = 0.35f),
                disabledThumbColor = Dim,
                disabledActiveTrackColor = Dim.copy(alpha = 0.35f),
                disabledInactiveTrackColor = Dim.copy(alpha = 0.2f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(playback.positionMs.formatTime(), color = GoldDark, style = MaterialTheme.typography.bodySmall)
            Text("-${(playback.durationMs - playback.positionMs).coerceAtLeast(0).formatTime()}", color = GoldDark, style = MaterialTheme.typography.bodySmall)
        }
    }
}

private fun Long.formatTime(): String {
    val totalSeconds = this / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}
