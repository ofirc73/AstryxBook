package com.astryx.book.ui.screens
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.astryx.book.utils.ShareTarget
import com.astryx.book.utils.StoryMusic
import com.eepiemi.materialbook.R
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The share screen's music picker, composed alone, its songs given as the creator's page reports
 * them: the songs for the photo come a while after For you (its caption read, its tags' songs asked
 * for) and go above it. No live check for the list itself (the app's own screen); the live check
 * aStorysMusic_fromTheShareScreen_worksFacebooksMusicPanel covers the caption and the tags' songs.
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

    private fun songs(prefix: String, count: Int) = songs((1..count).map { prefix to it })

    // Songs by their list's prefix and number: "holiday1" is "holiday song 1".
    private fun songs(ids: List<Pair<String, Int>>) =
        JSONArray(ids.map { (prefix, n) -> JSONObject(mapOf("id" to "$prefix$n", "title" to "$prefix song $n", "artist" to "Artist", "durationMs" to 60_000)) })

    private fun showPicker() {
        val share = NativeShare(ShareTarget.STORY, emptyList()).apply { musicReady = true }
        compose.setContent { MusicPicker(share, MusicActions({}, {}, {}, {}, {}, {}, {})) }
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

    // The holidays' songs show at once, above For you; the photo's come in above them, and a song
    // in both shows once, under the photo.
    @Test
    fun theHolidaysSongs_showFirst_thenThePhotosAboveThem() {
        StoryMusic.onSongs("", songs("you", 20))
        StoryMusic.onSongs(StoryMusic.HOLIDAY, songs("holiday", 4))
        showPicker()
        compose.onNodeWithTag("musicForHoliday").assertIsDisplayed()
        compose.onNodeWithText("holiday song 1").assertIsDisplayed()
        StoryMusic.onSongs(StoryMusic.PHOTO, songs(listOf("photo" to 1, "photo" to 2, "holiday" to 1)))
        compose.onNodeWithTag("musicForPhoto").assertIsDisplayed()
        compose.onNodeWithText("photo song 1").assertIsDisplayed()
        compose.onAllNodesWithText("holiday song 1").assertCountEquals(1)
        compose.onNodeWithTag("musicForHoliday").assertExists()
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
}
