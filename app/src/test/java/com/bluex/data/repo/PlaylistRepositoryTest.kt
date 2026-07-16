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
    fun createTrimsPlaylistName() = runBlocking {
        val playlistDao = FakePlaylistDao()
        val repository = PlaylistRepository(playlistDao, FakeLikedDao())

        repository.create("  Road Trip  ")

        assertEquals(listOf("Road Trip"), playlistDao.upsertedPlaylists.map { it.name })
    }

    @Test
    fun createBlankPlaylistNameDoesNothing() = runBlocking {
        val playlistDao = FakePlaylistDao()
        val repository = PlaylistRepository(playlistDao, FakeLikedDao())

        repository.create("   ")

        assertTrue(playlistDao.upsertedPlaylists.isEmpty())
    }

    @Test
    fun renameTrimsPlaylistName() = runBlocking {
        val playlistDao = FakePlaylistDao(playlistNames = mutableMapOf(1L to "Road"))
        val repository = PlaylistRepository(playlistDao, FakeLikedDao())

        repository.rename(id = "1", name = "  Night Drive  ")

        assertEquals(listOf(1L to "Night Drive"), playlistDao.renamedPlaylists)
    }

    @Test
    fun renameUnchangedPlaylistNameDoesNotTouchPlaylist() = runBlocking {
        val playlistDao = FakePlaylistDao(playlistNames = mutableMapOf(1L to "Road"))
        val repository = PlaylistRepository(playlistDao, FakeLikedDao())

        repository.rename(id = "1", name = "  Road  ")

        assertTrue(playlistDao.renamedPlaylists.isEmpty())
    }

    @Test
    fun renameMissingPlaylistDoesNothing() = runBlocking {
        val playlistDao = FakePlaylistDao(playlistNames = mutableMapOf(1L to "Road"))
        val repository = PlaylistRepository(playlistDao, FakeLikedDao())

        repository.rename(id = "2", name = "Night Drive")

        assertTrue(playlistDao.renamedPlaylists.isEmpty())
    }

    @Test
    fun normalizedPlaylistNameTrimsAndDropsBlankValues() {
        assertEquals("Road", normalizedPlaylistName(" Road "))
        assertNull(normalizedPlaylistName("   "))
    }

    @Test
    fun renameBlankPlaylistNameDoesNothing() = runBlocking {
        val playlistDao = FakePlaylistDao(playlistNames = mutableMapOf(1L to "Road"))
        val repository = PlaylistRepository(playlistDao, FakeLikedDao())

        repository.rename(id = "1", name = "   ")

        assertTrue(playlistDao.renamedPlaylists.isEmpty())
    }

    @Test
    fun unlikeDeletesLikedTrack() = runBlocking {
        val likedDao = FakeLikedDao(initialLiked = mutableSetOf(10L))
        val repository = PlaylistRepository(FakePlaylistDao(), likedDao)

        repository.unlike(track(id = "10"))

        assertEquals(emptySet<Long>(), likedDao.likedIds())
    }

    @Test
    fun unlikeAlreadyUnlikedTrackDoesNotRelikeIt() = runBlocking {
        val likedDao = FakeLikedDao()
        val repository = PlaylistRepository(FakePlaylistDao(), likedDao)

        repository.unlike(track(id = "10"))

        assertEquals(emptySet<Long>(), likedDao.likedIds())
    }

    @Test
    fun unlikeInvalidTrackIdDoesNothing() = runBlocking {
        val likedDao = FakeLikedDao(initialLiked = mutableSetOf(10L))
        val repository = PlaylistRepository(FakePlaylistDao(), likedDao)

        repository.unlike(track(id = "local-track"))

        assertEquals(setOf(10L), likedDao.likedIds())
    }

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
    fun addTrackToPlaylistCompactsOverflowPositionBeforeAppend() = runBlocking {
        val playlistDao = FakePlaylistDao(
            refs = mutableListOf(
                PlaylistTrackCrossRef(playlistId = 1, trackId = 10, position = Int.MAX_VALUE),
            ),
        )
        val repository = PlaylistRepository(playlistDao, FakeLikedDao())

        repository.addTrackToPlaylist(playlist(), track(id = "20"))

        assertEquals(
            listOf(
                PlaylistTrackCrossRef(playlistId = 1, trackId = 10, position = 0),
                PlaylistTrackCrossRef(playlistId = 1, trackId = 20, position = 1),
            ),
            playlistDao.orderedRefs(1),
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
    fun removeMissingTrackDoesNotCompactOrTouchPlaylist() = runBlocking {
        val playlistDao = FakePlaylistDao(
            refs = mutableListOf(
                PlaylistTrackCrossRef(playlistId = 1, trackId = 10, position = 0),
                PlaylistTrackCrossRef(playlistId = 1, trackId = 30, position = 2),
            ),
        )
        val repository = PlaylistRepository(playlistDao, FakeLikedDao())

        repository.removeTrackFromPlaylist(playlist(), track(id = "20"))

        assertEquals(
            listOf(
                PlaylistTrackCrossRef(playlistId = 1, trackId = 10, position = 0),
                PlaylistTrackCrossRef(playlistId = 1, trackId = 30, position = 2),
            ),
            playlistDao.orderedRefs(1),
        )
        assertTrue(playlistDao.touchedPlaylistIds.isEmpty())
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
    fun moveTrackCompactsDuplicatePositionsBeforeMoving() = runBlocking {
        val playlistDao = FakePlaylistDao(
            refs = mutableListOf(
                PlaylistTrackCrossRef(playlistId = 1, trackId = 10, position = 0),
                PlaylistTrackCrossRef(playlistId = 1, trackId = 20, position = 0),
                PlaylistTrackCrossRef(playlistId = 1, trackId = 30, position = 1),
            ),
        )
        val repository = PlaylistRepository(playlistDao, FakeLikedDao())

        repository.moveTrack(playlist(), track(id = "10"), delta = 1)

        assertEquals(
            listOf(
                PlaylistTrackCrossRef(playlistId = 1, trackId = 20, position = 0),
                PlaylistTrackCrossRef(playlistId = 1, trackId = 10, position = 1),
                PlaylistTrackCrossRef(playlistId = 1, trackId = 30, position = 2),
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

    @Test
    fun movePlaylistTargetIndexClampsExtremeDeltaWithoutOverflow() {
        assertEquals(2, movePlaylistTargetIndex(size = 3, index = 1, delta = Int.MAX_VALUE))
        assertEquals(0, movePlaylistTargetIndex(size = 3, index = 1, delta = Int.MIN_VALUE))
    }

    @Test
    fun nextPlaylistPositionStartsEmptyPlaylistAtZero() {
        assertEquals(0, nextPlaylistPosition(-1))
    }

    @Test
    fun nextPlaylistPositionClampsAtIntMax() {
        assertEquals(Int.MAX_VALUE, nextPlaylistPosition(Int.MAX_VALUE))
    }

    @Test
    fun playlistRefsInDisplayOrderUsesTrackIdTieBreakerForDuplicatePositions() {
        val refs = listOf(
            PlaylistTrackCrossRef(playlistId = 1, trackId = 30, position = 0),
            PlaylistTrackCrossRef(playlistId = 1, trackId = 10, position = 0),
            PlaylistTrackCrossRef(playlistId = 1, trackId = 20, position = 1),
        )

        assertEquals(
            listOf(10L, 30L, 20L),
            playlistRefsInDisplayOrder(refs).map { it.trackId },
        )
    }

    @Test
    fun playlistRefsNeedCompactionDetectsGapsAndDuplicatePositions() {
        assertEquals(
            false,
            playlistRefsNeedCompaction(
                listOf(
                    PlaylistTrackCrossRef(playlistId = 1, trackId = 10, position = 0),
                    PlaylistTrackCrossRef(playlistId = 1, trackId = 20, position = 1),
                ),
            ),
        )
        assertEquals(
            true,
            playlistRefsNeedCompaction(
                listOf(
                    PlaylistTrackCrossRef(playlistId = 1, trackId = 10, position = 0),
                    PlaylistTrackCrossRef(playlistId = 1, trackId = 20, position = 0),
                ),
            ),
        )
        assertEquals(
            true,
            playlistRefsNeedCompaction(
                listOf(
                    PlaylistTrackCrossRef(playlistId = 1, trackId = 10, position = 0),
                    PlaylistTrackCrossRef(playlistId = 1, trackId = 20, position = 2),
                ),
            ),
        )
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
    private val playlistNames: MutableMap<Long, String> = mutableMapOf(),
) : PlaylistDao {
    val touchedPlaylistIds = mutableListOf<Long>()
    val upsertedPlaylists = mutableListOf<PlaylistEntity>()
    val renamedPlaylists = mutableListOf<Pair<Long, String>>()

    override fun observePlaylists(): Flow<List<PlaylistProjection>> = flowOf(emptyList())

    override fun observePlaylistTracks(playlistId: Long): Flow<List<TrackEntity>> = flowOf(emptyList())

    override suspend fun upsert(playlist: PlaylistEntity): Long {
        upsertedPlaylists += playlist
        return playlist.id
    }

    override suspend fun upsertCrossRef(crossRef: PlaylistTrackCrossRef) {
        refs.removeAll { it.playlistId == crossRef.playlistId && it.trackId == crossRef.trackId }
        refs += crossRef
    }

    override suspend fun maxPosition(playlistId: Long): Int {
        return refs.filter { it.playlistId == playlistId }.maxOfOrNull { it.position } ?: -1
    }

    override suspend fun orderedRefs(playlistId: Long): List<PlaylistTrackCrossRef> {
        return playlistRefsInDisplayOrder(refs.filter { it.playlistId == playlistId })
    }

    override suspend fun updatePosition(playlistId: Long, trackId: Long, position: Int) {
        val index = refs.indexOfFirst { it.playlistId == playlistId && it.trackId == trackId }
        if (index >= 0) {
            refs[index] = refs[index].copy(position = position)
        }
    }

    override suspend fun removeTrack(playlistId: Long, trackId: Long): Int {
        val before = refs.size
        refs.removeAll { it.playlistId == playlistId && it.trackId == trackId }
        return before - refs.size
    }

    override suspend fun containsTrack(playlistId: Long, trackId: Long): Boolean {
        return refs.any { it.playlistId == playlistId && it.trackId == trackId }
    }

    override suspend fun delete(id: Long) = Unit

    override suspend fun rename(id: Long, name: String, updatedAt: Long) {
        playlistNames[id] = name
        renamedPlaylists += id to name
    }

    override suspend fun playlistName(id: Long): String? = playlistNames[id]

    override suspend fun touch(id: Long, updatedAt: Long) {
        touchedPlaylistIds += id
    }
}

private class FakeLikedDao(
    initialLiked: MutableSet<Long> = mutableSetOf(),
) : LikedDao {
    private val liked = initialLiked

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

    fun likedIds(): Set<Long> = liked.toSet()
}
