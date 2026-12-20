package me.anshulbari.inkandverse.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * The active literary theme, for surfaces Material 3 has no slot for
 * (editor background, selection, divider). Screens read colours from
 * MaterialTheme where a slot exists and from here where it does not.
 */
val LocalLiteraryTheme = staticCompositionLocalOf { LiteraryThemes.default }

/**
 * Applies a [LiteraryTheme] to the composition. Colour changes animate
 * over [Motion.THEME_CROSSFADE_MS] so switching themes feels like light
 * changing in a room, and never interrupts typing or scroll position.
 *
 * The same wrapper serves all three theme levels: wrap the whole app for
 * the app theme, wrap Editor/Reading for a writing's theme, and wrap a
 * single reading session for the temporary reading theme.
 */
@Composable
fun InkVerseTheme(
    theme: LiteraryTheme = LiteraryThemes.default,
    content: @Composable () -> Unit,
) {
    val animated = theme.animated()
    CompositionLocalProvider(LocalLiteraryTheme provides animated) {
        MaterialTheme(
            colorScheme = animated.toColorScheme(),
            typography = InkVerseTypography,
            shapes = InkVerseShapes,
            content = content,
        )
    }
}

/** Returns a copy of the theme with each colour animated toward its target. */
@Composable
private fun LiteraryTheme.animated(): LiteraryTheme {
    val spec = tween<Color>(durationMillis = Motion.THEME_CROSSFADE_MS)
    val background by animateColorAsState(background, spec, label = "themeBackground")
    val surface by animateColorAsState(surface, spec, label = "themeSurface")
    val editorBackground by animateColorAsState(
        editorBackground, spec, label = "themeEditorBackground",
    )
    val textPrimary by animateColorAsState(textPrimary, spec, label = "themeTextPrimary")
    val textSecondary by animateColorAsState(
        textSecondary, spec, label = "themeTextSecondary",
    )
    val accent by animateColorAsState(accent, spec, label = "themeAccent")
    val onAccent by animateColorAsState(onAccent, spec, label = "themeOnAccent")
    val selection by animateColorAsState(selection, spec, label = "themeSelection")
    val divider by animateColorAsState(divider, spec, label = "themeDivider")
    return copy(
        background = background,
        surface = surface,
        editorBackground = editorBackground,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        accent = accent,
        onAccent = onAccent,
        selection = selection,
        divider = divider,
    )
}

private fun LiteraryTheme.toColorScheme(): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = selection,
        onPrimaryContainer = textPrimary,
        secondary = textSecondary,
        onSecondary = background,
        secondaryContainer = surface,
        onSecondaryContainer = textPrimary,
        tertiary = accent,
        onTertiary = onAccent,
        background = background,
        onBackground = textPrimary,
        surface = surface,
        onSurface = textPrimary,
        surfaceVariant = editorBackground,
        onSurfaceVariant = textSecondary,
        surfaceTint = accent,
        outline = divider,
        outlineVariant = divider,
        inverseSurface = textPrimary,
        inverseOnSurface = background,
        inversePrimary = selection,
        scrim = Color.Black,
    )
}
