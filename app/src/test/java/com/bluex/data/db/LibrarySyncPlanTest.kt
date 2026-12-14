package com.bluex.data.db

import org.junit.Assert.assertEquals
import org.junit.Test

class LibrarySyncPlanTest {
    @Test
    fun tracksMissingFromScanAreMarkedMissingNotDeleted() {
        val plan = planLibrarySync(
            existing = listOf(row(1, "/sd/a.mp3"), row(2, "/sd/b.mp3")),
            scanned = listOf(entity(1, "/sd/a.mp3")),
        )

        assertEquals(emptyMap<Long, Long>(), plan.relinks)
        assertEquals(listOf(2L), plan.newlyMissingIds)
    }

    @Test
    fun fileReindexedUnderNewIdIsRelinkedByPath() {
        val plan = planLibrarySync(
            existing = listOf(row(1, "/music/a.mp3"), row(2, "/music/b.mp3")),
            scanned = listOf(entity(10, "/music/a.mp3"), entity(2, "/music/b.mp3")),
        )

        assertEquals(mapOf(1L to 10L), plan.relinks)
        assertEquals(emptyList<Long>(), plan.newlyMissingIds)
    }

    @Test
    fun missingTrackThatReturnsUnderNewIdIsRelinked() {
        val plan = planLibrarySync(
            existing = listOf(row(1, "/sd/a.mp3", missingSince = 500)),
            scanned = listOf(entity(7, "/sd/a.mp3")),
        )

        assertEquals(mapOf(1L to 7L), plan.relinks)
    }

    @Test
    fun alreadyMissingTracksAreNotMarkedAgain() {
        val plan = planLibrarySync(
            existing = listOf(row(1, "/sd/a.mp3", missingSince = 500)),
            scanned = emptyList(),
        )

        assertEquals(emptyList<Long>(), plan.newlyMissingIds)
    }

    @Test
    fun rowsWithoutPathAreNeverRelinked() {
        val plan = planLibrarySync(
            existing = listOf(row(1, "")),
            scanned = listOf(entity(2, "")),
        )

        assertEquals(emptyMap<Long, Long>(), plan.relinks)
        assertEquals(listOf(1L), plan.newlyMissingIds)
    }

    @Test
    fun eachOldTrackIsRelinkedAtMostOnce() {
        val plan = planLibrarySync(
            existing = listOf(row(1, "/a.mp3")),
            scanned = listOf(entity(5, "/a.mp3"), entity(6, "/a.mp3")),
        )

        assertEquals(mapOf(1L to 5L), plan.relinks)
    }

    private fun row(id: Long, path: String, missingSince: Long? = null) = ExistingTrackRow(id, path, missingSince)

    private fun entity(id: Long, path: String) = TrackEntity(
        id = id,
        uri = "content://media/external/audio/media/$id",
        title = "Track $id",
        artist = "Artist",
        album = "Album",
        albumArtist = null,
        trackNo = 1,
        discNo = 1,
        durationMs = 1_000,
        year = null,
        genre = null,
        artworkUri = null,
        folderPath = path.substringBeforeLast('/'),
        dateAdded = 0,
        size = 0,
        filePath = path,
    )
}
