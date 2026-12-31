package me.anshulbari.inkandverse.ui.search

import me.anshulbari.inkandverse.ui.adaptive.adaptiveLayout

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.lifecycle.viewmodel.compose.viewModel
import me.anshulbari.inkandverse.data.AppContainer
import me.anshulbari.inkandverse.ui.home.HomeFormatting
import me.anshulbari.inkandverse.ui.library.LibraryLogic
import me.anshulbari.inkandverse.ui.theme.LiteraryTheme
import me.anshulbari.inkandverse.ui.theme.Spacing

/**
 * One unified, offline search over pieces, fragments, tags, and
 * collections. Opens with the keyboard up and recent searches shown;
 * results are grouped with the matched words highlighted in the app
 * theme's selection colour. Tag and collection results apply that
 * filter in the Library. See docs/UI_UX_SPEC.md, Search.
 */
@Composable
fun SearchScreen(
    container: AppContainer,
    appTheme: LiteraryTheme,
    onBack: () -> Unit,
    onOpenEditor: (Long) -> Unit,
    onOpenReading: (Long) -> Unit,
    onOpenFragment: (Long) -> Unit,
    onOpenTag: (Long) -> Unit,
    onOpenCollection: (Long) -> Unit,
    onOpenFragments: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = viewModel(
        factory = SearchViewModel.factory(container),
    ),
) {
    val state by viewModel.uiState.collectAsState()
    val now = remember { System.currentTimeMillis() }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    // imePadding keeps results and the empty-state actions above
    // the keyboard instead of hidden behind it.
    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.sm, vertical = Spacing.sm),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                )
            }
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                placeholder = { Text("Search pieces, fragments, tags…") },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = viewModel::clearQuery) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "Clear search",
                            )
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = { viewModel.submit() },
                ),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
            )
        }
        if (state.isSearching) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        when {
            state.isBlankQuery -> RecentSearches(
                recents = state.recentSearches,
                onOpen = viewModel::openRecent,
                onClear = viewModel::clearRecentSearches,
            )
            state.showEmpty -> SearchEmpty(
                query = state.query,
                onNewWriting = {
                    viewModel.createWritingFromQuery(onOpenEditor)
                },
                onNewFragment = {
                    viewModel.captureFragmentFromQuery(onOpenFragments)
                },
            )
            else -> SearchResultsList(
                state = state,
                appTheme = appTheme,
                nowMillis = now,
                onOpenWriting = { writing ->
                    viewModel.recordCurrent()
                    when (
                        LibraryLogic.openTarget(writing, state.openTapDefault)
                    ) {
                        LibraryLogic.OpenTarget.EDITOR ->
                            onOpenEditor(writing.id)
                        LibraryLogic.OpenTarget.READING ->
                            onOpenReading(writing.id)
                    }
                },
                onOpenFragment = { id ->
                    viewModel.recordCurrent()
                    onOpenFragment(id)
                },
                onOpenTag = { id ->
                    viewModel.recordCurrent()
                    onOpenTag(id)
                },
                onOpenCollection = { id ->
                    viewModel.recordCurrent()
                    onOpenCollection(id)
                },
            )
        }
    }
}

@Composable
private fun RecentSearches(
    recents: List<String>,
    onOpen: (String) -> Unit,
    onClear: () -> Unit,
) {
    if (recents.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = adaptiveLayout.pageMargin,
                    vertical = Spacing.xl,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Search every piece, fragment, tag, and " +
                    "collection — plain words, all matched, case and " +
                    "accents ignored.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = adaptiveLayout.pageMargin),
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                SectionHeader("Recent searches", Modifier.weight(1f))
                TextButton(onClick = onClear) { Text("Clear") }
            }
        }
        items(recents, key = { it }) { recent ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Spacing.minTouchTarget)
                    .clickable { onOpen(recent) },
            ) {
                Icon(
                    Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(recent, style = MaterialTheme.typography.bodyLarge)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchEmpty(
    query: String,
    onNewWriting: () -> Unit,
    onNewFragment: () -> Unit,
) {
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
            text = SearchLogic.emptyMessage(query),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = "Begin it instead?",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // FlowRow: the two actions wrap instead of squeezing on
        // narrow screens or at large font scales.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Button(onClick = onNewWriting) { Text("New Writing") }
            OutlinedButton(onClick = onNewFragment) { Text("New Fragment") }
        }
    }
}

@Composable
private fun SearchResultsList(
    state: SearchUiState,
    appTheme: LiteraryTheme,
    nowMillis: Long,
    onOpenWriting: (me.anshulbari.inkandverse.data.local.WritingEntity) -> Unit,
    onOpenFragment: (Long) -> Unit,
    onOpenTag: (Long) -> Unit,
    onOpenCollection: (Long) -> Unit,
) {
    val results = state.results
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = adaptiveLayout.pageMargin),
    ) {
        if (results.writings.isNotEmpty()) {
            item { SectionHeader("Writings") }
            items(results.writings, key = { "w${it.writing.id}" }) { result ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenWriting(result.writing) }
                        .heightIn(min = Spacing.minTouchTarget)
                        .padding(vertical = Spacing.md),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    Text(
                        text = result.writing.displayTitle,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    SnippetText(result.snippet, appTheme)
                    Text(
                        text = "${result.writing.typeLabel} · " +
                            HomeFormatting.editedAgo(
                                result.writing.updatedAt,
                                nowMillis,
                            ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
        }
        if (results.fragments.isNotEmpty()) {
            item { SectionHeader("Fragments") }
            items(results.fragments, key = { "f${it.fragment.id}" }) { result ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenFragment(result.fragment.id) }
                        .heightIn(min = Spacing.minTouchTarget)
                        .padding(vertical = Spacing.md),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    SnippetText(result.snippet, appTheme, maxLines = 3)
                    Text(
                        text = HomeFormatting.editedAgo(
                            result.fragment.createdAt,
                            nowMillis,
                        ).replaceFirst("edited", "caught"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
        }
        if (results.tags.isNotEmpty()) {
            item { SectionHeader("Tags") }
            items(results.tags, key = { "t${it.id}" }) { tag ->
                ResultRow(
                    label = "# ${tag.name}",
                    hint = "Show in Library",
                    onClick = { onOpenTag(tag.id) },
                )
            }
        }
        if (results.collections.isNotEmpty()) {
            item { SectionHeader("Collections") }
            items(results.collections, key = { "c${it.id}" }) { collection ->
                ResultRow(
                    label = collection.name,
                    hint = "Show in Library",
                    onClick = { onOpenCollection(collection.id) },
                )
            }
        }
    }
}

@Composable
private fun ResultRow(label: String, hint: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Spacing.minTouchTarget)
            .clickable(onClick = onClick)
            .padding(vertical = Spacing.md),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(top = Spacing.lg, bottom = Spacing.xs),
    )
}

/** FTS snippet with the matched words in the theme's highlight. */
@Composable
private fun SnippetText(
    snippet: String,
    appTheme: LiteraryTheme,
    maxLines: Int = 2,
) {
    val annotated = remember(snippet, appTheme) {
        highlightedSnippet(snippet, appTheme)
    }
    if (annotated.text.isBlank()) return
    Text(
        text = annotated,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

private fun highlightedSnippet(
    snippet: String,
    appTheme: LiteraryTheme,
): AnnotatedString = buildAnnotatedString {
    SearchLogic.snippetSegments(snippet).forEach { segment ->
        if (segment.highlighted) {
            withStyle(
                SpanStyle(
                    background = appTheme.selection,
                    color = appTheme.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                ),
            ) { append(segment.text) }
        } else {
            append(segment.text)
        }
    }
}
