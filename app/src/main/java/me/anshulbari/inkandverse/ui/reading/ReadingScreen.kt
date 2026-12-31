package me.anshulbari.inkandverse.ui.reading

import me.anshulbari.inkandverse.ui.adaptive.adaptiveLayout

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import me.anshulbari.inkandverse.data.AppContainer
import me.anshulbari.inkandverse.data.TextAlignment
import me.anshulbari.inkandverse.ui.archive.RememberLineSheet
import me.anshulbari.inkandverse.ui.theme.InkVerseTheme
import me.anshulbari.inkandverse.ui.theme.LiteraryTheme
import me.anshulbari.inkandverse.ui.theme.LocalLiteraryTheme
import me.anshulbari.inkandverse.ui.theme.LoraFamily
import me.anshulbari.inkandverse.ui.theme.LiteraryThemes
import me.anshulbari.inkandverse.ui.theme.Spacing
import me.anshulbari.inkandverse.ui.theme.ThemeLevel
import me.anshulbari.inkandverse.ui.theme.ThemePickerSheet
import me.anshulbari.inkandverse.ui.theme.resolveTheme

/**
 * Reading mode: a pushed, full-screen, read-only view of one writing.
 * The piece opens in its own saved theme (or the app theme when it has
 * none); controls appear on tap and auto-hide, and the body renders
 * Markdown-lite over the stored text with every line break kept.
 * Typography and the temporary reading theme join from their sheets.
 */
@Composable
fun ReadingScreen(
    container: AppContainer,
    writingId: Long,
    appTheme: LiteraryTheme,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ReadingViewModel = viewModel(
        key = "reading-$writingId",
        factory = ReadingViewModel.factory(container, writingId),
    ),
) {
    val state by viewModel.uiState.collectAsState()
    val theme = resolveTheme(
        appTheme = appTheme,
        writingThemeId = state.themeId,
        temporaryThemeId = state.temporaryThemeId,
    )

    var controlsVisible by remember { mutableStateOf(true) }
    var showTypography by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }
    var showRememberLine by remember { mutableStateOf(false) }
    val sheetOpen = showTypography || showThemePicker || showRememberLine
    LaunchedEffect(controlsVisible, sheetOpen) {
        if (controlsVisible && !sheetOpen) {
            delay(CONTROLS_IDLE_MS)
            controlsVisible = false
        }
    }

    InkVerseTheme(theme = theme) {
        Surface(
            modifier = modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures { controlsVisible = !controlsVisible }
                    },
            ) {
                when {
                    state.isLoading -> ReadingMessage("Opening…")
                    state.notFound -> Column(
                        modifier = Modifier.padding(
                            horizontal = adaptiveLayout.pageMargin,
                            vertical = Spacing.xxl,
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
                    else -> ReadingBody(state = state, onEdit = onEdit)
                }

                AnimatedVisibility(
                    visible = controlsVisible,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.TopCenter),
                ) {
                    ReadingTopBar(
                        state = state,
                        onBack = onBack,
                        onEdit = onEdit,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onTypography = { showTypography = true },
                        onTheme = { showThemePicker = true },
                        onRememberLine = { showRememberLine = true },
                    )
                }
            }
        }

        if (showTypography) {
            TypographySheet(
                preferences = state.preferences,
                onFontSize = viewModel::setFontSize,
                onLineSpacing = viewModel::setLineSpacing,
                onParagraphSpacing = viewModel::setParagraphSpacing,
                onAlignment = viewModel::setAlignment,
                onDismiss = { showTypography = false },
            )
        }

        if (showRememberLine) {
            RememberLineSheet(
                body = state.body,
                savedLines = state.rememberedLines,
                onRemember = viewModel::rememberLine,
                onDismiss = { showRememberLine = false },
            )
        }

        if (showThemePicker) {
            ThemePickerSheet(
                level = ThemeLevel.READING,
                selectedThemeId = state.temporaryThemeId,
                appTheme = appTheme,
                onPick = { themeId ->
                    showThemePicker = false
                    if (themeId == null) {
                        viewModel.clearTemporaryTheme()
                    } else {
                        viewModel.setTemporaryTheme(LiteraryThemes.byId(themeId))
                    }
                },
                onDismiss = { showThemePicker = false },
            )
        }
    }
}

@Composable
private fun ReadingTopBar(
    state: ReadingUiState,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTypography: () -> Unit,
    onTheme: () -> Unit,
    onRememberLine: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.92f))
            .padding(horizontal = Spacing.sm, vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = state.typeLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.hasTemporaryTheme) {
                Text(
                    text = "${LiteraryThemes.byId(state.temporaryThemeId).name} · " +
                        "this reading only",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.semantics {
                contentDescription = if (state.isFavorite) {
                    "Remove from favorites"
                } else {
                    "Add to favorites"
                }
            },
        ) {
            Icon(
                imageVector = if (state.isFavorite) {
                    Icons.Filled.Favorite
                } else {
                    Icons.Filled.FavoriteBorder
                },
                contentDescription = null,
                tint = if (state.isFavorite) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
        if (adaptiveLayout.compactChrome) {
            // Back + type + favourite + Lines + Aa + Theme + Edit
            // does not fit a narrow window or a large font scale;
            // the two sheet actions move into overflow.
            var overflowOpen by remember { mutableStateOf(false) }
            Box {
                IconButton(onClick = { overflowOpen = true }) {
                    Icon(
                        Icons.Filled.MoreVert,
                        contentDescription = "More reading actions",
                    )
                }
                DropdownMenu(
                    expanded = overflowOpen,
                    onDismissRequest = { overflowOpen = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Remember a line") },
                        onClick = {
                            overflowOpen = false
                            onRememberLine()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Reading theme") },
                        onClick = {
                            overflowOpen = false
                            onTheme()
                        },
                    )
                }
            }
        } else {
            TextButton(
                onClick = onRememberLine,
                modifier = Modifier.semantics {
                    contentDescription =
                        "Remember a line from this piece"
                },
            ) { Text("Lines", maxLines = 1) }
            TextButton(
                onClick = onTheme,
                modifier = Modifier.semantics {
                    contentDescription =
                        "Reading theme, for this reading only"
                },
            ) { Text("Theme", maxLines = 1) }
        }
        TextButton(
            onClick = onTypography,
            modifier = Modifier.semantics {
                contentDescription = "Typography"
            },
        ) { Text("Aa", maxLines = 1) }
        TextButton(onClick = onEdit) { Text("Edit", maxLines = 1) }
    }
}

@Composable
private fun ReadingBody(state: ReadingUiState, onEdit: () -> Unit) {
    val prefs = state.preferences
    val theme = LocalLiteraryTheme.current
    val blocks = remember(state.body) { MarkdownRender.parse(state.body) }
    val alignment = if (prefs.alignment == TextAlignment.CENTER) {
        TextAlign.Center
    } else {
        TextAlign.Start
    }
    val fontSize = prefs.fontSizeSp + theme.bodySizeBiasSp
    val lineHeight = fontSize * prefs.lineSpacing * theme.lineHeightBias
    val bodyStyle = MaterialTheme.typography.bodyLarge.copy(
        fontFamily = LoraFamily,
        fontSize = fontSize.sp,
        lineHeight = lineHeight.sp,
        textAlign = alignment,
        color = MaterialTheme.colorScheme.onBackground,
    )

    // Centred, width-capped column: on wide windows the measure
    // stays book-like instead of stretching across the screen.
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
    Column(
        modifier = Modifier
            .widthIn(max = adaptiveLayout.textMaxWidth)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            // Wider margins than the editor's, per the spec.
            .padding(horizontal = adaptiveLayout.readingMargin)
            .padding(
                top = if (adaptiveLayout.compactHeight) {
                    Spacing.xl
                } else {
                    Spacing.xxxl
                },
                bottom = Spacing.xxxl,
            ),
    ) {
        Text(
            text = state.displayTitle,
            style = MaterialTheme.typography.headlineMedium.copy(
                textAlign = alignment,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        state.subtitle?.takeIf { it.isNotBlank() }?.let { subtitle ->
            Spacer(Modifier.height(Spacing.sm))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontStyle = FontStyle.Italic,
                    textAlign = alignment,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(Spacing.xl))

        if (state.body.isBlank()) {
            Text(
                text = "Nothing written yet.",
                style = bodyStyle.copy(fontStyle = FontStyle.Italic),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(Spacing.md))
            TextButton(
                onClick = onEdit,
                modifier = Modifier.align(
                    if (alignment == TextAlign.Center) {
                        Alignment.CenterHorizontally
                    } else {
                        Alignment.Start
                    },
                ),
            ) { Text("Begin writing") }
            return@Column
        }

        SelectionContainer {
            Column {
                blocks.forEachIndexed { index, block ->
                    when (block) {
                        is ReadingBlock.Blank ->
                            // Blank lines render at full line height,
                            // exactly as many as were stored.
                            Spacer(Modifier.height((lineHeight * block.count).dp))
                        else -> {
                            val previous = blocks.getOrNull(index - 1)
                            if (index > 0 && previous !is ReadingBlock.Blank) {
                                Spacer(
                                    Modifier.height(
                                        (fontSize * prefs.paragraphSpacing).dp,
                                    ),
                                )
                            }
                            ReadingBlockView(
                                block = block,
                                bodyStyle = bodyStyle,
                                fontSize = fontSize,
                                lineHeight = lineHeight,
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun ReadingBlockView(
    block: ReadingBlock,
    bodyStyle: androidx.compose.ui.text.TextStyle,
    fontSize: Float,
    lineHeight: Float,
) {
    when (block) {
        is ReadingBlock.Paragraph -> Text(
            text = annotatedLines(block.lines),
            style = bodyStyle,
            modifier = Modifier.fillMaxWidth(),
        )
        is ReadingBlock.Heading -> Text(
            text = annotatedLines(listOf(block.spans)),
            style = bodyStyle.copy(
                fontSize = (fontSize * if (block.level == 1) 1.4f else 1.2f).sp,
                lineHeight = (lineHeight * if (block.level == 1) 1.3f else 1.2f).sp,
                fontWeight = FontWeight.SemiBold,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        is ReadingBlock.Quote -> Row(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height((lineHeight * block.lines.size).dp)
                    .background(MaterialTheme.colorScheme.primary),
            )
            Spacer(Modifier.width(Spacing.lg))
            Text(
                text = annotatedLines(block.lines),
                style = bodyStyle.copy(
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                modifier = Modifier.weight(1f),
            )
        }
        ReadingBlock.Rule -> Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = Spacing.sm),
            horizontalArrangement = Arrangement.Center,
        ) {
            HorizontalDivider(
                modifier = Modifier.width(72.dp),
                color = MaterialTheme.colorScheme.outline,
            )
        }
        is ReadingBlock.Blank -> Unit // handled by the caller
    }
}

/** Lines joined with real line breaks; spans keep their emphasis. */
private fun annotatedLines(lines: List<List<ReadingSpan>>) =
    buildAnnotatedString {
        lines.forEachIndexed { lineIndex, spans ->
            if (lineIndex > 0) append("\n")
            spans.forEach { span ->
                withStyle(
                    SpanStyle(
                        fontWeight = if (span.bold) FontWeight.Bold else null,
                        fontStyle = if (span.italic) FontStyle.Italic else null,
                    ),
                ) {
                    append(span.text)
                }
            }
        }
    }

@Composable
private fun ReadingMessage(message: String) {
    Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(
            horizontal = adaptiveLayout.pageMargin,
            vertical = Spacing.xxl,
        ),
    )
}

/** Idle time before reading controls fade away. */
private const val CONTROLS_IDLE_MS = 3_500L
