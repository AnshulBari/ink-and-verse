package me.anshulbari.inkandverse.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import me.anshulbari.inkandverse.data.backup.RestoreMode
import me.anshulbari.inkandverse.data.export.BackupFileNames

/**
 * Backup & restore in Settings. Files go wherever the writer picks in
 * the system file picker — the app has no storage permission and asks
 * for none. Restore validates the whole file first, then asks merge
 * or replace; replace asks twice.
 */
@Composable
internal fun BackupSection(
    state: BackupUiState,
    viewModel: SettingsViewModel,
) {
    val context = LocalContext.current

    val saveJson = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) viewModel.saveBackup(context, uri, zip = false)
    }
    val saveZip = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        if (uri != null) viewModel.saveBackup(context, uri, zip = true)
    }
    val openBackup = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.inspectRestore(context, uri)
    }

    SettingsSection(title = "Backup & restore") {
        NoteText(
            "A backup holds every writing (trash included), " +
                "collection, tag, fragment, remembered line, and " +
                "your appearance and typography settings. It is not " +
                "encrypted — keep it somewhere private. The app lock " +
                "is never part of a backup.",
        )
        ChoiceRow(
            label = "Save backup (ZIP)",
            value = if (state.busy) "Working…" else "Recommended",
            onClick = {
                saveZip.launch(
                    BackupFileNames.zip(System.currentTimeMillis()),
                )
            },
            enabled = !state.busy,
        )
        NoteText(
            "The ZIP also carries a readable Markdown copy of each " +
                "piece, so the archive is useful without the app.",
        )
        ChoiceRow(
            label = "Save backup (JSON)",
            value = "",
            onClick = {
                saveJson.launch(
                    BackupFileNames.json(System.currentTimeMillis()),
                )
            },
            enabled = !state.busy,
        )
        ChoiceRow(
            label = "Restore from backup",
            value = "",
            onClick = {
                // Backup files are often labelled octet-stream by
                // file managers; validation, not the picker, decides
                // whether a file is really a backup.
                openBackup.launch(arrayOf("*/*"))
            },
            enabled = !state.busy,
        )
        state.message?.let { message -> NoteText(message) }
    }

    state.pendingRestore?.let { pending ->
        RestoreDialog(
            pending = pending,
            onMerge = { viewModel.confirmRestore(RestoreMode.MERGE) },
            onReplace = { viewModel.confirmRestore(RestoreMode.REPLACE) },
            onDismiss = viewModel::dismissRestore,
        )
    }
}

@Composable
private fun RestoreDialog(
    pending: PendingRestore,
    onMerge: () -> Unit,
    onReplace: () -> Unit,
    onDismiss: () -> Unit,
) {
    var confirmingReplace by remember { mutableStateOf(false) }
    val exported = EXPORTED_FORMAT.format(
        Instant.ofEpochMilli(pending.exportedAt)
            .atZone(ZoneId.systemDefault()),
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (confirmingReplace) {
                    "Replace everything?"
                } else {
                    "Restore this backup?"
                },
            )
        },
        text = {
            Text(
                if (confirmingReplace) {
                    "Everything currently in Ink & Verse — writings, " +
                        "fragments, collections, tags, and remembered " +
                        "lines — will be removed and replaced by this " +
                        "backup, and its settings will be applied. " +
                        "This cannot be undone. If you have not saved " +
                        "a backup of the current library, cancel and " +
                        "do that first."
                } else {
                    "Backup from $exported: ${pending.writings} " +
                        "writings" +
                        (if (pending.trashed > 0) {
                            " (${pending.trashed} in the trash)"
                        } else {
                            ""
                        }) +
                        ", ${pending.fragments} fragments, " +
                        "${pending.collections} collections, " +
                        "${pending.rememberedLines} remembered lines." +
                        "\n\nMerge keeps everything on this device, " +
                        "adds what is missing, and takes the newer " +
                        "copy of anything in both. Replace makes the " +
                        "backup the whole library."
                },
            )
        },
        confirmButton = {
            if (confirmingReplace) {
                TextButton(onClick = onReplace) {
                    Text("Replace everything")
                }
            } else {
                TextButton(onClick = onMerge) { Text("Merge") }
            }
        },
        dismissButton = {
            if (confirmingReplace) {
                TextButton(onClick = { confirmingReplace = false }) {
                    Text("Back")
                }
            } else {
                TextButton(onClick = { confirmingReplace = true }) {
                    Text("Replace…")
                }
            }
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

private val EXPORTED_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMMM yyyy, HH:mm")
