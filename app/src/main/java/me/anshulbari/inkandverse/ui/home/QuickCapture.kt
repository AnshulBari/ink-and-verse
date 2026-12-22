package me.anshulbari.inkandverse.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import me.anshulbari.inkandverse.ui.theme.Spacing

/**
 * The quiet field on Home: a line, a metaphor, an idea — saved
 * straight to Fragments on submit, with a subtle confirmation. It
 * never creates a full writing; that is what New Writing is for.
 */
@Composable
fun QuickCapture(
    onCapture: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var text by remember { mutableStateOf("") }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            placeholder = { Text("Catch a line before it goes…") },
            textStyle = MaterialTheme.typography.bodyLarge,
            minLines = 1,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = {
                onCapture(text)
                text = ""
            },
            enabled = text.isNotBlank(),
            modifier = Modifier.align(Alignment.End),
        ) {
            Text("Catch it")
        }
    }
}
