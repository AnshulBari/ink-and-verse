package me.anshulbari.inkandverse.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * WCAG 2.x contrast maths, used to validate every built-in theme in tests
 * (and later, any custom theme before it can be saved).
 */
object Contrast {

    /** Minimum ratio for body text (WCAG AA, normal text). */
    const val BODY_TEXT_MIN = 4.5

    /** Minimum ratio for large text and accent/UI elements. */
    const val LARGE_TEXT_MIN = 3.0

    fun relativeLuminance(color: Color): Double {
        fun channel(c: Float): Double {
            val v = c.toDouble()
            return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) +
            0.7152 * channel(color.green) +
            0.0722 * channel(color.blue)
    }

    /** Contrast ratio between two colours, from 1.0 (identical) to 21.0. */
    fun ratio(foreground: Color, background: Color): Double {
        val a = relativeLuminance(foreground)
        val b = relativeLuminance(background)
        return (max(a, b) + 0.05) / (min(a, b) + 0.05)
    }

    /**
     * Every foreground/background pairing a theme must keep readable.
     * Returns human-readable failures; empty means the theme may ship.
     */
    fun validate(theme: LiteraryTheme): List<String> {
        val failures = mutableListOf<String>()
        val backgrounds = listOf(
            "background" to theme.background,
            "surface" to theme.surface,
            "editorBackground" to theme.editorBackground,
        )
        for ((bgName, bg) in backgrounds) {
            check(failures, theme, "textPrimary", theme.textPrimary, bgName, bg, BODY_TEXT_MIN)
            check(failures, theme, "textSecondary", theme.textSecondary, bgName, bg, BODY_TEXT_MIN)
            check(failures, theme, "accent", theme.accent, bgName, bg, LARGE_TEXT_MIN)
        }
        check(failures, theme, "onAccent", theme.onAccent, "accent", theme.accent, BODY_TEXT_MIN)
        return failures
    }

    private fun check(
        failures: MutableList<String>,
        theme: LiteraryTheme,
        fgName: String,
        fg: Color,
        bgName: String,
        bg: Color,
        minimum: Double,
    ) {
        val ratio = ratio(fg, bg)
        if (ratio < minimum) {
            failures += "${theme.name}: $fgName on $bgName is %.2f:1, needs %.1f:1"
                .format(ratio, minimum)
        }
    }
}
