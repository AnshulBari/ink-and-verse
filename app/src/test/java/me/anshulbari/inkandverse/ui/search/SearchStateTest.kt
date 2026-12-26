package me.anshulbari.inkandverse.ui.search

import me.anshulbari.inkandverse.data.SearchResults
import me.anshulbari.inkandverse.data.local.MATCH_END
import me.anshulbari.inkandverse.data.local.MATCH_START
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchStateTest {

    @Test
    fun `snippet segments mark the matched words`() {
        val snippet = "the ${MATCH_START}monsoon${MATCH_END} arrives " +
            "${MATCH_START}quietly${MATCH_END} tonight"
        assertEquals(
            listOf(
                HighlightSegment("the ", false),
                HighlightSegment("monsoon", true),
                HighlightSegment(" arrives ", false),
                HighlightSegment("quietly", true),
                HighlightSegment(" tonight", false),
            ),
            SearchLogic.snippetSegments(snippet),
        )
        assertEquals(
            "the monsoon arrives quietly tonight",
            SearchLogic.plainSnippet(snippet),
        )
    }

    @Test
    fun `snippet whitespace collapses and stray markers drop`() {
        val snippet = "line one\n\n  ${MATCH_START}rain$MATCH_END  falls$MATCH_END"
        assertEquals(
            listOf(
                HighlightSegment("line one ", false),
                HighlightSegment("rain", true),
                HighlightSegment(" falls", false),
            ),
            SearchLogic.snippetSegments(snippet),
        )
        assertEquals(
            emptyList<HighlightSegment>(),
            SearchLogic.snippetSegments("  \n "),
        )
    }

    @Test
    fun `empty message names the query and what was searched`() {
        val message = SearchLogic.emptyMessage("  monsoon ")
        assertTrue(message.contains("\u201Cmonsoon\u201D"))
        assertTrue(message.contains("pieces"))
        assertTrue(message.contains("fragments"))
        assertTrue(message.contains("tags"))
        assertTrue(message.contains("collections"))
    }

    @Test
    fun `only settled queries are worth remembering`() {
        assertFalse(SearchLogic.shouldRecord(""))
        assertFalse(SearchLogic.shouldRecord(" a "))
        assertTrue(SearchLogic.shouldRecord("rain"))
        assertTrue(SearchLogic.shouldRecord("  café mornings "))
    }

    @Test
    fun `result count spans every group`() {
        assertEquals(0, SearchLogic.resultCount(SearchResults()))
        assertTrue(SearchResults().isEmpty)
    }
}
