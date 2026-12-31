package me.anshulbari.inkandverse.ui.theme

import me.anshulbari.inkandverse.ui.adaptive.adaptiveLayout

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/**
 * Which level a gallery instance is choosing for. The header names the
 * level so the scope of Apply is never ambiguous (see UI/UX spec).
 */
enum class ThemeLevel(val title: String, val applyLabel: String) {
    APP("App theme", "Apply to app"),
    WRITING("Theme for this writing", "Apply to this writing"),
    READING("For this reading only", "Use for this reading"),
}

private const val SAMPLE_TITLE = "The Hour Before Rain"
private const val SAMPLE_BODY =
    "The street holds its breath in amber light,\n" +
        "and every window keeps a small, lit promise.\n" +
        "I write your name the way the rain arrives —\n" +
        "slowly, then all at once, then everywhere."

/**
 * Grid of theme cards with a full-screen live preview. One component for
 * all three levels; [level] only changes the wording.
 */
@Composable
fun ThemeGallery(
    level: ThemeLevel,
    selectedTheme: LiteraryTheme,
    onApply: (LiteraryTheme) -> Unit,
    modifier: Modifier = Modifier,
    onResetToDefault: (() -> Unit)? = null,
) {
    var previewTheme by remember { mutableStateOf<LiteraryTheme?>(null) }
    val preview = previewTheme

    if (preview != null) {
        ThemePreview(
            theme = preview,
            level = level,
            isSelected = preview.id == selectedTheme.id,
            onApply = {
                onApply(preview)
                previewTheme = null
            },
            onBack = { previewTheme = null },
            modifier = modifier,
        )
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = adaptiveLayout.pageMargin, vertical = Spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(level.title, style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Ten atmospheres for ten kinds of writing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (onResetToDefault != null && selectedTheme.id != LiteraryThemes.default.id) {
                TextButton(onClick = onResetToDefault) {
                    Text(
                        if (adaptiveLayout.compactChrome) {
                            "Reset"
                        } else {
                            "Reset to default"
                        },
                        maxLines = 1,
                    )
                }
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = adaptiveLayout.themeGridMinCell),
            contentPadding = PaddingValues(
                start = Spacing.lg,
                end = Spacing.lg,
                bottom = Spacing.xl,
            ),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            items(LiteraryThemes.all, key = { it.id }) { theme ->
                ThemeCard(
                    theme = theme,
                    isSelected = theme.id == selectedTheme.id,
                    onClick = { previewTheme = theme },
                )
            }
        }
    }
}

@Composable
private fun ThemeCard(
    theme: LiteraryTheme,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val shape = MaterialTheme.shapes.medium
    Column(
        modifier = Modifier
            .clip(shape)
            .background(theme.background)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) theme.accent else theme.divider,
                shape = shape,
            )
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                selected = isSelected
                contentDescription =
                    "${theme.name} theme. ${theme.mood}." +
                        if (isSelected) " Currently applied." else ""
            }
            .padding(Spacing.lg),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                theme.name,
                style = MaterialTheme.typography.titleLarge,
                color = theme.textPrimary,
                modifier = Modifier.weight(1f),
            )
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(theme.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = null,
                        tint = theme.onAccent,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(Spacing.xs))
        Text(
            SAMPLE_TITLE,
            style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
            color = theme.textPrimary,
        )
        Text(
            "slowly, then all at once…",
            style = MaterialTheme.typography.bodyMedium,
            color = theme.textSecondary,
        )
        Spacer(Modifier.height(Spacing.md))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            listOf(theme.background, theme.surface, theme.accent, theme.textPrimary)
                .forEach { swatch ->
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(1.dp, theme.divider, CircleShape),
                    )
                }
        }
        Spacer(Modifier.height(Spacing.sm))
        Text(
            theme.mood,
            style = MaterialTheme.typography.bodySmall,
            color = theme.textSecondary,
        )
    }
}

/** Full-screen live preview over sample text, in the previewed theme. */
@Composable
private fun ThemePreview(
    theme: LiteraryTheme,
    level: ThemeLevel,
    isSelected: Boolean,
    onApply: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    InkVerseTheme(theme = theme) {
        Surface(
            modifier = modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = adaptiveLayout.pageMargin),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = Spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to theme gallery",
                        )
                    }
                    Column {
                        Text(theme.name, style = MaterialTheme.typography.titleLarge)
                        Text(
                            level.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = Spacing.xl),
                ) {
                    Text(SAMPLE_TITLE, style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(Spacing.sm))
                    Text(
                        theme.mood,
                        style = MaterialTheme.typography.bodyMedium
                            .copy(fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(Spacing.xl))
                    Text(SAMPLE_BODY, style = MaterialTheme.typography.bodyLarge)
                }
                if (isSelected) {
                    Text(
                        "This theme is currently applied.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = Spacing.sm),
                    )
                }
                Button(
                    onClick = onApply,
                    enabled = !isSelected,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = Spacing.lg)
                        .heightIn(min = Spacing.minTouchTarget),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = theme.accent,
                        contentColor = theme.onAccent,
                        disabledContainerColor = theme.selection,
                        disabledContentColor = theme.textSecondary,
                    ),
                ) {
                    Text(if (isSelected) "Applied" else level.applyLabel)
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ThemeGalleryPreview() {
    InkVerseTheme {
        ThemeGallery(
            level = ThemeLevel.APP,
            selectedTheme = LiteraryThemes.default,
            onApply = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ThemeCardMidnightPreview() {
    InkVerseTheme(theme = LiteraryThemes.Midnight) {
        Surface(color = Color.Transparent) {
            ThemeCard(theme = LiteraryThemes.Midnight, isSelected = true, onClick = {})
        }
    }
}
