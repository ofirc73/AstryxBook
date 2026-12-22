package com.astryx.book.utils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.math.abs

/**
 * StoryMusic.setStart: the chosen song's clip start, set by finger drags on Facebook's clip strip
 * (the only input that moves it), then Facebook's preview played again from it; and StoryMusic.apply,
 * a photo's song put into its story's editor (found, chosen, its start, Done); and the songs for the
 * photo (its caption, its tags' songs). Against a simulated strip as measured on the emulator
 * (2026-11-18): the whole song (its scroll over its content's width is the start's share of the
 * song), a finger drag moves it by its own length, one shorter than a finger's slop not at all.
 */
@RunWith(RobolectricTestRunner::class)
class StoryMusicTest {

    // The strip: [range] px of scroll, at [scroll], WIDTH px wide; its clip starts at the scroll's
    // share of its content (range + WIDTH) of SONG_MS.
    private class Strip(val range: Double?, var scroll: Double, var ignored: Int = 0) {
        var drags = 0
        var replays = 0
        var longest = 0.0
    }

    // Facebook's music panel: the song ids in its For you list, those a search finds (by its text),
    // the search it shows ([showing]; "": For you), and what was searched for, chosen and kept (Done).
    // Its editor's caption of the photo (after [captionAsks] asks; [later] once asked for again), and
    // each tag's songs ([late]: tags it doesn't answer, the test giving their songs).
    private class Panel(
        val forYou: List<String> = emptyList(),
        val found: Map<String, List<String>> = emptyMap(),
        var showing: String = "",
        var caption: String? = null,
        val later: String? = null,
        val captionAsks: Int = 1,
        val tagged: Map<String, List<String>> = emptyMap(),
        val late: Set<String> = emptySet(),
        // How long after the music tool's click the panel shows (0: it shows at once).
        val opensInMs: Long = 0,
    ) {
        var clickedAt = 0L
        val searched = mutableListOf<String>()
        var chosen: String? = null
        var done = 0
        var asks = 0
        var captionClosed = 0
        fun songs(query: String): List<String> = when {
            query.isEmpty() -> forYou
            query.startsWith("#") -> tagged[query.drop(1)].orEmpty()
            query in searched -> found[query].orEmpty()
            else -> emptyList()
        }
    }

    // The page reporting [ids] as the songs for [query].
    private fun reported(query: String, ids: List<String>): String {
        StoryMusic.onSongs(query, JSONArray(ids.map { JSONObject(mapOf("id" to it, "title" to "Song $it")) }))
        return "\"asking\""
    }

    // The first quoted argument of a page call in [script].
    private fun argument(script: String) = Regex("""\("([^"]*)"""").find(script)?.groupValues?.get(1).orEmpty()

    // The creator's page answering StoryMusic's commands for [strip] (and [panel]) until the job's cancelled.
    private fun CoroutineScope.page(strip: Strip, panel: Panel = Panel()): Job = launch {
        StoryMusic.runCommands { command ->
            when (command) {
                is MusicCommand.Eval -> command.answer.complete(
                    when {
                        ".open(" in command.script -> when {
                            panel.opensInMs == 0L -> "\"open\""
                            panel.clickedAt == 0L -> { panel.clickedAt = System.currentTimeMillis(); "\"opening\"" }
                            System.currentTimeMillis() - panel.clickedAt >= panel.opensInMs -> "\"open\""
                            else -> "\"opening\""
                        }
                        ".opened(" in command.script -> (panel.clickedAt > 0 && System.currentTimeMillis() - panel.clickedAt >= panel.opensInMs).toString()
                        ".songs(" in command.script -> panel.songs(argument(command.script)).joinToString(",", "[", "]") { "{\"id\":\"$it\"}" }
                        ".search(" in command.script -> argument(command.script).let { panel.searched += it; panel.showing = it; "\"searching\"" }
                        ".showTag(" in command.script -> { panel.showing = "#" + argument(command.script); "\"asking\"" }
                        ".hasRow(" in command.script -> (argument(command.script) in panel.songs(panel.showing)).toString()
                        ".caption(" in command.script -> if (panel.caption != null && ++panel.asks >= panel.captionAsks)
                            JSONObject(mapOf("state" to "done", "caption" to panel.caption)).toString() else "{\"state\":\"asking\"}"
                        ".closeCaption(" in command.script -> { panel.captionClosed++; "\"ok\"" }
                        ".captionAgain(" in command.script -> { panel.caption = panel.later ?: panel.caption; panel.asks = 0; "\"asking\"" }
                        // A tag's or a search's songs come as the page reports them (askSearch types nothing).
                        ".askTag(" in command.script -> argument(command.script).let {
                            if (it in panel.late) "\"asking\"" else reported("#$it", panel.tagged[it].orEmpty())
                        }
                        ".askSearch(" in command.script -> argument(command.script).let { reported(it, panel.found[it].orEmpty()) }
                        ".choose(" in command.script -> { panel.chosen = argument(command.script); "\"ok\"" }
                        ".done(" in command.script -> { panel.done++; "\"ok\"" }
                        ".strip(" in command.script -> strip.range?.let {
                            JSONObject(mapOf("left" to 60.0, "top" to 690.0, "width" to WIDTH, "height" to 47.0,
                                "scroll" to strip.scroll, "range" to it, "total" to it + WIDTH, "viewport" to 411.0)).toString()
                        } ?: "null"
                        ".replay(" in command.script -> { strip.replays++; "\"ok\"" }
                        else -> "null"
                    }
                )
                is MusicCommand.Drag -> {
                    val moved = command.fromX - command.toX
                    strip.longest = maxOf(strip.longest, abs(moved))
                    if (strip.ignored > 0) strip.ignored--
                    else if (abs(moved) >= SLOP_PX) strip.scroll = (strip.scroll + moved).coerceIn(0.0, strip.range ?: 0.0)
                    strip.drags++
                    command.answer.complete(Unit)
                }
            }
        }
    }

    // The page never answers the first call: the next one, asked for once that's given up on, is answered.
    @Test
    fun aCallThePageNeverAnswers_doesntHoldUpTheNext() = runBlocking {
        val ran = mutableListOf<String>()
        val page = launch {
            StoryMusic.runCommands { command ->
                command as MusicCommand.Eval
                ran += command.script
                if (command.script != "lost") command.answer.complete("\"${command.script}\"")
            }
        }
        assertNull("the lost call was answered", StoryMusic.eval("lost"))
        assertEquals("\"next\"", StoryMusic.eval("next"))
        page.cancel()
        assertEquals(listOf("lost", "next"), ran)
    }

    // A call given up on before the page came to it (the picker closed, or its time was up) isn't made late.
    @Test
    fun aCallNoLongerWaitedFor_isNotMadeLate() = runBlocking {
        assertNull(withTimeoutOrNull(100) { StoryMusic.eval("choose an earlier song") })
        val ran = mutableListOf<String>()
        val page = launch {
            StoryMusic.runCommands { command ->
                command as MusicCommand.Eval
                ran += command.script
                command.answer.complete("1")
            }
        }
        assertEquals("1", StoryMusic.eval("now"))
        page.cancel()
        assertEquals(listOf("now"), ran)
    }

    @Test
    fun aLaterStart_isDraggedToTheLeft_untilThere_thenPlayedFromThere() = runBlocking {
        val strip = Strip(3821.0, 0.0)
        val page = page(strip)
        val start = StoryMusic.setStart(195_000, SONG_MS.toLong())
        page.cancel()
        assertEquals("the strip isn't where the start goes", 195_000 / SONG_MS * (3821 + WIDTH), strip.scroll, 12.0)
        assertTrue("a drag was longer than the page: ${strip.longest}", strip.longest <= 411)
        assertEquals("the preview wasn't played again once there", 1, strip.replays)
        assertEquals(195_000.0, start!!.toDouble(), SONG_MS * 0.01)
    }

    @Test
    fun anEarlierStart_isDraggedToTheRight() = runBlocking {
        val strip = Strip(3821.0, 3000.0)
        val page = page(strip)
        StoryMusic.setStart(27_000, SONG_MS.toLong())
        page.cancel()
        assertEquals(0.1 * (3821 + WIDTH), strip.scroll, 12.0)
    }

    @Test
    fun aStartPastTheLastClip_goesToTheStripsEnd() = runBlocking {
        val strip = Strip(3821.0, 0.0)
        val page = page(strip)
        StoryMusic.setStart(SONG_MS.toLong(), SONG_MS.toLong())
        page.cancel()
        assertEquals(3821.0, strip.scroll, 12.0)
    }

    @Test
    fun aChosenSongsStart_isReadFromTheStrip() = runBlocking {
        val strip = Strip(3821.0, 2028.5)
        val page = page(strip)
        assertEquals(135_000L, StoryMusic.start(SONG_MS.toLong()))
        page.cancel()
        assertEquals("the strip was moved to be read", 2028.5, strip.scroll, 0.0)
    }

    // A story of several photos: each photo's song put into its story's editor as its turn comes.
    @Test
    fun aSongInForYou_isChosenThere_atItsStart_andKept() = runBlocking {
        val strip = Strip(3821.0, 0.0)
        val panel = Panel(forYou = listOf("1", "7"))
        val page = page(strip, panel)
        val applied = StoryMusic.apply(SongStart(SONG, 135_000))
        page.cancel()
        assertTrue(applied)
        assertEquals("searched though the song was in For you", emptyList<String>(), panel.searched)
        assertEquals("7", panel.chosen)
        assertEquals("the clip wasn't moved to the start chosen", 135_000 / SONG_MS * (3821 + WIDTH), strip.scroll, 12.0)
        assertEquals("the song wasn't kept (Done)", 1, panel.done)
    }

    @Test
    fun aSongNotInForYou_isSearchedForByItsTitle() = runBlocking {
        val strip = Strip(3821.0, 0.0)
        val panel = Panel(forYou = listOf("1"), found = mapOf("Sunshine" to listOf("7")))
        val page = page(strip, panel)
        val applied = StoryMusic.apply(SongStart(SONG, 0))
        page.cancel()
        assertTrue(applied)
        assertEquals(listOf("Sunshine"), panel.searched)
        assertEquals("7", panel.chosen)
        assertEquals("the clip was moved though Facebook's start was the one chosen", 0, strip.drags)
    }

    // A For you song while the panel shows a search: its For you shown again, not a search by title.
    @Test
    fun aForYouSong_whileThePanelShowsASearch_isChosenFromForYouAgain() = runBlocking {
        val panel = Panel(forYou = listOf("7"), found = mapOf("love" to listOf("3")), showing = "love").apply { searched += "love" }
        val page = page(Strip(3821.0, 0.0), panel)
        val chosen = StoryMusic.choose(SONG)
        page.cancel()
        assertTrue(chosen)
        assertEquals(listOf("love", ""), panel.searched)
        assertEquals("7", panel.chosen)
    }

    // The photo's songs: its caption read (asked until Facebook gave it), its tags' songs (a beach's
    // first) most relevant first (b2, which summer found too, before b1), each once, under PHOTO.
    @Test
    fun aPhotosSongs_comeFromItsCaptionsTags_mostRelevantFirst() = runBlocking {
        StoryMusic.clear()
        val panel = Panel(
            caption = "May be an image of 2 people, beach and ocean", captionAsks = 3,
            tagged = mapOf(PhotoTags.BEACH.id to listOf("b1", "b2"), PhotoTags.SUMMER.id to listOf("s1", "b2"), PhotoTags.CHILL.id to listOf("c1")),
        )
        val page = page(Strip(3821.0, 0.0), panel)
        val caption = StoryMusic.caption()
        val songs = StoryMusic.photoSongs(caption!!)
        page.cancel()
        assertEquals("May be an image of 2 people, beach and ocean", caption)
        assertEquals(listOf("b2", "b1", "s1", "c1"), songs.map { it.id })
        assertEquals(songs, StoryMusic.songs(StoryMusic.PHOTO))
    }

    // The photo's songs: its searches' (well-known songs about what's in it, asked for without typing
    // in the panel) before its tags' (library songs of its mood); a search's song is chosen through
    // that search.
    @Test
    fun aPhotosSearchSongs_comeBeforeItsTagSongs_andAreChosenThroughTheirSearch() = runBlocking {
        StoryMusic.clear()
        val panel = Panel(caption = "May be an image of flowers", found = mapOf("flowers" to listOf("f1", "f2")),
            tagged = mapOf(PhotoTags.BRIGHT.id to listOf("b1", "f1"), PhotoTags.CAREFREE.id to listOf("c1")))
        val page = page(Strip(3821.0, 0.0), panel)
        val songs = StoryMusic.photoSongs(StoryMusic.caption()!!)
        assertEquals(listOf("f1", "f2", "b1", "c1"), songs.map { it.id })
        assertEquals("typed a search for the photo's songs", emptyList<String>(), panel.searched)
        val chosen = StoryMusic.choose(songs[1])
        page.cancel()
        assertTrue(chosen)
        assertEquals("f2", panel.chosen)
        assertEquals(listOf("flowers"), panel.searched)
    }

    // The photo's songs shown as they come, from when its searches' have: not after a tag Facebook
    // is slow to answer (the list stayed empty up to 15 s for its slowest, the phone 2026-12-11).
    @Test
    fun aPhotosSongs_showAsTheyCome_notAfterTheSlowestAnswer() = runBlocking {
        StoryMusic.clear()
        val panel = Panel(caption = "May be an image of flowers", found = mapOf("flowers" to listOf("f1")),
            tagged = mapOf(PhotoTags.BRIGHT.id to listOf("b1")), late = setOf(PhotoTags.CAREFREE.id, PhotoTags.PEACEFUL.id))
        val page = page(Strip(3821.0, 0.0), panel)
        val songs = async { StoryMusic.photoSongs(StoryMusic.caption()!!) }
        val early = withTimeoutOrNull(5_000) {
            while (StoryMusic.songs(StoryMusic.PHOTO)?.map { it.id } != listOf("f1", "b1")) delay(50)
        }
        assertTrue("the songs that came weren't shown: ${StoryMusic.songs(StoryMusic.PHOTO)}", early != null && !songs.isCompleted)
        reported("#${PhotoTags.CAREFREE.id}", listOf("c1"))
        reported("#${PhotoTags.PEACEFUL.id}", emptyList())
        assertEquals(listOf("f1", "b1", "c1"), songs.await().map { it.id })
        page.cancel()
    }

    // The holidays' searches asked for at once and shown nowhere; a photo that shows the holiday (its
    // candles) gets them first, one only shared in it (flowers) none.
    @Test
    fun theHolidaysSongs_goOnlyToAPhotoThatShowsTheHoliday() = runBlocking {
        StoryMusic.clear()
        val panel = Panel(found = mapOf("hanukkah" to listOf("h1", "h2"), "flowers" to listOf("f1"), "candlelight" to listOf("l1")))
        val page = page(Strip(3821.0, 0.0), panel)
        StoryMusic.askHolidays(setOf(Holiday.HANUKKAH))
        assertEquals(listOf("h1", "h2"), StoryMusic.songs("hanukkah")?.map { it.id })
        assertEquals(null, StoryMusic.songs(StoryMusic.PHOTO))
        val flowers = StoryMusic.photoSongs("May be an image of Lewisia", setOf(Holiday.HANUKKAH)).map { it.id }
        val candles = StoryMusic.photoSongs("May be an image of candle holder", setOf(Holiday.HANUKKAH)).map { it.id }
        page.cancel()
        assertEquals(listOf("f1"), flowers)
        assertEquals(listOf("h1", "h2", "l1"), candles)
    }

    // The music panel open as soon as it shows after the tool's click, not a second on (a fixed wait
    // was most of the open's time, the emulator 2026-12-11).
    @Test
    fun theMusicPanel_isOpenAsSoonAsItShows() = runBlocking {
        StoryMusic.clear()
        val page = page(Strip(3821.0, 0.0), Panel(opensInMs = 200))
        val started = System.currentTimeMillis()
        val open = StoryMusic.open()
        val took = System.currentTimeMillis() - started
        page.cancel()
        assertTrue(open)
        assertTrue("open took $took ms", took < 700)
    }

    // A song for the photo: its tag's list shown in the panel (Facebook's search doesn't find it).
    @Test
    fun aSongForThePhoto_isChosenFromItsTagsList_notSearchedFor() = runBlocking {
        StoryMusic.clear()
        val panel = Panel(forYou = listOf("1"), tagged = mapOf(PhotoTags.TRAVEL.id to listOf("t1", "7")))
        val page = page(Strip(3821.0, 0.0), panel)
        StoryMusic.answers(listOf("#${PhotoTags.TRAVEL.id}"))
        val chosen = StoryMusic.choose(SONG)
        page.cancel()
        assertTrue(chosen)
        assertEquals("7", panel.chosen)
        assertEquals("searched though the song's tag list showed it", emptyList<String>(), panel.searched)
    }

    // A story of several photos: the first photo's song, from a tag's list, put in on Share after the
    // second photo went into the editor (its own songs then): found through the tag's list again.
    @Test
    fun anEarlierPhotosTagSong_isPutInOnShare_throughItsTagsList() = runBlocking {
        StoryMusic.clear()
        val panel = Panel(tagged = mapOf(PhotoTags.TRAVEL.id to listOf("7")))
        val page = page(Strip(3821.0, 0.0), panel)
        StoryMusic.answers(listOf("#${PhotoTags.TRAVEL.id}"))
        StoryMusic.clearPhoto()
        val applied = StoryMusic.apply(SongStart(SONG, 0))
        page.cancel()
        assertTrue(applied)
        assertEquals("7", panel.chosen)
        assertEquals(emptyList<String>(), panel.searched)
    }

    // A caption Facebook hasn't written yet: asked for again until it has.
    @Test
    fun aCaptionNotWrittenYet_isAskedForAgain() = runBlocking {
        StoryMusic.clear()
        val panel = Panel(caption = "No photo description available.", later = "May be an image of dog and suitcase",
            tagged = mapOf(PhotoTags.TRAVEL.id to listOf("t1"), PhotoTags.FUN.id to listOf("f1")))
        val page = page(Strip(3821.0, 0.0), panel)
        val description = StoryMusic.description(StoryMusic.caption()!!) { true }
        assertEquals("May be an image of dog and suitcase", description)
        StoryMusic.photoSongs(description!!)
        page.cancel()
        assertEquals(listOf("t1", "f1"), StoryMusic.songs(StoryMusic.PHOTO)?.map { it.id })
    }

    // Facebook doesn't answer the first ask: given up on in time for the songs (its panel closed, for
    // the music tool), and the description still comes once asked for again.
    @Test
    fun aCaptionThatDoesntCome_doesntHoldTheSongs_andIsAskedForAgain() = runBlocking {
        StoryMusic.clear()
        val panel = Panel(later = "May be an image of dog and suitcase")
        val page = page(Strip(3821.0, 0.0), panel)
        val started = System.currentTimeMillis()
        val caption = StoryMusic.caption()
        val took = System.currentTimeMillis() - started
        val closed = panel.captionClosed
        val description = StoryMusic.description(caption.orEmpty()) { true }
        page.cancel()
        assertEquals(null, caption)
        assertTrue("the songs waited $took ms for the caption", took < 4_000)
        assertEquals("the caption's panel wasn't closed", 1, closed)
        assertEquals("May be an image of dog and suitcase", description)
    }

    // A description no longer wanted (the photo left the editor): not asked for again.
    @Test
    fun aDescriptionNoLongerWanted_isNotAskedForAgain() = runBlocking {
        StoryMusic.clear()
        val panel = Panel(caption = "No photo description available.", later = "May be an image of dog and suitcase")
        val page = page(Strip(3821.0, 0.0), panel)
        val description = StoryMusic.description(StoryMusic.caption()!!) { false }
        page.cancel()
        assertEquals(null, description)
        assertEquals("No photo description available.", panel.caption)
    }

    // A caption naming nothing a tag is for (a drawing): no songs for the photo, nothing asked.
    @Test
    fun aCaptionNamingNoScene_givesNoSongs() = runBlocking {
        StoryMusic.clear()
        val page = page(Strip(3821.0, 0.0), Panel(caption = "May be an illustration"))
        val songs = StoryMusic.photoSongs(StoryMusic.caption()!!)
        page.cancel()
        assertEquals(emptyList<Song>(), songs)
    }

    // A strip that ignores its first drag (Facebook's, right after the song was chosen): dragged again.
    @Test
    fun aFirstDragTheStripIgnores_isMadeAgain() = runBlocking {
        val strip = Strip(3821.0, 0.0, ignored = 1)
        val page = page(strip)
        StoryMusic.setStart(135_000, SONG_MS.toLong())
        page.cancel()
        assertEquals(135_000 / SONG_MS * (3821 + WIDTH), strip.scroll, 12.0)
    }

    @Test
    fun withoutAStrip_thereIsNoStart() = runBlocking {
        val strip = Strip(null, 0.0)
        val page = page(strip)
        assertNull(StoryMusic.setStart(135_000, SONG_MS.toLong()))
        page.cancel()
        assertEquals(0, strip.drags)
    }

    private companion object {
        const val SONG_MS = 270_000.0
        const val SLOP_PX = 8.0
        const val WIDTH = 236.0
        val SONG = Song("7", "Sunshine", "Lesley Gore", "", SONG_MS.toLong())
    }
}
