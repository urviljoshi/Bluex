package com.bluex.ui

import android.Manifest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BluexAppPermissionTest {
    @Test
    fun audioPermissionUsesReadMediaAudioOnAndroid13AndAbove() {
        assertEquals(Manifest.permission.READ_MEDIA_AUDIO, audioPermissionForSdk(33))
        assertEquals(Manifest.permission.READ_MEDIA_AUDIO, audioPermissionForSdk(35))
    }

    @Test
    fun audioPermissionUsesExternalStorageBelowAndroid13() {
        assertEquals(Manifest.permission.READ_EXTERNAL_STORAGE, audioPermissionForSdk(32))
    }

    @Test
    fun notificationPermissionOnlyAppliesOnAndroid13AndAbove() {
        assertNull(notificationPermissionForSdk(32))
        assertEquals(Manifest.permission.POST_NOTIFICATIONS, notificationPermissionForSdk(33))
        assertEquals(Manifest.permission.POST_NOTIFICATIONS, notificationPermissionForSdk(35))
    }
}
