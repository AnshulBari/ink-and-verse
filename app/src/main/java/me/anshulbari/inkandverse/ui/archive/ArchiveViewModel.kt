package me.anshulbari.inkandverse.ui.archive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.anshulbari.inkandverse.data.AppContainer
import me.anshulbari.inkandverse.data.AppPreferences
import me.anshulbari.inkandverse.data.OpenTapDefault
import me.anshulbari.inkandverse.data.RememberedLineRepository
import me.anshulbari.inkandverse.data.WritingRepository
import me.anshulbari.inkandverse.data.local.RememberedLineEntity
import me.anshulbari.inkandverse.data.local.RememberedLineWithSource
import me.anshulbari.inkandverse.data.local.WritingEntity

/** Everything the Archive renders, derived in one place. */
data class ArchiveUiState(
    val isLoading: Boolean = true,
    val tab: ArchiveTab = ArchiveTab.TIMELINE,
    val filters: ArchiveFilters = ArchiveFilters(),
    /** Every piece, unfiltered — the empty states need the total. */
    val totalPieces: Int = 0,
    /** Filtered pieces grouped by month, newest first. */
    val months: List<ArchiveMonth> = emptyList(),
    /** Filtered pieces flat, for the calendar. */
    val calendarPieces: List<WritingEntity> = emptyList(),
    val calendarMonth: YearMonth = YearMonth.now(),
    val selectedDay: LocalDate? = null,
    val jumpYears: List<Int> = emptyList(),
    /** Filtered On This Day pieces from earlier years. */
    val onThisDay: List<WritingEntity> = emptyList(),
    val today: LocalDate = LocalDate.now(),
    /** Lines I Want to Remember, newest first, naming their source. */
    val rememberedLines: List<RememberedLineWithSource> = emptyList(),
    val openTapDefault: OpenTapDefault = OpenTapDefault.BY_STATUS,
) {
    val selectedDayPieces: List<WritingEntity>
        get() = selectedDay?.let {
            ArchiveLogic.writingsOnDay(calendarPieces, it)
        } ?: emptyList()
}

/** The Archive's own choices: tab, filters, calendar position. */
private data class ArchiveChoices(
    val tab: ArchiveTab = ArchiveTab.TIMELINE,
    val filters: ArchiveFilters = ArchiveFilters(),
    val calendarMonth: YearMonth = YearMonth.now(),
    val selectedDay: LocalDate? = null,
)

/**
 * Archive state and actions: one chronological surface with Timeline,
 * Calendar, and On This Day tabs, type/theme filters across all three,
 * and Lines I Want to Remember behind the top-bar bookmark.
 */
class ArchiveViewModel(
    private val writingRepository: WritingRepository,
    private val rememberedLineRepository: RememberedLineRepository,
    appPreferences: AppPreferences,
    private val today: () -> LocalDate = LocalDate::now,
) : ViewModel() {

    private val choices = MutableStateFlow(ArchiveChoices())

    val uiState: StateFlow<ArchiveUiState> = combine(
        writingRepository.observeArchive(),
        writingRepository.observeOnThisDay(
            ArchiveLogic.monthDay(today()),
            today().year,
        ),
        rememberedLineRepository.observeLinesWithSource(),
        appPreferences.editor.map { it.openTapDefault },
        choices,
    ) { archive, onThisDay, lines, openTapDefault, current ->
        val filtered = ArchiveLogic.applyFilters(archive, current.filters)
        ArchiveUiState(
            isLoading = false,
            tab = current.tab,
            filters = current.filters,
            totalPieces = archive.size,
            months = ArchiveLogic.groupByMonth(filtered),
            calendarPieces = filtered,
            calendarMonth = current.calendarMonth,
            selectedDay = current.selectedDay,
            jumpYears = ArchiveLogic.jumpYears(archive, today()),
            onThisDay = ArchiveLogic.applyFilters(onThisDay, current.filters),
            today = today(),
            rememberedLines = lines,
            openTapDefault = openTapDefault,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = ArchiveUiState(today = today()),
    )

    fun selectTab(tab: ArchiveTab) =
        choices.update { it.copy(tab = tab) }

    fun setFilters(filters: ArchiveFilters) =
        choices.update { it.copy(filters = filters) }

    fun clearFilters() = setFilters(ArchiveFilters())

    /** Step the calendar a month either way; the day selection clears. */
    fun stepCalendarMonth(months: Long) = choices.update {
        it.copy(
            calendarMonth = it.calendarMonth.plusMonths(months),
            selectedDay = null,
        )
    }

    /** Jump the calendar to a year, keeping the month being viewed. */
    fun jumpCalendarToYear(year: Int) = choices.update {
        it.copy(
            calendarMonth = YearMonth.of(year, it.calendarMonth.month),
            selectedDay = null,
        )
    }

    fun selectDay(day: LocalDate?) =
        choices.update { it.copy(selectedDay = day) }

    /** Removing a saved line never touches the writing it came from. */
    fun forgetLine(line: RememberedLineEntity) {
        viewModelScope.launch { rememberedLineRepository.forget(line) }
    }

    companion object {
        private const val STOP_TIMEOUT_MS = 5_000L

        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(
                        modelClass.isAssignableFrom(ArchiveViewModel::class.java),
                    ) { "Unknown ViewModel class: $modelClass" }
                    return ArchiveViewModel(
                        writingRepository = container.writingRepository,
                        rememberedLineRepository =
                            container.rememberedLineRepository,
                        appPreferences = container.appPreferences,
                    ) as T
                }
            }
    }
}
