// Astryxbook, 2026
package com.astryx.book.utils
import android.content.Context
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

/** Each share's copies in a folder of its own (withShareFolder), which goes with its share alone. */
@RunWith(RobolectricTestRunner::class)
class ShareFoldersTest {

    private val context: Context = RuntimeEnvironment.getApplication()

    @After
    fun tearDown() {
        ShareMediaQueue.clear()
        clearSharedMedia(context)
    }

    private fun copy(folder: File) = SharedFile(File(folder, "0_a.jpg").apply { writeText("a") }, "0_a.jpg", "image/jpeg")

    @Test
    fun aShareEnding_leavesTheOneStillBeingCopied() = runBlocking {
        lateinit var first: SharedFile
        withShareFolder(context) { first = copy(it); ShareMediaQueue.start(ShareTarget.FEED, listOf(first)) }
        assertTrue("the queue's copy is gone", first.file.exists())

        val ready = CompletableDeferred<Unit>()
        lateinit var second: SharedFile
        val copying = async {
            withShareFolder(context) {
                second = copy(it)
                ready.await()
                ShareMediaQueue.start(ShareTarget.FEED, listOf(second))
            }
        }
        yield()
        assertTrue("a new share deleted the copies of the one in the queue", first.file.exists())
        endShare(context)
        assertFalse("the ended share's copy stayed", first.file.exists())
        assertTrue("the ended share took the next one's copy", second.file.exists())
        ready.complete(Unit)
        copying.await()
        assertTrue(second.file.exists())
    }

    @Test
    fun aShareNothingTook_leavesNoFolder_norDoesOneFromAnEarlierRun() = runBlocking {
        val root = File(context.cacheDir, "shared_media")
        File(root, "earlier").mkdirs()
        File(root, "0_old.jpg").writeText("from a version with one folder for all")
        withShareFolder(context) { copy(it) }
        assertEquals(emptyList<String>(), root.list().orEmpty().toList())
    }
}
