package me.anshulbari.inkandverse.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LiteraryThemesTest {

    @Test
    fun `ten built-in themes ship in v1`() {
        assertEquals(10, LiteraryThemes.all.size)
    }

    @Test
    fun `theme ids are unique and stable`() {
        val ids = LiteraryThemes.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(
            listOf(
                "nostalgia", "midnight", "autumn", "solitude", "romance",
                "solstice", "monsoon", "spring", "vintage_paper", "monochrome",
            ),
            ids,
        )
    }

    @Test
    fun `default theme is Nostalgia and is in the catalog`() {
        assertEquals(LiteraryThemes.Nostalgia, LiteraryThemes.default)
        assertTrue(LiteraryThemes.default in LiteraryThemes.all)
    }

    @Test
    fun `known id resolves to its theme`() {
        assertEquals(LiteraryThemes.Midnight, LiteraryThemes.byId("midnight"))
    }

    @Test
    fun `unknown or missing id falls back to the default`() {
        assertEquals(LiteraryThemes.default, LiteraryThemes.byId("no_such_theme"))
        assertEquals(LiteraryThemes.default, LiteraryThemes.byId(null))
        assertEquals(LiteraryThemes.default, LiteraryThemes.byId(""))
    }

    @Test
    fun `every theme has a name and a mood for the gallery`() {
        LiteraryThemes.all.forEach { theme ->
            assertTrue(theme.name.isNotBlank())
            assertTrue(theme.mood.isNotBlank())
        }
    }
}
