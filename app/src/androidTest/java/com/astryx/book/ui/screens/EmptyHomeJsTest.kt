package com.astryx.book.ui.screens
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.astryx.book.PageFixture
import com.eepiemi.materialbook.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * empty_home.js: Home that Facebook sent with no posts (the user's phone, 2026-12-14: only Create
 * story and "Add friends to see more") is loaded again, once. Home's list as read on the emulator
 * (2026-12-14): the tab bar, composer and stories rows with no data-tracking-duration-id, each post
 * a row with one, and the feed's end cards with a data-on-first-visibility-action-id. Home is told
 * by scripts.js's isFeed, stubbed here; the wait is shortened and the reload counted.
 */
@RunWith(AndroidJUnit4::class)
class EmptyHomeJsTest {

    private val page = PageFixture(width = 1080, height = 2000, domStorage = true)

    private fun open(vararg rows: String, home: Boolean = true, visibility: String = "visible") {
        page.load(
            "https://m.facebook.com/",
            "<html><body><div data-type='vscroller'><div>tab bar</div><div>What's on your mind?</div>" +
                "<div data-srat='43'>Create story</div>${rows.joinToString("")}</div></body></html>"
        )
        page.stubPageCalls()
        // The page's visibility, as the test sets it in window.__visibility (a test WebView's is its own).
        page.eval(
            "window.isFeed = function () { return $home; }; window.__reloads = 0; window.__visibility = '$visibility';" +
                " Object.defineProperty(document, 'visibilityState', { configurable: true, get: function () { return window.__visibility; } }); 1"
        )
        runScript()
    }

    // The script, its wait shortened and its reloads counted.
    private fun runScript() {
        page.run(R.raw.empty_home)
        page.eval("window.__astryxEmptyHome.quietMs = 300; window.__astryxEmptyHome.reload = function () { window.__reloads++; }; 1")
    }

    private fun reloads() = page.eval("window.__reloads").toInt()

    // The page as it is after a reload: the script runs again, sessionStorage kept.
    private fun runAgain() {
        page.eval("delete window.__astryxEmptyHome; 1")
        runScript()
    }

    @Test
    fun homeWithNoPosts_isLoadedAgain_onceInTenMinutes() {
        open(END_CARD)
        assertTrue("Home with no posts wasn't loaded again", page.waitFor { reloads() == 1 })
        assertEquals("\"emptyHome 4\"", page.pageCalls("rows"))

        runAgain()
        Thread.sleep(3_000)
        assertEquals("Home still empty was loaded again within ten minutes", 1, reloads())
    }

    @Test
    fun homeWithPosts_isLeftAlone_evenWithEveryPostHidden() {
        // Remove ads or Hide suggested posts hid it: a reload wouldn't bring others.
        open(POST, END_CARD)
        Thread.sleep(3_000)
        assertEquals(0, reloads())
    }

    @Test
    fun postsComingLate_stopTheWait() {
        open()
        page.eval("window.__astryxEmptyHome.quietMs = 2500; 1")
        Thread.sleep(1_200)
        page.eval("document.querySelector('[data-type=vscroller]').insertAdjacentHTML('beforeend', \"$POST\"); 1")
        Thread.sleep(3_000)
        assertEquals(0, reloads())
    }

    // Loaded with the screen off, Home gets its posts only once it's shown: v1.64.1 reloaded it the
    // moment the phone was unlocked (the user's phone, 2026-12-14).
    @Test
    fun homeLoadedOffScreen_waitsItsWholeTimeOnScreen() {
        open(END_CARD, visibility = "hidden")
        Thread.sleep(4_000) // longer off screen than the wait below
        assertEquals("Home was loaded again while off screen", 0, reloads())

        page.eval("window.__astryxEmptyHome.quietMs = 2500; window.__visibility = 'visible'; 1")
        Thread.sleep(1_500)
        assertEquals("Home was loaded again as soon as it was shown", 0, reloads())
        assertTrue("Home still with no posts on screen wasn't loaded again", page.waitFor { reloads() == 1 })
    }

    @Test
    fun anotherPage_isLeftAlone() {
        open(END_CARD, home = false)
        Thread.sleep(3_000)
        assertEquals(0, reloads())
    }

    private companion object {
        const val POST = "<div data-dcm-id='1' data-tracking-duration-id='1' style='display:none'>A Page: some text</div>"
        const val END_CARD =
            "<div data-tracking-duration-id='2' data-on-first-visibility-action-id='5'>Add friends to see more</div>"
    }
}
