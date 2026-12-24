package com.astryx.book.ui.screens
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.astryx.book.utils.ShareTarget
import com.astryx.book.utils.StoryMusic
import com.eepiemi.materialbook.R
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The share screen's music picker, composed alone, its songs given as the creator's page reports
 * them: the songs for the photo come a while after For you (its caption read, its tags' songs asked
 * for) and go above it. No live check for the list itself (the app's own screen); the live check
 * aStorysMusic_fromTheShareScreen_worksFacebooksMusicPanel covers the caption and the tags' songs.
 * The slow message has none either: a live check can't make the connection weak.
 */
@RunWith(AndroidJUnit4::class)
class MusicPickerTest {

    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun setUp() = StoryMusic.clear()

    @After
    fun tearDown() = StoryMusic.clear()

    private fun songs(prefix: String, count: Int) =
        JSONArray((1..count).map { JSONObject(mapOf("id" to "$prefix$it", "title" to "$prefix song $it", "artist" to "Artist", "durationMs" to 60_000)) })

    private fun showPicker(share: NativeShare = NativeShare(ShareTarget.STORY, emptyList()).apply { musicReady = true }, again: () -> Unit = {}) {
        compose.setContent { MusicPicker(share, MusicActions({}, {}, {}, {}, {}, {}, {}, again)) }
    }

    // Shown on For you, which was at the top: the list shows them there (a list keeps its first row
    // in place, and the photo's songs came in above it out of sight, seen on the emulator 2026-12-10).
    @Test
    fun thePhotosSongs_comeInAboveForYou_inSight() {
        StoryMusic.onSongs("", songs("you", 20))
        showPicker()
        compose.onNodeWithText(context.getString(R.string.native_share_music_for_you)).assertIsDisplayed()
        StoryMusic.onSongs(StoryMusic.PHOTO, songs("photo", 6))
        compose.onNodeWithTag("musicForPhoto").assertIsDisplayed()
        compose.onNodeWithText("photo song 1").assertIsDisplayed()
    }

    // Scrolled down For you: the list stays where the user is.
    @Test
    fun thePhotosSongs_leaveAScrolledListWhereItIs() {
        StoryMusic.onSongs("", songs("you", 20))
        showPicker()
        compose.onNodeWithTag("musicSongs").performScrollToIndex(15)
        StoryMusic.onSongs(StoryMusic.PHOTO, songs("photo", 6))
        compose.waitForIdle()
        compose.onAllNodesWithTag("musicForPhoto").assertCountEquals(0)
        compose.onNodeWithText("you song 15").assertIsDisplayed()
    }

    // While the panel opens, the picker says which step it waits on: the photo going to Facebook's
    // editor, then the music opening there.
    @Test
    fun whileThePanelOpens_thePickerSaysWhichStepItWaitsOn() {
        val share = NativeShare(ShareTarget.STORY, emptyList()).apply { musicReady = false }
        showPicker(share)
        compose.onNodeWithText(context.getString(R.string.native_share_music_preparing)).assertIsDisplayed()
        share.musicOpening = true
        compose.onNodeWithText(context.getString(R.string.native_share_music_opening)).assertIsDisplayed()
    }

    // Facebook's music panel didn't open in time (a weak connection, NativeShareController's
    // musicOpenMs): the picker says it's slow, and Try again asks for it anew.
    @Test
    fun aPanelThatDidntOpenInTime_isSaidToBeSlow_andTryAgainAsksAgain() {
        var asked = 0
        val share = NativeShare(ShareTarget.STORY, emptyList()).apply { musicReady = null; musicSlow = true; musicOnWeakConnection = true }
        showPicker(share) { asked++ }
        compose.onNodeWithText(context.getString(R.string.native_share_music_slow)).assertIsDisplayed()
        compose.onNodeWithTag("musicAgain").assertIsDisplayed().performClick()
        assertEquals(1, asked)
        // Android's readings showed no weak connection: Facebook's music is said to take too long, and
        // the connection isn't blamed.
        share.musicOnWeakConnection = false
        compose.onNodeWithText(context.getString(R.string.native_share_music_slow_facebook)).assertIsDisplayed()
        compose.onNodeWithTag("musicAgain").assertIsDisplayed()
    }
}
