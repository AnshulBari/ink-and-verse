package me.anshulbari.inkandverse.ui.adaptive

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveLayoutTest {

    @Test
    fun `page margin gives small phones room back`() {
        assertEquals(16, AdaptiveLogic.pageMarginDp(320))
        assertEquals(16, AdaptiveLogic.pageMarginDp(359))
    }

    @Test
    fun `page margin on large tall phones uses more of the width`() {
        // The Poco X8 Pro / Redmi Note 10 Pro class of device.
        assertEquals(20, AdaptiveLogic.pageMarginDp(390))
        assertEquals(20, AdaptiveLogic.pageMarginDp(412))
        assertEquals(20, AdaptiveLogic.pageMarginDp(430))
    }

    @Test
    fun `page margin grows again on wide windows`() {
        assertEquals(24, AdaptiveLogic.pageMarginDp(500))
        assertEquals(32, AdaptiveLogic.pageMarginDp(600))
        assertEquals(32, AdaptiveLogic.pageMarginDp(1280))
    }

    @Test
    fun `reading margin stays wider than the editor margin`() {
        val layout = AdaptiveLogic.layout(412, 900, 1f)
        assertEquals(20.dp, layout.pageMargin)
        assertEquals(28.dp, layout.readingMargin)
    }

    @Test
    fun `grids keep two columns on small phones`() {
        assertEquals(136, AdaptiveLogic.libraryGridMinCellDp(320))
        assertEquals(160, AdaptiveLogic.libraryGridMinCellDp(412))
        assertEquals(140, AdaptiveLogic.themeGridMinCellDp(320))
        assertEquals(156, AdaptiveLogic.themeGridMinCellDp(412))
    }

    @Test
    fun `compact chrome on narrow windows and large fonts`() {
        assertTrue(AdaptiveLogic.isCompactChrome(360, 1f))
        assertTrue(AdaptiveLogic.isCompactChrome(412, 1.3f))
        assertFalse(AdaptiveLogic.isCompactChrome(412, 1f))
        assertFalse(AdaptiveLogic.isCompactChrome(800, 1.3f))
    }

    @Test
    fun `compact height is landscape phones and split screen`() {
        assertTrue(AdaptiveLogic.isCompactHeight(360))
        assertTrue(AdaptiveLogic.isCompactHeight(479))
        assertFalse(AdaptiveLogic.isCompactHeight(480))
        assertFalse(AdaptiveLogic.isCompactHeight(900))
    }

    @Test
    fun `content caps keep lines readable on wide windows`() {
        val layout = AdaptiveLogic.layout(1280, 800, 1f)
        assertEquals(800.dp, layout.contentMaxWidth)
        assertEquals(680.dp, layout.textMaxWidth)
        assertEquals(560.dp, layout.sheetMaxWidth)
        assertEquals(440.dp, layout.calendarMaxWidth)
        assertTrue(layout.isWide)
    }
}
