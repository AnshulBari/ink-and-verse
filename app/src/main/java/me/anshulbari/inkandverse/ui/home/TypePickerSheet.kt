package me.anshulbari.inkandverse.ui.home

import me.anshulbari.inkandverse.ui.adaptive.adaptiveLayout

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import me.anshulbari.inkandverse.data.local.WritingType
import me.anshulbari.inkandverse.ui.theme.Spacing

/** The six named forms; Custom is the free-text seventh option. */
val namedWritingTypes: List<WritingType> = WritingType.entries
    .filter { it != WritingType.CUSTOM }

/**
 * Type picker sheet, shared by New Writing on Home and (later) the
 * editor's type label and fragment conversion. Picking a named type
 * confirms immediately; Custom asks for its name first. Changing type
 * never touches title, body, tags, collection, or theme.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TypePickerSheet(
    onDismiss: () -> Unit,
    onPick: (type: WritingType, customTypeName: String?) -> Unit,
    title: String = "New Writing",
    selectedType: WritingType? = null,
    selectedCustomName: String? = null,
    customConfirmLabel: String = "Begin",
) {
    var customSelected by remember {
        mutableStateOf(selectedType == WritingType.CUSTOM)
    }
    var customName by remember { mutableStateOf(selectedCustomName ?: "") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = adaptiveLayout.pageMargin)
                .padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(title, style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "What form is this piece taking?",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = Spacing.md),
            )

            namedWritingTypes.forEach { type ->
                TypeRow(
                    label = type.label,
                    selected = type == selectedType,
                    onClick = { onPick(type, null) },
                )
            }
            TypeRow(
                label = WritingType.CUSTOM.label,
                selected = customSelected,
                onClick = { customSelected = true },
            )

            if (customSelected) {
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text("Name this form") },
                    placeholder = { Text("e.g. Ghazal, Diary entry, Screenplay") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Spacing.sm),
                )
                Button(
                    onClick = { onPick(WritingType.CUSTOM, customName) },
                    enabled = customName.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Spacing.md),
                ) {
                    Text(customConfirmLabel)
                }
            }
        }
    }
}

@Composable
private fun TypeRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Spacing.minTouchTarget)
            .clickable(onClick = onClick)
            .padding(vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}
