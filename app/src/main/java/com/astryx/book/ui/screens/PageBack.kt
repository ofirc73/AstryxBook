package com.astryx.book.ui.screens

import android.os.SystemClock
import android.util.Log
import com.multiplatform.webview.web.WebViewNavigator
import com.multiplatform.webview.web.WebViewState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * How long Back waits for the page's answer before going on without it. The answer comes in 20 to
 * 50 ms as a rule, but now and then much later while the page or the app is busy with something
 * else (711 ms, and over 1.5 s, on the emulator with a chat's emoji picker open, 2026-12-18: the
 * page's own part took 20 ms of it). Going on too soon does Back twice (the layer closed and the
 * page closed its popup too), so it waits 3 s: only a page that never answers makes it that long.
 */
internal const val BACK_ANSWER_WAIT_MS = 3000L

/**
 * Asks the page what Back did there ([js], which answers a string: scripts.js `backHandlerNB` in
 * the main view, messages_layer_nav.js `__astryxLayerBack` in the Messages layer) and hands the
 * answer to [onAnswer], or null when there's none within [BACK_ANSWER_WAIT_MS]. A page whose scripts
 * haven't run yet gives none, and a busy renderer answers late or not at all (both on GitHub's
 * emulator, 2026-10-30): Back then did nothing. A late answer is dropped, and logged with how late it
 * came: Back has gone on without it, and the page may have done its part too (the Messages layer
 * closed under a chat's open emoji picker, in the daily check of 2026-12-18 and once on the
 * emulator that day). Asked of the WebView
 * itself (the navigator passes on only its last event), else through [navigator].
 */
internal fun askPageForBack(
    scope: CoroutineScope,
    state: WebViewState,
    navigator: WebViewNavigator,
    js: String,
    onAnswer: (String?) -> Unit,
) {
    var answered = false
    val asked = SystemClock.elapsedRealtime()
    val noAnswer = scope.launch {
        delay(BACK_ANSWER_WAIT_MS)
        answered = true
        Log.d("Astryxbook", "Back: the page didn't answer")
        onAnswer(null)
    }
    val answer = { reply: String? ->
        if (answered) {
            Log.d("Astryxbook", "Back: the page answered $reply ${SystemClock.elapsedRealtime() - asked} ms after Back, too late")
        } else {
            answered = true
            noAnswer.cancel()
            onAnswer(reply?.removeSurrounding("\""))
        }
    }
    runCatching { state.nativeWebView.evaluateJavascript(js) { answer(it) } }
        .onFailure { navigator.evaluateJavaScript(js) { answer(it) } }
}
