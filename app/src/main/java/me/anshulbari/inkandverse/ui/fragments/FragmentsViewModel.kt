package me.anshulbari.inkandverse.ui.fragments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.anshulbari.inkandverse.data.AppContainer
import me.anshulbari.inkandverse.data.FragmentRepository
import me.anshulbari.inkandverse.data.TagRepository
import me.anshulbari.inkandverse.data.local.FragmentEntity
import me.anshulbari.inkandverse.data.local.TagEntity
import me.anshulbari.inkandverse.data.local.WritingType

/** Everything the Fragments screen renders, derived in one place. */
data class FragmentsUiState(
    val isLoading: Boolean = true,
    val fragments: List<FragmentEntity> = emptyList(),
    val tagsByFragment: Map<Long, List<TagEntity>> = emptyMap(),
    /** Every tag name in use, for edit-sheet suggestions. */
    val tagSuggestions: List<String> = emptyList(),
) {
    fun tagsFor(fragmentId: Long): List<String> =
        tagsByFragment[fragmentId]?.map { it.name } ?: emptyList()
}

/**
 * Fragments state and actions: capture, edit, tag, delete with undo,
 * and conversion into a full writing. Deliberately lighter than the
 * Library — no title, no type, no status until conversion.
 */
class FragmentsViewModel(
    private val fragmentRepository: FragmentRepository,
    tagRepository: TagRepository,
) : ViewModel() {

    val uiState: StateFlow<FragmentsUiState> = combine(
        fragmentRepository.observeFragments(),
        tagRepository.observeFragmentTags()
            .map { rows -> rows.groupBy({ it.fragmentId }, { it.tag }) },
        tagRepository.observeTags().map { tags -> tags.map { it.name } },
    ) { fragments, tagsByFragment, suggestions ->
        FragmentsUiState(
            isLoading = false,
            fragments = fragments,
            tagsByFragment = tagsByFragment,
            tagSuggestions = suggestions,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = FragmentsUiState(),
    )

    /** Quick capture; blank text catches nothing. */
    fun capture(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch { fragmentRepository.capture(trimmed) }
    }

    /** Saving an edit keeps the text verbatim apart from outer blank lines. */
    fun edit(fragment: FragmentEntity, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || trimmed == fragment.text) return
        viewModelScope.launch { fragmentRepository.edit(fragment.id, trimmed) }
    }

    fun setTags(fragmentId: Long, tagNames: List<String>) {
        viewModelScope.launch {
            fragmentRepository.setTags(fragmentId, tagNames)
        }
    }

    fun moveToTrash(fragment: FragmentEntity) {
        viewModelScope.launch { fragmentRepository.moveToTrash(fragment.id) }
    }

    fun restoreFromTrash(fragment: FragmentEntity) {
        viewModelScope.launch {
            fragmentRepository.restoreFromTrash(fragment.id)
        }
    }

    /**
     * Turns the fragment into a writing (tags carried over, text as
     * body verbatim) and hands back the new piece to open. Removing
     * the fragment is the default — it has become the piece.
     */
    fun convert(
        fragment: FragmentEntity,
        type: WritingType,
        customTypeName: String?,
        removeFragment: Boolean,
        onConverted: (Long) -> Unit,
    ) {
        viewModelScope.launch {
            val writingId = fragmentRepository.convertToWriting(
                fragmentId = fragment.id,
                type = type,
                customTypeName = customTypeName,
                removeFragment = removeFragment,
            )
            if (writingId != null) onConverted(writingId)
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MS = 5_000L

        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(
                        modelClass.isAssignableFrom(
                            FragmentsViewModel::class.java,
                        ),
                    ) { "Unknown ViewModel class: $modelClass" }
                    return FragmentsViewModel(
                        fragmentRepository = container.fragmentRepository,
                        tagRepository = container.tagRepository,
                    ) as T
                }
            }
    }
}
