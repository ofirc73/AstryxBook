package com.astryx.book.ui.screens
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.astryx.book.PageFixture
import com.astryx.book.assertTrue
import com.eepiemi.materialbook.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

private fun String.unquoted() = removeSurrounding("\"")

/**
 * story_music.js, the native music picker's side in Facebook's story creator, on a fake creator as
 * read on the emulator (2026-11-18): the Add music tool, its panel (search box, rows with Play), a
 * chosen song's card (lyrics styles, Done) and clip bar (Pause / Play, the scrolling strip, Done);
 * and its Alternative text tool, whose panel asks Facebook for the photo's caption (2026-12-10).
 * Facebook's GraphQL answers come through a stubbed XMLHttpRequest, which the script wraps.
 */
@RunWith(AndroidJUnit4::class)
class StoryMusicJsTest {

    private val page = PageFixture(width = 1080, height = 2000)

    private fun open(body: String = CREATOR) {
        page.load("https://www.facebook.com/stories/create/", "<html><body style='margin:0'>$body</body></html>")
        page.eval(FAKE_XHR)
        page.eval("window.__music = []; window.AstryxShare = { postMessage: function (m) { window.__music.push(JSON.parse(m)); } }; 1")
        page.run(R.raw.story_music)
    }

    private fun eval(js: String) = page.eval(js)
    private fun waitFor(js: String) = page.waitFor { eval(js) == "true" }

    // [js] of the last request sent ([r]: method, url, headers, body), its fields by name ([f]) and
    // its variables read back ([v]).
    private fun sent(js: String) = eval("(function (r) { var f = {}; r.body.split('&').forEach(function (p) { var i = p.indexOf('=');" +
        " f[p.slice(0, i)] = decodeURIComponent(p.slice(i + 1)); }); var v = JSON.parse(f.variables); return $js; })" +
        "(window.__sent[window.__sent.length - 1])").unquoted()

    // Facebook's panel asking for songs ([search]: its search text), answered with [answer].
    private fun answer(search: String, answer: String) = eval(
        "window.__answer = ${org.json.JSONObject.quote(answer)};" +
            " var x = new XMLHttpRequest(); x.open('POST', '/api/graphql/'); x.setRequestHeader('X-FB-LSD', 'lsd1');" +
            " x.send('fb_dtsg=d1&fb_api_req_friendly_name=StoriesCreateMusicSelectorMainPageQuery&variables=' +" +
            " encodeURIComponent(JSON.stringify({ params: { first: 20, search_text: ${org.json.JSONObject.quote(search)} } })) + '&doc_id=5'); 1"
    )

    @Test
    fun theSongsInFacebooksAnswer_goToTheApp_byTheSearchTheyAnswer() {
        open()
        answer("", ANSWER)
        assertTrue({ "no songs reported: ${eval("JSON.stringify(window.__music)")}" }, waitFor("window.__music.length === 1"))
        assertEquals(
            "\"music story '' 2: 1 Sunshine on My Shoulders/John Denver https://scontent.x.fbcdn.net/c1.jpg 313440, 2 Sunflower/Post Malone, Swae Lee https://scontent.x.fbcdn.net/c2.jpg 158040\"",
            eval("(function (m) { return m.call + ' ' + m.target + ' \\'' + m.query + '\\' ' + m.songs.length + ': ' + m.songs.map(function (s) {" +
                " return s.id + ' ' + s.title + '/' + s.artist + ' ' + s.cover + ' ' + s.durationMs; }).join(', '); })(window.__music[0])")
        )
        answer("sun", ANSWER)
        assertTrue(waitFor("window.__music.length === 2 && window.__music[1].query === 'sun'"))
    }

    @Test
    fun anAnswerOutsideTheCreator_isLeftAlone() {
        open()
        eval("history.pushState({}, '', '/stories/'); 1")
        answer("", ANSWER)
        Thread.sleep(800)
        assertEquals("0", eval("window.__music.length"))
    }

    // opened() only looks: the app asks it every 0.1 s after open()'s click, which a second click could undo.
    @Test
    fun open_pressesAddMusic_onlyOnceTheEditorShowsTheStory_andOpenedOnlyLooks() {
        open(CREATOR.replace("<img", "<span"))
        assertEquals("\"notReady\"", eval("window.__astryxStoryMusic.open()"))
        open()
        assertEquals("the panel opened without open()", "false", eval("window.__astryxStoryMusic.opened() || window.__astryxStoryMusic.opened()"))
        assertEquals("\"opening\"", eval("window.__astryxStoryMusic.open()"))
        assertTrue(waitFor("window.__astryxStoryMusic.opened()"))
        assertEquals("\"open\"", eval("window.__astryxStoryMusic.open()"))
    }

    @Test
    fun search_typesIntoFacebooksBox_andPressesEnter() {
        open()
        eval("window.__astryxStoryMusic.open(); 1")
        assertTrue(waitFor("window.__astryxStoryMusic.state().panel"))
        assertEquals("\"searching\"", eval("window.__astryxStoryMusic.search('sunshine')"))
        assertEquals("the box didn't search what was typed", "\"sunshine\"", eval("window.__searched"))
    }

    @Test
    fun aSong_isPlayedAndChosen_throughItsRowInThePanel() {
        open()
        answer("", ANSWER)
        assertTrue(waitFor("window.__music.length === 1"))
        eval("window.__astryxStoryMusic.open(); 1")
        assertTrue(waitFor("window.__astryxStoryMusic.state().rows === 2"))
        assertEquals("a song previewing before any played", "\"\"", eval("window.__astryxStoryMusic.playback().id"))
        assertEquals("\"ok\"", eval("window.__astryxStoryMusic.play('2')"))
        assertEquals("\"Sunflower\"", eval("window.__played"))
        // Its row's button turned Pause: the song shown as the one previewing, where its Audio plays.
        assertEquals("\"2 12000 false\"",
            eval("(function (p) { return p.id + ' ' + p.ms + ' ' + p.paused; })(window.__astryxStoryMusic.playback())"))
        assertEquals("\"noRow\"", eval("window.__astryxStoryMusic.choose('9')"))
        assertEquals("\"ok\"", eval("window.__astryxStoryMusic.choose('1')"))
        assertTrue("no clip bar once chosen", waitFor("window.__astryxStoryMusic.state().chosen"))
    }

    @Test
    fun theChosenSong_hasItsStripItsReplayAndItsDone() {
        open()
        answer("", ANSWER)
        assertTrue(waitFor("window.__music.length === 1"))
        eval("window.__astryxStoryMusic.open(); 1")
        assertTrue(waitFor("window.__astryxStoryMusic.state().rows === 2"))
        eval("window.__astryxStoryMusic.choose('1'); 1")
        assertTrue(waitFor("window.__astryxStoryMusic.state().chosen"))
        // The strip: where it is, how far it scrolls (its content less its own width), and its content's width.
        assertEquals("\"200 3000 120 3200\"", eval("(function (s) { return Math.round(s.width) + ' ' + Math.round(s.range) + ' ' + Math.round(s.scroll) + ' ' + s.total; })" +
            "(window.__astryxStoryMusic.strip())"))
        // Replay: the bar's Pause, then (once shown) its Play. The preview then playing at 40 s (an
        // <audio> without a source can't play: its state stubbed).
        eval("(function (a) { Object.defineProperty(a, 'paused', { get: function () { return false; } });" +
            " Object.defineProperty(a, 'currentTime', { get: function () { return 40; } }); })(document.querySelector('audio'));" +
            " window.__astryxStoryMusic.replay(); 1")
        assertTrue("Play wasn't pressed after Pause", waitFor("window.__replayed === 'pause,play'"))
        assertEquals("what plays", "\"40000 false\"",
            eval("(function (p) { return p.id + p.ms + ' ' + p.paused; })(window.__astryxStoryMusic.playback())"))
        // Pause / Play: the bar's button (Play by now).
        eval("window.__replayed = []; 1")
        assertEquals("\"ok\"", eval("window.__astryxStoryMusic.toggle()"))
        assertEquals("the bar's Play wasn't pressed", "\"play\"", eval("window.__replayed"))
        assertEquals("\"ok\"", eval("window.__astryxStoryMusic.done()"))
        assertEquals("the card's Done and the bar's weren't both pressed", "\"card,bar\"", eval("window.__done.join()"))
    }

    @Test
    fun hasRow_isWhetherThePanelShowsTheSong_andAnEmptySearch_showsForYouAgain() {
        open()
        answer("", ANSWER)
        assertTrue(waitFor("window.__music.length === 1"))
        eval("window.__astryxStoryMusic.open(); 1")
        assertTrue(waitFor("window.__astryxStoryMusic.state().rows === 2"))
        assertEquals("true", eval("window.__astryxStoryMusic.hasRow('2')"))
        assertEquals("false", eval("window.__astryxStoryMusic.hasRow('9')"))
        eval("document.getElementById('box').value = 'sun'; 1")
        assertEquals("\"searching\"", eval("window.__astryxStoryMusic.search('')"))
        assertEquals("the box wasn't emptied and searched", "\"\"", eval("window.__searched"))
    }

    // The caption: the Alternative text tool opened, Facebook's answer read, its panel closed by its
    // Done (the generated alt text left chosen); asked once the tool is usable, never with the music
    // panel open (the tool does nothing then).
    @Test
    fun caption_opensTheAltTextPanel_readsFacebooksCaption_andClosesIt() {
        open(CREATOR.replace("aria-disabled='false'", "aria-disabled='true'"))
        assertEquals("\"notReady\"", eval("window.__astryxStoryMusic.caption().state"))
        assertEquals("\"noRequest\"", eval("window.__astryxStoryMusic.captionAgain()"))
        open()
        eval("window.__answer = ${org.json.JSONObject.quote(CAPTION)}; 1")
        assertEquals("\"asking\"", eval("window.__astryxStoryMusic.caption().state"))
        assertTrue({ "no caption: ${eval("JSON.stringify(window.__astryxStoryMusic.caption())")}" },
            waitFor("window.__astryxStoryMusic.caption().caption === 'May be an image of 2 people, beach and ocean'"))
        assertEquals("the panel wasn't closed by its Done", "1", eval("window.__altDone"))
        assertEquals("false", eval("!!document.querySelector('input[name=CUSTOM]')"))
        // Asked again: Facebook's own request sent again, as it was, without the panel.
        val sent = eval("window.__sent.length").toInt()
        eval("window.__answer = window.__answer.replace('2 people, beach and ocean', 'dog'); 1")
        assertEquals("\"asking\"", eval("window.__astryxStoryMusic.captionAgain()"))
        assertTrue(waitFor("window.__astryxStoryMusic.caption().caption === 'May be an image of dog'"))
        assertEquals("true", eval("window.__sent.length === $sent + 1 && window.__sent[$sent].body === window.__sent[$sent - 1].body"))
        assertEquals("1", eval("window.__altDone"))
        // No answer yet: its panel closed for the music tool, the request kept to ask again.
        open()
        eval("window.__answer = ''; 1")
        val closed = eval("window.__altDone || 0").toInt()
        assertEquals("\"asking\"", eval("window.__astryxStoryMusic.caption().state"))
        assertEquals("\"ok\"", eval("window.__astryxStoryMusic.closeCaption()"))
        assertEquals("the panel wasn't closed", "${closed + 1}", eval("window.__altDone"))
        assertEquals("\"asking\"", eval("window.__astryxStoryMusic.captionAgain()"))
        // With the music panel open.
        open()
        eval("window.__astryxStoryMusic.open(); 1")
        assertTrue(waitFor("window.__astryxStoryMusic.state().panel"))
        assertEquals("\"busy\"", eval("window.__astryxStoryMusic.caption().state"))
    }

    // A tag's or a search's songs: the panel's own request sent again (its address, headers and
    // fields) with the tag as its constraint or the search's text; the answer reported as the tag's
    // or the text's list, even empty.
    @Test
    fun askTagAndAskSearch_sendThePanelsRequestAgain_withTheTagOrTheText() {
        open()
        assertEquals("\"noTemplate\"", eval("window.__astryxStoryMusic.askTag('42')"))
        answer("", ANSWER)
        assertTrue(waitFor("window.__music.length === 1"))
        assertEquals("\"asking\"", eval("window.__astryxStoryMusic.askTag('42')"))
        assertTrue(waitFor("window.__music.length === 2"))
        assertEquals("\"#42 2\"", eval("window.__music[1].query + ' ' + window.__music[1].songs.length"))
        assertEquals("POST /api/graphql/ X-FB-LSD: lsd1", sent("r.method + ' ' + r.url + ' ' + r.headers.join()"))
        assertEquals("d1 5 StoriesCreateMusicSelectorMainPageQuery", sent("f.fb_dtsg + ' ' + f.doc_id + ' ' + f.fb_api_req_friendly_name"))
        assertEquals("42 TAG 20 FB_CAMERA", sent("v.params.constraint.id + ' ' + v.params.constraint.type + ' ' + v.params.first + ' ' + v.product"))
        // A tag Facebook gives nothing for.
        eval("window.__answer = '{}'; window.__astryxStoryMusic.askTag('43'); 1")
        assertTrue(waitFor("window.__music.length === 3 && window.__music[2].query === '#43' && window.__music[2].songs.length === 0"))
        // The panel's own lists aren't touched by the tags'.
        assertEquals("2", eval("window.__astryxStoryMusic.songs('').length"))
        // A search, asked for the same way (nothing typed in the panel), reported as its text's list,
        // even when it finds nothing.
        eval("window.__answer = ${org.json.JSONObject.quote(ANSWER)}; 1")
        assertEquals("\"asking\"", eval("window.__astryxStoryMusic.askSearch('flowers')"))
        assertTrue(waitFor("window.__music.length === 4 && window.__music[3].query === 'flowers' && window.__music[3].songs.length === 2"))
        assertEquals("flowers 20 FB_CAMERA undefined", sent("v.params.search_text + ' ' + v.params.first + ' ' + v.product + ' ' + v.params.constraint"))
        eval("window.__answer = '{}'; window.__astryxStoryMusic.askSearch('zzz'); 1")
        assertTrue(waitFor("window.__music.length === 5 && window.__music[4].query === 'zzz' && window.__music[4].songs.length === 0"))
    }

    // A tag's songs shown in the panel: the search emptied and left (Browse is a tab out of search
    // mode), Browse opened, its next category's request given the tag (its songs reported as the
    // tag's); a search first goes back to the panel's first page.
    @Test
    fun showTag_opensBrowsesNextCategory_withTheTag_andASearchGoesBackFirst() {
        open()
        eval("window.__astryxStoryMusic.open(); 1")
        assertTrue(waitFor("window.__astryxStoryMusic.state().panel"))
        eval("window.__answer = ${org.json.JSONObject.quote(ANSWER)}; 1")
        eval("window.__astryxStoryMusic.search('love'); 1")
        assertTrue(waitFor("window.__searched === 'love'"))
        assertEquals("\"asking\"", eval("window.__astryxStoryMusic.showTag('42')"))
        assertTrue({ "no tag songs: ${eval("JSON.stringify(window.__music)")}" }, waitFor("window.__music.some(function (m) { return m.query === '#42'; })"))
        assertEquals("42 TAG", sent("v.params.constraint.id + ' ' + v.params.constraint.type"))
        // The rows are the shown page's: the tag's.
        assertTrue(waitFor("window.__astryxStoryMusic.hasRow('1')"))
        assertEquals("\"asking\"", eval("window.__astryxStoryMusic.showTag('43')"))
        assertTrue(waitFor("window.__music.some(function (m) { return m.query === '#43'; })"))
        assertEquals("the second tag didn't take the next category", "\"0,1\"", eval("window.__categories.join()"))
        assertEquals("\"noCategory\"", eval("window.__astryxStoryMusic.showTag('44')"))
        eval("window.__astryxStoryMusic.search('sun'); 1")
        assertTrue(waitFor("window.__searched === 'sun'"))
        assertEquals("a page was left over the search box", "1", eval("document.getElementById('popup').children.length"))
    }

    companion object {
        // XMLHttpRequest answering every request with window.__answer, a moment later; what was sent
        // (method, address, headers, body) kept in window.__sent.
        private const val FAKE_XHR = "window.__sent = [];" +
            " XMLHttpRequest.prototype.open = function (m, u) { this.__r = { method: m, url: u, headers: [] }; };" +
            " XMLHttpRequest.prototype.setRequestHeader = function (k, v) { this.__r.headers.push(k + ': ' + v); };" +
            " XMLHttpRequest.prototype.send = function (b) { var x = this; x.__r.body = String(b); window.__sent.push(x.__r);" +
            " Object.defineProperty(x, 'responseText', { get: function () { return window.__answer; } });" +
            " setTimeout(function () { x.dispatchEvent(new Event('load')); }, 10); }; 1"

        // Facebook's answer to the Alternative text panel: the photo's caption.
        private const val CAPTION = "{\"data\":{\"photo\":{\"automatic_accessibility_caption\":\"May be an image of 2 people, beach and ocean\"," +
            "\"accessibility_details\":{\"alt_text_pending\":false},\"id\":\"1\"}}}"

        // Facebook's answer: its songs as AudioAssets inside the music picker's connection.
        private const val ANSWER = "{\"data\":{\"xfb_music_picker_connection_container\":{\"items\":{\"edges\":[" +
            "{\"node\":{\"item\":{\"__typename\":\"AudioAsset\",\"id\":\"1\",\"title\":{\"text\":\"Sunshine on My Shoulders\"}," +
            "\"display_artist\":{\"text\":\"John Denver\"},\"cover_artwork\":{\"uri\":\"https://scontent.x.fbcdn.net/c1.jpg\"},\"duration_in_ms\":313440}}}," +
            "{\"node\":{\"item\":{\"__typename\":\"AudioAsset\",\"id\":\"2\",\"title\":{\"text\":\"Sunflower\"}," +
            "\"display_artist\":{\"text\":\"Post Malone, Swae Lee\"},\"cover_artwork\":{\"uri\":\"https://scontent.x.fbcdn.net/c2.jpg\"},\"duration_in_ms\":158040}}}" +
            "]}}}}\nfor (;;);{\"extensions\":{}}"

        // The creator: the story, the tools (Add music opens the panel); the panel's search box
        // (Enter records what it searches) and its rows (Play records, a row's tap shows the card
        // and the clip bar); the card's lyrics styles and Done; the bar's Pause / Play, strip and Done.
        const val CREATOR =
            "<div data-astryx-story='main'><img width='100' height='100'></div>" +
                "<div role='button' data-astryx-story='tool'>Add text</div>" +
                "<div role='button' data-astryx-story='tool' id='music-tool'>Add music</div>" +
                "<div role='button' data-astryx-story='tool' id='alt-tool' aria-disabled='false'>Alternative text</div><div id='alt'></div>" +
                "<div id='popup'></div><div id='card'></div><audio></audio>" +
                "<script>window.__done = []; window.__replayed = [];" +
                // The Alternative text tool: its panel (generated or custom alt text, a box, Done), which
                // asks for the photo's caption; Done closes it. Nothing while the music panel is open.
                "document.getElementById('alt-tool').addEventListener('click', function () {" +
                "  if (document.querySelector('[data-astryx-story-popup]')) return;" +
                "  var p = document.getElementById('alt');" +
                "  p.innerHTML = \"<div><input type='radio' name='GENERATED' checked><input type='radio' name='CUSTOM'><textarea></textarea>\" +" +
                "    \"<div role='button' id='alt-done'>Done</div></div>\";" +
                "  document.getElementById('alt-done').addEventListener('click', function () { window.__altDone = (window.__altDone || 0) + 1; p.innerHTML = ''; });" +
                "  var x = new XMLHttpRequest(); x.open('POST', '/api/graphql/');" +
                "  x.send('fb_api_req_friendly_name=CometPhotoEditorAltTextAutoGeneratedTextContainerQuery&variables=%7B%7D'); });" +
                "document.getElementById('music-tool').addEventListener('click', function () {" +
                "  var p = document.getElementById('popup'); p.setAttribute('data-astryx-story-popup', '');" +
                "  p.innerHTML = \"<div><input aria-label='Search music' id='box'><div id='tabs'><div role='tab'>Saved</div><div role='tab' id='browse'>Browse</div></div>\" +" +
                "    \"<div id='mode' aria-hidden='true'><div role='button' aria-label='Back' id='leave'>&lt;</div></div>\" +" +
                "    \"<div role='button' id='r1' style='height:48px'><div>Sunshine on My Shoulders</div><div>John Denver</div><div role='button' aria-label='Play'>&gt;</div></div>\" +" +
                "    \"<div role='button' id='r2' style='height:48px'><div>Sunflower</div><div>Post Malone, Swae Lee</div><div role='button' aria-label='Play'>&gt;</div></div></div>\";" +
                // Browse: a page of categories, each asking for its tag's songs (a page of their rows).
                "  document.getElementById('browse').addEventListener('click', function () {" +
                "    var page = __push(\"<div role='button' style='height:44px'>Christmas</div><div role='button' style='height:44px'>Birthday</div>\");" +
                "    [].forEach.call(page.querySelectorAll('[style]'), function (c, i) { c.addEventListener('click', function () {" +
                "      window.__categories = (window.__categories || []).concat(i); var x = new XMLHttpRequest(); x.open('POST', '/api/graphql/');" +
                "      x.send('fb_api_req_friendly_name=StoriesCreateMusicSelectorMainPageQuery&variables=' +" +
                "        encodeURIComponent(JSON.stringify({ params: { constraint: { id: 'c' + i, type: 'TAG' }, first: 20 }, product: 'FB_CAMERA' })));" +
                "      __push(\"<div role='button' style='height:48px'><div>Sunshine on My Shoulders</div><div>John Denver</div><div role='button' aria-label='Play'>&gt;</div></div>\"); }); }); });" +
                "  document.getElementById('box').addEventListener('keydown', function (e) { if (e.key === 'Enter') window.__searched = e.target.value; });" +
                // Search mode while the box is in use: a Back in place of the tabs, which leaves it.
                "  document.getElementById('box').addEventListener('focus', function () { __mode(true); });" +
                "  document.getElementById('leave').addEventListener('click', function () { __mode(false); });" +
                "  ['r1', 'r2'].forEach(function (id) { var row = document.getElementById(id);" +
                "    row.querySelector('[aria-label=Play]').addEventListener('click', function (e) { e.stopPropagation(); window.__played = row.innerText.split('\\n')[0];" +
                "      this.setAttribute('aria-label', 'Pause');" +
                // The preview: an Audio outside the page, playing at 12 s (no source: its state stubbed).
                "      var a = new Audio(); Object.defineProperty(a, 'paused', { get: function () { return false; } });" +
                "      Object.defineProperty(a, 'currentTime', { get: function () { return 12; } }); a.play().catch(function () {}); });" +
                "    row.addEventListener('click', __choose); }); });" +
                // A page pushed over the panel's others (hidden), with a Back that takes it off.
                "function __mode(on) { document.getElementById('tabs').setAttribute('aria-hidden', String(on)); document.getElementById('mode').setAttribute('aria-hidden', String(!on)); }" +
                "function __push(html) { var p = document.getElementById('popup');" +
                "  [].forEach.call(p.children, function (c) { c.setAttribute('aria-hidden', 'true'); });" +
                "  var page = document.createElement('div'); page.innerHTML = \"<div role='button' aria-label='Back'>&lt;</div>\" + html; p.appendChild(page);" +
                "  page.firstChild.addEventListener('click', function () { page.remove(); var last = p.lastElementChild; if (last) last.removeAttribute('aria-hidden'); });" +
                "  return page; }" +
                "function __choose() { document.getElementById('popup').innerHTML = '';" +
                "  var c = document.getElementById('card');" +
                "  c.innerHTML = \"<div><div role='button' aria-label='Large lyrics style'></div><div role='button' aria-label='Light Lyrics style'></div>\" +" +
                "    \"<div role='button' aria-label='Dark lyrics style'></div><div role='button' aria-label='Floating lyrics style'></div>\" +" +
                "    \"<div role='button' id='card-done'>Done</div></div>\" +" +
                "    \"<div id='bar' style='position:fixed;top:600px;left:50px;display:flex'>\" +" +
                "    \"<div role='button' aria-label='Pause' id='pause'>||</div>\" +" +
                "    \"<div id='strip' style='width:200px;height:40px;overflow-x:scroll;white-space:nowrap'></div>\" +" +
                "    \"<div role='button' aria-label='Done' id='bar-done'>v</div></div>\";" +
                "  var strip = document.getElementById('strip');" +
                "  for (var i = 0; i < 100; i++) { var bar = document.createElement('span'); bar.style.cssText = 'display:inline-block;width:32px;height:30px'; strip.appendChild(bar); }" +
                "  strip.scrollLeft = 120;" +
                "  c.querySelectorAll('[aria-label\$=\"yrics style\"]').forEach(function (b) { b.addEventListener('click', function () { window.__style = b.getAttribute('aria-label'); }); });" +
                "  document.getElementById('card-done').addEventListener('click', function () { window.__done.push('card'); });" +
                "  document.getElementById('bar-done').addEventListener('click', function () { window.__done.push('bar'); });" +
                "  document.getElementById('pause').addEventListener('click', function () { if (this.getAttribute('aria-label') !== 'Pause') return;" +
                "    window.__replayed.push('pause'); var b = this;" +
                "    setTimeout(function () { b.setAttribute('aria-label', 'Play'); b.onclick = function () { window.__replayed.push('play'); window.__replayed = window.__replayed.join(); }; }, 150); }); }" +
                "</script>"
    }
}
