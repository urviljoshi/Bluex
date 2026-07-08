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

@Dao
interface TrackDao {
    @Query("SELECT * FROM tracks ORDER BY title COLLATE NOCASE")
    fun observeTracks(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE id = :id")
    suspend fun trackById(id: Long): TrackEntity?

    @Query("SELECT * FROM tracks WHERE album = :album AND COALESCE(albumArtist, artist) = :albumArtist ORDER BY discNo, trackNo, title COLLATE NOCASE")
    fun observeAlbumTracks(album: String, albumArtist: String): Flow<List<TrackEntity>>

    @Query(
        """
        SELECT album, albumArtist, artist, MIN(year) AS year, COUNT(*) AS songCount,
               SUM(durationMs) AS durationMs, MIN(artworkUri) AS artworkUri
        FROM tracks
        GROUP BY album, COALESCE(albumArtist, artist)
        ORDER BY album COLLATE NOCASE
        """,
    )
    fun observeAlbums(): Flow<List<AlbumProjection>>

    @Query(
        """
        SELECT artist, COUNT(DISTINCT album) AS albumCount, COUNT(*) AS songCount,
               MIN(artworkUri) AS artworkUri
        FROM tracks
        GROUP BY artist
        ORDER BY artist COLLATE NOCASE
        """,
    )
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

    @Query(
        """
        SELECT * FROM tracks
        WHERE title LIKE '%' || :query || '%'
           OR artist LIKE '%' || :query || '%'
           OR album LIKE '%' || :query || '%'
        ORDER BY title COLLATE NOCASE
        LIMIT 50
        """,
    )
    suspend fun searchTracks(query: String): List<TrackEntity>

    @Query(
        """
        SELECT album, albumArtist, artist, MIN(year) AS year, COUNT(*) AS songCount,
               SUM(durationMs) AS durationMs, MIN(artworkUri) AS artworkUri
        FROM tracks
        WHERE album LIKE '%' || :query || '%'
           OR artist LIKE '%' || :query || '%'
           OR albumArtist LIKE '%' || :query || '%'
        GROUP BY album, COALESCE(albumArtist, artist)
        ORDER BY album COLLATE NOCASE
        LIMIT 20
        """,
    )
    suspend fun searchAlbums(query: String): List<AlbumProjection>

    @Query(
        """
        SELECT artist, COUNT(DISTINCT album) AS albumCount, COUNT(*) AS songCount,
               MIN(artworkUri) AS artworkUri
        FROM tracks
        WHERE artist LIKE '%' || :query || '%'
        GROUP BY artist
        ORDER BY artist COLLATE NOCASE
        LIMIT 20
        """,
    )
    suspend fun searchArtists(query: String): List<ArtistProjection>

    @Query("SELECT id FROM tracks")
    suspend fun allIds(): List<Long>

    @Upsert
    suspend fun upsertAll(tracks: List<TrackEntity>)

    @Query("DELETE FROM tracks WHERE id IN (:ids)")
    suspend fun deleteIds(ids: List<Long>)
}
