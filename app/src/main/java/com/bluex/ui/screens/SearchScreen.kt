package com.bluex.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.bluex.data.model.Album
import com.bluex.data.model.Artist
import com.bluex.data.model.Folder
import com.bluex.data.model.Genre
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
import java.util.Locale

private enum class BrowseShortcut(val label: String) {
    RecentlyAdded("Recently added"),
    Artists("Artists"),
    Albums("Albums"),
    Genres("Genres"),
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
    genres: List<Genre>,
    mostPlayed: List<Track>,
    playlists: List<Playlist>,
    likedTrackIds: Set<String>,
    currentTrackId: String?,
    isSearching: Boolean,
    searchError: String?,
    onQueryChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onAlbum: (Album) -> Unit,
    onArtist: (Artist) -> Unit,
    onFolder: (Folder) -> Unit,
    onGenre: (Genre) -> Unit,
    onPlayTrackList: (List<Track>, Int) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Playlist, Track) -> Unit,
    onGoToAlbum: (Track) -> Unit,
    onGoToArtist: (Track) -> Unit,
    onToggleLike: (Track) -> Unit,
) {
    var browseShortcut by rememberSaveable { mutableStateOf<BrowseShortcut?>(null) }
    var actionTrack by remember { mutableStateOf<Track?>(null) }
    val selectedShortcut = browseShortcut ?: BrowseShortcut.RecentlyAdded
    val recentlyAdded = remember(tracks) { recentlyAddedTracks(tracks) }
    val visibleRecentSearches = remember(recentSearches) { distinctRecentSearches(recentSearches) }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .padding(horizontal = 20.dp),
    ) {
        item { AppHeader(title = "Search") }
        item {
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
        }

        if (query.isBlank()) {
            item { SectionLabel("Browse your library", small = true) }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BrowseShortcut.entries.forEach { shortcut ->
                        val selected = selectedShortcut == shortcut
                        AssistChip(
                            onClick = { browseShortcut = shortcut },
                            label = { Text(shortcut.label) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = if (selected) Gold else Ink,
                                labelColor = if (selected) Ink else MaterialTheme.colorScheme.onSurface,
                            ),
                            border = AssistChipDefaults.assistChipBorder(
                                enabled = true,
                                borderColor = if (selected) Gold else Line,
                            ),
                        )
                    }
                }
            }
            browseShortcutContent(
                selected = selectedShortcut,
                recentlyAdded = recentlyAdded,
                albums = albums,
                artists = artists,
                folders = folders,
                genres = genres,
                mostPlayed = mostPlayed,
                recentSearches = visibleRecentSearches,
                likedTrackIds = likedTrackIds,
                currentTrackId = currentTrackId,
                onSubmit = onSubmit,
                onQueryChange = onQueryChange,
                onRemoveRecent = onRemoveRecent,
                onAlbum = onAlbum,
                onArtist = onArtist,
                onFolder = onFolder,
                onGenre = onGenre,
                onPlayTrackList = onPlayTrackList,
                onToggleLike = onToggleLike,
                onActionTrack = { actionTrack = it },
            )
            if (showRecentSearches(query, visibleRecentSearches)) {
                recentSearches(visibleRecentSearches, onQueryChange, onSubmit, onRemoveRecent)
            }
        } else {
            searchResults(
                result = result,
                isSearching = isSearching,
                searchError = searchError,
                likedTrackIds = likedTrackIds,
                currentTrackId = currentTrackId,
                onAlbum = onAlbum,
                onArtist = onArtist,
                onPlayTrackList = onPlayTrackList,
                onToggleLike = onToggleLike,
                onActionTrack = { actionTrack = it },
            )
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

private fun LazyListScope.browseShortcutContent(
    selected: BrowseShortcut,
    recentlyAdded: List<Track>,
    albums: List<Album>,
    artists: List<Artist>,
    folders: List<Folder>,
    genres: List<Genre>,
    mostPlayed: List<Track>,
    recentSearches: List<String>,
    likedTrackIds: Set<String>,
    currentTrackId: String?,
    onSubmit: (String) -> Unit,
    onQueryChange: (String) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onAlbum: (Album) -> Unit,
    onArtist: (Artist) -> Unit,
    onFolder: (Folder) -> Unit,
    onGenre: (Genre) -> Unit,
    onPlayTrackList: (List<Track>, Int) -> Unit,
    onToggleLike: (Track) -> Unit,
    onActionTrack: (Track) -> Unit,
) {
    when (selected) {
        BrowseShortcut.RecentlyAdded -> {
            item { SectionLabel("Recently added", small = true) }
            if (recentlyAdded.isEmpty()) {
                item { BrowseEmptyText("Recently added songs will appear here after a scan.") }
            } else {
                trackResults(recentlyAdded, likedTrackIds, currentTrackId, onPlayTrackList, onToggleLike, onActionTrack)
            }
        }
        BrowseShortcut.MostPlayed -> {
            item { SectionLabel("Most played", small = true) }
            if (mostPlayed.isEmpty()) {
                item { Text("Played songs will appear here.", color = Dim, style = MaterialTheme.typography.bodyMedium) }
            } else {
                trackResults(mostPlayed, likedTrackIds, currentTrackId, onPlayTrackList, onToggleLike, onActionTrack)
            }
        }
        BrowseShortcut.Albums -> {
            item { SectionLabel("Albums", small = true) }
            if (albums.isEmpty()) {
                item { BrowseEmptyText("Albums will appear here after a scan.") }
            } else {
                albumResults(albums, onAlbum)
            }
        }
        BrowseShortcut.Artists -> {
            item { SectionLabel("Artists", small = true) }
            if (artists.isEmpty()) {
                item { BrowseEmptyText("Artists will appear here after a scan.") }
            } else {
                artistResults(artists, onArtist)
            }
        }
        BrowseShortcut.Folders -> {
            item { SectionLabel("Folders", small = true) }
            if (folders.isEmpty()) {
                item { BrowseEmptyText("Folders will appear here after a scan.") }
            } else {
                items(folders, key = { it.id }) { folder ->
                    NavRow(
                        title = folder.name,
                        subtitle = countLabel(folder.songCount, "song"),
                        color = folder.color,
                        onClick = { onFolder(folder) },
                    )
                    Spacer(modifier = Modifier.size(12.dp))
                }
            }
        }
        BrowseShortcut.Genres -> {
            item { SectionLabel("Genres", small = true) }
            if (genres.isEmpty()) {
                item { BrowseEmptyText("Genres will appear here when the device library exposes them.") }
            } else {
                items(genres, key = { it.id }) { genre ->
                    NavRow(
                        title = genre.name,
                        subtitle = countLabel(genre.songCount, "song"),
                        color = genre.color,
                        onClick = { onGenre(genre) },
                    )
                    Spacer(modifier = Modifier.size(12.dp))
                }
            }
        }
    }
}

internal fun showRecentSearches(query: String, recentSearches: List<String>): Boolean {
    return query.isBlank() && recentSearches.isNotEmpty()
}

internal fun distinctRecentSearches(recentSearches: List<String>): List<String> {
    val seen = mutableSetOf<String>()
    return recentSearches.mapNotNull { search ->
        val trimmed = search.trim()
        val key = trimmed.lowercase(Locale.ROOT)
        if (trimmed.isNotEmpty() && seen.add(key)) trimmed else null
    }
}

internal fun recentlyAddedTracks(tracks: List<Track>, limit: Int = 20): List<Track> {
    return tracks.sortedWith(
        compareByDescending<Track> { it.dateAdded }
            .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            .thenBy(String.CASE_INSENSITIVE_ORDER) { it.artist }
            .thenBy { it.id },
    ).take(limit.coerceAtLeast(0))
}

private fun LazyListScope.trackResults(
    tracks: List<Track>,
    likedTrackIds: Set<String>,
    currentTrackId: String?,
    onPlayTrackList: (List<Track>, Int) -> Unit,
    onToggleLike: (Track) -> Unit,
    onActionTrack: (Track) -> Unit,
) {
    itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
        TrackRow(
            title = track.title,
            subtitle = "${track.artist} - ${track.album}",
            duration = track.duration,
            color = track.color,
            artworkUri = track.artworkUri,
            playing = track.id == currentTrackId,
            liked = track.id in likedTrackIds,
            onClick = { onPlayTrackList(tracks, index) },
            onLongClick = { onActionTrack(track) },
            onToggleLike = { onToggleLike(track) },
        )
    }
}

private fun LazyListScope.recentSearches(
    recentSearches: List<String>,
    onQueryChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    onRemoveRecent: (String) -> Unit,
) {
    item { SectionLabel("Recent searches", small = true) }
    if (recentSearches.isEmpty()) {
        item { Text("Searches you run will appear here.", color = Dim, style = MaterialTheme.typography.bodyMedium) }
    } else {
        items(recentSearches, key = { it }) { recent ->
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

private fun LazyListScope.searchResults(
    result: SearchResult,
    isSearching: Boolean,
    searchError: String?,
    likedTrackIds: Set<String>,
    currentTrackId: String?,
    onAlbum: (Album) -> Unit,
    onArtist: (Artist) -> Unit,
    onPlayTrackList: (List<Track>, Int) -> Unit,
    onToggleLike: (Track) -> Unit,
    onActionTrack: (Track) -> Unit,
) {
    if (isSearching) {
        item { SectionLabel("Searching", small = true) }
        item { Text("Listening through your library...", color = Dim) }
        return
    }
    if (searchError != null) {
        item { SectionLabel("Search failed", small = true) }
        item { Text(searchError, color = MaterialTheme.colorScheme.error) }
        return
    }
    if (result.tracks.isEmpty() && result.albums.isEmpty() && result.artists.isEmpty()) {
        item { SectionLabel("No results", small = true) }
        item { Text("Try another song, album, or artist.", color = Dim) }
        return
    }
    if (result.tracks.isNotEmpty()) {
        item { SectionLabel("Songs", small = true) }
        trackResults(result.tracks, likedTrackIds, currentTrackId, onPlayTrackList, onToggleLike, onActionTrack)
    }
    if (result.albums.isNotEmpty()) {
        item { SectionLabel("Albums", small = true) }
        albumResults(result.albums, onAlbum)
    }
    if (result.artists.isNotEmpty()) {
        item { SectionLabel("Artists", small = true) }
        artistResults(result.artists, onArtist)
    }
}

private fun LazyListScope.albumResults(albums: List<Album>, onAlbum: (Album) -> Unit) {
    items(albums, key = { it.id }) { album ->
        AlbumResult(album = album, onClick = { onAlbum(album) })
    }
}

private fun LazyListScope.artistResults(artists: List<Artist>, onArtist: (Artist) -> Unit) {
    items(artists, key = { it.id }) { artist ->
        ArtistResult(artist = artist, onClick = { onArtist(artist) })
    }
}

@Composable
private fun BrowseEmptyText(text: String) {
    Text(text = text, color = Dim, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun AlbumResult(album: Album, onClick: () -> Unit) {
    NavRow(
        title = album.title,
        subtitle = albumSubtitle(album.artist, album.songCount),
        color = album.color,
        artworkUri = album.artworkUri,
        onClick = onClick,
    )
    Spacer(modifier = Modifier.size(12.dp))
}

@Composable
private fun ArtistResult(artist: Artist, onClick: () -> Unit) {
    NavRow(
        title = artist.name,
        subtitle = artistSubtitle(artist.albumCount, artist.songCount),
        color = artist.color,
        artworkUri = artist.artworkUri,
        round = true,
        onClick = onClick,
    )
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
