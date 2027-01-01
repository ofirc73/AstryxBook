// Astryxbook, 2027
package com.astryx.book.ui.screens
import com.astryx.book.notifications.Posting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

// Robolectric: Posting starts and stops PostingService. On Android 14 notifications need a permission
// these tests don't have: none is built, whose text can't be read here.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FeedPostingTest {

    private val context = RuntimeEnvironment.getApplication()
    private val feedPosting = FeedPosting(context).apply { start = { Posting.started(context, Posting.Kind.POST) } }

    // The page's "posting" was on its way as the app closed (CI, 2027-01-01): with nothing left to
    // end it, the post stayed posting, and every later share waited, until the process ended.
    @Test
    fun aPostReportedOnceTheAppIsClosed_doesntStayPosting() {
        val starts = Posting.starts
        feedPosting.appClosed()
        feedPosting.on(null)
        assertNull("still posting with the app closed", Posting.current)
        // The share screen waits for its share to start posting.
        assertEquals("not counted as started", starts + 1, Posting.starts)
    }

    @Test
    fun aPostStillGoingAsTheAppCloses_ends() {
        feedPosting.on(null)
        assertEquals(Posting.Kind.POST, Posting.current)
        feedPosting.appClosed()
        assertNull(Posting.current)
    }
}
