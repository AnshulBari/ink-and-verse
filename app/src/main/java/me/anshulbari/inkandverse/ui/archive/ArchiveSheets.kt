package me.anshulbari.inkandverse.ui.archive

import me.anshulbari.inkandverse.ui.adaptive.adaptiveLayout

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import me.anshulbari.inkandverse.data.local.WritingType
import me.anshulbari.inkandverse.ui.theme.LiteraryThemes
import me.anshulbari.inkandverse.ui.theme.Spacing

/**
 * Type and theme filters for the Archive. They apply across Timeline,
 * Calendar, and On This Day alike; the two axes stay independent.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun ArchiveFilterSheet(
    filters: ArchiveFilters,
    onApply: (ArchiveFilters) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember(filters) { mutableStateOf(filters) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = adaptiveLayout.pageMargin)
                .padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text(
                text = "Filter the archive",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = "Applies to Timeline, Calendar, and On This Day.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(
                text = "TYPE",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                FilterChip(
                    selected = draft.type == null,
                    onClick = { draft = draft.copy(type = null) },
                    label = { Text("All types") },
                )
                WritingType.entries
                    .filter { it != WritingType.CUSTOM }
                    .forEach { type ->
                        FilterChip(
                            selected = draft.type == type,
                            onClick = { draft = draft.copy(type = type) },
                            label = { Text(type.label) },
                        )
                    }
            }

            Text(
                text = "THEME",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                FilterChip(
                    selected = draft.themeId == null,
                    onClick = { draft = draft.copy(themeId = null) },
                    label = { Text("All themes") },
                )
                LiteraryThemes.all.forEach { theme ->
                    FilterChip(
                        selected = draft.themeId == theme.id,
                        onClick = { draft = draft.copy(themeId = theme.id) },
                        label = { Text(theme.name) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(theme.accent)
                                    .border(1.dp, theme.divider, CircleShape),
                            )
                        },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = { draft = ArchiveFilters() }) {
                    Text("Clear")
                }
                TextButton(onClick = { onApply(draft) }) {
                    Text("Show")
                }
            }
        }
    }
}

/**
 * Pick a line of the piece being read to keep in Lines I Want to
 * Remember. Lines already saved are marked and stay saved; tapping
 * one again does nothing rather than duplicating it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RememberLineSheet(
    body: String,
    savedLines: Set<String>,
    onRemember: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val lines = remember(body) { ArchiveLogic.rememberableLines(body) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = adaptiveLayout.pageMargin)
                .padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Text(
                text = "Remember a line",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = "Saved lines live in the Archive, under Lines, " +
                    "linked back to this piece.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(Spacing.sm))
            if (lines.isEmpty()) {
                Text(
                    text = "Nothing written yet — no lines to remember.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            lines.forEach { line ->
                val saved = line in savedLines
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !saved) { onRemember(line) }
                        .heightIn(min = Spacing.minTouchTarget)
                        .padding(vertical = Spacing.sm)
                        .semantics {
                            selected = saved
                            contentDescription = if (saved) {
                                "Already remembered: $line"
                            } else {
                                "Remember this line: $line"
                            }
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodyLarge
                            .copy(fontStyle = FontStyle.Italic),
                        color = if (saved) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.weight(1f),
                    )
                    if (saved) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}
