package me.anshulbari.inkandverse.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * An unfinished thought — a line, a metaphor, a title — deliberately
 * lighter than a writing: no title, no type, no status. Soft-deleted
 * like writings so delete can offer undo.
 */
@Entity(
    tableName = "fragments",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["createdAt"]),
        Index(value = ["deletedAt"]),
    ],
)
data class FragmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String,
    val text: String,
    /** Diacritic-folded [text] for FTS; maintained by the repository. */
    @ColumnInfo(defaultValue = "") val foldedText: String = "",
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
)

/**
 * A line saved from the writer's own work ("Lines I Want to Remember"),
 * keeping a reference back to its source piece. Removing a line never
 * touches the writing; deleting the writing removes its saved lines.
 */
@Entity(
    tableName = "remembered_lines",
    foreignKeys = [
        ForeignKey(
            entity = WritingEntity::class,
            parentColumns = ["id"],
            childColumns = ["writingId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["writingId"]),
        Index(value = ["createdAt"]),
    ],
)
data class RememberedLineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String,
    val writingId: Long,
    val lineText: String,
    val createdAt: Long,
)
