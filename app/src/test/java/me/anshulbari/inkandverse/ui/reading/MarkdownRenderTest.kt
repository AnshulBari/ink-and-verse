package me.anshulbari.inkandverse.ui.reading

import org.junit.Assert.assertEquals
import org.junit.Test

class MarkdownRenderTest {

    private fun paragraphLines(block: ReadingBlock): List<String> =
        (block as ReadingBlock.Paragraph).lines.map { spans ->
            spans.joinToString("") { it.text }
        }

    @Test
    fun `single line breaks inside a stanza are kept, never reflowed`() {
        val blocks = MarkdownRender.parse("first line\nsecond line\nthird")
        assertEquals(1, blocks.size)
        assertEquals(
            listOf("first line", "second line", "third"),
            paragraphLines(blocks[0]),
        )
    }

    @Test
    fun `blank lines are preserved with their exact count`() {
        val blocks = MarkdownRender.parse("\n\nstanza one\n\n\n\nstanza two\n")
        assertEquals(ReadingBlock.Blank(2), blocks[0])
        assertEquals(listOf("stanza one"), paragraphLines(blocks[1]))
        assertEquals(ReadingBlock.Blank(3), blocks[2])
        assertEquals(listOf("stanza two"), paragraphLines(blocks[3]))
        assertEquals(ReadingBlock.Blank(1), blocks[4])
        assertEquals(5, blocks.size)
    }

    @Test
    fun `empty body renders nothing`() {
        assertEquals(emptyList<ReadingBlock>(), MarkdownRender.parse(""))
    }

    @Test
    fun `headings quotes and rules become blocks`() {
        val blocks = MarkdownRender.parse(
            "# Title line\n## Smaller\nbody\n> quoted one\n> quoted two\n---\nafter",
        )
        assertEquals(ReadingBlock.Heading::class, blocks[0]::class)
        assertEquals(1, (blocks[0] as ReadingBlock.Heading).level)
        assertEquals(2, (blocks[1] as ReadingBlock.Heading).level)
        assertEquals(listOf("body"), paragraphLines(blocks[2]))
        val quote = blocks[3] as ReadingBlock.Quote
        assertEquals(
            listOf("quoted one", "quoted two"),
            quote.lines.map { spans -> spans.joinToString("") { it.text } },
        )
        assertEquals(ReadingBlock.Rule, blocks[4])
        assertEquals(listOf("after"), paragraphLines(blocks[5]))
    }

    @Test
    fun `deeper headings and stray markers stay literal`() {
        val blocks = MarkdownRender.parse("### not a heading\n#no space")
        assertEquals(
            listOf("### not a heading", "#no space"),
            paragraphLines(blocks[0]),
        )
    }

    @Test
    fun `bold italic and both render as spans`() {
        val spans = MarkdownRender.parseInline(
            "a **bold** and *italic* and ***both*** end",
        )
        assertEquals(
            listOf(
                ReadingSpan("a "),
                ReadingSpan("bold", bold = true),
                ReadingSpan(" and "),
                ReadingSpan("italic", italic = true),
                ReadingSpan(" and "),
                ReadingSpan("both", bold = true, italic = true),
                ReadingSpan(" end"),
            ),
            spans,
        )
    }

    @Test
    fun `emphasis nests both ways`() {
        assertEquals(
            listOf(
                ReadingSpan("bold ", bold = true),
                ReadingSpan("and italic", bold = true, italic = true),
            ),
            MarkdownRender.parseInline("**bold *and italic***"),
        )
        assertEquals(
            listOf(
                ReadingSpan("italic ", italic = true),
                ReadingSpan("and bold", bold = true, italic = true),
                ReadingSpan(" tail", italic = true),
            ),
            MarkdownRender.parseInline("*italic **and bold** tail*"),
        )
    }

    @Test
    fun `unmatched or empty markers stay literal text`() {
        assertEquals(
            listOf(ReadingSpan("2 * 3 = 6")),
            MarkdownRender.parseInline("2 * 3 = 6"),
        )
        assertEquals(
            listOf(ReadingSpan("a ** b")),
            MarkdownRender.parseInline("a ** b"),
        )
        assertEquals(
            listOf(ReadingSpan("****")),
            MarkdownRender.parseInline("****"),
        )
    }

    @Test
    fun `typography values format quietly`() {
        assertEquals("19 sp", formatTypographyValue(19f, "sp"))
        assertEquals("19.5 sp", formatTypographyValue(19.5f, "sp"))
        assertEquals("1.7×", formatTypographyValue(1.7f, "×"))
        assertEquals("2×", formatTypographyValue(2f, "×"))
    }
}
