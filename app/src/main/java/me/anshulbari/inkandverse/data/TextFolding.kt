package me.anshulbari.inkandverse.data

import java.text.Normalizer

/**
 * Case- and diacritic-folding for search. FTS4's unicode61 tokenizer
 * does not reliably fold diacritics across SQLite builds, so writings
 * and fragments carry a folded shadow text that the FTS index covers
 * alongside the original; queries are folded the same way. "cafe",
 * "Café", and "CAFÉ" all meet in the middle.
 */
object TextFolding {

    private val combiningMarks = Regex("\\p{Mn}+")

    fun fold(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(combiningMarks, "")
            .lowercase()

    fun foldedSearchText(vararg parts: String?): String =
        parts.filterNotNull().joinToString("\n") { fold(it) }
}
