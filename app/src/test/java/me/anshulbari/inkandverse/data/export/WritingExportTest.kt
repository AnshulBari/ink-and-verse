package me.anshulbari.inkandverse.data.export

import java.time.ZoneId
import me.anshulbari.inkandverse.data.local.WritingEntity
import me.anshulbari.inkandverse.data.local.WritingType
import me.anshulbari.inkandverse.ui.reading.ReadingSpan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WritingExportTest {

    private val writing = WritingEntity(
        uuid = "w1",
        title = "Café Rain: a \"quoted\" title",
        subtitle = "for the monsoon",
        body = "soft rain\n\n\non the roof",
        type = WritingType.POEM,
        createdAt = 1_700_000_000_000L, // 14 Nov 2023 UTC
        updatedAt = 1_700_100_000_000L,
    )
    private val utc: ZoneId = ZoneId.of("UTC")

    @Test
    fun `plain text keeps the body exactly as written`() {
        val text = WritingExport.formatTxt(
            writing, "Poetry", listOf("Rain"), utc,
        )
        assertTrue(text.startsWith("Café Rain: a \"quoted\" title\n"))
        assertTrue(text.contains("for the monsoon\n"))
        assertTrue(text.contains("Poem · Poetry · 14 November 2023 · #Rain"))
        assertTrue(text.endsWith("soft rain\n\n\non the roof\n"))
    }

    @Test
    fun `markdown carries front matter and the verbatim body`() {
        val markdown = WritingExport.formatMarkdown(
            writing, "Poetry", listOf("Rain", "Night"), utc,
        )
        assertTrue(
            markdown.contains(
                "title: \"Café Rain: a \\\"quoted\\\" title\"",
            ),
        )
        assertTrue(markdown.contains("collection: \"Poetry\""))
        assertTrue(markdown.contains("tags: [\"Rain\", \"Night\"]"))
        assertTrue(markdown.contains("created: 2023-11-14"))
        assertTrue(markdown.contains("# Café Rain"))
        assertTrue(markdown.endsWith("soft rain\n\n\non the roof\n"))
    }

    @Test
    fun `untitled pieces still export under a name`() {
        val untitled = writing.copy(title = "", subtitle = null)
        assertEquals(
            "untitled.md",
            WritingExport.fileName(untitled, ExportFormat.MARKDOWN),
        )
        assertTrue(
            WritingExport.formatTxt(untitled, null, emptyList(), utc)
                .startsWith("Untitled\n"),
        )
    }

    @Test
    fun `file names are folded and filesystem safe`() {
        assertEquals("cafe-rain-a-quoted-title", WritingExport.slug(
            writing.title,
        ))
        assertEquals("untitled", WritingExport.slug("🌧🌧"))
        assertEquals(
            "ink-and-verse-backup-2023-11-14-2213.json",
            BackupFileNames.json(1_700_000_000_000L, utc),
        )
    }

    @Test
    fun `archive names are made unique by numbering`() {
        assertEquals(
            listOf("poem.md", "poem-2.md", "rain.md", "poem-3.md"),
            WritingExport.uniqueFileNames(
                listOf("poem.md", "poem.md", "rain.md", "poem.md"),
            ),
        )
    }

    @Test
    fun `pdf wrapping keeps words whole and emphasis attached`() {
        val words = PdfTextLayout.wordsOf(
            listOf(
                ReadingSpan("soft "),
                ReadingSpan("rain falls", bold = true),
                ReadingSpan(" tonight"),
            ),
        )
        assertEquals(
            listOf("soft", "rain", "falls", "tonight"),
            words.map { it.text },
        )
        assertTrue(words[1].bold && words[2].bold)

        val lines = PdfTextLayout.wrap(
            words = words,
            maxWidth = 11f,
            measure = { it.text.length.toFloat() },
            spaceWidth = 1f,
        )
        assertEquals(
            listOf(listOf("soft", "rain"), listOf("falls"), listOf("tonight")),
            lines.map { line -> line.map { it.text } },
        )
    }

    @Test
    fun `pdf pagination breaks pages and never loops`() {
        assertEquals(
            listOf(listOf(0, 1), listOf(2, 3), listOf(4)),
            PdfTextLayout.paginate(
                listOf(40f, 40f, 40f, 40f, 40f),
                pageContentHeight = 100f,
            ),
        )
        // A line taller than the page still gets exactly one page.
        assertEquals(
            listOf(listOf(0), listOf(1)),
            PdfTextLayout.paginate(listOf(500f, 10f), 100f),
        )
        assertEquals(
            listOf(emptyList<Int>()),
            PdfTextLayout.paginate(emptyList(), 100f),
        )
    }
}
