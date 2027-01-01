// Astryxbook, 2027
package com.astryx.book

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.astryx.book.utils.NewVersion
import com.eepiemi.materialbook.R
import com.eepiemi.materialbook.data.local.SettingsDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException
import java.net.UnknownHostException

/**
 * The "new version" notice in the app, GitHub's answer stood in for: shown for a newer release, its
 * button opens that release, closed it stays away until the next one, and nothing is asked with the
 * switch off. No live check: it's the app's own bar and GitHub's answer, not Facebook's page.
 */
@RunWith(AndroidJUnit4::class)
class NewVersionNoticeTest {

    private val app = AppHarness()
    private val settings = SettingsDataStore(app.context)
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val asksBefore = NewVersion.asks
    private val latestTagBefore = NewVersion.latestTag

    @Volatile
    private var asked = 0

    @Before
    fun setUp() {
        forget()
        NewVersion.asks = true
    }

    @After
    fun tearDown() {
        app.finish()
        NewVersion.asks = asksBefore
        NewVersion.latestTag = latestTagBefore
        forget()
    }

    private fun forget() = runBlocking {
        settings.setNewVersionNotice(null)
        settings.setNewVersionAskedAt(null)
        settings.setNewVersionFound(null)
        settings.setNewVersionClosed(null)
    }

    private fun gitHubSays(answer: () -> String?) {
        NewVersion.latestTag = { asked++; answer() }
    }

    private fun notice(version: String) = app.context.getString(R.string.new_version_out, version)
    private fun openPage() = app.startOnPage("https://m.facebook.com/groups/?n=1", "<html><body>A page<script>window.__testPage = true;</script></body></html>")
    private fun assertShown(version: String) =
        assertTrue({ "no notice of $version; ${app.screenState()}" }, app.waitFor { app.textShown(notice(version)) })
    private fun assertGone(version: String) =
        assertTrue("the notice of $version stayed", app.waitFor { !app.textShown(notice(version)) })

    // As after a day: due again, the app started anew.
    private fun nextDay() {
        app.finish()
        runBlocking { settings.setNewVersionAskedAt(1) }
        openPage()
    }

    @Test
    fun aNewerRelease_isAnnounced_andItsButtonOpensIt_once() {
        gitHubSays { "v99.0.0" }
        val opened = mutableListOf<String>()
        val browser = object : Instrumentation.ActivityMonitor() {
            override fun onStartActivity(intent: Intent): Instrumentation.ActivityResult? {
                if (intent.action != Intent.ACTION_VIEW) return null
                opened += intent.dataString.orEmpty()
                return Instrumentation.ActivityResult(Activity.RESULT_OK, null)
            }
        }
        instrumentation.addMonitor(browser)
        try {
            openPage()
            assertShown("99.0.0")
            assertTrue(app.tapText(app.context.getString(R.string.posting_view)))
            assertTrue("the release never opened", app.waitFor { opened.isNotEmpty() })
            assertEquals(listOf("https://github.com/ofirc73/AstryxBook/releases/tag/v99.0.0"), opened.toList())
            assertGone("99.0.0")
        } finally {
            instrumentation.removeMonitor(browser)
        }
    }

    @Test
    fun closed_itStaysAway_untilTheNextRelease() {
        gitHubSays { "v99.0.0" }
        openPage()
        assertShown("99.0.0")
        assertTrue(app.tapDescribed(app.context.getString(R.string.native_share_close)))
        assertGone("99.0.0")
        nextDay()
        assertTrue("GitHub wasn't asked the next day", app.waitFor { asked == 2 })
        Thread.sleep(1000)
        assertFalse("the closed notice came back", app.textShown(notice("99.0.0")))
        gitHubSays { "v99.0.1" }
        nextDay()
        assertShown("99.0.1")
    }

    @Test
    fun notClosed_itsThereAgain_withoutAskingAgain() {
        gitHubSays { "v99.0.0" }
        openPage()
        assertShown("99.0.0")
        app.finish()
        openPage()
        assertShown("99.0.0")
        assertEquals("GitHub was asked twice in a day", 1, asked)
    }

    @Test
    fun switchedOff_gitHubIsntAsked_andNothingShows() {
        gitHubSays { "v99.0.0" }
        runBlocking {
            settings.setNewVersionNotice(false)
            settings.setNewVersionFound("99.0.0")
        }
        openPage()
        Thread.sleep(2000)
        assertEquals("GitHub was asked with the switch off", 0, asked)
        assertFalse("a notice shows with the switch off", app.textShown(notice("99.0.0")))
        // Turned on with the app open, it works at once.
        runBlocking { settings.setNewVersionNotice(true) }
        assertShown("99.0.0")
    }

    @Test
    fun withoutAConnection_nothingShows_andTheNextStartAsksAgain() {
        gitHubSays { throw UnknownHostException("api.github.com") }
        openPage()
        assertTrue("GitHub wasn't asked", app.waitFor { asked == 1 })
        assertTrue("a day without a connection counted as asked", app.waitFor { askedAt() == null })
        app.finish()
        gitHubSays { "v99.0.0" }
        openPage()
        assertShown("99.0.0")
    }

    // A failed answer still told GitHub the address: it counts as the day's.
    @Test
    fun anAnswerThatFails_isntAskedForAgainThatDay() {
        gitHubSays { throw IOException("reset") }
        openPage()
        assertTrue("GitHub wasn't asked", app.waitFor { asked == 1 })
        app.finish()
        openPage()
        Thread.sleep(2000)
        assertEquals("GitHub was asked twice in a day", 1, asked)
        assertTrue("the day wasn't kept", askedAt() != null)
    }

    // Not only an IOException: some phones' per-app network blocking throws this from the DNS lookup.
    @Test
    fun aCheckThatBreaks_leavesTheAppRunning() {
        gitHubSays { throw SecurityException("Permission denied (missing INTERNET permission?)") }
        openPage()
        assertTrue("GitHub wasn't asked", app.waitFor { asked == 1 })
        Thread.sleep(1000)
        assertEquals("the page is gone", "true", app.eval("!!window.__testPage"))
    }

    private fun askedAt(): Long? = runBlocking { settings.newVersionAskedAt.first() }
}
