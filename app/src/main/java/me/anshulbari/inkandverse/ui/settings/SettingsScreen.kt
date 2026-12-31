package me.anshulbari.inkandverse.ui.settings

import me.anshulbari.inkandverse.ui.adaptive.adaptiveLayout

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import me.anshulbari.inkandverse.data.AppContainer
import me.anshulbari.inkandverse.data.AppPreferences
import me.anshulbari.inkandverse.data.AutoLockTimeout
import me.anshulbari.inkandverse.data.OpenTapDefault
import me.anshulbari.inkandverse.data.TextAlignment
import me.anshulbari.inkandverse.data.local.WritingType
import me.anshulbari.inkandverse.ui.lock.AppLockAuthenticator
import me.anshulbari.inkandverse.ui.lock.AppLockSession
import me.anshulbari.inkandverse.ui.lock.LockAvailability
import me.anshulbari.inkandverse.ui.lock.findFragmentActivity
import me.anshulbari.inkandverse.ui.reading.formatTypographyValue
import me.anshulbari.inkandverse.ui.theme.LiteraryTheme
import me.anshulbari.inkandverse.ui.theme.LoraFamily
import me.anshulbari.inkandverse.ui.theme.Spacing

/**
 * Settings: appearance, editor, reading, and privacy, each writing
 * straight to the preferences store so changes apply everywhere at
 * once — there is no Save button to forget.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    container: AppContainer,
    appTheme: LiteraryTheme,
    onBack: () -> Unit,
    onAppearance: () -> Unit,
    onTrash: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val viewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.factory(container, context),
    )
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) { viewModel.refreshStorageSize() }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text("Settings", style = MaterialTheme.typography.titleLarge)
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                    )
                }
            },
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = adaptiveLayout.pageMargin)
                .padding(bottom = Spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            AppearanceSection(
                appTheme = appTheme,
                reduceMotion = state.reduceMotion,
                onAppearance = onAppearance,
                onReduceMotion = viewModel::setReduceMotion,
            )
            EditorSection(state = state, viewModel = viewModel)
            ReadingSection(state = state, viewModel = viewModel)
            PrivacySection(state = state, viewModel = viewModel)
            BackupSection(state = state.backup, viewModel = viewModel)
            ImportSection(state = state.importing, viewModel = viewModel)
            SettingsSection(title = "Trash") {
                NoteText(
                    "Pieces moved to the trash can be restored for " +
                        "30 days, then they are removed for good.",
                )
                ChoiceRow(label = "Open trash", value = "", onClick = onTrash)
            }
            StorageAndAboutSection(storage = state.storage)
        }
    }
}

@Composable
private fun AppearanceSection(
    appTheme: LiteraryTheme,
    reduceMotion: Boolean,
    onAppearance: () -> Unit,
    onReduceMotion: (Boolean) -> Unit,
) {
    SettingsSection(title = "Appearance") {
        ChoiceRow(
            label = "App theme",
            value = appTheme.name,
            onClick = onAppearance,
        )
        SwitchRow(
            label = "Reduce motion",
            description = "Theme changes apply at once, without the " +
                "colour crossfade.",
            checked = reduceMotion,
            onCheckedChange = onReduceMotion,
        )
    }
}

@Composable
private fun EditorSection(state: SettingsUiState, viewModel: SettingsViewModel) {
    val editor = state.editor
    SettingsSection(title = "Editor") {
        DropdownRow(
            label = "New writing starts as",
            value = editor.defaultType.label,
            options = WritingType.entries
                .filter { it != WritingType.CUSTOM }
                .map { it.label },
            onSelect = { index ->
                viewModel.setEditorDefaultType(
                    WritingType.entries
                        .filter { it != WritingType.CUSTOM }[index],
                )
            },
        )
        DropdownRow(
            label = "Tapping a piece",
            value = editor.openTapDefault.label(),
            options = OpenTapDefault.entries.map { it.label() },
            onSelect = { index ->
                viewModel.setOpenTapDefault(OpenTapDefault.entries[index])
            },
        )
        SwitchRow(
            label = "Show word count",
            description = "Counts stay visible while writing.",
            checked = editor.showWordCount,
            onCheckedChange = viewModel::setShowWordCount,
        )
        SettingsSlider(
            label = "Text size",
            valueText = formatTypographyValue(editor.fontSizeSp, "sp"),
            value = editor.fontSizeSp,
            valueRange = AppPreferences.MIN_FONT_SIZE..
                AppPreferences.MAX_FONT_SIZE,
            steps = 27,
            onValueChange = viewModel::setEditorFontSize,
        )
        SettingsSlider(
            label = "Line spacing",
            valueText = formatTypographyValue(editor.lineSpacing, "×"),
            value = editor.lineSpacing,
            valueRange = AppPreferences.MIN_LINE_SPACING..
                AppPreferences.MAX_LINE_SPACING,
            steps = 19,
            onValueChange = viewModel::setEditorLineSpacing,
        )
        AlignmentRow(
            alignment = editor.alignment,
            onAlignment = viewModel::setEditorAlignment,
        )
        PreviewText(
            fontSizeSp = editor.fontSizeSp,
            lineSpacing = editor.lineSpacing,
            alignment = editor.alignment,
        )
    }
}

@Composable
private fun ReadingSection(state: SettingsUiState, viewModel: SettingsViewModel) {
    val reading = state.reading
    SettingsSection(title = "Reading") {
        SettingsSlider(
            label = "Text size",
            valueText = formatTypographyValue(reading.fontSizeSp, "sp"),
            value = reading.fontSizeSp,
            valueRange = AppPreferences.MIN_FONT_SIZE..
                AppPreferences.MAX_FONT_SIZE,
            steps = 27,
            onValueChange = viewModel::setReadingFontSize,
        )
        SettingsSlider(
            label = "Line spacing",
            valueText = formatTypographyValue(reading.lineSpacing, "×"),
            value = reading.lineSpacing,
            valueRange = AppPreferences.MIN_LINE_SPACING..
                AppPreferences.MAX_LINE_SPACING,
            steps = 19,
            onValueChange = viewModel::setReadingLineSpacing,
        )
        SettingsSlider(
            label = "Paragraph spacing",
            valueText = formatTypographyValue(reading.paragraphSpacing, "×"),
            value = reading.paragraphSpacing,
            valueRange = 0.5f..2.5f,
            steps = 19,
            onValueChange = viewModel::setReadingParagraphSpacing,
        )
        AlignmentRow(
            alignment = reading.alignment,
            onAlignment = viewModel::setReadingAlignment,
        )
        PreviewText(
            fontSizeSp = reading.fontSizeSp,
            lineSpacing = reading.lineSpacing,
            alignment = reading.alignment,
        )
    }
}

@Composable
private fun PrivacySection(state: SettingsUiState, viewModel: SettingsViewModel) {
    val context = LocalContext.current
    val availability = remember { AppLockAuthenticator.availability(context) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val lock = state.appLock

    fun toggleLock(enable: Boolean) {
        // Turning the lock off when no authenticator exists any more
        // must not demand an impossible prompt.
        if (!enable && availability != LockAvailability.AVAILABLE) {
            viewModel.setAppLockEnabled(false)
            return
        }
        val activity = context.findFragmentActivity() ?: return
        AppLockSession.authenticating = true
        AppLockAuthenticator.authenticate(
            activity = activity,
            title = if (enable) {
                "Turn on app lock"
            } else {
                "Turn off app lock"
            },
            subtitle = "Confirm it is you",
        ) { success, error ->
            if (success) {
                errorMessage = null
                // The writer just proved who they are; the session
                // stays unlocked and the new setting applies from
                // the next cold start or backgrounding.
                AppLockSession.markUnlocked()
                viewModel.setAppLockEnabled(enable)
            } else {
                AppLockSession.authenticating = false
                errorMessage = error
            }
        }
    }

    SettingsSection(title = "Privacy") {
        SwitchRow(
            label = "App lock",
            description = "Ask for your fingerprint, face, or device " +
                "PIN when Ink & Verse opens. While it is on, pages " +
                "also stay out of screenshots and the recents preview.",
            checked = lock.enabled,
            onCheckedChange = ::toggleLock,
            enabled = lock.enabled ||
                availability == LockAvailability.AVAILABLE,
        )
        if (!lock.enabled && availability != LockAvailability.AVAILABLE) {
            NoteText(availability.message ?: "App lock is unavailable.")
        }
        if (errorMessage != null) {
            Text(
                text = errorMessage.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        DropdownRow(
            label = "Lock again",
            value = lock.timeout.label,
            options = AutoLockTimeout.entries.map { it.label },
            onSelect = { index ->
                viewModel.setAutoLockTimeout(AutoLockTimeout.entries[index])
            },
            enabled = lock.enabled,
        )
        NoteText(
            "Everything stays on this device: no internet permission, " +
                "no accounts, no analytics, no ads. The lock guards " +
                "opening the app; your writing itself lives in the " +
                "app's private storage, protected by Android's " +
                "file-based encryption.",
        )
    }
}

@Composable
internal fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content()
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
internal fun NoteText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SwitchRow(
    label: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    // The whole row is the switch, so TalkBack reads the label and
    // description with the state, and the target is the full row.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Spacing.minTouchTarget)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
        )
    }
}

@Composable
internal fun ChoiceRow(
    label: String,
    value: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Spacing.minTouchTarget)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier
                .weight(1f)
                .padding(end = Spacing.md),
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        if (value.isNotEmpty()) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
            )
        }
    }
}

@Composable
private fun DropdownRow(
    label: String,
    value: String,
    options: List<String>,
    onSelect: (Int) -> Unit,
    enabled: Boolean = true,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        ChoiceRow(
            label = label,
            value = value,
            onClick = { expanded = true },
            enabled = enabled,
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEachIndexed { index, option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        expanded = false
                        onSelect(index)
                    },
                )
            }
        }
    }
}

@Suppress("DEPRECATION") // value-based Slider; prefs flow owns the value
@Composable
private fun SettingsSlider(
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlignmentRow(
    alignment: TextAlignment,
    onAlignment: (TextAlignment) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text("Alignment", style = MaterialTheme.typography.bodyLarge)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            TextAlignment.entries.forEachIndexed { index, entry ->
                SegmentedButton(
                    selected = alignment == entry,
                    onClick = { onAlignment(entry) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = TextAlignment.entries.size,
                    ),
                ) {
                    Text(entry.label(), maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun PreviewText(
    fontSizeSp: Float,
    lineSpacing: Float,
    alignment: TextAlignment,
) {
    Text(
        text = "The street holds its breath in amber light,\n" +
            "and every window keeps a small, lit promise.",
        style = MaterialTheme.typography.bodyLarge.copy(
            fontFamily = LoraFamily,
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp * lineSpacing).sp,
            textAlign = if (alignment == TextAlignment.CENTER) {
                TextAlign.Center
            } else {
                TextAlign.Start
            },
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    )
}
