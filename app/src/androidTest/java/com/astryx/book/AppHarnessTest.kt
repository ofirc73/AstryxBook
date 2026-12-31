// Astryxbook, 2026
package com.astryx.book

import android.os.Handler
import android.os.Looper
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Test
import org.junit.runner.RunWith

/** The app-level tests' own harness, where a slow emulator can trip it. */
@RunWith(AndroidJUnit4::class)
class AppHarnessTest {

    private val app = AppHarness()

    @After
    fun tearDown() = app.finish()

    // On CI's emulator Android made the activity again half a minute after the boot, while a test
    // loaded its page: the page was in the old WebView, the new one showed Home, and the test found
    // nothing to tap (2026-12-23, AttachFromCameraTest, a release run).
    @Test
    fun aPageLoadedWhileAndroidMakesTheActivityAgain_isInTheNewWebView() {
        app.startOnPage("https://m.facebook.com/?n=1", PLAIN_PAGE)
        val old = app.mainWebView()
        // loadPage waits at least a second before it loads: this comes in that wait.
        app.onActivity { activity -> Handler(Looper.getMainLooper()).postDelayed({ activity.recreate() }, 300) }
        app.loadPage("https://m.facebook.com/?n=2", PLAIN_PAGE)
        assertNotSame("the activity wasn't made again", old, app.mainWebView())
        assertEquals("the page isn't in the WebView on screen", "\"?n=2 true\"", app.eval("location.search + ' ' + !!window.__testPage"))
    }

    // tab_bar_copy.js takes the touches on its tabs before the page (window, stopImmediatePropagation):
    // the harness didn't see them, and tapped Friends again on the page the first tap had opened. That
    // added a page to the history, and the live check failed as Back going Home (2026-12-31).
    @Test
    fun aTapThePagesScriptTakes_isntTappedAgain() {
        val takes = "<button>Tap</button><script>window.taps = 0; window.addEventListener('pointerdown'," +
            " function (e) { window.taps++; e.stopImmediatePropagation(); }, true);</script></body>"
        app.startOnPage("https://m.facebook.com/?n=1", PLAIN_PAGE.replace("</body>", takes))
        app.tapOn(app.mainWebView(), "document.querySelector('button')")
        assertEquals("times the button was tapped", "1", app.eval("window.taps"))
    }
}
