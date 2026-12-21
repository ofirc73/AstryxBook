package com.astryx.book
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.lifecycleScope
import com.astryx.book.notifications.Posting
import com.astryx.book.ui.screens.NativeShare
import com.astryx.book.ui.screens.NativeShareScreen
import com.astryx.book.ui.screens.ShareOpen
import com.astryx.book.ui.screens.renderedFile
import com.astryx.book.ui.screens.renderedFiles
import com.astryx.book.utils.AppShown
import com.astryx.book.utils.Holidays
import com.astryx.book.utils.firstOrNull
import com.astryx.book.utils.PhotoTags
import com.astryx.book.utils.ShareMediaQueue
import com.astryx.book.utils.ShareTarget
import com.astryx.book.utils.SharedFile
import com.astryx.book.utils.Song
import com.astryx.book.utils.SongStart
import com.astryx.book.utils.StoryMusic
import com.astryx.book.ui.screens.MusicChoice
import com.astryx.book.ui.screens.MusicActions
import com.astryx.book.utils.dropUnusedShares
import com.astryx.book.utils.endShare
import com.eepiemi.materialbook.R
import com.astryx.book.ui.screens.asShared
import com.astryx.book.ui.screens.isPhoto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val TAG = "Astryxbook"

/**
 * How long a share pressed on the native share screen may take to get Facebook's page posting
 * (the creator or composer loading, the photo going in), counted again from each story that starts.
 */
internal const val NATIVE_SHARE_SEND_MS = 120_000L

// How long a share that waits its turn waits for what Facebook's page is still uploading (a big video
// on a slow connection): a page that never says it's done doesn't hold it for good.
private const val POSTING_WAIT_MS = 10 * 60_000L

// How long Share or Edit in Facebook waits for Facebook's answer to the description's first ask.
private const val CAPTION_DONE_MS = 10_000L

/**
 * The native share screen's side in MainActivity ([NativeShareScreen]): a story or feed share
 * shows it, with Facebook's page made ready under it (a story's creator loaded in the Messages
 * layer, its text-story backgrounds skipped). On Share the photos (texts drawn on them) go to that
 * page through the share queue as an auto share, so share_media.js presses Facebook's Share itself;
 * once the page is posting (Posting, its notification) the app goes back to the app the share came
 * from, as the Facebook app does. "Edit in Facebook" hands them over as before, into Facebook's own
 * editor; the close button and Back give the share up and go back there too.
 *
 * A share that comes while one is still being sent waits for it ([waits]) and is opened after it
 * (docs/decisions/0007): opened at once, it took the stories not posted yet with it.
 *
 * [request] asks MaterialbookWebView to open the share's page ([ShareMediaRequest], [ShareOpen]);
 * [open] opens a share, just come ([arrived]) or one that waited.
 */
internal class NativeShareController(
    private val activity: ComponentActivity,
    private val request: (target: ShareTarget, open: ShareOpen) -> Unit,
    private val open: (target: ShareTarget, files: List<SharedFile>) -> Unit,
) {
    /** The share on the screen, or null when there's none. */
    var share: NativeShare?
        get() = Shared.share
        private set(value) {
            Shared.share = value
            if (value == null) unfinishedNotice(show = false)
            dropUnusedShares(activity)
        }

    // The app on screen or away (AppShown), and a share pressed but not all posting yet said in a
    // notification while it's away: it goes on only once the app is back (AppShown).
    init {
        activity.lifecycle.addObserver(LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_CREATE -> takeOver()
                Lifecycle.Event.ON_START -> {
                    AppShown.set(true)
                    Shared.withFacebook = false
                    unfinishedNotice(show = false)
                }
                Lifecycle.Event.ON_STOP -> {
                    AppShown.set(false)
                    if (share?.phase == NativeShare.Phase.SENDING) unfinishedNotice(show = true)
                }
                else -> Unit
            }
        })
    }

    // "Open Astryxbook to finish sharing", with how many of the share's stories (or its post) are
    // posting already; a tap brings the app back, where the share goes on. Taken away again on return.
    private fun unfinishedNotice(show: Boolean) {
        val notifications = NotificationManagerCompat.from(activity)
        if (!show) {
            notifications.cancel(UNFINISHED_NOTIFICATION_ID)
            return
        }
        val share = share ?: return
        if (ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val notification = Posting.builder(activity, share.kind, action = null)
            .setContentTitle(activity.getString(R.string.share_unfinished))
            .setContentText(activity.getString(R.string.share_unfinished_count, Shared.started, share.expected))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        runCatching { notifications.notify(UNFINISHED_NOTIFICATION_ID, notification) }
            .onFailure { Log.w(TAG, "Share: the unfinished share's notification failed", it) }
    }

    // Asked for before the press: once Facebook's page posts, the app is out of sight, and the
    // notifications are the only sign of how it went.
    private val notificationPermission = activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        share?.let { send(it) }
    }

    // Kept for the process, not the activity: one created again (font size, language) shows the
    // same share, and goes on waiting for one sent.
    private object Shared {
        var share by mutableStateOf<NativeShare?>(null)
        // The posting starts and failures counted when the files went to the page; [sent] counts
        // the auto shares handed over, for the wait in Content.
        var startsAtShare = 0
        var failuresAtShare = 0
        var sent by mutableIntStateOf(0)
        // How many of the share sent are posting already (its stories, or its post).
        var started = 0
        // The shares copied in that no activity has taken yet (Content).
        val arrived = mutableStateListOf<Pair<ShareTarget, List<SharedFile>>>()
        // The shares that wait their turn, first come first; [waited]: the one on the screen did.
        val waiting = mutableStateListOf<Pair<ShareTarget, List<SharedFile>>>()
        var waited = false
        // The last share is in Facebook's own editor for the user to finish, which the next one would
        // take away: until something posts, or the app is opened again.
        var withFacebook by mutableStateOf(false)
    }

    companion object {
        /** Whether a share to [target] shows the native share screen (a story or the feed). */
        fun shows(target: ShareTarget): Boolean = target == ShareTarget.STORY || target == ShareTarget.FEED

        /** The share on the screen, whatever activity shows it. */
        val current: NativeShare? get() = Shared.share

        /** The files of the shares on the screen, waiting or just come: their folders stay (dropUnusedShares). */
        val held: List<SharedFile> get() = Shared.share?.files.orEmpty() + (Shared.waiting + Shared.arrived).flatMap { it.second }

        /** A share's [files] to [target] are copied in: for the activity showing now, or the next one. */
        fun arrived(target: ShareTarget, files: List<SharedFile>) {
            Shared.arrived += target to files
        }

        /**
         * Whether a share that comes now waits its turn: one before it is still being sent, or failed
         * and is still on the screen, or is uploading in Facebook's page (its bar shows, PostingBar),
         * or waited itself. A share the user was still preparing doesn't hold it: the new one takes its place.
         */
        val holdsNext: Boolean
            get() = Shared.waiting.isNotEmpty() || Posting.current != null ||
                Shared.share.let { it != null && (it.phase != NativeShare.Phase.EDITING || Shared.waited) }

        /** No share on the screen or waiting, whatever activity shows it (tests). */
        fun clear() {
            Shared.share = null
            Shared.waiting.clear()
            Shared.arrived.clear()
            Shared.withFacebook = false
        }
    }

    /**
     * Whether the share of [files] to [target], just come, waits its turn ([holdsNext]): said in a
     * toast, and Content opens it then.
     */
    private fun waits(target: ShareTarget, files: List<SharedFile>): Boolean {
        if (!holdsNext) return false
        Log.i(TAG, "Share: waits for the one before it")
        Shared.waiting += target to files
        Toast.makeText(activity, R.string.share_waits, Toast.LENGTH_LONG).show()
        return true
    }

    // Opens [shares]' first. It's off the list only once open: the screen it takes the place of goes
    // meanwhile, and with it every copy nothing holds. Then the copies the page's queue held go too.
    private fun openFirst(shares: MutableList<Pair<ShareTarget, List<SharedFile>>>) {
        val (target, files) = shares.first()
        open(target, files)
        shares.removeAt(0)
        dropUnusedShares(activity)
    }

    // Takes the shares just come, and opens those that waited, each once nothing before it is on the
    // screen, uploading or with Facebook's editor.
    @Composable
    private fun OpenShares() {
        LaunchedEffect(Unit) {
            snapshotFlow { Shared.arrived.size }.collect {
                while (Shared.arrived.isNotEmpty()) {
                    val (target, files) = Shared.arrived.first()
                    if (waits(target, files)) Shared.arrived.removeAt(0) else openFirst(Shared.arrived)
                }
            }
        }
        LaunchedEffect(Posting.starts) { Shared.withFacebook = false }
        LaunchedEffect(Unit) {
            snapshotFlow { Shared.waiting.isNotEmpty() && Shared.share == null && !Shared.withFacebook }.collectLatest { next ->
                if (!next) return@collectLatest
                withTimeoutOrNull(POSTING_WAIT_MS) { snapshotFlow { Posting.current }.first { it == null } }
                Log.i(TAG, "Share: the one that waited opens")
                openFirst(Shared.waiting)
                // Straight in Facebook's page (a group, say): the user's to finish there.
                if (share == null) Shared.withFacebook = true else Shared.waited = true
            }
        }
    }

    // The share is over: back to the app it came from, unless another one waits to be opened here.
    private fun leave() {
        if (Shared.waiting.isEmpty()) activity.moveTaskToBack(true)
    }

    /**
     * Shows the native share screen for [files] shared to [target], when it has one (a story or
     * the feed): true. Otherwise false, and the caller hands them to Facebook's page as before.
     */
    fun offer(target: ShareTarget, files: List<SharedFile>): Boolean {
        if (!shows(target)) return false
        val share = NativeShare(target, files)
        Shared.waited = false
        this.share = share
        StoryMusic.clear()
        readyEditor(share)
        return true
    }

    // A story's creator loads under the screen meanwhile: with the first photo in it, for its
    // description, when it's a photo; otherwise nothing's offered to it yet.
    private fun readyEditor(share: NativeShare) {
        if (share.target != ShareTarget.STORY) return
        if (share.files.first().isPhoto()) describeEarly(share)
        else {
            ShareMediaQueue.prepare(share.target)
            request(share.target, ShareOpen.PRELOAD)
        }
    }

    /**
     * The activity was created again (font size, language) with a share on the screen: Facebook's pages
     * went with the last one, and so did a share still being drawn for them. That one, which no page
     * has got, is the user's to send again: it stayed at "Sharing" for good, or was taken for posted by
     * an earlier share's count. A story's editor is made ready anew, its songs kept (each goes in on
     * Share). A feed share handed over whose files no page has taken is offered to the new page; a
     * story's creator comes back with the Messages layer and takes them by itself.
     */
    private fun takeOver() {
        val share = share ?: return
        if (share.phase == NativeShare.Phase.SENDING && !share.handed) {
            Log.w(TAG, "Share: the activity was created again before the share was handed over")
            share.phase = NativeShare.Phase.EDITING
        }
        if (share.phase == NativeShare.Phase.EDITING) {
            share.early = null
            share.staged = null
            share.stagedPage = null
            share.musicReady = null
            StoryMusic.clear()
            readyEditor(share)
        } else if (share.phase == NativeShare.Phase.SENDING && ShareMediaQueue.pending(ShareTarget.FEED)) {
            request(ShareTarget.FEED, ShareOpen.NEW)
        }
    }

    /** Another share opens straight in Facebook's page (a group, say): the screen goes, its share given up. */
    fun drop() {
        if (share == null) return
        share = null
        StoryMusic.clear()
    }

    // The story's first photo, as shared, into Facebook's editor under the screen (as ♪ does), and its
    // caption asked for there, then its description until Facebook writes it (7 to 40 s after the
    // upload, 2026-12-10): the songs for the photo are then ready about when ♪ is tapped. The editor
    // is loaded anew: one an earlier share left (a story of several that failed in the background)
    // never took the photo, and its music panel stood in for this one's (the phone, 2026-12-18).
    private fun describeEarly(share: NativeShare) {
        val file = share.files.first()
        share.early = file.name
        Log.d(TAG, "Music: the screen's photo goes to the editor for its description")
        val failuresAt = ShareMediaQueue.failures
        ShareMediaQueue.start(share.target, listOf(file), keepFiles = true)
        request(share.target, ShareOpen.NEW)
        // The page couldn't take it: the editor doesn't have it (♪ and Share would count on it), and
        // is loaded again for the share as when the music is removed. Watched while the share's on the screen.
        activity.lifecycleScope.launch {
            snapshotFlow { ShareMediaQueue.failures > failuresAt || Shared.share !== share }.first { it }
            if (Shared.share !== share || share.early != file.name) return@launch
            Log.w(TAG, "Music: the editor didn't take the screen's photo")
            share.early = null
            ShareMediaQueue.prepare(share.target)
            request(share.target, ShareOpen.PRELOAD)
        }
        val first = activity.lifecycleScope.async { StoryMusic.caption() }
        share.firstCaption = first
        share.description = activity.lifecycleScope.async {
            first.await()?.let { caption ->
                StoryMusic.description(caption) {
                    this@NativeShareController.share === share && (share.early == file.name || share.staged == file.name)
                }
            }
        }
    }

    // The photo Facebook's editor holds as the story itself (a story of one photo): the music
    // picker's, or the one put in as the screen opened, while nothing's drawn on it, no song is chosen
    // for it (kept from before takeOver: this editor hasn't got it) and once the editor has taken it
    // (before that, the editor takes the share as before).
    private fun NativeShare.inEditor(): String? =
        if (!single) null else staged ?: early?.takeIf { asShared(0) && musics[0] == null && !ShareMediaQueue.pending(target) }

    // Before the editor is used: the description's first ask done with its Alternative text panel
    // (closed by the page once Facebook answers, within seconds), or given up while the panel isn't
    // open yet (the editor not showing the story yet).
    private suspend fun NativeShare.captionDone() {
        val first = firstCaption ?: return
        if (!StoryMusic.captionPanel) first.cancel()
        withTimeoutOrNull(CAPTION_DONE_MS) { first.result() }
    }

    /** Share (or Post) pressed: the notification permission asked for first, where it's missing. */
    fun onShare() {
        val share = share ?: return
        if (share.phase != NativeShare.Phase.EDITING) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            share.phase = NativeShare.Phase.SENDING
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            send(share)
        }
    }

    private fun send(share: NativeShare) {
        share.phase = NativeShare.Phase.SENDING
        share.handed = false
        hand(share, auto = true)
    }

    /** "Edit in Facebook": Facebook's own editor gets the photos (texts drawn on them), the screen goes. */
    fun onEditInFacebook() {
        val share = share ?: return
        // Failed, or a story of one photo already in Facebook's editor (the music picker): the page
        // is shown as it is, for the user to finish there.
        if (share.phase == NativeShare.Phase.FAILED || share.inEditor() != null) {
            val shown = share.inEditor() != null || share.staged != null
            Shared.withFacebook = true
            this.share = null
            if (shown) activity.lifecycleScope.launch { share.captionDone(); request(share.target, ShareOpen.REUSE) }
            return
        }
        hand(share, auto = false)
    }

    /**
     * The music picker (♪) on page [page]'s photo: Facebook adds music only to a story in its editor,
     * so the photo (its texts drawn on) goes there out of sight first, then its music panel is opened
     * (StoryMusic). Another photo there already (a story of several): the editor is loaded again for
     * this one, and a song this photo has is put in again. Songs for the photo come after the panel
     * opens (StoryMusic.photoSongs), from its description: the one asked for as the screen opened for
     * the first photo (the editor's still the same when nothing's been drawn on it), else asked for
     * here before the panel opens (StoryMusic.caption, StoryMusic.description).
     */
    fun onMusic(page: Int) {
        val share = share ?: return
        share.musicPage = page
        if (share.stagedPage == page) return
        share.musicReady = false
        val again = share.staged != null || share.early != null
        // How long each step takes, from the tap (the phone's log: where a slow list waited).
        val tapped = System.currentTimeMillis()
        fun since() = System.currentTimeMillis() - tapped
        activity.lifecycleScope.launch {
            val file = withContext(Dispatchers.IO) { renderedFile(share, page) }
            if (this@NativeShareController.share !== share || share.musicPage != page) return@launch
            if (file == null) {
                Toast.makeText(activity, R.string.native_share_render_failed, Toast.LENGTH_LONG).show()
                share.musicReady = null
                return@launch
            }
            // The editor has had this very photo since the screen opened: kept. Otherwise the first
            // photo's description, once written, is still its own (texts drawn on it since).
            val kept = share.early == file.name
            share.early = null
            val known = share.description?.takeIf { page == 0 && it.isCompleted }?.result()
            if (!kept) share.description?.cancel()
            share.staged = file.name
            share.stagedPage = page
            val failuresAt = ShareMediaQueue.failures
            if (!kept) {
                if (known == null) StoryMusic.clearPhoto()
                ShareMediaQueue.start(share.target, listOf(file), keepFiles = true)
                request(share.target, if (again) ShareOpen.NEW else ShareOpen.STAGE)
            }
            // Not opened, or the page couldn't take the photo (then nothing opens: the picker waited
            // 2 minutes for it, the phone 2026-12-18): the picker says music isn't available now
            // (Edit in Facebook is the way).
            val ready = unlessPageFails(failuresAt) {
                val caption = when {
                    kept -> share.firstCaption.result()
                    known == null -> StoryMusic.caption()
                    else -> null
                }
                (StoryMusic.open() && (share.music?.let { StoryMusic.apply(it.songStart()) } ?: true)) to caption
            }
            val caption = ready?.second
            val open = ready?.first == true
            Log.d(TAG, "Music: Facebook's panel ${if (open) "open" else if (ready == null) "didn't open: the page didn't take the photo" else "didn't open"} " +
                "after ${since()} ms (photo kept: $kept)")
            if (share.stagedPage == page) share.musicReady = if (open) true else null
            if (!open) return@launch
            val wanted = { this@NativeShareController.share === share && share.stagedPage == page }
            // The occasion: the holidays of today and of the day the photo was taken. Their songs are
            // asked for at once, while Facebook writes the photo's description (seconds; the phone's
            // log, 2026-12-11), for a photo that shows one.
            val holidays = withContext(Dispatchers.IO) { Holidays.on() + Holidays.takenOn(share.files[page].file)?.let(Holidays::on).orEmpty() }
            if (wanted()) launch { StoryMusic.askHolidays(holidays) }
            val description = when {
                kept -> share.description.result()
                known != null -> known
                else -> caption?.let { StoryMusic.description(it, wanted) }
            }
            Log.d(TAG, "Music: the photo's description ${if (description != null) "read" else "not read"} after ${since()} ms")
            // What's written on it: the songs' first search.
            val texts = share.texts[page].map { it.text }
            if ((description != null || PhotoTags.textSearch(texts) != null) && wanted()) StoryMusic.photoSongs(description.orEmpty(), holidays, texts)
        }
    }

    // [step]'s result, or null as soon as Facebook's page fails a share (ShareMediaQueue.failures past
    // [failuresAt]): the photo given to the editor never went in, and nothing the step waits for comes.
    private suspend fun <T> unlessPageFails(failuresAt: Int, step: suspend () -> T): T? =
        firstOrNull(stop = { snapshotFlow { ShareMediaQueue.failures }.first { it > failuresAt } }, block = step)

    fun onSearch(text: String) = music { StoryMusic.search(text.trim()) }
    fun onPlay(song: Song) = music { StoryMusic.play(song) }

    // Chosen, the song's clip starts where Facebook put it (not always its beginning), read once its clip bar shows.
    fun onChoose(song: Song) = music { share ->
        if (!StoryMusic.choose(song)) return@music
        share.music = MusicChoice(song, startMs = null)
        val startMs = StoryMusic.start(song.durationMs) ?: 0
        share.music?.takeIf { it.song == song && it.startMs == null }?.let { share.music = it.copy(targetMs = startMs, startMs = startMs) }
    }

    fun onToggle() = music { StoryMusic.toggle() }

    // The clip start being moved there (one at a time: a new start cancels the last one's drags).
    private var startMove: Job? = null

    fun onStart(startMs: Long) {
        val share = share ?: return
        val choice = share.music ?: return
        val before = choice.startMs ?: choice.targetMs
        share.music = choice.copy(targetMs = startMs, startMs = null, failed = false)
        startMove?.cancel()
        startMove = activity.lifecycleScope.launch {
            val taken = StoryMusic.setStart(startMs, choice.song.durationMs)
            // Not moved: the start shown back where it was, and the failure said.
            share.music?.takeIf { it.song == choice.song }?.let {
                share.music = it.copy(targetMs = taken ?: before, startMs = taken ?: before, failed = taken == null)
            }
        }
    }

    /** The picker closed: a chosen song kept (Facebook's Done); without one, the photo taken back. */
    fun onMusicClosed() {
        val share = share ?: return
        if (share.music == null) onRemoveMusic() else music { StoryMusic.done() }
    }

    /**
     * The picker's song removed: Facebook's editor, with the photo in it, is closed and loaded again,
     * out of sight as at first, so the texts can change again.
     */
    fun onRemoveMusic() {
        val share = share ?: return
        share.music = null
        share.staged = null
        share.stagedPage = null
        share.musicReady = null
        ShareMediaQueue.clear()
        request(share.target, ShareOpen.CLOSE)
        ShareMediaQueue.prepare(share.target)
        request(share.target, ShareOpen.PRELOAD)
    }

    // A music picker step, on the screen's share (gone: nothing).
    private fun music(step: suspend (NativeShare) -> Unit) {
        val share = share ?: return
        activity.lifecycleScope.launch { if (this@NativeShareController.share === share) step(share) }
    }

    /** Closed or Back: the share is given up, and the app goes back to the app it came from. */
    fun onCancel() {
        val share = share ?: return
        this.share = null
        endShare(activity)
        if (share.target == ShareTarget.STORY) request(share.target, ShareOpen.CLOSE)
        leave()
    }

    // The photos drawn with their texts (off the main thread), then into the queue for the page, each
    // photo's song along (put in as its story comes). A story of one photo already in Facebook's editor
    // (the music picker) only has its Share pressed; with several, the editor the picker used is
    // loaded again for the first.
    private fun hand(share: NativeShare, auto: Boolean) {
        val inEditor = share.inEditor()
        // An editor with another photo in it (or this one, texts drawn on it since) is loaded again.
        val reload = share.staged != null || (share.early != null && !ShareMediaQueue.pending(share.target))
        share.early = null
        if (inEditor != null) {
            activity.lifecycleScope.launch {
                share.captionDone()
                if (this@NativeShareController.share !== share) return@launch
                Shared.startsAtShare = Posting.starts
                Shared.failuresAtShare = ShareMediaQueue.failures
                ShareMediaQueue.start(share.target, emptyList(), auto = true, pressOnly = inEditor,
                    altTexts = mapOf(inEditor to share.altTexts[0]), aiLabel = share.aiLabel)
                request(share.target, ShareOpen.STAGE)
                sent(share)
            }
            return
        }
        activity.lifecycleScope.launch {
            val files = withContext(Dispatchers.IO) { renderedFiles(share) }
            if (this@NativeShareController.share !== share) return@launch
            if (files == null) {
                Log.w(TAG, "Share: a photo couldn't be drawn with its text")
                Toast.makeText(activity, R.string.native_share_render_failed, Toast.LENGTH_LONG).show()
                share.phase = NativeShare.Phase.EDITING
                return@launch
            }
            Shared.startsAtShare = Posting.starts
            Shared.failuresAtShare = ShareMediaQueue.failures
            ShareMediaQueue.start(
                share.target, files, auto = auto, caption = share.caption.trim().takeIf { auto },
                // By the name each file goes to the page under (a photo with texts is a new file).
                altTexts = files.zip(share.altTexts).associate { (file, alt) -> file.name to alt },
                aiLabel = share.aiLabel,
                songs = if (auto) files.zip(share.musics).mapNotNull { (file, music) -> music?.let { file.name to it.songStart() } }.toMap()
                else emptyMap(),
            )
            request(share.target, if (reload) ShareOpen.NEW else ShareOpen.REUSE)
            if (auto) sent(share) else {
                Shared.withFacebook = true
                this@NativeShareController.share = null
            }
        }
    }

    // Handed to the page: Content waits for it to post.
    private fun sent(share: NativeShare) {
        share.handed = true
        Shared.sent++
    }

    /** The screen, over the page, while there's a share on it. */
    @Composable
    fun Content(modifier: Modifier = Modifier) {
        OpenShares()
        val share = share ?: return
        NativeShareScreen(
            share = share,
            onShare = ::onShare,
            onEditInFacebook = ::onEditInFacebook,
            onCancel = ::onCancel,
            modifier = modifier,
            onMusic = ::onMusic,
            music = MusicActions(
                search = ::onSearch, play = ::onPlay, choose = ::onChoose, start = ::onStart,
                toggle = ::onToggle, close = ::onMusicClosed, remove = ::onRemoveMusic,
            ),
        )
        // Sent: waits for Facebook's page to post each file (a story is one file; the feed's post
        // all of them), or to fail, or for NATIVE_SHARE_SEND_MS on screen without either (the share
        // waits while the app is away: it goes on only on screen).
        LaunchedEffect(share, Shared.sent) {
            if (!share.handed || share.phase != NativeShare.Phase.SENDING) return@LaunchedEffect
            val expected = share.expected
            var started = 0
            Shared.started = 0
            while (started < expected) {
                val progress = AppShown.withShownTimeoutOrNull(NATIVE_SHARE_SEND_MS) {
                    snapshotFlow { (Posting.starts - Shared.startsAtShare) to (ShareMediaQueue.failures - Shared.failuresAtShare) }
                        .first { (starts, failures) -> starts > started || failures > 0 }
                }
                if (progress == null || progress.second > 0) {
                    Log.w(TAG, "Share: Facebook's page didn't post (${if (progress == null) "timed out" else "failed"})")
                    share.failure = if (progress == null) NativeShare.Failure.NO_ANSWER
                    else NativeShare.Failure.of(ShareMediaQueue.failureReason)
                    share.phase = NativeShare.Phase.FAILED
                    unfinishedNotice(show = false)
                    return@LaunchedEffect
                }
                started = progress.first
                Shared.started = started
            }
            Log.i(TAG, "Share: posting, back to the app the share came from")
            this@NativeShareController.share = null
            leave()
        }
    }
}

// A description job's answer: null when there's none, or it was cancelled (by an activity gone).
private suspend fun Deferred<String?>?.result(): String? =
    if (this == null || isCancelled) null
    else try {
        await()
    } catch (e: CancellationException) {
        currentCoroutineContext().ensureActive()
        null
    }

// How many postings a sent share makes: each photo of a story is a story of its own; the feed's is one post.
private val NativeShare.expected get() = if (target == ShareTarget.STORY) files.size else 1

// Its postings' notifications' kind.
private val NativeShare.kind get() = if (target == ShareTarget.STORY) Posting.Kind.STORY else Posting.Kind.POST

private const val UNFINISHED_NOTIFICATION_ID = 2104

/** The song for its story: where its clip starts as Facebook took it, else as chosen. */
private fun MusicChoice.songStart() = SongStart(song, startMs ?: targetMs)
