package me.anshulbari.inkandverse.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {

    /** Returns -1 when the normalized name already exists. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(tag: TagEntity): Long

    @Delete
    suspend fun delete(tag: TagEntity)

    @Query("SELECT * FROM tags WHERE normalizedName = :normalizedName")
    suspend fun getByNormalizedName(normalizedName: String): TagEntity?

    @Query("SELECT * FROM tags ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<TagEntity>>

    @Query(
        """
        SELECT t.*, COUNT(wt.writingId) AS writingCount
        FROM tags t
        LEFT JOIN writing_tags wt ON wt.tagId = t.id
        GROUP BY t.id
        ORDER BY t.name COLLATE NOCASE ASC
        """,
    )
    fun observeAllWithCounts(): Flow<List<TagWithCount>>

    @Query(
        """
        SELECT t.* FROM tags t
        INNER JOIN writing_tags wt ON wt.tagId = t.id
        WHERE wt.writingId = :writingId
        ORDER BY t.name COLLATE NOCASE ASC
        """,
    )
    fun observeTagsForWriting(writingId: Long): Flow<List<TagEntity>>

    /**
     * Every writing's tags in one flow, for Library entry chips —
     * one query instead of one per visible piece.
     */
    @Query(
        """
        SELECT wt.writingId AS writingId, t.* FROM tags t
        INNER JOIN writing_tags wt ON wt.tagId = t.id
        ORDER BY t.name COLLATE NOCASE ASC
        """,
    )
    fun observeWritingTags(): Flow<List<WritingTagRow>>

    @Query(
        """
        SELECT t.* FROM tags t
        INNER JOIN fragment_tags ft ON ft.tagId = t.id
        WHERE ft.fragmentId = :fragmentId
        ORDER BY t.name COLLATE NOCASE ASC
        """,
    )
    fun observeTagsForFragment(fragmentId: Long): Flow<List<TagEntity>>

    /** Every fragment's tags in one flow, for Fragments list chips. */
    @Query(
        """
        SELECT ft.fragmentId AS fragmentId, t.* FROM tags t
        INNER JOIN fragment_tags ft ON ft.tagId = t.id
        ORDER BY t.name COLLATE NOCASE ASC
        """,
    )
    fun observeFragmentTags(): Flow<List<FragmentTagRow>>

    @Query(
        """
        SELECT t.* FROM tags t
        INNER JOIN fragment_tags ft ON ft.tagId = t.id
        WHERE ft.fragmentId = :fragmentId
        ORDER BY t.name COLLATE NOCASE ASC
        """,
    )
    suspend fun getTagsForFragment(fragmentId: Long): List<TagEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addToWriting(crossRef: WritingTagCrossRef)

    @Query("DELETE FROM writing_tags WHERE writingId = :writingId AND tagId = :tagId")
    suspend fun removeFromWriting(writingId: Long, tagId: Long)

    @Query("DELETE FROM writing_tags WHERE writingId = :writingId")
    suspend fun clearWritingTags(writingId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addToFragment(crossRef: FragmentTagCrossRef)

    @Query("DELETE FROM fragment_tags WHERE fragmentId = :fragmentId AND tagId = :tagId")
    suspend fun removeFromFragment(fragmentId: Long, tagId: Long)

    @Query("DELETE FROM fragment_tags WHERE fragmentId = :fragmentId")
    suspend fun clearFragmentTags(fragmentId: Long)

    /** Tags nothing references any more, so suggestions stay honest. */
    @Query(
        """
        DELETE FROM tags
        WHERE id NOT IN (SELECT tagId FROM writing_tags)
            AND id NOT IN (SELECT tagId FROM fragment_tags)
        """,
    )
    suspend fun deleteOrphans(): Int

    /** Restore-replace only; cross-refs are cleared first. */
    @Query("DELETE FROM writing_tags")
    suspend fun deleteAllWritingTags()

    @Query("DELETE FROM fragment_tags")
    suspend fun deleteAllFragmentTags()

    @Query("DELETE FROM tags")
    suspend fun deleteAll()

    @Query("SELECT * FROM tags ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAllForBackup(): List<TagEntity>

    @Query("SELECT * FROM writing_tags")
    suspend fun getWritingTagsForBackup(): List<WritingTagCrossRef>

    @Query("SELECT * FROM fragment_tags")
    suspend fun getFragmentTagsForBackup(): List<FragmentTagCrossRef>
}

/** One tag on one fragment, from the Fragments-wide join. */
data class FragmentTagRow(
    val fragmentId: Long,
    @Embedded val tag: TagEntity,
)

/** One tag on one writing, from the Library-wide join. */
data class WritingTagRow(
    val writingId: Long,
    @Embedded val tag: TagEntity,
)

data class TagWithCount(
    @Embedded val tag: TagEntity,
    val writingCount: Int,
)

@Dao
interface FragmentDao {

    @Insert
    suspend fun insert(fragment: FragmentEntity): Long

    @androidx.room.Update
    suspend fun update(fragment: FragmentEntity)

    @Delete
    suspend fun delete(fragment: FragmentEntity)

    @Query("SELECT * FROM fragments WHERE id = :id")
    suspend fun getById(id: Long): FragmentEntity?

    @Query(
        "SELECT * FROM fragments WHERE deletedAt IS NULL " +
            "ORDER BY createdAt DESC",
    )
    fun observeAll(): Flow<List<FragmentEntity>>

    @Query("UPDATE fragments SET deletedAt = :deletedAt WHERE id = :id")
    suspend fun moveToTrash(id: Long, deletedAt: Long)

    @Query("UPDATE fragments SET deletedAt = NULL WHERE id = :id")
    suspend fun restoreFromTrash(id: Long)

    @Query("DELETE FROM fragments WHERE deletedAt IS NOT NULL AND deletedAt < :cutoff")
    suspend fun purgeTrashOlderThan(cutoff: Long): Int

    @Query("SELECT COUNT(*) FROM fragments WHERE deletedAt IS NULL")
    fun observeCount(): Flow<Int>

    @Query("DELETE FROM fragments")
    suspend fun deleteAll()

    @Query("SELECT * FROM fragments ORDER BY createdAt ASC")
    suspend fun getAllForBackup(): List<FragmentEntity>
}

@Dao
interface RememberedLineDao {

    @Insert
    suspend fun insert(line: RememberedLineEntity): Long

    @Delete
    suspend fun delete(line: RememberedLineEntity)

    @Query(
        "SELECT * FROM remembered_lines ORDER BY createdAt DESC",
    )
    fun observeAll(): Flow<List<RememberedLineEntity>>

    @Query(
        "SELECT * FROM remembered_lines WHERE writingId = :writingId " +
            "ORDER BY createdAt DESC",
    )
    fun observeForWriting(writingId: Long): Flow<List<RememberedLineEntity>>

    /**
     * Saved lines with their source piece's title, newest first. A
     * line whose source is in the trash hides with it and returns if
     * the piece is restored.
     */
    @Query(
        """
        SELECT rl.*, w.title AS sourceTitle,
            w.type AS sourceType, w.customTypeName AS sourceCustomTypeName
        FROM remembered_lines rl
        JOIN writings w ON w.id = rl.writingId AND w.deletedAt IS NULL
        ORDER BY rl.createdAt DESC, rl.id DESC
        """,
    )
    fun observeAllWithSource(): Flow<List<RememberedLineWithSource>>

    /** The already-saved copy of a line, so remembering twice is a no-op. */
    @Query(
        "SELECT * FROM remembered_lines WHERE writingId = :writingId " +
            "AND lineText = :lineText LIMIT 1",
    )
    suspend fun getByWritingAndText(
        writingId: Long,
        lineText: String,
    ): RememberedLineEntity?

    @Query("DELETE FROM remembered_lines")
    suspend fun deleteAll()

    @Query("SELECT * FROM remembered_lines ORDER BY createdAt ASC")
    suspend fun getAllForBackup(): List<RememberedLineEntity>
}

/** A remembered line plus just enough of its source piece to name it. */
data class RememberedLineWithSource(
    @androidx.room.Embedded val line: RememberedLineEntity,
    val sourceTitle: String,
    val sourceType: WritingType,
    val sourceCustomTypeName: String?,
) {
    val sourceDisplayTitle: String get() = sourceTitle.ifBlank { "Untitled" }

    val sourceTypeLabel: String
        get() = if (sourceType == WritingType.CUSTOM) {
            sourceCustomTypeName?.ifBlank { null } ?: WritingType.CUSTOM.label
        } else {
            sourceType.label
        }
}
