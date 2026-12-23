package me.anshulbari.inkandverse.ui.editor

/**
 * One restorable editor state: title, body, and where the body cursor
 * was. Selection is clamped on restore, so a snapshot can never point
 * outside its own text.
 */
data class EditorSnapshot(
    val title: String,
    val body: String,
    val bodySelectionStart: Int = body.length,
    val bodySelectionEnd: Int = body.length,
) {
    fun clampedSelection(): IntRange {
        val start = bodySelectionStart.coerceIn(0, body.length)
        val end = bodySelectionEnd.coerceIn(start, body.length)
        return start..end
    }
}

/**
 * Session undo/redo for the editor (see docs/UI_UX_SPEC.md: bounded
 * history, not a version-history feature).
 *
 * Typing is recorded in bursts: edits that keep arriving within
 * [coalesceWindowMs] of the previous one share a single undo step, so
 * undo removes a phrase, not one character at a time. Discrete actions
 * (formatting insertion) call [recordDiscrete] so they always get
 * their own step. Any new edit clears the redo stack.
 */
class EditorHistory(
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES,
    private val coalesceWindowMs: Long = DEFAULT_COALESCE_WINDOW_MS,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val undoStack = ArrayDeque<EditorSnapshot>()
    private val redoStack = ArrayDeque<EditorSnapshot>()
    private var lastRecordedAtMs: Long? = null

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    /**
     * Note that the editor moved away from [previous]. During a typing
     * burst the pre-burst snapshot already on the stack is kept, so
     * nothing new is pushed until the writer pauses.
     */
    fun record(previous: EditorSnapshot) {
        val now = clock()
        val last = lastRecordedAtMs
        lastRecordedAtMs = now
        redoStack.clear()
        if (last != null && now - last <= coalesceWindowMs && undoStack.isNotEmpty()) {
            return
        }
        pushUndo(previous)
    }

    /** Record [previous] as its own undo step, ending any burst. */
    fun recordDiscrete(previous: EditorSnapshot) {
        lastRecordedAtMs = null
        redoStack.clear()
        pushUndo(previous)
    }

    /**
     * Step back from [current]; returns the state to show, or null when
     * there is nothing to undo.
     */
    fun undo(current: EditorSnapshot): EditorSnapshot? {
        val previous = undoStack.removeLastOrNull() ?: return null
        redoStack.addLast(current)
        lastRecordedAtMs = null
        return previous
    }

    /** Step forward again from [current], or null when nothing to redo. */
    fun redo(current: EditorSnapshot): EditorSnapshot? {
        val next = redoStack.removeLastOrNull() ?: return null
        pushUndo(current)
        lastRecordedAtMs = null
        return next
    }

    private fun pushUndo(snapshot: EditorSnapshot) {
        if (undoStack.lastOrNull() == snapshot) return
        undoStack.addLast(snapshot)
        while (undoStack.size > maxEntries) {
            undoStack.removeFirst()
        }
    }

    companion object {
        const val DEFAULT_MAX_ENTRIES = 100
        const val DEFAULT_COALESCE_WINDOW_MS = 1_000L
    }
}
