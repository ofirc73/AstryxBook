// Astryxbook, 2027
package com.astryx.book.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

// Robolectric for org.json. What's asked, kept and shown: the app-level NewVersionNoticeTest.
@RunWith(RobolectricTestRunner::class)
class NewVersionTest {

    @Test
    fun aVersionIsNewer_byItsNumbers_notItsText() {
        listOf("1.68.1" to "1.68.0", "1.69.0" to "1.68.9", "2.0.0" to "1.99.99", "1.100.0" to "1.99.0", "v1.68.10" to "1.68.9")
            .forEach { (newer, older) ->
                assertTrue("$newer isn't newer than $older", NewVersion.isNewer(newer, older))
                assertFalse("$older is newer than $newer", NewVersion.isNewer(older, newer))
            }
        assertFalse(NewVersion.isNewer("v1.68.1", "1.68.1"))
    }

    @Test
    fun aVersionThatCantBeRead_isNeverNewer() {
        listOf(null, "", "nightly", "1.69", "1.69.0-beta", "1.69.0.1", "99999999999.0.0").forEach {
            assertFalse("$it", NewVersion.isNewer(it, "1.68.1"))
            assertFalse("than $it", NewVersion.isNewer("1.68.1", it))
        }
    }

    @Test
    fun gitHubIsAsked_atMostOnceADay() {
        val day = 24 * 60 * 60_000L
        assertTrue("never asked", NewVersion.isDue(null, day))
        assertFalse(NewVersion.isDue(askedAt = day, now = day + 1))
        assertFalse(NewVersion.isDue(askedAt = day, now = 2 * day - 1))
        assertTrue(NewVersion.isDue(askedAt = day, now = 2 * day))
        assertTrue("the clock set back", NewVersion.isDue(askedAt = 2 * day, now = day))
    }

    @Test
    fun eachRelease_isAnnouncedUntilClosed_andTheNextOneAgain() {
        fun announced(found: String?, closed: String?) = NewVersion.toAnnounce(found, closed, installed = "1.68.1")
        assertNull("nothing found yet", announced(null, null))
        assertNull("the installed one", announced("1.68.1", null))
        assertNull("an older one", announced("1.68.0", null))
        assertEquals("1.69.0", announced("1.69.0", null))
        assertNull("the one closed", announced("1.69.0", "1.69.0"))
        assertEquals("the next one", "1.69.1", announced("1.69.1", "1.69.0"))
        assertNull("older than the one closed (a release taken back)", announced("1.69.0", "1.69.1"))
    }

    @Test
    fun theTag_isReadFromGitHubsAnswer() {
        assertEquals("v1.68.1", NewVersion.tagIn("""{"tag_name": "v1.68.1", "name": "Astryxbook v1.68.1", "prerelease": false}"""))
        listOf("", "<html>", "[]", """{"message": "Not Found"}""").forEach { assertNull(it, NewVersion.tagIn(it)) }
        assertEquals("https://github.com/ofirc73/AstryxBook/releases/tag/v1.68.1", NewVersion.releaseUrl("1.68.1"))
    }

    @Test
    fun obtainium_isKnownByItsPackage() {
        listOf("dev.imranr.obtainium", "dev.imranr.obtainium.fdroid").forEach { assertTrue(it, NewVersion.isObtainium(it)) }
        listOf(null, "com.android.vending", "com.google.android.packageinstaller", "dev.imranr.obtainiumlike")
            .forEach { assertFalse("$it", NewVersion.isObtainium(it)) }
    }
}
