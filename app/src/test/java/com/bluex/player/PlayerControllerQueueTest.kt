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
}
