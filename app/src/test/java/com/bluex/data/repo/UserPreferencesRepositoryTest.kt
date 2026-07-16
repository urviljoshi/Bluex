package com.bluex.data.repo

import com.bluex.data.model.SongSort
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UserPreferencesRepositoryTest {
    @Test
    fun songSortPreferenceDefaultsMissingValueToTitle() {
        assertEquals(SongSort.TITLE, songSortPreference(null))
    }

    @Test
    fun songSortPreferenceKeepsValidStoredValue() {
        assertEquals(SongSort.DATE_ADDED, songSortPreference("DATE_ADDED"))
    }

    @Test
    fun songSortPreferenceDefaultsInvalidStoredValueToTitle() {
        assertEquals(SongSort.TITLE, songSortPreference("RECENTLY_PLAYED"))
    }

    @Test
    fun effectiveReduceMotionFollowsUserToggle() {
        assertTrue(effectiveReduceMotion(userReduceMotion = true, animatorDurationScale = 1f))
    }

    @Test
    fun effectiveReduceMotionRespectsDisabledSystemAnimations() {
        assertTrue(effectiveReduceMotion(userReduceMotion = false, animatorDurationScale = 0f))
    }

    @Test
    fun effectiveReduceMotionRespectsInvalidSystemAnimationScales() {
        assertTrue(effectiveReduceMotion(userReduceMotion = false, animatorDurationScale = -1f))
        assertTrue(effectiveReduceMotion(userReduceMotion = false, animatorDurationScale = Float.NaN))
        assertTrue(effectiveReduceMotion(userReduceMotion = false, animatorDurationScale = Float.POSITIVE_INFINITY))
    }

    @Test
    fun effectiveReduceMotionAllowsMotionWhenBothSettingsAllowIt() {
        assertFalse(effectiveReduceMotion(userReduceMotion = false, animatorDurationScale = 1f))
    }
}
