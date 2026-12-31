package me.anshulbari.inkandverse.ui.library

import me.anshulbari.inkandverse.ui.adaptive.adaptiveLayout

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import me.anshulbari.inkandverse.data.AppContainer
import me.anshulbari.inkandverse.data.LibraryViewMode
import me.anshulbari.inkandverse.data.local.CollectionWithCount
import me.anshulbari.inkandverse.data.local.WritingEntity
import me.anshulbari.inkandverse.data.local.WritingType
import me.anshulbari.inkandverse.ui.home.TypePickerSheet
import me.anshulbari.inkandverse.ui.theme.LiteraryTheme
import me.anshulbari.inkandverse.ui.theme.LiteraryThemes
import me.anshulbari.inkandverse.ui.theme.Spacing
import me.anshulbari.inkandverse.ui.theme.ThemeLevel
import me.anshulbari.inkandverse.ui.theme.ThemePickerSheet

/**
 * Everything written, findable: category chips, collection shelves,
 * combinable filters, sorting, list/grid. Tapping a piece opens the
 * Editor for drafts and Reading for completed pieces by default
 * (a Settings preference). See docs/UI_UX_SPEC.md, Library.
 */
@Composable
fun LibraryScreen(
    container: AppContainer,
    appTheme: LiteraryTheme,
    initialCollectionId: Long?,
    initialTagId: Long? = null,
    onOpenEditor: (Long) -> Unit,
    onOpenReading: (Long) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = viewModel(
        factory = LibraryViewModel.factory(
            container,
            initialCollectionId,
            initialTagId,
        ),
    ),
) {
    val state by viewModel.uiState.collectAsState()
    val message by viewModel.message.collectAsState()
    val now = remember { System.currentTimeMillis() }
    val snackbarHostState = remember { SnackbarHostState() }
    var showSortFilter by remember { mutableStateOf(false) }
    var actionWriting by remember { mutableStateOf<WritingEntity?>(null) }
    var moveWriting by remember { mutableStateOf<WritingEntity?>(null) }
    var themeWriting by remember { mutableStateOf<WritingEntity?>(null) }
    var exportWriting by remember { mutableStateOf<WritingEntity?>(null) }
    var showCreateCollection by remember { mutableStateOf(false) }
    var showTypePicker by remember { mutableStateOf(false) }
    var collectionMenu by remember {
        mutableStateOf<CollectionWithCount?>(null)
    }
    var renameCollection by remember {
        mutableStateOf<CollectionWithCount?>(null)
    }
    var deleteCollection by remember {
        mutableStateOf<CollectionWithCount?>(null)
    }
    val scope = rememberCoroutineScope()

    // Arriving from a Home collection card filters to that shelf,
    // even when this tab's state was kept from an earlier visit.
    LaunchedEffect(initialCollectionId) {
        viewModel.applyCollectionFilter(initialCollectionId)
    }
    LaunchedEffect(initialTagId) {
        viewModel.applyTagFilter(initialTagId)
    }
    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    fun open(writingId: Long) {
        val writing = state.writings.firstOrNull { it.id == writingId }
            ?: return
        when (LibraryLogic.openTarget(writing, state.openTapDefault)) {
            LibraryLogic.OpenTarget.EDITOR -> onOpenEditor(writingId)
            LibraryLogic.OpenTarget.READING -> onOpenReading(writingId)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            LibraryTopBar(
                activeFilterCount = state.filters.activeCount,
                onSortFilter = { showSortFilter = true },
                viewMode = state.viewMode,
                onToggleViewMode = {
                    viewModel.setViewMode(
                        if (state.viewMode == LibraryViewMode.LIST) {
                            LibraryViewMode.GRID
                        } else {
                            LibraryViewMode.LIST
                        },
                    )
                },
                onSearch = onSearch,
            )
            CategoryRow(
                selected = state.category,
                counts = state.counts,
                onSelect = viewModel::selectCategory,
            )
            CollectionsRow(
                collections = state.collections,
                activeCollectionId = state.filters.collectionId,
                onToggle = { id ->
                    viewModel.setFilterCollection(
                        if (state.filters.collectionId == id) null else id,
                    )
                },
                onLongClick = { collectionMenu = it },
                onNewCollection = { showCreateCollection = true },
            )
            ActiveFilterChips(state = state, viewModel = viewModel)
            Box(modifier = Modifier.weight(1f)) {
                if (!state.isLoading && state.writings.isEmpty()) {
                    val empty = LibraryLogic.emptyState(
                        category = state.category,
                        filters = state.filters,
                        totalPieces = state.totalPieces,
                        collectionName = state.activeCollection
                            ?.collection?.name,
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                horizontal = adaptiveLayout.pageMargin,
                                vertical = Spacing.xl,
                            ),
                        verticalArrangement = Arrangement.spacedBy(
                            Spacing.lg,
                            Alignment.CenterVertically,
                        ),
                    ) {
                        Text(
                            text = empty.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        when (empty.action) {
                            LibraryLogic.EmptyAction.NEW_WRITING -> Button(
                                onClick = {
                                    val preset = empty.presetType
                                    if (preset != null) {
                                        viewModel.createWriting(
                                            preset,
                                        ) { id -> onOpenEditor(id) }
                                    } else {
                                        showTypePicker = true
                                    }
                                },
                            ) { Text(empty.actionLabel) }
                            LibraryLogic.EmptyAction.CLEAR_FILTERS -> Button(
                                onClick = viewModel::clearFilters,
                            ) { Text(empty.actionLabel) }
                        }
                        if (!state.filters.isEmpty &&
                            empty.action ==
                            LibraryLogic.EmptyAction.NEW_WRITING
                        ) {
                            TextButton(onClick = viewModel::clearFilters) {
                                Text("Clear filters instead")
                            }
                        }
                    }
                } else if (state.viewMode == LibraryViewMode.GRID) {
                    LibraryGrid(
                        state = state,
                        appTheme = appTheme,
                        nowMillis = now,
                        onOpen = ::open,
                        onLongClick = { actionWriting = it },
                    )
                } else {
                    LibraryList(
                        state = state,
                        appTheme = appTheme,
                        nowMillis = now,
                        onOpen = ::open,
                        onLongClick = { actionWriting = it },
                    )
                }
            }
        }
    }

    if (showTypePicker) {
        TypePickerSheet(
            onDismiss = { showTypePicker = false },
            onPick = { type: WritingType, customName: String? ->
                showTypePicker = false
                viewModel.createWriting(type, customName) { id ->
                    onOpenEditor(id)
                }
            },
        )
    }

    if (showSortFilter) {
        SortFilterSheet(
            state = state,
            viewModel = viewModel,
            onDismiss = { showSortFilter = false },
        )
    }

    actionWriting?.let { writing ->
        WritingActionsSheet(
            writing = writing,
            onToggleFavorite = {
                viewModel.setFavorite(writing, !writing.isFavorite)
                actionWriting = null
            },
            onTogglePinned = {
                viewModel.setPinned(writing, !writing.isPinned)
                actionWriting = null
            },
            onMoveToCollection = {
                actionWriting = null
                moveWriting = writing
            },
            onChangeTheme = {
                actionWriting = null
                themeWriting = writing
            },
            onExport = {
                actionWriting = null
                exportWriting = writing
            },
            onDelete = {
                actionWriting = null
                viewModel.moveToTrash(writing)
                scope.launch {
                    val result = snackbarHostState.showSnackbar(
                        message = "\u201C${writing.displayTitle}\u201D " +
                            "moved to trash.",
                        actionLabel = "Undo",
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.restoreFromTrash(writing)
                    }
                }
            },
            onDismiss = { actionWriting = null },
        )
    }

    exportWriting?.let { writing ->
        ExportSheet(
            writing = writing,
            collectionName = state.collections
                .firstOrNull { it.collection.id == writing.collectionId }
                ?.collection?.name,
            tagNames = state.tagsByWriting[writing.id]
                .orEmpty().map { it.name },
            onDone = { message ->
                exportWriting = null
                scope.launch {
                    snackbarHostState.showSnackbar(message)
                }
            },
            onDismiss = { exportWriting = null },
        )
    }

    moveWriting?.let { writing ->
        MoveToCollectionSheet(
            writing = writing,
            collections = state.collections,
            onPick = { collectionId ->
                viewModel.moveToCollection(writing, collectionId)
                moveWriting = null
            },
            onDismiss = { moveWriting = null },
        )
    }

    if (showCreateCollection) {
        CollectionEditorDialog(
            title = "New collection",
            confirmLabel = "Create",
            onConfirm = { name, description ->
                showCreateCollection = false
                viewModel.createCollection(name, description) { id ->
                    viewModel.setFilterCollection(id)
                }
            },
            onDismiss = { showCreateCollection = false },
        )
    }

    collectionMenu?.let { entry ->
        CollectionActionsSheet(
            entry = entry,
            onRename = {
                collectionMenu = null
                renameCollection = entry
            },
            onDelete = {
                collectionMenu = null
                deleteCollection = entry
            },
            onDismiss = { collectionMenu = null },
        )
    }

    renameCollection?.let { entry ->
        CollectionEditorDialog(
            title = "Rename collection",
            confirmLabel = "Save",
            initialName = entry.collection.name,
            initialDescription = entry.collection.description.orEmpty(),
            onConfirm = { name, description ->
                renameCollection = null
                viewModel.renameCollection(
                    entry.collection.id,
                    name,
                    description,
                )
            },
            onDismiss = { renameCollection = null },
        )
    }

    deleteCollection?.let { entry ->
        DeleteCollectionDialog(
            entry = entry,
            onConfirm = {
                deleteCollection = null
                viewModel.deleteCollection(entry.collection.id)
            },
            onDismiss = { deleteCollection = null },
        )
    }

    themeWriting?.let { writing ->
        ThemePickerSheet(
            level = ThemeLevel.WRITING,
            selectedThemeId = writing.themeId,
            appTheme = appTheme,
            onPick = { themeId ->
                viewModel.setTheme(writing, themeId)
                themeWriting = null
            },
            onDismiss = { themeWriting = null },
        )
    }
}

@Composable
private fun LibraryTopBar(
    activeFilterCount: Int,
    onSortFilter: () -> Unit,
    viewMode: LibraryViewMode,
    onToggleViewMode: () -> Unit,
    onSearch: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = adaptiveLayout.pageMargin, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Library",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
        TextButton(onClick = onSortFilter) {
            Text(
                when {
                    activeFilterCount > 0 -> "Filter · $activeFilterCount"
                    // Narrow windows / large fonts: the full label
                    // squeezes the title and the other actions.
                    adaptiveLayout.compactChrome -> "Filter"
                    else -> "Sort & filter"
                },
                maxLines = 1,
            )
        }
        TextButton(onClick = onToggleViewMode) {
            Text(if (viewMode == LibraryViewMode.LIST) "Grid" else "List")
        }
        IconButton(onClick = onSearch) {
            Icon(Icons.Filled.Search, contentDescription = "Search")
        }
    }
}

@Composable
private fun LibraryList(
    state: LibraryUiState,
    appTheme: LiteraryTheme,
    nowMillis: Long,
    onOpen: (Long) -> Unit,
    onLongClick: (WritingEntity) -> Unit,
) {
    val showHeader = LibraryLogic.showPinnedHeader(
        state.category,
        state.writings,
    )
    val (pinned, rest) = LibraryLogic.splitPinned(state.writings)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = adaptiveLayout.pageMargin,
            vertical = Spacing.md,
        ),
    ) {
        if (showHeader) {
            item(key = "pinned-header") { LibrarySectionHeader("Pinned") }
            items(pinned, key = { it.id }) { writing ->
                LibraryEntry(
                    writing = writing,
                    tags = state.tagsByWriting[writing.id].orEmpty(),
                    appTheme = appTheme,
                    nowMillis = nowMillis,
                    grid = false,
                    onClick = { onOpen(writing.id) },
                    onLongClick = { onLongClick(writing) },
                )
            }
            item(key = "rest-header") {
                LibrarySectionHeader("Everything else")
            }
            items(rest, key = { it.id }) { writing ->
                LibraryEntry(
                    writing = writing,
                    tags = state.tagsByWriting[writing.id].orEmpty(),
                    appTheme = appTheme,
                    nowMillis = nowMillis,
                    grid = false,
                    onClick = { onOpen(writing.id) },
                    onLongClick = { onLongClick(writing) },
                )
            }
        } else {
            items(state.writings, key = { it.id }) { writing ->
                LibraryEntry(
                    writing = writing,
                    tags = state.tagsByWriting[writing.id].orEmpty(),
                    appTheme = appTheme,
                    nowMillis = nowMillis,
                    grid = false,
                    onClick = { onOpen(writing.id) },
                    onLongClick = { onLongClick(writing) },
                )
            }
        }
    }
}

@Composable
private fun LibraryGrid(
    state: LibraryUiState,
    appTheme: LiteraryTheme,
    nowMillis: Long,
    onOpen: (Long) -> Unit,
    onLongClick: (WritingEntity) -> Unit,
) {
    val showHeader = LibraryLogic.showPinnedHeader(
        state.category,
        state.writings,
    )
    val (pinned, rest) = LibraryLogic.splitPinned(state.writings)
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = adaptiveLayout.libraryGridMinCell),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = adaptiveLayout.pageMargin,
            vertical = Spacing.md,
        ),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        if (showHeader) {
            item(
                key = "pinned-header",
                span = { GridItemSpan(maxLineSpan) },
            ) { LibrarySectionHeader("Pinned") }
            gridItems(pinned, key = { it.id }) { writing ->
                LibraryEntry(
                    writing = writing,
                    tags = state.tagsByWriting[writing.id].orEmpty(),
                    appTheme = appTheme,
                    nowMillis = nowMillis,
                    grid = true,
                    onClick = { onOpen(writing.id) },
                    onLongClick = { onLongClick(writing) },
                )
            }
            item(
                key = "rest-header",
                span = { GridItemSpan(maxLineSpan) },
            ) { LibrarySectionHeader("Everything else") }
            gridItems(rest, key = { it.id }) { writing ->
                LibraryEntry(
                    writing = writing,
                    tags = state.tagsByWriting[writing.id].orEmpty(),
                    appTheme = appTheme,
                    nowMillis = nowMillis,
                    grid = true,
                    onClick = { onOpen(writing.id) },
                    onLongClick = { onLongClick(writing) },
                )
            }
        } else {
            gridItems(state.writings, key = { it.id }) { writing ->
                LibraryEntry(
                    writing = writing,
                    tags = state.tagsByWriting[writing.id].orEmpty(),
                    appTheme = appTheme,
                    nowMillis = nowMillis,
                    grid = true,
                    onClick = { onOpen(writing.id) },
                    onLongClick = { onLongClick(writing) },
                )
            }
        }
    }
}

@Composable
private fun CategoryRow(
    selected: LibraryCategory,
    counts: Map<LibraryCategory, Int>,
    onSelect: (LibraryCategory) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = adaptiveLayout.pageMargin),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        items(LibraryCategory.entries, key = { it.name }) { category ->
            val count = counts[category]
            FilterChip(
                selected = category == selected,
                onClick = { onSelect(category) },
                label = {
                    Text(
                        if (count == null) {
                            category.label
                        } else {
                            "${category.label} · $count"
                        },
                    )
                },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CollectionsRow(
    collections: List<CollectionWithCount>,
    activeCollectionId: Long?,
    onToggle: (Long) -> Unit,
    onLongClick: (CollectionWithCount) -> Unit,
    onNewCollection: () -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(
            horizontal = adaptiveLayout.pageMargin,
            vertical = Spacing.md,
        ),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        items(collections, key = { it.collection.id }) { entry ->
            val active = entry.collection.id == activeCollectionId
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (active) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                ),
                modifier = Modifier.combinedClickable(
                    onClick = { onToggle(entry.collection.id) },
                    onLongClick = { onLongClick(entry) },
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
        item(key = "new-collection") {
            Card(
                onClick = onNewCollection,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            ) {
                Row(
                    modifier = Modifier.padding(Spacing.lg),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "New collection",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

/**
 * Active sheet filters as removable chips above the list, with
 * "Clear all". The category chip is its own control and is not
 * repeated here.
 */
@Composable
private fun ActiveFilterChips(
    state: LibraryUiState,
    viewModel: LibraryViewModel,
) {
    val filters = state.filters
    if (filters.isEmpty) return
    LazyRow(
        contentPadding = PaddingValues(horizontal = adaptiveLayout.pageMargin),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        filters.type?.let { type ->
            item(key = "type") {
                RemovableChip(type.label) { viewModel.setFilterType(null) }
            }
        }
        filters.status?.let { status ->
            item(key = "status") {
                RemovableChip(status.label) { viewModel.setFilterStatus(null) }
            }
        }
        state.activeCollection?.let { entry ->
            item(key = "collection") {
                RemovableChip(entry.collection.name) {
                    viewModel.setFilterCollection(null)
                }
            }
        }
        filters.themeId?.let { themeId ->
            item(key = "theme") {
                RemovableChip(LiteraryThemes.byId(themeId).name) {
                    viewModel.setFilterTheme(null)
                }
            }
        }
        filters.tagId?.let { tagId ->
            val tagName = state.tags.firstOrNull { it.tag.id == tagId }
                ?.tag?.name
            if (tagName != null) {
                item(key = "tag") {
                    RemovableChip("#$tagName") { viewModel.setFilterTag(null) }
                }
            }
        }
        if (filters.favoritesOnly) {
            item(key = "favorites") {
                RemovableChip("Favorites only") {
                    viewModel.setFavoritesOnly(false)
                }
            }
        }
        item(key = "clear") {
            TextButton(onClick = viewModel::clearFilters) {
                Text("Clear all")
            }
        }
    }
}

@Composable
private fun RemovableChip(label: String, onRemove: () -> Unit) {
    InputChip(
        selected = true,
        onClick = onRemove,
        label = { Text(label) },
        trailingIcon = {
            Icon(
                Icons.Filled.Close,
                contentDescription = "Remove $label filter",
            )
        },
    )
}
