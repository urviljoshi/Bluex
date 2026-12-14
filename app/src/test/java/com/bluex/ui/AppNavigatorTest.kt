package com.bluex.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppNavigatorTest {
    @Test
    fun backPopsDetailScreensInOrder() {
        val navigator = AppNavigator()
        navigator.selectTab(Screen.Library)
        navigator.push(Route.Settings)
        navigator.push(Route.PlaylistDetail)

        assertTrue(navigator.back())
        assertEquals(Route.Settings, navigator.current)
        assertTrue(navigator.back())
        assertEquals(Route.Tab(Screen.Library), navigator.current)
    }

    @Test
    fun backFromAnotherTabRootGoesHomeThenLetsSystemHandleIt() {
        val navigator = AppNavigator()
        navigator.selectTab(Screen.Search)

        assertTrue(navigator.canGoBack)
        assertTrue(navigator.back())
        assertEquals(Screen.Home, navigator.tab)
        assertFalse(navigator.canGoBack)
        assertFalse(navigator.back())
    }

    @Test
    fun selectingTabClearsDetailsAndReportsRemovedEntries() {
        val removed = mutableListOf<String>()
        val navigator = AppNavigator { _, key -> removed += key }
        navigator.push(Route.Settings)
        navigator.push(Route.PlaylistDetail)

        navigator.selectTab(Screen.Playlists)

        assertEquals(listOf(Route.Tab(Screen.Playlists)), navigator.stack.toList())
        assertEquals(listOf("playlist#2", "settings#1"), removed)
    }

    @Test
    fun pushingTheCurrentRouteAgainIsIgnored() {
        val navigator = AppNavigator()
        navigator.push(Route.Settings)
        navigator.push(Route.Settings)

        assertEquals(2, navigator.stack.size)
    }
}
