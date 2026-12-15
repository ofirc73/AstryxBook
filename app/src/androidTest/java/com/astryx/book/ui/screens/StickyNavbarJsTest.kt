package com.astryx.book.ui.screens
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.astryx.book.PageFixture
import com.eepiemi.materialbook.R
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Tests for sticky_navbar.js (upstream's *Sticky navbar*, mobile site): Facebook's top bar and tab
 * bar are pinned to the top, and the feed's list starts below them; where Facebook's own top bar
 * holds the tab bar (since 2026-12-15, some accounts), that bar is only kept on screen. The fixtures
 * are the shapes the script looks for on m.facebook.com; scripts.js's isDesktopMode/isFeed are
 * stubbed. Live: stickyNavbar_keepsTheTabBarOnScreen_downTheFeed.
 */
@RunWith(AndroidJUnit4::class)
class StickyNavbarJsTest {

    private val page = PageFixture(width = 1080, height = 2000)

    private val feed =
        "<div id='nav' class='m' data-tti-phase='-1' data-mcomponent='MContainer' data-type='container' data-focusable='true' style='height:50px'>" +
            "<div aria-label='Facebook logo'></div></div>" +
            "<div id='tabs' class='m' role='tablist' data-tti-phase='-1' data-type='container' data-mcomponent='MContainer' style='height:40px'>" +
            "<div aria-label='feed, 1 of 5'></div></div>" +
            "<div id='list' data-type='vscroller' data-is-pull-to-refresh-allowed='true'><div id='rows' style='height:5000px'>posts</div></div>"

    // Home as some accounts get it since 2026-12-15 (read on the phone): the tab bar inside
    // Facebook's own top bar, pinned by its CSS, and the list padded for both by the server, the
    // pull-to-refresh spinner resting in that padding.
    private val feedInFacebooksTopBar =
        "<style>.fixed-container { position: fixed; } .fixed-container.top { top: 0; z-index: 1000; }</style>" +
            "<div class='m fixed-container top' data-tti-phase='-1' data-mcomponent='MContainer' data-type='container' data-focusable='true' style='height:93px; width:100%'>" +
            "<div id='nav' style='height:43px'><div aria-label='Facebook logo'></div></div>" +
            "<div id='tabs' class='m vertically-snappable' role='tablist' data-tti-phase='-1' data-type='container' data-mcomponent='MContainer' style='height:50px'>" +
            "<div aria-label='Home feed, 1 of 6'></div></div></div>" +
            "<div id='list' data-type='vscroller' data-is-pull-to-refresh-allowed='true' style='padding-top:93px'>" +
            "<div id='spinner' class='pull-to-refresh-spinner-container' style='height:36px; margin-top:-36px'><div class='pull-to-refresh-spinner'></div></div>" +
            "<div id='filler' class='filler'></div><div id='rows' style='height:5000px'>posts</div></div>"

    private fun style(id: String, property: String) =
        page.eval("document.getElementById('$id').style.$property").removeSurrounding("\"")

    private fun edge(id: String, side: String) =
        page.eval("Math.round(document.getElementById('$id').getBoundingClientRect().$side)").toInt()

    private fun loadFeed(html: String) {
        page.load("https://m.facebook.com/", "<html><body>$html</body></html>")
        page.eval("window.isDesktopMode = function () { return false; }; window.isFeed = function () { return true; }; 1")
        page.run(R.raw.sticky_navbar)
    }

    @Test
    fun facebooksOwnTopBar_withTheTabBarInside_isLeftAsFacebookHasIt() {
        loadFeed(feedInFacebooksTopBar)

        assertEquals("the tab bar sits right under the header", edge("nav", "bottom"), edge("tabs", "top"))
        assertEquals("the feed starts right under the tab bar (no gap)", edge("tabs", "bottom"), edge("rows", "top"))
        assertEquals("the tab bar wasn't moved", "", style("tabs", "top"))
        assertEquals("no offset over the server's padding", "", style("filler", "marginTop"))
        assertEquals("the spinner is left as Facebook has it", "", style("spinner", "zIndex"))

        // Down the feed Facebook slides its bar away, as it did on the phone.
        page.eval("window.scrollTo(0, 2000); var bar = document.querySelector('.fixed-container.top');" +
            "bar.style.setProperty('transform', 'translateY(-93px)'); bar.style.setProperty('position', 'absolute', 'important'); 1")
        assertEquals("Facebook's top bar is kept at the top down the feed", 0, edge("nav", "top"))
        assertEquals("with the tab bar under the header", edge("nav", "bottom"), edge("tabs", "top"))

        // Back up the feed it brings the bar in from above, as it did on the phone (its 200 ms made
        // a minute here, so an animation would still be running when it's read).
        page.eval("window.scrollTo(0, 1000); bar.style.transform = 'translateY(-93px)'; bar.offsetHeight;" +
            "bar.style.transition = 'transform 60s'; bar.style.transform = 'none'; 1")
        assertEquals("the bar doesn't slide in from above", "0",
            page.eval("document.querySelector('.fixed-container.top').getAnimations().length"))
        assertEquals("it stays at the top", 0, edge("nav", "top"))
    }

    @Test
    fun theTopBarAndTabBar_arePinned_andTheFeedStartsBelowThem() {
        loadFeed(feed)

        assertEquals("fixed", style("nav", "position"))
        assertEquals("0px", style("nav", "top"))
        assertEquals("fixed", style("tabs", "position"))
        assertEquals("the tab bar sits under the top bar", "50px", style("tabs", "top"))
        assertEquals("the list's first row starts under both", "90px", style("rows", "marginTop"))
    }
}
