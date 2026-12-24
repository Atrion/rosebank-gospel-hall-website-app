package ca.rosebankgospelhall.app.ui

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AdaptiveTest {
    @Test
    fun phonesKeepTheBottomMenu() {
        assertFalse(usesSideMenu(390.dp, 844.dp))
        assertFalse(usesSideMenu(932.dp, 430.dp)) // a large phone turned sideways
    }

    @Test
    fun tabletsUseTheSideMenu() {
        assertTrue(usesSideMenu(744.dp, 1133.dp)) // iPad mini
        assertTrue(usesSideMenu(1280.dp, 800.dp)) // Android tablet
        assertFalse(usesSideMenu(375.dp, 1024.dp)) // iPad sharing its screen
    }

    @Test
    fun moreSpaceShowsMorePosts() {
        assertEquals(1, postColumns(430.dp))
        assertEquals(2, postColumns(664.dp))
        assertEquals(3, postColumns(1286.dp))
    }
}
