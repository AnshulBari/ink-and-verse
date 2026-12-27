package me.anshulbari.inkandverse.data.local

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import me.anshulbari.inkandverse.data.CollectionRepository
import me.anshulbari.inkandverse.data.FragmentRepository
import me.anshulbari.inkandverse.data.RememberedLineRepository
import me.anshulbari.inkandverse.data.SearchRepository
import me.anshulbari.inkandverse.data.TagRepository
import me.anshulbari.inkandverse.data.WritingRepository
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DaoTest {

    private lateinit var db: InkVerseDatabase
    private var now = 1_700_000_000_000L
    private val clock = { now }

    private lateinit var tags: TagRepository
    private lateinit var writings: WritingRepository
    private lateinit var collections: CollectionRepository
    private lateinit var fragments: FragmentRepository
    private lateinit var search: SearchRepository

    @Before
    fun setUp() {
        db = testDatabase()
        tags = TagRepository(db.tagDao(), clock)
        writings = WritingRepository(db.writingDao(), tags, clock)
        collections = CollectionRepository(db.collectionDao(), clock)
        fragments = FragmentRepository(db, writings, tags, clock)
        search = SearchRepository(db.searchDao())
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `default collections are seeded empty`() = runBlocking {
        val seeded = collections.observeCollectionsWithCounts().first()
        assertEquals(
            listOf("Poetry", "Stories", "Reflections"),
            seeded.map { it.collection.name },
        )
        assertTrue(seeded.all { it.writingCount == 0 })
    }

    @Test
    fun `deleting a collection un-shelves its writings`() = runBlocking {
        val shelf = collections.observeCollections().first().first()
        val id = writings.create(title = "Rain", body = "soft", collectionId = shelf.id)
        collections.delete(shelf.id)
        val writing = writings.getWriting(id)
        assertEquals("Rain", writing?.title)
        assertNull(writing?.collectionId)
    }

    @Test
    fun `autosave preserves identity and counts words`() = runBlocking {
        val id = writings.create(title = "Draft", body = "one two")
        now += 60_000
        writings.saveContent(id, title = "Draft", body = "one two\n\nthree — four")
        val saved = writings.getWriting(id)!!
        assertEquals(4, saved.wordCount)
        assertEquals("one two\n\nthree — four", saved.body)
        assertEquals(1_700_000_000_000L, saved.createdAt)
        assertEquals(now, saved.updatedAt)
    }

    @Test
    fun `library filters combine and pinned floats first`() = runBlocking {
        val poem = writings.create(title = "Poem", type = WritingType.POEM)
        now += 1_000
        val story = writings.create(title = "Story", type = WritingType.SHORT_STORY)
        writings.setStatus(story, WritingStatus.COMPLETED)
        writings.setPinned(poem, true)

        val all = writings.observeLibrary().first()
        assertEquals(listOf(poem, story), all.map { it.id })

        val poems = writings.observeLibrary(type = WritingType.POEM).first()
        assertEquals(listOf(poem), poems.map { it.id })

        val completed = writings.observeLibrary(
            status = WritingStatus.COMPLETED,
        ).first()
        assertEquals(listOf(story), completed.map { it.id })
    }

    @Test
    fun `trash hides, restore returns, purge removes old trash`() = runBlocking {
        val id = writings.create(title = "Gone")
        writings.moveToTrash(id)
        assertTrue(writings.observeLibrary().first().isEmpty())
        assertEquals(1, writings.observeTrash().first().size)

        writings.restoreFromTrash(id)
        assertEquals(1, writings.observeLibrary().first().size)

        writings.moveToTrash(id)
        now += 31L * 24 * 60 * 60 * 1000
        assertEquals(1, writings.purgeExpiredTrash())
        assertNull(writings.getWriting(id))
    }

    @Test
    fun `tags normalize, dedupe, and prune orphans`() = runBlocking {
        val id = writings.create(title = "Tagged")
        writings.setTags(id, listOf("Love", " love ", "Monsoon"))
        val assigned = writings.observeTags(id).first()
        assertEquals(listOf("Love", "Monsoon"), assigned.map { it.name })

        writings.setTags(id, listOf("Monsoon"))
        val remaining = tags.observeTags().first()
        assertEquals(listOf("Monsoon"), remaining.map { it.name })
    }

    @Test
    fun `search finds body text, folds diacritics, skips trash`() = runBlocking {
        val kept = writings.create(
            title = "Café mornings",
            body = "the monsoon arrives quietly",
        )
        val trashed = writings.create(title = "Other", body = "monsoon again")
        writings.moveToTrash(trashed)

        val byBody = search.search("monsoon").first()
        assertEquals(listOf(kept), byBody.writings.map { it.writing.id })
        assertTrue(byBody.writings.single().snippet.contains("monsoon"))

        val byTitle = search.search("cafe").first()
        assertEquals(listOf(kept), byTitle.writings.map { it.writing.id })

        // Prefix matching narrows as the writer types.
        val byPrefix = search.search("monso").first()
        assertEquals(listOf(kept), byPrefix.writings.map { it.writing.id })
    }

    @Test
    fun `fragment converts to writing with tags carried over`() = runBlocking {
        val fragmentId = fragments.capture("a line worth keeping")!!
        fragments.setTags(fragmentId, listOf("Hope"))
        val writingId = fragments.convertToWriting(fragmentId, WritingType.POEM)!!

        val writing = writings.getWriting(writingId)!!
        assertEquals("a line worth keeping", writing.title)
        assertEquals("a line worth keeping", writing.body)
        assertEquals(
            listOf("Hope"),
            writings.observeTags(writingId).first().map { it.name },
        )
        assertTrue(fragments.observeFragments().first().isEmpty())
    }

    @Test
    fun `fragment tags join and custom-type conversion keeping fragment`() =
        runBlocking {
            val first = fragments.capture("a ghazal opening")!!
            val second = fragments.capture("rain on tin roofs")!!
            fragments.setTags(first, listOf("Rain", "Hope"))
            fragments.setTags(second, listOf("Rain"))

            val rows = tags.observeFragmentTags().first()
            assertEquals(
                listOf("Hope", "Rain"),
                rows.filter { it.fragmentId == first }
                    .map { it.tag.name }.sorted(),
            )
            assertEquals(
                listOf("Rain"),
                rows.filter { it.fragmentId == second }.map { it.tag.name },
            )

            val writingId = fragments.convertToWriting(
                fragmentId = first,
                type = WritingType.CUSTOM,
                customTypeName = "Ghazal",
                removeFragment = false,
            )!!
            val writing = writings.getWriting(writingId)!!
            assertEquals("Ghazal", writing.typeLabel)
            assertEquals(
                listOf("Hope", "Rain"),
                writings.observeTags(writingId).first()
                    .map { it.name }.sorted(),
            )
            // Kept, as chosen: both fragments are still there.
            assertEquals(2, fragments.observeFragments().first().size)

            // Search reaches fragments too, not only pieces.
            val found = search.search("tin roofs").first()
            assertEquals(
                listOf(second),
                found.fragments.map { it.fragment.id },
            )
        }

    @Test
    fun `on this day returns earlier years only`() = runBlocking {
        // 2023-12-21 and 2026-12-21 (UTC noon keeps local dates stable
        // in most zones; the query itself is local-time based).
        val old = writings.create(title = "Old December")
        db.writingDao().update(
            writings.getWriting(old)!!.copy(createdAt = 1_703_160_000_000L),
        )
        val recent = writings.create(title = "This December")
        db.writingDao().update(
            writings.getWriting(recent)!!.copy(createdAt = 1_797_840_000_000L),
        )

        val results = db.writingDao()
            .observeOnThisDay("12-21", currentYear = 2026)
            .first()
        assertEquals(listOf(old), results.map { it.id })
    }

    @Test
    fun `pinned-only library filter and writing-tags join`() = runBlocking {
        val pinned = writings.create(title = "Pinned poem")
        val other = writings.create(title = "Other poem")
        writings.setPinned(pinned, true)
        writings.setTags(pinned, listOf("Rain", "Love"))
        writings.setTags(other, listOf("Rain"))

        val pinnedOnly = writings.observeLibrary(pinnedOnly = true).first()
        assertEquals(listOf(pinned), pinnedOnly.map { it.id })

        val rows = tags.observeWritingTags().first()
        val byWriting = rows.groupBy({ it.writingId }, { it.tag.name })
        assertEquals(listOf("Love", "Rain"), byWriting[pinned])
        assertEquals(listOf("Rain"), byWriting[other])
    }
    @Test
    fun `archive is newest first and remembered lines name their source`() =
        runBlocking {
            val lines = RememberedLineRepository(db.rememberedLineDao(), clock)
            val older = writings.create(title = "Older", body = "keep this line")
            now += 86_400_000
            val newer = writings.create(title = "Newer", body = "and this one")
            val trashed = writings.create(title = "Trashed", body = "gone")
            writings.moveToTrash(trashed)

            assertEquals(
                listOf(newer, older),
                writings.observeArchive().first().map { it.id },
            )

            val savedId = lines.remember(older, "keep this line")
            // Remembering the same line again keeps the first copy.
            assertEquals(savedId, lines.remember(older, " keep this line "))
            lines.remember(newer, "and this one")

            val saved = lines.observeLinesWithSource().first()
            assertEquals(2, saved.size)
            assertEquals("Newer", saved[0].sourceDisplayTitle)
            assertEquals("Older", saved[1].sourceDisplayTitle)

            // Trashing the source hides its lines; restoring returns them.
            writings.moveToTrash(older)
            assertEquals(
                listOf("Newer"),
                lines.observeLinesWithSource().first()
                    .map { it.sourceDisplayTitle },
            )
            writings.restoreFromTrash(older)
            assertEquals(2, lines.observeLinesWithSource().first().size)
        }

}




