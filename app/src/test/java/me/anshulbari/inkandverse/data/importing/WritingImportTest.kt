package me.anshulbari.inkandverse.data.importing

import java.time.ZoneId
import me.anshulbari.inkandverse.data.export.WritingExport
import me.anshulbari.inkandverse.data.local.WritingEntity
import me.anshulbari.inkandverse.data.local.WritingType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WritingImportTest {

    private val utc: ZoneId = ZoneId.of("UTC")
    private val writing = WritingEntity(
        uuid = "w1",
        title = "Café Rain: a \"quoted\" title",
        subtitle = "for the monsoon",
        body = "soft rain\n\n\non the roof",
        type = WritingType.POEM,
        createdAt = 1_700_000_000_000L, // 14 Nov 2023 UTC
        updatedAt = 1_700_100_000_000L,
    )

    @Test
    fun `our markdown export round-trips`() {
        val markdown = WritingExport.formatMarkdown(
            writing, "Poetry", listOf("Rain", "Night"), utc,
        )
        val imported = WritingImport.parse("cafe-rain.md", markdown, utc)!!
        assertEquals(writing.title, imported.title)
        assertEquals("for the monsoon", imported.subtitle)
        assertEquals(WritingType.POEM, imported.type)
        assertEquals("Poetry", imported.collectionName)
        assertEquals(listOf("Rain", "Night"), imported.tags)
        assertEquals(writing.body, imported.body)
        // The export states a date, so the piece keeps its day.
        assertEquals(
            java.time.LocalDate.of(2023, 11, 14)
                .atStartOfDay(utc).toInstant().toEpochMilli(),
            imported.createdAt,
        )
    }

    @Test
    fun `our plain-text export round-trips`() {
        val text = WritingExport.formatTxt(
            writing, "Poetry", listOf("Rain"), utc,
        )
        val imported = WritingImport.parse("cafe-rain.txt", text, utc)!!
        assertEquals(writing.title, imported.title)
        assertEquals("for the monsoon", imported.subtitle)
        assertEquals(WritingType.POEM, imported.type)
        assertEquals("Poetry", imported.collectionName)
        assertEquals(listOf("Rain"), imported.tags)
        assertEquals(writing.body, imported.body)
    }

    @Test
    fun `a markdown heading becomes the title`() {
        val imported = WritingImport.parse(
            "notes.md",
            "# First Light\n\nline one\nline two\n",
            utc,
        )!!
        assertEquals("First Light", imported.title)
        assertEquals("line one\nline two", imported.body)
    }

    @Test
    fun `a short first line followed by a blank line is the title`() {
        val imported = WritingImport.parse(
            "poem.txt",
            "Monsoon Letter\n\nDear rain,\ncome back.\n",
            utc,
        )!!
        assertEquals("Monsoon Letter", imported.title)
        assertEquals("Dear rain,\ncome back.", imported.body)
    }

    @Test
    fun `anything else keeps the whole file as the body`() {
        val text = "no title here\njust lines\n\nand more"
        val imported = WritingImport.parse("my_old-poem.txt", text, utc)!!
        assertEquals("my old poem", imported.title)
        assertEquals(text, imported.body)
    }

    @Test
    fun `crlf and a bom are not part of the writing`() {
        val imported = WritingImport.parse(
            "poem.txt",
            "\uFEFFTitle\r\n\r\nbody\r\n",
            utc,
        )!!
        assertEquals("Title", imported.title)
        assertEquals("body", imported.body)
    }

    @Test
    fun `an unknown front-matter type becomes a custom type`() {
        val imported = WritingImport.parse(
            "haiku.md",
            "---\ntitle: \"Small\"\ntype: \"Haiku\"\n---\n\n# Small\n\nfive seven five\n",
            utc,
        )!!
        assertEquals(WritingType.CUSTOM, imported.type)
        assertEquals("Haiku", imported.customTypeName)
        assertEquals("five seven five", imported.body)
    }

    @Test
    fun `blank files import nothing`() {
        assertNull(WritingImport.parse("empty.txt", "  \n\n", utc))
        assertNull(WritingImport.parse("empty.md", "", utc))
    }
}
