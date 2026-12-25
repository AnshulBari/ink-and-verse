package me.anshulbari.inkandverse.ui.library

import me.anshulbari.inkandverse.data.OpenTapDefault
import me.anshulbari.inkandverse.data.local.TagEntity
import me.anshulbari.inkandverse.data.local.WritingEntity
import me.anshulbari.inkandverse.data.local.WritingStatus
import me.anshulbari.inkandverse.data.local.WritingType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryStateTest {

    private fun writing(
        id: Long,
        type: WritingType = WritingType.POEM,
        status: WritingStatus = WritingStatus.DRAFT,
        isFavorite: Boolean = false,
        isPinned: Boolean = false,
    ) = WritingEntity(
        id = id,
        uuid = "uuid-$id",
        title = "Piece $id",
        type = type,
        status = status,
        isFavorite = isFavorite,
        isPinned = isPinned,
        createdAt = id,
        updatedAt = id,
    )

    @Test
    fun `category and sheet filters merge on independent axes`() {
        val query = LibraryLogic.effectiveQuery(
            category = LibraryCategory.POEMS,
            filters = LibraryFilters(
                status = WritingStatus.COMPLETED,
                collectionId = 7L,
                favoritesOnly = true,
            ),
        )
        assertEquals(WritingType.POEM, query.type)
        assertEquals(WritingStatus.COMPLETED, query.status)
        assertEquals(7L, query.collectionId)
        assertTrue(query.favoritesOnly)
        assertFalse(query.pinnedOnly)
    }

    @Test
    fun `sheet type overrides category type and resets the chip`() {
        val filters = LibraryFilters(type = WritingType.ESSAY)
        val query = LibraryLogic.effectiveQuery(
            LibraryCategory.POEMS,
            filters,
        )
        assertEquals(WritingType.ESSAY, query.type)
        assertEquals(
            LibraryCategory.ALL,
            LibraryLogic.categoryAfterFilterChange(
                LibraryCategory.POEMS,
                filters,
            ),
        )
        // Same value, or an axis the chip does not preset: chip stays.
        assertEquals(
            LibraryCategory.POEMS,
            LibraryLogic.categoryAfterFilterChange(
                LibraryCategory.POEMS,
                LibraryFilters(type = WritingType.POEM),
            ),
        )
        assertEquals(
            LibraryCategory.DRAFTS,
            LibraryLogic.categoryAfterFilterChange(
                LibraryCategory.DRAFTS,
                LibraryFilters(type = WritingType.POEM),
            ),
        )
    }

    @Test
    fun `pinned category filters and favorites combine`() {
        val query = LibraryLogic.effectiveQuery(
            LibraryCategory.PINNED,
            LibraryFilters(favoritesOnly = true),
        )
        assertTrue(query.pinnedOnly)
        assertTrue(query.favoritesOnly)
    }

    @Test
    fun `chip counts come from the unfiltered library`() {
        val all = listOf(
            writing(1, isFavorite = true, isPinned = true),
            writing(2, status = WritingStatus.COMPLETED),
            writing(3, type = WritingType.LETTER),
            writing(4, type = WritingType.CUSTOM),
        )
        val counts = LibraryLogic.countsByCategory(all)
        assertEquals(4, counts[LibraryCategory.ALL])
        assertEquals(2, counts[LibraryCategory.POEMS])
        assertEquals(1, counts[LibraryCategory.LETTERS])
        assertEquals(3, counts[LibraryCategory.DRAFTS])
        assertEquals(1, counts[LibraryCategory.FAVORITES])
        assertEquals(1, counts[LibraryCategory.PINNED])
        assertEquals(0, counts[LibraryCategory.ESSAYS])
    }

    @Test
    fun `tap opens editor for drafts and reading for completed`() {
        val draft = writing(1)
        val done = writing(2, status = WritingStatus.COMPLETED)
        assertEquals(
            LibraryLogic.OpenTarget.EDITOR,
            LibraryLogic.openTarget(draft, OpenTapDefault.BY_STATUS),
        )
        assertEquals(
            LibraryLogic.OpenTarget.READING,
            LibraryLogic.openTarget(done, OpenTapDefault.BY_STATUS),
        )
        assertEquals(
            LibraryLogic.OpenTarget.READING,
            LibraryLogic.openTarget(draft, OpenTapDefault.READING),
        )
        assertEquals(
            LibraryLogic.OpenTarget.EDITOR,
            LibraryLogic.openTarget(done, OpenTapDefault.EDITOR),
        )
    }

    @Test
    fun `pinned header only when both groups exist`() {
        val mixed = listOf(writing(1, isPinned = true), writing(2))
        assertTrue(
            LibraryLogic.showPinnedHeader(LibraryCategory.ALL, mixed),
        )
        assertFalse(
            LibraryLogic.showPinnedHeader(
                LibraryCategory.ALL,
                listOf(writing(1, isPinned = true)),
            ),
        )
        assertFalse(
            LibraryLogic.showPinnedHeader(
                LibraryCategory.ALL,
                listOf(writing(1)),
            ),
        )
        assertFalse(
            LibraryLogic.showPinnedHeader(LibraryCategory.PINNED, mixed),
        )
        val (pinned, rest) = LibraryLogic.splitPinned(mixed)
        assertEquals(listOf(1L), pinned.map { it.id })
        assertEquals(listOf(2L), rest.map { it.id })
    }

    @Test
    fun `tag chips show two then overflow`() {
        fun tag(id: Long, name: String) = TagEntity(
            id = id,
            uuid = "tag-$id",
            name = name,
            normalizedName = name.lowercase(),
            createdAt = id,
        )
        assertEquals(
            listOf("Love", "Rain"),
            LibraryLogic.tagChips(listOf(tag(1, "Love"), tag(2, "Rain"))),
        )
        assertEquals(
            listOf("Love", "Rain", "+2"),
            LibraryLogic.tagChips(
                listOf(
                    tag(1, "Love"),
                    tag(2, "Rain"),
                    tag(3, "Home"),
                    tag(4, "Night"),
                ),
            ),
        )
        assertEquals(emptyList<String>(), LibraryLogic.tagChips(emptyList()))
    }

    @Test
    fun `empty states name the reason and the next step`() {
        val firstRun = LibraryLogic.emptyState(
            LibraryCategory.ALL,
            LibraryFilters(),
            totalPieces = 0,
        )
        assertEquals(
            LibraryLogic.EmptyAction.NEW_WRITING,
            firstRun.action,
        )

        val noPoems = LibraryLogic.emptyState(
            LibraryCategory.POEMS,
            LibraryFilters(),
            totalPieces = 3,
        )
        assertEquals(WritingType.POEM, noPoems.presetType)
        assertTrue(noPoems.message.contains("No poems yet"))

        val filtered = LibraryLogic.emptyState(
            LibraryCategory.ALL,
            LibraryFilters(tagId = 9L),
            totalPieces = 3,
        )
        assertEquals(
            LibraryLogic.EmptyAction.CLEAR_FILTERS,
            filtered.action,
        )

        val emptyShelf = LibraryLogic.emptyState(
            LibraryCategory.ALL,
            LibraryFilters(collectionId = 2L),
            totalPieces = 3,
            collectionName = "Poetry",
        )
        assertEquals(
            LibraryLogic.EmptyAction.NEW_WRITING,
            emptyShelf.action,
        )
        assertTrue(emptyShelf.message.contains("Poetry"))
    }

    @Test
    fun `filter active count tracks set axes`() {
        assertTrue(LibraryFilters().isEmpty)
        assertEquals(
            3,
            LibraryFilters(
                type = WritingType.POEM,
                themeId = "midnight",
                favoritesOnly = true,
            ).activeCount,
        )
    }
}
