package me.anshulbari.inkandverse.ui.archive

import me.anshulbari.inkandverse.ui.adaptive.adaptiveLayout

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Tab
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import me.anshulbari.inkandverse.data.AppContainer
import me.anshulbari.inkandverse.data.local.RememberedLineWithSource
import me.anshulbari.inkandverse.data.local.WritingEntity
import me.anshulbari.inkandverse.data.local.WritingStatus
import me.anshulbari.inkandverse.ui.home.HomeFormatting
import me.anshulbari.inkandverse.ui.library.LibraryLogic
import me.anshulbari.inkandverse.ui.theme.LiteraryTheme
import me.anshulbari.inkandverse.ui.theme.LiteraryThemes
import me.anshulbari.inkandverse.ui.theme.Spacing

/**
 * The Archive: one chronological surface with Timeline, Calendar, and
 * On This Day tabs, type/theme filters across all three, and Lines I
 * Want to Remember behind the top-bar bookmark. Dates are creation
 * dates — when each piece was begun.
 */
@Composable
fun ArchiveScreen(
    container: AppContainer,
    appTheme: LiteraryTheme,
    onOpenEditor: (Long) -> Unit,
    onOpenReading: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ArchiveViewModel = viewModel(
        factory = ArchiveViewModel.factory(container),
    ),
) {
    val state by viewModel.uiState.collectAsState()
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var showLines by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun open(writing: WritingEntity) {
        when (LibraryLogic.openTarget(writing, state.openTapDefault)) {
            LibraryLogic.OpenTarget.EDITOR -> onOpenEditor(writing.id)
            LibraryLogic.OpenTarget.READING -> onOpenReading(writing.id)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (showLines) {
                LinesHeader(onBack = { showLines = false })
                RememberedLinesList(
                    lines = state.rememberedLines,
                    isLoading = state.isLoading,
                    onOpenSource = { onOpenReading(it) },
                    onForget = { saved ->
                        viewModel.forgetLine(saved.line)
                        scope.launch {
                            val result = snackbarHostState.showSnackbar(
                                message = "Line removed",
                                actionLabel = "Undo",
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                container.rememberedLineRepository.remember(
                                    saved.line.writingId,
                                    saved.line.lineText,
                                )
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            } else {
                ArchiveHeader(
                    filterCount = state.filters.activeCount,
                    onFilters = { showFilters = true },
                    onLines = { showLines = true },
                )
                PrimaryTabRow(selectedTabIndex = state.tab.ordinal) {
                    ArchiveTab.entries.forEach { tab ->
                        Tab(
                            selected = state.tab == tab,
                            onClick = { viewModel.selectTab(tab) },
                            text = { Text(tab.label) },
                        )
                    }
                }
                if (!state.filters.isEmpty) {
                    ActiveArchiveFilters(
                        state = state,
                        onChange = viewModel::setFilters,
                    )
                }
                when {
                    state.isLoading -> ArchiveMessage("Opening the archive…")
                    state.tab == ArchiveTab.TIMELINE -> TimelineList(
                        state = state,
                        appTheme = appTheme,
                        onOpen = ::open,
                        onClearFilters = viewModel::clearFilters,
                        modifier = Modifier.weight(1f),
                    )
                    state.tab == ArchiveTab.CALENDAR -> ArchiveCalendar(
                        state = state,
                        appTheme = appTheme,
                        onStepMonth = viewModel::stepCalendarMonth,
                        onJumpToYear = viewModel::jumpCalendarToYear,
                        onSelectDay = viewModel::selectDay,
                        onOpen = ::open,
                        onClearFilters = viewModel::clearFilters,
                        modifier = Modifier.weight(1f),
                    )
                    else -> OnThisDayList(
                        state = state,
                        appTheme = appTheme,
                        onOpen = ::open,
                        onClearFilters = viewModel::clearFilters,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }

    if (showFilters) {
        ArchiveFilterSheet(
            filters = state.filters,
            onApply = { filters ->
                viewModel.setFilters(filters)
                showFilters = false
            },
            onDismiss = { showFilters = false },
        )
    }
}

@Composable
private fun ArchiveHeader(
    filterCount: Int,
    onFilters: () -> Unit,
    onLines: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = adaptiveLayout.pageMargin)
            .padding(top = Spacing.lg, bottom = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Archive",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.weight(1f),
        )
        TextButton(
            onClick = onLines,
            modifier = Modifier.semantics {
                contentDescription = "Lines I Want to Remember"
            },
        ) {
            Icon(
                Icons.Filled.Star,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            if (!adaptiveLayout.compactChrome) {
                Spacer(Modifier.size(Spacing.xs))
                Text("Lines", maxLines = 1)
            }
        }
        TextButton(
            onClick = onFilters,
            modifier = Modifier.semantics {
                contentDescription = if (filterCount == 0) {
                    "Filter archive by type and theme"
                } else {
                    "Filter archive, $filterCount active"
                }
            },
        ) {
            Text(if (filterCount == 0) "Filter" else "Filter ($filterCount)")
        }
    }
}

@Composable
private fun LinesHeader(onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.sm)
            .padding(top = Spacing.md, bottom = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back to Archive",
            )
        }
        Text(
            text = "Lines I Want to Remember",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActiveArchiveFilters(
    state: ArchiveUiState,
    onChange: (ArchiveFilters) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = adaptiveLayout.pageMargin, vertical = Spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        state.filters.type?.let { type ->
            InputChip(
                selected = true,
                onClick = { onChange(state.filters.copy(type = null)) },
                label = { Text(type.label) },
                trailingIcon = {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "Clear type filter",
                        modifier = Modifier.size(16.dp),
                    )
                },
            )
        }
        state.filters.themeId?.let { themeId ->
            InputChip(
                selected = true,
                onClick = { onChange(state.filters.copy(themeId = null)) },
                label = { Text(LiteraryThemes.byId(themeId).name) },
                trailingIcon = {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "Clear theme filter",
                        modifier = Modifier.size(16.dp),
                    )
                },
            )
        }
    }
}

/** Timeline: months newest first, each headed by its summary. */
@Composable
private fun TimelineList(
    state: ArchiveUiState,
    appTheme: LiteraryTheme,
    onOpen: (WritingEntity) -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.months.isEmpty()) {
        ArchiveEmpty(
            tab = ArchiveTab.TIMELINE,
            state = state,
            onClearFilters = onClearFilters,
            modifier = modifier,
        )
        return
    }
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = adaptiveLayout.pageMargin),
    ) {
        state.months.forEach { month ->
            item(key = "month-${month.month}") {
                Column(modifier = Modifier.padding(top = Spacing.xl)) {
                    Text(
                        text = month.label,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = month.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(month.writings, key = { it.id }) { writing ->
                ArchiveRow(
                    writing = writing,
                    appTheme = appTheme,
                    onClick = { onOpen(writing) },
                )
            }
        }
        item { Spacer(Modifier.height(Spacing.xxl)) }
    }
}

/**
 * One archive row: title, opening lines, and the created date with
 * type and theme dot. Compact — the Archive is for finding, the
 * Library is for browsing.
 */
@Composable
internal fun ArchiveRow(
    writing: WritingEntity,
    appTheme: LiteraryTheme,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    framing: String? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .heightIn(min = Spacing.minTouchTarget)
                .padding(vertical = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            if (framing != null) {
                Text(
                    text = framing.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = writing.displayTitle,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val preview = HomeFormatting.openingLines(writing.body, 2)
            if (preview.isNotBlank()) {
                Text(
                    text = preview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                ArchiveThemeDot(writing = writing, appTheme = appTheme)
                Text(
                    text = "${ArchiveLogic.dateLabel(writing.createdAt)} · " +
                        writing.typeLabel +
                        if (writing.status == WritingStatus.DRAFT) {
                            " · Draft"
                        } else {
                            ""
                        },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun ArchiveThemeDot(writing: WritingEntity, appTheme: LiteraryTheme) {
    val theme = writing.themeId?.let { LiteraryThemes.byId(it) } ?: appTheme
    val description = if (writing.themeId == null) {
        "Theme: follows app theme (${appTheme.name})"
    } else {
        "Theme: ${theme.name}"
    }
    Box(
        modifier = Modifier
            .size(12.dp)
            .clip(CircleShape)
            .background(theme.accent)
            .border(1.dp, theme.divider, CircleShape)
            .semantics { contentDescription = description },
    )
}

/** Saved lines, newest first, each naming and opening its source. */
@Composable
private fun RememberedLinesList(
    lines: List<RememberedLineWithSource>,
    isLoading: Boolean,
    onOpenSource: (Long) -> Unit,
    onForget: (RememberedLineWithSource) -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        isLoading -> ArchiveMessage("Opening…")
        lines.isEmpty() -> Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = adaptiveLayout.pageMargin, vertical = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(
                Spacing.md,
                Alignment.CenterVertically,
            ),
        ) {
            Text(
                text = "No lines saved yet.",
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = "While reading a piece, choose “Remember a line” " +
                    "to keep the lines you want to return to here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        else -> LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = adaptiveLayout.pageMargin),
        ) {
            items(lines, key = { it.line.id }) { saved ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = Spacing.md),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    onOpenSource(saved.line.writingId)
                                }
                                .semantics {
                                    contentDescription =
                                        "Open ${saved.sourceDisplayTitle}"
                                },
                            verticalArrangement =
                                Arrangement.spacedBy(Spacing.xs),
                        ) {
                            Text(
                                text = "“${saved.line.lineText}”",
                                style = MaterialTheme.typography.bodyLarge
                                    .copy(fontStyle = FontStyle.Italic),
                            )
                            Text(
                                text = "${saved.sourceDisplayTitle} · " +
                                    saved.sourceTypeLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = { onForget(saved) },
                            modifier = Modifier.semantics {
                                contentDescription =
                                    "Remove this line; the writing is untouched"
                            },
                        ) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = null,
                            )
                        }
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
            }
            item { Spacer(Modifier.height(Spacing.xxl)) }
        }
    }
}

@Composable
internal fun ArchiveEmpty(
    tab: ArchiveTab,
    state: ArchiveUiState,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = adaptiveLayout.pageMargin, vertical = Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(
            Spacing.md,
            Alignment.CenterVertically,
        ),
    ) {
        Text(
            text = ArchiveLogic.emptyMessage(
                tab = tab,
                filters = state.filters,
                totalPieces = state.totalPieces,
            ),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!state.filters.isEmpty && state.totalPieces > 0) {
            TextButton(onClick = onClearFilters) { Text("Clear filters") }
        }
    }
}

@Composable
private fun ArchiveMessage(message: String) {
    Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(
            horizontal = adaptiveLayout.pageMargin,
            vertical = Spacing.xl,
        ),
    )
}
