package com.bluex.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

data class AlbumProjection(
    val album: String,
    val albumArtist: String?,
    val artist: String,
    val year: Int?,
    val songCount: Int,
    val durationMs: Long,
    val artworkUri: String?,
)

data class ArtistProjection(
    val artist: String,
    val albumCount: Int,
    val songCount: Int,
    val artworkUri: String?,
)

data class FolderProjection(
    val folderPath: String,
    val songCount: Int,
)

data class GenreProjection(
    val genre: String,
    val songCount: Int,
)

internal const val OBSERVE_GENRES_QUERY = """
        SELECT MIN(genre) AS genre, COUNT(*) AS songCount
        FROM tracks
        WHERE genre IS NOT NULL AND genre != ''
        GROUP BY genre COLLATE NOCASE
        ORDER BY genre COLLATE NOCASE
        """

internal const val OBSERVE_ALBUMS_QUERY = """
        SELECT MIN(album) AS album, NULLIF(MIN(albumArtist), '') AS albumArtist, MIN(artist) AS artist,
               MIN(year) AS year, COUNT(*) AS songCount, SUM(durationMs) AS durationMs, MIN(artworkUri) AS artworkUri
        FROM tracks
        GROUP BY album COLLATE NOCASE, COALESCE(NULLIF(albumArtist, ''), artist) COLLATE NOCASE
        ORDER BY album COLLATE NOCASE, COALESCE(NULLIF(albumArtist, ''), artist) COLLATE NOCASE
        """

internal const val OBSERVE_ARTISTS_QUERY = """
        SELECT MIN(artist) AS artist, COUNT(*) AS albumCount, CAST(SUM(songCount) AS INTEGER) AS songCount, MIN(artworkUri) AS artworkUri
        FROM (
            SELECT MIN(artist) AS artist, album COLLATE NOCASE AS albumKey,
                   COALESCE(NULLIF(albumArtist, ''), artist) COLLATE NOCASE AS albumArtistKey,
                   COUNT(*) AS songCount, MIN(artworkUri) AS artworkUri
            FROM tracks
            GROUP BY artist COLLATE NOCASE, album COLLATE NOCASE, albumArtistKey
        )
        GROUP BY artist COLLATE NOCASE
        ORDER BY artist COLLATE NOCASE
        """

internal const val SEARCH_ALBUMS_QUERY = """
        SELECT MIN(album) AS album, NULLIF(MIN(albumArtist), '') AS albumArtist, MIN(artist) AS artist,
               MIN(year) AS year, COUNT(*) AS songCount, SUM(durationMs) AS durationMs, MIN(artworkUri) AS artworkUri
        FROM tracks
        WHERE album LIKE :pattern ESCAPE '\'
           OR artist LIKE :pattern ESCAPE '\'
           OR albumArtist LIKE :pattern ESCAPE '\'
        GROUP BY album COLLATE NOCASE, COALESCE(NULLIF(albumArtist, ''), artist) COLLATE NOCASE
        ORDER BY album COLLATE NOCASE, COALESCE(NULLIF(albumArtist, ''), artist) COLLATE NOCASE
        LIMIT 20
        """

internal const val SEARCH_ARTISTS_QUERY = """
        SELECT MIN(artist) AS artist, COUNT(*) AS albumCount, CAST(SUM(songCount) AS INTEGER) AS songCount, MIN(artworkUri) AS artworkUri
        FROM (
            SELECT MIN(artist) AS artist, album COLLATE NOCASE AS albumKey,
                   COALESCE(NULLIF(albumArtist, ''), artist) COLLATE NOCASE AS albumArtistKey,
                   COUNT(*) AS songCount, MIN(artworkUri) AS artworkUri
            FROM tracks
            WHERE artist LIKE :pattern ESCAPE '\'
            GROUP BY artist COLLATE NOCASE, album COLLATE NOCASE, albumArtistKey
        )
        GROUP BY artist COLLATE NOCASE
        ORDER BY artist COLLATE NOCASE
        LIMIT 20
        """

internal const val OBSERVE_ALBUM_TRACKS_QUERY = """
        SELECT * FROM tracks
        WHERE album COLLATE NOCASE = :album
          AND COALESCE(NULLIF(albumArtist, ''), artist) COLLATE NOCASE = :albumArtist
        ORDER BY
            CASE WHEN discNo > 0 THEN discNo ELSE 1 END,
            CASE WHEN trackNo > 0 THEN trackNo ELSE 2147483647 END,
            title COLLATE NOCASE,
            artist COLLATE NOCASE,
            id ASC
        """

@Dao
interface TrackDao {
    @Query(
        """
        SELECT * FROM tracks
        ORDER BY title COLLATE NOCASE, artist COLLATE NOCASE, album COLLATE NOCASE, id ASC
        """,
    )
    fun observeTracks(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE id = :id")
    suspend fun trackById(id: Long): TrackEntity?

    @Query(OBSERVE_ALBUM_TRACKS_QUERY)
    fun observeAlbumTracks(album: String, albumArtist: String): Flow<List<TrackEntity>>

    @Query(OBSERVE_ALBUMS_QUERY)
    fun observeAlbums(): Flow<List<AlbumProjection>>

    @Query(OBSERVE_ARTISTS_QUERY)
    fun observeArtists(): Flow<List<ArtistProjection>>

    @Query(
        """
        SELECT folderPath, COUNT(*) AS songCount
        FROM tracks
        GROUP BY folderPath
        ORDER BY folderPath COLLATE NOCASE
        """,
    )
    fun observeFolders(): Flow<List<FolderProjection>>

    @Query(OBSERVE_GENRES_QUERY)
    fun observeGenres(): Flow<List<GenreProjection>>

    @Query(
        """
        SELECT * FROM tracks
        WHERE title LIKE :pattern ESCAPE '\'
           OR artist LIKE :pattern ESCAPE '\'
           OR album LIKE :pattern ESCAPE '\'
        ORDER BY title COLLATE NOCASE, artist COLLATE NOCASE, album COLLATE NOCASE, id ASC
        LIMIT 50
        """,
    )
    suspend fun searchTracks(pattern: String): List<TrackEntity>

    @Query(SEARCH_ALBUMS_QUERY)
    suspend fun searchAlbums(pattern: String): List<AlbumProjection>

    @Query(SEARCH_ARTISTS_QUERY)
    suspend fun searchArtists(pattern: String): List<ArtistProjection>

    @Query("SELECT id FROM tracks")
    suspend fun allIds(): List<Long>

    @Upsert
    suspend fun upsertAll(tracks: List<TrackEntity>)

    @Query("DELETE FROM tracks WHERE id IN (:ids)")
    suspend fun deleteIds(ids: List<Long>)
}
