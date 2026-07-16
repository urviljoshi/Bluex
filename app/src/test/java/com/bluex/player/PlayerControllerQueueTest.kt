package com.bluex.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlayerControllerQueueTest {
    @Test
    fun moveQueueTargetIndexReturnsNullForEmptyQueue() {
        assertNull(moveQueueTargetIndex(queueSize = 0, index = 0, delta = 1))
    }

    @Test
    fun moveQueueTargetIndexReturnsNullForInvalidIndex() {
        assertNull(moveQueueTargetIndex(queueSize = 2, index = -1, delta = 1))
        assertNull(moveQueueTargetIndex(queueSize = 2, index = 2, delta = -1))
    }

    @Test
    fun moveQueueTargetIndexReturnsNullWhenAlreadyAtBoundary() {
        assertNull(moveQueueTargetIndex(queueSize = 2, index = 0, delta = -1))
        assertNull(moveQueueTargetIndex(queueSize = 2, index = 1, delta = 1))
    }

    @Test
    fun moveQueueTargetIndexClampsLargeDeltaWithinQueue() {
        assertEquals(2, moveQueueTargetIndex(queueSize = 3, index = 0, delta = 10))
        assertEquals(0, moveQueueTargetIndex(queueSize = 3, index = 2, delta = -10))
    }

    @Test
    fun moveQueueTargetIndexClampsExtremeDeltaWithoutOverflow() {
        assertEquals(2, moveQueueTargetIndex(queueSize = 3, index = 1, delta = Int.MAX_VALUE))
        assertEquals(0, moveQueueTargetIndex(queueSize = 3, index = 1, delta = Int.MIN_VALUE))
    }

    @Test
    fun currentQueueIndexReturnsNullForUnsetOrOutOfBoundsPlayerIndex() {
        assertNull(currentQueueIndex(queueSize = 0, playerIndex = 0))
        assertNull(currentQueueIndex(queueSize = 2, playerIndex = -1))
        assertNull(currentQueueIndex(queueSize = 2, playerIndex = 2))
    }

    @Test
    fun currentQueueIndexKeepsValidPlayerIndex() {
        assertEquals(1, currentQueueIndex(queueSize = 2, playerIndex = 1))
    }

    @Test
    fun playNextInsertionIndexUsesSlotAfterCurrentPlayerIndex() {
        assertEquals(2, playNextInsertionIndex(queueSize = 3, playerIndex = 1))
    }

    @Test
    fun playNextInsertionIndexStartsEmptyQueueAtZero() {
        assertEquals(0, playNextInsertionIndex(queueSize = 0, playerIndex = -1))
    }

    @Test
    fun playNextInsertionIndexAppendsWhenPlayerIndexIsStale() {
        assertEquals(3, playNextInsertionIndex(queueSize = 3, playerIndex = -1))
        assertEquals(3, playNextInsertionIndex(queueSize = 3, playerIndex = 3))
    }

    @Test
    fun queueAfterRemovingIndexReturnsNullForInvalidIndex() {
        assertNull(queueAfterRemovingIndex(listOf("a"), index = -1))
        assertNull(queueAfterRemovingIndex(listOf("a"), index = 1))
    }

    @Test
    fun queueAfterRemovingIndexDropsOnlyTheRequestedItem() {
        assertEquals(listOf("a", "c"), queueAfterRemovingIndex(listOf("a", "b", "c"), index = 1))
    }

    @Test
    fun failedQueueItemHasNextOnlyWhenFailedItemCanAdvanceForward() {
        assertEquals(false, failedQueueItemHasNext(queueSize = 0, failedIndex = 0))
        assertEquals(false, failedQueueItemHasNext(queueSize = 3, failedIndex = -1))
        assertEquals(false, failedQueueItemHasNext(queueSize = 3, failedIndex = 2))
        assertEquals(true, failedQueueItemHasNext(queueSize = 3, failedIndex = 1))
    }

    @Test
    fun boundedSeekPositionMsClampsNegativeValues() {
        assertEquals(0L, boundedSeekPositionMs(-1L))
        assertEquals(0L, boundedSeekPositionMs(0L))
        assertEquals(42_000L, boundedSeekPositionMs(42_000L))
    }
}
