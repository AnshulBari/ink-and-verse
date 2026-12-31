package me.anshulbari.inkandverse.ui.theme

import me.anshulbari.inkandverse.ui.adaptive.adaptiveLayout

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Theme picker for the two per-piece levels. The same sheet serves
 * both; [level] changes only the wording and what a null pick means:
 *
 * - [ThemeLevel.WRITING]: picking saves the theme on the writing;
 *   null means "follow the app theme", stored as absence.
 * - [ThemeLevel.READING]: picking re-skins this reading session only;
 *   null clears the temporary override back to the saved theme.
 *
 * The app level keeps its full gallery with live preview.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemePickerSheet(
    level: ThemeLevel,
    selectedThemeId: String?,
    appTheme: LiteraryTheme,
    onPick: (themeId: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    require(level != ThemeLevel.APP) { "App theme uses the gallery" }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = adaptiveLayout.pageMargin)
                .padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(level.title, style = MaterialTheme.typography.headlineSmall)
            Text(
                text = when (level) {
                    ThemeLevel.WRITING ->
                        "Saved with this piece and applied whenever it " +
                            "opens. Changing the app theme never " +
                            "overwrites it."
                    ThemeLevel.READING ->
                        "Re-skins this reading session only. The " +
                            "piece's saved theme is untouched, and " +
                            "leaving Reading discards this choice."
                    ThemeLevel.APP -> ""
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = Spacing.md),
            )

            ThemeRow(
                name = when (level) {
                    ThemeLevel.WRITING -> "Follow app theme"
                    ThemeLevel.READING -> "Saved theme"
                    ThemeLevel.APP -> ""
                },
                detail = when (level) {
                    ThemeLevel.WRITING -> "Currently ${appTheme.name}"
                    ThemeLevel.READING ->
                        "Back to this piece's own theme"
                    ThemeLevel.APP -> ""
                },
                swatches = listOf(
                    appTheme.background,
                    appTheme.surface,
                    appTheme.accent,
                ),
                divider = appTheme.divider,
                selected = selectedThemeId == null,
                onClick = { onPick(null) },
            )

            LiteraryThemes.all.forEach { theme ->
                ThemeRow(
                    name = theme.name,
                    detail = theme.mood,
                    swatches = listOf(
                        theme.background,
                        theme.surface,
                        theme.accent,
                        theme.textPrimary,
                    ),
                    divider = theme.divider,
                    selected = theme.id == selectedThemeId,
                    onClick = { onPick(theme.id) },
                )
            }
        }
    }
}

@Composable
private fun ThemeRow(
    name: String,
    detail: String,
    swatches: List<androidx.compose.ui.graphics.Color>,
    divider: androidx.compose.ui.graphics.Color,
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
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Column(modifier = Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyLarge)
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            swatches.forEach { swatch ->
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(swatch)
                        .border(1.dp, divider, CircleShape),
                )
            }
        }
    }
}
