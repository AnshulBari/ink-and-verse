package me.anshulbari.inkandverse.ui.library

import me.anshulbari.inkandverse.ui.adaptive.adaptiveLayout

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import me.anshulbari.inkandverse.data.local.LibrarySort
import me.anshulbari.inkandverse.data.local.WritingStatus
import me.anshulbari.inkandverse.data.local.WritingType
import me.anshulbari.inkandverse.ui.theme.LiteraryThemes
import me.anshulbari.inkandverse.ui.theme.Spacing

/**
 * Sorting and the combinable filters in one sheet. Everything applies
 * live — the list behind the sheet is already re-sorted/filtered when
 * it closes — and the sort choice persists. Pinned pieces always
 * float first within whatever order is chosen.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun SortFilterSheet(
    state: LibraryUiState,
    viewModel: LibraryViewModel,
    onDismiss: () -> Unit,
) {
    val filters = state.filters
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = adaptiveLayout.pageMargin)
                .padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Sort & filter",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                if (!filters.isEmpty) {
                    TextButton(onClick = viewModel::clearFilters) {
                        Text("Clear all")
                    }
                }
                TextButton(onClick = onDismiss) { Text("Done") }
            }

            SheetSection("Sort by") {
                LibrarySort.entries.forEach { sort ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Spacing.minTouchTarget)
                            .clickable { viewModel.setSort(sort) }
                            .semantics {
                                selected = sort == state.sort
                                contentDescription = "Sort by ${sort.label}"
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = sort == state.sort,
                            onClick = { viewModel.setSort(sort) },
                        )
                        Text(
                            text = sort.label,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = Spacing.sm),
                        )
                    }
                }
                Text(
                    text = "Pinned pieces always come first.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SheetSection("Type") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    FilterChip(
                        selected = filters.type == null,
                        onClick = { viewModel.setFilterType(null) },
                        label = { Text("Any type") },
                    )
                    WritingType.entries.forEach { type ->
                        FilterChip(
                            selected = filters.type == type,
                            onClick = { viewModel.setFilterType(type) },
                            label = { Text(type.label) },
                        )
                    }
                }
            }

            SheetSection("Status") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    FilterChip(
                        selected = filters.status == null,
                        onClick = { viewModel.setFilterStatus(null) },
                        label = { Text("Any status") },
                    )
                    WritingStatus.entries.forEach { status ->
                        FilterChip(
                            selected = filters.status == status,
                            onClick = { viewModel.setFilterStatus(status) },
                            label = { Text(status.label) },
                        )
                    }
                }
            }

            if (state.collections.isNotEmpty()) {
                SheetSection("Collection") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        FilterChip(
                            selected = filters.collectionId == null,
                            onClick = { viewModel.setFilterCollection(null) },
                            label = { Text("Any shelf") },
                        )
                        state.collections.forEach { entry ->
                            FilterChip(
                                selected =
                                    filters.collectionId == entry.collection.id,
                                onClick = {
                                    viewModel.setFilterCollection(
                                        entry.collection.id,
                                    )
                                },
                                label = {
                                    Text(
                                        "${entry.collection.name} · " +
                                            entry.writingCount,
                                    )
                                },
                            )
                        }
                    }
                }
            }

            SheetSection("Theme") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    FilterChip(
                        selected = filters.themeId == null,
                        onClick = { viewModel.setFilterTheme(null) },
                        label = { Text("Any theme") },
                    )
                    LiteraryThemes.all.forEach { theme ->
                        FilterChip(
                            selected = filters.themeId == theme.id,
                            onClick = { viewModel.setFilterTheme(theme.id) },
                            label = { Text(theme.name) },
                        )
                    }
                }
            }

            if (state.tags.isNotEmpty()) {
                SheetSection("Tag") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        FilterChip(
                            selected = filters.tagId == null,
                            onClick = { viewModel.setFilterTag(null) },
                            label = { Text("Any tag") },
                        )
                        state.tags.forEach { entry ->
                            FilterChip(
                                selected = filters.tagId == entry.tag.id,
                                onClick = {
                                    viewModel.setFilterTag(entry.tag.id)
                                },
                                label = {
                                    Text(
                                        "#${entry.tag.name} · " +
                                            entry.writingCount,
                                    )
                                },
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Spacing.minTouchTarget),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Favorites only",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = filters.favoritesOnly ||
                        state.category.favoritesOnly,
                    onCheckedChange = viewModel::setFavoritesOnly,
                )
            }
        }
    }
}

@Composable
private fun SheetSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        content()
    }
}

/**
 * Long-press actions for one piece, export included.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WritingActionsSheet(
    writing: me.anshulbari.inkandverse.data.local.WritingEntity,
    onToggleFavorite: () -> Unit,
    onTogglePinned: () -> Unit,
    onMoveToCollection: () -> Unit,
    onChangeTheme: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = adaptiveLayout.pageMargin)
                .padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(
                text = writing.displayTitle,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(bottom = Spacing.sm),
            )
            ActionRow(
                if (writing.isFavorite) "Unfavorite" else "Favorite",
                onToggleFavorite,
            )
            ActionRow(
                if (writing.isPinned) "Unpin" else "Pin to top",
                onTogglePinned,
            )
            ActionRow("Move to collection", onMoveToCollection)
            ActionRow("Change theme", onChangeTheme)
            ActionRow("Export", onExport)
            ActionRow("Delete", onDelete)
        }
    }
}

/** Single-select shelf picker; "No shelf" un-shelves the piece. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MoveToCollectionSheet(
    writing: me.anshulbari.inkandverse.data.local.WritingEntity,
    collections: List<me.anshulbari.inkandverse.data.local.CollectionWithCount>,
    onPick: (Long?) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = adaptiveLayout.pageMargin)
                .padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(
                text = "Move to collection",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = "\u201C${writing.displayTitle}\u201D lives on " +
                    "one shelf at a time.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = Spacing.md),
            )
            ShelfRow(
                name = "No shelf",
                detail = "Keep it in the Library, un-shelved",
                selected = writing.collectionId == null,
                onClick = { onPick(null) },
            )
            collections.forEach { entry ->
                ShelfRow(
                    name = entry.collection.name,
                    detail = "${entry.writingCount} " +
                        if (entry.writingCount == 1) "piece" else "pieces",
                    selected = writing.collectionId == entry.collection.id,
                    onClick = { onPick(entry.collection.id) },
                )
            }
        }
    }
}

@Composable
private fun ActionRow(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Spacing.minTouchTarget)
            .clickable(onClick = onClick)
            .padding(vertical = Spacing.md),
    )
}

@Composable
private fun ShelfRow(
    name: String,
    detail: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Spacing.minTouchTarget)
            .clickable(onClick = onClick)
            .semantics {
                this.selected = selected
                contentDescription = "$name. $detail." +
                    if (selected) " Currently selected." else ""
            }
            .padding(vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Column(modifier = Modifier.padding(start = Spacing.sm)) {
            Text(name, style = MaterialTheme.typography.bodyLarge)
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Long-press actions for one shelf. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CollectionActionsSheet(
    entry: me.anshulbari.inkandverse.data.local.CollectionWithCount,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = adaptiveLayout.pageMargin)
                .padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(
                text = entry.collection.name,
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = "${entry.writingCount} " +
                    if (entry.writingCount == 1) "piece" else "pieces",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = Spacing.sm),
            )
            ActionRow("Rename collection", onRename)
            ActionRow("Delete collection", onDelete)
        }
    }
}

/** Create or rename a shelf: name, optional description. */
@Composable
internal fun CollectionEditorDialog(
    title: String,
    confirmLabel: String,
    initialName: String = "",
    initialDescription: String = "",
    onConfirm: (name: String, description: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initialName)
    }
    var description by remember { mutableStateOf(initialDescription)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name, description.ifBlank { null }) },
                enabled = name.isNotBlank(),
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

/**
 * Deleting a shelf never deletes writings — the confirmation says
 * so plainly, with the count that will be un-shelved.
 */
@Composable
internal fun DeleteCollectionDialog(
    entry: me.anshulbari.inkandverse.data.local.CollectionWithCount,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val count = entry.writingCount
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete \u201C${entry.collection.name}\u201D?") },
        text = {
            Text(
                when (count) {
                    0 -> "This shelf is empty. Deleting it removes " +
                        "only the shelf."
                    1 -> "The 1 piece on this shelf is kept and " +
                        "simply un-shelved. Nothing is deleted."
                    else -> "The $count pieces on this shelf are kept " +
                        "and simply un-shelved. Nothing is deleted."
                },
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Delete shelf") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Keep it") }
        },
    )
}
