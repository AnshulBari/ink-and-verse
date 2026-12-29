package me.anshulbari.inkandverse.data.backup

import androidx.room.Transactor
import androidx.room.useWriterConnection
import kotlinx.coroutines.flow.first
import me.anshulbari.inkandverse.data.AppPreferences
import me.anshulbari.inkandverse.data.TextCounts
import me.anshulbari.inkandverse.data.TextFolding
import me.anshulbari.inkandverse.data.ThemePreferences
import me.anshulbari.inkandverse.data.local.CollectionEntity
import me.anshulbari.inkandverse.data.local.FragmentEntity
import me.anshulbari.inkandverse.data.local.FragmentTagCrossRef
import me.anshulbari.inkandverse.data.local.InkVerseDatabase
import me.anshulbari.inkandverse.data.local.RememberedLineEntity
import me.anshulbari.inkandverse.data.local.TagEntity
import me.anshulbari.inkandverse.data.local.TagNames
import me.anshulbari.inkandverse.data.local.WritingEntity
import me.anshulbari.inkandverse.data.local.WritingTagCrossRef
import me.anshulbari.inkandverse.ui.theme.LiteraryThemes

/** How a validated backup meets the library already on the device. */
enum class RestoreMode {
    /**
     * Keep everything here; add what is missing and take the newer
     * copy (by updated-at) of anything present in both. Tags union.
     * Current settings are left alone.
     */
    MERGE,

    /**
     * The backup becomes the library: current writings, collections,
     * tags, fragments, and remembered lines are removed first, and
     * the backup's preferences are applied. The app-lock setting is
     * never part of a backup and is not touched either way.
     */
    REPLACE,
}

/** What a restore actually did, for the confirmation message. */
data class RestoreSummary(
    val writingsAdded: Int = 0,
    val writingsUpdated: Int = 0,
    val writingsKept: Int = 0,
    val fragmentsAdded: Int = 0,
    val fragmentsUpdated: Int = 0,
    val collectionsAdded: Int = 0,
    val rememberedLinesAdded: Int = 0,
    val preferencesApplied: Boolean = false,
) {
    fun describe(mode: RestoreMode): String {
        val parts = mutableListOf<String>()
        if (writingsAdded > 0) parts += "$writingsAdded writings added"
        if (writingsUpdated > 0) parts += "$writingsUpdated updated"
        if (writingsKept > 0) parts += "$writingsKept kept as-is"
        if (fragmentsAdded > 0) parts += "$fragmentsAdded fragments added"
        if (fragmentsUpdated > 0) {
            parts += "$fragmentsUpdated fragments updated"
        }
        if (collectionsAdded > 0) {
            parts += "$collectionsAdded collections added"
        }
        if (rememberedLinesAdded > 0) {
            parts += "$rememberedLinesAdded remembered lines added"
        }
        if (preferencesApplied) parts += "settings restored"
        val headline = when (mode) {
            RestoreMode.MERGE -> "Backup merged."
            RestoreMode.REPLACE -> "Library replaced from backup."
        }
        return if (parts.isEmpty()) {
            "$headline Nothing needed to change."
        } else {
            "$headline " + parts.joinToString(", ") + "."
        }
    }
}

/**
 * Creates backups from the live database and restores validated ones
 * back into it. Restore runs as one database transaction: either the
 * whole backup lands or none of it does. Counts and folded search text
 * are always recomputed here, never trusted from the file.
 */
class BackupRepository(
    private val database: InkVerseDatabase,
    private val appPreferences: AppPreferences,
    private val themePreferences: ThemePreferences,
    private val clock: () -> Long = System::currentTimeMillis,
) {

    suspend fun createBackup(): BackupData {
        val writings = database.writingDao().getAllForBackup()
        val collections = database.collectionDao().getAllForBackup()
        val tags = database.tagDao().getAllForBackup()
        val fragments = database.fragmentDao().getAllForBackup()
        val lines = database.rememberedLineDao().getAllForBackup()
        val collectionUuidById = collections.associate { it.id to it.uuid }
        val tagUuidById = tags.associate { it.id to it.uuid }
        val writingUuidById = writings.associate { it.id to it.uuid }
        val writingTags = database.tagDao().getWritingTagsForBackup()
            .groupBy({ it.writingId }, { it.tagId })
        val fragmentTags = database.tagDao().getFragmentTagsForBackup()
            .groupBy({ it.fragmentId }, { it.tagId })

        return BackupData(
            exportedAt = clock(),
            writings = writings.map { writing ->
                BackupWriting(
                    uuid = writing.uuid,
                    title = writing.title,
                    subtitle = writing.subtitle,
                    description = writing.description,
                    body = writing.body,
                    type = writing.type,
                    customTypeName = writing.customTypeName,
                    status = writing.status,
                    collectionUuid = writing.collectionId
                        ?.let { collectionUuidById[it] },
                    themeId = writing.themeId,
                    isFavorite = writing.isFavorite,
                    isPinned = writing.isPinned,
                    tagUuids = writingTags[writing.id].orEmpty()
                        .mapNotNull { tagUuidById[it] }
                        .sorted(),
                    createdAt = writing.createdAt,
                    updatedAt = writing.updatedAt,
                    deletedAt = writing.deletedAt,
                )
            },
            collections = collections.map { collection ->
                BackupCollection(
                    uuid = collection.uuid,
                    name = collection.name,
                    description = collection.description,
                    sortOrder = collection.sortOrder,
                    createdAt = collection.createdAt,
                    updatedAt = collection.updatedAt,
                )
            },
            tags = tags.map { tag ->
                BackupTag(
                    uuid = tag.uuid,
                    name = tag.name,
                    createdAt = tag.createdAt,
                )
            },
            fragments = fragments.map { fragment ->
                BackupFragment(
                    uuid = fragment.uuid,
                    text = fragment.text,
                    tagUuids = fragmentTags[fragment.id].orEmpty()
                        .mapNotNull { tagUuidById[it] }
                        .sorted(),
                    createdAt = fragment.createdAt,
                    updatedAt = fragment.updatedAt,
                    deletedAt = fragment.deletedAt,
                )
            },
            rememberedLines = lines.mapNotNull { line ->
                writingUuidById[line.writingId]?.let { writingUuid ->
                    BackupRememberedLine(
                        uuid = line.uuid,
                        writingUuid = writingUuid,
                        lineText = line.lineText,
                        createdAt = line.createdAt,
                    )
                }
            },
            preferences = BackupPreferences(
                appThemeId = themePreferences.appTheme.first().id,
                editor = appPreferences.editor.first(),
                reading = appPreferences.reading.first(),
                reduceMotion = appPreferences.reduceMotion.first(),
                libraryViewMode = appPreferences.libraryViewMode.first(),
                librarySort = appPreferences.librarySort.first(),
            ),
        )
    }

    suspend fun restore(
        backup: BackupData,
        mode: RestoreMode,
    ): RestoreSummary {
        val summary = database.useWriterConnection { transactor ->
            transactor.withTransaction(
                Transactor.SQLiteTransactionType.IMMEDIATE,
            ) {
                when (mode) {
                    RestoreMode.MERGE -> merge(backup)
                    RestoreMode.REPLACE -> replace(backup)
                }
            }
        }
        // Preferences live outside the database transaction; they are
        // applied only after the library itself has landed, and only
        // on replace — a merge must not silently change settings.
        if (mode == RestoreMode.REPLACE) {
            applyPreferences(backup.preferences)
            return summary.copy(preferencesApplied = true)
        }
        return summary
    }

    private suspend fun applyPreferences(prefs: BackupPreferences) {
        themePreferences.setAppTheme(LiteraryThemes.byId(prefs.appThemeId))
        appPreferences.setEditorDefaultType(prefs.editor.defaultType)
        appPreferences.setEditorFontSize(prefs.editor.fontSizeSp)
        appPreferences.setEditorLineSpacing(prefs.editor.lineSpacing)
        appPreferences.setEditorAlignment(prefs.editor.alignment)
        appPreferences.setShowWordCount(prefs.editor.showWordCount)
        appPreferences.setOpenTapDefault(prefs.editor.openTapDefault)
        appPreferences.setReadingFontSize(prefs.reading.fontSizeSp)
        appPreferences.setReadingLineSpacing(prefs.reading.lineSpacing)
        appPreferences.setReadingParagraphSpacing(
            prefs.reading.paragraphSpacing,
        )
        appPreferences.setReadingAlignment(prefs.reading.alignment)
        appPreferences.setReduceMotion(prefs.reduceMotion)
        appPreferences.setLibraryViewMode(prefs.libraryViewMode)
        appPreferences.setLibrarySort(prefs.librarySort)
    }

    // -- Merge ---------------------------------------------------------

    private suspend fun merge(backup: BackupData): RestoreSummary {
        var summary = RestoreSummary()

        // Collections: match by uuid, then by name (names are unique),
        // so a shelf created independently on both sides stays one.
        val existingCollections =
            database.collectionDao().getAllForBackup().toMutableList()
        val collectionIdByBackupUuid = mutableMapOf<String, Long>()
        for (collection in backup.collections) {
            val byUuid = existingCollections.firstOrNull {
                it.uuid == collection.uuid
            }
            val match = byUuid ?: existingCollections.firstOrNull {
                it.name == collection.name
            }
            if (match == null) {
                val id = database.collectionDao().insert(
                    collection.toEntity(),
                )
                existingCollections += collection.toEntity().copy(id = id)
                collectionIdByBackupUuid[collection.uuid] = id
                summary = summary.copy(
                    collectionsAdded = summary.collectionsAdded + 1,
                )
            } else {
                collectionIdByBackupUuid[collection.uuid] = match.id
                if (byUuid != null &&
                    collection.updatedAt > match.updatedAt &&
                    existingCollections.none {
                        it.id != match.id && it.name == collection.name
                    }
                ) {
                    val updated = match.copy(
                        name = collection.name,
                        description = collection.description,
                        sortOrder = collection.sortOrder,
                        updatedAt = collection.updatedAt,
                    )
                    database.collectionDao().update(updated)
                    existingCollections.replace(match, updated)
                }
            }
        }

        val tagIdByBackupUuid = mergeTags(backup.tags)

        val existingWritings =
            database.writingDao().getAllForBackup().associateBy { it.uuid }
        val writingIdByBackupUuid = mutableMapOf<String, Long>()
        for (writing in backup.writings) {
            val existing = existingWritings[writing.uuid]
            val entity = writing.toEntity(
                collectionId = writing.collectionUuid
                    ?.let { collectionIdByBackupUuid[it] },
            )
            when {
                existing == null -> {
                    val id = database.writingDao().insert(entity)
                    writingIdByBackupUuid[writing.uuid] = id
                    addWritingTags(id, writing.tagUuids, tagIdByBackupUuid)
                    summary = summary.copy(
                        writingsAdded = summary.writingsAdded + 1,
                    )
                }
                writing.updatedAt > existing.updatedAt -> {
                    database.writingDao()
                        .update(entity.copy(id = existing.id))
                    writingIdByBackupUuid[writing.uuid] = existing.id
                    addWritingTags(
                        existing.id, writing.tagUuids, tagIdByBackupUuid,
                    )
                    summary = summary.copy(
                        writingsUpdated = summary.writingsUpdated + 1,
                    )
                }
                else -> {
                    writingIdByBackupUuid[writing.uuid] = existing.id
                    summary = summary.copy(
                        writingsKept = summary.writingsKept + 1,
                    )
                }
            }
        }

        val existingFragments =
            database.fragmentDao().getAllForBackup().associateBy { it.uuid }
        for (fragment in backup.fragments) {
            val existing = existingFragments[fragment.uuid]
            val entity = fragment.toEntity()
            when {
                existing == null -> {
                    val id = database.fragmentDao().insert(entity)
                    addFragmentTags(id, fragment.tagUuids, tagIdByBackupUuid)
                    summary = summary.copy(
                        fragmentsAdded = summary.fragmentsAdded + 1,
                    )
                }
                fragment.updatedAt > existing.updatedAt -> {
                    database.fragmentDao()
                        .update(entity.copy(id = existing.id))
                    addFragmentTags(
                        existing.id, fragment.tagUuids, tagIdByBackupUuid,
                    )
                    summary = summary.copy(
                        fragmentsUpdated = summary.fragmentsUpdated + 1,
                    )
                }
            }
        }

        summary = summary.copy(
            rememberedLinesAdded = mergeRememberedLines(
                backup.rememberedLines, writingIdByBackupUuid,
            ),
        )
        return summary
    }

    /** Tags are one by normalized name, whichever side created them. */
    private suspend fun mergeTags(
        backupTags: List<BackupTag>,
    ): Map<String, Long> {
        val existing = database.tagDao().getAllForBackup().toMutableList()
        val idByBackupUuid = mutableMapOf<String, Long>()
        for (tag in backupTags) {
            val normalized = TagNames.normalize(tag.name)
            val match = existing.firstOrNull {
                it.normalizedName == normalized
            } ?: existing.firstOrNull { it.uuid == tag.uuid }
            if (match != null) {
                idByBackupUuid[tag.uuid] = match.id
            } else {
                val entity = TagEntity(
                    uuid = tag.uuid,
                    name = TagNames.display(tag.name),
                    normalizedName = normalized,
                    createdAt = tag.createdAt,
                )
                val id = database.tagDao().insert(entity)
                val stored = if (id > 0) {
                    entity.copy(id = id)
                } else {
                    database.tagDao().getByNormalizedName(normalized)
                        ?: error("Tag vanished during restore.")
                }
                existing += stored
                idByBackupUuid[tag.uuid] = stored.id
            }
        }
        return idByBackupUuid
    }

    private suspend fun mergeRememberedLines(
        lines: List<BackupRememberedLine>,
        writingIdByBackupUuid: Map<String, Long>,
    ): Int {
        val existing = database.rememberedLineDao().getAllForBackup()
        val existingUuids = existing.map { it.uuid }.toSet()
        val existingPairs = existing
            .map { it.writingId to it.lineText }.toSet()
        var added = 0
        for (line in lines) {
            val writingId = writingIdByBackupUuid[line.writingUuid]
                ?: continue
            if (line.uuid in existingUuids) continue
            if ((writingId to line.lineText) in existingPairs) continue
            database.rememberedLineDao().insert(
                RememberedLineEntity(
                    uuid = line.uuid,
                    writingId = writingId,
                    lineText = line.lineText,
                    createdAt = line.createdAt,
                ),
            )
            added++
        }
        return added
    }

    // -- Replace --------------------------------------------------------

    private suspend fun replace(backup: BackupData): RestoreSummary {
        // Children before parents, inside the one transaction.
        database.rememberedLineDao().deleteAll()
        database.tagDao().deleteAllWritingTags()
        database.tagDao().deleteAllFragmentTags()
        database.writingDao().deleteAll()
        database.fragmentDao().deleteAll()
        database.tagDao().deleteAll()
        database.collectionDao().deleteAll()

        val collectionIdByUuid = backup.collections.associate { collection ->
            collection.uuid to database.collectionDao()
                .insert(collection.toEntity())
        }
        val tagIdByUuid = backup.tags.associate { tag ->
            tag.uuid to database.tagDao().insert(
                TagEntity(
                    uuid = tag.uuid,
                    name = TagNames.display(tag.name),
                    normalizedName = TagNames.normalize(tag.name),
                    createdAt = tag.createdAt,
                ),
            )
        }
        val writingIdByUuid = mutableMapOf<String, Long>()
        for (writing in backup.writings) {
            val id = database.writingDao().insert(
                writing.toEntity(
                    collectionId = writing.collectionUuid
                        ?.let { collectionIdByUuid[it] },
                ),
            )
            writingIdByUuid[writing.uuid] = id
            addWritingTags(id, writing.tagUuids, tagIdByUuid)
        }
        var fragmentsAdded = 0
        for (fragment in backup.fragments) {
            val id = database.fragmentDao().insert(fragment.toEntity())
            addFragmentTags(id, fragment.tagUuids, tagIdByUuid)
            fragmentsAdded++
        }
        var linesAdded = 0
        for (line in backup.rememberedLines) {
            val writingId = writingIdByUuid[line.writingUuid] ?: continue
            database.rememberedLineDao().insert(
                RememberedLineEntity(
                    uuid = line.uuid,
                    writingId = writingId,
                    lineText = line.lineText,
                    createdAt = line.createdAt,
                ),
            )
            linesAdded++
        }
        return RestoreSummary(
            writingsAdded = backup.writings.size,
            fragmentsAdded = fragmentsAdded,
            collectionsAdded = backup.collections.size,
            rememberedLinesAdded = linesAdded,
        )
    }

    // -- Shared ---------------------------------------------------------

    private suspend fun addWritingTags(
        writingId: Long,
        tagUuids: List<String>,
        tagIdByUuid: Map<String, Long>,
    ) {
        tagUuids.mapNotNull { tagIdByUuid[it] }.distinct().forEach { tagId ->
            database.tagDao()
                .addToWriting(WritingTagCrossRef(writingId, tagId))
        }
    }

    private suspend fun addFragmentTags(
        fragmentId: Long,
        tagUuids: List<String>,
        tagIdByUuid: Map<String, Long>,
    ) {
        tagUuids.mapNotNull { tagIdByUuid[it] }.distinct().forEach { tagId ->
            database.tagDao()
                .addToFragment(FragmentTagCrossRef(fragmentId, tagId))
        }
    }

    private fun BackupCollection.toEntity() = CollectionEntity(
        uuid = uuid,
        name = name,
        description = description,
        sortOrder = sortOrder,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    private fun BackupWriting.toEntity(collectionId: Long?) = WritingEntity(
        uuid = uuid,
        title = title,
        subtitle = subtitle,
        description = description,
        body = body,
        type = type,
        customTypeName = customTypeName,
        status = status,
        collectionId = collectionId,
        themeId = themeId,
        isFavorite = isFavorite,
        isPinned = isPinned,
        wordCount = TextCounts.words(body),
        characterCount = TextCounts.characters(body),
        foldedSearchText = TextFolding.foldedSearchText(
            title, subtitle, description, body,
        ),
        createdAt = createdAt,
        updatedAt = updatedAt,
        deletedAt = deletedAt,
    )

    private fun BackupFragment.toEntity() = FragmentEntity(
        uuid = uuid,
        text = text,
        foldedText = TextFolding.fold(text),
        createdAt = createdAt,
        updatedAt = updatedAt,
        deletedAt = deletedAt,
    )

    private fun <T> MutableList<T>.replace(old: T, new: T) {
        val index = indexOf(old)
        if (index >= 0) this[index] = new
    }
}
