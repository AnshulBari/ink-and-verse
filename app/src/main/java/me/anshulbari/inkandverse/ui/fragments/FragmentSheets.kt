package me.anshulbari.inkandverse.ui.fragments

import me.anshulbari.inkandverse.ui.adaptive.adaptiveLayout

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import me.anshulbari.inkandverse.data.local.FragmentEntity
import me.anshulbari.inkandverse.ui.theme.Spacing

/**
 * Editing a fragment in place: its text (line breaks kept exactly)
 * and its tags, saved together. Nothing else to fill in — a fragment
 * stays lighter than a writing until it becomes one.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FragmentEditSheet(
    fragment: FragmentEntity,
    initialTags: List<String>,
    tagSuggestions: List<String>,
    onSave: (text: String, tags: List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember(fragment.id) { mutableStateOf(fragment.text) }
    var tags by remember(fragment.id) { mutableStateOf(initialTags) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = adaptiveLayout.pageMargin)
                .padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            Text("Fragment", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("Catch a line before it goes…") },
                textStyle = MaterialTheme.typography.bodyLarge,
                minLines = 3,
                maxLines = 10,
                modifier = Modifier.fillMaxWidth(),
            )
            TagEditor(
                tags = tags,
                suggestions = tagSuggestions,
                onTagsChange = { tags = it },
            )
            Button(
                onClick = { onSave(text, tags) },
                enabled = text.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save") }
        }
    }
}

/** Tagging without touching the text, from the long-press actions. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FragmentTagSheet(
    fragment: FragmentEntity,
    initialTags: List<String>,
    tagSuggestions: List<String>,
    onSave: (tags: List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var tags by remember(fragment.id) { mutableStateOf(initialTags) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = adaptiveLayout.pageMargin)
                .padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            Text("Tags", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = fragment.text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
            )
            TagEditor(
                tags = tags,
                suggestions = tagSuggestions,
                onTagsChange = { tags = it },
            )
            Button(
                onClick = { onSave(tags) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save tags") }
        }
    }
}

/** Long-press actions for one fragment. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FragmentActionsSheet(
    fragment: FragmentEntity,
    onEdit: () -> Unit,
    onTag: () -> Unit,
    onConvert: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = adaptiveLayout.pageMargin)
                .padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(
                text = fragment.text,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 3,
                modifier = Modifier.padding(bottom = Spacing.md),
            )
            ActionRow("Edit", onEdit)
            ActionRow("Tag", onTag)
            ActionRow("Convert to writing", onConvert)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ActionRow("Delete", onDelete, destructive = true)
        }
    }
}

@Composable
private fun ActionRow(
    label: String,
    onClick: () -> Unit,
    destructive: Boolean = false,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Spacing.minTouchTarget)
            .clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (destructive) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
    }
}

/**
 * After a type is picked for conversion: the fragment has become the
 * piece, so removing it is the default — keeping it is one tap away.
 */
@Composable
fun ConvertKeepDialog(
    onRemoveFragment: () -> Unit,
    onKeepFragment: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Keep the fragment?") },
        text = {
            Text(
                "The fragment becomes the piece, tags and all. " +
                    "Remove it from Fragments, or keep the original line too?",
            )
        },
        confirmButton = {
            TextButton(onClick = onRemoveFragment) {
                Text("Remove fragment")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                TextButton(onClick = onKeepFragment) { Text("Keep it") }
            }
        },
    )
}

/** Tag chips with removal, a new-tag field, and known-tag suggestions. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun TagEditor(
    tags: List<String>,
    suggestions: List<String>,
    onTagsChange: (List<String>) -> Unit,
) {
    var input by remember { mutableStateOf("") }

    fun add(raw: String) {
        val tag = raw.trim().trim(',')
        if (tag.isBlank()) return
        if (tags.none { it.equals(tag, ignoreCase = true) }) {
            onTagsChange(tags + tag)
        }
        input = ""
    }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(
            text = "TAGS",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (tags.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                tags.forEach { tag ->
                    InputChip(
                        selected = true,
                        onClick = { onTagsChange(tags - tag) },
                        label = { Text(tag) },
                        trailingIcon = {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "Remove tag $tag",
                            )
                        },
                    )
                }
            }
        }
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            label = { Text("Add a tag") },
            placeholder = { Text("e.g. Love, Rain, Childhood") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { add(input) }),
            modifier = Modifier.fillMaxWidth(),
        )
        val visibleSuggestions = suggestions.filter { suggestion ->
            tags.none { it.equals(suggestion, ignoreCase = true) } &&
                (input.isBlank() ||
                    suggestion.contains(input.trim(), ignoreCase = true))
        }.take(8)
        if (visibleSuggestions.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                visibleSuggestions.forEach { suggestion ->
                    FilterChip(
                        selected = false,
                        onClick = { add(suggestion) },
                        label = { Text(suggestion) },
                    )
                }
            }
        }
    }
}
