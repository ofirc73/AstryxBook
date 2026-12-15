package com.astryx.book.ui.screens
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.astryx.book.PageFixture
import com.astryx.book.ui.screens.PageBars.GROUP_BAR
import com.astryx.book.ui.screens.PageBars.PAGE_BAR
import com.eepiemi.materialbook.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * tab_bar_copy.js: m.facebook.com draws a group, a profile, a Page and a post without its tab bar
 * (2026-12-08), so the script keeps the tab bar from the pages that have one and draws it under the
 * screen's top bar. The tab bar is built as read on the emulator: each tab's key the first word of
 * its aria-label, its badge under a "hidden" key before its icon, the list's box taller than its
 * tabs (Notifications); the screen as there: its fixed top bar ([PageBars]), its list padded down
 * by the bar's height, in a box that takes no touches; a profile's and a Page's with its sections'
 * tabs (Posts, About) in the list. Facebook's dark mode (its menu's) is its theme colour and white
 * icons, as read there on 2026-12-09, and in Hebrew its tabs run right to left, each aria-label
 * between left-to-right marks.
 */
@RunWith(AndroidJUnit4::class)
class TabBarCopyJsTest {

    private val page = PageFixture(width = 1080, height = 2000, domStorage = true, blockNavigations = true)

    // Home's tab bar (Home selected: its filled icon "h"), then Notifications' (its filled "N");
    // a tab whose page the script doesn't know ("shops") is left out.
    private fun rememberTheTabBar(rtl: Boolean = false, keys: List<String> = TABS) {
        page.load("https://m.facebook.com/", tabBar(selected = "feed", rtl = rtl, keys = keys))
        page.eval("localStorage.removeItem('astryxTabBar'); 1")
        page.run(R.raw.tab_bar_copy)
        assertTrue("Home's tab bar wasn't kept", page.waitFor { page.eval("localStorage.getItem('astryxTabBar') !== null") == "true" })
        page.load("https://m.facebook.com/notifications/", tabBar(selected = "notifications", rtl = rtl, keys = keys))
        page.run(R.raw.tab_bar_copy)
        assertTrue("Notifications' tab bar wasn't kept", page.waitFor {
            page.eval("JSON.parse(localStorage.getItem('astryxTabBar')).tabs.filter(function (t) { return t.key === 'feed'; })[0].glyph") == "\"H\""
        })
    }

    private fun openScreen(path: String = "/groups/123/", screen: String = GROUP_SCREEN) {
        page.load("https://m.facebook.com$path", screen)
        page.run(R.raw.scripts)
        page.run(R.raw.tab_bar_copy)
    }

    private fun copyShown() = page.eval("!!document.getElementById('$BAR_ID')") == "true"

    private fun copyKeys() = page.eval(
        "[].map.call(document.querySelectorAll('#$BAR_ID [data-astryx-tab]'), function (a) {" +
            " return a.getAttribute('data-astryx-tab'); }).join(' ')"
    )

    // The copy's background and its icons' colour.
    private fun copyColours() = page.eval(
        "(function (bar) { return getComputedStyle(bar).backgroundColor + ' ' + getComputedStyle(bar.querySelector('span')).color; })(" +
            "document.getElementById('$BAR_ID'))"
    )

    @Test
    fun aGroup_showsTheTabBarKept_underItsTopBar_withItsListMovedDown() {
        rememberTheTabBar()
        openScreen()
        assertTrue("no tab bar on the group", page.waitFor { copyShown() })
        // Each tab's plain icon: Home's from Notifications, Notifications' from Home.
        assertEquals("\"feed:H friends:F notifications:n\"", page.eval(
            "[].map.call(document.querySelectorAll('#$BAR_ID [data-astryx-tab]'), function (a) {" +
                " return a.getAttribute('data-astryx-tab') + ':' + a.textContent; }).join(' ')"
        ))
        val shown = page.eval(
            "(function (bar, header, first) { return [bar.top, bar.height, header.bottom, first.top," +
                " getComputedStyle(document.getElementById('list')).paddingTop].join(' '); })(" +
                "document.getElementById('$BAR_ID').getBoundingClientRect(), document.getElementById('header').getBoundingClientRect()," +
                " document.getElementById('first').getBoundingClientRect())"
        )
        // Right under the group's bar, the tabs' height (not the list's 94), the list below it.
        assertEquals("bar top, height, group bar's bottom, list's first top, list's padding", "\"45 50 45 95 95px\"", shown)
    }

    @Test
    fun aTabsTap_opensItsPage_andIsntFacebooks() {
        rememberTheTabBar()
        openScreen()
        assertTrue(page.waitFor { copyShown() })
        // A touch on Friends, as the screen gives it: on the bar (Facebook's stylesheet takes
        // touches off links and spans), at the tab's place.
        val seenByThePage = page.eval(
            "(function () { var bar = document.getElementById('$BAR_ID');" +
                " var r = bar.querySelector('[data-astryx-tab=friends]').getBoundingClientRect();" +
                " window.__fbTouches = 0; ['touchstart', 'touchend', 'click'].forEach(function (t) {" +
                " document.addEventListener(t, function () { window.__fbTouches++; }, true); });" +
                " var touch = new Touch({ identifier: 1, target: bar, clientX: r.left + r.width / 2, clientY: r.top + r.height / 2 });" +
                " bar.dispatchEvent(new TouchEvent('touchstart', { bubbles: true, cancelable: true, touches: [touch], changedTouches: [touch] }));" +
                " bar.dispatchEvent(new TouchEvent('touchend', { bubbles: true, cancelable: true, touches: [], changedTouches: [touch] }));" +
                " return window.__fbTouches; })()"
        )
        assertEquals("Facebook's page got the tab's touches", "0", seenByThePage)
        assertTrue("Friends didn't open (${page.navigations})", page.waitFor { "https://m.facebook.com/friends/" in page.navigations })
    }

    // Facebook's sheets (the group's ⋯) and their dimming come later in the screen's box at the
    // same z-index: drawn over the copy, which was drawn over them when it was put at the box's end.
    @Test
    fun aSheetFacebookOpens_coversTheTabBar() {
        rememberTheTabBar()
        openScreen()
        assertTrue(page.waitFor { copyShown() })
        page.eval(
            "var dim = document.createElement('div'); dim.id = 'dim';" +
                " dim.setAttribute('style', 'position:fixed;top:0;left:0;width:100%;height:100%;z-index:1;pointer-events:auto;background:rgba(0,0,0,.4)');" +
                " document.getElementById('screen').appendChild(dim); 1"
        )
        Thread.sleep(300)
        assertEquals("\"dim\"", page.eval(
            "(function (r) { return document.elementFromPoint(r.left + r.width / 2, r.top + r.height / 2).id; })(" +
                "document.getElementById('$BAR_ID').getBoundingClientRect())"
        ))
    }

    @Test
    fun aProfileAndAPage_showTheTabBar_andTheirSectionsTabsArentKeptAsIt() {
        rememberTheTabBar()
        val kept = page.eval("localStorage.getItem('astryxTabBar')")
        for (path in listOf("/profile.php?id=4", "/NASA/", "/people/Some-Name/100/")) {
            openScreen(path, PROFILE_SCREEN)
            assertTrue("no tab bar at $path", page.waitFor { copyShown() })
            assertEquals("the tab bar at $path", "\"feed friends notifications\"", copyKeys())
            assertEquals("the sections' tabs were kept at $path", kept, page.eval("localStorage.getItem('astryxTabBar')"))
        }
    }

    // A post opened from the feed or a Page (by its time) is a screen of its own too, with no
    // sections' tabs; a full load of it shows it on Home instead, which has the tab bar.
    @Test
    fun aPostsOwnPage_showsTheTabBar() {
        rememberTheTabBar()
        for (path in listOf("/story.php?story_fbid=1&id=2", "/permalink.php?story_fbid=1&id=2", "/NASA/posts/123/")) {
            openScreen(path, POST_SCREEN)
            assertTrue("no tab bar at $path", page.waitFor { copyShown() })
            assertEquals("the tab bar at $path", "\"feed friends notifications\"", copyKeys())
        }
    }

    // Search results have a top bar and tabs too, but aren't a profile; nor is a post's photo.
    @Test
    fun searchResultsOrAPhoto_getNoTabBar() {
        rememberTheTabBar()
        for (path in listOf("/search_results/?q=nasa", "/NASA/photos/123/")) {
            openScreen(path, PROFILE_SCREEN)
            Thread.sleep(1000)
            assertEquals("a tab bar at $path", "false", page.eval("!!document.getElementById('$BAR_ID')"))
            assertEquals("\"45px\"", page.eval("getComputedStyle(document.getElementById('list')).paddingTop"))
        }
    }

    // Facebook's dark mode: the copy takes the page's background and the icons' colour kept from a
    // tab bar in that theme, else Facebook's white on dark; each theme's colour is kept apart.
    // AMOLED black (amoled_black.js) turns the theme colour black once the page is drawn.
    @Test
    fun inDarkMode_theTabBarIsDark_inEachThemesColours_andGoesBlackWithAmoledBlack() {
        rememberTheTabBar()
        openScreen("/groups/123/", screen(GROUP_BAR, "Group", theme = DARK))
        assertTrue("no tab bar on the dark group", page.waitFor { copyShown() })
        assertEquals("not Facebook's dark colours with none kept for dark mode",
            "\"rgb(36, 37, 38) rgb(255, 255, 255)\"", copyColours())

        page.load("https://m.facebook.com/?n=2", tabBar(selected = "feed", theme = DARK, color = DARK_ICONS))
        page.run(R.raw.tab_bar_copy)
        assertTrue("the dark tab bar's colour wasn't kept", page.waitFor {
            page.eval("JSON.parse(localStorage.getItem('astryxTabBar')).colors['$DARK']") == "\"$DARK_ICONS\""
        })
        openScreen("/groups/123/?n=2", screen(GROUP_BAR, "Group", theme = DARK))
        assertTrue(page.waitFor { copyShown() })
        assertEquals("not the dark tab bar's colours", "\"rgb(36, 37, 38) $DARK_ICONS\"", copyColours())

        page.eval("document.querySelector('meta[name=theme-color]').setAttribute('content', '#000000');" +
            " document.body.appendChild(document.createElement('div')); 1")
        assertTrue("the tab bar didn't go black with the page (${copyColours()})", page.waitFor {
            copyColours() == "\"rgb(0, 0, 0) rgb(255, 255, 255)\""
        })

        openScreen("/groups/123/?n=3", GROUP_SCREEN)
        assertTrue(page.waitFor { copyShown() })
        assertEquals("the light colours weren't kept", "\"rgb(255, 255, 255) $LIGHT_ICONS\"", copyColours())
    }

    // Facebook in Hebrew lays its tabs out right to left (Home on the right): the copy keeps their
    // order on the screen.
    @Test
    fun inARightToLeftLanguage_theTabBarRunsAsFacebooksDoes() {
        rememberTheTabBar(rtl = true)
        openScreen()
        assertTrue("no tab bar on the group", page.waitFor { copyShown() })
        assertEquals("\"notifications friends feed\"", copyKeys())
        assertEquals("not each tab's plain icon", "\"n F H\"", page.eval(
            "[].map.call(document.querySelectorAll('#$BAR_ID [data-astryx-tab]'), function (a) { return a.textContent; }).join(' ')"
        ))
    }

    // The six tabs of Home on the owner's phone (2026-12-09), Reels among them (the test account has
    // no Reels tab, so the live checks never see one): each copied in its place, Reels opening it.
    @Test
    fun everyTabOfHome_reelsIncluded_isCopiedInItsPlace() {
        rememberTheTabBar(keys = SIX_TABS)
        openScreen()
        assertTrue("no tab bar on the group", page.waitFor { copyShown() })
        assertEquals("\"${SIX_TABS.joinToString(" ")}\"", copyKeys())
        assertEquals("\"https://m.facebook.com/reels/\"", page.eval("document.querySelector('#$BAR_ID [data-astryx-tab=reels]').href"))
    }

    private companion object {
        const val BAR_ID = "astryx-tab-bar-copy"

        // Home's tabs: "shops", a tab the script doesn't know, is left out of the copy.
        val TABS = listOf("feed", "friends", "shops", "notifications")
        val SIX_TABS = listOf("feed", "friends", "messages", "reels", "notifications", "marketplace")

        const val DARK = "#242526"
        const val LIGHT_ICONS = "rgb(101, 103, 107)"
        const val DARK_ICONS = "rgb(228, 230, 235)"
        // Around a tab's aria-label in a right-to-left language.
        const val LRM = "\u200E"

        // One tab: its badge (a number under a "hidden" key) before its icon, [glyph], in [color]. Its
        // label as Facebook writes it since 2026-12-15: "Home feed, 1 of 5", "Friends, 2 of 5".
        fun tab(key: String, index: Int, count: Int, glyph: String, selected: Boolean, color: String, rtl: Boolean): String {
            val name = if (key == "feed") "Home feed" else key.replaceFirstChar { it.uppercase() }
            val label = if (rtl) "$LRM$name, $index of $count$LRM" else "$name, $index of $count"
            return "<div role='tab' aria-label='$label' aria-selected='$selected' style='width:100px;height:50px'>" +
                "<div data-hidden-ref-key='$key.pill.jewel.hidden'><span>9</span></div>" +
                "<span style='font-size:24px;color:$color'>$glyph</span></div>"
        }

        // A tab's icon: Home's and Notifications' filled when selected (lower case for Home, upper
        // case for Notifications, as each differs from the plain one), the others' key's initial.
        fun glyph(key: String, selected: Boolean) = when (key) {
            "feed" -> if (selected) "h" else "H"
            "notifications" -> if (selected) "N" else "n"
            else -> key.take(1).uppercase()
        }

        // The tab bar of [keys] with [selected]'s tab selected, in [theme]; right to left with [rtl].
        fun tabBar(selected: String, theme: String = "#ffffff", color: String = LIGHT_ICONS, rtl: Boolean = false, keys: List<String> = TABS) =
            "<html><head><meta name='viewport' content='width=device-width'><meta name='theme-color' content='$theme'></head>" +
                "<body style='margin:0'><div role='tablist' style='display:flex;height:94px;direction:${if (rtl) "rtl" else "ltr"}'>" +
                keys.mapIndexed { i, key -> tab(key, i + 1, keys.size, glyph(key, key == selected), key == selected, color, rtl) }.joinToString("") +
                "</div></body></html>"

        // A screen of its own: its fixed top bar ([bar]), its list padded down by the bar's height
        // and starting with [content], in a box that takes no touches.
        fun screen(bar: String, content: String, theme: String = "#ffffff") =
            "<html><head><meta name='viewport' content='width=device-width'><meta name='theme-color' content='$theme'></head>" +
                "<body style='margin:0'>" +
                "<div id='screen' style='pointer-events:none'>" +
                "<div id='header' style='position:fixed;top:0;left:0;width:411px;height:45px;z-index:1;pointer-events:auto'>$bar</div>" +
                "<div id='list' data-type='vscroller' style='position:relative;z-index:0;padding-top:45px'>" +
                "<div id='first' style='height:600px'>$content</div><div style='height:2000px'></div></div>" +
                "</div></body></html>"

        val GROUP_SCREEN = screen(GROUP_BAR, "Group")

        // A post's: the post, no sections' tabs.
        val POST_SCREEN = screen(PAGE_BAR, "A post")

        // A profile's or a Page's: its sections' tabs (no "feed" among them) under its cover.
        val PROFILE_SCREEN = screen(
            PAGE_BAR,
            "<div role='tablist' style='display:flex;margin-top:400px'>" +
                "<div role='tab' aria-label='Posts' aria-selected='true' style='width:200px;height:50px'><span>Posts</span></div>" +
                "<div role='tab' aria-label='About' aria-selected='false' style='width:200px;height:50px'><span>About</span></div></div>"
        )
    }
}
