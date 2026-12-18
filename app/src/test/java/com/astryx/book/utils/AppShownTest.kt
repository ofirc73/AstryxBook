package com.astryx.book.utils
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.TimeSource

class AppShownTest {

    @After
    fun tearDown() = AppShown.set(true)

    @Test
    fun aShownTimeout_endsAWaitOnScreen() = runBlocking {
        val started = TimeSource.Monotonic.markNow()
        assertNull(AppShown.withShownTimeoutOrNull(200) { CompletableDeferred<Unit>().await() })
        assertTrue("the timeout took ${started.elapsedNow()}", started.elapsedNow().inWholeMilliseconds in 200..1500)
    }

    // Time away isn't counted (a story share waits for the app to come back, the phone 2026-12-18).
    @Test
    fun aShownTimeout_doesntCountTimeAway() = runBlocking {
        val started = TimeSource.Monotonic.markNow()
        val waiting = async { AppShown.withShownTimeoutOrNull(300) { CompletableDeferred<Unit>().await() } }
        delay(100)
        AppShown.set(false)
        delay(600)
        assertTrue("the wait ended while the app was away", waiting.isActive)
        AppShown.set(true)
        assertNull(waiting.await())
        val took = started.elapsedNow().inWholeMilliseconds
        assertTrue("the wait took $took ms, not 300 ms on screen plus 600 away", took in 900..2500)
    }

    @Test
    fun aShownTimeout_givesTheResultThatComesFirst() = runBlocking {
        assertEquals("done", AppShown.withShownTimeoutOrNull(5_000) { delay(50); "done" })
    }

    @Test
    fun leavingTheScreen_isCounted() {
        val leaves = AppShown.leaves
        AppShown.set(false)
        AppShown.set(false)
        AppShown.set(true)
        assertEquals("a leave counted once, however often it's told", leaves + 1, AppShown.leaves)
    }
}
