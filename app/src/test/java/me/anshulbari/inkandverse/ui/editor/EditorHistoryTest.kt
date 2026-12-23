package me.anshulbari.inkandverse.ui.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorHistoryTest {

    private var now = 0L
    private fun history(maxEntries: Int = 100) = EditorHistory(
        maxEntries = maxEntries,
        coalesceWindowMs = 1_000L,
        clock = { now },
    )

    private fun snap(body: String) = EditorSnapshot(title = "", body = body)

    @Test
    fun `typing burst is one undo step`() {
        val history = history()
        history.record(snap(""))
        now += 200; history.record(snap("h"))
        now += 200; history.record(snap("he"))
        now += 200; history.record(snap("hel"))

        assertEquals("", history.undo(snap("hell"))?.body)
        assertFalse(history.canUndo)
        assertEquals("hell", history.redo(snap(""))?.body)
    }

    @Test
    fun `pause starts a new undo step`() {
        val history = history()
        history.record(snap(""))
        now += 2_000; history.record(snap("first line"))

        assertEquals("first line", history.undo(snap("first line\nsecond"))?.body)
        assertEquals("", history.undo(snap("first line"))?.body)
        assertNull(history.undo(snap("")))
    }

    @Test
    fun `discrete edit gets its own step inside a burst`() {
        val history = history()
        history.record(snap(""))
        now += 100; history.record(snap("word"))
        history.recordDiscrete(snap("word"))

        assertEquals("word", history.undo(snap("**word**"))?.body)
        assertEquals("", history.undo(snap("word"))?.body)
    }

    @Test
    fun `new edit clears redo`() {
        val history = history()
        history.record(snap(""))
        history.undo(snap("draft"))
        assertTrue(history.canRedo)

        now += 2_000; history.record(snap(""))
        assertFalse(history.canRedo)
        assertNull(history.redo(snap("other")))
    }

    @Test
    fun `history is bounded`() {
        val history = history(maxEntries = 3)
        repeat(5) { index ->
            now += 2_000
            history.record(snap("state $index"))
        }
        assertEquals("state 4", history.undo(snap("state 5"))?.body)
        assertEquals("state 3", history.undo(snap("state 4"))?.body)
        assertEquals("state 2", history.undo(snap("state 3"))?.body)
        assertNull(history.undo(snap("state 2")))
    }

    @Test
    fun `snapshot selection is clamped to its text`() {
        val snapshot = EditorSnapshot(
            title = "t",
            body = "abc",
            bodySelectionStart = 2,
            bodySelectionEnd = 99,
        )
        assertEquals(2..3, snapshot.clampedSelection())
    }
}
