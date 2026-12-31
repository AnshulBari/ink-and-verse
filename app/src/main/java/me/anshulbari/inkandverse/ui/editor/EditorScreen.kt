package me.anshulbari.inkandverse.ui.editor

import me.anshulbari.inkandverse.ui.adaptive.adaptiveLayout

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.anshulbari.inkandverse.data.AppContainer
import me.anshulbari.inkandverse.data.TextAlignment
import me.anshulbari.inkandverse.ui.home.TypePickerSheet
import me.anshulbari.inkandverse.ui.theme.InkVerseTheme
import me.anshulbari.inkandverse.ui.theme.LiteraryTheme
import me.anshulbari.inkandverse.ui.theme.LiteraryThemes
import me.anshulbari.inkandverse.ui.theme.LocalLiteraryTheme
import me.anshulbari.inkandverse.ui.theme.LoraFamily
import me.anshulbari.inkandverse.ui.theme.ThemeLevel
import me.anshulbari.inkandverse.ui.theme.ThemePickerSheet
import me.anshulbari.inkandverse.ui.theme.resolveTheme
import me.anshulbari.inkandverse.ui.theme.Spacing

/**
 * The editor: title, optional subtitle, and the body exactly as typed.
 * Autosave is debounced while writing and flushed on pause and on
 * exit; the save indicator says plainly which of those states the
 * piece is in. The editor opens in the writing's own saved theme
 * (or the app theme when it has none); Reading mode is one tap away
 * in the overflow menu.
 */
@Composable
fun EditorScreen(
    container: AppContainer,
    writingId: Long,
    appTheme: LiteraryTheme,
    onBack: () -> Unit,
    onOpenReading: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EditorViewModel = viewModel(
        key = "editor-$writingId",
        factory = EditorViewModel.factory(container, writingId),
    ),
) {
    val state by viewModel.uiState.collectAsState()
    val saveState by viewModel.saveState.collectAsState()
    // Per-writing theme: the piece carries its atmosphere with it.
    InkVerseTheme(theme = resolveTheme(appTheme, state.themeId)) {
        Surface(
            modifier = modifier.fillMaxSize(),
            color = LocalLiteraryTheme.current.editorBackground,
        ) {
            EditorScreenContent(
                appTheme = appTheme,
                state = state,
                saveState = saveState,
                onBack = onBack,
                onOpenReading = onOpenReading,
                viewModel = viewModel,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorScreenContent(
    appTheme: LiteraryTheme,
    state: EditorUiState,
    saveState: SaveState,
    onBack: () -> Unit,
    onOpenReading: () -> Unit,
    viewModel: EditorViewModel,
) {
    val scope = rememberCoroutineScope()

    var showTypePicker by remember { mutableStateOf(false) }
    var showMetadata by remember { mutableStateOf(false) }
    var showOverflow by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }

    // The top bar fades to near-invisible while typing and returns
    // after a pause, or on a tap at the top edge (UI/UX spec).
    var chromeVisible by remember { mutableStateOf(true) }
    var hasLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(state.title, state.body.text) {
        if (state.isLoading) return@LaunchedEffect
        if (!hasLoaded) {
            hasLoaded = true
            return@LaunchedEffect
        }
        chromeVisible = false
        delay(CHROME_IDLE_MS)
        chromeVisible = true
    }
    val chromeAlpha by animateFloatAsState(
        targetValue = if (chromeVisible) 1f else CHROME_FADED_ALPHA,
        animationSpec = tween(durationMillis = 300),
        label = "editor chrome fade",
    )

    fun leave() {
        scope.launch {
            viewModel.onExit()
            onBack()
        }
    }
    BackHandler { leave() }

    // Save the moment the app leaves the foreground, so an unexpected
    // closure loses at most nothing already typed.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) viewModel.flush()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = LocalLiteraryTheme.current.editorBackground,
        topBar = {
            Box(
                modifier = Modifier
                    .alpha(chromeAlpha)
                    .then(
                        if (chromeVisible) {
                            Modifier
                        } else {
                            Modifier.clickable { chromeVisible = true }
                        },
                    ),
            ) {
            TopAppBar(
                title = {
                    if (!state.isLoading && !state.notFound) {
                        TextButton(onClick = { showTypePicker = true }) {
                            Text(
                                text = state.typeLabel,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                            )
                            Icon(
                                Icons.Filled.ArrowDropDown,
                                contentDescription = "Change type",
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { leave() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                actions = {
                    if (!state.isLoading && !state.notFound) {
                        Text(
                            text = saveIndicatorText(
                                saveState,
                                compact = adaptiveLayout.compactChrome,
                            ),
                            maxLines = 1,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(end = Spacing.sm)
                                .semantics {
                                    contentDescription =
                                        "Save state: ${saveIndicatorText(saveState)}"
                                },
                        )
                        Box {
                            IconButton(onClick = { showOverflow = true }) {
                                Icon(
                                    Icons.Filled.MoreVert,
                                    contentDescription = "More actions",
                                )
                            }
                            DropdownMenu(
                                expanded = showOverflow,
                                onDismissRequest = { showOverflow = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Reading mode") },
                                    onClick = {
                                        showOverflow = false
                                        // Reading reads the stored
                                        // piece, so flush first.
                                        scope.launch {
                                            viewModel.flushPending()
                                            onOpenReading()
                                        }
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Metadata") },
                                    onClick = {
                                        showOverflow = false
                                        showMetadata = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "Theme — " + (state.themeId?.let {
                                                LiteraryThemes.byId(it).name
                                            } ?: "Follow app theme"),
                                        )
                                    },
                                    onClick = {
                                        showOverflow = false
                                        showThemePicker = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Save now") },
                                    onClick = {
                                        showOverflow = false
                                        viewModel.saveNow()
                                    },
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (state.isFavorite) {
                                                "Remove from favorites"
                                            } else {
                                                "Add to favorites"
                                            },
                                        )
                                    },
                                    onClick = {
                                        showOverflow = false
                                        viewModel.toggleFavorite()
                                    },
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(if (state.isPinned) "Unpin" else "Pin")
                                    },
                                    onClick = {
                                        showOverflow = false
                                        viewModel.togglePinned()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete") },
                                    onClick = {
                                        showOverflow = false
                                        showDeleteConfirm = true
                                    },
                                )
                            }
                        }
                    }
                },
            )
            }
        },
        bottomBar = {
            if (!state.isLoading && !state.notFound) {
                EditorBottomBar(
                    state = state,
                    onUndo = viewModel::undo,
                    onRedo = viewModel::redo,
                    onFormat = viewModel::applyFormatting,
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when {
                state.isLoading -> Text(
                    text = "Opening…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(
                        horizontal = adaptiveLayout.pageMargin,
                        vertical = Spacing.xl,
                    ),
                )
                state.notFound -> Column(
                    modifier = Modifier.padding(
                        horizontal = adaptiveLayout.pageMargin,
                        vertical = Spacing.xl,
                    ),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    Text(
                        text = "This piece could not be found.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = "It may have been moved to the trash.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                else -> {
                    (saveState as? SaveState.Failed)?.let { failed ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = adaptiveLayout.pageMargin),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = failed.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = viewModel::saveNow) {
                                Text("Retry")
                            }
                        }
                    }
                    EditorFields(state = state, viewModel = viewModel)
                }
            }
        }
    }

    if (showMetadata) {
        MetadataSheet(
            state = state,
            viewModel = viewModel,
            onChangeType = {
                showMetadata = false
                showTypePicker = true
            },
            onDismiss = { showMetadata = false },
        )
    }

    if (showTypePicker) {
        TypePickerSheet(
            title = "Type",
            selectedType = state.type,
            selectedCustomName = state.customTypeName,
            customConfirmLabel = "Use this form",
            onDismiss = { showTypePicker = false },
            onPick = { type, customName ->
                showTypePicker = false
                viewModel.setType(type, customName)
            },
        )
    }

    if (showThemePicker) {
        ThemePickerSheet(
            level = ThemeLevel.WRITING,
            selectedThemeId = state.themeId,
            appTheme = appTheme,
            onPick = { themeId ->
                showThemePicker = false
                viewModel.setTheme(themeId)
            },
            onDismiss = { showThemePicker = false },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Move to trash?") },
            text = {
                Text(
                    "“${state.title.ifBlank { "Untitled" }}” will move to " +
                        "the trash, where it can be restored for 30 days.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.moveToTrash(onBack)
                    },
                ) { Text("Move to trash") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Keep writing")
                }
            },
        )
    }
}

@Suppress("DEPRECATION") // value-based field: VM owns text+selection
@Composable
private fun EditorFields(state: EditorUiState, viewModel: EditorViewModel) {
    val prefs = state.editorPreferences
    val bodyFocus = remember { FocusRequester() }

    // A brand-new piece opens ready to write; an existing one opens
    // for reading first, without the keyboard covering it.
    LaunchedEffect(state.isLoading) {
        if (!state.isLoading && state.body.text.isEmpty()) {
            bodyFocus.requestFocus()
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
    Column(
        modifier = Modifier
            .widthIn(max = adaptiveLayout.textMaxWidth)
            .fillMaxWidth()
            .fillMaxSize()
            .padding(horizontal = adaptiveLayout.pageMargin),
    ) {
        BasicTextField(
            value = state.title,
            onValueChange = viewModel::onTitleChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.headlineMedium.copy(
                color = MaterialTheme.colorScheme.onBackground,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Spacing.md)
                .semantics { contentDescription = "Title" },
            decorationBox = { inner ->
                if (state.title.isEmpty()) {
                    Text(
                        text = "Title",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                            .copy(alpha = 0.6f),
                    )
                }
                inner()
            },
        )

        if (state.subtitle.isNotBlank()) {
            Text(
                text = state.subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontStyle = FontStyle.Italic,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Spacing.xs),
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = Spacing.lg),
            color = MaterialTheme.colorScheme.outlineVariant,
        )

        BasicTextField(
            value = state.body,
            onValueChange = viewModel::onBodyChange,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = LoraFamily,
                fontSize = prefs.fontSizeSp.sp,
                lineHeight = (prefs.fontSizeSp * prefs.lineSpacing).sp,
                textAlign = if (prefs.alignment == TextAlignment.CENTER) {
                    TextAlign.Center
                } else {
                    TextAlign.Start
                },
                color = MaterialTheme.colorScheme.onBackground,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .focusRequester(bodyFocus)
                .semantics { contentDescription = "Body" },
            decorationBox = { inner ->
                if (state.body.text.isEmpty()) {
                    Text(
                        text = "Start writing…",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = prefs.fontSizeSp.sp,
                            lineHeight = (prefs.fontSizeSp * prefs.lineSpacing).sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                            .copy(alpha = 0.6f),
                    )
                }
                inner()
            },
        )
    }
    }
}

@Composable
private fun EditorBottomBar(
    state: EditorUiState,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onFormat: (MarkdownAction) -> Unit,
) {
    val layout = adaptiveLayout
    Column(modifier = Modifier.imePadding()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        if (layout.compactHeight) {
            // Landscape / split-screen: one scrollable row instead of
            // two, so the page keeps most of the short window.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = layout.pageMargin),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FormatButtons(onFormat)
                TextButton(onClick = onUndo, enabled = state.canUndo) {
                    Text("Undo", maxLines = 1)
                }
                TextButton(onClick = onRedo, enabled = state.canRedo) {
                    Text("Redo", maxLines = 1)
                }
                if (state.editorPreferences.showWordCount) {
                    Text(
                        text = countsText(
                            state.wordCount,
                            state.characterCount,
                            compact = true,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.padding(start = Spacing.sm),
                    )
                }
            }
            return@Column
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = layout.pageMargin),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FormatButtons(onFormat)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = layout.pageMargin, vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (state.editorPreferences.showWordCount) {
                Text(
                    text = countsText(
                        state.wordCount,
                        state.characterCount,
                        compact = layout.compactChrome,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Box(modifier = Modifier.weight(1f))
            }
            TextButton(onClick = onUndo, enabled = state.canUndo) {
                Text("Undo", maxLines = 1)
            }
            TextButton(onClick = onRedo, enabled = state.canRedo) {
                Text("Redo", maxLines = 1)
            }
        }
    }
}

@Composable
private fun FormatButtons(onFormat: (MarkdownAction) -> Unit) {
    TextButton(
        onClick = { onFormat(MarkdownAction.BOLD) },
        modifier = Modifier.semantics { contentDescription = "Bold" },
    ) {
        Text(
            "B",
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = LoraFamily,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            ),
        )
    }
    TextButton(
        onClick = { onFormat(MarkdownAction.ITALIC) },
        modifier = Modifier.semantics { contentDescription = "Italic" },
    ) {
        Text(
            "I",
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = LoraFamily,
                fontStyle = FontStyle.Italic,
            ),
        )
    }
    TextButton(onClick = { onFormat(MarkdownAction.QUOTE) }) {
        Text("> Quote", maxLines = 1)
    }
    TextButton(onClick = { onFormat(MarkdownAction.RULE) }) {
        Text("— Rule", maxLines = 1)
    }
}

/** "Saving…" → "Saved · 21:43", per the UI/UX spec. */
internal fun saveIndicatorText(
    saveState: SaveState,
    zone: ZoneId = ZoneId.systemDefault(),
    compact: Boolean = false,
): String = when (saveState) {
    is SaveState.Saving -> "Saving…"
    is SaveState.Unsaved -> "Unsaved"
    is SaveState.Failed -> "Not saved"
    // Narrow toolbars keep the reassurance, drop the clock.
    is SaveState.Saved -> if (compact) {
        "Saved"
    } else {
        "Saved · " + DateTimeFormatter.ofPattern("HH:mm")
            .withZone(zone)
            .format(Instant.ofEpochMilli(saveState.atMs))
    }
}

/** Quiet live counts: "1,240 words · 7,893 characters". */
internal fun countsText(
    words: Int,
    characters: Int,
    compact: Boolean = false,
): String {
    val format = NumberFormat.getIntegerInstance()
    val wordPart = "${format.format(words)} ${if (words == 1) "word" else "words"}"
    if (compact) return wordPart
    val charPart = "${format.format(characters)} " +
        if (characters == 1) "character" else "characters"
    return "$wordPart · $charPart"
}

/** Top bar opacity while typing; near-invisible, still tappable. */
private const val CHROME_FADED_ALPHA = 0.15f

/** Idle time after the last keystroke before the top bar returns. */
private const val CHROME_IDLE_MS = 2_500L
