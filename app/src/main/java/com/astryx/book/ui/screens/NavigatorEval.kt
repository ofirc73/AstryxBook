package com.astryx.book.ui.screens
import com.multiplatform.webview.web.WebViewNavigator
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

/**
 * [script]'s result in the navigator's page, as evaluateJavaScript gives it (a JSON value as text),
 * once the page answers, or null when it doesn't within [withinMs] (a frozen page, or one going away):
 * waited for without a limit, a lost answer stopped for good whatever asked. Only for a page that's
 * loaded: the navigator replays only its last event to a WebView not attached yet (CLAUDE.md), so an
 * early call may never be answered.
 */
internal suspend fun WebViewNavigator.evaluated(script: String, withinMs: Long = PAGE_ANSWER_MS): String? {
    val result = CompletableDeferred<String>()
    evaluateJavaScript(script) { result.complete(it) }
    return withTimeoutOrNull(withinMs) { result.await() }
}

// Answers take milliseconds as a rule, now and then over a second (PageBack.kt).
private const val PAGE_ANSWER_MS = 5_000L
