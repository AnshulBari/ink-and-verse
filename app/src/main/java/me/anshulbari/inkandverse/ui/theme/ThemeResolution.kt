package me.anshulbari.inkandverse.ui.theme

/**
 * The three theme levels (see docs/PRD.md) resolved in one place so no
 * screen invents its own precedence:
 *
 * 1. Temporary reading theme — this reading session only, never saved.
 * 2. The writing's own saved theme, applied when the piece is opened.
 * 3. The app theme — also what a writing with no saved theme follows.
 *
 * An id that no longer resolves (a theme removed in a later version)
 * falls through to the next level instead of forcing the default, and
 * nothing that referenced it is deleted.
 */
fun resolveTheme(
    appTheme: LiteraryTheme,
    writingThemeId: String? = null,
    temporaryThemeId: String? = null,
): LiteraryTheme =
    themeOrNull(temporaryThemeId)
        ?: themeOrNull(writingThemeId)
        ?: appTheme

/** The theme for [id], or null when unset or no longer known. */
fun themeOrNull(id: String?): LiteraryTheme? =
    LiteraryThemes.all.firstOrNull { it.id == id }
