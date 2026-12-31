// Astryxbook, 2026
package com.astryx.book.notifications

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * How the app's process last ended, in the log at the next start: a story or post still uploading
 * went with it, and nothing could say so then (a posting's end is only noticed while the process
 * runs). Android keeps the ends since Android 11; before that nothing is logged.
 */
fun logLastExits(context: Context) {
    if (logged || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
    logged = true
    runCatching {
        val time = SimpleDateFormat("MM-dd HH:mm:ss", Locale.ROOT)
        // A few: the process may have run for the notifications job since the one that was posting.
        context.getSystemService(ActivityManager::class.java)
            .getHistoricalProcessExitReasons(context.packageName, 0, EXITS)
            .filter { it.processName == context.packageName }
            .forEach { exit ->
                val left = exit.processStateSummary?.toString(Charsets.UTF_8)
                Log.i(TAG, "App: its process ${exitLine(time.format(Date(exit.timestamp)), exit.reason, left)}")
            }
    }.onFailure { Log.w(TAG, "App: how its process ended can't be read", it) }
}

/** Leaves with Android what's [posting] now, for [logLastExits] should the process end meanwhile. */
internal fun markPosting(context: Context, posting: Posting.Kind?) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
    runCatching {
        context.getSystemService(ActivityManager::class.java)
            .setProcessStateSummary(posting?.said?.toByteArray())
    }.onFailure { Log.w(TAG, "Posting: not marked for the process's end", it) }
}

/**
 * One end's log line: [at], Android's [reason], and what was posting if the process [left] word of
 * it ([markPosting]). WebView leaves its own there (its version and bytes), which says nothing of it.
 */
internal fun exitLine(at: String, reason: Int, left: String?): String =
    "ended $at: ${REASONS[reason] ?: "reason $reason"}" +
        Posting.Kind.entries.firstOrNull { it.said == left }?.let { ", while a ${it.said} was posting" }.orEmpty()

private val Posting.Kind.said get() = name.lowercase()

private const val TAG = "Astryxbook"
private const val EXITS = 5
private var logged = false

// ApplicationExitInfo.REASON_*: constants, so read without Android 11.
private val REASONS = mapOf(
    ApplicationExitInfo.REASON_EXIT_SELF to "it ended itself",
    ApplicationExitInfo.REASON_SIGNALED to "killed by a signal",
    ApplicationExitInfo.REASON_LOW_MEMORY to "low memory",
    ApplicationExitInfo.REASON_CRASH to "a crash",
    ApplicationExitInfo.REASON_CRASH_NATIVE to "a native crash",
    ApplicationExitInfo.REASON_ANR to "it didn't respond",
    ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE to "it used too much",
    ApplicationExitInfo.REASON_USER_REQUESTED to "ended by the user or the system's settings",
    ApplicationExitInfo.REASON_USER_STOPPED to "its user was stopped",
    ApplicationExitInfo.REASON_DEPENDENCY_DIED to "something it depends on ended",
    ApplicationExitInfo.REASON_OTHER to "Android ended it",
)
