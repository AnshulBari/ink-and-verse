package me.anshulbari.inkandverse.data

/**
 * How long Ink & Verse may sit in the background before it asks for
 * authentication again. [NEVER] still locks on a cold start — it only
 * spares the writer repeated prompts while switching apps in one
 * sitting.
 */
enum class AutoLockTimeout(val label: String, val millis: Long?) {
    IMMEDIATELY("Immediately", 0L),
    ONE_MINUTE("After 1 minute", 60_000L),
    FIVE_MINUTES("After 5 minutes", 5 * 60_000L),
    FIFTEEN_MINUTES("After 15 minutes", 15 * 60_000L),
    NEVER("Only on restart", null),
}

data class AppLockPreferences(
    val enabled: Boolean = false,
    val timeout: AutoLockTimeout = AutoLockTimeout.ONE_MINUTE,
)

/**
 * The lock decision, kept pure so it can be tested without a device.
 * The gate in MainActivity supplies the timestamps; this decides.
 */
object AppLockLogic {

    /** A fresh process always starts locked when the lock is on. */
    fun shouldLockOnColdStart(preferences: AppLockPreferences): Boolean =
        preferences.enabled

    /**
     * Whether returning to the foreground should demand authentication.
     * [backgroundedAtMillis] is when the app last left the foreground
     * after having been unlocked; null means that moment is unknown
     * (never unlocked in this process), which fails closed.
     */
    fun shouldLockOnResume(
        preferences: AppLockPreferences,
        backgroundedAtMillis: Long?,
        nowMillis: Long,
    ): Boolean {
        if (!preferences.enabled) return false
        val timeoutMillis = preferences.timeout.millis ?: return false
        if (backgroundedAtMillis == null) return true
        val elapsed = nowMillis - backgroundedAtMillis
        // A clock that moved backwards cannot prove the absence was
        // short, so it locks rather than trusting the arithmetic.
        if (elapsed < 0) return true
        return elapsed >= timeoutMillis
    }
}
