package com.bluex.data.repo

import com.bluex.data.db.LikedDao
import com.bluex.data.db.LikedEntity
import com.bluex.data.db.PlaylistDao
import com.bluex.data.db.PlaylistEntity
import com.bluex.data.db.PlaylistProjection
import com.bluex.data.db.PlaylistTrackCrossRef
import com.bluex.data.db.TrackEntity
import com.bluex.data.model.CoverColor
import com.bluex.data.model.Playlist
import com.bluex.data.model.Track
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistRepositoryTest {
    @Test
    fun addTrackToPlaylistAppendsAtNextPositionAndTouchesPlaylist() = runBlocking {
        val playlistDao = FakePlaylistDao(
            refs = mutableListOf(
                PlaylistTrackCrossRef(playlistId = 1, trackId = 10, position = 0),
            ),
        )
        val repository = PlaylistRepository(playlistDao, FakeLikedDao())

        repository.addTrackToPlaylist(playlist(), track(id = "20"))

        assertEquals(
            listOf(
                PlaylistTrackCrossRef(playlistId = 1, trackId = 10, position = 0),
                PlaylistTrackCrossRef(playlistId = 1, trackId = 20, position = 1),
            ),
            playlistDao.refs,
        )
        assertEquals(listOf(1L), playlistDao.touchedPlaylistIds)
    }

    @Test
    fun removeTrackFromPlaylistCompactsRemainingPositionsAndTouchesPlaylist() = runBlocking {
        val playlistDao = FakePlaylistDao(
            refs = mutableListOf(
                PlaylistTrackCrossRef(playlistId = 1, trackId = 10, position = 0),
                PlaylistTrackCrossRef(playlistId = 1, trackId = 20, position = 1),
                PlaylistTrackCrossRef(playlistId = 1, trackId = 30, position = 2),
            ),
        )
        val repository = PlaylistRepository(playlistDao, FakeLikedDao())

        repository.removeTrackFromPlaylist(playlist(), track(id = "20"))

        assertEquals(
            listOf(
                PlaylistTrackCrossRef(playlistId = 1, trackId = 10, position = 0),
                PlaylistTrackCrossRef(playlistId = 1, trackId = 30, position = 1),
            ),
            playlistDao.orderedRefs(1),
        )
        assertEquals(listOf(1L), playlistDao.touchedPlaylistIds)
    }

    @Test
    fun moveTrackSwapsNeighborPositionsAndTouchesPlaylist() = runBlocking {
        val playlistDao = FakePlaylistDao(
            refs = mutableListOf(
                PlaylistTrackCrossRef(playlistId = 1, trackId = 10, position = 0),
                PlaylistTrackCrossRef(playlistId = 1, trackId = 20, position = 1),
                PlaylistTrackCrossRef(playlistId = 1, trackId = 30, position = 2),
            ),
        )
        val repository = PlaylistRepository(playlistDao, FakeLikedDao())

        repository.moveTrack(playlist(), track(id = "20"), delta = 1)

        assertEquals(
            listOf(
                PlaylistTrackCrossRef(playlistId = 1, trackId = 10, position = 0),
                PlaylistTrackCrossRef(playlistId = 1, trackId = 30, position = 1),
                PlaylistTrackCrossRef(playlistId = 1, trackId = 20, position = 2),
            ),
            playlistDao.orderedRefs(1),
        )
        assertEquals(listOf(1L), playlistDao.touchedPlaylistIds)
    }

    @Test
    fun duplicateAddDoesNotTouchPlaylist() = runBlocking {
        val playlistDao = FakePlaylistDao(
            refs = mutableListOf(
                PlaylistTrackCrossRef(playlistId = 1, trackId = 10, position = 0),
            ),
        )
        val repository = PlaylistRepository(playlistDao, FakeLikedDao())

        repository.addTrackToPlaylist(playlist(), track(id = "10"))

        assertEquals(1, playlistDao.refs.size)
        assertTrue(playlistDao.touchedPlaylistIds.isEmpty())
    }

    @Test
    fun moveTrackInEmptyPlaylistDoesNotTouchPlaylist() = runBlocking {
        val playlistDao = FakePlaylistDao()
        val repository = PlaylistRepository(playlistDao, FakeLikedDao())

        repository.moveTrack(playlist(), track(id = "10"), delta = 1)

        assertTrue(playlistDao.touchedPlaylistIds.isEmpty())
    }

    @Test
    fun moveMissingTrackDoesNotTouchPlaylist() = runBlocking {
        val playlistDao = FakePlaylistDao(
            refs = mutableListOf(
                PlaylistTrackCrossRef(playlistId = 1, trackId = 10, position = 0),
            ),
        )
        val repository = PlaylistRepository(playlistDao, FakeLikedDao())

        repository.moveTrack(playlist(), track(id = "20"), delta = 1)

        assertEquals(listOf(PlaylistTrackCrossRef(playlistId = 1, trackId = 10, position = 0)), playlistDao.refs)
        assertTrue(playlistDao.touchedPlaylistIds.isEmpty())
    }

    @Test
    fun movePlaylistTargetIndexHandlesInvalidAndBoundaryMoves() {
        assertNull(movePlaylistTargetIndex(size = 0, index = 0, delta = 1))
        assertNull(movePlaylistTargetIndex(size = 2, index = -1, delta = 1))
        assertNull(movePlaylistTargetIndex(size = 2, index = 0, delta = -1))
        assertEquals(1, movePlaylistTargetIndex(size = 2, index = 0, delta = 10))
    }

    private fun playlist() = Playlist(
        id = "1",
        name = "Road",
        count = 0,
        color = CoverColor.Gold,
    )

    private fun track(id: String) = Track(
        id = id,
        title = "Track $id",
        artist = "Artist",
        album = "Album",
        duration = "3:00",
        color = CoverColor.Blue,
    )
}

private class FakePlaylistDao(
    val refs: MutableList<PlaylistTrackCrossRef> = mutableListOf(),
) : PlaylistDao {
    val touchedPlaylistIds = mutableListOf<Long>()

    override fun observePlaylists(): Flow<List<PlaylistProjection>> = flowOf(emptyList())

    override fun observePlaylistTracks(playlistId: Long): Flow<List<TrackEntity>> = flowOf(emptyList())

    override suspend fun upsert(playlist: PlaylistEntity): Long = playlist.id

    override suspend fun upsertCrossRef(crossRef: PlaylistTrackCrossRef) {
        refs.removeAll { it.playlistId == crossRef.playlistId && it.trackId == crossRef.trackId }
        refs += crossRef
    }

    override suspend fun maxPosition(playlistId: Long): Int {
        return refs.filter { it.playlistId == playlistId }.maxOfOrNull { it.position } ?: -1
    }

    override suspend fun orderedRefs(playlistId: Long): List<PlaylistTrackCrossRef> {
        return refs.filter { it.playlistId == playlistId }.sortedBy { it.position }
    }

    override suspend fun updatePosition(playlistId: Long, trackId: Long, position: Int) {
        val index = refs.indexOfFirst { it.playlistId == playlistId && it.trackId == trackId }
        if (index >= 0) {
            refs[index] = refs[index].copy(position = position)
        }
    }

    override suspend fun removeTrack(playlistId: Long, trackId: Long) {
        refs.removeAll { it.playlistId == playlistId && it.trackId == trackId }
    }

    override suspend fun containsTrack(playlistId: Long, trackId: Long): Boolean {
        return refs.any { it.playlistId == playlistId && it.trackId == trackId }
    }

    override suspend fun delete(id: Long) = Unit

    override suspend fun rename(id: Long, name: String, updatedAt: Long) = Unit

    override suspend fun touch(id: Long, updatedAt: Long) {
        touchedPlaylistIds += id
    }
}

private class FakeLikedDao : LikedDao {
    private val liked = mutableSetOf<Long>()

    override fun observeLiked(): Flow<List<LikedEntity>> = flowOf(emptyList())

    override fun observeLikedTracks(): Flow<List<TrackEntity>> = flowOf(emptyList())

    override fun observeLikedIds(): Flow<List<Long>> = flowOf(liked.toList())

    override fun observeLikedCount(): Flow<Int> = flowOf(liked.size)

    override suspend fun upsert(liked: LikedEntity) {
        this.liked += liked.trackId
    }

    override suspend fun delete(trackId: Long) {
        liked -= trackId
    }

    override suspend fun isLiked(trackId: Long): Boolean = trackId in liked
}
