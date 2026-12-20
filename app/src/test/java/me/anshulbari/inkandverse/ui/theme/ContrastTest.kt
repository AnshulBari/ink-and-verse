package me.anshulbari.inkandverse.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrastTest {

    @Test
    fun `black on white is the maximum ratio`() {
        assertEquals(21.0, Contrast.ratio(Color.Black, Color.White), 0.01)
    }

    @Test
    fun `identical colours have a ratio of one`() {
        assertEquals(1.0, Contrast.ratio(Color(0xFF9A5B2E), Color(0xFF9A5B2E)), 0.001)
    }

    @Test
    fun `ratio is symmetric`() {
        val a = Color(0xFF3B2A1E)
        val b = Color(0xFFF7EFE3)
        assertEquals(Contrast.ratio(a, b), Contrast.ratio(b, a), 0.001)
    }

    @Test
    fun `every built-in theme passes contrast validation`() {
        val failures = LiteraryThemes.all.flatMap { Contrast.validate(it) }
        assertTrue(
            "Themes that fail contrast do not ship:\n" + failures.joinToString("\n"),
            failures.isEmpty(),
        )
    }

    @Test
    fun `validation catches an unreadable theme`() {
        val unreadable = LiteraryThemes.Nostalgia.copy(
            textPrimary = LiteraryThemes.Nostalgia.background,
        )
        assertTrue(Contrast.validate(unreadable).isNotEmpty())
    }
}
