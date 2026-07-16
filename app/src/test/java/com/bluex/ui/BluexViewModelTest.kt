package com.bluex.ui

import com.bluex.data.model.CoverColor
import com.bluex.data.model.Track
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Test

class BluexViewModelTest {
    @Test
    fun shouldStartScanRequiresAudioPermission() {
        assertFalse(shouldStartScan(hasAudioPermission = false, isScanning = false, scanJobActive = false))
    }

    @Test
    fun shouldStartScanRejectsExistingScanState() {
        assertFalse(shouldStartScan(hasAudioPermission = true, isScanning = true, scanJobActive = false))
    }

    @Test
    fun shouldStartScanRejectsActiveScanJob() {
        assertFalse(shouldStartScan(hasAudioPermission = true, isScanning = false, scanJobActive = true))
    }

    @Test
    fun shouldStartScanAllowsIdlePermittedScan() {
        assertTrue(shouldStartScan(hasAudioPermission = true, isScanning = false, scanJobActive = false))
    }

    @Test
    fun shouldStartMediaObserverRejectsActiveObserverJob() {
        assertFalse(shouldStartMediaObserver(mediaObserverJobActive = true))
    }

    @Test
    fun shouldStartMediaObserverAllowsMissingOrCompletedObserverJob() {
        assertTrue(shouldStartMediaObserver(mediaObserverJobActive = false))
    }

    @Test
    fun audioPermissionStateGrantsPermissionWithoutChangingScanProgress() {
        val state = BluexUiState(isScanning = true, scanProgressCount = 12)

        val updated = audioPermissionState(state, granted = true)

        assertTrue(updated.hasAudioPermission)
        assertTrue(updated.isScanning)
        assertTrue(updated.scanProgressCount == 12)
    }

    @Test
    fun audioPermissionStateRevocationClearsActiveScanState() {
        val state = BluexUiState(
            hasAudioPermission = true,
            isScanning = true,
            scanProgressCount = 12,
            lastScanCount = 30,
        )

        val updated = audioPermissionState(state, granted = false)

        assertFalse(updated.hasAudioPermission)
        assertFalse(updated.isScanning)
        assertTrue(updated.scanProgressCount == null)
        assertTrue(updated.lastScanCount == 30)
    }

    @Test
    fun clearedSearchStateClearsLoadingAndStoresQuery() {
        val state = BluexUiState(searchQuery = "radio", isSearching = true, searchError = "Search failed.")

        val updated = clearedSearchState(state, query = "")

        assertFalse(updated.isSearching)
        assertTrue(updated.searchQuery == "")
        assertTrue(updated.searchResult.tracks.isEmpty())
        assertTrue(updated.searchResult.albums.isEmpty())
        assertTrue(updated.searchResult.artists.isEmpty())
        assertTrue(updated.searchError == null)
    }

    @Test
    fun clearedSearchStatePreservesLibraryError() {
        val state = BluexUiState(error = "Could not scan your music library.", searchError = "Search failed.")

        val updated = clearedSearchState(state, query = "")

        assertEquals("Could not scan your music library.", updated.error)
        assertTrue(updated.searchError == null)
    }

    @Test
    fun singleTrackPlaybackTargetUsesLibraryQueueWhenTrackExists() {
        val library = listOf(track("10"), track("20"), track("30"))

        val target = singleTrackPlaybackTarget(library, track("20"))

        assertEquals(library, target.queue)
        assertEquals(1, target.index)
    }

    @Test
    fun singleTrackPlaybackTargetUsesRequestedTrackWhenMissingFromLibrary() {
        val requested = track("90")

        val target = singleTrackPlaybackTarget(listOf(track("10"), track("20")), requested)

        assertEquals(listOf(requested), target.queue)
        assertEquals(0, target.index)
    }

    private fun track(id: String) = Track(
        id = id,
        title = "Track $id",
        artist = "Artist",
        album = "Album",
        duration = "3:00",
        color = CoverColor.Blue,
    )
}
