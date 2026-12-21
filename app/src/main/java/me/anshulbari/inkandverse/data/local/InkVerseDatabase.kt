package me.anshulbari.inkandverse.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import java.util.UUID

/**
 * The local database is the source of truth — there is no other copy.
 * Schema is exported to app/schemas and committed; every future version
 * bump ships a tested migration. Destructive fallback is never enabled:
 * losing the library to a schema change is the one unforgivable bug.
 */
@Database(
    entities = [
        WritingEntity::class,
        CollectionEntity::class,
        TagEntity::class,
        WritingTagCrossRef::class,
        FragmentEntity::class,
        FragmentTagCrossRef::class,
        RememberedLineEntity::class,
        WritingFts::class,
        FragmentFts::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(WritingConverters::class)
abstract class InkVerseDatabase : RoomDatabase() {

    abstract fun writingDao(): WritingDao
    abstract fun collectionDao(): CollectionDao
    abstract fun tagDao(): TagDao
    abstract fun fragmentDao(): FragmentDao
    abstract fun rememberedLineDao(): RememberedLineDao
    abstract fun searchDao(): SearchDao

    companion object {
        const val NAME = "ink_and_verse.db"

        /** Shelves seeded empty on first run; rename/delete freely. */
        val DEFAULT_COLLECTIONS = listOf("Poetry", "Stories", "Reflections")

        fun create(context: Context): InkVerseDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                InkVerseDatabase::class.java,
                NAME,
            )
                .addCallback(SeedCallback())
                .build()

        /**
         * Seeds the default collections exactly once, when the database
         * file is first created. Deleting them later sticks — seeding
         * is not repeated on open.
         */
        class SeedCallback : Callback() {
            override fun onCreate(connection: SQLiteConnection) {
                super.onCreate(connection)
                val now = System.currentTimeMillis()
                // Names are our own constants, never user input.
                DEFAULT_COLLECTIONS.forEachIndexed { index, name ->
                    connection.execSQL(
                        "INSERT INTO collections " +
                            "(uuid, name, description, sortOrder, createdAt, updatedAt) " +
                            "VALUES ('${UUID.randomUUID()}', '$name', NULL, " +
                            "$index, $now, $now)",
                    )
                }
            }
        }
    }
}
