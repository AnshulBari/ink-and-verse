package me.anshulbari.inkandverse.ui.trash

import org.junit.Assert.assertEquals
import org.junit.Test

class TrashStateTest {

    private val day = 24L * 60 * 60 * 1000
    private val deletedAt = 1_700_000_000_000L

    @Test
    fun `a freshly trashed piece has the full 30 days`() {
        assertEquals(30L, TrashState.daysRemaining(deletedAt, deletedAt))
        assertEquals(
            "30 days left",
            TrashState.remainingLabel(deletedAt, deletedAt),
        )
    }

    @Test
    fun `a partial day still counts as a day left`() {
        val now = deletedAt + 29 * day + day / 2
        assertEquals(1L, TrashState.daysRemaining(deletedAt, now))
        assertEquals("1 day left", TrashState.remainingLabel(deletedAt, now))
    }

    @Test
    fun `at exactly 30 days the window has passed`() {
        val now = deletedAt + 30 * day
        assertEquals(0L, TrashState.daysRemaining(deletedAt, now))
        assertEquals(
            "Due to be removed",
            TrashState.remainingLabel(deletedAt, now),
        )
    }

    @Test
    fun `past the window never goes negative`() {
        assertEquals(
            0L,
            TrashState.daysRemaining(deletedAt, deletedAt + 90 * day),
        )
    }
}
