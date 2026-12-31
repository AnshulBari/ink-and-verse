package me.anshulbari.inkandverse.ui.home

import me.anshulbari.inkandverse.ui.adaptive.adaptiveLayout

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import me.anshulbari.inkandverse.data.AppContainer
import me.anshulbari.inkandverse.data.local.CollectionWithCount
import me.anshulbari.inkandverse.data.local.WritingEntity
import me.anshulbari.inkandverse.ui.theme.Spacing

/**
 * The journal front page, not a dashboard: greeting, the one prominent
 * New Writing action, Continue Writing, recent and favorite pieces,
 * collections, quick capture, and one quiet activity line. Sections
 * with nothing in them do not render at all.
 */
@Composable
fun HomeScreen(
    container: AppContainer,
    onOpenWriting: (Long) -> Unit,
    onSeeAllRecent: () -> Unit,
    onOpenCollection: (Long) -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.factory(container)),
) {
    val state by viewModel.uiState.collectAsState()
    val now = remember { System.currentTimeMillis() }
    var showTypePicker by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun deleteWithUndo(writing: WritingEntity) {
        viewModel.moveToTrash(writing)
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = "\u201C${writing.displayTitle}\u201D moved to trash.",
                actionLabel = "Undo",
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.restoreFromTrash(writing)
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .imePadding(),
        contentPadding = PaddingValues(
            start = adaptiveLayout.pageMargin,
            end = adaptiveLayout.pageMargin,
            top = Spacing.lg,
            bottom = Spacing.xl,
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        item {
            HomeTopBar(onSearch = onSearch, onSettings = onSettings)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(
                    text = HomeFormatting.greeting(now),
                    style = MaterialTheme.typography.headlineLarge,
                )
                Text(
                    text = HomeFormatting.dateLine(now),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            Button(
                onClick = { showTypePicker = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Spacing.xxxl),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text(
                    text = "New Writing",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = Spacing.sm),
                )
            }
        }

        if (state.isEmpty) {
            item {
                Text(
                    text = "Every piece deserves a place — including the " +
                        "unfinished ones.",
                    style = MaterialTheme.typography.bodyLarge,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        state.continueWriting?.let { draft ->
            item {
                ContinueWritingCard(
                    writing = draft,
                    nowMillis = now,
                    onClick = { onOpenWriting(draft.id) },
                )
            }
        }

        if (state.recent.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Recent",
                    actionLabel = "See all",
                    onAction = onSeeAllRecent,
                )
            }
            items(state.recent, key = { "recent-${it.id}" }) { writing ->
                WritingRow(
                    writing = writing,
                    nowMillis = now,
                    onClick = { onOpenWriting(writing.id) },
                    onToggleFavorite = {
                        viewModel.setFavorite(writing, !writing.isFavorite)
                    },
                    onTogglePinned = {
                        viewModel.setPinned(writing, !writing.isPinned)
                    },
                    onDelete = { deleteWithUndo(writing) },
                )
            }
        }

        if (state.favorites.isNotEmpty()) {
            item { SectionHeader(title = "Favorites") }
            items(state.favorites, key = { "favorite-${it.id}" }) { writing ->
                WritingRow(
                    writing = writing,
                    nowMillis = now,
                    onClick = { onOpenWriting(writing.id) },
                    onToggleFavorite = {
                        viewModel.setFavorite(writing, !writing.isFavorite)
                    },
                    onTogglePinned = {
                        viewModel.setPinned(writing, !writing.isPinned)
                    },
                    onDelete = { deleteWithUndo(writing) },
                )
            }
        }

        if (state.collections.isNotEmpty()) {
            item { SectionHeader(title = "Collections") }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    items(state.collections, key = { it.collection.id }) { entry ->
                        CollectionCard(
                            entry = entry,
                            onClick = { onOpenCollection(entry.collection.id) },
                        )
                    }
                }
            }
        }

        item {
            QuickCapture(
                onCapture = { text ->
                    viewModel.quickCapture(text) {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                "Caught. It's waiting in Fragments.",
                            )
                        }
                    }
                },
            )
        }

        if (!state.isEmpty && !state.isLoading) {
            item {
                Text(
                    text = HomeFormatting.activityLine(
                        piecesThisMonth = state.piecesThisMonth,
                        totalWords = state.totalWords,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    }

    if (showTypePicker) {
        TypePickerSheet(
            onDismiss = { showTypePicker = false },
            onPick = { type, customName ->
                showTypePicker = false
                viewModel.createWriting(type, customName, onOpenWriting)
            },
        )
    }
}

@Composable
private fun HomeTopBar(onSearch: () -> Unit, onSettings: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Ink & Verse",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onSearch) {
            Icon(Icons.Filled.Search, contentDescription = "Search")
        }
        IconButton(onClick = onSettings) {
            Icon(Icons.Filled.Settings, contentDescription = "Settings")
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f),
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@Composable
private fun ContinueWritingCard(
    writing: WritingEntity,
    nowMillis: Long,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Text(
                text = "CONTINUE WRITING",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = writing.displayTitle,
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val preview = HomeFormatting.openingLines(writing.body)
            if (preview.isNotBlank()) {
                Text(
                    text = preview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "${writing.typeLabel} · " +
                    HomeFormatting.editedAgo(writing.updatedAt, nowMillis),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun WritingRow(
    writing: WritingEntity,
    nowMillis: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onToggleFavorite: () -> Unit = {},
    onTogglePinned: () -> Unit = {},
    onDelete: () -> Unit = {},
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { menuExpanded = true },
                )
                .heightIn(min = Spacing.minTouchTarget)
                .padding(vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
            ) {
                Text(
                    text = writing.displayTitle,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val preview = HomeFormatting.openingLines(writing.body)
                if (preview.isNotBlank()) {
                    Text(
                        text = preview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "${writing.typeLabel} · " +
                        HomeFormatting.editedAgo(writing.updatedAt, nowMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (writing.isPinned) {
                Icon(
                    Icons.Filled.Star,
                    contentDescription = "Pinned",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            if (writing.isFavorite) {
                Icon(
                    Icons.Filled.Favorite,
                    contentDescription = "Favorite",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
        ) {
            DropdownMenuItem(
                text = {
                    Text(if (writing.isFavorite) "Unfavorite" else "Favorite")
                },
                onClick = {
                    menuExpanded = false
                    onToggleFavorite()
                },
            )
            DropdownMenuItem(
                text = { Text(if (writing.isPinned) "Unpin" else "Pin") },
                onClick = {
                    menuExpanded = false
                    onTogglePinned()
                },
            )
            DropdownMenuItem(
                text = { Text("Delete") },
                onClick = {
                    menuExpanded = false
                    onDelete()
                },
            )
        }
    }
}

@Composable
private fun CollectionCard(entry: CollectionWithCount, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(
                text = entry.collection.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 200.dp),
            )
            Text(
                text = "${entry.writingCount} " +
                    if (entry.writingCount == 1) "piece" else "pieces",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
