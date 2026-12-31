package com.astryx.book.notifications
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationManagerCompat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

// Robolectric: Posting starts and stops PostingService.
@RunWith(RobolectricTestRunner::class)
class PostingTest {

    private val context = RuntimeEnvironment.getApplication()

    @Test
    fun aStoryAndAPostTogether_showTheLatest_thenTheOneStillPosting() {
        Posting.started(context, Posting.Kind.STORY)
        Posting.started(context, Posting.Kind.POST)
        assertEquals(Posting.Kind.POST, Posting.showing())
        Posting.ended(context, Posting.Kind.POST, Posting.Outcome.POSTED, notify = false)
        assertEquals(Posting.Kind.STORY, Posting.showing())
        Posting.ended(context, Posting.Kind.STORY, Posting.Outcome.POSTED, notify = false)
        assertNull(Posting.showing())
    }

    // Notification channels came in Android 8 (Robolectric runs these at its lowest SDK otherwise).
    @Test
    @Config(sdk = [34])
    fun storiesAndPosts_notifyOnAChannelWithAnIconAndNoSound_replacingTheSilentOne() {
        // One channel for both kinds (Posting.builder): a story's posting shows the icon too.
        val notifications = NotificationManagerCompat.from(context)
        notifications.createNotificationChannel(
            NotificationChannelCompat.Builder("story_posting", NotificationManagerCompat.IMPORTANCE_LOW).setName("old").build()
        )
        Posting.createChannel(notifications, "Posting")
        val channel = notifications.getNotificationChannelCompat("posting")
        assertEquals(NotificationManagerCompat.IMPORTANCE_DEFAULT, channel?.importance)
        assertNull("it makes a sound", channel?.sound)
        assertFalse("it vibrates", channel!!.shouldVibrate())
        assertNull("the silent channel is still there", notifications.getNotificationChannelCompat("story_posting"))
    }

    @Test
    fun whatsPosting_andWhatWasPosted_areThereForTheScreen() {
        // PostingBar and PostedStoryEffects read them.
        Posting.started(context, Posting.Kind.STORY)
        assertEquals(Posting.Kind.STORY, Posting.current)
        Posting.ended(context, Posting.Kind.STORY, Posting.Outcome.POSTED, notify = false)
        assertNull(Posting.current)
        assertEquals(Posting.Kind.STORY, Posting.lastPosted?.kind)
        val posted = Posting.lastPosted
        // Interrupted isn't posted.
        Posting.started(context, Posting.Kind.POST)
        Posting.ended(context, Posting.Kind.POST, Posting.Outcome.INTERRUPTED, notify = false)
        assertEquals(posted, Posting.lastPosted)
    }

    // A creator gone while posting: the story may be up (it was on a phone, 2026-12-31), so a tap on
    // its notification opens the user's stories. A failed one's shows the creator, for another try.
    @Test
    fun aTapOnAStoryThatMayBePosted_opensYourStories() {
        assertEquals(Posting.ACTION_VIEW_STORY, Posting.tapAction(Posting.Kind.STORY, Posting.Outcome.INTERRUPTED))
        assertEquals(Posting.ACTION_VIEW_STORY, Posting.tapAction(Posting.Kind.STORY, Posting.Outcome.POSTED))
        assertEquals(Posting.ACTION_SHOW, Posting.tapAction(Posting.Kind.STORY, Posting.Outcome.FAILED))
        assertNull(Posting.tapAction(Posting.Kind.POST, Posting.Outcome.INTERRUPTED))
    }

    // How the app's process last ended, for the log: the case with no notification at all.
    @Test
    fun aProcessesEnd_isSaidWithWhatWasPosting_andNothingOfTheUsers() {
        assertEquals("ended 12-31 14:07:03: low memory, while a story was posting", exitLine("12-31 14:07:03", 3, "story"))
        assertEquals("ended 12-31 14:07:03: ended by the user or the system's settings", exitLine("12-31 14:07:03", 10, null))
        assertEquals("ended 12-31 14:07:03: reason 99", exitLine("12-31 14:07:03", 99, null))
        // WebView leaves its own there (its version and bytes), which isn't a story or post.
        assertEquals("ended 12-31 14:07:03: low memory", exitLine("12-31 14:07:03", 3, "159.0.8154.107\uFFFD77dcb4\u0007"))
    }

    @Test
    fun startedAgain_isStillOnce() {
        Posting.started(context, Posting.Kind.POST)
        Posting.started(context, Posting.Kind.POST)
        Posting.ended(context, Posting.Kind.POST, Posting.Outcome.FAILED, notify = false)
        assertNull(Posting.showing())
    }
}
