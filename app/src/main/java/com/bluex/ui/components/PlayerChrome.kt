package com.bluex.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.material3.IconButton
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import com.bluex.ui.theme.Cream
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bluex.data.model.PlaybackState
import com.bluex.data.model.playbackProgressFraction
import com.bluex.ui.Screen
import com.bluex.ui.theme.Dim
import com.bluex.ui.theme.Gold
import com.bluex.ui.theme.Ink
import com.bluex.ui.theme.Line
import com.bluex.ui.theme.Surface

@Composable
fun MiniPlayer(
    playback: PlaybackState,
    onOpenNowPlaying: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit = {},
) {
    val current = playback.current ?: return
    val transportEnabled = playbackTransportEnabled(playback)
    val swipeThreshold = with(LocalDensity.current) { 72.dp.toPx() }
    val shape = RoundedCornerShape(14.dp)
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Surface)
                .border(1.dp, Line, shape)
                .clickable(onClickLabel = "Open player", onClick = onOpenNowPlaying)
                // Swipe left for next, right for previous.
                .pointerInput(transportEnabled, swipeThreshold) {
                    if (!transportEnabled) return@pointerInput
                    var dragged = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { dragged = 0f },
                        onHorizontalDrag = { _, amount -> dragged += amount },
                        onDragEnd = {
                            when {
                                dragged <= -swipeThreshold -> onNext()
                                dragged >= swipeThreshold -> onPrevious()
                            }
                        },
                    )
                }
                .padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CoverArt(color = current.color, artworkUri = current.artworkUri, modifier = Modifier.size(40.dp), radius = 8.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = current.title,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = current.artist,
                    color = Dim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            IconButton(onClick = onPlayPause, enabled = transportEnabled) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (transportEnabled) Gold else Dim.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playback.isPlaying) "Pause" else "Play",
                        tint = if (transportEnabled) Ink else Dim,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            IconButton(onClick = onNext, enabled = transportEnabled) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    tint = if (transportEnabled) Cream else Dim.copy(alpha = 0.5f),
                )
            }
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .height(2.dp),
        ) {
            val y = size.height / 2
            drawLine(color = Line, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = size.height)
            drawLine(
                color = Gold,
                start = Offset(0f, y),
                end = Offset(size.width * playbackProgressFraction(playback.positionMs, playback.durationMs), y),
                strokeWidth = size.height,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
fun BottomTabs(current: Screen, onSelect: (Screen) -> Unit) {
    NavigationBar(containerColor = Ink, tonalElevation = 0.dp) {
        listOf(
            TabItem(Screen.Home, Icons.Rounded.Home, "Home"),
            TabItem(Screen.Search, Icons.Rounded.Search, "Search"),
            TabItem(Screen.Library, Icons.Rounded.LibraryMusic, "Library"),
            TabItem(Screen.Playlists, Icons.Rounded.MusicNote, "Playlists"),
        ).forEach { item ->
            NavigationBarItem(
                selected = current == item.screen,
                onClick = { onSelect(item.screen) },
                icon = { Icon(item.icon, contentDescription = item.label) },
                label = { Text(item.label) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Gold,
                    selectedTextColor = Gold,
                    unselectedIconColor = Dim,
                    unselectedTextColor = Dim,
                    indicatorColor = Surface,
                ),
            )
        }
    }
}

private data class TabItem(
    val screen: Screen,
    val icon: ImageVector,
    val label: String,
)
