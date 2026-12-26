package me.anshulbari.inkandverse.ui.search

import me.anshulbari.inkandverse.data.SearchResults
import me.anshulbari.inkandverse.data.local.MATCH_END
import me.anshulbari.inkandverse.data.local.MATCH_START

/** One run of snippet text; [highlighted] runs are the matched words. */
data class HighlightSegment(val text: String, val highlighted: Boolean)

/**
 * Search's pure logic: turning FTS snippets (match markers embedded by
 * SQLite) into highlightable segments, and naming the empty state.
 * Kept free of Compose so the marker parsing is unit-testable.
 */
object SearchLogic {

    /**
     * Splits an FTS snippet into plain and highlighted runs. Stray or
     * unbalanced markers are dropped rather than shown; whitespace is
     * collapsed so a multi-line poem reads as one snippet line. The
     * stored text itself is never touched.
     */
    fun snippetSegments(snippet: String): List<HighlightSegment> {
        val collapsed = snippet.replace(Regex("\\s+"), " ").trim()
        val segments = mutableListOf<HighlightSegment>()
        var highlighted = false
        var current = StringBuilder()
        fun flush() {
            if (current.isNotEmpty()) {
                segments += HighlightSegment(current.toString(), highlighted)
                current = StringBuilder()
            }
        }
        for (char in collapsed) {
            when (char.toString()) {
                MATCH_START -> {
                    flush()
                    highlighted = true
                }
                MATCH_END -> {
                    flush()
                    highlighted = false
                }
                else -> current.append(char)
            }
        }
        flush()
        return segments
    }

    /** The snippet with markers removed, for accessibility labels. */
    fun plainSnippet(snippet: String): String =
        snippetSegments(snippet).joinToString("") { it.text }

    fun resultCount(results: SearchResults): Int =
        results.writings.size + results.fragments.size +
            results.tags.size + results.collections.size

    /** Names what was searched, per the spec's empty state. */
    fun emptyMessage(query: String): String =
        "Nothing found for \u201C${query.trim()}\u201D across pieces, " +
            "fragments, tags, and collections."

    /** One or two stray letters are not a search worth remembering. */
    fun shouldRecord(query: String): Boolean = query.trim().length >= 2
}
