// Astryxbook, 2026
package com.astryx.book.ui.screens

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.astryx.book.DarkModePages
import com.astryx.book.DarkModePages.paintJs
import com.astryx.book.PageFixture
import com.eepiemi.materialbook.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * "Follow the phone's dark mode" on Facebook's pages: page_look.js gives a dark one Facebook's light
 * colours while the phone is light, and desktop_look.js picks the desktop site's look. The phone's
 * theme is a stand-in for matchMedia.
 */
@RunWith(AndroidJUnit4::class)
class PageLookJsTest {

    private val page = PageFixture(width = 1080, height = 2000, domStorage = true)

    private fun load(html: String, url: String = HOME, phoneDark: Boolean = false, follow: Boolean = true) {
        page.load(url, html)
        page.stubPageCalls()
        page.eval(
            """
            sessionStorage.clear();
            window.__phone = { matches: $phoneDark, heard: [], addEventListener: function (type, f) { this.heard.push(f); } };
            window.matchMedia = function () { return window.__phone; };
            window.__astryxFollowDark = $follow; 1
            """.trimIndent()
        )
        listOf(R.raw.media_address, R.raw.page_look, R.raw.desktop_look).forEach { page.run(it) }
    }

    private fun phone(dark: Boolean) =
        page.eval("window.__phone.matches = $dark; window.__phone.heard.forEach(function (f) { f(); }); 1")

    private fun follow(yes: Boolean) = page.eval("window.__astryxLook.follow($yes); 1")
    private fun color(id: String) = page.eval("getComputedStyle(document.getElementById('$id')).color")
    private fun paint(id: String, pseudo: String = "::before") = page.eval(paintJs(id, pseudo))
    private fun themeColor() = page.eval("document.querySelector('meta[name=theme-color]').content")

    private fun assertDark(why: String) {
        assertEquals(why, DARK_CARD, paint("card"))
        assertEquals(why, "\"#242526\"", themeColor())
    }

    private fun assertLight(why: String) {
        assertEquals(why, WHITE, paint("card"))
        assertEquals(why, "\"#ffffff\"", themeColor())
    }

    @Test
    fun aDarkPage_getsFacebooksLightColours() {
        load(
            DarkModePages.dark(
                "<div id='name' style='color:#e4e6eb;'>Name</div><div id='time' style='height:9px; color: rgb(176, 179, 184);'>1h</div>" +
                    "<div id='link' style='color:#4599ff;'>See more</div><div id='row' class='m otf-7544062282061765447'>What's on your mind?</div>" +
                    "<div id='button' class='m bg-s5' style='color:#e4e6eb;'>Like</div>"
            )
        )
        assertLight("the page stayed dark")
        assertEquals("the ground between the cards", "\"rgb(188, 192, 196)\"", paint("screen"))
        assertEquals("a row painted on its ::after", WHITE, paint("row", "::after"))
        assertEquals("a grey button", "\"rgb(231, 233, 238)\"", paint("button"))
        assertEquals("a name", BLACK_TEXT, color("name"))
        assertEquals("small grey text", "\"rgb(101, 103, 107)\"", color("time"))
        assertEquals("a link", "\"rgb(0, 100, 209)\"", color("link"))
    }

    @Test
    fun whatLiesOnAColour_onBlack_orHasAShadow_keepsItsWhiteText() {
        val text = "<div style='color:#ffffff;'"
        load(
            DarkModePages.dark(
                "<div id='blue' class='m bg-s3'>$text id='onBlue'>Add to story</div></div>" +
                    "<div id='black' class='m bg-s4'>$text id='onBlack'>1.2K views</div></div>" +
                    "<div style='background-color:#dd2334;'>$text id='onRed'>9</div></div>" +
                    "<div style='color:#ffffff;text-shadow:0 1px 2px black;' id='shadowed'>Your story</div>" +
                    "<div data-markup-text-ref-key='feed.count'>$text id='badge'>15+</div></div>"
            )
        )
        assertLight("the page stayed dark")
        listOf("onBlue", "onBlack", "onRed", "shadowed", "badge").forEach { assertEquals(it, WHITE, color(it)) }
        assertEquals("\"rgb(8, 102, 255)\"", paint("blue"))
        assertEquals("\"rgb(0, 0, 0)\"", paint("black"))
    }

    // A comment opened from its notification (read 2026-12-30): Facebook's dark pages have a light blue row
    // for it, with the comment's dark bubble on it.
    @Test
    fun aHighlightedComment_isLightenedOnItsLightBlueRow() {
        load(
            DarkModePages.dark(
                "<div id='row' class='m bg-s42'><div id='bubble' class='m bg-s25'><div id='words' style='color:#f2f4f7;'>Nice</div></div>" +
                    "<div id='like' style='color:#b0b3b8;'>Like</div></div>",
                head = DarkModePages.paint(42, "rgb(235, 245, 255)") + DarkModePages.paint(25, "rgb(51, 51, 52)")
            )
        )
        assertEquals("the highlight itself", "\"rgb(235, 245, 255)\"", paint("row"))
        assertEquals("the comment's bubble", "\"rgb(231, 233, 238)\"", paint("bubble"))
        assertEquals("the comment", BLACK_TEXT, color("words"))
        assertEquals("the row's small text", "\"rgb(101, 103, 107)\"", color("like"))
    }

    // A post's last photo with more behind it (read 2026-12-30): the photo, the veil and the number lie
    // side by side in the page, one over the other on the screen.
    @Test
    fun theNumberOnAPhotosVeil_staysWhite() {
        load(
            DarkModePages.dark(
                "<div class='m'><div class='m bg-s13'><img alt=''></div><div id='veil' class='m bg-s42'></div>" +
                    "<div class='m'><div id='more' style='color:#ffffff;'>+2</div></div></div>" +
                    // The dark behind an open menu is a veil too, but the menu isn't on a photo.
                    "<div class='m'><div class='m bg-s13'></div><div class='m bg-s42'></div>" +
                    "<div id='menu' class='m bg-s13'><div id='entry' style='color:#ffffff;'>Copy link</div></div></div>",
                head = DarkModePages.paint(42, "rgba(0, 0, 0, 0.298)") + DarkModePages.paint(13, "rgb(51, 51, 52)")
            )
        )
        assertEquals("the veil", "\"rgba(0, 0, 0, 0.298)\"", paint("veil"))
        assertEquals("the number on it", WHITE, color("more"))
        assertEquals("a menu", "\"rgb(231, 233, 238)\"", paint("menu"))
        assertEquals("a menu's entry", BLACK_TEXT, color("entry"))
    }

    // A post in big letters on a background (National Geographic's, read 2026-12-30): its text comes after
    // its background in the page, moved up onto it.
    @Test
    fun aPostInBigLetters_keepsItsWhiteTextOnItsBackground() {
        fun post(background: String, id: String) =
            "<div class='m'><div class='m' style='height:288px; background-color:$background;'></div>" +
                "<div class='m' style='margin-top:-192px; height:96px;'><div id='$id' style='color: rgb(255, 255, 255);'>Hello</div></div></div>" +
                "<div class='m' style='height:96px;'></div>"
        load(DarkModePages.dark(post("#111111", "onBlack") + post("#c600ff", "onPurple") + "<div id='after' style='color:#ffffff;'>Like</div>"))
        assertEquals("on black", WHITE, color("onBlack"))
        assertEquals("on a colour", WHITE, color("onPurple"))
        assertEquals("the text after the post", BLACK_TEXT, color("after"))
    }

    // A story's card on a profile (read 2026-12-30): the text at its bottom comes after a dark gradient in
    // the page, moved up onto it.
    @Test
    fun theTextOnAStoryCardsDarkGradient_staysWhite() {
        load(
            DarkModePages.dark(
                "<div class='m' style='height:113px; background-image:linear-gradient(to bottom, rgba(0,0,0,0.0),rgba(0,0,0,0.47843137));'></div>" +
                    "<div class='m' style='margin-top:-91px; height:81px;'><div id='viewers' style='color: rgb(255, 255, 255);'>No viewers yet</div></div>" +
                    "<div class='m' style='height:32px;'></div><div id='after' style='color:#ffffff;'>Like</div>"
            )
        )
        assertEquals("on the gradient", WHITE, color("viewers"))
        assertEquals("the text after the card", BLACK_TEXT, color("after"))
    }

    @Test
    fun whatFacebookAddsLater_isLightenedToo() {
        load(DarkModePages.dark())
        page.eval(
            """
            var s = document.createElement('style');
            s.textContent = ".bg-s9::before { content: ''; background-color: rgba(51, 51, 52, 1.0); }";
            document.body.appendChild(s);
            var d = document.createElement('div');
            d.innerHTML = '<div id="post" class="m bg-s9"><div id="words" style="color:#ffffff;">New</div></div>';
            document.getElementById('card').appendChild(d);
            1
            """.trimIndent()
        )
        assertTrue("the new post's card stayed dark", page.waitFor(2_000) { paint("post") == "\"rgb(231, 233, 238)\"" })
        assertEquals(BLACK_TEXT, color("words"))
        // Facebook's theme colour for its next screen.
        page.eval("document.querySelector('meta[name=theme-color]').content = '#252728'; 1")
        assertTrue("the bars went dark", page.waitFor(2_000) { themeColor() == "\"#ffffff\"" })
    }

    @Test
    fun thePhonesTheme_andTheSetting_areFollowedInTheOpenPage() {
        load(DarkModePages.dark())
        assertLight("the page stayed dark")
        phone(dark = true)
        assertDark("the phone is dark, and so is Facebook's page")
        phone(dark = false)
        assertLight("the phone went light")
        follow(false)
        assertDark("the setting is off")
        follow(true)
        assertLight("the setting is on again")
    }

    @Test
    fun off_theAppOnlyTellsThePagesLook() {
        load(DarkModePages.dark(), follow = false)
        assertDark("the setting is off")
        assertEquals("\"pageLook true\"", page.pageCalls("dark"))
        load(DarkModePages.light(), url = "$HOME?n=2", follow = false)
        assertEquals("\"pageLook false\"", page.pageCalls("dark"))
        load("<html><body>The login page</body></html>", url = "$HOME?n=3")
        assertEquals("\"\"", page.pageCalls("dark"))
    }

    @Test
    fun theViewers_stayBlack() {
        listOf("reel/123/", "photo.php?fbid=1", "NASA/videos/a-title/123/", "stories/1/2/").forEach {
            load(DarkModePages.dark(), url = HOME + it)
            assertDark(it)
        }
        load(DarkModePages.dark(), url = HOME + "NASA/photos/")
        assertLight("a Page's list of photos isn't a viewer")
    }

    @Test
    fun aScreenThatCantBeRead_turnsLighteningOff_untilTheAppStartsAnew() {
        // Surfaces painted in a way the script doesn't know: they stay dark, and the text on them doesn't.
        val row = "<div class='bg-stripe' style='height:40px;'><span style='color:#ffffff;'>Some text</span></div>"
        val html = DarkModePages.dark(row.repeat(4), head = ".bg-stripe { background-color: rgb(20, 20, 60); }")
        load(html)
        assertTrue("the unreadable page stayed light", page.waitFor(6_000) { paint("card") == DARK_CARD })
        assertDark("lightened by half")
        assertEquals("\"pageLook undefined, lightenOff 4\"", page.pageCalls("low"))
        assertEquals("\"pageLook undefined, lightenOff 5 5 5 on 20 20 60\"", page.pageCalls("colors"))
        phone(dark = true)
        phone(dark = false)
        assertDark("lightened again")
    }

    // As on a post of few texts (2026-12-30): one of them unreadable took the light look away until a restart.
    @Test
    fun oneUnreadableText_orAScreenStillLoading_keepsLightening() {
        fun row(id: String) = "<div class='bg-stripe' id='$id' style='height:40px;'><span style='color:#ffffff;'>Some text</span></div>"
        val head = ".bg-stripe { background-color: rgb(20, 20, 60); } .bg-loaded { background-color: rgb(255, 255, 255); }"
        val readable = "<div style='color:#e4e6eb;'>Name</div>".repeat(4)
        fun seen(low: Int) = page.waitFor(4_000) { page.eval("(window.__astryxLook.lastCheck || { low: [] }).low.length") == "$low" }

        load(DarkModePages.dark(row("one") + readable, head = head))
        assertTrue("the unreadable text wasn't seen", seen(1))
        Thread.sleep(5_500)
        assertLight("given up for one text")

        load(DarkModePages.dark(row("one") + row("two") + readable, head = head), url = "$HOME?n=2")
        assertTrue("the unreadable texts weren't seen", seen(2))
        page.eval("document.querySelectorAll('.bg-stripe').forEach(function (e) { e.className = 'bg-loaded'; }); 1")
        Thread.sleep(5_500)
        assertLight("given up for a screen that was still loading")
    }

    @Test
    fun aReadableScreen_staysLight() {
        load(DarkModePages.dark("<div style='color:#e4e6eb;'>Name</div><div class='m bg-s3' style='color:#ffffff;'>Follow</div>".repeat(5)))
        assertTrue("the screen was never checked", page.waitFor(4_000) { page.eval("!!window.__astryxLook.lastCheck") == "true" })
        assertEquals("10", page.eval("window.__astryxLook.lastCheck.texts"))
        assertLight("a readable page was given up: ${page.eval("window.__astryxLook.lastCheck.low")}")
    }

    @Test
    fun aLightPage_withThePhoneDark_getsOnlyItsBandsDarkened() {
        load(DarkModePages.light(), phoneDark = true)
        assertEquals("the band the WebView leaves light", "\"rgb(5, 5, 5)\"", paint("screen"))
        assertEquals("the WebView darkens the rest", WHITE, paint("card"))
        assertEquals("\"#ffffff\"", themeColor())
        phone(dark = false)
        assertEquals("\"rgb(188, 192, 196)\"", paint("screen"))
    }

    @Test
    fun aDarkPage_isKeptFromTheWebViewsDarkening() {
        load(DarkModePages.dark(), phoneDark = true)
        assertEquals("\"light only\"", page.eval("getComputedStyle(document.getElementById('card')).colorScheme.split(' ').sort().join(' ')"))
    }

    // The desktop site (Messages): its looks by class.
    private fun desktop(pageLook: String, boxLook: String) =
        "<html class='_9dls $pageLook'><head><meta name='theme-color' content='#252728'></head><body>" +
            "<div id='box' class='$boxLook'>Chats</div></body></html>"

    private fun looks() = page.eval("[document.documentElement, document.getElementById('box')].map(function (e) { return /dark/.test(e.className) ? 'dark' : 'light'; }).join()")

    @Test
    fun theDesktopSite_showsThePhonesLook_andItsOwnAgain() {
        load(desktop(DARK, DARK), url = MESSAGES)
        assertEquals("\"light,light\"", looks())
        assertEquals("\"#FFFFFF\"", themeColor())
        page.eval("document.body.insertAdjacentHTML('beforeend', \"<div id='menu' class='$DARK'></div>\"); 1")
        assertTrue("a menu opened later stayed dark", page.waitFor(2_000) { page.eval("document.getElementById('menu').className") == "\"$LIGHT\"" })
        // The page's colour for the bars, come after the script.
        page.eval("var m = document.querySelector('meta'), n = m.cloneNode(); n.content = '#252728'; m.replaceWith(n); 1")
        assertTrue("the bars went dark", page.waitFor(2_000) { themeColor() == "\"#FFFFFF\"" })
        phone(dark = true)
        assertEquals("\"dark,dark\"", looks())
        assertEquals("\"#252728\"", themeColor())
        phone(dark = false)
        follow(false)
        assertEquals("\"dark,dark\"", looks())
    }

    @Test
    fun aDesktopBox_darkOnALightPage_staysDark() {
        load(desktop(LIGHT, DARK), url = MESSAGES)
        assertEquals("\"light,dark\"", looks())
        phone(dark = true)
        assertEquals("\"dark,dark\"", looks())
    }

    @Test
    fun theStoryCreator_isLeftAsFacebookSentIt() {
        load(desktop(DARK, DARK), url = "https://www.facebook.com/stories/create/")
        assertEquals("\"dark,dark\"", looks())
    }

    private companion object {
        const val HOME = "https://m.facebook.com/"
        const val MESSAGES = "https://www.facebook.com/messages/"
        const val DARK = "__fb-dark-mode"
        const val LIGHT = "__fb-light-mode"
        const val DARK_CARD = "\"rgb(36, 37, 38)\""
        const val WHITE = "\"rgb(255, 255, 255)\""
        const val BLACK_TEXT = "\"rgb(5, 5, 5)\""
    }
}
