package me.anshulbari.inkandverse.ui.reading

import me.anshulbari.inkandverse.ui.adaptive.adaptiveLayout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import java.util.Locale
import me.anshulbari.inkandverse.data.AppPreferences
import me.anshulbari.inkandverse.data.ReadingPreferences
import me.anshulbari.inkandverse.data.TextAlignment
import me.anshulbari.inkandverse.ui.theme.LoraFamily
import me.anshulbari.inkandverse.ui.theme.Spacing

/**
 * Reading typography: size, line spacing, paragraph spacing, and
 * alignment (center matters for poetry). These are reading
 * preferences — they persist across pieces and sessions, unlike the
 * temporary reading theme — and every change previews live on the
 * sample and on the piece behind the sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TypographySheet(
    preferences: ReadingPreferences,
    onFontSize: (Float) -> Unit,
    onLineSpacing: (Float) -> Unit,
    onParagraphSpacing: (Float) -> Unit,
    onAlignment: (TextAlignment) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = adaptiveLayout.pageMargin)
                .padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text("Typography", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "How every piece is set for reading. " +
                        "Saved on this device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = "The street holds its breath in amber light,\n" +
                    "and every window keeps a small, lit promise.",
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = LoraFamily,
                    fontSize = preferences.fontSizeSp.sp,
                    lineHeight = (preferences.fontSizeSp *
                        preferences.lineSpacing).sp,
                    textAlign = if (preferences.alignment == TextAlignment.CENTER) {
                        TextAlign.Center
                    } else {
                        TextAlign.Start
                    },
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            TypographySlider(
                label = "Text size",
                valueText = formatValue(preferences.fontSizeSp, "sp"),
                value = preferences.fontSizeSp,
                valueRange = AppPreferences.MIN_FONT_SIZE..
                    AppPreferences.MAX_FONT_SIZE,
                steps = 27,
                onValueChange = onFontSize,
            )
            TypographySlider(
                label = "Line spacing",
                valueText = formatValue(preferences.lineSpacing, "×"),
                value = preferences.lineSpacing,
                valueRange = AppPreferences.MIN_LINE_SPACING..
                    AppPreferences.MAX_LINE_SPACING,
                steps = 19,
                onValueChange = onLineSpacing,
            )
            TypographySlider(
                label = "Paragraph spacing",
                valueText = formatValue(preferences.paragraphSpacing, "×"),
                value = preferences.paragraphSpacing,
                valueRange = 0.5f..2.5f,
                steps = 19,
                onValueChange = onParagraphSpacing,
            )

            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text(
                    text = "ALIGNMENT",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    TextAlignment.entries.forEachIndexed { index, alignment ->
                        SegmentedButton(
                            selected = preferences.alignment == alignment,
                            onClick = { onAlignment(alignment) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = TextAlignment.entries.size,
                            ),
                        ) {
                            Text(
                                if (alignment == TextAlignment.CENTER) {
                                    "Center"
                                } else {
                                    "Start"
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Suppress("DEPRECATION") // value-based Slider; prefs flow owns the value
@Composable
private fun TypographySlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
        )
    }
}

/** "19 sp", "1.7×" — one decimal, trailing zero dropped. */
internal fun formatTypographyValue(value: Float, suffix: String): String {
    val rounded = String.format(Locale.US, "%.1f", value)
    val trimmed = rounded.removeSuffix(".0")
    return if (suffix == "×") "$trimmed×" else "$trimmed $suffix"
}

private fun formatValue(value: Float, suffix: String): String =
    formatTypographyValue(value, suffix)
