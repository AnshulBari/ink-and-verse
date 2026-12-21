package me.anshulbari.inkandverse.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter

/**
 * The five independent taxonomy axes from the UI/UX spec — type,
 * collection, tags, status, favorite/pinned — are never conflated.
 * "Drafts" is a status filter, not a shelf.
 */
enum class WritingType(val label: String) {
    POEM("Poem"),
    SHORT_STORY("Short Story"),
    LONG_STORY("Long Story"),
    REFLECTION("Reflection"),
    ESSAY("Essay"),
    LETTER("Letter"),
    CUSTOM("Custom"),
}

enum class WritingStatus(val label: String) {
    DRAFT("Draft"),
    COMPLETED("Completed"),
}

/**
 * One piece of writing. The body is plain text stored verbatim: line
 * breaks and blank lines are never trimmed, merged, or reformatted.
 *
 * [id] is the local row id (also the FTS rowid); [uuid] is the stable
 * identity used by backup/restore. [themeId] null means "follow the app
 * theme" — an explicit choice in the picker, stored as absence.
 * [deletedAt] non-null means the piece is in the trash (soft delete).
 */
@Entity(
    tableName = "writings",
    foreignKeys = [
        ForeignKey(
            entity = CollectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["collectionId"],
            // Deleting a shelf un-shelves its writings; it never
            // deletes them.
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["collectionId"]),
        Index(value = ["type"]),
        Index(value = ["status"]),
        Index(value = ["themeId"]),
        Index(value = ["isFavorite"]),
        Index(value = ["createdAt"]),
        Index(value = ["updatedAt"]),
        Index(value = ["deletedAt"]),
    ],
)
data class WritingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String,
    val title: String = "",
    val subtitle: String? = null,
    val description: String? = null,
    @ColumnInfo(defaultValue = "") val body: String = "",
    val type: WritingType = WritingType.POEM,
    /** Display name when [type] is [WritingType.CUSTOM]. */
    val customTypeName: String? = null,
    val status: WritingStatus = WritingStatus.DRAFT,
    val collectionId: Long? = null,
    val themeId: String? = null,
    val isFavorite: Boolean = false,
    val isPinned: Boolean = false,
    /** Maintained by the repository on every content change. */
    val wordCount: Int = 0,
    val characterCount: Int = 0,
    /**
     * Diacritic-folded title/subtitle/description/body for FTS;
     * maintained by the repository, never shown.
     */
    @ColumnInfo(defaultValue = "") val foldedSearchText: String = "",
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
) {
    /** What lists show when the writer left the title empty. */
    val displayTitle: String get() = title.ifBlank { "Untitled" }

    val typeLabel: String
        get() = if (type == WritingType.CUSTOM) {
            customTypeName?.ifBlank { null } ?: WritingType.CUSTOM.label
        } else {
            type.label
        }
}

/**
 * A shelf: at most one per writing, nullable. Seeded defaults
 * ("Poetry", "Stories", "Reflections") are ordinary rows the writer
 * can rename or delete like any other.
 */
@Entity(
    tableName = "collections",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["name"], unique = true),
    ],
)
data class CollectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String,
    val name: String,
    val description: String? = null,
    /** Manual shelf order on Home/Library; lower first. */
    val sortOrder: Int = 0,
    val createdAt: Long,
    val updatedAt: Long,
)

class WritingConverters {
    @TypeConverter
    fun typeToString(type: WritingType): String = type.name

    @TypeConverter
    fun stringToType(value: String): WritingType =
        WritingType.entries.firstOrNull { it.name == value } ?: WritingType.CUSTOM

    @TypeConverter
    fun statusToString(status: WritingStatus): String = status.name

    @TypeConverter
    fun stringToStatus(value: String): WritingStatus =
        WritingStatus.entries.firstOrNull { it.name == value } ?: WritingStatus.DRAFT
}
