package me.anshulbari.inkandverse.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import me.anshulbari.inkandverse.data.local.FtsQuery
import me.anshulbari.inkandverse.data.local.LibrarySort
import me.anshulbari.inkandverse.data.local.TagNames
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataLayerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `word count ignores punctuation-only tokens`() {
        assertEquals(0, TextCounts.words(""))
        assertEquals(0, TextCounts.words("  \n\n "))
        assertEquals(4, TextCounts.words("one two\n\nthree — four"))
        assertEquals(2, TextCounts.words("# heading\n\n> quoted"))
    }

    @Test
    fun `fts query is plain words, prefix matched, syntax stripped`() {
        assertNull(FtsQuery.fromUserInput("   "))
        assertNull(FtsQuery.fromUserInput("\"*()"))
        assertEquals("monsoon*", FtsQuery.fromUserInput("monsoon"))
        assertEquals(
            "rain* roof*",
            FtsQuery.fromUserInput("rain  \"roof\""),
        )
    }

    @Test
    fun `tag names normalize for identity`() {
        assertEquals("love", TagNames.normalize("  LOVE "))
        assertEquals("first love", TagNames.normalize("First   Love"))
        assertEquals("First Love", TagNames.display(" First   Love "))
    }

    @Test
    fun `fragment title suggestion only for a single short line`() {
        assertEquals(
            "a short line",
            FragmentRepository.suggestedTitle("a short line"),
        )
        assertEquals(
            "",
            FragmentRepository.suggestedTitle("line one\nline two"),
        )
        assertEquals("", FragmentRepository.suggestedTitle("x".repeat(81)))
    }

    @Test
    fun `preferences default, persist, and clamp`() = runBlocking {
        val file = File(tempFolder.root, "prefs.preferences_pb")
        val prefs = AppPreferences(
            PreferenceDataStoreFactory.create(produceFile = { file }),
        )
        assertEquals(18f, prefs.editor.first().fontSizeSp)
        assertEquals(LibrarySort.RECENTLY_MODIFIED, prefs.librarySort.first())

        prefs.setEditorFontSize(99f)
        assertEquals(AppPreferences.MAX_FONT_SIZE, prefs.editor.first().fontSizeSp)

        prefs.setLibrarySort(LibrarySort.ALPHABETICAL)
        assertEquals(LibrarySort.ALPHABETICAL, prefs.librarySort.first())
    }

    @Test
    fun `recent searches are newest first, deduped, capped`() = runBlocking {
        val file = File(tempFolder.root, "search.preferences_pb")
        val prefs = AppPreferences(
            PreferenceDataStoreFactory.create(produceFile = { file }),
        )
        prefs.recordSearch("rain", nowMillis = 1)
        prefs.recordSearch("monsoon", nowMillis = 2)
        prefs.recordSearch("rain", nowMillis = 3)
        assertEquals(listOf("rain", "monsoon"), prefs.recentSearches.first())

        prefs.clearRecentSearches()
        assertEquals(emptyList<String>(), prefs.recentSearches.first())
    }
}
