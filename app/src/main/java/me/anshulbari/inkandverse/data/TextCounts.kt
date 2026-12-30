package me.anshulbari.inkandverse.data

/**
 * Word/character counts for the editor and library. A word is a run of
 * non-whitespace containing at least one letter or digit, so Markdown
 * markers and stray punctuation do not inflate the count. The stored
 * body itself is never altered for counting.
 */
object TextCounts {

    fun words(body: String): Int {
        // One pass, no token allocation: this runs on every keystroke
        // in the editor, where a split-and-regex count would churn.
        var count = 0
        var inToken = false
        var tokenHasWordChar = false
        for (char in body) {
            if (char.isWhitespace()) {
                if (inToken && tokenHasWordChar) count++
                inToken = false
                tokenHasWordChar = false
            } else {
                inToken = true
                if (char.isLetterOrDigit()) tokenHasWordChar = true
            }
        }
        if (inToken && tokenHasWordChar) count++
        return count
    }

    fun characters(body: String): Int = body.length

    fun charactersExcludingWhitespace(body: String): Int =
        body.count { !it.isWhitespace() }
}
