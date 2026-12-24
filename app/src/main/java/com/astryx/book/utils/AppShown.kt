package com.astryx.book.utils
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.selects.select
import kotlin.time.TimeSource

/**
 * Whether the app is on screen (MainActivity started), for the work only a page on screen does:
 * Facebook's story editor and its music search answer only while the app shows, and the app's own
 * steps that run its page scripts as pages load (Compose) are paused while it's away. A story of
 * several photos left in the middle (Home, the screen turned off) waits for the app to come back
 * rather than failing on a timeout that ran out while it was away (the phone, 2026-12-18: stories 2
 * and 3 never posted).
 */
object AppShown {
    private val state = MutableStateFlow(true)

    /** How many times the app has left the screen, for the process. */
    @Volatile
    var leaves = 0
        private set

    /** Whether the app is on screen now. */
    val shown: Boolean get() = state.value

    /** MainActivity started ([on]) or stopped. */
    fun set(on: Boolean) {
        if (!on && state.value) leaves++
        state.value = on
    }

    /** Returns once the app is on screen. */
    suspend fun await() {
        state.first { it }
    }

    /** [block]'s result, or null once it has run [ms] with the app on screen (time away not counted). */
    suspend fun <T> withShownTimeoutOrNull(ms: Long, block: suspend () -> T): T? = firstOrNull(stop = {
        var left = ms
        while (left > 0) {
            await()
            val from = TimeSource.Monotonic.markNow()
            kotlinx.coroutines.withTimeoutOrNull(left) { state.first { !it } }
            left -= from.elapsedNow().inWholeMilliseconds
        }
    }, block = block)
}

/** [block]'s result, or null as soon as [stop] returns first; the other is cancelled. */
suspend fun <T> firstOrNull(stop: suspend () -> Unit, block: suspend () -> T): T? = coroutineScope {
    val result = async { block() }
    val stopped = async { stop() }
    select<T?> {
        result.onAwait { it }
        stopped.onAwait { null }
    }.also { result.cancel(); stopped.cancel() }
}
