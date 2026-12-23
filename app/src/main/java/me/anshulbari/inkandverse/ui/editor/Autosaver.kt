package me.anshulbari.inkandverse.ui.editor

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** What the editor's save indicator shows (see docs/UI_UX_SPEC.md). */
sealed interface SaveState {
    /** Everything typed is on disk as of [atMs]. */
    data class Saved(val atMs: Long) : SaveState

    data object Saving : SaveState

    /** Edits exist that have not reached disk yet. */
    data object Unsaved : SaveState

    /**
     * A save failed (e.g. storage full). The text stays in memory and
     * the next edit, pause, or manual save retries — edits are never
     * silently dropped.
     */
    data class Failed(val message: String) : SaveState
}

/**
 * Debounced autosave: edits save ~800 ms after typing pauses, and
 * [flush] saves immediately (on pause/background, on exit, and for the
 * manual "Save now"). The [save] lambda reads the latest content when
 * it runs, so rapid successive edits collapse into one write of the
 * newest text.
 */
class Autosaver(
    private val scope: CoroutineScope,
    private val debounceMs: Long = DEFAULT_DEBOUNCE_MS,
    private val clock: () -> Long = System::currentTimeMillis,
    private val save: suspend () -> Unit,
) {
    private val _state = MutableStateFlow<SaveState>(SaveState.Saved(clock()))
    val state: StateFlow<SaveState> = _state.asStateFlow()

    private var debounceJob: Job? = null

    /** Bumped on every edit so a finishing save cannot claim newer text. */
    private var generation = 0L

    val isDirty: Boolean get() = _state.value !is SaveState.Saved

    /** Show an existing piece as saved at its stored modification time. */
    fun markSaved(atMs: Long) {
        debounceJob?.cancel()
        _state.value = SaveState.Saved(atMs)
    }

    /** Note an edit and schedule the debounced save. */
    fun markDirty() {
        generation++
        if (_state.value !is SaveState.Saving) {
            _state.value = SaveState.Unsaved
        }
        debounceJob?.cancel()
        debounceJob = scope.launch {
            delay(debounceMs)
            performSave()
        }
    }

    /** Save now if anything is pending; safe to call when already saved. */
    suspend fun flush() {
        debounceJob?.cancel()
        debounceJob = null
        if (_state.value is SaveState.Saving) {
            _state.first { it !is SaveState.Saving }
        }
        if (_state.value is SaveState.Unsaved || _state.value is SaveState.Failed) {
            performSave()
        }
    }

    private suspend fun performSave() {
        if (_state.value is SaveState.Saved) return
        val savingGeneration = generation
        _state.value = SaveState.Saving
        try {
            save()
            // Edits that arrived mid-save stay Unsaved; their own
            // debounced job writes them next.
            if (generation == savingGeneration) {
                _state.value = SaveState.Saved(clock())
            } else {
                _state.value = SaveState.Unsaved
            }
        } catch (e: CancellationException) {
            _state.value = SaveState.Unsaved
            throw e
        } catch (e: Exception) {
            _state.value = SaveState.Failed(
                e.message ?: "Could not save. Your words are still here — " +
                    "free some space and keep typing to retry.",
            )
        }
    }

    companion object {
        const val DEFAULT_DEBOUNCE_MS = 800L
    }
}
