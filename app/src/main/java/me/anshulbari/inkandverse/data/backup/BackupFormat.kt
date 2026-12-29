package me.anshulbari.inkandverse.data.backup

import java.security.MessageDigest
import me.anshulbari.inkandverse.data.EditorPreferences
import me.anshulbari.inkandverse.data.LibraryViewMode
import me.anshulbari.inkandverse.data.OpenTapDefault
import me.anshulbari.inkandverse.data.ReadingPreferences
import me.anshulbari.inkandverse.data.TextAlignment
import me.anshulbari.inkandverse.data.local.LibrarySort
import me.anshulbari.inkandverse.data.local.TagNames
import me.anshulbari.inkandverse.data.local.WritingStatus
import me.anshulbari.inkandverse.data.local.WritingType

/**
 * The complete, portable copy of the library: every writing (trash
 * included), collection, tag, fragment, remembered line, and the
 * appearance/editor/reading preferences. Identity is by uuid, never by
 * local row id, so a backup restores onto any install.
 *
 * Deliberately not included: the app-lock setting (restoring a file
 * must never change how the app is protected) and recent searches.
 */
data class BackupData(
    val exportedAt: Long,
    val writings: List<BackupWriting>,
    val collections: List<BackupCollection>,
    val tags: List<BackupTag>,
    val fragments: List<BackupFragment>,
    val rememberedLines: List<BackupRememberedLine>,
    val preferences: BackupPreferences,
) {
    val writingCount: Int get() = writings.count { it.deletedAt == null }
    val trashedCount: Int get() = writings.count { it.deletedAt != null }
}

data class BackupWriting(
    val uuid: String,
    val title: String,
    val subtitle: String?,
    val description: String?,
    val body: String,
    val type: WritingType,
    val customTypeName: String?,
    val status: WritingStatus,
    val collectionUuid: String?,
    val themeId: String?,
    val isFavorite: Boolean,
    val isPinned: Boolean,
    val tagUuids: List<String>,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

data class BackupCollection(
    val uuid: String,
    val name: String,
    val description: String?,
    val sortOrder: Int,
    val createdAt: Long,
    val updatedAt: Long,
)

data class BackupTag(
    val uuid: String,
    val name: String,
    val createdAt: Long,
)

data class BackupFragment(
    val uuid: String,
    val text: String,
    val tagUuids: List<String>,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

data class BackupRememberedLine(
    val uuid: String,
    val writingUuid: String,
    val lineText: String,
    val createdAt: Long,
)

data class BackupPreferences(
    val appThemeId: String?,
    val editor: EditorPreferences,
    val reading: ReadingPreferences,
    val reduceMotion: Boolean,
    val libraryViewMode: LibraryViewMode,
    val librarySort: LibrarySort,
)

/** A backup file that must not be restored, with a writer-facing reason. */
class BackupFormatException(message: String) : Exception(message)

/**
 * Version 1 of the backup file:
 *
 *     { "format": "ink-and-verse-backup", "version": 1,
 *       "checksum": "<sha-256 of the canonical payload>",
 *       "payload": { ... } }
 *
 * Restore validates everything — format, version, checksum, unique
 * identities, and that every reference points at something in the
 * file — before a single row is touched.
 */
object BackupFormat {

    const val FORMAT = "ink-and-verse-backup"
    const val VERSION = 1

    /** Refuse absurd files before parsing them into memory. */
    const val MAX_BACKUP_BYTES = 64 * 1024 * 1024
    private const val MAX_ITEMS = 100_000

    fun encode(data: BackupData): String {
        val payload = payloadToJson(data)
        val root = JsonValue.Obj(
            linkedMapOf(
                "format" to JsonValue.Str(FORMAT),
                "version" to JsonValue.Num(VERSION.toString()),
                "checksum" to JsonValue.Str(checksum(payload)),
                "payload" to payload,
            ),
        )
        return Json.writePretty(root)
    }

    /** Parses and fully validates [text]; throws [BackupFormatException]. */
    fun decode(text: String): BackupData {
        val root = try {
            Json.parse(text)
        } catch (error: JsonParseException) {
            throw BackupFormatException(
                "This file is not a readable Ink & Verse backup " +
                    "(${error.message}).",
            )
        }
        val obj = root as? JsonValue.Obj
            ?: throw BackupFormatException(
                "This file is not an Ink & Verse backup.",
            )
        if (obj.stringOrNull("format") != FORMAT) {
            throw BackupFormatException(
                "This file is not an Ink & Verse backup.",
            )
        }
        val version = obj.longOrNull("version")
            ?: throw BackupFormatException(
                "This backup does not say which format version it is.",
            )
        if (version > VERSION) {
            throw BackupFormatException(
                "This backup was made by a newer version of " +
                    "Ink & Verse (format $version). Update the app " +
                    "before restoring it.",
            )
        }
        if (version < 1) {
            throw BackupFormatException(
                "This backup has an unknown format version ($version).",
            )
        }
        val payload = obj["payload"] as? JsonValue.Obj
            ?: throw BackupFormatException("This backup has no contents.")
        val expectedChecksum = obj.stringOrNull("checksum")
            ?: throw BackupFormatException(
                "This backup has no checksum, so its integrity " +
                    "cannot be verified.",
            )
        if (!expectedChecksum.equals(checksum(payload), ignoreCase = true)) {
            throw BackupFormatException(
                "This backup's checksum does not match its contents. " +
                    "The file is damaged or was edited, so nothing " +
                    "was restored.",
            )
        }
        return payloadFromJson(payload)
    }

    private fun checksum(payload: JsonValue.Obj): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(Json.write(payload).toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    // -- Encoding -----------------------------------------------------

    private fun payloadToJson(data: BackupData): JsonValue.Obj = obj(
        "exportedAt" to num(data.exportedAt),
        "writings" to arr(data.writings.map { writing ->
            obj(
                "uuid" to str(writing.uuid),
                "title" to str(writing.title),
                "subtitle" to strOrNull(writing.subtitle),
                "description" to strOrNull(writing.description),
                "body" to str(writing.body),
                "type" to str(writing.type.name),
                "customTypeName" to strOrNull(writing.customTypeName),
                "status" to str(writing.status.name),
                "collectionUuid" to strOrNull(writing.collectionUuid),
                "themeId" to strOrNull(writing.themeId),
                "isFavorite" to bool(writing.isFavorite),
                "isPinned" to bool(writing.isPinned),
                "tagUuids" to arr(writing.tagUuids.map { str(it) }),
                "createdAt" to num(writing.createdAt),
                "updatedAt" to num(writing.updatedAt),
                "deletedAt" to numOrNull(writing.deletedAt),
            )
        }),
        "collections" to arr(data.collections.map { collection ->
            obj(
                "uuid" to str(collection.uuid),
                "name" to str(collection.name),
                "description" to strOrNull(collection.description),
                "sortOrder" to num(collection.sortOrder.toLong()),
                "createdAt" to num(collection.createdAt),
                "updatedAt" to num(collection.updatedAt),
            )
        }),
        "tags" to arr(data.tags.map { tag ->
            obj(
                "uuid" to str(tag.uuid),
                "name" to str(tag.name),
                "createdAt" to num(tag.createdAt),
            )
        }),
        "fragments" to arr(data.fragments.map { fragment ->
            obj(
                "uuid" to str(fragment.uuid),
                "text" to str(fragment.text),
                "tagUuids" to arr(fragment.tagUuids.map { str(it) }),
                "createdAt" to num(fragment.createdAt),
                "updatedAt" to num(fragment.updatedAt),
                "deletedAt" to numOrNull(fragment.deletedAt),
            )
        }),
        "rememberedLines" to arr(data.rememberedLines.map { line ->
            obj(
                "uuid" to str(line.uuid),
                "writingUuid" to str(line.writingUuid),
                "lineText" to str(line.lineText),
                "createdAt" to num(line.createdAt),
            )
        }),
        "preferences" to preferencesToJson(data.preferences),
    )

    private fun preferencesToJson(prefs: BackupPreferences): JsonValue.Obj = obj(
        "appThemeId" to strOrNull(prefs.appThemeId),
        "reduceMotion" to bool(prefs.reduceMotion),
        "libraryViewMode" to str(prefs.libraryViewMode.name),
        "librarySort" to str(prefs.librarySort.name),
        "editor" to obj(
            "defaultType" to str(prefs.editor.defaultType.name),
            "fontSizeSp" to num(prefs.editor.fontSizeSp),
            "lineSpacing" to num(prefs.editor.lineSpacing),
            "alignment" to str(prefs.editor.alignment.name),
            "showWordCount" to bool(prefs.editor.showWordCount),
            "openTapDefault" to str(prefs.editor.openTapDefault.name),
        ),
        "reading" to obj(
            "fontSizeSp" to num(prefs.reading.fontSizeSp),
            "lineSpacing" to num(prefs.reading.lineSpacing),
            "paragraphSpacing" to num(prefs.reading.paragraphSpacing),
            "alignment" to str(prefs.reading.alignment.name),
        ),
    )

    // -- Decoding and validation ---------------------------------------

    private fun payloadFromJson(payload: JsonValue.Obj): BackupData {
        val exportedAt = payload.requiredLong("exportedAt", "backup")
        if (exportedAt < 0) invalid("The backup's export time is invalid.")

        val collections = payload.requiredArray("collections").map { item ->
            val entry = item.asObject("collection")
            BackupCollection(
                uuid = entry.requiredUuid("collection"),
                name = entry.requiredString("name", "collection"),
                description = entry.optionalString("description", "collection"),
                sortOrder = entry.requiredLong("sortOrder", "collection")
                    .toIntChecked("collection sort order"),
                createdAt = entry.requiredTimestamp("createdAt", "collection"),
                updatedAt = entry.requiredTimestamp("updatedAt", "collection"),
            )
        }
        val tags = payload.requiredArray("tags").map { item ->
            val entry = item.asObject("tag")
            BackupTag(
                uuid = entry.requiredUuid("tag"),
                name = entry.requiredString("name", "tag"),
                createdAt = entry.requiredTimestamp("createdAt", "tag"),
            )
        }
        val writings = payload.requiredArray("writings").map { item ->
            val entry = item.asObject("writing")
            BackupWriting(
                uuid = entry.requiredUuid("writing"),
                title = entry.requiredString("title", "writing"),
                subtitle = entry.optionalString("subtitle", "writing"),
                description = entry.optionalString("description", "writing"),
                body = entry.requiredString("body", "writing"),
                type = entry.requiredEnum<WritingType>("type", "writing"),
                customTypeName =
                    entry.optionalString("customTypeName", "writing"),
                status = entry.requiredEnum<WritingStatus>("status", "writing"),
                collectionUuid =
                    entry.optionalString("collectionUuid", "writing"),
                themeId = entry.optionalString("themeId", "writing"),
                isFavorite = entry.requiredBool("isFavorite", "writing"),
                isPinned = entry.requiredBool("isPinned", "writing"),
                tagUuids = entry.requiredStringList("tagUuids", "writing"),
                createdAt = entry.requiredTimestamp("createdAt", "writing"),
                updatedAt = entry.requiredTimestamp("updatedAt", "writing"),
                deletedAt = entry.optionalTimestamp("deletedAt", "writing"),
            )
        }
        val fragments = payload.requiredArray("fragments").map { item ->
            val entry = item.asObject("fragment")
            BackupFragment(
                uuid = entry.requiredUuid("fragment"),
                text = entry.requiredString("text", "fragment"),
                tagUuids = entry.requiredStringList("tagUuids", "fragment"),
                createdAt = entry.requiredTimestamp("createdAt", "fragment"),
                updatedAt = entry.requiredTimestamp("updatedAt", "fragment"),
                deletedAt = entry.optionalTimestamp("deletedAt", "fragment"),
            )
        }
        val rememberedLines =
            payload.requiredArray("rememberedLines").map { item ->
                val entry = item.asObject("remembered line")
                BackupRememberedLine(
                    uuid = entry.requiredUuid("remembered line"),
                    writingUuid = entry.requiredString(
                        "writingUuid", "remembered line",
                    ),
                    lineText = entry.requiredString(
                        "lineText", "remembered line",
                    ),
                    createdAt = entry.requiredTimestamp(
                        "createdAt", "remembered line",
                    ),
                )
            }
        val preferences = preferencesFromJson(
            payload["preferences"] as? JsonValue.Obj
                ?: invalid("The backup is missing its preferences."),
        )

        validate(
            collections, tags, writings, fragments, rememberedLines,
        )
        return BackupData(
            exportedAt = exportedAt,
            writings = writings,
            collections = collections,
            tags = tags,
            fragments = fragments,
            rememberedLines = rememberedLines,
            preferences = preferences,
        )
    }

    private fun validate(
        collections: List<BackupCollection>,
        tags: List<BackupTag>,
        writings: List<BackupWriting>,
        fragments: List<BackupFragment>,
        rememberedLines: List<BackupRememberedLine>,
    ) {
        val total = collections.size + tags.size + writings.size +
            fragments.size + rememberedLines.size
        if (total > MAX_ITEMS) {
            invalid("This backup holds more items than the app can restore.")
        }
        requireUnique(collections.map { it.uuid }, "collection")
        requireUnique(tags.map { it.uuid }, "tag")
        requireUnique(writings.map { it.uuid }, "writing")
        requireUnique(fragments.map { it.uuid }, "fragment")
        requireUnique(rememberedLines.map { it.uuid }, "remembered line")

        val collectionNames = collections.map { it.name }
        if (collectionNames.any { it.isBlank() }) {
            invalid("A collection in this backup has no name.")
        }
        if (collectionNames.distinct().size != collectionNames.size) {
            invalid("Two collections in this backup share a name.")
        }
        if (tags.any { !TagNames.isUsable(it.name) }) {
            invalid("A tag in this backup has no usable name.")
        }
        val normalizedTags = tags.map { TagNames.normalize(it.name) }
        if (normalizedTags.distinct().size != normalizedTags.size) {
            invalid("Two tags in this backup are the same tag.")
        }

        val collectionUuids = collections.map { it.uuid }.toSet()
        val tagUuids = tags.map { it.uuid }.toSet()
        val writingUuids = writings.map { it.uuid }.toSet()
        for (writing in writings) {
            if (writing.collectionUuid != null &&
                writing.collectionUuid !in collectionUuids
            ) {
                invalid(
                    "A writing in this backup belongs to a collection " +
                        "that is not in the backup.",
                )
            }
            if (writing.tagUuids.any { it !in tagUuids }) {
                invalid(
                    "A writing in this backup carries a tag that is " +
                        "not in the backup.",
                )
            }
            if (writing.tagUuids.distinct().size != writing.tagUuids.size) {
                invalid("A writing in this backup lists a tag twice.")
            }
        }
        for (fragment in fragments) {
            if (fragment.tagUuids.any { it !in tagUuids }) {
                invalid(
                    "A fragment in this backup carries a tag that is " +
                        "not in the backup.",
                )
            }
            if (fragment.tagUuids.distinct().size != fragment.tagUuids.size) {
                invalid("A fragment in this backup lists a tag twice.")
            }
        }
        for (line in rememberedLines) {
            if (line.writingUuid !in writingUuids) {
                invalid(
                    "A remembered line in this backup points at a " +
                        "writing that is not in the backup.",
                )
            }
            if (line.lineText.isBlank()) {
                invalid("A remembered line in this backup is empty.")
            }
        }
    }

    private fun preferencesFromJson(prefs: JsonValue.Obj): BackupPreferences {
        val editor = prefs["editor"] as? JsonValue.Obj
            ?: invalid("The backup is missing its editor preferences.")
        val reading = prefs["reading"] as? JsonValue.Obj
            ?: invalid("The backup is missing its reading preferences.")
        return BackupPreferences(
            // An unknown theme id is kept as-is; theme resolution
            // falls back to the default rather than failing restore.
            appThemeId = prefs.optionalString("appThemeId", "preferences"),
            reduceMotion = prefs.requiredBool("reduceMotion", "preferences"),
            libraryViewMode = prefs.requiredEnum<LibraryViewMode>(
                "libraryViewMode", "preferences",
            ),
            librarySort = prefs.requiredEnum<LibrarySort>(
                "librarySort", "preferences",
            ),
            editor = EditorPreferences(
                defaultType = editor.requiredEnum<WritingType>(
                    "defaultType", "editor preferences",
                ),
                fontSizeSp = editor.requiredFloat(
                    "fontSizeSp", "editor preferences",
                ),
                lineSpacing = editor.requiredFloat(
                    "lineSpacing", "editor preferences",
                ),
                alignment = editor.requiredEnum<TextAlignment>(
                    "alignment", "editor preferences",
                ),
                showWordCount = editor.requiredBool(
                    "showWordCount", "editor preferences",
                ),
                openTapDefault = editor.requiredEnum<OpenTapDefault>(
                    "openTapDefault", "editor preferences",
                ),
            ),
            reading = ReadingPreferences(
                fontSizeSp = reading.requiredFloat(
                    "fontSizeSp", "reading preferences",
                ),
                lineSpacing = reading.requiredFloat(
                    "lineSpacing", "reading preferences",
                ),
                paragraphSpacing = reading.requiredFloat(
                    "paragraphSpacing", "reading preferences",
                ),
                alignment = reading.requiredEnum<TextAlignment>(
                    "alignment", "reading preferences",
                ),
            ),
        )
    }

    // -- Small builders and readers ------------------------------------

    private fun obj(
        vararg entries: Pair<String, JsonValue>,
    ): JsonValue.Obj = JsonValue.Obj(linkedMapOf(*entries))

    private fun arr(items: List<JsonValue>): JsonValue.Arr =
        JsonValue.Arr(items)

    private fun str(value: String): JsonValue = JsonValue.Str(value)

    private fun strOrNull(value: String?): JsonValue =
        value?.let { JsonValue.Str(it) } ?: JsonValue.Null

    private fun num(value: Long): JsonValue = JsonValue.Num(value.toString())

    private fun num(value: Float): JsonValue {
        require(value.isFinite()) { "Cannot back up a non-finite number." }
        return JsonValue.Num(value.toString())
    }

    private fun numOrNull(value: Long?): JsonValue =
        value?.let { JsonValue.Num(it.toString()) } ?: JsonValue.Null

    private fun bool(value: Boolean): JsonValue = JsonValue.Bool(value)

    private fun invalid(reason: String): Nothing =
        throw BackupFormatException(reason)

    private fun requireUnique(uuids: List<String>, what: String) {
        if (uuids.distinct().size != uuids.size) {
            invalid("Two ${what}s in this backup share an identity.")
        }
    }

    private fun JsonValue.asObject(what: String): JsonValue.Obj =
        this as? JsonValue.Obj
            ?: invalid("A $what in this backup is malformed.")

    private fun JsonValue.Obj.stringOrNull(key: String): String? =
        (this[key] as? JsonValue.Str)?.value

    private fun JsonValue.Obj.longOrNull(key: String): Long? =
        (this[key] as? JsonValue.Num)?.toLongOrNull()

    private fun JsonValue.Obj.requiredArray(key: String): List<JsonValue> =
        (this[key] as? JsonValue.Arr)?.items
            ?: invalid("The backup is missing its $key list.")

    private fun JsonValue.Obj.requiredString(
        key: String,
        what: String,
    ): String = stringOrNull(key)
        ?: invalid("A $what in this backup is missing its $key.")

    private fun JsonValue.Obj.optionalString(
        key: String,
        what: String,
    ): String? = when (val value = this[key]) {
        null, JsonValue.Null -> null
        is JsonValue.Str -> value.value
        else -> invalid("A $what in this backup has an invalid $key.")
    }

    private fun JsonValue.Obj.requiredUuid(what: String): String {
        val uuid = requiredString("uuid", what)
        if (uuid.isBlank()) invalid("A $what in this backup has no identity.")
        return uuid
    }

    private fun JsonValue.Obj.requiredLong(key: String, what: String): Long =
        longOrNull(key)
            ?: invalid("A $what in this backup is missing its $key.")

    private fun JsonValue.Obj.requiredTimestamp(
        key: String,
        what: String,
    ): Long {
        val value = requiredLong(key, what)
        if (value < 0) invalid("A $what in this backup has an invalid $key.")
        return value
    }

    private fun JsonValue.Obj.optionalTimestamp(
        key: String,
        what: String,
    ): Long? = when (val value = this[key]) {
        null, JsonValue.Null -> null
        is JsonValue.Num -> value.toLongOrNull()?.takeIf { it >= 0 }
            ?: invalid("A $what in this backup has an invalid $key.")
        else -> invalid("A $what in this backup has an invalid $key.")
    }

    private fun JsonValue.Obj.requiredBool(key: String, what: String): Boolean =
        (this[key] as? JsonValue.Bool)?.value
            ?: invalid("A $what in this backup is missing its $key.")

    private fun JsonValue.Obj.requiredFloat(key: String, what: String): Float {
        val value = (this[key] as? JsonValue.Num)?.toDoubleOrNull()
            ?: invalid("The $what in this backup are missing $key.")
        if (!value.isFinite()) {
            invalid("The $what in this backup have an invalid $key.")
        }
        return value.toFloat()
    }

    private fun JsonValue.Obj.requiredStringList(
        key: String,
        what: String,
    ): List<String> {
        val items = (this[key] as? JsonValue.Arr)?.items
            ?: invalid("A $what in this backup is missing its $key.")
        return items.map { item ->
            (item as? JsonValue.Str)?.value
                ?: invalid("A $what in this backup has an invalid $key entry.")
        }
    }

    private inline fun <reified T : Enum<T>> JsonValue.Obj.requiredEnum(
        key: String,
        what: String,
    ): T {
        val raw = requiredString(key, what)
        return enumValues<T>().firstOrNull { it.name == raw }
            ?: invalid("A $what in this backup has an unknown $key \"$raw\".")
    }

    private fun Long.toIntChecked(what: String): Int =
        if (this in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()) {
            toInt()
        } else {
            invalid("A $what in this backup is out of range.")
        }
}
