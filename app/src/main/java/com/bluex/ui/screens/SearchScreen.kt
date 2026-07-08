package com.bluex.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.bluex.data.model.Album
import com.bluex.data.model.Artist
import com.bluex.data.model.Folder
import com.bluex.data.model.Playlist
import com.bluex.data.model.SearchResult
import com.bluex.data.model.Track
import com.bluex.ui.components.CoverArt
import com.bluex.ui.components.NavRow
import com.bluex.ui.components.TrackActionsDialog
import com.bluex.ui.components.TrackRow
import com.bluex.ui.theme.Dim
import com.bluex.ui.theme.Gold
import com.bluex.ui.theme.Ink
import com.bluex.ui.theme.Line
import com.bluex.ui.theme.Surface

private enum class BrowseShortcut(val label: String) {
    RecentlyAdded("Recently added"),
    Artists("Artists"),
    Albums("Albums"),
    Folders("Folders"),
    MostPlayed("Most played"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    query: String,
    result: SearchResult,
    recentSearches: List<String>,
    tracks: List<Track>,
    albums: List<Album>,
    artists: List<Artist>,
    folders: List<Folder>,
    mostPlayed: List<Track>,
    playlists: List<Playlist>,
    likedTrackIds: Set<String>,
    isSearching: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onAlbum: (Album) -> Unit,
    onArtist: (Artist) -> Unit,
    onFolder: (Folder) -> Unit,
    onPlayTrack: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Playlist, Track) -> Unit,
    onGoToAlbum: (Track) -> Unit,
    onGoToArtist: (Track) -> Unit,
    onToggleLike: (Track) -> Unit,
) {
    var browseShortcut by remember { mutableStateOf<BrowseShortcut?>(null) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        AppHeader(title = "Search")
        OutlinedTextField(
            value = query,
            onValueChange = {
                browseShortcut = null
                onQueryChange(it)
            },
            modifier = Modifier
                .fillMaxWidth()
                .background(Surface, RoundedCornerShape(12.dp)),
            placeholder = { Text("Songs, albums, artists...", color = Dim) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Dim) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSubmit(query) }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                focusedBorderColor = Gold,
                unfocusedBorderColor = Line,
                cursorColor = Gold,
                focusedContainerColor = Surface,
                unfocusedContainerColor = Surface,
            ),
            shape = RoundedCornerShape(12.dp),
        )

        if (query.isBlank()) {
            SectionLabel("Browse your library", small = true)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BrowseShortcut.entries.forEachIndexed { index, shortcut ->
                    AssistChip(
                        onClick = { browseShortcut = shortcut },
                        label = { Text(shortcut.label) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = if (browseShortcut == shortcut || index == 0 && browseShortcut == null) Gold else Ink,
                            labelColor = if (browseShortcut == shortcut || index == 0 && browseShortcut == null) Ink else MaterialTheme.colorScheme.onSurface,
                        ),
                        border = AssistChipDefaults.assistChipBorder(
                            enabled = true,
                            borderColor = if (browseShortcut == shortcut || index == 0 && browseShortcut == null) Gold else Line,
                        ),
                    )
                }
            }
            BrowseShortcutContent(
                selected = browseShortcut ?: BrowseShortcut.RecentlyAdded,
                tracks = tracks,
                albums = albums,
                artists = artists,
                folders = folders,
                mostPlayed = mostPlayed,
                playlists = playlists,
                recentSearches = recentSearches,
                likedTrackIds = likedTrackIds,
                onSubmit = onSubmit,
                onQueryChange = onQueryChange,
                onRemoveRecent = onRemoveRecent,
                onAlbum = onAlbum,
                onArtist = onArtist,
                onFolder = onFolder,
                onPlayTrack = onPlayTrack,
                onPlayNext = onPlayNext,
                onAddToQueue = onAddToQueue,
                onAddToPlaylist = onAddToPlaylist,
                onGoToAlbum = onGoToAlbum,
                onGoToArtist = onGoToArtist,
                onToggleLike = onToggleLike,
            )
        } else {
            SearchResults(
                result = result,
                isSearching = isSearching,
                likedTrackIds = likedTrackIds,
                playlists = playlists,
                onAlbum = onAlbum,
                onArtist = onArtist,
                onPlayTrack = onPlayTrack,
                onPlayNext = onPlayNext,
                onAddToQueue = onAddToQueue,
                onAddToPlaylist = onAddToPlaylist,
                onGoToAlbum = onGoToAlbum,
                onGoToArtist = onGoToArtist,
                onToggleLike = onToggleLike,
            )
        }
    }
}

@Composable
private fun BrowseShortcutContent(
    selected: BrowseShortcut,
    tracks: List<Track>,
    albums: List<Album>,
    artists: List<Artist>,
    folders: List<Folder>,
    mostPlayed: List<Track>,
    playlists: List<Playlist>,
    recentSearches: List<String>,
    likedTrackIds: Set<String>,
    onSubmit: (String) -> Unit,
    onQueryChange: (String) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onAlbum: (Album) -> Unit,
    onArtist: (Artist) -> Unit,
    onFolder: (Folder) -> Unit,
    onPlayTrack: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Playlist, Track) -> Unit,
    onGoToAlbum: (Track) -> Unit,
    onGoToArtist: (Track) -> Unit,
    onToggleLike: (Track) -> Unit,
) {
    when (selected) {
        BrowseShortcut.RecentlyAdded -> {
            val recentlyAdded = remember(tracks) { tracks.sortedByDescending { it.dateAdded }.take(20) }
            SectionLabel("Recently added", small = true)
            if (recentlyAdded.isEmpty()) {
                RecentSearches(recentSearches, onQueryChange, onSubmit, onRemoveRecent)
            } else {
                TrackResults(recentlyAdded, playlists, likedTrackIds, onPlayTrack, onPlayNext, onAddToQueue, onAddToPlaylist, onGoToAlbum, onGoToArtist, onToggleLike)
            }
        }
        BrowseShortcut.MostPlayed -> {
            SectionLabel("Most played", small = true)
            if (mostPlayed.isEmpty()) {
                Text("Played songs will appear here.", color = Dim, style = MaterialTheme.typography.bodyMedium)
            } else {
                TrackResults(mostPlayed, playlists, likedTrackIds, onPlayTrack, onPlayNext, onAddToQueue, onAddToPlaylist, onGoToAlbum, onGoToArtist, onToggleLike)
            }
        }
        BrowseShortcut.Albums -> {
            SectionLabel("Albums", small = true)
            albums.forEach { album -> AlbumResult(album = album, onClick = { onAlbum(album) }) }
        }
        BrowseShortcut.Artists -> {
            SectionLabel("Artists", small = true)
            artists.forEach { artist -> ArtistResult(artist = artist, onClick = { onArtist(artist) }) }
        }
        BrowseShortcut.Folders -> {
            SectionLabel("Folders", small = true)
            folders.forEach { folder ->
                NavRow(
                    title = folder.name,
                    subtitle = "${folder.songCount} songs",
                    color = folder.color,
                    onClick = { onFolder(folder) },
                )
                Spacer(modifier = Modifier.size(12.dp))
            }
        }
    }
}

@Composable
private fun TrackResults(
    tracks: List<Track>,
    playlists: List<Playlist>,
    likedTrackIds: Set<String>,
    onPlayTrack: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Playlist, Track) -> Unit,
    onGoToAlbum: (Track) -> Unit,
    onGoToArtist: (Track) -> Unit,
    onToggleLike: (Track) -> Unit,
) {
    var actionTrack by remember { mutableStateOf<Track?>(null) }
    tracks.forEach { track ->
        TrackRow(
            title = track.title,
            subtitle = "${track.artist} - ${track.album}",
            duration = track.duration,
            color = track.color,
            artworkUri = track.artworkUri,
            liked = track.id in likedTrackIds,
            onClick = { onPlayTrack(track) },
            onLongClick = { actionTrack = track },
            onToggleLike = { onToggleLike(track) },
        )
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
private fun RecentSearches(
    recentSearches: List<String>,
    onQueryChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    onRemoveRecent: (String) -> Unit,
) {
    SectionLabel("Recent searches", small = true)
    if (recentSearches.isEmpty()) {
        Text("Searches you run will appear here.", color = Dim, style = MaterialTheme.typography.bodyMedium)
    } else {
        recentSearches.forEach { recent ->
            RecentSearch(
                title = recent,
                subtitle = "Recent search",
                onClick = {
                    onQueryChange(recent)
                    onSubmit(recent)
                },
                onClear = { onRemoveRecent(recent) },
            )
        }
    }
}

@Composable
private fun SearchResults(
    result: SearchResult,
    isSearching: Boolean,
    likedTrackIds: Set<String>,
    playlists: List<Playlist>,
    onAlbum: (Album) -> Unit,
    onArtist: (Artist) -> Unit,
    onPlayTrack: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Playlist, Track) -> Unit,
    onGoToAlbum: (Track) -> Unit,
    onGoToArtist: (Track) -> Unit,
    onToggleLike: (Track) -> Unit,
) {
    var actionTrack by remember { mutableStateOf<Track?>(null) }
    if (isSearching) {
        SectionLabel("Searching", small = true)
        Text("Listening through your library...", color = Dim)
        return
    }
    if (result.tracks.isEmpty() && result.albums.isEmpty() && result.artists.isEmpty()) {
        SectionLabel("No results", small = true)
        Text("Try another song, album, or artist.", color = Dim)
        return
    }
    if (result.tracks.isNotEmpty()) {
        SectionLabel("Songs", small = true)
        result.tracks.forEach { track ->
            TrackRow(
                title = track.title,
                subtitle = "${track.artist} - ${track.album}",
                duration = track.duration,
                color = track.color,
                artworkUri = track.artworkUri,
                liked = track.id in likedTrackIds,
                onClick = { onPlayTrack(track) },
                onLongClick = { actionTrack = track },
                onToggleLike = { onToggleLike(track) },
            )
        }
    }
    if (result.albums.isNotEmpty()) {
        SectionLabel("Albums", small = true)
        result.albums.forEach { album -> AlbumResult(album = album, onClick = { onAlbum(album) }) }
    }
    if (result.artists.isNotEmpty()) {
        SectionLabel("Artists", small = true)
        result.artists.forEach { artist -> ArtistResult(artist = artist, onClick = { onArtist(artist) }) }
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
private fun AlbumResult(album: Album, onClick: () -> Unit) {
    NavRow(title = album.title, subtitle = "Album - ${album.artist}", color = album.color, artworkUri = album.artworkUri, onClick = onClick)
    Spacer(modifier = Modifier.size(12.dp))
}

@Composable
private fun ArtistResult(artist: Artist, onClick: () -> Unit) {
    NavRow(title = artist.name, subtitle = "${artist.albumCount} albums", color = artist.color, artworkUri = artist.artworkUri, round = true, onClick = onClick)
    Spacer(modifier = Modifier.size(12.dp))
}

@Composable
private fun RecentSearch(title: String, subtitle: String, onClick: () -> Unit, onClear: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CoverArt(color = com.bluex.data.model.CoverColor.Blue, modifier = Modifier.size(42.dp), radius = 8.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, color = Dim, style = MaterialTheme.typography.bodySmall)
        }
        Icon(
            Icons.Rounded.Close,
            contentDescription = "Clear",
            tint = Dim,
            modifier = Modifier.clickable(onClick = onClear),
        )
    }
}
