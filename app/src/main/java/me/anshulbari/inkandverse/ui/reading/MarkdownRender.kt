package me.anshulbari.inkandverse.ui.reading

/** One run of inline text with its emphasis, markers already removed. */
data class ReadingSpan(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
)

/**
 * A block of a rendered writing. Paragraph and quote blocks keep every
 * stored line as its own entry: a single line break inside a stanza is
 * a line break on screen, never reflowed into the next line, and a
 * blank line stays a blank line ([Blank] keeps the exact count).
 */
sealed interface ReadingBlock {
    /** `#` is level 1, `##` is level 2; deeper levels stay plain text. */
    data class Heading(val level: Int, val spans: List<ReadingSpan>) : ReadingBlock

    /** Consecutive ordinary lines, one entry per stored line. */
    data class Paragraph(val lines: List<List<ReadingSpan>>) : ReadingBlock

    /** Consecutive `>` lines, one entry per stored line. */
    data class Quote(val lines: List<List<ReadingSpan>>) : ReadingBlock

    /** A `---` rule on its own line. */
    data object Rule : ReadingBlock

    /** [count] consecutive blank lines, preserved exactly. */
    data class Blank(val count: Int) : ReadingBlock
}

/**
 * Markdown-lite rendering for Reading mode (see docs/UI_UX_SPEC.md):
 * `#`/`##` headings, `**strong**`, `*emphasis*`, `> blockquote`, and
 * `---` rules over the stored plain text. The stored text is never
 * rewritten, and anything that is not one of those markers — including
 * an unmatched `*` — renders exactly as typed.
 */
object MarkdownRender {

    private val headingPattern = Regex("""^(#{1,2})\s+(.*)$""")

    fun parse(body: String): List<ReadingBlock> {
        if (body.isEmpty()) return emptyList()
        val blocks = mutableListOf<ReadingBlock>()
        var paragraph = mutableListOf<List<ReadingSpan>>()
        var quote = mutableListOf<List<ReadingSpan>>()

        fun flushParagraph() {
            if (paragraph.isNotEmpty()) {
                blocks += ReadingBlock.Paragraph(paragraph)
                paragraph = mutableListOf()
            }
        }
        fun flushQuote() {
            if (quote.isNotEmpty()) {
                blocks += ReadingBlock.Quote(quote)
                quote = mutableListOf()
            }
        }
        fun flushText() {
            flushParagraph()
            flushQuote()
        }

        // split keeps trailing/leading empties, so blank lines at the
        // edges survive exactly as stored.
        for (line in body.split("\n")) {
            val heading = headingPattern.matchEntire(line)
            when {
                line.isBlank() -> {
                    flushText()
                    val last = blocks.lastOrNull()
                    if (last is ReadingBlock.Blank) {
                        blocks[blocks.lastIndex] = last.copy(count = last.count + 1)
                    } else {
                        blocks += ReadingBlock.Blank(1)
                    }
                }
                line.trim() == "---" -> {
                    flushText()
                    blocks += ReadingBlock.Rule
                }
                heading != null -> {
                    flushText()
                    blocks += ReadingBlock.Heading(
                        level = heading.groupValues[1].length,
                        spans = parseInline(heading.groupValues[2]),
                    )
                }
                line == ">" || line.startsWith("> ") -> {
                    flushParagraph()
                    quote += parseInline(line.removePrefix("> ").removePrefix(">"))
                }
                else -> {
                    flushQuote()
                    paragraph += parseInline(line)
                }
            }
        }
        flushText()
        return blocks
    }

    /**
     * Inline emphasis for one line. `***both***`, `**bold**`, and
     * `*italic*` nest (bold may contain italic and the other way
     * round); a marker with no closing partner, or with nothing
     * between the pair, stays literal text.
     */
    fun parseInline(
        text: String,
        bold: Boolean = false,
        italic: Boolean = false,
    ): List<ReadingSpan> {
        val spans = mutableListOf<ReadingSpan>()
        var index = 0
        var plainStart = 0

        fun flushPlain(end: Int) {
            if (end > plainStart) {
                spans += ReadingSpan(text.substring(plainStart, end), bold, italic)
            }
        }

        while (index < text.length) {
            if (text[index] != '*') {
                index++
                continue
            }
            // Longest marker first so *** is not read as ** plus *.
            val marker = when {
                text.startsWith("***", index) -> "***"
                text.startsWith("**", index) -> "**"
                else -> "*"
            }
            val contentStart = index + marker.length
            val close = if (marker == "*") {
                // A lone closing star, not half of a ** pair, so
                // *italic with **bold** inside* nests correctly.
                var candidate = text.indexOf('*', contentStart)
                while (candidate != -1 &&
                    (text.getOrNull(candidate + 1) == '*' ||
                        text.getOrNull(candidate - 1) == '*')
                ) {
                    candidate = text.indexOf('*', candidate + 1)
                }
                candidate
            } else if (marker == "**") {
                // **bold *and italic*** closes italic then bold: when
                // the closing pair is really a triple and the inside
                // holds an unmatched single star, the bold pair is
                // the last two stars, not the first two.
                val candidate = text.indexOf("**", contentStart)
                if (candidate != -1 &&
                    text.getOrNull(candidate + 2) == '*' &&
                    text.substring(contentStart, candidate)
                        .count { it == '*' } % 2 == 1
                ) {
                    candidate + 1
                } else {
                    candidate
                }
            } else {
                text.indexOf(marker, contentStart)
            }
            if (close <= contentStart) {
                // Unmatched or empty pair: literal asterisks.
                index = contentStart
                continue
            }
            flushPlain(index)
            spans += parseInline(
                text = text.substring(contentStart, close),
                bold = bold || marker.length >= 2,
                italic = italic || marker.length != 2,
            )
            index = close + marker.length
            plainStart = index
        }
        flushPlain(text.length)
        return spans
    }
}
