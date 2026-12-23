package me.anshulbari.inkandverse.ui.editor

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AutosaverTest {

    @Test
    fun `edits save once after the debounce pause`() = runTest {
        var saves = 0
        val autosaver = Autosaver(scope = this, debounceMs = 800) { saves++ }

        autosaver.markDirty()
        advanceTimeBy(500); runCurrent()
        autosaver.markDirty()
        advanceTimeBy(799); runCurrent()
        assertEquals(0, saves)
        assertEquals(SaveState.Unsaved, autosaver.state.value)

        advanceTimeBy(1); runCurrent()
        assertEquals(1, saves)
        assertTrue(autosaver.state.value is SaveState.Saved)
    }

    @Test
    fun `flush saves immediately and is a no-op when saved`() = runTest {
        var saves = 0
        val autosaver = Autosaver(scope = this, debounceMs = 800) { saves++ }

        autosaver.flush()
        assertEquals(0, saves)

        autosaver.markDirty()
        autosaver.flush()
        assertEquals(1, saves)
        assertTrue(autosaver.state.value is SaveState.Saved)

        // The cancelled debounce must not save a second time.
        advanceTimeBy(2_000); runCurrent()
        assertEquals(1, saves)
    }

    @Test
    fun `failed save keeps edits pending and flush retries`() = runTest {
        var attempts = 0
        val autosaver = Autosaver(scope = this, debounceMs = 800) {
            attempts++
            if (attempts == 1) throw IllegalStateException("disk full")
        }

        autosaver.markDirty()
        advanceTimeBy(800); runCurrent()
        val failed = autosaver.state.value
        assertTrue(failed is SaveState.Failed)
        assertEquals("disk full", (failed as SaveState.Failed).message)
        assertTrue(autosaver.isDirty)

        autosaver.flush()
        assertEquals(2, attempts)
        assertTrue(autosaver.state.value is SaveState.Saved)
    }

    @Test
    fun `edit during a save stays unsaved until its own save`() = runTest {
        var saves = 0
        lateinit var autosaver: Autosaver
        autosaver = Autosaver(scope = this, debounceMs = 800) {
            saves++
            if (saves == 1) {
                delay(100)
                autosaver.markDirty()
            }
        }

        autosaver.markDirty()
        advanceTimeBy(800); runCurrent()
        assertEquals(SaveState.Saving, autosaver.state.value)

        advanceTimeBy(100); runCurrent()
        assertEquals(SaveState.Unsaved, autosaver.state.value)

        advanceTimeBy(800); runCurrent()
        assertEquals(2, saves)
        assertTrue(autosaver.state.value is SaveState.Saved)
    }

    @Test
    fun `markSaved shows the stored modification time`() = runTest {
        val autosaver = Autosaver(scope = this, debounceMs = 800) {}
        autosaver.markDirty()
        autosaver.markSaved(atMs = 123_456L)
        assertEquals(SaveState.Saved(123_456L), autosaver.state.value)
        advanceTimeBy(2_000); runCurrent()
        assertEquals(SaveState.Saved(123_456L), autosaver.state.value)
    }
}
