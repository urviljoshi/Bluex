package com.bluex.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
) {
    val current = playback.current ?: return
    val transportEnabled = playbackTransportEnabled(playback)
    Row(
        modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onOpenNowPlaying)
            .background(Surface)
            .border(1.dp, Line, RoundedCornerShape(14.dp))
            .padding(10.dp),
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
            Text(text = current.artist, color = Dim, style = MaterialTheme.typography.bodySmall)
        }
        Icon(
            imageVector = Icons.Rounded.SkipNext,
            contentDescription = "Next",
            tint = if (transportEnabled) Dim else Dim.copy(alpha = 0.5f),
            modifier = Modifier.clickable(enabled = transportEnabled, onClick = onNext),
        )
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .clickable(enabled = transportEnabled, onClick = onPlayPause)
                .background(if (transportEnabled) Gold else Dim.copy(alpha = 0.35f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (playback.isPlaying) "Pause" else "Play",
                tint = if (transportEnabled) Ink else Dim,
                modifier = Modifier.size(18.dp),
            )
        }
    }
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .padding(horizontal = 12.dp),
    ) {
        drawLine(
            color = Gold,
            start = Offset.Zero,
            end = Offset(size.width * playbackProgressFraction(playback.positionMs, playback.durationMs), 0f),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round,
        )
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
