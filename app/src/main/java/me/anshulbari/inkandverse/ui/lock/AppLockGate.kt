package me.anshulbari.inkandverse.ui.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import me.anshulbari.inkandverse.data.AppLockLogic
import me.anshulbari.inkandverse.data.AppLockPreferences

/**
 * Lock state for this process only. It deliberately lives in memory,
 * never in saved state or preferences: process death must re-lock,
 * while rotation (same process) must not.
 */
object AppLockSession {
    var unlocked by mutableStateOf(false)
    var backgroundedAtMillis: Long? = null

    /**
     * True while a system prompt is up. The credential prompt can stop
     * the activity; without this flag an "Immediately" timeout would
     * re-lock the app the moment the writer finished unlocking it.
     */
    var authenticating: Boolean = false

    fun markUnlocked() {
        unlocked = true
        backgroundedAtMillis = null
        authenticating = false
    }
}

/**
 * Wraps the whole app. Content stays composed under an opaque lock
 * screen so locking never throws away the editor's place, but it is
 * removed from the accessibility tree and covered against touches
 * while locked; MainActivity adds FLAG_SECURE so it also stays out
 * of the recents thumbnail and screenshots.
 *
 * [preferences] is null until DataStore answers — that brief moment
 * shows a blank themed surface rather than flashing the library
 * before knowing whether the lock is on.
 */
@Composable
fun AppLockGate(
    preferences: AppLockPreferences?,
    isChangingConfigurations: () -> Boolean,
    onDisableLock: () -> Unit,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val currentPreferences by rememberUpdatedState(preferences)
    val currentChanging by rememberUpdatedState(isChangingConfigurations)
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val locked = preferences != null &&
        AppLockLogic.shouldLockOnColdStart(preferences) &&
        !AppLockSession.unlocked

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            val prefs = currentPreferences ?: return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    if (AppLockSession.unlocked &&
                        !AppLockSession.authenticating &&
                        !currentChanging()
                    ) {
                        AppLockSession.backgroundedAtMillis =
                            System.currentTimeMillis()
                    }
                }
                Lifecycle.Event.ON_START -> {
                    if (AppLockSession.unlocked &&
                        !AppLockSession.authenticating &&
                        AppLockLogic.shouldLockOnResume(
                            prefs,
                            AppLockSession.backgroundedAtMillis,
                            System.currentTimeMillis(),
                        )
                    ) {
                        AppLockSession.unlocked = false
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun promptUnlock() {
        val activity = context.findFragmentActivity() ?: return
        AppLockSession.authenticating = true
        AppLockAuthenticator.authenticate(
            activity = activity,
            title = "Unlock Ink & Verse",
            subtitle = "Your writing stays on this device",
        ) { success, error ->
            if (success) {
                errorMessage = null
                AppLockSession.markUnlocked()
            } else {
                AppLockSession.authenticating = false
                errorMessage = error
            }
        }
    }

    // Ask as soon as the lock screen appears; cancelling leaves the
    // screen up with an Unlock button rather than re-prompting.
    LaunchedEffect(locked) {
        if (locked &&
            AppLockAuthenticator.availability(context) ==
            LockAvailability.AVAILABLE
        ) {
            promptUnlock()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (locked || preferences == null) {
                        Modifier.clearAndSetSemantics { }
                    } else {
                        Modifier
                    },
                ),
        ) {
            content()
        }
        if (preferences == null || locked) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .clickable(
                        interactionSource = remember {
                            MutableInteractionSource()
                        },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                if (locked) {
                    LockScreen(
                        availability = AppLockAuthenticator
                            .availability(context),
                        errorMessage = errorMessage,
                        onUnlock = ::promptUnlock,
                        onDisableLock = {
                            // Only reachable when no authenticator is
                            // enrolled any more; removing enrollment
                            // already required passing the device lock.
                            AppLockSession.markUnlocked()
                            onDisableLock()
                        },
                    )
                }
            }
        }
    }
}
