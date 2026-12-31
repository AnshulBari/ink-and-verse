package me.anshulbari.inkandverse.ui.lock

import me.anshulbari.inkandverse.ui.adaptive.adaptiveLayout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import me.anshulbari.inkandverse.ui.theme.Spacing

/**
 * The locked front door: the wordmark, one quiet line, and the way
 * in. No writing, titles, or counts are shown here — that is the
 * point of the lock.
 */
@Composable
fun LockScreen(
    availability: LockAvailability,
    errorMessage: String?,
    onUnlock: () -> Unit,
    onDisableLock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Scrollable and width-capped: landscape phones and large font
    // scales must never push the Unlock button off screen, and wide
    // windows get a centred column rather than stretched text.
    Box(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = adaptiveLayout.pageMargin),
        contentAlignment = Alignment.Center,
    ) {
    Column(
        modifier = Modifier
            .widthIn(max = 480.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(vertical = Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "Ink & Verse",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(Spacing.sm))
        Text(
            text = "Locked. Your pages are where you left them.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(Spacing.xl))

        when (availability) {
            LockAvailability.AVAILABLE -> {
                Button(onClick = onUnlock) {
                    Text("Unlock")
                }
                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(Spacing.md))
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            LockAvailability.NONE_ENROLLED,
            LockAvailability.NO_HARDWARE,
            -> {
                // The authenticator the lock relied on is gone, so the
                // prompt can never succeed. Changing enrollment already
                // required passing the device lock, so the honest way
                // out is to turn the app lock off, not to trap the
                // writer outside their own library.
                Text(
                    text = "This device no longer has a fingerprint, " +
                        "face unlock, or screen-lock PIN enrolled, so " +
                        "there is nothing to unlock with.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(Spacing.lg))
                Button(onClick = onDisableLock) {
                    Text("Turn off app lock and continue")
                }
            }
            else -> {
                Text(
                    text = availability.message
                        ?: "App lock is unavailable right now.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(Spacing.lg))
                TextButton(onClick = onUnlock) {
                    Text("Try again")
                }
            }
        }
    }
    }
}
