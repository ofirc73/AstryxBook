package com.astryx.book
import android.app.ActivityManager
import android.app.Notification
import android.app.NotificationManager
import android.content.pm.ActivityInfo
import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.accessibility.AccessibilityEvent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.astryx.book.notifications.Posting
import com.astryx.book.notifications.PostingService
import com.astryx.book.ui.screens.MusicChoice
import com.astryx.book.ui.screens.NativeShare
import com.astryx.book.ui.screens.ShareMediaJsTest
import com.astryx.book.ui.screens.shareMediaScript
import com.astryx.book.ui.screens.StoryLayoutJsTest
import com.astryx.book.utils.ConnectionReading
import com.astryx.book.utils.ShareMediaQueue
import com.astryx.book.utils.SharedFile
import com.astryx.book.utils.ShareTarget
import com.astryx.book.utils.Song
import com.astryx.book.utils.SongStart
import com.astryx.book.utils.StoryTextLayer
import com.astryx.book.utils.endShare
import com.eepiemi.materialbook.MainActivity
import com.eepiemi.materialbook.R
import kotlinx.coroutines.runBlocking
import com.eepiemi.materialbook.data.local.SettingsDataStore
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.RandomAccessFile
import java.net.URLDecoder

/**
 * Sharing photos into Facebook from another app (the gallery's share sheet), through each of the
 * app's share targets: the files are taken in, and the right Facebook page opens for them, in
 * the right view (Feed, profile picture and groups in the main view; Story and Reel in the
 * Messages layer, Facebook's desktop creators). Story and Feed show the app's own share screen
 * first (NativeShareScreen), whose Edit in Facebook leads to those pages as before, and whose Share
 * hands the files to them as an auto share. What the pages then do with the files is
 * ShareMediaJsTest's (and the live check's, for Feed).
 *
 * No login here: the pages may be Facebook's login page with the page asked for in its address,
 * which is why addresses are checked decoded.
 */
@RunWith(AndroidJUnit4::class)
class ShareIntoFacebookTest {

    private val app = AppHarness()

    @Before
    fun setUp() {
        File(app.context.filesDir, "datastore").deleteRecursively()
        ShareMediaQueue.clear()
        NativeShareController.clear()
        // An auto share never presses Facebook's Share or Post here: on a logged-in device the real
        // creator and composer are there (made sure of in the script itself).
        ShareMediaQueue.noPress = true
        assertTrue("an auto share's script would press Facebook's Share",
            shareMediaScript(app.context.resources, ShareTarget.STORY).contains("window.__astryxShareNoPress = true;"))
        // Posting asks for it, and Android's dialog over the app hid the posting bar (CI).
        allowNotifications()
    }

    @After
    fun tearDown() {
        app.finish()
        ShareMediaQueue.clear()
        ShareMediaQueue.noPress = false
        NativeShareController.clear()
        // Kept for the process: the next test's share waited for this one's post (CI, 2027-01-01)...
        endPosting()
        // ...and its Home was reloaded for this one's story.
        app.forgetPostedStory()
        File(app.context.filesDir, "datastore").deleteRecursively()
    }

    private fun photo(name: String, width: Int = 64, height: Int = 64): Uri =
        app.servedUri(app.servedFile(name, app.picture(width, height)))

    // Big enough that copying it takes a while.
    private fun bigVideo(name: String): File =
        app.servedFile(name, ByteArray(0)).also { file -> RandomAccessFile(file, "rw").use { it.setLength(200L shl 20) } }

    // Reels take videos only; the file's content doesn't matter until Facebook reads it.
    private fun video(name: String): Uri = app.servedUri(app.servedFile(name, ByteArray(2048) { it.toByte() }))

    // Shared to [alias]; through the native share screen's Edit in Facebook where it shows one,
    // unless [edit] is false (the screen itself tested, or no share taken).
    private fun share(
        alias: String,
        vararg uris: Uri,
        type: String = "image/png",
        flags: Int = 0,
        edit: Boolean = alias == "ShareToStory" || alias == "ShareToFeed",
    ) {
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris[0])
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris.toList()))
        }
        app.start(
            intent.setComponent(ComponentName(app.context.packageName, "com.eepiemi.materialbook.$alias"))
                .setType(type)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or flags)
        )
        if (edit) app.editInFacebook()
    }

    // The app is there, its start page asked for, and a while has passed: time enough for a share
    // to have been copied in.
    private fun awaitStartPage() {
        assertTrue(app.waitFor(20_000) { app.webViews().isNotEmpty() && app.url(app.mainWebView()).isNotEmpty() })
        Thread.sleep(4000)
    }

    @Test
    fun aShareHandedOverAgainFromRecents_isntTakenAgain() {
        // Opened from Recents after Back closed it, the app is created with the share it was first
        // started with, marked as coming from history: an old share's photos went to the composer
        // again (or, their permission gone, the app said there was nothing to share).
        val shares = ShareMediaQueue.id
        share("ShareToFeed", photo("old.png"), flags = Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY, edit = false)
        awaitStartPage()
        assertEquals("the old share was taken again", shares, ShareMediaQueue.id)
        assertFalse("the old share opened the composer", decoded(app.url(app.mainWebView())).contains("/composer"))
    }

    @Test
    fun anAppCreatedAgain_doesntTakeItsShareASecondTime() {
        // Android creates the activity again with the same share (a change of font size or
        // language, or coming back once its process was killed): the photos were copied and
        // offered to the page a second time.
        share("ShareToFeed", photo("once.png"))
        assertOpens(ShareTarget.FEED, inLayer = false, path = "/composer")
        // Counted by the queue's share number: logged in, the composer takes the files at once.
        val shares = ShareMediaQueue.id
        createAgain()
        awaitStartPage()
        assertEquals("the share was taken a second time", shares, ShareMediaQueue.id)
    }

    // The activity created again, as for a new font size or language, right after [before].
    private fun createAgain(before: (MainActivity) -> Unit = {}) {
        val first = app.activity()
        app.onActivity {
            before(it)
            it.recreate()
        }
        assertTrue("the app was never created again", app.waitFor(15_000) { app.activity().let { it != null && it !== first } })
    }

    // Created again while a big video is still being copied: the copying stopped with the activity,
    // and the share was gone without a word.
    @Test
    fun aShareStillBeingCopied_showsInTheActivityCreatedAgain() {
        app.start()
        val big = bigVideo("copied.mp4")
        share("ShareToStory", app.servedUri(big), type = "video/mp4", edit = false)
        assertTrue("the share never came", app.waitFor(15_000) { sharedFolders().isNotEmpty() })
        createAgain { assertTrue("copied before the activity was created again", NativeShareController.current == null) }
        val shown = app.nativeShare().files.single()
        assertEquals("the copy isn't whole", big.length(), shown.file.length())
        big.delete()
    }

    // Created again while a pressed share's photo is still being drawn: no page has got it. It stayed
    // at "Sharing" for good or, an earlier share posted, was taken for posted.
    @Test
    fun aShareStillBeingDrawn_isTheUsersToSendAgain_inTheActivityCreatedAgain() {
        share("ShareToFeed", photo("earlier.png"), edit = false)
        app.nativeShare()
        app.onActivity { it.nativeShare.onShare() }
        assertTrue(app.waitFor { ShareMediaQueue.auto })
        posting {
            app.onActivity { Posting.started(it, Posting.Kind.POST) }
            assertTrue("the earlier share stayed", app.waitFor { NativeShareController.current == null })
        }

        // A phone's full size: a small one was drawn and handed over before the activity was created
        // again (CI, 2026-12-22).
        share("ShareToStory", photo("drawn.png", 3000, 4000), edit = false)
        val shared = app.nativeShare()
        createAgain {
            shared.texts[0] = listOf(StoryTextLayer("Hi"))
            it.nativeShare.onShare()
            assertEquals(NativeShare.Phase.SENDING, shared.phase)
        }
        Thread.sleep(3000)
        assertTrue("a share no page got was taken for posted", NativeShareController.current === shared)
        assertEquals(NativeShare.Phase.EDITING, shared.phase)
        assertEquals("Hi", app.onActivity { shared.texts[0].single().text })
        app.onActivity { it.nativeShare.onShare() }
        assertTrue("it can't be sent again", app.waitFor { ShareMediaQueue.auto })
        assertEquals(NativeShare.Phase.SENDING, shared.phase)
    }

    // Created again with a song chosen for a story's one photo: Facebook's editor, loaded again, has
    // neither, so Share hands both over instead of only pressing its Share.
    @Test
    fun aStorysSong_goesAlong_afterTheActivityIsCreatedAgain() {
        share("ShareToStory", photo("song.png"), edit = false)
        val shared = app.nativeShare()
        val song = Song("7", "Sunshine", "Lesley Gore", "", 94_000)
        app.onActivity { shared.music = MusicChoice(song, targetMs = 12_000, startMs = 12_000) }
        createAgain()
        assertTrue("the new editor wasn't made ready", app.waitFor { ShareMediaQueue.preparing(ShareTarget.STORY) })
        app.onActivity { it.nativeShare.onShare() }
        assertTrue(app.waitFor { ShareMediaQueue.auto })
        assertEquals("the song didn't go along", mapOf(shared.files[0].name to SongStart(song, 12_000)), ShareMediaQueue.songs)
    }

    // Created again with a feed share handed over that the page hasn't taken yet: the new page gets
    // it (a story's creator comes back with the layer, and takes its photos by itself).
    @Test
    fun aFeedShareHandedOver_isOfferedToThePageOfTheActivityCreatedAgain() {
        share("ShareToFeed", photo("handed.png"), edit = false)
        val shared = app.nativeShare()
        app.onActivity { it.nativeShare.onShare() }
        assertTrue(app.waitFor { ShareMediaQueue.auto })
        val sent = ShareMediaQueue.id
        createAgain { assertTrue("the page took it already", ShareMediaQueue.pending(ShareTarget.FEED)) }
        assertOpens(ShareTarget.FEED, inLayer = false, path = "/composer")
        assertTrue("the share was lost", NativeShareController.current === shared)
        assertEquals("the share was sent a second time", sent, ShareMediaQueue.id)
    }

    private fun decoded(url: String) = runCatching { URLDecoder.decode(url, "UTF-8") }.getOrDefault(url)

    private fun assertOpens(target: ShareTarget, inLayer: Boolean, path: String) {
        assertTrue("the shared photo never reached the share queue for $target", app.waitFor(15_000) {
            ShareMediaQueue.pending(target)
        })
        assertTrue({ "$target never opened $path${if (inLayer) " in the Messages layer" else " in the main view"}" }, app.waitFor(20_000) {
            val webView = if (inLayer) app.layerWebView() else app.mainWebView()
            webView != null && decoded(app.url(webView)).contains(path)
        })
        if (!inLayer) assertTrue("$target opened the Messages layer", app.webViews().size == 1)
    }

    // The story creator laid out by story_layout.js (StoryLayoutJsTest's), its photo shown.
    private fun openCreator(): android.webkit.WebView {
        share("ShareToStory", photo("story.png"))
        assertOpens(ShareTarget.STORY, inLayer = true, path = "/stories/create")
        ShareMediaQueue.clear()
        val layer = app.layerWebView()!!
        // Logged out (CI), the real creator went on redirecting under the test page: a late move to
        // the stories page then counted as the story posted.
        app.keepOffTheNetwork(layer)
        app.loadPage(STORY_CREATE_URL, CREATOR, layer)
        assertTrue("story_layout.js never marked Discard / Share", app.waitFor {
            app.eval("!!document.querySelector('[data-astryx-story=\"actions\"]')", layer) == "true"
        })
        return layer
    }

    // Facebook's Share to story while the story posts (aria-busy, read on the emulator 2026-11-02).
    private fun setPosting(layer: android.webkit.WebView, posting: Boolean) = app.eval(
        "var share = document.querySelectorAll('#actions [role=\"button\"]')[1];" +
            "share.setAttribute('aria-busy', '$posting'); share.setAttribute('aria-disabled', '$posting'); 1",
        layer
    )

    @Suppress("DEPRECATION") // getRunningServices still lists the app's own services
    private fun postingNotificationShows(): Boolean =
        app.context.getSystemService(ActivityManager::class.java).getRunningServices(Int.MAX_VALUE)
            .any { it.service.className == PostingService::class.java.name && it.foreground }

    // The page's "posting" on its way as its screen closes: WebView hands it over in a later turn of
    // the main thread, by when nothing was left to end it. It stayed posting until the process ended:
    // the next share waited for it (CI, 2027-01-01).
    @Test
    fun aPostReportedAsTheAppCloses_isSaidInterrupted_andDoesntStayPosting() {
        app.start()
        app.loadPage("https://m.facebook.com/", PAGE)
        assertSaidInterrupted(Posting.Kind.POST, app.mainWebView(), "feedPosting")
    }

    @Test
    fun aStoryReportedAsItsCreatorCloses_isSaidInterrupted_andDoesntStayPosting() =
        assertSaidInterrupted(Posting.Kind.STORY, openCreator(), "storyPosting")

    private fun assertSaidInterrupted(kind: Posting.Kind, page: android.webkit.WebView, call: String) {
        val notifications = app.context.getSystemService(NotificationManager::class.java)
        notifications.cancel(kind.outcomeId)
        val starts = Posting.starts
        app.eval("setTimeout(function () { AstryxPage.postMessage('{\"call\":\"$call\",\"state\":\"posting\"}'); }, 300); 1", page)
        // The main thread busy until the message has come: WebView then queues it behind the closing.
        app.onActivity {
            Thread.sleep(1500)
            val content = it.findViewById<android.view.ViewGroup>(android.R.id.content)
            content.post { content.removeAllViews() }
        }
        assertTrue("the ${kind.name} was never reported", app.waitFor { Posting.starts > starts })
        assertEquals("still posting with its screen closed", null, Posting.current)
        assertTrue("the ${kind.name} wasn't said to be interrupted", app.waitFor {
            notifications.activeNotifications.any {
                it.id == kind.outcomeId && it.notification.extras.getString(Notification.EXTRA_TITLE) == string(kind.interrupted)
            }
        })
        notifications.cancel(kind.outcomeId)
    }

    private fun tapPostingNotification() = app.start(Posting.ACTION_SHOW)

    private companion object {
        // A text-story background, as the creator's page preloads them (2026-11-03), and a story photo.
        const val BACKGROUND = "https://scontent.ftlv19-3.fna.fbcdn.net/v/t39.10873-6/51627537_2013736385406998_2008135126298394624_n.jpg?_nc_cat=108"
        const val PHOTO = "https://scontent.ftlv19-1.fna.fbcdn.net/v/t39.30808-6/603899071_71060694897844_31727812138_n.jpg"
        const val CREATOR = "<html><head><meta name='viewport' content='width=device-width, initial-scale=1'></head><body>" +
            StoryLayoutJsTest.CREATOR + "<script>window.__showFrame(); window.__testPage = true;</script></body></html>"
        const val STORY_CREATE_URL = "https://www.facebook.com/stories/create/"
        const val PAGE =
            "<html><head><meta name='viewport' content='width=device-width, initial-scale=1'></head>" +
                "<body><p>test page</p><script>window.__testPage = true;</script></body></html>"
        // Facebook's stories page as Share moves to it: the Your story card, with the Add to story
        // link drawn over it (see OpenOwnStoryJsTest).
        const val STORIES_PAGE =
            "<html><head><meta name='viewport' content='width=device-width, initial-scale=1'></head>" +
                "<body style='margin:0'><div role='navigation' style='width:360px'><div style='position:relative'>" +
                "<div role='button' onclick=\"window.__opened='own'\" style='margin:8px;width:344px;height:76px'>Me 1m</div>" +
                "<div style='position:absolute;top:8px;right:16px'>" +
                "<a href='/stories/create/' style='display:block;width:60px;height:60px'>+</a></div></div></div>" +
                "<script>window.__testPage = true;</script></body></html>"
    }

    @Test
    fun toFeed_opensTheComposer() {
        share("ShareToFeed", photo("feed.png"))
        assertOpens(ShareTarget.FEED, inLayer = false, path = "/composer")
    }

    @Test
    fun severalPhotosToFeed_areAllTakenIn() {
        share("ShareToFeed", photo("one.png"), photo("two.png"))
        assertOpens(ShareTarget.FEED, inLayer = false, path = "/composer")
        assertTrue("the first photo is missing", ShareMediaQueue.take(ShareTarget.FEED) != null)
        assertTrue("the second photo is missing", ShareMediaQueue.take(ShareTarget.FEED) != null)
    }

    @Test
    fun toFeed_withHomeShowing_opensTheComposerFromHomesBox_withARealTap_thatBackGoesBackFrom() {
        // No load of /composer/ (Facebook's server would draw all of Home's feed first): the app taps
        // Home's box, a real tap, so Back's history keeps the composer's entry (from a script's
        // click(), Chromium's Back skipped it and left the app).
        app.start()
        app.loadPage(
            "https://m.facebook.com/",
            "<html><body>${ShareMediaJsTest.homePage()}<script>${ShareMediaJsTest.PHOTO_ICON} ${ShareMediaJsTest.ADD_PHOTO_ICON}" +
                "document.getElementById('field').addEventListener('click', function () {" +
                "  window.__realTap = !!(navigator.userActivation && navigator.userActivation.isActive); });" +
                "document.getElementById('in').addEventListener('change', function (e) { window.__taken = e.target.files.length; });" +
                "window.__testPage = true;</script></body></html>",
            asHistory = true,
        )
        share("ShareToFeed", photo("feed.png"))

        assertTrue({ "the composer opened from Home never took the photo (${app.eval("location.pathname")})" }, app.waitFor(15_000) {
            app.eval("window.__taken === 1 && location.pathname === '/composer/' && !!window.__testPage") == "true"
        })
        assertEquals("the box's tap wasn't a real one", "true", app.eval("window.__realTap"))
        app.pressBack()
        assertTrue({ "Back didn't go back to Home (${app.eval("location.pathname")})" }, app.waitFor {
            app.eval("location.pathname") == "\"/\""
        })
        assertFalse("Back left the app", app.isInBackground())
    }

    // A story or feed share shows the app's own share screen first. For a story, Facebook's creator
    // loads under it meanwhile (its text-story backgrounds skipped) and is offered no photo: one goes
    // to Facebook only on ♪, Share or Edit in Facebook (docs/decisions/0009). The phone stays in
    // portrait (the creator under the screen doesn't turn it).
    @Test
    fun toYourStory_showsTheShareScreen_andOffersFacebookNoPhotoYet() {
        share("ShareToStory", photo("story.png"), edit = false)
        val shared = app.nativeShare()
        assertEquals(ShareTarget.STORY, shared.target)
        assertEquals(1, shared.files.size)
        assertTrue("the share screen's Share to story isn't on screen", app.waitFor { app.textShown(string(R.string.native_share_share_story)) })
        assertTrue("the creator never loaded under the share screen", app.waitFor(20_000) {
            app.layerWebView()?.let { decoded(app.url(it)).contains("/stories/create") } == true
        })
        assertNoPhotoOffered()
        assertEquals("a background was loaded under the share screen", 204, app.clientAnswer(app.layerWebView()!!, BACKGROUND)?.statusCode)
        assertEquals("the creator under the share screen let the phone turn", ActivityInfo.SCREEN_ORIENTATION_USER_PORTRAIT,
            app.onActivity { it.requestedOrientation })
    }

    private fun assertNoPhotoOffered() {
        assertTrue("the story's creator isn't made ready", ShareMediaQueue.preparing(ShareTarget.STORY))
        assertFalse("a photo was offered to Facebook before \u266A or Share", ShareMediaQueue.pending(ShareTarget.STORY))
    }

    // The photo goes to Facebook on Share, not before: as shared, or drawn with its text.
    @Test
    fun aStorysPhoto_goesToFacebook_onlyOnShare() {
        for (text in listOf("", "Hi")) {
            share("ShareToStory", photo("story.png"), edit = false)
            val shared = app.nativeShare()
            assertTrue("the creator never loaded under the share screen", app.waitFor(20_000) { app.layerWebView() != null })
            assertNoPhotoOffered()
            app.onActivity {
                shared.texts[0] = if (text.isEmpty()) emptyList() else listOf(StoryTextLayer(text))
                shared.altTexts[0] = "A test photo"
                it.nativeShare.onShare()
            }
            assertTrue("the photo wasn't handed over", app.waitFor(15_000) {
                ShareMediaQueue.auto && ShareMediaQueue.pressOnly == null && ShareMediaQueue.pending(ShareTarget.STORY)
            })
            val name = ShareMediaQueue.take(ShareTarget.STORY)!!.name
            if (text.isEmpty()) assertEquals("the photo didn't go as shared", shared.files[0].name, name)
            else assertTrue("the photo went without its text drawn on it", name.endsWith("_text.jpg"))
            assertEquals("A test photo", ShareMediaQueue.altTexts[name])
            app.onActivity { it.nativeShare.onCancel() }
            ShareMediaQueue.clear()
        }
    }

    // ♪ gives the photo to the editor loaded as the screen opened, which isn't loaded again.
    @Test
    fun theMusicPicker_usesTheEditorLoadedAsTheScreenOpened() {
        share("ShareToStory", photo("story.png"), edit = false)
        val shared = app.nativeShare()
        assertTrue("the creator never loaded under the share screen", app.waitFor(20_000) { app.layerWebView() != null })
        assertNoPhotoOffered()
        val layer = app.layerWebView()
        app.onActivity { it.nativeShare.onMusic(0) }
        assertTrue("the photo isn't the music picker's", app.waitFor { shared.staged == shared.files[0].name })
        assertTrue("the editor was loaded again", app.layerWebView() === layer)
    }

    // ♪ on a camera's large photo gives Facebook a smaller copy, whose songs come sooner
    // (docs/decisions/0009); the picker closed without a song, Share sends the photo itself.
    @Test
    fun theMusicPicker_getsASmallerCopyOfALargePhoto_andShareWithoutASongThePhotoItself() {
        val large = ByteArrayOutputStream().also {
            Bitmap.createBitmap(3000, 4000, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 90, it)
        }.toByteArray()
        share("ShareToStory", app.servedUri(app.servedFile("camera.jpg", large)), type = "image/jpeg", edit = false)
        val shared = app.nativeShare()
        assertTrue("the creator never loaded under the share screen", app.waitFor(20_000) { app.layerWebView() != null })
        app.onActivity { it.nativeShare.onMusic(0) }
        assertTrue("the music picker didn't get a smaller copy: ${shared.staged}",
            app.waitFor { shared.staged?.endsWith("_story.jpg") == true })
        app.onActivity { it.nativeShare.onMusicClosed() }
        assertTrue("the copy stayed in the editor", app.waitFor { shared.staged == null })
        app.onActivity { it.nativeShare.onShare() }
        assertTrue("the photo wasn't handed over", app.waitFor(15_000) { ShareMediaQueue.auto && ShareMediaQueue.pending(ShareTarget.STORY) })
        assertEquals("the photo didn't go as shared", shared.files[0].name, ShareMediaQueue.take(ShareTarget.STORY)!!.name)
    }

    // The share screen turned off (Settings, Sharing): Facebook's own creator straight away, as before
    // it, for when Facebook's pages change under the screen.
    @Test
    fun withTheShareScreenOff_aStoryOpensFacebooksCreator_straightAway() {
        // On again after: the open DataStore keeps it in memory past the files setUp deletes.
        runBlocking { SettingsDataStore(app.context).setNativeShare(false) }
        try {
            share("ShareToStory", photo("story.png"), edit = false)
            assertOpens(ShareTarget.STORY, inLayer = true, path = "/stories/create")
            assertTrue("the share screen showed with its setting off", NativeShareController.current == null)
        } finally {
            runBlocking { SettingsDataStore(app.context).setNativeShare(true) }
        }
    }

    @Test
    fun toFeed_showsTheShareScreen_andLeavesThePageAsItIs() {
        share("ShareToFeed", photo("feed.png"), edit = false)
        assertEquals(ShareTarget.FEED, app.nativeShare().target)
        Thread.sleep(3000)
        assertFalse("the composer opened before Post", decoded(app.url(app.mainWebView())).contains("/composer"))
        assertEquals("a feed share opened the Messages layer", 1, app.webViews().size)
    }

    // The screen is black: the bars' icons are white on it, whatever Facebook's page under it looks like.
    @Test
    fun theShareScreen_overALightPage_hasWhiteBarIcons() {
        app.phoneDark(false)
        share("ShareToFeed", photo("feed.png"), edit = false)
        app.nativeShare()
        val main = app.mainWebView()
        app.keepOffTheNetwork(main)
        app.loadPage("https://m.facebook.com/groups/?n=1", DarkModePages.light(), main)
        fun icons() = listOf(app.darkBarIcons(), app.darkBarIcons(navigation = true))
        assertFalse("the bars' icons went dark on the black screen: ${icons()}", app.waitFor(3_000) { true in icons() })
        app.onActivity { NativeShareController.clear() }
        assertTrue("the light page didn't get its dark icons back: ${icons()}", app.waitFor { false !in icons() })
    }

    @Test
    fun theAiLabelsButton_saysWhatItDid() {
        share("ShareToStory", photo("story.png"), edit = false)
        val shared = app.nativeShare()
        listOf(true to R.string.native_share_ai_label_on, false to R.string.native_share_ai_label_off).forEach { (on, message) ->
            val shown = InstrumentationRegistry.getInstrumentation().uiAutomation.executeAndWaitForEvent(
                { assertTrue("the button isn't there", app.waitFor { app.tapDescribed(string(R.string.native_share_ai_label)) }) },
                { it.eventType == AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED && it.packageName == app.context.packageName },
                10_000
            )
            assertEquals(string(message), shown.text.first().toString()) // then the app's name
            assertEquals(on, app.onActivity { shared.aiLabel })
        }
    }

    // Back (as the close button): the share given up, and the app back to the app it came from.
    @Test
    fun backOnTheShareScreen_givesTheShareUp_andGoesBackToTheSharingApp() {
        share("ShareToStory", photo("story.png"), edit = false)
        app.nativeShare()
        assertTrue(app.waitFor(20_000) { app.layerWebView() != null })
        app.pressBack()
        assertTrue("Back didn't send the app back to the sharing app", app.waitFor { app.isInBackground() })
        assertTrue("the share screen stayed", NativeShareController.current == null)
        assertFalse("the creator still waits for the share", ShareMediaQueue.preparing(ShareTarget.STORY))
    }

    // The music picker (♪): Facebook adds music only to a story in its editor, so the photo goes to
    // the creator, which stays under the share screen (shown, for the focus its music search needs,
    // but covered): Back is still the screen's, which gives the share up.
    @Test
    fun theMusicPicker_handsThePhotoToTheCreator_underTheScreen_whoseBackStaysTheScreens() {
        share("ShareToStory", photo("story.png"), edit = false)
        val shared = app.nativeShare()
        assertTrue("the creator never loaded under the share screen", app.waitFor(20_000) { app.layerWebView() != null })
        app.onActivity { it.nativeShare.onMusic(0) }
        assertTrue("the photo never went to the creator for its music", app.waitFor { shared.staged != null })
        assertTrue("the share's files weren't kept for the music picker", ShareMediaQueue.keepFiles)
        assertTrue("the creator isn't under the share screen", app.waitFor { app.layerOpen() })
        app.pressBack()
        assertTrue("Back went to the creator, not the share screen", app.waitFor { app.isInBackground() })
        assertTrue(NativeShareController.current == null)
    }

    // Facebook's music panel not open within the limit (here the test creator has none, so it never
    // opens; on the phone a weak connection, 2026-12-24): the picker says it's slow, and Try again
    // loads the editor again for the photo and waits anew. It blames the connection only when
    // Android's reading of it was weak: a weak one at the first try, a good one at the second.
    @Test
    fun theMusicPicker_givesUpAtItsLimit_andTryAgainLoadsTheEditorAgain() {
        val limit = musicOpenMs
        val reader = connectionReader
        musicOpenMs = 3_000
        var reading = ConnectionReading(ConnectionReading.Kind.CELLULAR, bars = 1)
        connectionReader = { reading }
        try {
            share("ShareToStory", photo("story.png"), edit = false)
            val shared = app.nativeShare()
            assertTrue(app.waitFor(20_000) { app.layerWebView() != null })
            app.onActivity { it.nativeShare.onMusic(0) }
            // The test creator takes the photo but has no Alternative text tool: the step stays the photo's.
            assertTrue("the picker isn't waiting on the photo", shared.musicReady == false && !shared.musicOpening)
            assertTrue({ "the picker didn't say the music is slow (ready ${shared.musicReady}, slow ${shared.musicSlow})" },
                app.waitFor(20_000) { shared.musicReady == null && shared.musicSlow })
            assertTrue("a weak reading didn't blame the connection", shared.musicOnWeakConnection)
            reading = ConnectionReading(ConnectionReading.Kind.WIFI, dbm = -55, upKbps = 20_000)
            app.onActivity { it.nativeShare.onMusicAgain() }
            assertTrue("Try again didn't wait anew", shared.musicReady == false && !shared.musicSlow)
            assertTrue("Try again didn't give the photo to the editor again", app.waitFor { shared.stagedPage == 0 })
            assertTrue("the second try didn't give up at the limit either", app.waitFor(20_000) { shared.musicSlow })
            assertTrue("a good reading blamed the connection", !shared.musicOnWeakConnection)
        } finally {
            musicOpenMs = limit
            connectionReader = reader
        }
    }

    // Share once the photo's in the editor: only Facebook's Share to story pressed (press only), with
    // the photo's alternative text; Remove music takes the photo back (the creator loaded again, out
    // of sight, the texts free again).
    @Test
    fun aStoryWithMusic_isOnlyPressedOnShare_andRemovingTheMusicTakesThePhotoBack() {
        share("ShareToStory", photo("story.png"), edit = false)
        val shared = app.nativeShare()
        assertTrue(app.waitFor(20_000) { app.layerWebView() != null })
        app.onActivity { it.nativeShare.onMusic(0) }
        assertTrue(app.waitFor { shared.staged != null })
        val name = shared.staged
        app.onActivity { it.nativeShare.onRemoveMusic() }
        assertTrue("the photo was kept after the music was removed", shared.staged == null && shared.music == null)
        assertTrue("the creator wasn't loaded again for the share", app.waitFor { ShareMediaQueue.preparing(ShareTarget.STORY) })
        assertTrue("the creator stayed on screen after the music was removed", app.waitFor { !app.layerOpen() })

        app.onActivity { it.nativeShare.onMusic(0) }
        assertTrue(app.waitFor { shared.staged != null })
        app.onActivity {
            shared.altTexts[0] = "A test photo"
            it.nativeShare.onShare()
        }
        assertTrue({ "Share didn't only press Facebook's Share (pressOnly ${ShareMediaQueue.pressOnly}, staged ${shared.staged})" },
            app.waitFor { ShareMediaQueue.auto && ShareMediaQueue.pressOnly == shared.staged })
        assertEquals("A test photo", ShareMediaQueue.altTexts[shared.staged])
        assertTrue("the staged photo's name changed: $name, ${shared.staged}", name == shared.staged)
    }

    // A story of several photos (♪ on each): the picker works on the photo on screen, the creator
    // loaded again for another one; Share hands each photo's song along by its name (put in as its
    // story comes), not only pressing the creator the picker used, and the texts stay free.
    @Test
    fun aStoryOfSeveralPhotos_hasASongPerPhoto_handedAlongOnShare() {
        share("ShareToStory", photo("one.png"), photo("two.png"), edit = false)
        val shared = app.nativeShare()
        assertTrue(app.waitFor(20_000) { app.layerWebView() != null })
        app.onActivity { it.nativeShare.onMusic(1) }
        assertTrue("the second photo never went to the creator for its music", app.waitFor { shared.stagedPage == 1 })
        val song = Song("7", "Sunshine", "Lesley Gore", "", 94_000)
        app.onActivity { shared.musics[1] = MusicChoice(song, targetMs = 12_000, startMs = 12_000) }
        app.onActivity { it.nativeShare.onMusic(0) }
        assertTrue("the first photo didn't take the second's place in the creator", app.waitFor { shared.stagedPage == 0 })
        assertEquals("the picker isn't on the first photo", null, shared.music)
        app.onActivity { it.nativeShare.onShare() }
        assertTrue({ "Share didn't hand the second photo's song along (${ShareMediaQueue.songs}, pressOnly ${ShareMediaQueue.pressOnly})" },
            app.waitFor { ShareMediaQueue.auto && ShareMediaQueue.pressOnly == null && ShareMediaQueue.songs.isNotEmpty() })
        assertEquals(mapOf(shared.files[1].name to SongStart(song, 12_000)), ShareMediaQueue.songs)
    }

    // A story of several photos with a song on the first only: Share asks first (each photo's own ♪
    // wasn't seen: the swipe to the others wasn't, the user's report 2026-11-30), and "Use … for all"
    // hands the song along for every photo's story.
    @Test
    fun aStoryWithASongOnSomePhotos_asksFirst_andTheSameSongGoesOnAll() {
        share("ShareToStory", photo("one.png"), photo("two.png"), photo("three.png"), edit = false)
        val shared = app.nativeShare()
        val song = Song("7", "Sunshine", "Lesley Gore", "", 94_000)
        app.onActivity { shared.musics[0] = MusicChoice(song, targetMs = 12_000, startMs = 12_000) }
        assertTrue(app.waitFor { app.tapText(string(R.string.native_share_share_story)) })
        assertTrue("Share didn't ask about the photos without a song",
            app.waitFor { app.textShown(string(R.string.native_share_songs_missing_title)) })
        assertFalse("Share went on without asking", ShareMediaQueue.auto)
        assertTrue(app.tapText(string(R.string.native_share_songs_same, song.title)))
        assertTrue({ "the song didn't go along for every photo (${ShareMediaQueue.songs})" },
            app.waitFor { ShareMediaQueue.auto && ShareMediaQueue.songs.size == 3 })
        assertEquals(setOf(SongStart(song, 12_000)), ShareMediaQueue.songs.values.toSet())
    }

    // An activity created again (font size, language) shows the same share, its text kept.
    @Test
    fun theShareScreen_staysThroughTheActivityCreatedAgain() {
        share("ShareToFeed", photo("feed.png"), edit = false)
        val shared = app.nativeShare()
        app.onActivity { shared.caption = "kept" }
        createAgain()
        assertTrue("the share was lost", app.nativeShare() === shared)
        assertEquals("kept", app.onActivity { shared.caption })
    }

    // Share: the photos, texts drawn on them, go to Facebook's page as an auto share (share_media.js
    // presses Facebook's own Share, ShareMediaJsTest); once it's posting, the app goes back to the
    // sharing app.
    @Test
    fun shareOnTheShareScreen_handsThePhotoWithItsTextOver_andGoesBackOncePosting() {
        share("ShareToStory", photo("story.png"), edit = false)
        val shared = app.nativeShare()
        // The creator, a test page that takes nothing: the photo stays in the queue to be read here.
        assertTrue("the creator never loaded under the share screen", app.waitFor(20_000) { app.layerWebView() != null })
        val layer = app.layerWebView()!!
        app.keepOffTheNetwork(layer)
        app.loadPage(STORY_CREATE_URL, PAGE, layer)
        app.onActivity {
            shared.texts[0] = listOf(StoryTextLayer("Hi"))
            shared.altTexts[0] = " A test photo "
            shared.aiLabel = true
            it.nativeShare.onShare()
        }
        assertTrue("Share didn't hand the photo over as an auto share", app.waitFor { ShareMediaQueue.auto && ShareMediaQueue.pending(ShareTarget.STORY) })
        val given = ShareMediaQueue.take(ShareTarget.STORY)
        assertTrue("the photo went without its text drawn on it: ${given?.name}", given?.name?.endsWith("_text.jpg") == true)
        // Its alternative text under the name the page gets the drawn photo by, and the AI label.
        assertEquals("A test photo", ShareMediaQueue.altTexts[given?.name])
        assertTrue("the AI label didn't go with the share", ShareMediaQueue.aiLabel)
        assertTrue("no \"Sharing\" over the share screen", app.waitFor { app.textShown(string(R.string.native_share_sharing_story)) })
        app.onActivity { Posting.started(it, Posting.Kind.STORY) }
        try {
            assertTrue("the app stayed once the story was posting", app.waitFor { app.isInBackground() })
            assertTrue("the share screen stayed", NativeShareController.current == null)
        } finally {
            InstrumentationRegistry.getInstrumentation().runOnMainSync { Posting.ended(app.context, Posting.Kind.STORY, Posting.Outcome.FAILED, notify = false) }
        }
    }

    // Facebook's page couldn't type the post's text (share_media.js "failed", captionNotTyped): the
    // screen names that step, not a page that didn't answer, and its Edit in Facebook then leaves the
    // page to the user.
    @Test
    fun aShareFacebooksPageCouldntPost_isSaid_andEditInFacebookShowsThePage() {
        share("ShareToFeed", photo("feed.png"), edit = false)
        val shared = app.nativeShare()
        app.onActivity { it.nativeShare.onShare() }
        assertTrue(app.waitFor { ShareMediaQueue.auto })
        ShareMediaQueue.failed("captionNotTyped")
        assertTrue("the failure wasn't shown", app.waitFor { shared.phase == NativeShare.Phase.FAILED })
        assertEquals(NativeShare.Failure.NOT_TYPED, shared.failure)
        assertTrue(app.waitFor { app.textShown(string(R.string.native_share_not_typed)) })
        assertFalse("said as a page that didn't answer", app.textShown(string(R.string.native_share_failed)))
        app.onActivity { it.nativeShare.onEditInFacebook() }
        assertTrue("the share screen stayed", app.waitFor { NativeShareController.current == null })
        assertFalse("the app left", app.isInBackground())
    }

    // Left after Share (Home) with its stories not all posting: a share waits for the app to come
    // back (Facebook's editor works only on screen), says so in a notification meanwhile, and goes
    // on once back, the notification gone (the phone, 2026-12-18: stories 2 and 3 never posted).
    @Test
    fun aShareLeftAfterShare_waitsWithANotification_andGoesOnWhenTheAppIsBack() {
        share("ShareToStory", photo("one.png"), photo("two.png"), edit = false)
        val shared = app.nativeShare()
        app.onActivity { it.nativeShare.onShare() }
        assertTrue(app.waitFor { ShareMediaQueue.auto })
        app.pressHome()
        assertTrue("the app didn't leave", app.waitFor { app.isInBackground() })
        val notifications = app.context.getSystemService(android.app.NotificationManager::class.java)
        fun notice() = notifications.activeNotifications.firstOrNull {
            it.notification.extras.getString(android.app.Notification.EXTRA_TITLE) == string(R.string.share_unfinished)
        }
        assertTrue("no notification to come back and finish the share", app.waitFor { notice() != null })
        assertEquals(string(R.string.share_unfinished_count, 0, 2), notice()?.notification?.extras?.getString(android.app.Notification.EXTRA_TEXT))
        // Time away isn't counted toward NATIVE_SHARE_SEND_MS (AppShownTest); here, the share after a moment away.
        Thread.sleep(3_000)
        assertEquals("the share failed while the app was away", NativeShare.Phase.SENDING, shared.phase)
        app.start()
        assertTrue("the notification stayed once the app was back", app.waitFor { notice() == null })
        assertTrue("the share didn't go on", NativeShareController.current === shared && shared.phase == NativeShare.Phase.SENDING)
    }

    // A share that comes while the one before it is still being sent waits for it, its own copies
    // kept, and opens once that one is posted, not merely posting (opened then, its creator took the
    // upload with it). It took the stories not posted yet with it before, without a word.
    @Test
    fun aShareWhileAnotherIsSent_waits_andOpensOnceThatOneIsPosted() {
        share("ShareToStory", photo("one.png"), photo("two.png"), edit = false)
        val first = app.nativeShare()
        app.onActivity { it.nativeShare.onShare() }
        assertTrue(app.waitFor { ShareMediaQueue.auto && ShareMediaQueue.pending(ShareTarget.STORY) })
        val sent = ShareMediaQueue.id
        shareMeanwhile("ShareToFeed", "next.png")
        assertTrue("the new share replaced the one being sent", NativeShareController.current === first)
        assertEquals("the new share took the queue", sent, ShareMediaQueue.id)
        assertTrue("the first share's files are gone", first.files.all { it.file.exists() })

        posting {
            repeat(2) { app.onActivity { a -> Posting.started(a, Posting.Kind.STORY) } }
            assertTrue("the first share stayed once posting", app.waitFor { NativeShareController.current == null })
            Thread.sleep(2000)
            assertTrue("the next share opened while the first was uploading", NativeShareController.current == null)
            assertFalse("the app left with a share waiting", app.isInBackground())
            // The page is through with its files (share_media.js "finished").
            app.onActivity { endShare(it) }
            assertTrue("the first share's copies stayed", first.files.none { it.file.exists() })
        }
        val next = app.nativeShare()
        assertEquals(ShareTarget.FEED, next.target)
        assertTrue("its copy is gone", next.files.single().file.exists())
    }

    // The one before it failed: said, and still there to finish; the next opens once it's closed,
    // or, when it goes on in Facebook's editor, once it's posted.
    @Test
    fun aShareWhileAnotherFailed_opensOnceThatOneIsClosed_orPostedFromFacebooksEditor() {
        for (edit in listOf(false, true)) {
            share("ShareToFeed", photo("feed.png"), edit = false)
            val first = app.nativeShare()
            app.onActivity { it.nativeShare.onShare() }
            assertTrue(app.waitFor { ShareMediaQueue.auto })
            ShareMediaQueue.failed("notPosted")
            assertTrue("the failure wasn't shown", app.waitFor { first.phase == NativeShare.Phase.FAILED })
            shareMeanwhile("ShareToStory", "next.png")
            assertTrue("the new share replaced the failed one", NativeShareController.current === first)
            app.onActivity { if (edit) it.nativeShare.onEditInFacebook() else it.nativeShare.onCancel() }
            if (edit) {
                Thread.sleep(2000)
                assertTrue("the next share took Facebook's editor away", NativeShareController.current == null)
                posting { app.onActivity { Posting.started(it, Posting.Kind.POST) } }
            }
            assertEquals(ShareTarget.STORY, app.nativeShare().target)
            assertFalse("the app left with a share waiting", app.isInBackground())
            app.onActivity { it.nativeShare.onCancel() }
            assertTrue("the last share closed, the app stayed", app.waitFor { app.isInBackground() })
        }
    }

    // A share straight into Facebook's page (a group) while an earlier one was left on the share
    // screen, not sent: that screen goes. It covered the group, and its Close ended the group's share.
    @Test
    fun aShareToAGroup_takesTheShareScreenLeftOpenAway() {
        share("ShareToStory", photo("story.png"), edit = false)
        val left = app.nativeShare()
        share("ShareToGroup", photo("group.png"))
        assertOpens(ShareTarget.GROUP, inLayer = false, path = "/groups")
        assertTrue("the old share screen stayed over the group", NativeShareController.current == null)
        assertTrue("its copies stayed", app.waitFor { !left.files[0].file.exists() })
        assertTrue("the group's copy is gone", ShareMediaQueue.held.single().file.exists())
    }

    // Two shares close together, the older a big video still being copied as the newer one shows: each
    // has copies of its own, and the older doesn't take the newer one's place once it's ready.
    @Test
    fun twoSharesCloseTogether_theNewerOneShows_withItsFile() {
        app.start()
        val big = bigVideo("older.mp4")
        share("ShareToStory", app.servedUri(big), type = "video/mp4", edit = false)
        share("ShareToFeed", photo("newer.png"), edit = false)
        assertTrue({ "the newer share isn't the one shown (${NativeShareController.current?.files?.map { it.name }})" }, app.waitFor(15_000) {
            NativeShareController.current?.files?.singleOrNull()?.name?.endsWith("newer.png") == true
        })
        // The older share's copying ends, and its folder goes.
        assertTrue("another share's copies stayed", app.waitFor(30_000) { sharedFolders().size == 1 })
        big.delete()
        val shown = app.nativeShare().files.single()
        assertTrue("the older share took its place: ${shown.name}", shown.name.endsWith("newer.png"))
        assertTrue("its file is gone", shown.file.exists())
    }

    private fun sharedFolders() = File(app.context.cacheDir, "shared_media").listFiles().orEmpty().toSet()

    // Another photo shared to [alias] while a share is on the screen: until its copy is there.
    private fun shareMeanwhile(alias: String, name: String) {
        val before = sharedFolders().size
        share(alias, photo(name), edit = false)
        assertTrue("the new share was never copied in", app.waitFor(15_000) { sharedFolders().size > before })
        Thread.sleep(1500)
    }

    // [start] and what follows with something posting; then it's posted.
    private fun posting(start: () -> Unit) = try {
        start()
    } finally {
        endPosting()
    }

    // What's posting now, if anything, is posted.
    private fun endPosting() = InstrumentationRegistry.getInstrumentation().runOnMainSync {
        Posting.current?.let { Posting.ended(app.context, it, Posting.Outcome.POSTED, notify = false) }
    }

    private fun string(id: Int, vararg args: Any) = app.context.getString(id, *args)

    @Test
    fun toYourStory_opensTheStoryCreatorInTheLayer() {
        share("ShareToStory", photo("story.png"))
        assertOpens(ShareTarget.STORY, inLayer = true, path = "/stories/create")
    }

    // After Share to story the creator moves in-page to Facebook's stories page (seen on a Galaxy
    // A56, 2026-10-27): once nothing is left to share, the user's own stories open there, the new
    // one included, and Back closes the story screen...
    @Test
    fun facebooksStoriesPage_afterTheLastStory_showsYourStories_andBackClosesIt() {
        share("ShareToStory", photo("story.png"))
        assertOpens(ShareTarget.STORY, inLayer = true, path = "/stories/create")
        // The creator took the photo: nothing is left to share.
        ShareMediaQueue.clear()
        val layer = app.layerWebView()!!
        app.loadPage(STORY_CREATE_URL, STORIES_PAGE, layer)
        app.eval("history.pushState({}, '', '/stories'); 1", layer)
        assertTrue("your story's card on Facebook's stories page was never opened", app.waitFor {
            app.eval("window.__opened || ''", layer) == "\"own\""
        })
        assertTrue("the story screen closed instead of showing your stories", app.layerOpen())
        app.pressBack()
        assertTrue("Back didn't close the story screen", app.waitFor { !app.layerOpen() })
    }

    // ... or closes at once there when there's no story of the user's to show...
    @Test
    fun facebooksStoriesPage_withNoStoryOfYoursOnIt_closesTheStoryScreen() {
        share("ShareToStory", photo("story.png"))
        assertOpens(ShareTarget.STORY, inLayer = true, path = "/stories/create")
        ShareMediaQueue.clear()
        val layer = app.layerWebView()!!
        app.loadPage(STORY_CREATE_URL, PAGE, layer)
        app.eval("history.pushState({}, '', '/stories'); 1", layer)
        assertTrue("the story screen stayed open on Facebook's stories page", app.waitFor(15_000) { !app.layerOpen() })
    }

    // ... and opens the creator again for the next shared file.
    @Test
    fun facebooksStoriesPage_withAnotherFileToShare_opensTheCreatorAgain() {
        share("ShareToStory", photo("one.png"), photo("two.png"))
        assertOpens(ShareTarget.STORY, inLayer = true, path = "/stories/create")
        val layer = app.layerWebView()!!
        app.loadPage(STORY_CREATE_URL, PAGE, layer)
        app.eval("history.pushState({}, '', '/stories'); 1", layer)
        // The test page goes: the creator is loaded anew (it may be a new WebView).
        assertTrue("the creator never opened again for the next file", app.waitFor(20_000) {
            val now = app.layerWebView()
            app.layerOpen() && now != null && decoded(app.url(now)).contains("/stories/create") &&
                app.eval("!!window.__testPage", now) == "false"
        })
    }

    // A page still running an earlier share, which gave up waiting for its composer, ends nothing of
    // the share in progress: its "failed" took a story share's next file (CI, 2026-12-09).
    @Test
    fun anEarlierSharesFailure_leavesTheShareInProgress() {
        share("ShareToStory", photo("one.png"), photo("two.png"))
        assertOpens(ShareTarget.STORY, inLayer = true, path = "/stories/create")
        val layer = app.layerWebView()!!
        app.keepOffTheNetwork(layer)
        app.loadPage(STORY_CREATE_URL, PAGE, layer)
        val share = ShareMediaQueue.id
        // The earlier share's failure, then this share's ask for a file: answered with one (a header).
        app.eval(
            "AstryxShare.addEventListener('message', function (e) { window.__answer = window.__answer || String(e.data); });" +
                "AstryxShare.postMessage(JSON.stringify({ call: 'failed', reason: 'noComposer', target: 'story', share: ${share - 1} }));" +
                "AstryxShare.postMessage(JSON.stringify({ call: 'next', target: 'story', share: $share })); 1",
            layer,
        )
        assertTrue("the earlier share's failure ended this one", app.waitFor {
            app.eval("window.__answer || ''", layer).contains("name")
        })
        assertTrue("the share's files were dropped", ShareMediaQueue.pending(ShareTarget.STORY))
    }

    @Test
    fun aVideoToReels_opensTheReelCreatorInTheLayer() {
        share("ShareToReel", video("reel.mp4"), type = "video/mp4")
        assertOpens(ShareTarget.REEL, inLayer = true, path = "/reels/create")
    }

    @Test
    fun toYourGroups_opensTheGroupsPage() {
        share("ShareToGroup", photo("group.png"))
        assertOpens(ShareTarget.GROUP, inLayer = false, path = "/groups")
    }

    @Test
    fun asProfilePicture_opensTheProfile() {
        share("ShareToProfilePicture", photo("profile.png"))
        assertOpens(ShareTarget.PROFILE_PICTURE, inLayer = false, path = "/profile.php")
    }

    // Share to story pressed: the creator goes out of sight and the story goes on posting there, in
    // the background, with "Posting your story" in the notification shade (as the Facebook app does);
    // the notification shows the creator again, Back hides it. Posted, it closes.
    @Test
    fun aStoryPosting_goesOnOutOfSight_withItsNotification_untilItsPosted() {
        val layer = openCreator()
        setPosting(layer, true)
        assertTrue("the creator stayed on screen while the story posts", app.waitFor { !app.layerOpen() })
        assertTrue("the posting notification never showed", app.waitFor { postingNotificationShows() })
        assertTrue("the creator was closed, and the upload with it", app.layerWebView() === layer)

        tapPostingNotification()
        assertTrue("the notification didn't show the creator", app.waitFor { app.layerOpen() })
        app.pressBack()
        assertTrue("Back closed the posting creator instead of hiding it", app.waitFor { !app.layerOpen() })
        assertTrue(app.layerWebView() === layer)

        // Posted: Share no longer busy, and Facebook moves on to its stories page (within the 2 s
        // story_posting.js waits before calling it a failure). In that order: the layer, out of
        // sight, closes on the move, and a WebView gone by then never answers.
        setPosting(layer, false)
        app.eval("history.pushState({}, '', '/stories'); 1", layer)
        assertTrue("the posting notification stayed after the story was posted", app.waitFor { !postingNotificationShows() })
        assertTrue("the creator stayed after the story was posted", app.waitFor { app.layerWebView() == null })

        // On screen: "Your story is posted", whose View opens the user's own stories in the layer.
        val view = string(R.string.posting_view)
        assertTrue("no \"Your story is posted\" with View (PostedStoryEffects)", app.waitFor {
            app.textShown(string(R.string.story_posted)) && app.textShown(view)
        })
        assertTrue(app.tapText(view))
        assertOwnStoriesOpen("View")
    }

    // The other pages Facebook has gone to with a story posted: Home and the story's own. The app took
    // only /stories for posted, and said "wasn't posted: the app was closed" (or posted on) with the
    // story up (Ofir's phone, v1.68.0, 2026-12-31).
    @Test
    fun aStoryPosted_whosePageGoesHome_isPosted() = assertPostedBy("history.pushState({}, '', '/')")

    @Test
    fun aStoryPosted_whosePageGoesToItsOwnPage_isPosted() =
        assertPostedBy("history.pushState({}, '', '/stories/123456789012345/UzpfSVNDOjE=/')")

    @Test
    fun aStoryPosted_whosePageLoadsHome_isPosted() = assertPostedBy("location.href = 'https://www.facebook.com/'")

    // A story posting out of sight, whose page then goes on by [move]: posted, and the creator closed.
    private fun assertPostedBy(move: String) {
        val layer = startPostingAStory()
        app.eval("setTimeout(function () { $move; }, 0); 1", layer)
        assertTrue({ "the story wasn't taken as posted (still posting: ${Posting.current}; notified: ${storyNotification()})" },
            app.waitFor { Posting.lastPosted?.kind == Posting.Kind.STORY })
        assertTrue("the creator stayed after the story was posted", app.waitFor { app.layerWebView() == null })
        assertTrue("the posting notification stayed after the story was posted", app.waitFor { !postingNotificationShows() })
        // Out of sight, so it's said in a notification too.
        assertTrue({ "a posted story was said to have ended otherwise (${storyNotification()})" },
            app.waitFor { storyNotification() == string(R.string.story_posted) })
    }

    // The story creator gone while posting: the story may be up, and the notification says no more
    // than that. Closed by a link opened from another app, or with the app swiped away.
    @Test
    fun aStoryCreatorClosedWhilePosting_saysItCantTell() = assertCantTellAfter {
        app.start(Intent(Intent.ACTION_VIEW, Uri.parse("https://m.facebook.com/friends/"), app.context, MainActivity::class.java))
    }

    @Test
    fun anAppSwipedAwayWhilePosting_saysItCantTell() = assertCantTellAfter { app.onActivity { it.finishAndRemoveTask() } }

    private fun assertCantTellAfter(closes: () -> Unit) {
        startPostingAStory()
        closes()
        assertTrue({ "the notification doesn't say it can't tell (${storyNotification()})" }, app.waitFor {
            storyNotification() == string(R.string.story_post_interrupted)
        })
        assertEquals("a story no page showed as posted counts as posted", null, Posting.lastPosted)
    }

    // The creator with its story posting, out of sight.
    private fun startPostingAStory(): android.webkit.WebView {
        val layer = openCreator()
        app.forgetPostedStory()
        setPosting(layer, true)
        assertTrue("the story never started posting", app.waitFor { !app.layerOpen() && postingNotificationShows() })
        return layer
    }

    // What the notification on how the story went says; null without one.
    private fun storyNotification(): String? = app.context.getSystemService(NotificationManager::class.java).activeNotifications
        .firstOrNull { it.id == Posting.Kind.STORY.outcomeId }?.notification?.extras?.getString(Notification.EXTRA_TITLE)

    // Several photos shared to Story, the first one posted while the app was away: the creator opens
    // again for the next one, and a tap on "Your story is posted" shows it there, rather than the
    // stories page, which took the files left with it (seen on the emulator, 2026-11-10).
    @Test
    fun aStoryPosted_withMoreToShare_theNotificationShowsTheCreatorForTheNextFile() {
        val layer = openCreator()
        val files = listOf("one.png", "two.png").map { name ->
            SharedFile(app.servedFile(name, ByteArray(8)), name, "image/png")
        }
        ShareMediaQueue.start(ShareTarget.STORY, files)
        ShareMediaQueue.take(ShareTarget.STORY) // the first one, in the creator
        setPosting(layer, true)
        assertTrue(app.waitFor { !app.layerOpen() })
        setPosting(layer, false)
        app.eval("history.pushState({}, '', '/stories'); 1", layer)
        assertTrue("the creator never opened again for the next file", app.waitFor(20_000) {
            app.layerOpen() && app.layerWebView() !== layer
        })
        val creator = app.layerWebView()
        // The notification's tap, with the app showing (onNewIntent, as from the background). Not
        // after Home: its key reaches the launcher a moment later, and on CI it came after this
        // start and sent the app away.
        app.start(Posting.ACTION_VIEW_STORY)
        assertTrue("the notification didn't show the creator", app.waitFor(10_000) { app.layerOpen() })
        // The creator kept (it takes the next file; the real page here, on the network).
        val other = app.waitFor(2_000) { app.layerWebView().let { it != null && it !== creator } }
        assertFalse("the notification replaced the creator holding the next file", other)
        assertTrue("the creator holding the next file isn't showing", app.waitFor(10_000) { app.layerWebView() === creator })
    }

    // The app at a test Home, a story just posted: whether Home has been reloaded since. Read from
    // the WebView (its title), not from the page: a page reloaded at the same address can leave
    // evaluateJavascript unanswered, and the test then failed with Home reloaded on time (one run in
    // three on the emulator, 2026-11-13); and on the main thread, not the activity's (the app may be away).
    private fun storyPostedOnHome(): () -> Boolean {
        app.start()
        val reloaded = testHome()
        storyPosted()
        return reloaded
    }

    // Home as a test page (its own title); whether it has been reloaded since.
    private fun testHome(): () -> Boolean {
        val testHome = "Test Home"
        app.loadPage("https://m.facebook.com/", PLAIN_PAGE.replace("<body>", "<head><title>$testHome</title></head><body>"), asHistory = true)
        val main = app.mainWebView()
        val reloaded = {
            var title: String? = null
            InstrumentationRegistry.getInstrumentation().runOnMainSync { title = main.title }
            title != testHome
        }
        assertFalse("the test page isn't showing", reloaded())
        return reloaded
    }

    private fun storyPosted() = app.onActivity {
        Posting.started(it, Posting.Kind.STORY)
        Posting.ended(it, Posting.Kind.STORY, Posting.Outcome.POSTED, notify = false)
    }

    // A story posted: the feed's stories row gets it some 30 s later, so Home, at its top, is
    // reloaded then (PostedStoryEffects); not before.
    @Test
    fun aStoryPosted_reloadsHomeAtItsTop_aboutHalfAMinuteLater() {
        val reloaded = storyPostedOnHome()
        Thread.sleep(20_000)
        assertFalse("Home reloaded before the stories row could have the story", reloaded())
        assertTrue("Home wasn't reloaded for the stories row", app.waitFor(20_000) { reloaded() })
    }

    // Posted with the app away (the native share screen's Share sends it back to the app the share
    // came from): Home is reloaded for the stories row once the user is back, not while it's away.
    // Until 2026-11-17 it never was (the reload needed the app on screen at 30 s).
    @Test
    fun aStoryPostedWithTheAppAway_reloadsHomeOnceTheUserIsBack() {
        val reloaded = storyPostedOnHome()
        app.pressHome()
        assertTrue("the app didn't go to the background", app.waitFor { app.isInBackground() })
        Thread.sleep(35_000)
        assertFalse("Home reloaded with the app away", reloaded())
        app.start()
        assertTrue("Home wasn't reloaded once the app was back", app.waitFor(15_000) { reloaded() })
    }

    // Posted with the main view elsewhere (the app came back on another page): Home is reloaded for
    // the stories row once the user is there, at its top. Until v1.50.1 it never was: not on Home at
    // the first look, it gave up (the user's report).
    @Test
    fun aStoryPostedWithTheMainViewElsewhere_reloadsHomeOnceTheUserIsThere() {
        app.start()
        app.loadPage("https://m.facebook.com/notifications/", PLAIN_PAGE, asHistory = true)
        storyPosted()
        Thread.sleep(35_000)
        val reloaded = testHome()
        assertTrue("Home wasn't reloaded once the user was there", app.waitFor(30_000) { reloaded() })
    }

    // "Your story is posted" shows once: not again when Android creates the activity again (font
    // size, language, a process kept), as it did for as long as the app ran.
    @Test
    fun aStoryPosted_isSaidOnce_notAgainWhenTheActivityIsCreatedAgain() {
        app.start()
        val said = string(R.string.story_posted)
        app.onActivity {
            Posting.started(it, Posting.Kind.STORY)
            Posting.ended(it, Posting.Kind.STORY, Posting.Outcome.POSTED, notify = false)
        }
        assertTrue("no \"Your story is posted\"", app.waitFor { app.textShown(said) })
        createAgain()
        assertFalse("\"Your story is posted\" said again by the activity created again",
            app.waitFor(5_000) { app.textShown(said) })
    }

    // A tap on "Your story is posted" (its notification): the user's own stories, in the layer.
    @Test
    fun aPostedStorysNotification_opensYourStoriesInTheLayer() {
        app.start()
        app.start(Posting.ACTION_VIEW_STORY)
        assertOwnStoriesOpen("the notification")
    }

    // Facebook's stories page in the layer (logged out here: its login page, the stories page in its address).
    private fun assertOwnStoriesOpen(by: String) = assertTrue("$by didn't open Facebook's stories page in the layer",
        app.waitFor(20_000) { app.layerWebView()?.let { decoded(app.url(it)).contains("/stories") } == true })

    // A feed post whose photos are still going up after Post (feed_posting.js, in the main view): the
    // app stays in the foreground with "Posting your post" until it's sent; a new page in the main
    // view takes the upload with it and ends that.
    @Test
    fun aFeedPostStillUploading_postsInTheForeground_untilItsSent() {
        app.start()
        // Its own address: the start page is at m.facebook.com/, and a second page there leaves
        // evaluateJavascript unanswered.
        app.loadPage("https://m.facebook.com/?n=1", PLAIN_PAGE)
        assertEquals("feed_posting.js isn't in the main view", "true", app.eval("!!window.__astryxFeedPosting"))
        fun report(state: String) =
            app.eval("window.AstryxPage.postMessage(JSON.stringify({ call: 'feedPosting', state: '$state' })); 1")

        report("posting")
        assertTrue("the posting notification never showed", app.waitFor { postingNotificationShows() })
        val postingText = string(R.string.post_posting)
        assertTrue("no posting bar over the page (PostingBar)", app.waitFor { app.textShown(postingText) })
        report("posted")
        assertTrue("the posting notification stayed after the post was sent", app.waitFor { !postingNotificationShows() })
        assertTrue({ "the app still has a posting after the post was sent (${Posting.current})" }, app.waitFor { Posting.current == null })
        assertTrue("the posting bar stayed after the post was sent", app.waitFor { !app.textShown(postingText) })

        report("posting")
        assertTrue(app.waitFor { postingNotificationShows() })
        app.loadPage("https://m.facebook.com/?n=2", PLAIN_PAGE)
        assertTrue("the posting notification stayed after its page went", app.waitFor { !postingNotificationShows() })
    }

    // A failed upload: Facebook's editor comes back (still the creator), kept out of sight until the
    // notification shows it again, for another try.
    @Test
    fun aStoryThatFailsToPost_isKept_forTheNotificationToShowAgain() {
        val layer = openCreator()
        setPosting(layer, true)
        assertTrue(app.waitFor { !app.layerOpen() && postingNotificationShows() })
        setPosting(layer, false)
        assertTrue("the posting notification stayed after the upload failed", app.waitFor { !postingNotificationShows() })
        // Back is the main view's (a page back, or leaving the app from the feed): the failed story
        // is kept meanwhile.
        app.pressBack()
        Thread.sleep(1000)
        tapPostingNotification()
        assertTrue("the notification didn't show the failed story", app.waitFor { app.layerOpen() })
        assertTrue("the failed story was dropped", app.layerWebView() === layer)
    }

    // The story creator's page preloads all its text-story backgrounds (16 MB): during a story
    // share they're answered empty while the shared files wait (StoryBackgrounds), then load as
    // usual (a text story made there afterwards). Create story on the feed loads them.
    @Test
    fun aStoryShare_skipsTheCreatorsBackgrounds_untilItsFilesAreTaken() {
        share("ShareToStory", photo("story.png"))
        assertOpens(ShareTarget.STORY, inLayer = true, path = "/stories/create")
        val layer = app.layerWebView()!!
        assertEquals("a background was loaded during the story share", 204, app.clientAnswer(layer, BACKGROUND)?.statusCode)
        assertEquals("other pictures were answered empty", null, app.clientAnswer(layer, PHOTO))
        ShareMediaQueue.clear()
        assertEquals("a background stayed empty once the files were taken", null, app.clientAnswer(layer, BACKGROUND))
    }

    @Test
    fun createStory_loadsTheCreatorsBackgrounds() {
        app.start()
        // As scripts.js's Create story does; asked again until the page (still loading) takes it.
        assertTrue("Create story never opened the creator", app.waitFor(20_000) {
            app.eval("window.AstryxPage && window.AstryxPage.postMessage(JSON.stringify({ call: 'layerUrl', url: '$STORY_CREATE_URL' })); 1")
            Thread.sleep(500)
            app.layerWebView() != null
        })
        assertEquals(null, app.clientAnswer(app.layerWebView()!!, BACKGROUND))
    }
}
