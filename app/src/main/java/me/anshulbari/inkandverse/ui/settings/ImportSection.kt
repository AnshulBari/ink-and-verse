package me.anshulbari.inkandverse.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

/**
 * Import in Settings: pick one or more .txt/.md files and each becomes
 * a piece in the Library. Ink & Verse's own exports come back with
 * their type, collection, tags, and date; other files keep their words
 * exactly as written. The picker grants read access to just the
 * chosen files — the app asks for no storage permission.
 */
@Composable
internal fun ImportSection(state: ImportUiState, viewModel: SettingsViewModel) {
    val context = LocalContext.current
    val openFiles = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.importFiles(context, uris)
    }

    SettingsSection(title = "Import") {
        NoteText(
            "Bring pieces in from plain-text or Markdown files — " +
                "including ones exported from Ink & Verse, which " +
                "return with their type, collection, and tags. " +
                "Imported pieces land in the Library as drafts.",
        )
        ChoiceRow(
            label = "Import .txt or .md files",
            value = if (state.busy) "Working…" else "",
            onClick = {
                // File managers label Markdown inconsistently; the
                // parser, not the picker, decides what a file is.
                openFiles.launch(arrayOf("text/plain", "text/markdown", "text/*"))
            },
            enabled = !state.busy,
        )
        state.message?.let { message -> NoteText(message) }
    }
}
