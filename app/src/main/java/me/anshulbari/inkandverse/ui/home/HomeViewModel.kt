package me.anshulbari.inkandverse.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.anshulbari.inkandverse.data.AppContainer
import me.anshulbari.inkandverse.data.CollectionRepository
import me.anshulbari.inkandverse.data.FragmentRepository
import me.anshulbari.inkandverse.data.WritingRepository
import me.anshulbari.inkandverse.data.local.CollectionWithCount
import me.anshulbari.inkandverse.data.local.WritingEntity
import me.anshulbari.inkandverse.data.local.WritingType

/**
 * Everything Home renders, derived in one place so the screen itself is
 * a pure function of this state. Sections that have no content are
 * empty lists / null here and simply do not render — Home never shows
 * placeholder cards (see docs/UI_UX_SPEC.md).
 */
data class HomeUiState(
    val isLoading: Boolean = true,
    val continueWriting: WritingEntity? = null,
    val recent: List<WritingEntity> = emptyList(),
    val favorites: List<WritingEntity> = emptyList(),
    val collections: List<CollectionWithCount> = emptyList(),
    val totalPieces: Int = 0,
    val piecesThisMonth: Int = 0,
    val totalWords: Int = 0,
) {
    /** First run: no pieces at all, so Home is an invitation, not a list. */
    val isEmpty: Boolean get() = !isLoading && totalPieces == 0

    companion object {
        fun from(
            continueWriting: WritingEntity?,
            recent: List<WritingEntity>,
            favorites: List<WritingEntity>,
            collections: List<CollectionWithCount>,
            totalPieces: Int,
            piecesThisMonth: Int,
            totalWords: Int,
        ): HomeUiState = HomeUiState(
            isLoading = false,
            continueWriting = continueWriting,
            recent = recent,
            favorites = favorites,
            // Seeded shelves stay invisible until something is shelved.
            collections = collections.filter { it.writingCount > 0 },
            totalPieces = totalPieces,
            piecesThisMonth = piecesThisMonth,
            totalWords = totalWords,
        )
    }
}

class HomeViewModel(
    private val writingRepository: WritingRepository,
    collectionRepository: CollectionRepository,
    private val fragmentRepository: FragmentRepository,
    clock: () -> Long = System::currentTimeMillis,
    zone: ZoneId = ZoneId.systemDefault(),
) : ViewModel() {

    private val monthStart = monthStartMillis(clock(), zone)
    private val nextMonthStart = nextMonthStartMillis(clock(), zone)

    val uiState: StateFlow<HomeUiState> = combine(
        writingRepository.observeMostRecentDraft(),
        writingRepository.observeRecentlyEdited(HOME_SECTION_LIMIT),
        writingRepository.observeFavorites(HOME_SECTION_LIMIT),
        collectionRepository.observeCollectionsWithCounts(),
        writingRepository.observeCount(),
        writingRepository.observeCountCreatedBetween(monthStart, nextMonthStart),
        writingRepository.observeTotalWords(),
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        HomeUiState.from(
            continueWriting = values[0] as WritingEntity?,
            recent = values[1] as List<WritingEntity>,
            favorites = values[2] as List<WritingEntity>,
            collections = values[3] as List<CollectionWithCount>,
            totalPieces = values[4] as Int,
            piecesThisMonth = values[5] as Int,
            totalWords = values[6] as Int,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = HomeUiState(),
    )

    /**
     * New Writing: the row exists from the moment the editor opens, so
     * a process kill mid-first-sentence loses almost nothing. Empty
     * pieces are cleaned up on editor exit (editor milestone).
     */
    fun createWriting(
        type: WritingType,
        customTypeName: String? = null,
        onCreated: (Long) -> Unit,
    ) {
        viewModelScope.launch {
            val id = writingRepository.create(
                type = type,
                customTypeName = customTypeName?.trim()?.ifBlank { null },
            )
            onCreated(id)
        }
    }

    /** Quick capture saves straight to Fragments; never a full writing. */
    fun quickCapture(text: String, onSaved: () -> Unit) {
        if (text.isBlank()) return
        viewModelScope.launch {
            fragmentRepository.capture(text.trim())
            onSaved()
        }
    }

    fun setFavorite(writing: WritingEntity, isFavorite: Boolean) {
        viewModelScope.launch { writingRepository.setFavorite(writing.id, isFavorite) }
    }

    fun setPinned(writing: WritingEntity, isPinned: Boolean) {
        viewModelScope.launch { writingRepository.setPinned(writing.id, isPinned) }
    }

    fun moveToTrash(writing: WritingEntity) {
        viewModelScope.launch { writingRepository.moveToTrash(writing.id) }
    }

    fun restoreFromTrash(writing: WritingEntity) {
        viewModelScope.launch { writingRepository.restoreFromTrash(writing.id) }
    }

    companion object {
        const val HOME_SECTION_LIMIT = 5
        private const val STOP_TIMEOUT_MS = 5_000L

        fun monthStartMillis(nowMillis: Long, zone: ZoneId): Long =
            Instant.ofEpochMilli(nowMillis).atZone(zone)
                .toLocalDate().withDayOfMonth(1)
                .atStartOfDay(zone).toInstant().toEpochMilli()

        fun nextMonthStartMillis(nowMillis: Long, zone: ZoneId): Long =
            Instant.ofEpochMilli(nowMillis).atZone(zone)
                .toLocalDate().withDayOfMonth(1).plusMonths(1)
                .atStartOfDay(zone).toInstant().toEpochMilli()

        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(HomeViewModel::class.java)) {
                        "Unknown ViewModel class: $modelClass"
                    }
                    return HomeViewModel(
                        writingRepository = container.writingRepository,
                        collectionRepository = container.collectionRepository,
                        fragmentRepository = container.fragmentRepository,
                    ) as T
                }
            }
    }
}
