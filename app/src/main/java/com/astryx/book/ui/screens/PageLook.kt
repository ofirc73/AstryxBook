// Astryxbook, 2026
package com.astryx.book.ui.screens

import android.util.Log
import android.webkit.WebView
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.webkit.ScriptHandler
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import com.astryx.book.ui.components.FollowDarkModeDialog
import com.astryx.book.utils.FollowDarkMode
import com.eepiemi.materialbook.ui.viewmodel.SettingsViewModel
import com.multiplatform.webview.web.WebViewState
import kotlinx.coroutines.delay

/**
 * "Follow the phone's dark mode" in one WebView (docs/decisions/0013). A dark page with the phone
 * light is lightened by page_look.js, before it's drawn; a light one with the phone dark is darkened
 * by the WebView itself, which page_look.js keeps off pages that are dark already. Messages and the
 * other desktop pages have both looks of their own, which desktop_look.js picks from: [darkens] is
 * false for them. All of it follows the phone with the page open, with no reload.
 *
 * Without document-start scripts (before Chrome 87) pages stay as Facebook sends them.
 */
internal class PageLook(private val state: WebViewState, private val darkens: Boolean) {
    private var webView: WebView? = null
    private var script: ScriptHandler? = null
    private var follows = false

    /** From the WebView's onCreated (again for one that replaces it). */
    fun onCreated(webView: WebView, follow: Boolean) {
        this.webView = webView
        install(webView, follow)
    }

    /** The setting, changed: also in the page that's open. */
    fun follow(yes: Boolean) {
        val webView = webView ?: return
        if (yes == follows) return
        script?.remove()
        install(webView, yes)
        if (darkens && canDarkenPages) {
            WebSettingsCompat.setAlgorithmicDarkeningAllowed(webView.settings, yes && script != null)
        }
        webView.evaluateJavascript("window.__astryxLook && window.__astryxLook.follow($yes); 1", null)
    }

    private fun install(webView: WebView, follow: Boolean) {
        follows = follow
        script = installPageLookScript(webView, follow)
        // compose-webview applies its own settings after onCreated, this one too.
        state.webSettings.androidWebSettings.isAlgorithmicDarkeningAllowed = darkens && follow && script != null
    }
}

/** Whether this WebView can darken a light page, and tell a dark one apart (its document-start script). */
internal val canDarkenPages by lazy {
    WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING) &&
        WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)
}

@Composable
internal fun rememberPageLook(state: WebViewState, darkens: Boolean, follow: Boolean): PageLook {
    val look = remember(state, darkens) { PageLook(state, darkens) }
    LaunchedEffect(look, follow) { look.follow(follow) }
    return look
}

/**
 * Asks once whether to follow the phone, the first time the page ([pageDark]) isn't like it. [ready]:
 * the page has loaded and is on screen, with nothing of the app's over it; [pageStarts] counts the
 * pages (PageStarts), as one that comes within a frame leaves [ready] as it was.
 */
@Composable
internal fun FollowDarkModeQuestion(settingsVM: SettingsViewModel, pageDark: Boolean?, ready: Boolean, pageStarts: Int) {
    val follow by settingsVM.followDarkMode.collectAsState()
    val phoneDark = isSystemInDarkTheme()
    var asking by remember { mutableStateOf(false) }
    LaunchedEffect(ready, pageStarts, phoneDark, pageDark, follow) {
        asking = false
        if (!ready || !FollowDarkMode.shouldAsk(phoneDark, pageDark, follow)) return@LaunchedEffect
        // The page is seen first, and a phone's theme settles.
        delay(ASK_AFTER_MS)
        Log.d("Astryxbook", "Dark mode: the phone is ${look(phoneDark)}, Facebook ${look(!phoneDark)}: asking")
        asking = true
    }
    if (asking) FollowDarkModeDialog(onAnswer = settingsVM::setFollowDarkMode)
}

private fun look(dark: Boolean) = if (dark) "dark" else "light"

private const val ASK_AFTER_MS = 1_500L
