package me.anshulbari.inkandverse.ui.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.anshulbari.inkandverse.data.AppContainer
import me.anshulbari.inkandverse.data.AppPreferences
import me.anshulbari.inkandverse.data.CollectionRepository
import me.anshulbari.inkandverse.data.EditorPreferences
import me.anshulbari.inkandverse.data.TagRepository
import me.anshulbari.inkandverse.data.TextCounts
import me.anshulbari.inkandverse.data.WritingRepository
import me.anshulbari.inkandverse.data.local.CollectionEntity
import me.anshulbari.inkandverse.data.local.WritingStatus
import me.anshulbari.inkandverse.data.local.WritingType

/**
 * Everything the editor renders. Content fields (title, subtitle,
 * description, body) autosave through the [Autosaver]; taxonomy
 * fields (type, status, collection, tags, favorite, pin) apply
 * immediately, exactly like the metadata sheet promises.
 */
data class EditorUiState(
    val isLoading: Boolean = true,
    val notFound: Boolean = false,
    val title: String = "",
    val subtitle: String = "",
    val description: String = "",
    val body: TextFieldValue = TextFieldValue(""),
    val type: WritingType = WritingType.POEM,
    val customTypeName: String? = null,
    val status: WritingStatus = WritingStatus.DRAFT,
    val collectionId: Long? = null,
    /** The writing's saved theme; null follows the app theme. */
    val themeId: String? = null,
    val isFavorite: Boolean = false,
    val isPinned: Boolean = false,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val collections: List<CollectionEntity> = emptyList(),
    val tags: List<String> = emptyList(),
    val tagSuggestions: List<String> = emptyList(),
    val editorPreferences: EditorPreferences = EditorPreferences(),
) {
    val typeLabel: String
        get() = if (type == WritingType.CUSTOM) {
            customTypeName?.ifBlank { null } ?: WritingType.CUSTOM.label
        } else {
            type.label
        }

    // Lazy: several composables read these per recomposition, and the
    // body should only be scanned once for a given state.
    val wordCount: Int by lazy { TextCounts.words(body.text) }
    val characterCount: Int by lazy { TextCounts.characters(body.text) }

    /** No words and no shelving: a brand-new piece never started. */
    val isCompletelyEmpty: Boolean
        get() = title.isBlank() && subtitle.isBlank() &&
            description.isBlank() && body.text.isBlank() &&
            tags.isEmpty() && collectionId == null
}

class EditorViewModel(
    private val writingId: Long,
    private val writingRepository: WritingRepository,
    private val collectionRepository: CollectionRepository,
    private val tagRepository: TagRepository,
    appPreferences: AppPreferences,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private val history = EditorHistory()

    private val autosaver = Autosaver(scope = viewModelScope) {
        val state = _uiState.value
        writingRepository.saveContent(
            id = writingId,
            title = state.title,
            body = state.body.text,
            subtitle = state.subtitle.trim().ifBlank { null },
            description = state.description.trim().ifBlank { null },
        )
    }
    val saveState: StateFlow<SaveState> = autosaver.state

    /** True when the piece was empty on open (created by New Writing). */
    private var wasEmptyOnOpen = false

    init {
        viewModelScope.launch {
            val writing = writingRepository.getWriting(writingId)
            if (writing == null || writing.deletedAt != null) {
                _uiState.update { it.copy(isLoading = false, notFound = true) }
                return@launch
            }
            wasEmptyOnOpen = writing.title.isBlank() && writing.body.isBlank() &&
                writing.subtitle.isNullOrBlank() &&
                writing.description.isNullOrBlank() &&
                writing.collectionId == null
            _uiState.update {
                it.copy(
                    isLoading = false,
                    title = writing.title,
                    subtitle = writing.subtitle ?: "",
                    description = writing.description ?: "",
                    body = TextFieldValue(
                        text = writing.body,
                        selection = TextRange(writing.body.length),
                    ),
                    type = writing.type,
                    customTypeName = writing.customTypeName,
                    status = writing.status,
                    collectionId = writing.collectionId,
                    themeId = writing.themeId,
                    isFavorite = writing.isFavorite,
                    isPinned = writing.isPinned,
                    createdAt = writing.createdAt,
                    updatedAt = writing.updatedAt,
                )
            }
            autosaver.markSaved(writing.updatedAt)
        }
        viewModelScope.launch {
            collectionRepository.observeCollections().collect { collections ->
                _uiState.update { it.copy(collections = collections) }
            }
        }
        viewModelScope.launch {
            tagRepository.observeTags().collect { tags ->
                _uiState.update {
                    it.copy(tagSuggestions = tags.map { tag -> tag.name })
                }
            }
        }
        viewModelScope.launch {
            writingRepository.observeTags(writingId).collect { tags ->
                _uiState.update { it.copy(tags = tags.map { tag -> tag.name }) }
            }
        }
        viewModelScope.launch {
            appPreferences.editor.collect { prefs ->
                _uiState.update { it.copy(editorPreferences = prefs) }
            }
        }
    }

    // --- Content edits -------------------------------------------------

    fun onTitleChange(title: String) {
        if (title == _uiState.value.title) return
        history.record(snapshot())
        _uiState.update { it.copy(title = title).withHistoryFlags() }
        autosaver.markDirty()
    }

    fun onBodyChange(body: TextFieldValue) {
        val current = _uiState.value.body
        if (body.text == current.text) {
            // Cursor/selection movement only: no history, no save.
            _uiState.update { it.copy(body = body) }
            return
        }
        history.record(snapshot())
        _uiState.update { it.copy(body = body).withHistoryFlags() }
        autosaver.markDirty()
    }

    fun onSubtitleChange(subtitle: String) {
        if (subtitle == _uiState.value.subtitle) return
        _uiState.update { it.copy(subtitle = subtitle) }
        autosaver.markDirty()
    }

    fun onDescriptionChange(description: String) {
        if (description == _uiState.value.description) return
        _uiState.update { it.copy(description = description) }
        autosaver.markDirty()
    }

    /**
     * A one-step body replacement (formatting insertion): its own undo
     * step, never merged into the surrounding typing burst.
     */
    fun applyDiscreteBodyEdit(newBody: String, selectionStart: Int, selectionEnd: Int) {
        if (newBody == _uiState.value.body.text) return
        history.recordDiscrete(snapshot())
        val start = selectionStart.coerceIn(0, newBody.length)
        val end = selectionEnd.coerceIn(start, newBody.length)
        _uiState.update {
            it.copy(
                body = TextFieldValue(newBody, TextRange(start, end)),
            ).withHistoryFlags()
        }
        autosaver.markDirty()
    }

    /** Insert Markdown-lite markers around the body selection. */
    fun applyFormatting(action: MarkdownAction) {
        val body = _uiState.value.body
        val edit = MarkdownLite.apply(
            action = action,
            text = body.text,
            selectionStart = body.selection.start,
            selectionEnd = body.selection.end,
        )
        applyDiscreteBodyEdit(edit.text, edit.selectionStart, edit.selectionEnd)
    }

    fun undo() {
        val restored = history.undo(snapshot()) ?: return
        applySnapshot(restored)
    }

    fun redo() {
        val restored = history.redo(snapshot()) ?: return
        applySnapshot(restored)
    }

    private fun applySnapshot(restored: EditorSnapshot) {
        val selection = restored.clampedSelection()
        _uiState.update {
            it.copy(
                title = restored.title,
                body = TextFieldValue(
                    text = restored.body,
                    selection = TextRange(selection.first, selection.last),
                ),
            ).withHistoryFlags()
        }
        autosaver.markDirty()
    }

    private fun snapshot(): EditorSnapshot {
        val state = _uiState.value
        return EditorSnapshot(
            title = state.title,
            body = state.body.text,
            bodySelectionStart = state.body.selection.start,
            bodySelectionEnd = state.body.selection.end,
        )
    }

    private fun EditorUiState.withHistoryFlags(): EditorUiState =
        copy(canUndo = history.canUndo, canRedo = history.canRedo)

    // --- Taxonomy (applies immediately) --------------------------------

    fun setType(type: WritingType, customTypeName: String?) {
        val cleaned = customTypeName?.trim()?.ifBlank { null }
        _uiState.update { it.copy(type = type, customTypeName = cleaned) }
        viewModelScope.launch { writingRepository.setType(writingId, type, cleaned) }
    }

    fun setStatus(status: WritingStatus) {
        _uiState.update { it.copy(status = status) }
        viewModelScope.launch { writingRepository.setStatus(writingId, status) }
    }

    fun setCollection(collectionId: Long?) {
        _uiState.update { it.copy(collectionId = collectionId) }
        viewModelScope.launch { writingRepository.setCollection(writingId, collectionId) }
    }

    fun createCollectionAndShelve(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val id = collectionRepository.create(name)
            _uiState.update { it.copy(collectionId = id) }
            writingRepository.setCollection(writingId, id)
        }
    }

    fun setTags(tagNames: List<String>) {
        _uiState.update { it.copy(tags = tagNames) }
        viewModelScope.launch { writingRepository.setTags(writingId, tagNames) }
    }

    /** Save (or clear, with null) this writing's own theme. */
    fun setTheme(themeId: String?) {
        _uiState.update { it.copy(themeId = themeId) }
        viewModelScope.launch { writingRepository.setTheme(writingId, themeId) }
    }

    fun toggleFavorite() {
        val next = !_uiState.value.isFavorite
        _uiState.update { it.copy(isFavorite = next) }
        viewModelScope.launch { writingRepository.setFavorite(writingId, next) }
    }

    fun togglePinned() {
        val next = !_uiState.value.isPinned
        _uiState.update { it.copy(isPinned = next) }
        viewModelScope.launch { writingRepository.setPinned(writingId, next) }
    }

    // --- Saving and leaving --------------------------------------------

    /** Manual "Save now" from the overflow menu. */
    fun saveNow() {
        viewModelScope.launch { autosaver.flush() }
    }

    /** Flush and wait — e.g. before Reading opens over this piece. */
    suspend fun flushPending() = autosaver.flush()

    /** Save immediately on pause/background so a process kill loses nothing. */
    fun flush() {
        viewModelScope.launch { autosaver.flush() }
    }

    /**
     * Leaving the editor: flush pending edits, and clean up a
     * brand-new piece that was never started so empty rows do not
     * litter the Library. A piece that once had words is kept even
     * if the writer emptied it on purpose.
     */
    suspend fun onExit() {
        if (_uiState.value.notFound || _uiState.value.isLoading) return
        autosaver.flush()
        if (wasEmptyOnOpen && _uiState.value.isCompletelyEmpty) {
            writingRepository.deleteForever(writingId)
        }
    }

    /** Move to trash (recoverable for 30 days), then leave. */
    fun moveToTrash(onDone: () -> Unit) {
        viewModelScope.launch {
            // Nothing pending may save into the trashed row afterwards.
            autosaver.markSaved(System.currentTimeMillis())
            writingRepository.moveToTrash(writingId)
            onDone()
        }
    }

    companion object {
        fun factory(
            container: AppContainer,
            writingId: Long,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(EditorViewModel::class.java)) {
                    "Unknown ViewModel class: $modelClass"
                }
                return EditorViewModel(
                    writingId = writingId,
                    writingRepository = container.writingRepository,
                    collectionRepository = container.collectionRepository,
                    tagRepository = container.tagRepository,
                    appPreferences = container.appPreferences,
                ) as T
            }
        }
    }
}
