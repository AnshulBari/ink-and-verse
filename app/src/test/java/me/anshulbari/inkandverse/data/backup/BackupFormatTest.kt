package me.anshulbari.inkandverse.data.backup

import me.anshulbari.inkandverse.data.EditorPreferences
import me.anshulbari.inkandverse.data.LibraryViewMode
import me.anshulbari.inkandverse.data.OpenTapDefault
import me.anshulbari.inkandverse.data.ReadingPreferences
import me.anshulbari.inkandverse.data.TextAlignment
import me.anshulbari.inkandverse.data.local.LibrarySort
import me.anshulbari.inkandverse.data.local.WritingStatus
import me.anshulbari.inkandverse.data.local.WritingType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Shared fixture: one of everything, awkward text included. */
internal fun sampleBackup(): BackupData = BackupData(
    exportedAt = 1_767_000_000_000L,
    writings = listOf(
        BackupWriting(
            uuid = "writing-1",
            title = "Café \"Rain\" \\ notes",
            subtitle = "a subtitle",
            description = null,
            body = "line one\n\n\nline\ttwo — café 🌧\n",
            type = WritingType.POEM,
            customTypeName = null,
            status = WritingStatus.COMPLETED,
            collectionUuid = "collection-1",
            themeId = "monsoon",
            isFavorite = true,
            isPinned = false,
            tagUuids = listOf("tag-1"),
            createdAt = 1_700_000_000_000L,
            updatedAt = 1_700_100_000_000L,
            deletedAt = null,
        ),
        BackupWriting(
            uuid = "writing-2",
            title = "",
            subtitle = null,
            description = "trashed piece",
            body = "gone but backed up",
            type = WritingType.CUSTOM,
            customTypeName = "Haiku",
            status = WritingStatus.DRAFT,
            collectionUuid = null,
            themeId = null,
            isFavorite = false,
            isPinned = true,
            tagUuids = emptyList(),
            createdAt = 1_700_200_000_000L,
            updatedAt = 1_700_300_000_000L,
            deletedAt = 1_700_400_000_000L,
        ),
    ),
    collections = listOf(
        BackupCollection(
            uuid = "collection-1",
            name = "Poetry",
            description = null,
            sortOrder = 0,
            createdAt = 1_700_000_000_000L,
            updatedAt = 1_700_000_000_000L,
        ),
    ),
    tags = listOf(
        BackupTag("tag-1", "Rain", 1_700_000_000_000L),
    ),
    fragments = listOf(
        BackupFragment(
            uuid = "fragment-1",
            text = "a single line",
            tagUuids = listOf("tag-1"),
            createdAt = 1_700_000_000_000L,
            updatedAt = 1_700_050_000_000L,
            deletedAt = null,
        ),
    ),
    rememberedLines = listOf(
        BackupRememberedLine(
            uuid = "line-1",
            writingUuid = "writing-1",
            lineText = "line one",
            createdAt = 1_700_060_000_000L,
        ),
    ),
    preferences = BackupPreferences(
        appThemeId = "monsoon",
        editor = EditorPreferences(
            defaultType = WritingType.REFLECTION,
            fontSizeSp = 19.5f,
            lineSpacing = 1.8f,
            alignment = TextAlignment.CENTER,
            showWordCount = false,
            openTapDefault = OpenTapDefault.READING,
        ),
        reading = ReadingPreferences(
            fontSizeSp = 21f,
            lineSpacing = 1.9f,
            paragraphSpacing = 1.4f,
            alignment = TextAlignment.CENTER,
        ),
        reduceMotion = true,
        libraryViewMode = LibraryViewMode.GRID,
        librarySort = LibrarySort.ALPHABETICAL,
    ),
)

class BackupFormatTest {

    @Test
    fun `backup survives an encode decode round trip exactly`() {
        val backup = sampleBackup()
        assertEquals(backup, BackupFormat.decode(BackupFormat.encode(backup)))
    }

    @Test
    fun `zip backup round trips and carries readable markdown`() {
        val backup = sampleBackup()
        val zip = BackupArchive.createZip(backup)
        assertEquals(backup, BackupArchive.readBackup(zip))

        val entries = mutableMapOf<String, String>()
        java.util.zip.ZipInputStream(zip.inputStream()).use { stream ->
            while (true) {
                val entry = stream.nextEntry ?: break
                entries[entry.name] =
                    stream.readBytes().toString(Charsets.UTF_8)
            }
        }
        assertTrue(entries.containsKey("backup.json"))
        assertTrue(entries.containsKey("README.txt"))
        // The trashed piece is in backup.json only, not the folder.
        val markdown = entries.keys.filter { it.startsWith("writings/") }
        assertEquals(1, markdown.size)
        assertTrue(entries.getValue(markdown.single()).contains("line one"))
        assertTrue(entries.containsKey("fragments.md"))
        assertTrue(entries.containsKey("remembered-lines.md"))
    }

    @Test
    fun `edited backup fails its checksum`() {
        val encoded = BackupFormat.encode(sampleBackup())
        val edited = encoded.replace("line one", "line 0ne")
        assertInvalid(edited, "checksum")
    }

    @Test
    fun `newer format version is refused with guidance`() {
        val encoded = BackupFormat.encode(sampleBackup())
            .replace("\"version\": 1", "\"version\": 99")
        assertInvalid(encoded, "newer version")
    }

    @Test
    fun `foreign and broken files are refused`() {
        assertInvalid("{\"hello\": true}", "not an Ink & Verse backup")
        assertInvalid("not json at all", "not a readable")
        assertInvalid("", "not a readable")
    }

    @Test
    fun `dangling references are refused`() {
        val backup = sampleBackup().let { data ->
            data.copy(
                writings = data.writings.map {
                    if (it.uuid == "writing-1") {
                        it.copy(collectionUuid = "missing")
                    } else {
                        it
                    }
                },
            )
        }
        assertInvalid(BackupFormat.encode(backup), "collection")
    }

    @Test
    fun `duplicate identities are refused`() {
        val backup = sampleBackup().let { data ->
            data.copy(tags = data.tags + data.tags)
        }
        assertInvalid(BackupFormat.encode(backup), "share an identity")
    }

    @Test
    fun `zip without a backup inside is refused`() {
        val bytes = java.io.ByteArrayOutputStream()
        java.util.zip.ZipOutputStream(bytes).use { zip ->
            zip.putNextEntry(java.util.zip.ZipEntry("notes.txt"))
            zip.write("hello".toByteArray())
            zip.closeEntry()
        }
        try {
            BackupArchive.readBackup(bytes.toByteArray())
            fail("Expected BackupFormatException")
        } catch (error: BackupFormatException) {
            assertTrue(error.message!!.contains("does not contain"))
        }
    }

    @Test
    fun `json codec handles escapes and rejects duplicates`() {
        val value = Json.parse(
            """{"a": "x\né😀", "b": [1, -2.5e3, true, null]}""",
        ) as JsonValue.Obj
        assertEquals(
            "x\né😀",
            (value["a"] as JsonValue.Str).value,
        )
        assertEquals(
            """{"a":"x\né😀","b":[1,-2.5e3,true,null]}""",
            Json.write(value),
        )
        try {
            Json.parse("""{"a": 1, "a": 2}""")
            fail("Expected JsonParseException")
        } catch (expected: JsonParseException) {
            // Duplicate keys would make the checksum ambiguous.
        }
    }

    private fun assertInvalid(text: String, messagePart: String) {
        try {
            BackupFormat.decode(text)
            fail("Expected BackupFormatException containing '$messagePart'")
        } catch (error: BackupFormatException) {
            assertTrue(
                "Message '${error.message}' should contain '$messagePart'",
                error.message!!.contains(messagePart),
            )
        }
    }
}
