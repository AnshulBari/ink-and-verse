package me.anshulbari.inkandverse.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import java.util.Locale
import me.anshulbari.inkandverse.ui.theme.Spacing

/**
 * The foot of Settings: what is on the device, and what this app is.
 * Storage numbers come from the database itself, never estimates.
 */
@Composable
internal fun StorageAndAboutSection(storage: StorageInfo) {
    val context = LocalContext.current
    val versionName = remember {
        runCatching {
            context.packageManager
                .getPackageInfo(context.packageName, 0)
                .versionName
        }.getOrNull() ?: "—"
    }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
        SettingsSection(title = "Storage") {
            InfoRow("Library", storage.countsLine)
            InfoRow(
                "Words written",
                String.format(Locale.US, "%,d", storage.totalWords),
            )
            InfoRow("Database", formatBytes(storage.databaseBytes))
            NoteText(
                "Stored only in this app's private space on this " +
                    "device. Nothing is uploaded anywhere — there is " +
                    "nowhere for it to go.",
            )
        }
        SettingsSection(title = "About") {
            InfoRow("Ink & Verse", "Version $versionName")
            NoteText(
                "A quiet, offline home for poems, stories, and " +
                    "reflections. Set in Lora and Inter, both under " +
                    "the SIL Open Font License; the licence texts " +
                    "ship inside the app.",
            )
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
