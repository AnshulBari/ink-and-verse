package me.anshulbari.inkandverse.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ThemeResolutionTest {

    private val app = LiteraryThemes.Nostalgia

    @Test
    fun `writing without a theme follows the app theme`() {
        assertEquals(app, resolveTheme(app))
        assertEquals(app, resolveTheme(app, writingThemeId = null))
    }

    @Test
    fun `saved writing theme wins over the app theme`() {
        assertEquals(
            LiteraryThemes.Midnight,
            resolveTheme(app, writingThemeId = "midnight"),
        )
    }

    @Test
    fun `temporary reading theme wins over both, only while set`() {
        assertEquals(
            LiteraryThemes.Monsoon,
            resolveTheme(
                app,
                writingThemeId = "midnight",
                temporaryThemeId = "monsoon",
            ),
        )
        // Clearing it (leaving Reading) restores the saved theme.
        assertEquals(
            LiteraryThemes.Midnight,
            resolveTheme(app, writingThemeId = "midnight", temporaryThemeId = null),
        )
    }

    @Test
    fun `unknown ids fall through instead of forcing the default`() {
        assertEquals(
            LiteraryThemes.Midnight,
            resolveTheme(
                app,
                writingThemeId = "midnight",
                temporaryThemeId = "removed_theme",
            ),
        )
        assertEquals(app, resolveTheme(app, writingThemeId = "removed_theme"))
        assertNull(themeOrNull(null))
        assertNull(themeOrNull("removed_theme"))
        assertEquals(LiteraryThemes.Autumn, themeOrNull("autumn"))
    }
}
