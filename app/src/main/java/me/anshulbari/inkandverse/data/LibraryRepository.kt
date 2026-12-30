package me.anshulbari.inkandverse.data

import java.util.UUID
import kotlinx.coroutines.flow.Flow
import me.anshulbari.inkandverse.data.local.CollectionDao
import me.anshulbari.inkandverse.data.local.CollectionEntity
import me.anshulbari.inkandverse.data.local.CollectionWithCount
import me.anshulbari.inkandverse.data.local.RememberedLineDao
import me.anshulbari.inkandverse.data.local.RememberedLineEntity
import me.anshulbari.inkandverse.data.local.TagDao
import me.anshulbari.inkandverse.data.local.TagEntity
import me.anshulbari.inkandverse.data.local.TagNames
import me.anshulbari.inkandverse.data.local.TagWithCount
import me.anshulbari.inkandverse.data.local.WritingTagCrossRef
import me.anshulbari.inkandverse.data.local.FragmentTagCrossRef

/** Collections (shelves). Deleting one un-shelves, never deletes. */
class CollectionRepository(
    private val collectionDao: CollectionDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun observeCollections(): Flow<List<CollectionEntity>> =
        collectionDao.observeAll()

    fun observeCollectionsWithCounts(): Flow<List<CollectionWithCount>> =
        collectionDao.observeAllWithCounts()

    suspend fun create(name: String, description: String? = null): Long {
        val now = clock()
        return collectionDao.insert(
            CollectionEntity(
                uuid = UUID.randomUUID().toString(),
                name = name.trim(),
                description = description?.trim()?.ifEmpty { null },
                sortOrder = collectionDao.count(),
                createdAt = now,
                updatedAt = now,
            ),
        )
    }

    /** The shelf with this name, creating it on first use (import). */
    suspend fun findOrCreate(name: String): Long =
        collectionDao.getByName(name.trim())?.id ?: create(name)

    suspend fun rename(id: Long, name: String, description: String? = null) {
        val existing = collectionDao.getById(id) ?: return
        collectionDao.update(
            existing.copy(
                name = name.trim(),
                description = description?.trim()?.ifEmpty { null },
                updatedAt = clock(),
            ),
        )
    }

    suspend fun delete(id: Long) {
        collectionDao.getById(id)?.let { collectionDao.delete(it) }
    }
}

/**
 * Tags. Names are matched by normalized form, created on first use, and
 * orphaned tags are pruned so suggestions never offer dead ends.
 */
class TagRepository(
    private val tagDao: TagDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun observeTags(): Flow<List<TagEntity>> = tagDao.observeAll()

    fun observeTagsWithCounts(): Flow<List<TagWithCount>> =
        tagDao.observeAllWithCounts()

    fun observeTagsForWriting(writingId: Long): Flow<List<TagEntity>> =
        tagDao.observeTagsForWriting(writingId)

    /** All writings' tags at once, grouped by the caller. */
    fun observeWritingTags() = tagDao.observeWritingTags()

    fun observeTagsForFragment(fragmentId: Long): Flow<List<TagEntity>> =
        tagDao.observeTagsForFragment(fragmentId)

    /** All fragments' tags at once, grouped by the caller. */
    fun observeFragmentTags() = tagDao.observeFragmentTags()

    /** The id for [rawName], creating the tag if it is new. */
    suspend fun ensureTag(rawName: String): Long? {
        if (!TagNames.isUsable(rawName)) return null
        val normalized = TagNames.normalize(rawName)
        tagDao.getByNormalizedName(normalized)?.let { return it.id }
        val inserted = tagDao.insert(
            TagEntity(
                uuid = UUID.randomUUID().toString(),
                name = TagNames.display(rawName),
                normalizedName = normalized,
                createdAt = clock(),
            ),
        )
        // -1 means a concurrent insert won; read the winner back.
        return if (inserted > 0) inserted
        else tagDao.getByNormalizedName(normalized)?.id
    }

    suspend fun setWritingTags(writingId: Long, tagNames: List<String>) {
        tagDao.clearWritingTags(writingId)
        tagNames.mapNotNull { ensureTag(it) }
            .distinct()
            .forEach { tagId ->
                tagDao.addToWriting(WritingTagCrossRef(writingId, tagId))
            }
        tagDao.deleteOrphans()
    }

    suspend fun setFragmentTags(fragmentId: Long, tagNames: List<String>) {
        tagDao.clearFragmentTags(fragmentId)
        tagNames.mapNotNull { ensureTag(it) }
            .distinct()
            .forEach { tagId ->
                tagDao.addToFragment(FragmentTagCrossRef(fragmentId, tagId))
            }
        tagDao.deleteOrphans()
    }
}

/** "Lines I Want to Remember", each linked to its source piece. */
class RememberedLineRepository(
    private val rememberedLineDao: RememberedLineDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun observeLines(): Flow<List<RememberedLineEntity>> =
        rememberedLineDao.observeAll()

    /** Saved lines naming their source piece, for the Archive list. */
    fun observeLinesWithSource() =
        rememberedLineDao.observeAllWithSource()

    fun observeLinesForWriting(writingId: Long): Flow<List<RememberedLineEntity>> =
        rememberedLineDao.observeForWriting(writingId)

    /**
     * Saves a line from a piece. Remembering the same line of the
     * same piece twice keeps the first copy rather than duplicating.
     */
    suspend fun remember(writingId: Long, lineText: String): Long {
        val trimmed = lineText.trim()
        rememberedLineDao.getByWritingAndText(writingId, trimmed)
            ?.let { return it.id }
        return rememberedLineDao.insert(
            RememberedLineEntity(
                uuid = UUID.randomUUID().toString(),
                writingId = writingId,
                lineText = trimmed,
                createdAt = clock(),
            ),
        )
    }

    suspend fun forget(line: RememberedLineEntity) =
        rememberedLineDao.delete(line)
}
