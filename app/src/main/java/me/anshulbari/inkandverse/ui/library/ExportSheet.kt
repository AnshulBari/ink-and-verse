package me.anshulbari.inkandverse.ui.library

import me.anshulbari.inkandverse.ui.adaptive.adaptiveLayout

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.anshulbari.inkandverse.data.export.ExportFormat
import me.anshulbari.inkandverse.data.export.ShareExport
import me.anshulbari.inkandverse.data.export.WritingExport
import me.anshulbari.inkandverse.data.local.WritingEntity
import me.anshulbari.inkandverse.ui.theme.Spacing

/**
 * Export one piece: pick a format, then save it wherever the system
 * picker points or share it through another app. The body is carried
 * exactly as written in every format.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExportSheet(
    writing: WritingEntity,
    collectionName: String?,
    tagNames: List<String>,
    onDone: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var format by remember { mutableStateOf(ExportFormat.MARKDOWN) }
    var busy by remember { mutableStateOf(false) }

    fun saveTo(uri: Uri) {
        if (busy) return
        busy = true
        val chosen = format
        scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val bytes = ShareExport.bytesFor(
                        context, chosen, writing, collectionName, tagNames,
                    )
                    val stream = context.contentResolver
                        .openOutputStream(uri, "wt")
                        ?: error("The chosen location could not be opened.")
                    stream.use { it.write(bytes) }
                }
            }
            busy = false
            onDone(
                result.fold(
                    onSuccess = {
                        "Exported \"${writing.displayTitle}\" as " +
                            "${chosen.extension.uppercase()}."
                    },
                    onFailure = { error ->
                        "Export failed " +
                            "(${error.message ?: "unknown error"})."
                    },
                ),
            )
        }
    }

    val saveTxt = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ExportFormat.TXT.mimeType),
    ) { uri -> if (uri != null) saveTo(uri) }
    val saveMarkdown = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(
            ExportFormat.MARKDOWN.mimeType,
        ),
    ) { uri -> if (uri != null) saveTo(uri) }
    val savePdf = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ExportFormat.PDF.mimeType),
    ) { uri -> if (uri != null) saveTo(uri) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = adaptiveLayout.pageMargin)
                .padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(
                text = "Export \"${writing.displayTitle}\"",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(bottom = Spacing.sm),
            )
            ExportFormat.entries.forEach { entry ->
                TextButton(onClick = { format = entry }) {
                    Text(
                        text = (if (entry == format) "● " else "○ ") +
                            entry.label,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.md),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        scope.launch {
                            val result = runCatching {
                                withContext(Dispatchers.IO) {
                                    ShareExport.share(
                                        context, format, writing,
                                        collectionName, tagNames,
                                    )
                                }
                            }
                            if (result.isFailure) {
                                onDone(
                                    "Sharing failed (" +
                                        (result.exceptionOrNull()?.message
                                            ?: "unknown error") + ").",
                                )
                            } else {
                                onDismiss()
                            }
                        }
                    },
                ) { Text("Share") }
                TextButton(
                    enabled = !busy,
                    onClick = {
                        val name = WritingExport.fileName(writing, format)
                        when (format) {
                            ExportFormat.TXT -> saveTxt.launch(name)
                            ExportFormat.MARKDOWN ->
                                saveMarkdown.launch(name)
                            ExportFormat.PDF -> savePdf.launch(name)
                        }
                    },
                ) { Text(if (busy) "Exporting…" else "Save to file") }
            }
        }
    }
}
