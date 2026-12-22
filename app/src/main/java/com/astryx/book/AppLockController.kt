package com.astryx.book
import android.os.SystemClock
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.astryx.book.utils.AppLock
import com.astryx.book.utils.canUseAppLock
import com.astryx.book.utils.isAppLockEnabled
import com.astryx.book.utils.shouldLockOnReturn
import com.eepiemi.materialbook.R

/**
 * Whether app lock covers the app (provided by MainActivity). What the lock screen can't cover, a
 * dialog's own window, reads it to close itself when the app locks.
 */
val LocalAppLocked = compositionLocalOf { false }

/**
 * App lock for [activity]. While locked, AppLockScreen covers the page and the system prompt asks
 * for the fingerprint/face or the screen lock. The page keeps running underneath (PiP and
 * lock-screen audio are unaffected). Locks on every cold start, and on coming back after being
 * out of sight for the setting's grace period (see shouldLockOnReturn). [mode] is the setting
 * (AppLock).
 */
class AppLockController(private val activity: FragmentActivity, private val mode: () -> String) {

    var isLocked by mutableStateOf(false)
        private set

    // When the activity was last stopped, on the monotonic clock; null while visible.
    private var hiddenAt: Long? = null
    // The screen turned off with "Lock when the screen turns off" on (MainActivity's
    // screenOffReceiver).
    var lockOnNextStart = false
    // The prompt is up: the stop/start it can cause doesn't count as leaving the app.
    private var isAuthenticating = false
    private lateinit var biometricPrompt: BiometricPrompt

    /** From the activity's onCreate: sets up the prompt and locks a cold start. */
    fun onCreate() {
        biometricPrompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    isAuthenticating = false
                    isLocked = false
                }

                // Cancelled or failed for good: stay locked; AppLockScreen's button retries.
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    isAuthenticating = false
                }
            }
        )
        lockIfEnabled()
    }

    private fun lockIfEnabled() {
        if (isAppLockEnabled(mode()) && canUseAppLock(activity)) isLocked = true
    }

    fun authenticate() {
        if (!isLocked || isAuthenticating) return
        // The screen lock was removed since the app locked: nothing could unlock it.
        if (!canUseAppLock(activity)) {
            isLocked = false
            return
        }
        isAuthenticating = true
        val title = activity.getString(R.string.app_lock_prompt_title, activity.getString(R.string.app_name))
        biometricPrompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setAllowedAuthenticators(AppLock.AUTHENTICATORS)
                .build()
        )
    }

    /** From onStart: locks again after the grace period, or after the screen went off. */
    fun onStart() {
        if (!isAuthenticating && (lockOnNextStart ||
                shouldLockOnReturn(mode(), hiddenAt, SystemClock.elapsedRealtime()))
        ) {
            lockIfEnabled()
        }
        hiddenAt = null
        lockOnNextStart = false
    }

    /** From onResume: asks right away while locked (not in PiP, where nothing can be asked). */
    fun onResume(isInPictureInPictureMode: Boolean) {
        if (isLocked && !isInPictureInPictureMode) authenticate()
    }

    /** From onStop: the app went out of sight (not for the prompt or a configuration change). */
    fun onStop(isChangingConfigurations: Boolean) {
        if (!isAuthenticating && !isChangingConfigurations) hiddenAt = SystemClock.elapsedRealtime()
    }
}
