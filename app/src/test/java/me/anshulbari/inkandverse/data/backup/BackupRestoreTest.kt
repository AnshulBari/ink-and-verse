package me.anshulbari.inkandverse.data.backup

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import me.anshulbari.inkandverse.data.AppPreferences
import me.anshulbari.inkandverse.data.CollectionRepository
import me.anshulbari.inkandverse.data.FragmentRepository
import me.anshulbari.inkandverse.data.RememberedLineRepository
import me.anshulbari.inkandverse.data.SearchRepository
import me.anshulbari.inkandverse.data.TagRepository
import me.anshulbari.inkandverse.data.ThemePreferences
import me.anshulbari.inkandverse.data.WritingRepository
import me.anshulbari.inkandverse.data.local.InkVerseDatabase
import me.anshulbari.inkandverse.data.local.testDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Restore against the real SQLite engine: a backup taken from one
 * database must rebuild the same library in another, and merge must
 * never lose what is already here.
 */
class BackupRestoreTest {

    private lateinit var source: InkVerseDatabase
    private lateinit var target: InkVerseDatabase
    private val files = mutableListOf<File>()
    private var now = 1_700_000_000_000L

    @Before
    fun setUp() {
        source = testDatabase()
        target = testDatabase()
    }

    @After
    fun tearDown() {
        source.close()
        target.close()
        files.forEach { it.delete() }
    }

    private fun backupRepository(
        db: InkVerseDatabase,
    ): Pair<BackupRepository, AppPreferences> {
        val file = File.createTempFile("inkverse-prefs", ".preferences_pb")
        files += file
        val dataStore = PreferenceDataStoreFactory.create(
            produceFile = { file },
        )
        val appPreferences = AppPreferences(dataStore)
        val repository = BackupRepository(
            database = db,
            appPreferences = appPreferences,
            themePreferences = ThemePreferences(dataStore),
            clock = { now },
        )
        return repository to appPreferences
    }

    /** A small library in [source]: shelf, tagged piece, fragment, line. */
    private suspend fun seedSource(): Long {
        val tags = TagRepository(source.tagDao()) { now }
        val writings = WritingRepository(source.writingDao(), tags) { now }
        val collections = CollectionRepository(source.collectionDao()) { now }
        val fragments = FragmentRepository(
            source, writings, tags,
        ) { now }
        val lines = RememberedLineRepository(
            source.rememberedLineDao(),
        ) { now }

        val shelf = collections.observeCollections().first()
            .first { it.name == "Poetry" }
        val writingId = writings.create(
            title = "Café Rain",
            body = "soft rain\non the café roof",
            collectionId = shelf.id,
            themeId = "monsoon",
        )
        writings.setTags(writingId, listOf("Rain", "Night"))
        writings.setFavorite(writingId, true)
        fragments.capture("a fragment about rain")
        lines.remember(writingId, "soft rain")
        val trashedId = writings.create(title = "Old draft", body = "x")
        writings.moveToTrash(trashedId)
        return writingId
    }

    @Test
    fun `replace restores the whole library into a fresh database`() =
        runBlocking {
            seedSource()
            val (sourceBackup, _) = backupRepository(source)
            val backup = BackupFormat.decode(
                BackupFormat.encode(sourceBackup.createBackup()),
            )

            val (targetBackup, _) = backupRepository(target)
            val summary = targetBackup.restore(backup, RestoreMode.REPLACE)
            assertEquals(2, summary.writingsAdded)
            assertTrue(summary.preferencesApplied)

            val restored = target.writingDao().getAllForBackup()
            assertEquals(2, restored.size)
            val poem = restored.first { it.title == "Café Rain" }
            assertEquals("soft rain\non the café roof", poem.body)
            assertEquals("monsoon", poem.themeId)
            assertTrue(poem.isFavorite)
            assertEquals(6, poem.wordCount)
            assertNotNull(poem.collectionId)
            assertEquals(
                "Poetry",
                target.collectionDao().getById(poem.collectionId!!)?.name,
            )
            // Trash came back as trash.
            assertNotNull(restored.first { it.title == "Old draft" }.deletedAt)
            assertEquals(
                listOf("Night", "Rain"),
                target.tagDao().observeTagsForWriting(poem.id).first()
                    .map { it.name },
            )
            assertEquals(1, target.fragmentDao().getAllForBackup().size)
            assertEquals(
                1,
                target.rememberedLineDao().getAllForBackup().size,
            )
            // Search works on the restored copy, folding included.
            val hits = SearchRepository(target.searchDao())
                .search("cafe").first().writings
            assertEquals(listOf("Café Rain"), hits.map { it.writing.title })

            // A backup of the restored library equals the original,
            // apart from the export moment.
            val roundTripped = targetBackup.createBackup()
            assertEquals(
                backup.copy(exportedAt = roundTripped.exportedAt),
                roundTripped,
            )
        }

    @Test
    fun `merge adds what is missing and keeps the newer copy`() =
        runBlocking {
            seedSource()
            val (sourceBackup, _) = backupRepository(source)
            val backup = sourceBackup.createBackup()

            // The target already has the same piece, edited later,
            // plus a piece of its own the backup does not know.
            val (targetBackup, _) = backupRepository(target)
            targetBackup.restore(backup, RestoreMode.REPLACE)
            val poem = target.writingDao().getAllForBackup()
                .first { it.title == "Café Rain" }
            now += 10_000
            val tags = TagRepository(target.tagDao()) { now }
            val writings = WritingRepository(
                target.writingDao(), tags,
            ) { now }
            writings.saveContent(
                poem.id, "Café Rain (revised)", "newer body",
            )
            writings.create(title = "Only here", body = "mine")

            // Merging the older backup must not roll the revision back
            // or drop the local-only piece.
            val summary = targetBackup.restore(backup, RestoreMode.MERGE)
            assertEquals(0, summary.writingsAdded)
            assertEquals(2, summary.writingsKept)
            val after = target.writingDao().getAllForBackup()
            assertEquals(3, after.size)
            assertEquals(
                "newer body",
                after.first { it.uuid == poem.uuid }.body,
            )
            assertNotNull(after.firstOrNull { it.title == "Only here" })
            // No duplicates of lines or fragments either.
            assertEquals(
                1,
                target.rememberedLineDao().getAllForBackup().size,
            )
            assertEquals(1, target.fragmentDao().getAllForBackup().size)
        }

    @Test
    fun `merge takes a newer backup copy and unions its tags`() =
        runBlocking {
            seedSource()
            val (sourceBackup, _) = backupRepository(source)
            val first = sourceBackup.createBackup()
            val (targetBackup, _) = backupRepository(target)
            targetBackup.restore(first, RestoreMode.REPLACE)

            // Source edits the piece later and adds a tag.
            now += 20_000
            val sourcePoem = source.writingDao().getAllForBackup()
                .first { it.title == "Café Rain" }
            val sourceTags = TagRepository(source.tagDao()) { now }
            val sourceWritings = WritingRepository(
                source.writingDao(), sourceTags,
            ) { now }
            sourceWritings.saveContent(
                sourcePoem.id, "Café Rain", "revised elsewhere",
            )
            sourceWritings.setTags(
                sourcePoem.id, listOf("Rain", "Night", "Monsoon"),
            )
            val second = sourceBackup.createBackup()

            val summary = targetBackup.restore(second, RestoreMode.MERGE)
            assertEquals(1, summary.writingsUpdated)
            val poem = target.writingDao().getAllForBackup()
                .first { it.title == "Café Rain" }
            assertEquals("revised elsewhere", poem.body)
            assertEquals(
                listOf("Monsoon", "Night", "Rain"),
                target.tagDao().observeTagsForWriting(poem.id).first()
                    .map { it.name },
            )
        }

    @Test
    fun `replace applies preferences but merge leaves them alone`() =
        runBlocking {
            val backup = sampleBackup()
            val (repository, preferences) = backupRepository(target)

            repository.restore(backup, RestoreMode.MERGE)
            assertEquals(18f, preferences.editor.first().fontSizeSp)

            repository.restore(backup, RestoreMode.REPLACE)
            assertEquals(19.5f, preferences.editor.first().fontSizeSp)
            assertTrue(preferences.reduceMotion.first())
            // The seeded shelves were replaced by the backup's own.
            val collections = target.collectionDao().getAllForBackup()
            assertEquals(listOf("Poetry"), collections.map { it.name })
            assertNull(
                target.writingDao().getAllForBackup()
                    .first { it.uuid == "writing-2" }.collectionId,
            )
        }
}
