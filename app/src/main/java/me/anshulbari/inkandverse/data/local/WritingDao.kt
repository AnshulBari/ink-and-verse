package me.anshulbari.inkandverse.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Library sort orders from the spec; pinned always floats first. */
enum class LibrarySort(val label: String) {
    RECENTLY_MODIFIED("Recently modified"),
    RECENTLY_CREATED("Recently created"),
    OLDEST_FIRST("Oldest first"),
    ALPHABETICAL("Alphabetical"),
    WORD_COUNT("Word count"),
}

@Dao
interface WritingDao {

    @Insert
    suspend fun insert(writing: WritingEntity): Long

    @Update
    suspend fun update(writing: WritingEntity)

    @Delete
    suspend fun delete(writing: WritingEntity)

    @Query("SELECT * FROM writings WHERE id = :id")
    fun observeById(id: Long): Flow<WritingEntity?>

    @Query("SELECT * FROM writings WHERE id = :id")
    suspend fun getById(id: Long): WritingEntity?

    @Query("SELECT * FROM writings WHERE uuid = :uuid")
    suspend fun getByUuid(uuid: String): WritingEntity?

    /**
     * The library query: every filter is optional and combinable, and
     * trashed pieces never appear. Null means "not filtering on this".
     */
    @Query(
        """
        SELECT DISTINCT w.* FROM writings w
        LEFT JOIN writing_tags wt
            ON wt.writingId = w.id AND (:tagId IS NULL OR wt.tagId = :tagId)
        WHERE w.deletedAt IS NULL
            AND (:type IS NULL OR w.type = :type)
            AND (:status IS NULL OR w.status = :status)
            AND (:collectionId IS NULL OR w.collectionId = :collectionId)
            AND (:themeId IS NULL OR w.themeId = :themeId)
            AND (:favoritesOnly = 0 OR w.isFavorite = 1)
            AND (:pinnedOnly = 0 OR w.isPinned = 1)
            AND (:tagId IS NULL OR wt.tagId IS NOT NULL)
        ORDER BY w.isPinned DESC,
            CASE :sort WHEN 'RECENTLY_MODIFIED' THEN w.updatedAt END DESC,
            CASE :sort WHEN 'RECENTLY_CREATED' THEN w.createdAt END DESC,
            CASE :sort WHEN 'OLDEST_FIRST' THEN w.createdAt END ASC,
            CASE :sort WHEN 'ALPHABETICAL' THEN w.title END COLLATE NOCASE ASC,
            CASE :sort WHEN 'WORD_COUNT' THEN w.wordCount END DESC,
            w.updatedAt DESC
        """,
    )
    fun observeLibrary(
        type: WritingType? = null,
        status: WritingStatus? = null,
        collectionId: Long? = null,
        themeId: String? = null,
        tagId: Long? = null,
        favoritesOnly: Boolean = false,
        pinnedOnly: Boolean = false,
        sort: LibrarySort = LibrarySort.RECENTLY_MODIFIED,
    ): Flow<List<WritingEntity>>

    @Query(
        "SELECT * FROM writings WHERE deletedAt IS NULL " +
            "ORDER BY updatedAt DESC LIMIT :limit",
    )
    fun observeRecentlyEdited(limit: Int): Flow<List<WritingEntity>>

    @Query(
        "SELECT * FROM writings WHERE deletedAt IS NULL AND isFavorite = 1 " +
            "ORDER BY isPinned DESC, updatedAt DESC LIMIT :limit",
    )
    fun observeFavorites(limit: Int): Flow<List<WritingEntity>>

    /** Home's Continue Writing card: the draft touched most recently. */
    @Query(
        "SELECT * FROM writings WHERE deletedAt IS NULL AND status = 'DRAFT' " +
            "ORDER BY updatedAt DESC LIMIT 1",
    )
    fun observeMostRecentDraft(): Flow<WritingEntity?>

    /** Pieces begun in [fromInclusive, toExclusive) — Home activity line. */
    @Query(
        "SELECT COUNT(*) FROM writings WHERE deletedAt IS NULL " +
            "AND createdAt >= :fromInclusive AND createdAt < :toExclusive",
    )
    fun observeCountCreatedBetween(
        fromInclusive: Long,
        toExclusive: Long,
    ): Flow<Int>

    /** The whole archive, newest first; trashed pieces never appear. */
    @Query(
        "SELECT * FROM writings WHERE deletedAt IS NULL " +
            "ORDER BY createdAt DESC",
    )
    fun observeArchive(): Flow<List<WritingEntity>>

    /** Archive timeline: created in [fromInclusive, toExclusive). */
    @Query(
        "SELECT * FROM writings WHERE deletedAt IS NULL " +
            "AND createdAt >= :fromInclusive AND createdAt < :toExclusive " +
            "ORDER BY createdAt DESC",
    )
    fun observeCreatedBetween(
        fromInclusive: Long,
        toExclusive: Long,
    ): Flow<List<WritingEntity>>

    /**
     * On This Day: same month/day in earlier years. [monthDay] is
     * "MM-dd" in local time, [currentYear] excludes this year's pieces.
     */
    @Query(
        """
        SELECT * FROM writings
        WHERE deletedAt IS NULL
            AND strftime('%m-%d', createdAt / 1000, 'unixepoch', 'localtime') = :monthDay
            AND CAST(strftime('%Y', createdAt / 1000, 'unixepoch', 'localtime') AS INTEGER)
                < :currentYear
        ORDER BY createdAt DESC
        """,
    )
    fun observeOnThisDay(monthDay: String, currentYear: Int): Flow<List<WritingEntity>>

    @Query(
        "SELECT * FROM writings WHERE deletedAt IS NOT NULL " +
            "ORDER BY deletedAt DESC",
    )
    fun observeTrash(): Flow<List<WritingEntity>>

    @Query("UPDATE writings SET deletedAt = :deletedAt WHERE id = :id")
    suspend fun moveToTrash(id: Long, deletedAt: Long)

    @Query("UPDATE writings SET deletedAt = NULL WHERE id = :id")
    suspend fun restoreFromTrash(id: Long)

    /** Permanent deletion of trash older than the retention window. */
    @Query("DELETE FROM writings WHERE deletedAt IS NOT NULL AND deletedAt < :cutoff")
    suspend fun purgeTrashOlderThan(cutoff: Long): Int

    @Query("DELETE FROM writings WHERE deletedAt IS NOT NULL")
    suspend fun emptyTrash(): Int

    @Query("UPDATE writings SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: Long, isFavorite: Boolean)

    @Query("UPDATE writings SET isPinned = :isPinned WHERE id = :id")
    suspend fun setPinned(id: Long, isPinned: Boolean)

    @Query("UPDATE writings SET collectionId = :collectionId WHERE id = :id")
    suspend fun setCollection(id: Long, collectionId: Long?)

    @Query("UPDATE writings SET themeId = :themeId WHERE id = :id")
    suspend fun setTheme(id: Long, themeId: String?)

    @Query(
        "SELECT COUNT(*) FROM writings WHERE deletedAt IS NULL",
    )
    fun observeCount(): Flow<Int>

    @Query(
        "SELECT COALESCE(SUM(wordCount), 0) FROM writings WHERE deletedAt IS NULL",
    )
    fun observeTotalWords(): Flow<Int>

    /** Restore-replace only: empties the table inside its transaction. */
    @Query("DELETE FROM writings")
    suspend fun deleteAll()

    /** Everything, trash included — for backup. */
    @Query("SELECT * FROM writings ORDER BY createdAt ASC")
    suspend fun getAllForBackup(): List<WritingEntity>
}

@Dao
interface CollectionDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(collection: CollectionEntity): Long

    @Update
    suspend fun update(collection: CollectionEntity)

    @Delete
    suspend fun delete(collection: CollectionEntity)

    @Query("SELECT * FROM collections WHERE id = :id")
    suspend fun getById(id: Long): CollectionEntity?

    @Query(
        "SELECT * FROM collections WHERE name = :name COLLATE NOCASE LIMIT 1",
    )
    suspend fun getByName(name: String): CollectionEntity?

    @Query("SELECT * FROM collections ORDER BY sortOrder ASC, name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<CollectionEntity>>

    @Query(
        """
        SELECT c.*, COUNT(w.id) AS writingCount
        FROM collections c
        LEFT JOIN writings w
            ON w.collectionId = c.id AND w.deletedAt IS NULL
        GROUP BY c.id
        ORDER BY c.sortOrder ASC, c.name COLLATE NOCASE ASC
        """,
    )
    fun observeAllWithCounts(): Flow<List<CollectionWithCount>>

    @Query("SELECT COUNT(*) FROM collections")
    suspend fun count(): Int

    @Query("DELETE FROM collections")
    suspend fun deleteAll()

    @Query("SELECT * FROM collections ORDER BY sortOrder ASC, name COLLATE NOCASE ASC")
    suspend fun getAllForBackup(): List<CollectionEntity>
}

data class CollectionWithCount(
    @androidx.room.Embedded val collection: CollectionEntity,
    val writingCount: Int,
)
