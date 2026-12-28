package me.anshulbari.inkandverse.ui.lock

import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/**
 * Whether this device can guard the app at all. The lock accepts a
 * strong biometric or the device credential (PIN/pattern/password),
 * so a phone with no fingerprint reader can still use it — only a
 * phone with no screen lock of any kind cannot.
 */
enum class LockAvailability(val message: String?) {
    AVAILABLE(null),
    NO_HARDWARE(
        "This device has no biometric hardware and no screen lock " +
            "to fall back on.",
    ),
    HARDWARE_UNAVAILABLE(
        "Biometric hardware is unavailable right now. " +
            "Try again in a moment.",
    ),
    NONE_ENROLLED(
        "Set up a fingerprint, face unlock, or a screen-lock PIN " +
            "in Android Settings first, then turn the app lock on.",
    ),
    SECURITY_UPDATE_REQUIRED(
        "A security update is required before biometrics can be used.",
    ),
    UNKNOWN("App lock is not available on this device."),
}

/**
 * Thin wrapper over [BiometricPrompt] so the lock gate and Settings
 * share one prompt configuration: strong biometric with device
 * credential fallback, exactly as the PRD specifies. Nothing here
 * leaves the device; Android owns the credential check.
 */
object AppLockAuthenticator {

    private const val AUTHENTICATORS = BIOMETRIC_STRONG or DEVICE_CREDENTIAL

    fun availability(context: Context): LockAvailability =
        when (BiometricManager.from(context).canAuthenticate(AUTHENTICATORS)) {
            BiometricManager.BIOMETRIC_SUCCESS -> LockAvailability.AVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE ->
                LockAvailability.NO_HARDWARE
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE ->
                LockAvailability.HARDWARE_UNAVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
                LockAvailability.NONE_ENROLLED
            BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED ->
                LockAvailability.SECURITY_UPDATE_REQUIRED
            else -> LockAvailability.UNKNOWN
        }

    /**
     * Shows the system prompt. [onResult] fires once: true on success,
     * false with the system's message on error or cancellation. A
     * single unrecognised finger does not fire it — the prompt stays
     * open for another try, as Android intends.
     */
    fun authenticate(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        onResult: (success: Boolean, errorMessage: String?) -> Unit,
    ) {
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(
                    result: BiometricPrompt.AuthenticationResult,
                ) {
                    onResult(true, null)
                }

                override fun onAuthenticationError(
                    errorCode: Int,
                    errString: CharSequence,
                ) {
                    onResult(false, errString.toString())
                }
            },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(AUTHENTICATORS)
            .setConfirmationRequired(false)
            .build()
        prompt.authenticate(info)
    }
}

/** The hosting activity, unwrapped from a Compose LocalContext. */
fun Context.findFragmentActivity(): FragmentActivity? {
    var context: Context? = this
    while (context is ContextWrapper) {
        if (context is FragmentActivity) return context
        context = context.baseContext
    }
    return context as? FragmentActivity
}
