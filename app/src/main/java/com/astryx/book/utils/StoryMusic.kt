package com.astryx.book.utils
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

/** A song Facebook's music panel offers (story_music.js reads it from the panel's own answers). */
data class Song(val id: String, val title: String, val artist: String, val cover: String, val durationMs: Long)

/** A photo's song for its story, and where its clip starts (ms), as chosen on the share screen. */
data class SongStart(val song: Song, val startMs: Long)

/**
 * What Facebook's music panel plays: the song whose preview plays in its list ([songId]; null for
 * none, as while a song is chosen), and where the page's audio is ([ms]; -1 without one).
 */
data class Playback(val songId: String?, val ms: Long, val paused: Boolean)

/** What the story creator's page in the Messages layer is asked to do for the music picker. */
sealed interface MusicCommand {
    /** Given once it's done; cancelled when the picker no longer waits for it ([StoryMusic.runCommands]). */
    val answer: CompletableDeferred<*>

    /**
     * Evaluates [script] there; its result (null without the creator) goes to [answer]. The page is
     * focused first ([focus]: Facebook's search box takes typed text only in a focused page), but
     * never for a read the picker repeats (it would take the focus from the picker's search box).
     */
    class Eval(val script: String, override val answer: CompletableDeferred<String?>, val focus: Boolean = true) : MusicCommand
    /** A real finger drag across the page, in CSS px of a viewport [viewport] px wide. */
    class Drag(val fromX: Double, val toX: Double, val y: Double, val viewport: Double, override val answer: CompletableDeferred<Unit>) : MusicCommand
}

/**
 * The native share screen's music picker, on the app's side: the songs Facebook's music panel gave
 * (story_music.js reports them, AstryxShare "music", by the search they answer), and the picker's
 * commands to the story creator in the Messages layer (MessagesLayer runs them on its page:
 * [commands]), which plays the previews and keeps the chosen song for the story. Process-wide, like
 * the share it belongs to.
 */
object StoryMusic {
    private val lists = mutableMapOf<String, List<Song>>()

    /**
     * The songs for each search ("": Facebook's For you list; [PHOTO]: the photo's, [photoSongs];
     * "#" and a tag's id: the tag's), as they came. Counts
     * in [version].
     */
    fun songs(query: String): List<Song>? = synchronized(lists) { lists[query] }
    var version by mutableIntStateOf(0)
        private set

    private val channel = Channel<MusicCommand>(Channel.UNLIMITED)

    /**
     * For MessagesLayer: runs the commands on the creator's page with [perform], which gives each
     * its answer, now or later. One page call at a time, and only for as long as the picker waits
     * for it ([asked]): a page that never answered one left every later call waiting for it, until
     * the creator was opened again. One the picker gave up on before its turn is left out: it would
     * choose an earlier song, or drag the page, late.
     */
    suspend fun runCommands(perform: (MusicCommand) -> Unit) = channel.receiveAsFlow().collect { command ->
        if (!command.answer.isActive) return@collect
        perform(command)
        if (command is MusicCommand.Eval) command.answer.join()
    }

    // The answer to the command [make] makes for it, or null without one within EVAL_MS: the command
    // is then given up on (runCommands), as when the picker closes meanwhile.
    private suspend fun <T> asked(make: (CompletableDeferred<T>) -> MusicCommand): T? {
        val answer = CompletableDeferred<T>()
        channel.send(make(answer))
        return try {
            withTimeoutOrNull(EVAL_MS) { answer.await() }
        } finally {
            answer.cancel()
        }
    }

    /** The songs story_music.js read from an answer to [query]. */
    fun onSongs(query: String, json: JSONArray) {
        val songs = (0 until json.length()).mapNotNull { json.optJSONObject(it)?.toSong() }
        synchronized(lists) { lists[query] = songs }
        version++
    }

    /** Forgets every song (a new share). */
    fun clear() {
        synchronized(lists) { lists.clear() }
        version++
    }

    /**
     * Forgets the songs for the photo (another photo goes into the editor). The tags' and searches' lists stay: a song for an earlier photo is found
     * through its tag's list again when Share puts it in.
     */
    fun clearPhoto() {
        synchronized(lists) { MADE.forEach(lists::remove) }
        version++
    }

    // [songs] put under the app's own list [key] (PHOTO), shown.
    private fun publish(key: String, songs: List<Song>): List<Song> {
        synchronized(lists) { lists[key] = songs }
        version++
        return songs
    }

    private fun JSONObject.toSong(): Song? {
        val id = optString("id").takeIf { it.isNotEmpty() } ?: return null
        return Song(id, optString("title"), optString("artist"), optString("cover"), optLong("durationMs"))
    }

    /** [script]'s result on the creator's page, or null when it isn't there to answer (EVAL_MS). */
    suspend fun eval(script: String, focus: Boolean = true): String? = asked { MusicCommand.Eval(script, it, focus) }

    // story_music.js's api called with [args]: its result as evaluateJavascript gives it (JSON).
    private suspend fun callJson(name: String, vararg args: Any, focus: Boolean = true): String? =
        eval("window.__astryxStoryMusic ? window.__astryxStoryMusic.$name(" +
            args.joinToString(",") { if (it is String) JSONObject.quote(it) else it.toString() } + ") : null", focus)

    // The same, a string result (null for anything else).
    private suspend fun call(name: String, vararg args: Any, focus: Boolean = true): String? =
        callJson(name, *args, focus = focus)?.let { runCatching { JSONArray("[$it]").opt(0) as? String }.getOrNull() }

    /** Opens Facebook's music panel once its editor shows the story: true when it's open. */
    suspend fun open(): Boolean {
        repeat(OPEN_TRIES) {
            when (call("open")) {
                "open" -> return true
                "opening" -> if (opened()) return true
                else -> delay(OPEN_RETRY_MS)
            }
        }
        return false
    }

    // Whether the panel shows within OPEN_RETRY_MS of the tool's click, looked at every
    // OPEN_POLL_MS: it shows in a moment, and a fixed wait of a second was most of the open's time
    // (the emulator, 2026-12-11).
    private suspend fun opened() = withTimeoutOrNull(OPEN_RETRY_MS) {
        while (callJson("opened", focus = false) != "true") delay(OPEN_POLL_MS)
        true
    } == true

    /**
     * [text] searched for in Facebook's panel, held until its rows show there (SEARCH_MS): a search
     * made before shows its songs in the picker at once, while the panel still goes back and searches,
     * and a play then searched again over it, the two searches' Backs and typing undoing each other
     * (the preview never played, the live check 2026-12-13 and 12-15). One at a time with [showRow].
     */
    suspend fun search(text: String) = rowLock.withLock { searchShown(text) }

    // [text] searched for, and its first song's row (once its songs are known) waited for.
    private suspend fun searchShown(text: String) = call("search", text).also {
        if (it == "searching") rowShown { songs(text)?.firstOrNull()?.id }
    }

    suspend fun play(song: Song) = if (showRow(song)) untilRow { call("play", song.id) } else "noRow"
    suspend fun choose(song: Song) = showRow(song) && untilRow { call("choose", song.id) } == "ok"

    /**
     * Brings [song]'s row into Facebook's panel, where its preview and choosing are: there already;
     * else a song for the photo through its tag's list (story_music.js showTag: Facebook's search
     * doesn't find the library songs a tag gives); its For you shown again (the song is one of its:
     * the panel shows a search), or the search that gave it (a search for the photo, or one before)
     * made again, or the song searched for by its title, then its title and artist. False when it
     * never showed.
     */
    private suspend fun showRow(song: Song): Boolean = rowLock.withLock {
        if (hasRow(song.id)) return true
        val tag = synchronized(lists) { lists.entries.firstOrNull { (key, songs) -> key.startsWith("#") && key !in MADE && songs.any { it.id == song.id } }?.key }
        if (tag != null && call("showTag", tag.removePrefix("#")) == "asking" && rowShown { song.id }) return true
        val searched = synchronized(lists) { lists.entries.firstOrNull { (key, songs) -> key.isNotEmpty() && !key.startsWith("#") && songs.any { it.id == song.id } }?.key }
        val queries = (if (pageHas("", song.id)) listOf("") else emptyList()) + listOfNotNull(searched) + listOf(song.title, "${song.title} ${song.artist}")
        queries.distinct().any { query -> searchShown(query); rowShown { song.id } }
            .also { if (!it) Log.d(TAG, "Music: ${song.id} not found by its tag or its title") }
    }

    // One song's row brought in at a time: another's search or Back undid the last one's (two taps).
    private val rowLock = Mutex()

    // Whether the row of the song [id] names (null while it's not known) shows in the panel within SEARCH_MS.
    private suspend fun rowShown(id: () -> String?) = withTimeoutOrNull(SEARCH_MS) {
        while (id()?.let { hasRow(it) } != true) delay(ROW_RETRY_MS)
        true
    } == true

    private suspend fun hasRow(id: String) = callJson("hasRow", id, focus = false) == "true"

    // [step] again while the song's row isn't in Facebook's panel yet ("noRow"): its answer reaches
    // the app a moment before the panel draws its rows.
    private suspend fun untilRow(step: suspend () -> String?): String? {
        repeat(ROW_TRIES) {
            val result = step()
            if (result != "noRow") return result
            delay(ROW_RETRY_MS)
        }
        return "noRow"
    }
    suspend fun done() = call("done")

    /** What the panel plays now (null without the creator), for the picker to show; read without focusing it. */
    suspend fun playback(): Playback? =
        callJson("playback", focus = false)?.let { runCatching { JSONObject(it) }.getOrNull() }?.let {
            Playback(it.optString("id").takeIf { id -> id.isNotEmpty() }, it.optLong("ms", -1), it.optBoolean("paused", true))
        }

    /** The chosen song's clip paused, or played again (the clip bar's Pause or Play). */
    suspend fun toggle() = call("toggle")

    // The clip bar's strip, as story_music.js strip() gives it: where it is on the page (CSS px), its
    // scroll, as far as it scrolls, its whole width (the song's length), and the viewport's width.
    private class Strip(json: JSONObject) {
        val left = json.getDouble("left")
        val width = json.getDouble("width")
        val y = json.getDouble("top") + json.getDouble("height") / 2
        val scroll = json.getDouble("scroll")
        val range = json.getDouble("range")
        val total = json.getDouble("total")
        val viewport = json.getDouble("viewport")
        /** Where the clip starts, in ms of a song [durationMs] long. */
        fun startMs(durationMs: Long) = if (total > 0) (scroll / total * durationMs).toLong() else 0L
    }

    private suspend fun strip(): Strip? = callJson("strip")?.let { runCatching { Strip(JSONObject(it)) }.getOrNull() }

    /**
     * Where the chosen song's clip starts (ms of a song [durationMs] long), from the strip's scroll
     * (Facebook may start a song past its beginning): null if the clip bar doesn't show.
     */
    suspend fun start(durationMs: Long): Long? {
        repeat(ROW_TRIES) {
            strip()?.let { return it.startMs(durationMs) }
            delay(ROW_RETRY_MS)
        }
        return null
    }

    /**
     * Moves the chosen song's clip (of a song [durationMs] long) to start at [startMs]: Facebook's clip
     * bar starts the clip at the scroll of its waveform strip, which only real input moves (scrolled
     * by a script it's put back), so it's dragged by finger until it's there (to the left for a later
     * start). Facebook keeps the start from the scroll and plays it from there once its preview is
     * played again (replay); the start it took is the scroll's share of the song, returned in ms (read
     * from where the preview then played, it came out early by as long as the audio took to load,
     * seconds on the emulator, and a song put in again by it moved). Drags that move nothing end it
     * only [START_STILL] in a row: one shorter than a finger's slop never moves it, but in an editor
     * where the song was just chosen the first drag didn't either (the emulator, 2026-11-24). Null when
     * the strip couldn't be found or never got there. Logged (`Music start:`) for a phone where it doesn't move.
     */
    suspend fun setStart(startMs: Long, durationMs: Long): Long? {
        var last = Double.NaN
        var still = 0
        repeat(START_DRAGS) { drags ->
            val strip = strip() ?: return null.also { Log.d(TAG, "Music start: no clip strip") }
            val target = (startMs.toDouble() / durationMs.coerceAtLeast(1) * strip.total).coerceIn(0.0, strip.range)
            val off = target - strip.scroll
            // Close enough, or the last drags moved nothing.
            still = if (strip.scroll == last) still + 1 else 0
            if (abs(off) < START_CLOSE_PX || still >= START_STILL) {
                Log.d(TAG, "Music start: ${strip.scroll.toInt()} of ${strip.range.toInt()} px for ${target.toInt()}, after $drags drags")
                call("replay")
                return strip.startMs(durationMs)
            }
            // From one end of the strip as far as the page goes the other way (a finger dragging the
            // strip may leave it): to the left for a later start, to the right for an earlier one.
            val right = strip.left + strip.width
            val (from, to) = if (off > 0) (right - EDGE_PX).let { it to (it - off).coerceAtLeast(EDGE_PX) }
            else (strip.left + EDGE_PX).let { it to (it - off).coerceAtMost(strip.viewport - EDGE_PX) }
            last = strip.scroll
            asked { MusicCommand.Drag(from, to, strip.y, strip.viewport, it) }
            delay(START_SETTLE_MS)
        }
        Log.d(TAG, "Music start: not there after $START_DRAGS drags")
        return null
    }

    /**
     * Puts [choice] into the story in Facebook's editor now (a story of several photos: each photo's
     * song as its turn comes, share_media.js asking for it; or the picker opened again for a photo
     * that has one): the music panel opened, the song found (in its For you list, else searched for
     * by its title, then title and artist), chosen, its clip moved to the start chosen when Facebook
     * put it elsewhere, and kept (Done). False when the panel or the song couldn't be found; a start
     * that couldn't be moved leaves Facebook's (logged).
     */
    suspend fun apply(choice: SongStart): Boolean {
        val song = choice.song
        if (!open()) return false.also { Log.d(TAG, "Music: the panel didn't open for ${song.id}") }
        if (!choose(song)) return false.also { Log.d(TAG, "Music: ${song.id} couldn't be chosen") }
        val at = start(song.durationMs)
        val taken = if (at != null && abs(at - choice.startMs) > START_SLACK_MS) setStart(choice.startMs, song.durationMs) ?: at else at
        if (taken == null || abs(taken - choice.startMs) > START_SLACK_MS) Log.d(TAG, "Music: ${song.id} starts at $taken ms, not ${choice.startMs}")
        done()
        lastApplied = SongStart(song, taken ?: -1)
        applied++
        return true
    }

    /**
     * [apply] for a story's turn in a share sent from the native share screen, with the app on screen:
     * Facebook's music search answers only then, so a try the app left in the middle of (Home, the
     * screen off) is made again once it's back (the phone, 2026-12-18: a song "not found" with the
     * screen off failed the share's last two stories).
     */
    suspend fun applyOnScreen(choice: SongStart): Boolean {
        while (true) {
            AppShown.await()
            val leaves = AppShown.leaves
            if (apply(choice)) return true
            if (AppShown.leaves == leaves) return false
            Log.d(TAG, "Music: ${choice.song.id} tried while the app was away: again")
        }
    }

    /** How many songs [apply] put in, for the process, and the last one with its start (the live checks read them). */
    @Volatile
    var applied = 0
        private set
    @Volatile
    var lastApplied: SongStart? = null
        private set

    // Whether the page has [id] among the songs Facebook's panel gave for [query] (its own list: a
    // page loaded anew starts without the app's).
    private suspend fun pageHas(query: String, id: String): Boolean =
        callJson("songs", query)?.let { json -> runCatching { JSONArray(json) }.getOrNull() }
            ?.let { songs -> (0 until songs.length()).any { songs.optJSONObject(it)?.optString("id") == id } } == true

    /**
     * The photo's caption in Facebook's editor (the alt text Facebook writes for it, "May be an image
     * of ..."): its Alternative text panel opened, which asks Facebook for it, and closed again
     * (story_music.js caption). Asked before the music panel opens: with that open, the tool does
     * nothing. Null when the editor never showed the story ([OPEN_TRIES]) or no caption came within
     * [FIRST_CAPTION_MS] of asking: the panel is then closed, so the songs don't wait for it.
     * [again]: Facebook's request for it sent again instead (story_music.js captionAgain), after the
     * panel has asked once; given [CAPTION_MS], the songs already showing.
     */
    suspend fun caption(again: Boolean = false): String? {
        if (again && call("captionAgain", focus = false) != "asking") return null
        val started = System.currentTimeMillis()
        var askedAt = 0L
        repeat(OPEN_TRIES * (OPEN_RETRY_MS / CAPTION_POLL_MS).toInt()) {
            val state = callJson("caption", focus = false)?.let { runCatching { JSONObject(it) }.getOrNull() }
            when (state?.optString("state")) {
                // Timed (the phone's log): the editor's tool usable, then Facebook's answer.
                "done" -> return state.optString("caption").also {
                    lastCaption = it
                    Log.d(TAG, "Music: the photo's caption: \"$it\" (after ${System.currentTimeMillis() - started} ms)")
                }
                "busy" -> return null
                "asking" -> {
                    val now = System.currentTimeMillis()
                    if (askedAt == 0L) askedAt = now.also {
                        if (!again) Log.d(TAG, "Music: the editor's Alternative text tool usable after ${now - started} ms")
                    }
                    else if (now - askedAt > if (again) CAPTION_MS else FIRST_CAPTION_MS) {
                        if (!again) call("closeCaption", focus = false)
                        Log.d(TAG, "Music: no caption for the photo in ${now - askedAt} ms")
                        return null
                    }
                }
            }
            delay(CAPTION_POLL_MS)
        }
        return null
    }

    /**
     * The songs for the photo [caption] describes, under [PHOTO]: its concepts' searches and tags
     * ([PhotoTags]), each one's songs asked for (story_music.js askSearch and askTag, once the music
     * panel has asked for its own), the searches' first ([PhotoTags.forPhoto]; the [holidays] the
     * photo's in, and the [texts] written on it, come first). Shown as they come, from when the searches' have (the list's top, which then
     * stays): waiting for every answer kept the list empty up to [ANSWER_MS] for its slowest. Empty
     * when the caption names nothing a search or a tag is for and nothing's written on the photo.
     */
    suspend fun photoSongs(caption: String, holidays: Set<Holiday> = emptySet(), texts: List<String> = emptyList()): List<Song> {
        val started = System.currentTimeMillis()
        val searches = PhotoTags.searchesFor(caption, holidays = holidays, texts = texts)
        val tags = PhotoTags.forCaption(caption, holidays = holidays)
        Log.d(TAG, "Music for the photo: ${(searches.map { "\"$it\"" } + tags.map { it.name }).joinToString().ifEmpty { "no tags" }} " +
            "(\"$caption\"; holidays: ${holidays.joinToString().ifEmpty { "none" }})")
        fun show(given: List<List<Song>?>) =
            publish(PHOTO, PhotoTags.forPhoto(given.take(searches.size).map { it.orEmpty() }, given.drop(searches.size).map { it.orEmpty() }))
        var shown = false
        val given = answers(searches + tags.map { "#${it.id}" }) { came ->
            if (shown || came.take(searches.size).all { it != null }) {
                val songs = show(came)
                if (!shown) Log.d(TAG, "Music for the photo: ${songs.size} songs shown after ${System.currentTimeMillis() - started} ms")
                shown = true
            }
        }
        return show(given).also { Log.d(TAG, "Music for the photo: all ${it.size} songs after ${System.currentTimeMillis() - started} ms") }
    }

    /**
     * The photo's description, from [first], its caption as the editor first gave it: Facebook writes
     * a new photo's description a while after its upload (one photo's came 7 to 40 s on; another had
     * none 11 minutes on, 2026-12-10), so one not written yet is asked for again every
     * [CAPTION_AGAIN_MS] after the last answer (about a second apart, each answer taking half of it;
     * 2.5 s apart, the photo's songs waited 1.25 s on average after Facebook wrote it), for
     * [CAPTION_WAIT_MS], while [wanted] (null once it isn't).
     */
    suspend fun description(first: String, wanted: () -> Boolean): String? {
        var caption = first
        val until = System.currentTimeMillis() + CAPTION_WAIT_MS
        while (!PhotoTags.described(caption) && System.currentTimeMillis() < until) {
            delay(CAPTION_AGAIN_MS)
            if (!wanted()) return null
            caption = caption(again = true) ?: caption
        }
        return caption.takeIf { wanted() }
    }


    /**
     * Each of [queries]' songs, as Facebook gives them: a search, or "#" and a tag's id (story_music.js
     * askSearch, askTag), all asked for at once (one Facebook gave nothing for within [ANSWER_MS]: none).
     * [came] is given what's come each time more has (null: not yet; one that couldn't be asked: none).
     */
    suspend fun answers(queries: List<String>, came: (List<List<Song>?>) -> Unit = {}): List<List<Song>> {
        val asked = queries.filter { query ->
            val tag = query.removePrefix("#").takeIf { query.startsWith("#") }
            (if (tag != null) call("askTag", tag, focus = false) else call("askSearch", query, focus = false)) == "asking"
        }
        withTimeoutOrNull(ANSWER_MS) {
            var answered = -1
            while (answered < asked.size) {
                val now = asked.count { songs(it) != null }
                if (now != answered) came(queries.map { if (it in asked) songs(it) else emptyList() })
                answered = now
                if (answered < asked.size) delay(ANSWER_POLL_MS)
            }
        }
        return queries.map { songs(it).orEmpty() }
    }

    /** The last photo's caption [caption] read, for the process (the live checks read it). */
    @Volatile
    var lastCaption: String? = null
        private set

    /**
     * Asks Facebook for the songs of the [holidays] the photo's in as soon as the music panel is open,
     * shown nowhere: a photo that shows a holiday (a lit Hanukkiah) has its search first among its
     * own ([PhotoTags.searchesFor]), and [answers] then takes the answer already come instead of
     * waiting for it once Facebook has written the photo's description (about 11 s after the photo
     * reached the editor, the phone 2026-12-11). A photo only shared in a holiday (flowers in
     * Hanukkah) gets no holiday songs (the user, 2026-12-11).
     */
    suspend fun askHolidays(holidays: Set<Holiday>) {
        val searches = PhotoTags.holidaySearches(holidays)
        if (searches.isEmpty()) return
        val started = System.currentTimeMillis()
        val songs = answers(searches).sumOf { it.size }
        Log.d(TAG, "Music for the holidays (${holidays.joinToString()}): $songs songs ready after ${System.currentTimeMillis() - started} ms")
    }

    /** The list of [songs] the photo's are under. */
    const val PHOTO = "#photo"

    // The lists the app makes itself, not Facebook's answers.
    private val MADE = setOf(PHOTO)

    /** How long a story's clip of a song plays (Facebook's preview plays it over and over; read 2026-11-18). */
    const val CLIP_MS = 15_000L

    // How long a page call may take; the music panel's open, tried this often this far apart.
    private const val EVAL_MS = 5_000L
    private const val OPEN_TRIES = 60
    private const val OPEN_RETRY_MS = 1_000L
    private const val OPEN_POLL_MS = 100L
    private const val ROW_TRIES = 20
    private const val ROW_RETRY_MS = 500L
    // The clip start's drags: at most this many, until within this many CSS px of where it goes,
    // each given this long for Facebook to take it.
    private const val START_DRAGS = 30
    private const val EDGE_PX = 4.0
    private const val START_CLOSE_PX = 12.0
    private const val START_STILL = 3
    private const val START_SETTLE_MS = 500L
    // How long a search's songs are waited for (apply), and how far Facebook's start may be from the
    // one chosen before the clip is moved.
    private const val SEARCH_MS = 20_000L
    // The photo's caption, looked for this often, given this long once asked (the first ask, which the
    // songs wait for: 5 s is the most they may take, docs/decisions/0009), and asked for again this
    // long after an answer; each tag's songs, this long.
    private const val CAPTION_POLL_MS = 100L
    private const val FIRST_CAPTION_MS = 2_000L
    private const val CAPTION_MS = 10_000L
    private const val CAPTION_AGAIN_MS = 700L
    private const val CAPTION_WAIT_MS = 90_000L
    private const val ANSWER_MS = 15_000L
    private const val ANSWER_POLL_MS = 200L
    private const val START_SLACK_MS = 1_500L
    private const val TAG = "Astryxbook"
}
