package me.anshulbari.inkandverse.ui.library

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.anshulbari.inkandverse.data.local.TagEntity
import me.anshulbari.inkandverse.data.local.WritingEntity
import me.anshulbari.inkandverse.data.local.WritingStatus
import me.anshulbari.inkandverse.ui.home.HomeFormatting
import me.anshulbari.inkandverse.ui.theme.LiteraryTheme
import me.anshulbari.inkandverse.ui.theme.LiteraryThemes
import me.anshulbari.inkandverse.ui.theme.Spacing

/** Quiet group header ("Pinned" / "Everything else"). */
@Composable
internal fun LibrarySectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = Spacing.md, bottom = Spacing.xs),
    )
}

/**
 * One Library entry, list or grid. Title (or "Untitled"), opening
 * lines, type and modified date, theme swatch dot, first two tags
 * plus "+n", favorite/pin icons, and a Draft badge — the full entry
 * anatomy from the spec, shared by both view modes.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LibraryEntry(
    writing: WritingEntity,
    tags: List<TagEntity>,
    appTheme: LiteraryTheme,
    nowMillis: Long,
    grid: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (grid) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
            ),
            modifier = modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        ) {
            EntryContent(
                writing = writing,
                tags = tags,
                appTheme = appTheme,
                nowMillis = nowMillis,
                previewLines = 4,
                modifier = Modifier
                    .heightIn(min = 168.dp)
                    .padding(Spacing.lg),
            )
        }
    } else {
        Column(modifier = modifier.fillMaxWidth()) {
            EntryContent(
                writing = writing,
                tags = tags,
                appTheme = appTheme,
                nowMillis = nowMillis,
                previewLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick,
                    )
                    .heightIn(min = Spacing.minTouchTarget)
                    .padding(vertical = Spacing.md),
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun EntryContent(
    writing: WritingEntity,
    tags: List<TagEntity>,
    appTheme: LiteraryTheme,
    nowMillis: Long,
    previewLines: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Text(
                text = writing.displayTitle,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (writing.isPinned) {
                Icon(
                    Icons.Filled.Star,
                    contentDescription = "Pinned",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            if (writing.isFavorite) {
                Icon(
                    Icons.Filled.Favorite,
                    contentDescription = "Favorite",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        val preview = HomeFormatting.openingLines(writing.body, previewLines)
        if (preview.isNotBlank()) {
            Text(
                text = preview,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = previewLines,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            ThemeDot(writing = writing, appTheme = appTheme)
            Text(
                text = "${writing.typeLabel} · " +
                    HomeFormatting.editedAgo(writing.updatedAt, nowMillis),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (writing.status == WritingStatus.DRAFT) {
                DraftBadge()
            }
        }
        val chips = LibraryLogic.tagChips(tags)
        if (chips.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                chips.forEach { chip ->
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            text = if (chip.startsWith("+")) chip else "#$chip",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(
                                horizontal = Spacing.sm,
                                vertical = Spacing.xxs,
                            ),
                        )
                    }
                }
            }
        }
    }
}

/**
 * The piece's own theme at a glance. No saved theme means it follows
 * the app theme, and the dot says so instead of pretending otherwise.
 */
@Composable
private fun ThemeDot(writing: WritingEntity, appTheme: LiteraryTheme) {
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

@Composable
private fun DraftBadge() {
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Text(
            text = "Draft",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(
                horizontal = Spacing.sm,
                vertical = Spacing.xxs,
            ),
        )
    }
}
