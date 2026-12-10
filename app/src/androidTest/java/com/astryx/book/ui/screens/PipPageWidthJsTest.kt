package com.astryx.book.ui.screens
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.astryx.book.PageFixture
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * PIP_HOLD_PAGE_WIDTH_JS and PIP_RELEASE_PAGE_WIDTH_JS: while in PiP m.facebook.com's client is
 * kept from measuring the window again (its `Env.vpdlen` set), so it doesn't draw its screens
 * again for the PiP window's width; the page's own value comes back when PiP ends. Facebook's
 * measuring itself is checked live (`aReel_keepsPlayingInPip`: the reel's video stays in PiP).
 */
@RunWith(AndroidJUnit4::class)
class PipPageWidthJsTest {

    private val page = PageFixture()

    private fun open(env: String) {
        page.load("https://m.facebook.com/", "<html><body><script>$env</script></body></html>")
    }

    private fun vpdlen() = page.eval("String(window.Env && window.Env.vpdlen)").trim('"')

    @Test
    fun inPip_facebookKeepsItsWidth_andGetsItsOwnSettingBackAfter() {
        open("window.Env = { vpdlen: false };")
        page.eval(PIP_HOLD_PAGE_WIDTH_JS)
        assertEquals("true", vpdlen())
        // Run again on each page finishing in PiP: the page's own value is still the one kept.
        page.eval(PIP_HOLD_PAGE_WIDTH_JS)
        page.eval(PIP_RELEASE_PAGE_WIDTH_JS)
        assertEquals("false", vpdlen())
        // Released again (every page finishing outside PiP): nothing changes.
        page.eval(PIP_RELEASE_PAGE_WIDTH_JS)
        assertEquals("false", vpdlen())
    }

    @Test
    fun aPageWithoutTheSetting_isLeftAlone() {
        open("window.Env = { other: 1 };")
        page.eval(PIP_HOLD_PAGE_WIDTH_JS)
        assertEquals("false", page.eval("'vpdlen' in window.Env"))
        page.eval(PIP_RELEASE_PAGE_WIDTH_JS)
        assertEquals("false", page.eval("'vpdlen' in window.Env"))
    }
}
