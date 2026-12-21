package me.anshulbari.inkandverse.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A free-form tag, independent of type, collection, and theme.
 * [normalizedName] (trimmed, lowercased, single-spaced) is the identity,
 * so "Love", " love " and "LOVE" are one tag; [name] keeps the casing
 * the writer first used.
 */
@Entity(
    tableName = "tags",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["normalizedName"], unique = true),
    ],
)
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String,
    val name: String,
    val normalizedName: String,
    val createdAt: Long,
)

@Entity(
    tableName = "writing_tags",
    primaryKeys = ["writingId", "tagId"],
    foreignKeys = [
        ForeignKey(
            entity = WritingEntity::class,
            parentColumns = ["id"],
            childColumns = ["writingId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = TagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tagId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["tagId"])],
)
data class WritingTagCrossRef(
    val writingId: Long,
    val tagId: Long,
)

@Entity(
    tableName = "fragment_tags",
    primaryKeys = ["fragmentId", "tagId"],
    foreignKeys = [
        ForeignKey(
            entity = FragmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["fragmentId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = TagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tagId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["tagId"])],
)
data class FragmentTagCrossRef(
    val fragmentId: Long,
    val tagId: Long,
)

/** Tag identity rules, shared by writings, fragments, and search. */
object TagNames {
    fun normalize(raw: String): String =
        raw.trim().replace(Regex("\\s+"), " ").lowercase()

    /** The display form stored on first use. */
    fun display(raw: String): String =
        raw.trim().replace(Regex("\\s+"), " ")

    fun isUsable(raw: String): Boolean = normalize(raw).isNotEmpty()
}
