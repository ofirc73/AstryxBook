// Astryxbook, 2026
package com.astryx.book

import android.graphics.Color
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.astryx.book.DarkModePages.paintJs
import com.astryx.book.utils.FollowDarkMode
import com.eepiemi.materialbook.R
import com.eepiemi.materialbook.data.local.SettingsDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * "Follow the phone's dark mode" in the app: the one question, and Facebook's pages shown like the
 * phone, both ways, at once and with the app open. On stand-ins for Facebook's pages, their colours
 * read from the screen where Android's WebView is what changes them.
 */
@RunWith(AndroidJUnit4::class)
class FollowDarkModeTest {

    private val app = AppHarness()
    private val question get() = app.context.getString(R.string.follow_dark_mode_ask_title)

    @Before
    fun setUp() {
        File(app.context.filesDir, "datastore").deleteRecursively()
        phone(dark = false)
    }

    @After
    fun tearDown() {
        app.finish()
        FollowDarkMode.asks = false
        follow(null)
        phone(dark = false)
        File(app.context.filesDir, "datastore").deleteRecursively()
    }

    private fun phone(dark: Boolean) { app.shell("cmd uimode night ${if (dark) "yes" else "no"}") }
    private fun follow(on: Boolean?) = runBlocking { SettingsDataStore(app.context).setFollowDarkMode(on) }
    private fun setting() = runBlocking { SettingsDataStore(app.context).followDarkMode.first() }

    // Not Home: that one can be loaded again by itself, from the network.
    private fun openPage(html: String, n: Int = 1) = app.startOnPage(
        "https://m.facebook.com/groups/?n=$n", html.replace("</body>", "<script>window.__testPage = true;</script></body>")
    )

    // The question waits for a page's look: asked only about the test page, on a logged-in emulator
    // the start page is a real one.
    private fun openPageThatAsks(html: String) {
        openPage(html)
        FollowDarkMode.asks = true
        openPage(html, n = 2)
        assertTrue("the app never asked", app.waitFor(15_000) { app.textShown(question) })
    }

    private fun answer(id: Int) = assertTrue("the answer couldn't be tapped", app.tapText(app.context.getString(id)))

    private fun card() = app.eval(paintJs("card"))

    // How bright the middle of the page's card and the status bar are on the screen (0 to 255).
    private fun shown(): Pair<Int, Int> {
        val page = app.screenBox(app.mainWebView())
        val scale = app.eval("devicePixelRatio").toFloat()
        val screen = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        return Pair(
            Color.green(screen.getPixel(page.centerX(), page.top + (150 * scale).toInt())),
            Color.green(screen.getPixel(page.centerX(), 6))
        ).also { screen.recycle() }
    }

    private fun assertShown(dark: Boolean, why: String) = assertTrue(
        { "$why (card and status bar: ${shown()}; the page's own card: ${card()})" },
        app.waitFor { shown().toList().all { if (dark) it < 60 else it > 230 } }
    )

    @Test
    fun theFirstMismatch_asksOnce_andNoLeavesThePageAsItIs() {
        openPageThatAsks(DarkModePages.dark())
        assertEquals("the setting was on before the answer", null, setting())
        answer(R.string.follow_dark_mode_no)
        assertTrue("No wasn't kept", app.waitFor { setting() == false })
        assertShown(dark = true, why = "the page was lightened after a No")

        openPage(DarkModePages.dark(), n = 3)
        SystemClock.sleep(4_000)
        assertFalse("the app asked again", app.textShown(question))
    }

    @Test
    fun yes_lightensADarkPage_atOnce_andItFollowsThePhone() {
        openPageThatAsks(DarkModePages.dark())
        answer(R.string.follow_dark_mode_yes)
        assertShown(dark = false, why = "the page stayed dark after a Yes")
        assertEquals(true, setting())
        phone(dark = true)
        assertShown(dark = true, why = "the page didn't follow the phone to dark")
        phone(dark = false)
        assertShown(dark = false, why = "the page didn't follow the phone back to light")
    }

    @Test
    fun yes_darkensALightPage_atOnce_andItFollowsThePhone() {
        phone(dark = true)
        openPageThatAsks(DarkModePages.light())
        answer(R.string.follow_dark_mode_yes)
        assertShown(dark = true, why = "the page stayed light after a Yes")
        phone(dark = false)
        assertShown(dark = false, why = "the page didn't follow the phone to light")
    }

    @Test
    fun on_newPages_comeInThePhonesLook_unasked() {
        follow(true)
        FollowDarkMode.asks = true
        openPage(DarkModePages.dark())
        assertShown(dark = false, why = "a dark page came dark")
        openPage(DarkModePages.light(), n = 2)
        phone(dark = true)
        assertShown(dark = true, why = "a light page stayed light")
        assertFalse("the app asked, already answered", app.textShown(question))
    }

    @Test
    fun aPageLikeThePhone_isntAskedAbout() {
        FollowDarkMode.asks = true
        openPage(DarkModePages.light())
        SystemClock.sleep(4_000)
        assertFalse("the app asked", app.textShown(question))
    }
}
