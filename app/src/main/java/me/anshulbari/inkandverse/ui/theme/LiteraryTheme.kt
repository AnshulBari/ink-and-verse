package me.anshulbari.inkandverse.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * A literary theme: a curated atmosphere, not a light/dark toggle.
 *
 * The same definition serves all three theme levels (app, per-writing,
 * temporary reading); which level is being chosen is a property of the
 * picker, never of the theme. Every built-in is contrast-validated in
 * tests: body text at least 4.5:1 on background, surface, and editor
 * background; accents at least 3:1. A theme that fails does not ship.
 */
data class LiteraryTheme(
    /** Stable id persisted in preferences and on writings. Never rename. */
    val id: String,
    val name: String,
    /** One-line mood shown in the gallery. */
    val mood: String,
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    /** Writing surface; may differ subtly from [surface] (paper feel). */
    val editorBackground: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val onAccent: Color,
    /** Text selection / search highlight. */
    val selection: Color,
    val divider: Color,
    /** Typography bias: added to the default body size for this theme. */
    val bodySizeBiasSp: Float = 0f,
    /** Typography bias: multiplier on the default line height. */
    val lineHeightBias: Float = 1f,
)

object LiteraryThemes {

    val Nostalgia = LiteraryTheme(
        id = "nostalgia",
        name = "Nostalgia",
        mood = "Sepia afternoons and letters never sent",
        isDark = false,
        background = Color(0xFFF7EFE3),
        surface = Color(0xFFFFF9EF),
        editorBackground = Color(0xFFFBF4E6),
        textPrimary = Color(0xFF3B2A1E),
        textSecondary = Color(0xFF6B5540),
        accent = Color(0xFF9A5B2E),
        onAccent = Color(0xFFFFF8EC),
        selection = Color(0xFFE8D3B0),
        divider = Color(0xFFDECDB2),
    )

    val Midnight = LiteraryTheme(
        id = "midnight",
        name = "Midnight",
        mood = "Ink-blue dark, written past everyone's bedtime",
        isDark = true,
        background = Color(0xFF10131F),
        surface = Color(0xFF181D2E),
        editorBackground = Color(0xFF0D1019),
        textPrimary = Color(0xFFE8E4D8),
        textSecondary = Color(0xFFB8B2A4),
        accent = Color(0xFFC9A86A),
        onAccent = Color(0xFF17130A),
        selection = Color(0xFF2E3550),
        divider = Color(0xFF262C42),
        lineHeightBias = 1.05f,
    )

    val Autumn = LiteraryTheme(
        id = "autumn",
        name = "Autumn",
        mood = "Rust, amber, and the year turning",
        isDark = false,
        background = Color(0xFFF6E8DC),
        surface = Color(0xFFFFF4E8),
        editorBackground = Color(0xFFFAEEE0),
        textPrimary = Color(0xFF40241A),
        textSecondary = Color(0xFF73503C),
        accent = Color(0xFFA44A24),
        onAccent = Color(0xFFFFF6EC),
        selection = Color(0xFFEBC9AC),
        divider = Color(0xFFE0C4A8),
    )

    val Solitude = LiteraryTheme(
        id = "solitude",
        name = "Solitude",
        mood = "A quiet room, slate and sea-glass",
        isDark = true,
        background = Color(0xFF161B1E),
        surface = Color(0xFF1F272B),
        editorBackground = Color(0xFF13181B),
        textPrimary = Color(0xFFE2E6E3),
        textSecondary = Color(0xFFAEB8B2),
        accent = Color(0xFF8FB8A8),
        onAccent = Color(0xFF0E1A16),
        selection = Color(0xFF2C3A3E),
        divider = Color(0xFF2A3438),
        lineHeightBias = 1.05f,
    )

    val Romance = LiteraryTheme(
        id = "romance",
        name = "Romance",
        mood = "Blush paper for the things felt most",
        isDark = false,
        background = Color(0xFFFBF0EE),
        surface = Color(0xFFFFF8F6),
        editorBackground = Color(0xFFFDF3F0),
        textPrimary = Color(0xFF42262B),
        textSecondary = Color(0xFF77555C),
        accent = Color(0xFFA63D57),
        onAccent = Color(0xFFFFF5F6),
        selection = Color(0xFFF0D0D4),
        divider = Color(0xFFE8CBD0),
    )

    val Solstice = LiteraryTheme(
        id = "solstice",
        name = "Solstice",
        mood = "The longest day, all gold and light",
        isDark = false,
        background = Color(0xFFFBF6E3),
        surface = Color(0xFFFFFBEF),
        editorBackground = Color(0xFFFCF8E8),
        textPrimary = Color(0xFF33301C),
        textSecondary = Color(0xFF66603F),
        accent = Color(0xFF7A6A14),
        onAccent = Color(0xFFFFFBEA),
        selection = Color(0xFFEDE3B0),
        divider = Color(0xFFE2D8AC),
    )

    val Monsoon = LiteraryTheme(
        id = "monsoon",
        name = "Monsoon",
        mood = "Rain on the window, grey-blue calm",
        isDark = false,
        background = Color(0xFFE9EEF0),
        surface = Color(0xFFF5F8F9),
        editorBackground = Color(0xFFEEF3F4),
        textPrimary = Color(0xFF22333A),
        textSecondary = Color(0xFF4E646E),
        accent = Color(0xFF2F6B7A),
        onAccent = Color(0xFFF2FAFC),
        selection = Color(0xFFC4D8DE),
        divider = Color(0xFFC9D6DA),
    )

    val Spring = LiteraryTheme(
        id = "spring",
        name = "Spring",
        mood = "New leaves and beginnings",
        isDark = false,
        background = Color(0xFFEFF5E8),
        surface = Color(0xFFF8FCF2),
        editorBackground = Color(0xFFF3F8EC),
        textPrimary = Color(0xFF27351F),
        textSecondary = Color(0xFF55684A),
        accent = Color(0xFF4A7A34),
        onAccent = Color(0xFFF6FCF0),
        selection = Color(0xFFD3E4C0),
        divider = Color(0xFFCDDCBC),
    )

    val VintagePaper = LiteraryTheme(
        id = "vintage_paper",
        name = "Vintage Paper",
        mood = "Aged pages from a second-hand bookshop",
        isDark = false,
        background = Color(0xFFF1E7D0),
        surface = Color(0xFFF8F0DC),
        editorBackground = Color(0xFFF5ECD8),
        textPrimary = Color(0xFF3A2E1C),
        textSecondary = Color(0xFF6E5C3E),
        accent = Color(0xFF7C5A24),
        onAccent = Color(0xFFFBF4E2),
        selection = Color(0xFFE0CCA0),
        divider = Color(0xFFD8C49C),
        bodySizeBiasSp = 0.5f,
    )

    val Monochrome = LiteraryTheme(
        id = "monochrome",
        name = "Monochrome",
        mood = "Nothing but the words, black and white",
        isDark = true,
        background = Color(0xFF141414),
        surface = Color(0xFF1E1E1E),
        editorBackground = Color(0xFF101010),
        textPrimary = Color(0xFFEDEDED),
        textSecondary = Color(0xFFB5B5B5),
        accent = Color(0xFFD8D8D8),
        onAccent = Color(0xFF141414),
        selection = Color(0xFF333333),
        divider = Color(0xFF2C2C2C),
    )

    /** Gallery order: warm light first, darks interleaved by mood. */
    val all: List<LiteraryTheme> = listOf(
        Nostalgia,
        Midnight,
        Autumn,
        Solitude,
        Romance,
        Solstice,
        Monsoon,
        Spring,
        VintagePaper,
        Monochrome,
    )

    val default: LiteraryTheme = Nostalgia

    private val byId: Map<String, LiteraryTheme> = all.associateBy { it.id }

    /**
     * Resolve a persisted id. Unknown ids (a theme removed in a later
     * version, a corrupt preference) fall back to the default instead of
     * crashing or deleting anything that referenced the theme.
     */
    fun byId(id: String?): LiteraryTheme = byId[id] ?: default
}
