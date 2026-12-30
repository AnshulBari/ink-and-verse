package me.anshulbari.inkandverse.ui.trash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.anshulbari.inkandverse.data.AppContainer
import me.anshulbari.inkandverse.data.WritingRepository
import me.anshulbari.inkandverse.data.local.WritingEntity

/** Everything the Trash screen renders. */
data class TrashUiState(
    val isLoading: Boolean = true,
    val trashed: List<WritingEntity> = emptyList(),
)

/**
 * The trash: pieces moved here stay restorable for 30 days (see
 * [WritingRepository.TRASH_RETENTION_DAYS]), then the launch purge
 * removes them for good. Restoring is one tap; permanent deletion
 * always asks first, in the screen.
 */
class TrashViewModel(
    private val writingRepository: WritingRepository,
) : ViewModel() {

    val uiState: StateFlow<TrashUiState> = writingRepository.observeTrash()
        .map { trashed -> TrashUiState(isLoading = false, trashed = trashed) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = TrashUiState(),
        )

    fun restore(writing: WritingEntity) {
        viewModelScope.launch { writingRepository.restoreFromTrash(writing.id) }
    }

    /** Permanent; the screen confirms before calling this. */
    fun deleteForever(writing: WritingEntity) {
        viewModelScope.launch { writingRepository.deleteForever(writing.id) }
    }

    /** Permanent for everything in the trash; confirmed in the screen. */
    fun emptyTrash() {
        viewModelScope.launch { writingRepository.emptyTrash() }
    }

    companion object {
        private const val STOP_TIMEOUT_MS = 5_000L

        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    TrashViewModel(container.writingRepository) as T
            }
    }
}
