package me.anshulbari.inkandverse.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Migration safety net. There are no migrations yet — v1 is the first
 * schema — so this validates that the exported v1 schema creates a
 * database Room accepts and that rows survive a close/reopen through
 * the migration path. Every future version bump adds its migration
 * here and a test that data written at the old version is intact at
 * the new one. Destructive fallback is never an option.
 */
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        InkVerseDatabase::class.java,
    )

    @Test
    fun createVersion1AndValidate() {
        val db = helper.createDatabase(TEST_DB, 1)
        db.execSQL(
            "INSERT INTO writings " +
                "(uuid, title, body, type, status, isFavorite, isPinned, " +
                "wordCount, characterCount, foldedSearchText, createdAt, updatedAt) " +
                "VALUES ('test-uuid', 'First poem', 'line one', 'POEM', " +
                "'DRAFT', 0, 0, 2, 8, 'first poem line one', 1, 1)",
        )
        db.close()

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 1, true)
        migrated.query("SELECT title FROM writings WHERE uuid = 'test-uuid'")
            .use { cursor ->
                cursor.moveToFirst()
                assertEquals("First poem", cursor.getString(0))
            }
        migrated.close()
    }

    private companion object {
        const val TEST_DB = "migration-test.db"
    }
}
