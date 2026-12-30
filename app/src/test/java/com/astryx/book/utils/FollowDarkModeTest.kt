// Astryxbook, 2026
package com.astryx.book.utils

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** "Follow the phone's dark mode": when the app asks, and the bars' colour. Robolectric for Color. */
@RunWith(RobolectricTestRunner::class)
class FollowDarkModeTest {

    @After
    fun reset() {
        FollowDarkMode.asks = true
    }

    @Test
    fun neverAnswered_andNotAlike_asks_bothWays() {
        assertTrue(FollowDarkMode.shouldAsk(phoneDark = true, pageDark = false, follow = null))
        assertTrue(FollowDarkMode.shouldAsk(phoneDark = false, pageDark = true, follow = null))
    }

    @Test
    fun alike_unknown_orAnswered_doesntAsk() {
        assertFalse(FollowDarkMode.shouldAsk(phoneDark = true, pageDark = true, follow = null))
        assertFalse(FollowDarkMode.shouldAsk(phoneDark = true, pageDark = null, follow = null))
        listOf(true, false).forEach {
            assertFalse(FollowDarkMode.shouldAsk(phoneDark = true, pageDark = false, follow = it))
        }
        FollowDarkMode.asks = false
        assertFalse(FollowDarkMode.shouldAsk(phoneDark = true, pageDark = false, follow = null))
    }

    @Test
    fun theBars_ofADarkenedPage_areDark_andADarkPagesStay() {
        assertEquals(0xFF121212.toInt(), FollowDarkMode.darkened(0xFFFFFFFF.toInt()))
        listOf(0xFF242526, 0xFF000000).forEach { assertEquals(it.toInt(), FollowDarkMode.darkened(it.toInt())) }
    }
}
