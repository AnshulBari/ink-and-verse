package me.anshulbari.inkandverse.ui.editor

import me.anshulbari.inkandverse.ui.adaptive.adaptiveLayout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import me.anshulbari.inkandverse.data.local.WritingStatus
import me.anshulbari.inkandverse.ui.theme.Spacing

/**
 * The metadata sheet: type, status, collection, tags, subtitle,
 * description, and the read-only facts. Every change applies
 * immediately — taxonomy writes go straight to the database, subtitle
 * and description ride the same autosave as the body.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MetadataSheet(
    state: EditorUiState,
    viewModel: EditorViewModel,
    onChangeType: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = adaptiveLayout.pageMargin)
                .padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            Text("Metadata", style = MaterialTheme.typography.headlineSmall)

            // Type
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                SectionLabel("Type")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = state.typeLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onChangeType) { Text("Change") }
                }
            }

            // Status
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                SectionLabel("Status")
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    WritingStatus.entries.forEachIndexed { index, status ->
                        SegmentedButton(
                            selected = state.status == status,
                            onClick = { viewModel.setStatus(status) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = WritingStatus.entries.size,
                            ),
                        ) { Text(status.label) }
                    }
                }
            }

            // Collection
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                SectionLabel("Collection")
                CollectionRow(
                    label = "None",
                    selected = state.collectionId == null,
                    onClick = { viewModel.setCollection(null) },
                )
                state.collections.forEach { collection ->
                    CollectionRow(
                        label = collection.name,
                        selected = state.collectionId == collection.id,
                        onClick = { viewModel.setCollection(collection.id) },
                    )
                }
                NewCollectionField(
                    onCreate = viewModel::createCollectionAndShelve,
                )
            }

            // Tags
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                SectionLabel("Tags")
                if (state.tags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        state.tags.forEach { tag ->
                            InputChip(
                                selected = true,
                                onClick = {
                                    viewModel.setTags(state.tags - tag)
                                },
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
                TagInput(
                    existingTags = state.tags,
                    suggestions = state.tagSuggestions,
                    onAdd = { tag -> viewModel.setTags(state.tags + tag) },
                )
            }

            // Subtitle and description
            OutlinedTextField(
                value = state.subtitle,
                onValueChange = viewModel::onSubtitleChange,
                label = { Text("Subtitle") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.description,
                onValueChange = viewModel::onDescriptionChange,
                label = { Text("Description") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                FactRow("Created", formatTimestamp(state.createdAt))
                FactRow("Modified", formatTimestamp(state.updatedAt))
                FactRow(
                    "Length",
                    countsText(state.wordCount, state.characterCount),
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun CollectionRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Spacing.minTouchTarget),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun NewCollectionField(onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("New collection") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = {
                    if (name.isNotBlank()) {
                        onCreate(name)
                        name = ""
                    }
                },
            ),
            modifier = Modifier.weight(1f),
        )
        TextButton(
            onClick = {
                onCreate(name)
                name = ""
            },
            enabled = name.isNotBlank(),
        ) { Text("Add") }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun TagInput(
    existingTags: List<String>,
    suggestions: List<String>,
    onAdd: (String) -> Unit,
) {
    var input by remember { mutableStateOf("") }

    fun add(raw: String) {
        val tag = raw.trim().trim(',')
        if (tag.isBlank()) return
        if (existingTags.none { it.equals(tag, ignoreCase = true) }) {
            onAdd(tag)
        }
        input = ""
    }

    val visibleSuggestions = suggestions
        .filter { suggestion ->
            existingTags.none { it.equals(suggestion, ignoreCase = true) } &&
                (input.isBlank() ||
                    suggestion.contains(input.trim(), ignoreCase = true))
        }
        .take(MAX_TAG_SUGGESTIONS)

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { value ->
                    // A comma finishes the tag, like most chip inputs.
                    if (value.endsWith(",")) add(value) else input = value
                },
                label = { Text("Add a tag") },
                placeholder = { Text("Love, Nostalgia, Rain…") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { add(input) }),
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = { add(input) },
                enabled = input.isNotBlank(),
            ) { Text("Add") }
        }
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

@Composable
private fun FactRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(text = value, style = MaterialTheme.typography.bodySmall)
    }
}

internal fun formatTimestamp(
    atMs: Long,
    zone: ZoneId = ZoneId.systemDefault(),
): String {
    if (atMs <= 0L) return "—"
    return DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm")
        .withZone(zone)
        .format(Instant.ofEpochMilli(atMs))
}

private const val MAX_TAG_SUGGESTIONS = 8
