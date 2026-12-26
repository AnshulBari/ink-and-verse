package me.anshulbari.inkandverse.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.anshulbari.inkandverse.data.AppContainer
import me.anshulbari.inkandverse.data.AppPreferences
import me.anshulbari.inkandverse.data.FragmentRepository
import me.anshulbari.inkandverse.data.OpenTapDefault
import me.anshulbari.inkandverse.data.SearchRepository
import me.anshulbari.inkandverse.data.SearchResults
import me.anshulbari.inkandverse.data.WritingRepository

/** Everything the Search screen renders, derived in one place. */
data class SearchUiState(
    val query: String = "",
    val results: SearchResults = SearchResults(),
    val recentSearches: List<String> = emptyList(),
    /** True while the shown results still belong to an older query. */
    val isSearching: Boolean = false,
    val openTapDefault: OpenTapDefault = OpenTapDefault.BY_STATUS,
) {
    val isBlankQuery: Boolean get() = query.isBlank()

    /** Settled with a query and nothing found anywhere. */
    val showEmpty: Boolean
        get() = !isBlankQuery && !isSearching && results.isEmpty
}

/**
 * Unified search state. Typing searches live (debounced, so fast
 * typing does not thrash FTS); a query is only remembered as a recent
 * search when the writer commits to it — submitting, opening a
 * result, or starting a piece from it.
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class SearchViewModel(
    private val searchRepository: SearchRepository,
    private val writingRepository: WritingRepository,
    private val fragmentRepository: FragmentRepository,
    private val appPreferences: AppPreferences,
) : ViewModel() {

    private val query = MutableStateFlow("")

    private val settledResults = query
        .debounce(DEBOUNCE_MS)
        .flatMapLatest { current ->
            if (current.isBlank()) {
                flowOf(current to SearchResults())
            } else {
                searchRepository.search(current).map { current to it }
            }
        }

    val uiState: StateFlow<SearchUiState> = combine(
        query,
        settledResults,
        appPreferences.recentSearches,
        appPreferences.editor.map { it.openTapDefault },
    ) { currentQuery, settled, recents, openTapDefault ->
        SearchUiState(
            query = currentQuery,
            results = if (currentQuery.isBlank()) {
                SearchResults()
            } else {
                settled.second
            },
            recentSearches = recents,
            isSearching = currentQuery.isNotBlank() &&
                settled.first != currentQuery,
            openTapDefault = openTapDefault,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = SearchUiState(),
    )

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun clearQuery() {
        query.value = ""
    }

    /** Keyboard Search action: remember this query. */
    fun submit() = recordCurrent()

    fun openRecent(recent: String) {
        query.value = recent
        record(recent)
    }

    fun clearRecentSearches() {
        viewModelScope.launch { appPreferences.clearRecentSearches() }
    }

    /** Opening any result commits to the query that found it. */
    fun recordCurrent() = record(query.value)

    private fun record(value: String) {
        if (!SearchLogic.shouldRecord(value)) return
        viewModelScope.launch { appPreferences.recordSearch(value) }
    }

    /**
     * Empty-state escape: the query becomes the new piece's title, in
     * the writer's default form (changeable in the editor).
     */
    fun createWritingFromQuery(onCreated: (Long) -> Unit) {
        val title = query.value.trim()
        if (title.isEmpty()) return
        recordCurrent()
        viewModelScope.launch {
            val defaultType = appPreferences.editor.first().defaultType
            onCreated(
                writingRepository.create(title = title, type = defaultType),
            )
        }
    }

    /** Empty-state escape: the query is caught as a fragment instead. */
    fun captureFragmentFromQuery(onCaptured: () -> Unit) {
        val text = query.value.trim()
        if (text.isEmpty()) return
        recordCurrent()
        viewModelScope.launch {
            fragmentRepository.capture(text)
            onCaptured()
        }
    }

    companion object {
        private const val DEBOUNCE_MS = 200L
        private const val STOP_TIMEOUT_MS = 5_000L

        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(
                        modelClass.isAssignableFrom(SearchViewModel::class.java),
                    ) { "Unknown ViewModel class: $modelClass" }
                    return SearchViewModel(
                        searchRepository = container.searchRepository,
                        writingRepository = container.writingRepository,
                        fragmentRepository = container.fragmentRepository,
                        appPreferences = container.appPreferences,
                    ) as T
                }
            }
    }
}
