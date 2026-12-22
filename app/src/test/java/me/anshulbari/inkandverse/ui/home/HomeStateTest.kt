package me.anshulbari.inkandverse.ui.home

import java.time.LocalDateTime
import java.time.ZoneId
import me.anshulbari.inkandverse.data.local.CollectionEntity
import me.anshulbari.inkandverse.data.local.CollectionWithCount
import me.anshulbari.inkandverse.data.local.WritingEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeStateTest {

    private fun writing(id: Long) = WritingEntity(
        id = id,
        uuid = "uuid-$id",
        title = "Piece $id",
        createdAt = 1_000L,
        updatedAt = 2_000L,
    )

    private fun collection(id: Long, name: String, count: Int) = CollectionWithCount(
        collection = CollectionEntity(
            id = id,
            uuid = "collection-$id",
            name = name,
            createdAt = 1_000L,
            updatedAt = 1_000L,
        ),
        writingCount = count,
    )

    @Test
    fun `empty collections stay off Home until shelved`() {
        val state = HomeUiState.from(
            continueWriting = null,
            recent = listOf(writing(1)),
            favorites = emptyList(),
            collections = listOf(
                collection(1, "Poetry", 0),
                collection(2, "Stories", 3),
                collection(3, "Reflections", 0),
            ),
            totalPieces = 1,
            piecesThisMonth = 1,
            totalWords = 42,
        )
        assertEquals(listOf("Stories"), state.collections.map { it.collection.name })
        assertFalse(state.isLoading)
        assertFalse(state.isEmpty)
    }

    @Test
    fun `first run state is empty once loaded`() {
        val state = HomeUiState.from(
            continueWriting = null,
            recent = emptyList(),
            favorites = emptyList(),
            collections = listOf(collection(1, "Poetry", 0)),
            totalPieces = 0,
            piecesThisMonth = 0,
            totalWords = 0,
        )
        assertTrue(state.isEmpty)
        assertTrue(state.collections.isEmpty())
    }

    @Test
    fun `loading state is not mistaken for empty`() {
        assertFalse(HomeUiState().isEmpty)
    }

    @Test
    fun `month window covers the whole local month`() {
        val zone = ZoneId.of("Asia/Calcutta")
        val now = LocalDateTime.of(2026, 12, 22, 9, 53)
            .atZone(zone).toInstant().toEpochMilli()
        val start = HomeViewModel.monthStartMillis(now, zone)
        val next = HomeViewModel.nextMonthStartMillis(now, zone)
        assertEquals(
            LocalDateTime.of(2026, 12, 1, 0, 0)
                .atZone(zone).toInstant().toEpochMilli(),
            start,
        )
        assertEquals(
            LocalDateTime.of(2027, 1, 1, 0, 0)
                .atZone(zone).toInstant().toEpochMilli(),
            next,
        )
    }
}
