package com.bluex.data.repo

import com.bluex.data.db.HistoryDao
import com.bluex.data.db.PlayHistoryEntity
import com.bluex.data.db.SavedQueueDao
import com.bluex.data.db.SavedQueueItemEntity
import com.bluex.data.db.SavedQueueStateEntity
import com.bluex.data.db.TrackEntity
import com.bluex.data.model.CoverColor
import com.bluex.data.model.PlaybackState
import com.bluex.data.model.RepeatMode
import com.bluex.data.model.Track
import com.bluex.player.PlaybackController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.coroutines.EmptyCoroutineContext

class PlaybackRepositoryTest {
    @Test
    fun removeFinalQueueItemClearsSavedQueue() = runBlocking {
        val controller = FakePlaybackController(queue = listOf(track("10")))
        val savedQueueDao = FakeSavedQueueDao()
        val repository = playbackRepository(controller, savedQueueDao)

        repository.removeQueueItem(0)

        assertTrue(savedQueueDao.clearQueueCalled)
        assertTrue(savedQueueDao.savedItems.isEmpty())
    }

    @Test
    fun removeQueueItemPersistsRemainingQueueWhenNotEmpty() = runBlocking {
        val controller = FakePlaybackController(queue = listOf(track("10"), track("20")))
        val savedQueueDao = FakeSavedQueueDao()
        val repository = playbackRepository(controller, savedQueueDao)

        repository.removeQueueItem(0)

        assertFalse(savedQueueDao.clearQueueCalled)
        assertEquals(listOf(SavedQueueItemEntity(position = 0, trackId = 20)), savedQueueDao.savedItems)
        assertEquals(0, savedQueueDao.savedState?.currentIndex)
    }

    @Test
    fun playEmptyTrackListDoesNotPersistQueue() = runBlocking {
        val controller = FakePlaybackController()
        val savedQueueDao = FakeSavedQueueDao()
        val repository = playbackRepository(controller, savedQueueDao)

        repository.play(emptyList())

        assertFalse(controller.playCalled)
        assertTrue(savedQueueDao.savedItems.isEmpty())
    }

    @Test
    fun restoreSavedQueueRestoresTracksAndSavedState() = runBlocking {
        val controller = FakePlaybackController()
        val savedQueueDao = FakeSavedQueueDao(
            queuedTracks = listOf(trackEntity(10), trackEntity(20)),
            savedState = SavedQueueStateEntity(
                currentIndex = 1,
                positionMs = 42_000,
                shuffle = true,
                repeat = RepeatMode.ALL.name,
                updatedAt = 100,
            ),
        )
        val repository = playbackRepository(controller, savedQueueDao)

        repository.restoreSavedQueue()

        assertEquals(listOf("10", "20"), controller.restoredTracks.map { it.id })
        assertEquals(1, controller.restoredStartIndex)
        assertEquals(42_000, controller.restoredPositionMs)
        assertTrue(controller.restoredShuffle)
        assertEquals(RepeatMode.ALL, controller.restoredRepeat)
    }

    @Test
    fun restoreSavedQueueDoesNotReplaceExistingQueue() = runBlocking {
        val controller = FakePlaybackController(queue = listOf(track("10")))
        val savedQueueDao = FakeSavedQueueDao(
            queuedTracks = listOf(trackEntity(20)),
            savedState = SavedQueueStateEntity(currentIndex = 0, updatedAt = 100),
        )
        val repository = playbackRepository(controller, savedQueueDao)

        repository.restoreSavedQueue()

        assertFalse(controller.restoreCalled)
    }

    private fun track(id: String) = Track(
        id = id,
        title = "Track $id",
        artist = "Artist",
        album = "Album",
        duration = "3:00",
        color = CoverColor.Blue,
    )

    private fun trackEntity(id: Long) = TrackEntity(
        id = id,
        uri = "content://media/external/audio/media/$id",
        title = "Track $id",
        artist = "Artist",
        album = "Album",
        albumArtist = null,
        trackNo = 1,
        discNo = 1,
        durationMs = 180_000,
        year = null,
        genre = null,
        artworkUri = null,
        folderPath = "/Music",
        dateAdded = 100,
        size = 1_000,
    )

    private fun playbackRepository(
        controller: PlaybackController,
        savedQueueDao: SavedQueueDao,
    ) = PlaybackRepository(
        playerController = controller,
        savedQueueDao = savedQueueDao,
        historyDao = FakeHistoryDao(),
        scope = CoroutineScope(EmptyCoroutineContext),
    )
}

private class FakePlaybackController(
    queue: List<Track> = emptyList(),
) : PlaybackController {
    private val state = MutableStateFlow(PlaybackState(queue = queue, current = queue.firstOrNull()))
    var playCalled = false
    var restoreCalled = false
    var restoredTracks: List<Track> = emptyList()
    var restoredStartIndex = 0
    var restoredPositionMs = 0L
    var restoredShuffle = false
    var restoredRepeat = RepeatMode.OFF

    override val playbackState = state

    override suspend fun play(tracks: List<Track>, startIndex: Int) {
        playCalled = true
        state.value = PlaybackState(
            current = tracks.getOrNull(startIndex),
            queue = tracks,
            index = startIndex.coerceIn(0, tracks.lastIndex),
        )
    }

    override suspend fun restoreQueue(
        tracks: List<Track>,
        startIndex: Int,
        positionMs: Long,
        shuffle: Boolean,
        repeat: RepeatMode,
    ) {
        restoreCalled = true
        restoredTracks = tracks
        restoredStartIndex = startIndex
        restoredPositionMs = positionMs
        restoredShuffle = shuffle
        restoredRepeat = repeat
    }

    override fun playPause() = Unit
    override fun next() = Unit
    override fun previous() = Unit
    override fun seekTo(ms: Long) = Unit
    override fun toggleShuffle() = Unit
    override fun cycleRepeat() = Unit
    override suspend fun playNext(track: Track) = Unit
    override suspend fun addToQueue(track: Track) = Unit

    override fun removeQueueItem(index: Int) {
        val queue = state.value.queue.toMutableList()
        if (index in queue.indices) {
            queue.removeAt(index)
            state.value = state.value.copy(
                current = queue.firstOrNull(),
                queue = queue,
                index = 0,
            )
        }
    }

    override fun moveQueueItem(index: Int, delta: Int) = Unit
}

private class FakeSavedQueueDao(
    private val queuedTracks: List<TrackEntity> = emptyList(),
    savedState: SavedQueueStateEntity? = null,
) : SavedQueueDao() {
    val savedItems = mutableListOf<SavedQueueItemEntity>()
    var savedState: SavedQueueStateEntity? = savedState
    var clearQueueCalled = false

    override suspend fun clearQueue() {
        clearQueueCalled = true
        super.clearQueue()
    }

    override suspend fun queueTracks(): List<TrackEntity> = queuedTracks

    override suspend fun queueState(): SavedQueueStateEntity? = savedState

    override suspend fun insertItems(items: List<SavedQueueItemEntity>) {
        savedItems += items
    }

    override suspend fun upsertState(state: SavedQueueStateEntity) {
        savedState = state
    }

    override suspend fun clearItems() {
        savedItems.clear()
    }

    override suspend fun clearState() {
        savedState = null
    }
}

private class FakeHistoryDao : HistoryDao {
    override suspend fun insert(history: PlayHistoryEntity) = Unit

    override fun observeRecentlyPlayed(limit: Int): Flow<List<TrackEntity>> = flowOf(emptyList())

    override fun observeMostPlayed(limit: Int): Flow<List<TrackEntity>> = flowOf(emptyList())
}
