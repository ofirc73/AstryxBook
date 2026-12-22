// Astryxbook, 2026
package com.astryx.book.ui.screens

import com.multiplatform.webview.web.WebViewNavigator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Test

/** WebViewNavigator.evaluated: a page that never answers doesn't hold up what asked it. */
class NavigatorEvalTest {

    @Test
    fun aPageThatNeverAnswers_isGivenUpOn() = runBlocking {
        // No WebView takes the navigator's calls: none is ever answered.
        val scope = CoroutineScope(Dispatchers.Default)
        val gaveUp = withTimeoutOrNull(5_000) { "gave up with ${WebViewNavigator(scope).evaluated("1", withinMs = 200)}" }
        scope.cancel()
        assertEquals("gave up with null", gaveUp)
    }
}
