package me.anshulbari.inkandverse.ui.fragments

import me.anshulbari.inkandverse.ui.adaptive.adaptiveLayout

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import me.anshulbari.inkandverse.data.AppContainer
import me.anshulbari.inkandverse.data.local.FragmentEntity
import me.anshulbari.inkandverse.data.local.WritingType
import me.anshulbari.inkandverse.ui.home.HomeFormatting
import me.anshulbari.inkandverse.ui.home.QuickCapture
import me.anshulbari.inkandverse.ui.home.TypePickerSheet
import me.anshulbari.inkandverse.ui.theme.Spacing

/**
 * A holding place for unfinished thoughts — a line, a metaphor, an
 * idea, a title. Capture pinned at the top, newest first below; tap
 * to edit, long-press to tag, convert, or delete (with undo).
 * See docs/UI_UX_SPEC.md, Fragments.
 */
@Composable
fun FragmentsScreen(
    container: AppContainer,
    onOpenEditor: (Long) -> Unit,
    initialFragmentId: Long? = null,
    modifier: Modifier = Modifier,
    viewModel: FragmentsViewModel = viewModel(
        factory = FragmentsViewModel.factory(container),
    ),
) {
    val state by viewModel.uiState.collectAsState()
    val now = remember { System.currentTimeMillis() }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var editFragment by remember { mutableStateOf<FragmentEntity?>(null) }
    var tagFragment by remember { mutableStateOf<FragmentEntity?>(null) }
    var actionFragment by remember { mutableStateOf<FragmentEntity?>(null) }
    var convertFragment by remember { mutableStateOf<FragmentEntity?>(null) }
    var convertType by remember {
        mutableStateOf<Pair<WritingType, String?>?>(null)
    }

    // Arriving from a search result opens that fragment for editing.
    LaunchedEffect(initialFragmentId, state.fragments) {
        if (initialFragmentId != null && editFragment == null) {
            editFragment = state.fragments
                .firstOrNull { it.id == initialFragmentId }
        }
    }

    fun deleteWithUndo(fragment: FragmentEntity) {
        viewModel.moveToTrash(fragment)
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = "Fragment deleted.",
                actionLabel = "Undo",
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.restoreFromTrash(fragment)
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
        ) {
            Text(
                text = "Fragments",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(
                    horizontal = adaptiveLayout.pageMargin,
                    vertical = Spacing.lg,
                ),
            )
            QuickCapture(
                onCapture = viewModel::capture,
                modifier = Modifier.padding(horizontal = adaptiveLayout.pageMargin),
            )
            Box(modifier = Modifier.weight(1f)) {
                if (!state.isLoading && state.fragments.isEmpty()) {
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
                            text = "No fragments yet. A single line, a " +
                                "metaphor, a title looking for its piece — " +
                                "catch it above before it goes.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = adaptiveLayout.pageMargin),
                        verticalArrangement = Arrangement.spacedBy(Spacing.md),
                        contentPadding = androidx.compose.foundation.layout
                            .PaddingValues(vertical = Spacing.lg),
                    ) {
                        items(
                            state.fragments,
                            key = { it.id },
                        ) { fragment ->
                            FragmentCard(
                                fragment = fragment,
                                tags = state.tagsFor(fragment.id),
                                nowMillis = now,
                                onClick = { editFragment = fragment },
                                onLongClick = { actionFragment = fragment },
                            )
                        }
                    }
                }
            }
        }
    }

    editFragment?.let { fragment ->
        FragmentEditSheet(
            fragment = fragment,
            initialTags = state.tagsFor(fragment.id),
            tagSuggestions = state.tagSuggestions,
            onSave = { text, tags ->
                viewModel.edit(fragment, text)
                viewModel.setTags(fragment.id, tags)
                editFragment = null
            },
            onDismiss = { editFragment = null },
        )
    }
    tagFragment?.let { fragment ->
        FragmentTagSheet(
            fragment = fragment,
            initialTags = state.tagsFor(fragment.id),
            tagSuggestions = state.tagSuggestions,
            onSave = { tags ->
                viewModel.setTags(fragment.id, tags)
                tagFragment = null
            },
            onDismiss = { tagFragment = null },
        )
    }
    actionFragment?.let { fragment ->
        FragmentActionsSheet(
            fragment = fragment,
            onEdit = {
                actionFragment = null
                editFragment = fragment
            },
            onTag = {
                actionFragment = null
                tagFragment = fragment
            },
            onConvert = {
                actionFragment = null
                convertFragment = fragment
            },
            onDelete = {
                actionFragment = null
                deleteWithUndo(fragment)
            },
            onDismiss = { actionFragment = null },
        )
    }
    convertFragment?.let { fragment ->
        if (convertType == null) {
            TypePickerSheet(
                title = "Convert to writing",
                customConfirmLabel = "Convert",
                onDismiss = { convertFragment = null },
                onPick = { type, customName ->
                    convertType = type to customName
                },
            )
        } else {
            val (type, customName) = convertType!!
            ConvertKeepDialog(
                onRemoveFragment = {
                    convertFragment = null
                    convertType = null
                    viewModel.convert(
                        fragment, type, customName,
                        removeFragment = true,
                        onConverted = onOpenEditor,
                    )
                },
                onKeepFragment = {
                    convertFragment = null
                    convertType = null
                    viewModel.convert(
                        fragment, type, customName,
                        removeFragment = false,
                        onConverted = onOpenEditor,
                    )
                },
                onDismiss = {
                    convertFragment = null
                    convertType = null
                },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun FragmentCard(
    fragment: FragmentEntity,
    tags: List<String>,
    nowMillis: Long,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Text(
                text = fragment.text,
                style = MaterialTheme.typography.bodyLarge,
            )
            if (tags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    tags.forEach { tag ->
                        SuggestionChip(
                            onClick = onClick,
                            label = { Text(tag) },
                        )
                    }
                }
            }
            Text(
                text = HomeFormatting.editedAgo(fragment.createdAt, nowMillis)
                    .replaceFirst("edited", "caught"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
