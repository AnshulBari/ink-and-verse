package me.anshulbari.inkandverse.ui.trash

import me.anshulbari.inkandverse.ui.adaptive.adaptiveLayout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.viewmodel.compose.viewModel
import me.anshulbari.inkandverse.data.AppContainer
import me.anshulbari.inkandverse.data.local.WritingEntity
import me.anshulbari.inkandverse.ui.theme.Spacing

/**
 * Trash, reached from Settings. A piece here is out of the Library,
 * Archive, and search, but nothing is gone yet: restore puts it back
 * exactly where it was, and only the 30-day purge, "Delete forever",
 * or "Empty trash" — the last two always confirmed — end it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashScreen(
    container: AppContainer,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: TrashViewModel = viewModel(
        factory = TrashViewModel.factory(container),
    )
    val state by viewModel.uiState.collectAsState()
    var pendingDelete by remember { mutableStateOf<WritingEntity?>(null) }
    var confirmingEmpty by remember { mutableStateOf(false) }
    // One "now" per visit: the day counts should not tick mid-read.
    val now = remember { System.currentTimeMillis() }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Trash", style = MaterialTheme.typography.titleLarge) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                    )
                }
            },
            actions = {
                if (state.trashed.isNotEmpty()) {
                    TextButton(onClick = { confirmingEmpty = true }) {
                        Text("Empty trash")
                    }
                }
            },
        )
        when {
            state.isLoading -> Unit
            state.trashed.isEmpty() -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = adaptiveLayout.pageMargin,
                        vertical = Spacing.xl,
                    ),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    "Nothing here. Pieces you move to the trash wait " +
                        "here for 30 days before they are removed, " +
                        "and can be restored any time until then.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = adaptiveLayout.pageMargin,
                    end = adaptiveLayout.pageMargin,
                    top = Spacing.lg,
                    bottom = Spacing.xxl,
                ),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                item {
                    Text(
                        "Restorable for 30 days after being moved here, " +
                            "then removed for good.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(state.trashed, key = { it.id }) { writing ->
                    TrashRow(
                        writing = writing,
                        now = now,
                        onRestore = { viewModel.restore(writing) },
                        onDeleteForever = { pendingDelete = writing },
                    )
                }
            }
        }
    }

    pendingDelete?.let { writing ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete forever?") },
            text = {
                Text(
                    "“${writing.displayTitle}” will be permanently " +
                        "deleted. This cannot be undone.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteForever(writing)
                        pendingDelete = null
                    },
                ) { Text("Delete forever") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Keep")
                }
            },
        )
    }
    if (confirmingEmpty) {
        AlertDialog(
            onDismissRequest = { confirmingEmpty = false },
            title = { Text("Empty the trash?") },
            text = {
                Text(
                    "Every piece in the trash will be permanently " +
                        "deleted. This cannot be undone.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.emptyTrash()
                        confirmingEmpty = false
                    },
                ) { Text("Empty trash") }
            },
            dismissButton = {
                TextButton(onClick = { confirmingEmpty = false }) {
                    Text("Keep")
                }
            },
        )
    }
}

@Composable
private fun TrashRow(
    writing: WritingEntity,
    now: Long,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(
                writing.displayTitle,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val deletedAt = writing.deletedAt
            Text(
                buildString {
                    append(writing.typeLabel)
                    append(" · ")
                    append(
                        if (deletedAt != null) {
                            TrashState.remainingLabel(deletedAt, now)
                        } else {
                            "In the trash"
                        },
                    )
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (writing.body.isNotBlank()) {
                Text(
                    writing.body.trim(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row {
                TextButton(onClick = onRestore) { Text("Restore") }
                TextButton(onClick = onDeleteForever) {
                    Text("Delete forever")
                }
            }
        }
    }
}
