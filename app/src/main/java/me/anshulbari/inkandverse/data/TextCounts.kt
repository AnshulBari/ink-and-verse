package me.anshulbari.inkandverse.data

/**
 * Word/character counts for the editor and library. A word is a run of
 * non-whitespace containing at least one letter or digit, so Markdown
 * markers and stray punctuation do not inflate the count. The stored
 * body itself is never altered for counting.
 */
object TextCounts {

    fun words(body: String): Int {
        if (body.isBlank()) return 0
        return body.split(Regex("\\s+"))
            .count { token -> token.any { it.isLetterOrDigit() } }
    }

    fun characters(body: String): Int = body.length

    fun charactersExcludingWhitespace(body: String): Int =
        body.count { !it.isWhitespace() }
}
