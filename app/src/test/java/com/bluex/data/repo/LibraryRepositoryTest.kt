package com.bluex.data.repo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LibraryRepositoryTest {
    @Test
    fun normalizedSearchHistoryQueryTrimsSearchText() {
        assertEquals("Radiohead", normalizedSearchHistoryQuery("  Radiohead  "))
    }

    @Test
    fun normalizedSearchHistoryQueryDropsBlankText() {
        assertNull(normalizedSearchHistoryQuery("   "))
    }
}
