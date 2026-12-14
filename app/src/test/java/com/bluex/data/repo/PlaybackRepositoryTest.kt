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
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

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
    fun playingSameQueueAfterClearingFinalItemSavesQueueAgain() = runBlocking {
        val controller = FakePlaybackController()
        val savedQueueDao = FakeSavedQueueDao()
        val repository = playbackRepository(controller, savedQueueDao)
        val queue = listOf(track("10"))

        repository.play(queue)
        repository.removeQueueItem(0)
        repository.play(queue)

        assertEquals(listOf(SavedQueueItemEntity(position = 0, trackId = 10)), savedQueueDao.savedItems)
        assertEquals(0, savedQueueDao.savedState?.currentIndex)
    }

    @Test
    fun sameQueueRetriesPersistenceAfterFailedSave() = runBlocking {
        val controller = FakePlaybackController()
        val savedQueueDao = FakeSavedQueueDao(failNextInsert = true)
        val repository = playbackRepository(controller, savedQueueDao)
        val queue = listOf(track("10"))

        try {
            repository.play(queue)
            fail("Expected the first queue save to fail")
        } catch (expected: IllegalStateException) {
            assertEquals("insert failed", expected.message)
        }

        repository.play(queue)

        assertEquals(listOf(SavedQueueItemEntity(position = 0, trackId = 10)), savedQueueDao.savedItems)
        assertEquals(0, savedQueueDao.savedState?.currentIndex)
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
    fun removeInvalidQueueItemDoesNotPersistOrClearSavedQueue() = runBlocking {
        val controller = FakePlaybackController(queue = listOf(track("10")))
        val savedQueueDao = FakeSavedQueueDao()
        val repository = playbackRepository(controller, savedQueueDao)

        repository.removeQueueItem(5)

        assertFalse(savedQueueDao.clearQueueCalled)
        assertTrue(savedQueueDao.savedItems.isEmpty())
        assertEquals(null, savedQueueDao.savedState)
    }

    @Test
    fun moveQueueItemPersistsReorderedQueue() = runBlocking {
        val controller = FakePlaybackController(queue = listOf(track("10"), track("20"), track("30")))
        val savedQueueDao = FakeSavedQueueDao()
        val repository = playbackRepository(controller, savedQueueDao)

        repository.moveQueueItem(0, 1)

        assertEquals(
            listOf(
                SavedQueueItemEntity(position = 0, trackId = 20),
                SavedQueueItemEntity(position = 1, trackId = 10),
                SavedQueueItemEntity(position = 2, trackId = 30),
            ),
            savedQueueDao.savedItems,
        )
        assertEquals(1, savedQueueDao.savedState?.currentIndex)
    }

    @Test
    fun moveInvalidQueueItemDoesNotPersistSavedQueue() = runBlocking {
        val controller = FakePlaybackController(queue = listOf(track("10"), track("20")))
        val savedQueueDao = FakeSavedQueueDao()
        val repository = playbackRepository(controller, savedQueueDao)

        repository.moveQueueItem(9, 1)

        assertTrue(savedQueueDao.savedItems.isEmpty())
        assertEquals(null, savedQueueDao.savedState)
    }

    @Test
    fun playNextPersistsChangedQueue() = runBlocking {
        val controller = FakePlaybackController(queue = listOf(track("10"), track("30")))
        val savedQueueDao = FakeSavedQueueDao()
        val repository = playbackRepository(controller, savedQueueDao)

        repository.playNext(track("20"))

        assertEquals(
            listOf(
                SavedQueueItemEntity(position = 0, trackId = 10),
                SavedQueueItemEntity(position = 1, trackId = 20),
                SavedQueueItemEntity(position = 2, trackId = 30),
            ),
            savedQueueDao.savedItems,
        )
        assertEquals(0, savedQueueDao.savedState?.currentIndex)
    }

    @Test
    fun playNextNoOpDoesNotPersistSavedQueue() = runBlocking {
        val controller = FakePlaybackController(queue = listOf(track("10")), ignoreQueueAdds = true)
        val savedQueueDao = FakeSavedQueueDao()
        val repository = playbackRepository(controller, savedQueueDao)

        repository.playNext(track("20"))

        assertTrue(savedQueueDao.savedItems.isEmpty())
        assertEquals(null, savedQueueDao.savedState)
    }

    @Test
    fun addToQueuePersistsChangedQueue() = runBlocking {
        val controller = FakePlaybackController(queue = listOf(track("10")))
        val savedQueueDao = FakeSavedQueueDao()
        val repository = playbackRepository(controller, savedQueueDao)

        repository.addToQueue(track("20"))

        assertEquals(
            listOf(
                SavedQueueItemEntity(position = 0, trackId = 10),
                SavedQueueItemEntity(position = 1, trackId = 20),
            ),
            savedQueueDao.savedItems,
        )
        assertEquals(0, savedQueueDao.savedState?.currentIndex)
    }

    @Test
    fun addToQueueNoOpDoesNotPersistSavedQueue() = runBlocking {
        val controller = FakePlaybackController(queue = listOf(track("10")), ignoreQueueAdds = true)
        val savedQueueDao = FakeSavedQueueDao()
        val repository = playbackRepository(controller, savedQueueDao)

        repository.addToQueue(track("20"))

        assertTrue(savedQueueDao.savedItems.isEmpty())
        assertEquals(null, savedQueueDao.savedState)
    }

    @Test
    fun seekToPersistsNewPosition() = runBlocking {
        val controller = FakePlaybackController(queue = listOf(track("10")))
        val savedQueueDao = FakeSavedQueueDao()
        val repository = playbackRepository(controller, savedQueueDao)

        repository.seekTo(42_000)
        yield()

        assertEquals(42_000L, savedQueueDao.savedState?.positionMs)
    }

    @Test
    fun positionChangeSavesStateRowWithoutRewritingQueueItems() = runBlocking {
        val controller = FakePlaybackController()
        val savedQueueDao = FakeSavedQueueDao()
        val repository = playbackRepository(controller, savedQueueDao)

        repository.play(listOf(track("10"), track("20")))
        repository.seekTo(42_000)
        yield()

        assertEquals(1, savedQueueDao.insertCalls)
        assertEquals(42_000L, savedQueueDao.savedState?.positionMs)
        assertEquals(2, savedQueueDao.savedItems.size)
    }

    @Test
    fun seekToClampsNegativePositionBeforeControllerAndPersistence() = runBlocking {
        val controller = FakePlaybackController(queue = listOf(track("10")))
        val savedQueueDao = FakeSavedQueueDao()
        val repository = playbackRepository(controller, savedQueueDao)

        repository.seekTo(-42_000)
        yield()

        assertEquals(0L, controller.lastSeekPositionMs)
        assertEquals(0L, savedQueueDao.savedState?.positionMs)
    }

    @Test
    fun toggleShufflePersistsSavedQueueState() = runBlocking {
        val controller = FakePlaybackController(queue = listOf(track("10")))
        val savedQueueDao = FakeSavedQueueDao()
        val repository = playbackRepository(controller, savedQueueDao)

        repository.toggleShuffle()
        yield()

        assertEquals(true, savedQueueDao.savedState?.shuffle)
    }

    @Test
    fun cycleRepeatPersistsSavedQueueState() = runBlocking {
        val controller = FakePlaybackController(queue = listOf(track("10")))
        val savedQueueDao = FakeSavedQueueDao()
        val repository = playbackRepository(controller, savedQueueDao)

        repository.cycleRepeat()
        yield()

        assertEquals(RepeatMode.ALL.name, savedQueueDao.savedState?.repeat)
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
    fun playNonPersistableTrackIdClearsSavedQueueInsteadOfSavingPartialState() = runBlocking {
        val controller = FakePlaybackController()
        val savedQueueDao = FakeSavedQueueDao(
            savedState = SavedQueueStateEntity(currentIndex = 0, updatedAt = 100),
        )
        val repository = playbackRepository(controller, savedQueueDao)

        repository.play(listOf(track("sample-track")))

        assertTrue(controller.playCalled)
        assertTrue(savedQueueDao.clearQueueCalled)
        assertTrue(savedQueueDao.savedItems.isEmpty())
        assertEquals(null, savedQueueDao.savedState)
    }

    @Test
    fun playRecordsStartedTrackInHistory() = runBlocking {
        val historyDao = FakeHistoryDao()
        val repository = playbackRepository(
            controller = FakePlaybackController(),
            savedQueueDao = FakeSavedQueueDao(),
            historyDao = historyDao,
        )

        repository.play(listOf(track("10"), track("20")), startIndex = 1)

        assertEquals(listOf(20L), historyDao.inserted.map { it.trackId })
    }

    @Test
    fun playBoundsStartIndexBeforeControllerAndHistory() = runBlocking {
        val controller = FakePlaybackController()
        val historyDao = FakeHistoryDao()
        val repository = playbackRepository(
            controller = controller,
            savedQueueDao = FakeSavedQueueDao(),
            historyDao = historyDao,
        )

        repository.play(listOf(track("10"), track("20")), startIndex = 9)

        assertEquals(1, controller.playStartIndex)
        assertEquals(listOf(20L), historyDao.inserted.map { it.trackId })
    }

    @Test
    fun playDebouncesImmediateRepeatHistoryWrites() = runBlocking {
        val historyDao = FakeHistoryDao()
        val repository = playbackRepository(
            controller = FakePlaybackController(),
            savedQueueDao = FakeSavedQueueDao(),
            historyDao = historyDao,
        )
        val queue = listOf(track("10"))

        repository.play(queue)
        repository.play(queue)

        assertEquals(listOf(10L), historyDao.inserted.map { it.trackId })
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
    fun restoreSavedQueueClampsStaleIndexAndPosition() = runBlocking {
        val controller = FakePlaybackController()
        val savedQueueDao = FakeSavedQueueDao(
            queuedTracks = listOf(trackEntity(10), trackEntity(20)),
            savedState = SavedQueueStateEntity(
                currentIndex = 9,
                positionMs = -42_000,
                updatedAt = 100,
            ),
        )
        val repository = playbackRepository(controller, savedQueueDao)

        repository.restoreSavedQueue()

        assertEquals(1, controller.restoredStartIndex)
        assertEquals(0L, controller.restoredPositionMs)
    }

    @Test
    fun restoreSavedQueueFallsBackForInvalidRepeatMode() = runBlocking {
        val controller = FakePlaybackController()
        val savedQueueDao = FakeSavedQueueDao(
            queuedTracks = listOf(trackEntity(10)),
            savedState = SavedQueueStateEntity(
                currentIndex = 0,
                repeat = "INVALID",
                updatedAt = 100,
            ),
        )
        val repository = playbackRepository(controller, savedQueueDao)

        repository.restoreSavedQueue()

        assertEquals(RepeatMode.OFF, controller.restoredRepeat)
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

    @Test
    fun restoreSavedQueueClearsStaleStateWhenSavedTracksAreGone() = runBlocking {
        val controller = FakePlaybackController()
        val savedQueueDao = FakeSavedQueueDao(
            queuedTracks = emptyList(),
            savedState = SavedQueueStateEntity(currentIndex = 0, updatedAt = 100),
        )
        val repository = playbackRepository(controller, savedQueueDao)

        repository.restoreSavedQueue()

        assertFalse(controller.restoreCalled)
        assertTrue(savedQueueDao.clearQueueCalled)
        assertTrue(savedQueueDao.savedItems.isEmpty())
        assertEquals(null, savedQueueDao.savedState)
    }

    @Test
    fun restoredQueueStartIndexBoundsSavedIndexToRestoredQueue() {
        assertEquals(0, restoredQueueStartIndex(queueSize = 0, savedIndex = 4))
        assertEquals(0, restoredQueueStartIndex(queueSize = 3, savedIndex = -1))
        assertEquals(2, restoredQueueStartIndex(queueSize = 3, savedIndex = 9))
        assertEquals(1, restoredQueueStartIndex(queueSize = 3, savedIndex = 1))
    }

    @Test
    fun restoredQueuePositionMsDropsNegativePosition() {
        assertEquals(0L, restoredQueuePositionMs(-1))
        assertEquals(42_000L, restoredQueuePositionMs(42_000))
    }

    @Test
    fun playbackStartIndexBoundsRequestedIndexToQueue() {
        assertEquals(null, playbackStartIndex(queueSize = 0, requestedIndex = 0))
        assertEquals(0, playbackStartIndex(queueSize = 2, requestedIndex = -1))
        assertEquals(1, playbackStartIndex(queueSize = 2, requestedIndex = 9))
        assertEquals(1, playbackStartIndex(queueSize = 2, requestedIndex = 1))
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

    private fun CoroutineScope.playbackRepository(
        controller: PlaybackController,
        savedQueueDao: SavedQueueDao,
        historyDao: HistoryDao = FakeHistoryDao(),
    ) = PlaybackRepository(
        playerController = controller,
        savedQueueDao = savedQueueDao,
        historyDao = historyDao,
        scope = this,
    )
}

private class FakePlaybackController(
    queue: List<Track> = emptyList(),
    private val ignoreQueueAdds: Boolean = false,
) : PlaybackController {
    private val state = MutableStateFlow(PlaybackState(queue = queue, current = queue.firstOrNull()))
    var playCalled = false
    var playStartIndex: Int? = null
    var restoreCalled = false
    var restoredTracks: List<Track> = emptyList()
    var restoredStartIndex = 0
    var restoredPositionMs = 0L
    var restoredShuffle = false
    var restoredRepeat = RepeatMode.OFF
    var lastSeekPositionMs: Long? = null

    override val playbackState = state

    override suspend fun play(tracks: List<Track>, startIndex: Int) {
        playCalled = true
        playStartIndex = startIndex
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
    override fun seekTo(ms: Long) {
        lastSeekPositionMs = ms
        state.value = state.value.copy(positionMs = ms)
    }
    override fun toggleShuffle() {
        state.value = state.value.copy(shuffle = !state.value.shuffle)
    }

    override fun cycleRepeat() {
        state.value = state.value.copy(
            repeat = when (state.value.repeat) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            },
        )
    }

    override suspend fun playNext(track: Track) {
        if (ignoreQueueAdds) return
        val queue = state.value.queue.toMutableList()
        if (queue.isEmpty()) {
            state.value = PlaybackState(current = track, queue = listOf(track), index = 0)
            return
        }
        val insertionIndex = (state.value.index + 1).coerceIn(0, queue.size)
        queue.add(insertionIndex, track)
        state.value = state.value.copy(queue = queue)
    }

    override suspend fun addToQueue(track: Track) {
        if (ignoreQueueAdds) return
        val queue = state.value.queue + track
        state.value = state.value.copy(
            current = state.value.current ?: track,
            queue = queue,
            index = state.value.index.coerceIn(0, queue.lastIndex),
        )
    }

    override fun skipToQueueIndex(index: Int) = Unit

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

    override fun moveQueueItem(index: Int, delta: Int) {
        val queue = state.value.queue.toMutableList()
        if (index !in queue.indices) return
        val targetIndex = (index + delta).coerceIn(0, queue.lastIndex)
        if (targetIndex == index) return
        val currentId = state.value.current?.id
        val item = queue.removeAt(index)
        queue.add(targetIndex, item)
        val currentIndex = queue.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
        state.value = state.value.copy(
            current = queue.getOrNull(currentIndex),
            queue = queue,
            index = currentIndex,
        )
    }
}

private class FakeSavedQueueDao(
    private val queuedTracks: List<TrackEntity> = emptyList(),
    savedState: SavedQueueStateEntity? = null,
    private var failNextInsert: Boolean = false,
) : SavedQueueDao() {
    val savedItems = mutableListOf<SavedQueueItemEntity>()
    var savedState: SavedQueueStateEntity? = savedState
    var clearQueueCalled = false
    var insertCalls = 0

    override suspend fun clearQueue() {
        clearQueueCalled = true
        super.clearQueue()
    }

    override suspend fun queueTracks(): List<TrackEntity> = queuedTracks

    override suspend fun queueState(): SavedQueueStateEntity? = savedState

    override suspend fun insertItems(items: List<SavedQueueItemEntity>) {
        if (failNextInsert) {
            failNextInsert = false
            throw IllegalStateException("insert failed")
        }
        insertCalls++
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
    val inserted = mutableListOf<PlayHistoryEntity>()

    override suspend fun insert(history: PlayHistoryEntity) {
        inserted += history
    }

    override fun observeRecentlyPlayed(limit: Int): Flow<List<TrackEntity>> = flowOf(emptyList())

    override fun observeMostPlayed(limit: Int): Flow<List<TrackEntity>> = flowOf(emptyList())
}
