package me.anshulbari.inkandverse.ui.editor

/** The formatting-lite actions in the editor's bottom bar. */
enum class MarkdownAction { BOLD, ITALIC, QUOTE, RULE }

/** Result of a formatting insertion: new text and where selection lands. */
data class MarkdownEdit(
    val text: String,
    val selectionStart: Int,
    val selectionEnd: Int,
)

/**
 * Markdown-lite insertion (see docs/UI_UX_SPEC.md): markers are
 * inserted around the selection as plain text — never rich-text
 * spans — so what is stored is exactly what was typed, and Reading
 * mode renders the markers later. Bold/italic toggle: applying one
 * to already-wrapped text unwraps it.
 */
object MarkdownLite {

    fun apply(
        action: MarkdownAction,
        text: String,
        selectionStart: Int,
        selectionEnd: Int,
    ): MarkdownEdit {
        val start = selectionStart.coerceIn(0, text.length)
        val end = selectionEnd.coerceIn(start, text.length)
        return when (action) {
            MarkdownAction.BOLD -> wrap(text, start, end, "**")
            MarkdownAction.ITALIC -> wrap(text, start, end, "*")
            MarkdownAction.QUOTE -> quote(text, start, end)
            MarkdownAction.RULE -> rule(text, start, end)
        }
    }

    private fun wrap(
        text: String,
        start: Int,
        end: Int,
        marker: String,
    ): MarkdownEdit {
        // Already wrapped: unwrap, keeping the inner text selected.
        val markerLength = marker.length
        if (start >= markerLength && end + markerLength <= text.length &&
            text.substring(start - markerLength, start) == marker &&
            text.substring(end, end + markerLength) == marker &&
            // "**bold**" seen through the italic lens is bold, not
            // italic-wrapped; do not strip one star from each side.
            !(marker == "*" &&
                ((start >= 2 && text[start - 2] == '*') ||
                    (end + 1 < text.length && text[end + 1] == '*')))
        ) {
            val unwrapped = text.removeRange(end, end + markerLength)
                .removeRange(start - markerLength, start)
            return MarkdownEdit(
                text = unwrapped,
                selectionStart = start - markerLength,
                selectionEnd = end - markerLength,
            )
        }
        val selected = text.substring(start, end)
        val wrapped = text.substring(0, start) + marker + selected + marker +
            text.substring(end)
        // Selection stays on the inner text; with no selection the
        // cursor lands between the markers, ready to type.
        return MarkdownEdit(
            text = wrapped,
            selectionStart = start + markerLength,
            selectionEnd = end + markerLength,
        )
    }

    /** Prefix every line the selection touches with "> ". */
    private fun quote(text: String, start: Int, end: Int): MarkdownEdit {
        val blockStart = text.lastIndexOf('\n', start - 1) + 1
        val blockEnd = text.indexOf('\n', end).let { if (it == -1) text.length else it }
        val block = text.substring(blockStart, blockEnd)
        val lines = block.split("\n")
        val allQuoted = lines.all { it.startsWith("> ") || it == ">" }
        val newBlock = if (allQuoted) {
            lines.joinToString("\n") { it.removePrefix("> ").removePrefix(">") }
        } else {
            lines.joinToString("\n") { "> $it" }
        }
        val newText = text.substring(0, blockStart) + newBlock +
            text.substring(blockEnd)
        return MarkdownEdit(
            text = newText,
            selectionStart = blockStart,
            selectionEnd = blockStart + newBlock.length,
        )
    }

    /** Insert a "---" rule on its own lines, blank lines around it. */
    private fun rule(text: String, start: Int, end: Int): MarkdownEdit {
        val before = text.substring(0, start)
        val after = text.substring(end)
        val prefix = when {
            before.isEmpty() || before.endsWith("\n\n") -> ""
            before.endsWith("\n") -> "\n"
            else -> "\n\n"
        }
        val suffix = when {
            after.isEmpty() || after.startsWith("\n\n") -> "\n"
            after.startsWith("\n") -> "\n"
            else -> "\n\n"
        }
        val inserted = prefix + "---" + suffix
        val cursor = start + inserted.length
        return MarkdownEdit(
            text = before + inserted + after,
            selectionStart = cursor,
            selectionEnd = cursor,
        )
    }
}
