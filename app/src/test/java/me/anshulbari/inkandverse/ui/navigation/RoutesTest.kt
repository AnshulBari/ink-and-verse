package me.anshulbari.inkandverse.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutesTest {

    @Test
    fun `four destinations are top level`() {
        assertEquals(4, Routes.topLevel.size)
        assertTrue(Routes.isTopLevel(Routes.HOME))
        assertTrue(Routes.isTopLevel(Routes.LIBRARY))
        assertTrue(Routes.isTopLevel(Routes.FRAGMENTS))
        assertTrue(Routes.isTopLevel(Routes.ARCHIVE))
    }

    @Test
    fun `pushed screens hide the bottom bar`() {
        assertFalse(Routes.isTopLevel(Routes.EDITOR))
        assertFalse(Routes.isTopLevel(Routes.READING))
        assertFalse(Routes.isTopLevel(Routes.SEARCH))
        assertFalse(Routes.isTopLevel(Routes.SETTINGS))
        assertFalse(Routes.isTopLevel(Routes.THEME_GALLERY))
        assertFalse(Routes.isTopLevel(null))
    }

    @Test
    fun `route builders carry their arguments`() {
        assertEquals("editor/42", Routes.editor(42))
        assertEquals("reading/42", Routes.reading(42))
        assertEquals("library?collectionId=7", Routes.library(7))
        assertEquals("library?collectionId=-1", Routes.library())
    }
}
