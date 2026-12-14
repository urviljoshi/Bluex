package com.bluex.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.padding
import com.bluex.ui.theme.Line
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bluex.data.model.CoverColor
import com.bluex.data.model.Playlist
import com.bluex.data.model.Track
import com.bluex.ui.theme.Dim
import com.bluex.ui.theme.Gold
import com.bluex.ui.theme.Surface

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackRow(
    modifier: Modifier = Modifier,
    number: Int? = null,
    title: String,
    subtitle: String? = null,
    duration: String? = null,
    color: CoverColor? = null,
    artworkUri: String? = null,
    playing: Boolean = false,
    liked: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onToggleLike: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .then(modifier)
            .fillMaxWidth()
            .then(
                if (onClick != null || onLongClick != null) {
                    Modifier.combinedClickable(
                        onClick = onClick ?: {},
                        onLongClick = onLongClick,
                    )
                } else {
                    Modifier
                },
            )
            .background(if (playing) Surface else androidx.compose.ui.graphics.Color.Transparent, RoundedCornerShape(10.dp)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (number != null) {
            Box(modifier = Modifier.width(24.dp), contentAlignment = Alignment.Center) {
                if (playing) {
                    PlayingBars()
                } else {
                    Text(
                        text = number.toString(),
                        color = Dim,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        if (color != null) {
            CoverArt(color = color, artworkUri = artworkUri, modifier = Modifier.size(40.dp), radius = 8.dp)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (playing) Gold else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = Dim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        if (duration != null) {
            Text(text = duration, color = Dim, style = MaterialTheme.typography.bodySmall)
        }
        if (onToggleLike != null) {
            IconButton(onClick = onToggleLike, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (liked) "Unlike" else "Like",
                    tint = if (liked) Gold else Dim,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun PlayingBars() {
    Row(
        modifier = Modifier.height(16.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        listOf(8.dp, 14.dp, 11.dp).forEach { barHeight ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(barHeight)
                    .background(Gold, RoundedCornerShape(2.dp)),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackActionsDialog(
    track: Track,
    playlists: List<Playlist>,
    liked: Boolean,
    onDismiss: () -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Playlist, Track) -> Unit,
    onToggleLike: (Track) -> Unit,
    onGoToAlbum: ((Track) -> Unit)? = null,
    onGoToArtist: ((Track) -> Unit)? = null,
    onRemoveFromCollection: ((Track) -> Unit)? = null,
    removeFromCollectionLabel: String = "Remove",
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        LazyColumn(modifier = Modifier.padding(bottom = 24.dp)) {
            item {
                Row(
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CoverArt(color = track.color, artworkUri = track.artworkUri, modifier = Modifier.size(48.dp), radius = 8.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${track.artist} · ${track.album}",
                            color = Dim,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                HorizontalDivider(color = Line)
            }
            item { SheetAction(Icons.Rounded.SkipNext, "Play next") { onPlayNext(track); onDismiss() } }
            item { SheetAction(Icons.AutoMirrored.Rounded.QueueMusic, "Add to queue") { onAddToQueue(track); onDismiss() } }
            item {
                SheetAction(
                    if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    if (liked) "Remove from Liked Songs" else "Add to Liked Songs",
                ) { onToggleLike(track); onDismiss() }
            }
            if (onGoToAlbum != null) {
                item { SheetAction(Icons.Rounded.Album, "Go to album") { onGoToAlbum(track); onDismiss() } }
            }
            if (onGoToArtist != null) {
                item { SheetAction(Icons.Rounded.Person, "Go to artist") { onGoToArtist(track); onDismiss() } }
            }
            if (onRemoveFromCollection != null) {
                item {
                    SheetAction(Icons.Rounded.Delete, removeFromCollectionLabel) {
                        onRemoveFromCollection(track)
                        onDismiss()
                    }
                }
            }
            if (playlists.isNotEmpty()) {
                item {
                    Text(
                        text = "ADD TO PLAYLIST",
                        color = Dim,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 4.dp),
                    )
                }
                items(playlists, key = { it.id }) { playlist ->
                    SheetAction(Icons.AutoMirrored.Rounded.PlaylistAdd, playlist.name) {
                        onAddToPlaylist(playlist, track)
                        onDismiss()
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(icon, contentDescription = null, tint = Gold)
        Text(label, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun NavRow(
    title: String,
    subtitle: String,
    color: CoverColor,
    artworkUri: String? = null,
    round: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CoverArt(color = color, artworkUri = artworkUri, modifier = Modifier.size(42.dp), radius = 8.dp, round = round)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(text = subtitle, color = Dim, style = MaterialTheme.typography.bodySmall)
        }
        if (onClick != null) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = Dim,
            )
        }
    }
}
