package me.anshulbari.inkandverse.data

import androidx.room.Transactor
import androidx.room.useWriterConnection
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import me.anshulbari.inkandverse.data.local.FragmentDao
import me.anshulbari.inkandverse.data.local.FragmentEntity
import me.anshulbari.inkandverse.data.local.InkVerseDatabase
import me.anshulbari.inkandverse.data.local.TagEntity
import me.anshulbari.inkandverse.data.local.WritingType

class FragmentRepository(
    private val database: InkVerseDatabase,
    private val writingRepository: WritingRepository,
    private val tagRepository: TagRepository,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val fragmentDao: FragmentDao = database.fragmentDao()

    fun observeFragments(): Flow<List<FragmentEntity>> =
        fragmentDao.observeAll()

    fun observeCount(): Flow<Int> = fragmentDao.observeCount()

    suspend fun capture(text: String): Long? {
        if (text.isBlank()) return null
        val now = clock()
        return fragmentDao.insert(
            FragmentEntity(
                uuid = UUID.randomUUID().toString(),
                text = text,
                foldedText = TextFolding.fold(text),
                createdAt = now,
                updatedAt = now,
            ),
        )
    }

    suspend fun edit(id: Long, text: String) {
        val existing = fragmentDao.getById(id) ?: return
        fragmentDao.update(
            existing.copy(
                text = text,
                foldedText = TextFolding.fold(text),
                updatedAt = clock(),
            ),
        )
    }

    fun observeTags(fragmentId: Long): Flow<List<TagEntity>> =
        tagRepository.observeTagsForFragment(fragmentId)

    suspend fun setTags(fragmentId: Long, tagNames: List<String>) =
        tagRepository.setFragmentTags(fragmentId, tagNames)

    suspend fun moveToTrash(id: Long) = fragmentDao.moveToTrash(id, clock())

    suspend fun restoreFromTrash(id: Long) = fragmentDao.restoreFromTrash(id)

    /** Permanently removes trashed fragments past the retention window. */
    suspend fun purgeExpiredTrash(
        retentionDays: Long = WritingRepository.TRASH_RETENTION_DAYS,
    ): Int = fragmentDao.purgeTrashOlderThan(
        clock() - retentionDays * DAY_MILLIS,
    )

    /**
     * Turns a fragment into a writing, carrying its tags over. The
     * fragment text becomes the body verbatim; a single short line also
     * becomes the suggested title. By default the fragment is removed —
     * it has become the piece.
     */
    suspend fun convertToWriting(
        fragmentId: Long,
        type: WritingType,
        customTypeName: String? = null,
        removeFragment: Boolean = true,
    ): Long? {
        val fragment = fragmentDao.getById(fragmentId) ?: return null
        return database.useWriterConnection { transactor ->
            transactor.withTransaction(Transactor.SQLiteTransactionType.DEFERRED) {
                val writingId = writingRepository.create(
                    title = suggestedTitle(fragment.text),
                    body = fragment.text,
                    type = type,
                    customTypeName = customTypeName?.trim()?.ifBlank { null },
                )
                val tagNames = database.tagDao()
                    .getTagsForFragment(fragmentId)
                    .map { it.name }
                if (tagNames.isNotEmpty()) {
                    writingRepository.setTags(writingId, tagNames)
                }
                if (removeFragment) fragmentDao.delete(fragment)
                writingId
            }
        }
    }

    companion object {
        private const val DAY_MILLIS = 24L * 60 * 60 * 1000

        /** First line as title only when it is the whole, short fragment. */
        fun suggestedTitle(text: String): String {
            val trimmed = text.trim()
            val singleLine = !trimmed.contains('\n')
            return if (singleLine && trimmed.length <= 80) trimmed else ""
        }
    }

}
