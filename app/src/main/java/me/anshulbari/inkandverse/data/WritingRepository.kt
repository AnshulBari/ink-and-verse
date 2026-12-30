package me.anshulbari.inkandverse.data

import java.util.UUID
import kotlinx.coroutines.flow.Flow
import me.anshulbari.inkandverse.data.local.LibrarySort
import me.anshulbari.inkandverse.data.local.TagEntity
import me.anshulbari.inkandverse.data.local.WritingDao
import me.anshulbari.inkandverse.data.local.WritingEntity
import me.anshulbari.inkandverse.data.local.WritingStatus
import me.anshulbari.inkandverse.data.local.WritingType

/**
 * Everything the UI may do to writings. Counts and timestamps are
 * maintained here so no screen can forget them; the body is stored
 * verbatim, exactly as typed.
 */
class WritingRepository(
    private val writingDao: WritingDao,
    private val tagRepository: TagRepository,
    private val clock: () -> Long = System::currentTimeMillis,
) {

    fun observeLibrary(
        type: WritingType? = null,
        status: WritingStatus? = null,
        collectionId: Long? = null,
        themeId: String? = null,
        tagId: Long? = null,
        favoritesOnly: Boolean = false,
        pinnedOnly: Boolean = false,
        sort: LibrarySort = LibrarySort.RECENTLY_MODIFIED,
    ): Flow<List<WritingEntity>> = writingDao.observeLibrary(
        type = type,
        status = status,
        collectionId = collectionId,
        themeId = themeId,
        tagId = tagId,
        favoritesOnly = favoritesOnly,
        pinnedOnly = pinnedOnly,
        sort = sort,
    )

    fun observeWriting(id: Long): Flow<WritingEntity?> = writingDao.observeById(id)

    suspend fun getWriting(id: Long): WritingEntity? = writingDao.getById(id)

    fun observeRecentlyEdited(limit: Int = 10): Flow<List<WritingEntity>> =
        writingDao.observeRecentlyEdited(limit)

    fun observeFavorites(limit: Int = 10): Flow<List<WritingEntity>> =
        writingDao.observeFavorites(limit)

    fun observeMostRecentDraft(): Flow<WritingEntity?> =
        writingDao.observeMostRecentDraft()

    fun observeCountCreatedBetween(fromInclusive: Long, toExclusive: Long): Flow<Int> =
        writingDao.observeCountCreatedBetween(fromInclusive, toExclusive)

    /** The whole archive by creation date, newest first. */
    fun observeArchive(): Flow<List<WritingEntity>> =
        writingDao.observeArchive()

    /** Same month/day in earlier years; see WritingDao.observeOnThisDay. */
    fun observeOnThisDay(
        monthDay: String,
        currentYear: Int,
    ): Flow<List<WritingEntity>> =
        writingDao.observeOnThisDay(monthDay, currentYear)

    fun observeTrash(): Flow<List<WritingEntity>> = writingDao.observeTrash()

    fun observeCount(): Flow<Int> = writingDao.observeCount()

    fun observeTotalWords(): Flow<Int> = writingDao.observeTotalWords()

    suspend fun create(
        title: String = "",
        body: String = "",
        type: WritingType = WritingType.POEM,
        customTypeName: String? = null,
        collectionId: Long? = null,
        themeId: String? = null,
        subtitle: String? = null,
        /** Imported pieces keep their original date when known. */
        createdAt: Long? = null,
    ): Long {
        val now = createdAt ?: clock()
        return writingDao.insert(
            WritingEntity(
                uuid = UUID.randomUUID().toString(),
                title = title,
                subtitle = subtitle,
                body = body,
                type = type,
                customTypeName = customTypeName,
                collectionId = collectionId,
                themeId = themeId,
                wordCount = TextCounts.words(body),
                characterCount = TextCounts.characters(body),
                foldedSearchText = TextFolding.foldedSearchText(title, body),
                createdAt = now,
                updatedAt = now,
            ),
        )
    }

    /**
     * The autosave path. Only content fields change; identity, creation
     * time, and taxonomy flags are preserved from the stored row.
     */
    suspend fun saveContent(
        id: Long,
        title: String,
        body: String,
        subtitle: String? = null,
        description: String? = null,
    ) {
        val existing = writingDao.getById(id) ?: return
        writingDao.update(
            existing.copy(
                title = title,
                subtitle = subtitle,
                description = description,
                body = body,
                wordCount = TextCounts.words(body),
                characterCount = TextCounts.characters(body),
                foldedSearchText = TextFolding.foldedSearchText(
                    title, subtitle, description, body,
                ),
                updatedAt = clock(),
            ),
        )
    }

    suspend fun setType(id: Long, type: WritingType, customTypeName: String? = null) {
        val existing = writingDao.getById(id) ?: return
        writingDao.update(
            existing.copy(
                type = type,
                customTypeName = customTypeName,
                updatedAt = clock(),
            ),
        )
    }

    suspend fun setStatus(id: Long, status: WritingStatus) {
        val existing = writingDao.getById(id) ?: return
        writingDao.update(existing.copy(status = status, updatedAt = clock()))
    }

    suspend fun setFavorite(id: Long, isFavorite: Boolean) =
        writingDao.setFavorite(id, isFavorite)

    suspend fun setPinned(id: Long, isPinned: Boolean) =
        writingDao.setPinned(id, isPinned)

    suspend fun setCollection(id: Long, collectionId: Long?) =
        writingDao.setCollection(id, collectionId)

    /** Null theme = follow the app theme. */
    suspend fun setTheme(id: Long, themeId: String?) =
        writingDao.setTheme(id, themeId)

    fun observeTags(writingId: Long): Flow<List<TagEntity>> =
        tagRepository.observeTagsForWriting(writingId)

    suspend fun setTags(writingId: Long, tagNames: List<String>) =
        tagRepository.setWritingTags(writingId, tagNames)

    /** Soft delete: the piece goes to the trash, undoable for 30 days. */
    suspend fun moveToTrash(id: Long) = writingDao.moveToTrash(id, clock())

    suspend fun restoreFromTrash(id: Long) = writingDao.restoreFromTrash(id)

    suspend fun deleteForever(id: Long) {
        writingDao.getById(id)?.let { writingDao.delete(it) }
    }

    suspend fun emptyTrash(): Int = writingDao.emptyTrash()

    /** Permanently removes trash past the retention window. */
    suspend fun purgeExpiredTrash(retentionDays: Long = TRASH_RETENTION_DAYS): Int =
        writingDao.purgeTrashOlderThan(clock() - retentionDays * DAY_MILLIS)

    companion object {
        const val TRASH_RETENTION_DAYS = 30L
        private const val DAY_MILLIS = 24L * 60 * 60 * 1000
    }
}
