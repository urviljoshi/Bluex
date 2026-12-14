package com.bluex.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import coil3.compose.AsyncImage
import com.bluex.data.model.queueIndicesInPlayOrder
import com.bluex.ui.theme.GoldDeep
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bluex.data.model.PlaybackState
import com.bluex.data.model.Playlist
import com.bluex.data.model.RepeatMode
import com.bluex.data.model.Track
import com.bluex.data.model.playbackProgressFraction
import com.bluex.ui.components.NavRow
import com.bluex.ui.components.TrackRow
import com.bluex.ui.components.Turntable
import com.bluex.ui.components.playbackTransportEnabled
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
    reduceMotion: Boolean,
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
    val transportEnabled = playbackTransportEnabled(playback)
    val collapseDragThreshold = with(LocalDensity.current) { 96.dp.toPx() }
    val scrollState = rememberScrollState()
    var showPlaylistPicker by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .pointerInput(onCollapse, collapseDragThreshold) {
                var downwardDrag = 0f
                detectVerticalDragGestures(
                    onDragStart = { downwardDrag = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        if (dragAmount > 0f) downwardDrag += dragAmount
                    },
                    onDragEnd = {
                        if (downwardDrag >= collapseDragThreshold) onCollapse()
                    },
                    onDragCancel = { downwardDrag = 0f },
                )
            },
    ) {
        ArtworkBackdrop(artworkUri = current?.artworkUri)
        val compactLayout = maxHeight < 700.dp
        val turntableSize = when {
            maxHeight >= 840.dp -> 340.dp
            maxHeight >= 760.dp -> 300.dp
            maxHeight >= 700.dp -> 264.dp
            else -> 230.dp
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxSize()
                .then(if (compactLayout) Modifier.verticalScroll(scrollState) else Modifier)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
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
                IconButton(
                    onClick = { showPlaylistPicker = true },
                    enabled = current != null,
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.PlaylistAdd,
                        contentDescription = "Add to playlist",
                        tint = if (current == null) Dim else GoldDark,
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.height(if (compactLayout) 14.dp else 6.dp))
                Turntable(
                    isPlaying = playback.isPlaying,
                    reduceMotion = reduceMotion,
                    artworkUri = current?.artworkUri,
                    color = current?.color,
                    size = turntableSize,
                )
            }
            if (compactLayout) {
                Spacer(modifier = Modifier.height(12.dp))
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TrackMetadata(track = current)
                Spacer(modifier = Modifier.height(if (compactLayout) 14.dp else 10.dp))
                ProgressBar(playback = playback, onSeek = onSeek)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 8.dp)) {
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
                        onClick = { showPlaylistPicker = true },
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
            }
            Spacer(modifier = Modifier.height(if (compactLayout) 12.dp else 2.dp))

            TransportControls(
                playback = playback,
                transportEnabled = transportEnabled,
                onShuffle = onShuffle,
                onPrevious = onPrevious,
                onPlayPause = onPlayPause,
                onNext = onNext,
                onRepeat = onRepeat,
                modifier = Modifier.padding(
                    bottom = if (compactLayout) 20.dp else 16.dp,
                ),
            )
        }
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
private fun TrackMetadata(track: Track?) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = track?.title ?: "Nothing playing",
            modifier = Modifier.fillMaxWidth(),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.headlineSmall,
        )
        Spacer(modifier = Modifier.height(6.dp))
        if (track == null) {
            Text(
                text = "Pick a song from your library",
                modifier = Modifier.fillMaxWidth(),
                color = GoldDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            Text(
                text = track.artist,
                modifier = Modifier.fillMaxWidth(),
                color = GoldDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = track.album,
                modifier = Modifier.fillMaxWidth(),
                color = Dim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun TransportControls(
    playback: PlaybackState,
    transportEnabled: Boolean,
    onShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onRepeat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(onClick = onShuffle, enabled = transportEnabled) {
            Icon(
                Icons.Rounded.Shuffle,
                contentDescription = shuffleContentDescription(playback.shuffle),
                tint = if (!transportEnabled) Dim else if (playback.shuffle) Gold else MaterialTheme.colorScheme.onSurface,
            )
        }
        IconButton(onClick = onPrevious, enabled = transportEnabled) {
            Icon(
                Icons.Rounded.SkipPrevious,
                contentDescription = "Previous",
                tint = if (transportEnabled) MaterialTheme.colorScheme.onSurface else Dim,
            )
        }
        PlayButton(isPlaying = playback.isPlaying, enabled = transportEnabled, onClick = onPlayPause)
        IconButton(onClick = onNext, enabled = transportEnabled) {
            Icon(
                Icons.Rounded.SkipNext,
                contentDescription = "Next",
                tint = if (transportEnabled) MaterialTheme.colorScheme.onSurface else Dim,
            )
        }
        IconButton(onClick = onRepeat, enabled = transportEnabled) {
            Icon(
                if (playback.repeat == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                contentDescription = repeatContentDescription(playback.repeat),
                tint = if (!transportEnabled) Dim else if (playback.repeat != RepeatMode.OFF) Gold else MaterialTheme.colorScheme.onSurface,
            )
        }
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
            LazyColumn(
                modifier = Modifier.heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (playlists.isEmpty()) {
                    item {
                        Text("Create a playlist first, then add this track.", color = GoldDark)
                    }
                } else {
                    items(playlists, key = { it.id }) { playlist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            NavRow(
                                title = playlist.name,
                                subtitle = countLabel(playlist.count, "song"),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QueueDialog(
    playback: PlaybackState,
    onDismiss: () -> Unit,
    onPlayIndex: (Int) -> Unit,
    onRemoveIndex: (Int) -> Unit,
    onMoveIndex: (Int, Int) -> Unit,
) {
    // Shown in the order tracks will actually play, so shuffle is reflected. Reordering is
    // offered only in normal order, where "move up" means what it says.
    val order = playback.queueIndicesInPlayOrder()
    val canReorder = !playback.shuffle
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = order.indexOf(playback.index).coerceAtLeast(0),
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = com.bluex.ui.theme.Surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Queue", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            Text(
                text = if (playback.shuffle) "SHUFFLED · ${countLabel(order.size, "song")}" else countLabel(order.size, "song").uppercase(),
                color = Dim,
                style = MaterialTheme.typography.labelSmall,
            )
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.padding(bottom = 16.dp),
            contentPadding = PaddingValues(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            itemsIndexed(order, key = { _, queueIndex -> "${playback.queue[queueIndex].id}-$queueIndex" }) { position, queueIndex ->
                val track = playback.queue[queueIndex]
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TrackRow(
                        modifier = Modifier.weight(1f),
                        number = position + 1,
                        title = track.title,
                        subtitle = "${track.artist} · ${track.album}",
                        color = track.color,
                        artworkUri = track.artworkUri,
                        playing = queueItemPlaying(playback, queueIndex, track),
                        onClick = { onPlayIndex(queueIndex) },
                    )
                    if (canReorder) {
                        IconButton(onClick = { onMoveIndex(queueIndex, -1) }, enabled = queueIndex > 0) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = Dim)
                        }
                        IconButton(onClick = { onMoveIndex(queueIndex, 1) }, enabled = queueIndex < playback.queue.lastIndex) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = Dim)
                        }
                    }
                    IconButton(onClick = { onRemoveIndex(queueIndex) }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove from queue", tint = Dim)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayButton(isPlaying: Boolean, enabled: Boolean, onClick: () -> Unit) {
    // 62dp gold disc with a warm glow, per the design spec; the glow is the only one in the app.
    Box(
        modifier = Modifier
            .size(62.dp)
            .shadow(
                elevation = if (enabled) 14.dp else 0.dp,
                shape = CircleShape,
                ambientColor = GoldDeep,
                spotColor = GoldDeep,
            )
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    if (enabled) listOf(Gold, GoldDeep) else listOf(Dim.copy(alpha = 0.45f), Dim.copy(alpha = 0.25f)),
                ),
            )
            .clickable(
                enabled = enabled,
                onClickLabel = if (isPlaying) "Pause" else "Play",
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (isPlaying) "Pause" else "Play",
            tint = if (enabled) Ink else Dim,
            modifier = Modifier.size(30.dp),
        )
    }
}

@Composable
private fun ArtworkBackdrop(artworkUri: String?) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (!artworkUri.isNullOrBlank()) {
            // Blur needs Android 12+; on older versions the low alpha keeps the art a faint wash.
            AsyncImage(
                model = artworkUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(48.dp)
                    .alpha(0.28f),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(BackgroundTop.copy(alpha = 0.72f), Ink.copy(alpha = 0.94f), Ink))),
        )
    }
}

@Composable
private fun ProgressBar(playback: PlaybackState, onSeek: (Long) -> Unit) {
    val fraction = playbackProgressFraction(playback.positionMs, playback.durationMs)
    // While dragging, show the thumb and time where the finger is; seek once on release
    // instead of sending a seek for every drag frame.
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val shownFraction = dragFraction ?: fraction
    val shownPositionMs = dragFraction?.let { (playback.durationMs * it).toLong() } ?: playback.positionMs
    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = shownFraction,
            onValueChange = { value -> dragFraction = value },
            onValueChangeFinished = {
                dragFraction?.let { onSeek((playback.durationMs * it).toLong()) }
                dragFraction = null
            },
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
            Text(
                formatPlaybackTime(elapsedPlaybackTime(shownPositionMs, playback.durationMs)),
                color = GoldDark,
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                "-${formatPlaybackTime(remainingPlaybackTime(shownPositionMs, playback.durationMs))}",
                color = GoldDark,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

internal fun elapsedPlaybackTime(positionMs: Long, durationMs: Long): Long {
    return if (durationMs > 0L) positionMs.coerceIn(0L, durationMs) else positionMs.coerceAtLeast(0L)
}

internal fun remainingPlaybackTime(positionMs: Long, durationMs: Long): Long {
    return if (durationMs <= 0L) 0L else (durationMs - positionMs).coerceIn(0L, durationMs)
}

internal fun formatPlaybackTime(ms: Long): String {
    val totalSeconds = ms.coerceAtLeast(0L) / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}

internal fun shuffleContentDescription(enabled: Boolean): String {
    return if (enabled) "Shuffle on" else "Shuffle off"
}

internal fun repeatContentDescription(repeat: RepeatMode): String {
    return when (repeat) {
        RepeatMode.OFF -> "Repeat off"
        RepeatMode.ALL -> "Repeat all"
        RepeatMode.ONE -> "Repeat one"
    }
}

internal fun queueItemPlaying(playback: PlaybackState, index: Int, track: Track): Boolean {
    return index == playback.index &&
        playback.current?.id == track.id &&
        playback.queue.getOrNull(index)?.id == track.id
}
