package me.anshulbari.inkandverse.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockLogicTest {

    private val now = 1_800_000_000_000L

    private fun prefs(
        enabled: Boolean = true,
        timeout: AutoLockTimeout = AutoLockTimeout.ONE_MINUTE,
    ) = AppLockPreferences(enabled = enabled, timeout = timeout)

    @Test
    fun `cold start locks only when enabled`() {
        assertTrue(AppLockLogic.shouldLockOnColdStart(prefs()))
        assertFalse(
            AppLockLogic.shouldLockOnColdStart(prefs(enabled = false)),
        )
    }

    @Test
    fun `disabled lock never re-locks on resume`() {
        assertFalse(
            AppLockLogic.shouldLockOnResume(
                prefs(enabled = false),
                backgroundedAtMillis = now - 3_600_000,
                nowMillis = now,
            ),
        )
    }

    @Test
    fun `resume inside the timeout stays unlocked`() {
        assertFalse(
            AppLockLogic.shouldLockOnResume(
                prefs(),
                backgroundedAtMillis = now - 59_999,
                nowMillis = now,
            ),
        )
    }

    @Test
    fun `resume at or past the timeout locks`() {
        assertTrue(
            AppLockLogic.shouldLockOnResume(
                prefs(),
                backgroundedAtMillis = now - 60_000,
                nowMillis = now,
            ),
        )
        assertTrue(
            AppLockLogic.shouldLockOnResume(
                prefs(timeout = AutoLockTimeout.FIFTEEN_MINUTES),
                backgroundedAtMillis = now - 20 * 60_000,
                nowMillis = now,
            ),
        )
    }

    @Test
    fun `immediate timeout locks on any return`() {
        assertTrue(
            AppLockLogic.shouldLockOnResume(
                prefs(timeout = AutoLockTimeout.IMMEDIATELY),
                backgroundedAtMillis = now,
                nowMillis = now,
            ),
        )
    }

    @Test
    fun `only-on-restart never re-locks within a process`() {
        assertFalse(
            AppLockLogic.shouldLockOnResume(
                prefs(timeout = AutoLockTimeout.NEVER),
                backgroundedAtMillis = now - 86_400_000,
                nowMillis = now,
            ),
        )
        // …but a cold start still locks.
        assertTrue(
            AppLockLogic.shouldLockOnColdStart(
                prefs(timeout = AutoLockTimeout.NEVER),
            ),
        )
    }

    @Test
    fun `unknown background moment fails closed`() {
        assertTrue(
            AppLockLogic.shouldLockOnResume(
                prefs(),
                backgroundedAtMillis = null,
                nowMillis = now,
            ),
        )
    }

    @Test
    fun `clock moving backwards locks instead of trusting it`() {
        assertTrue(
            AppLockLogic.shouldLockOnResume(
                prefs(),
                backgroundedAtMillis = now + 60_000,
                nowMillis = now,
            ),
        )
    }
}
