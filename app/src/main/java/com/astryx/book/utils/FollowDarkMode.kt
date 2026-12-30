// Astryxbook, 2026
package com.astryx.book.utils

import androidx.core.graphics.ColorUtils

/**
 * "Follow the phone's dark mode": Facebook's pages shown dark or light like the phone, whatever the
 * account's own Dark mode is (docs/decisions/0013). The setting has three states: never answered
 * (null, the app asks once), on and off.
 */
object FollowDarkMode {

    /** Off in the tests that aren't about this: the question would cover the page they tap. */
    @Volatile
    var asks = true

    /** Whether to ask: never answered, and the page ([pageDark], null until known) isn't like the phone. */
    fun shouldAsk(phoneDark: Boolean, pageDark: Boolean?, follow: Boolean?): Boolean =
        asks && follow == null && pageDark != null && pageDark != phoneDark

    /**
     * The colour a page's [color] (ARGB) has on screen once the WebView has darkened the page, for the
     * bars beside it: Facebook's white comes out as #121212 (read from the screen, 2026-12-30). A dark
     * page, or a viewer's black, isn't darkened.
     */
    fun darkened(color: Int): Int = if (ColorUtils.calculateLuminance(color) > 0.5) DARKENED_WHITE else color

    private const val DARKENED_WHITE = 0xFF121212.toInt()
}
