// Astryxbook, 2027
package com.astryx.book.utils

import android.content.Context
import android.os.Build
import android.util.Log
import com.eepiemi.materialbook.BuildConfig
import com.eepiemi.materialbook.data.local.SettingsDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.UnknownHostException

private const val TAG = "Astryxbook"
private const val API_HOST = "api.github.com"

// GitHub's "latest" leaves out drafts and prereleases.
private const val LATEST_RELEASE_URL = "https://$API_HOST/repos/ofirc73/AstryxBook/releases/latest"

// GitHub wants a User-Agent, and Android's own names the phone's model: only the app's name goes.
private val HEADERS = mapOf("User-Agent" to "Astryxbook", "Accept" to "application/vnd.github+json")

private const val OBTAINIUM = "dev.imranr.obtainium"
private val VERSION = Regex("""v?(\d{1,6})\.(\d{1,6})\.(\d{1,6})""")

/**
 * The "new version" notice (NewVersionNotice shows it): with its switch on, the app asks GitHub at
 * most once a day, as it comes on screen, for its latest release. Each release newer than the
 * installed one is announced once: closed or opened, the notice stays away until the next release.
 */
object NewVersion {
    private const val EVERY_MS = 24 * 60 * 60_000L

    /** Off in debug builds: GitHub's releases don't update them (another app id), and their version is older than any. Tests turn it on. */
    @Volatile
    var asks = !BuildConfig.DEBUG

    /** The latest release's tag, from GitHub (tests stand in for it). */
    @Volatile
    var latestTag: () -> String? = ::askGitHub

    private fun numbers(version: String?): List<Int>? =
        VERSION.matchEntire(version.orEmpty())?.groupValues?.drop(1)?.map { it.toInt() }

    /** Whether [version] ("v1.69.0", "1.69.0") is newer than [than]; false when either can't be read. */
    fun isNewer(version: String?, than: String?): Boolean {
        val a = numbers(version) ?: return false
        val b = numbers(than) ?: return false
        return a.zip(b).firstOrNull { (x, y) -> x != y }?.let { (x, y) -> x > y } ?: false
    }

    /** Whether a day has passed since GitHub was asked at [askedAt] (also when the clock was set back). */
    fun isDue(askedAt: Long?, now: Long): Boolean = askedAt == null || now < askedAt || now - askedAt >= EVERY_MS

    /** The version to announce: the one [found] on GitHub, if it's newer than [installed] and than the one last [closed]. */
    fun toAnnounce(found: String?, closed: String?, installed: String = BuildConfig.VERSION_NAME): String? =
        found?.takeIf { isNewer(it, installed) && (closed == null || isNewer(it, closed)) }

    /** The page of [version]'s release, where its APK is. */
    fun releaseUrl(version: String): String = "https://github.com/ofirc73/AstryxBook/releases/tag/v$version"

    /** The release's tag in GitHub's answer, or null. */
    fun tagIn(answer: String): String? = runCatching { JSONObject(answer).getString("tag_name") }.getOrNull()

    private fun askGitHub(): String? {
        val connection = openFacebookPage(LATEST_RELEASE_URL, HEADERS) { it == API_HOST } ?: return null
        try {
            if (connection.responseCode != 200) {
                Log.w(TAG, "New version: GitHub answered ${connection.responseCode}")
                return null
            }
            return tagIn(connection.inputStream.bufferedReader().use { it.readText() })
        } finally {
            connection.disconnect()
        }
    }

    /**
     * Asks GitHub, unless it was asked within the last day, and keeps what it found in [settings].
     * Shows nothing when it fails, whatever the failure: it runs from the screen, where an exception
     * would take the app down. Not stopped halfway by the app leaving the screen: the day's answer
     * would be lost.
     */
    suspend fun askIfDue(settings: SettingsDataStore) = withContext(NonCancellable + Dispatchers.IO) {
        try {
            ask(settings)
        } catch (e: Exception) {
            Log.w(TAG, "New version: the check failed", e)
        }
    }

    private suspend fun ask(settings: SettingsDataStore) {
        val askedAt = settings.newVersionAskedAt.first()
        val now = System.currentTimeMillis()
        if (!asks || !isDue(askedAt, now)) return
        // Kept before asking: an answer that never comes counts as the day's too.
        settings.setNewVersionAskedAt(now)
        val tag = try {
            latestTag()
        } catch (e: IOException) {
            Log.d(TAG, "New version: GitHub couldn't be asked (${e.javaClass.simpleName})")
            // No connection: GitHub was never reached, so the next start may ask.
            if (e is UnknownHostException || e is ConnectException) settings.setNewVersionAskedAt(askedAt)
            return
        }
        val version = numbers(tag)?.joinToString(".")
        Log.d(TAG, "New version: GitHub's latest is ${version ?: "unknown"}, installed ${BuildConfig.VERSION_NAME}")
        if (version != null) settings.setNewVersionFound(version)
    }

    /** Whether [installer], the app Android says installed this one, is Obtainium (or its F-Droid build). */
    fun isObtainium(installer: String?): Boolean =
        installer == OBTAINIUM || installer?.startsWith("$OBTAINIUM.") == true

    /** Whether the notice is on until the user sets its switch: yes, but where Obtainium installed the app it does the telling. */
    fun isOnByDefault(context: Context): Boolean = !isObtainium(
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.packageManager.getInstallSourceInfo(context.packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getInstallerPackageName(context.packageName)
            }
        }.getOrNull()
    )
}
