package me.anshulbari.inkandverse.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.anshulbari.inkandverse.data.AppContainer
import me.anshulbari.inkandverse.data.AppPreferences
import me.anshulbari.inkandverse.data.CollectionRepository
import me.anshulbari.inkandverse.data.LibraryViewMode
import me.anshulbari.inkandverse.data.OpenTapDefault
import me.anshulbari.inkandverse.data.TagRepository
import me.anshulbari.inkandverse.data.WritingRepository
import me.anshulbari.inkandverse.data.local.CollectionWithCount
import me.anshulbari.inkandverse.data.local.LibrarySort
import me.anshulbari.inkandverse.data.local.TagEntity
import me.anshulbari.inkandverse.data.local.TagWithCount
import me.anshulbari.inkandverse.data.local.WritingEntity
import me.anshulbari.inkandverse.data.local.WritingStatus
import me.anshulbari.inkandverse.data.local.WritingType

/** Everything the Library renders, derived in one place. */
data class LibraryUiState(
    val isLoading: Boolean = true,
    val writings: List<WritingEntity> = emptyList(),
    val totalPieces: Int = 0,
    val counts: Map<LibraryCategory, Int> = emptyMap(),
    val collections: List<CollectionWithCount> = emptyList(),
    val tags: List<TagWithCount> = emptyList(),
    val tagsByWriting: Map<Long, List<TagEntity>> = emptyMap(),
    val category: LibraryCategory = LibraryCategory.ALL,
    val filters: LibraryFilters = LibraryFilters(),
    val sort: LibrarySort = LibrarySort.RECENTLY_MODIFIED,
    val viewMode: LibraryViewMode = LibraryViewMode.LIST,
    val openTapDefault: OpenTapDefault = OpenTapDefault.BY_STATUS,
) {
    val activeCollection: CollectionWithCount?
        get() = collections.firstOrNull {
            it.collection.id == filters.collectionId
        }
}

/**
 * Library state and actions. The category chip and the filter sheet
 * are two views over the same axes (see [LibraryLogic]); sort and
 * view mode persist in preferences; every action goes through the
 * repositories, so counts and timestamps stay maintained centrally.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModel(
    private val writingRepository: WritingRepository,
    private val collectionRepository: CollectionRepository,
    tagRepository: TagRepository,
    private val appPreferences: AppPreferences,
    initialCollectionId: Long? = null,
    initialTagId: Long? = null,
) : ViewModel() {

    private val category = MutableStateFlow(LibraryCategory.ALL)
    private val filters = MutableStateFlow(
        LibraryFilters(
            collectionId = initialCollectionId,
            tagId = initialTagId,
        ),
    )

    /** One-off message for the snackbar (e.g. duplicate shelf name). */
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    fun consumeMessage() {
        _message.value = null
    }

    private val writings = combine(
        category,
        filters,
        appPreferences.librarySort,
    ) { currentCategory, currentFilters, sort ->
        LibraryLogic.effectiveQuery(currentCategory, currentFilters) to sort
    }.flatMapLatest { (query, sort) ->
        writingRepository.observeLibrary(
            type = query.type,
            status = query.status,
            collectionId = query.collectionId,
            themeId = query.themeId,
            tagId = query.tagId,
            favoritesOnly = query.favoritesOnly,
            pinnedOnly = query.pinnedOnly,
            sort = sort,
        )
    }

    val uiState: StateFlow<LibraryUiState> = combine(
        writings,
        writingRepository.observeLibrary(),
        collectionRepository.observeCollectionsWithCounts(),
        tagRepository.observeTagsWithCounts(),
        tagRepository.observeWritingTags()
            .map { rows -> rows.groupBy({ it.writingId }, { it.tag }) },
        category,
        filters,
        appPreferences.librarySort,
        appPreferences.libraryViewMode,
        appPreferences.editor.map { it.openTapDefault },
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val all = values[1] as List<WritingEntity>
        LibraryUiState(
            isLoading = false,
            writings = values[0] as List<WritingEntity>,
            totalPieces = all.size,
            counts = LibraryLogic.countsByCategory(all),
            collections = values[2] as List<CollectionWithCount>,
            tags = values[3] as List<TagWithCount>,
            tagsByWriting = values[4] as Map<Long, List<TagEntity>>,
            category = values[5] as LibraryCategory,
            filters = values[6] as LibraryFilters,
            sort = values[7] as LibrarySort,
            viewMode = values[8] as LibraryViewMode,
            openTapDefault = values[9] as OpenTapDefault,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = LibraryUiState(
            filters = LibraryFilters(
                collectionId = initialCollectionId,
                tagId = initialTagId,
            ),
        ),
    )

    // --- Category and filters -------------------------------------------

    fun selectCategory(selected: LibraryCategory) {
        category.value = selected
    }

    /** Home's collection cards land here; null leaves filters alone. */
    fun applyCollectionFilter(collectionId: Long?) {
        if (collectionId == null) return
        filters.value = filters.value.copy(collectionId = collectionId)
    }

    /** Search tag results land here; null leaves filters alone. */
    fun applyTagFilter(tagId: Long?) {
        if (tagId == null) return
        filters.value = filters.value.copy(tagId = tagId)
    }

    private fun updateFilters(updated: LibraryFilters) {
        filters.value = updated
        category.value =
            LibraryLogic.categoryAfterFilterChange(category.value, updated)
    }

    fun setFilterType(type: WritingType?) =
        updateFilters(filters.value.copy(type = type))

    fun setFilterStatus(status: WritingStatus?) =
        updateFilters(filters.value.copy(status = status))

    fun setFilterCollection(collectionId: Long?) =
        updateFilters(filters.value.copy(collectionId = collectionId))

    fun setFilterTheme(themeId: String?) =
        updateFilters(filters.value.copy(themeId = themeId))

    fun setFilterTag(tagId: Long?) =
        updateFilters(filters.value.copy(tagId = tagId))

    fun setFavoritesOnly(favoritesOnly: Boolean) {
        // The Favorites chip presets the same axis; switching the
        // sheet toggle off must release the chip too, or the list
        // would stay filtered with no visible reason.
        if (!favoritesOnly && category.value.favoritesOnly) {
            category.value = LibraryCategory.ALL
        }
        updateFilters(filters.value.copy(favoritesOnly = favoritesOnly))
    }

    fun clearFilters() {
        filters.value = LibraryFilters()
    }

    fun setSort(sort: LibrarySort) {
        viewModelScope.launch { appPreferences.setLibrarySort(sort) }
    }

    fun setViewMode(mode: LibraryViewMode) {
        viewModelScope.launch { appPreferences.setLibraryViewMode(mode) }
    }

    // --- Piece actions ----------------------------------------------------

    fun createWriting(
        type: WritingType,
        customTypeName: String? = null,
        onCreated: (Long) -> Unit,
    ) {
        viewModelScope.launch {
            val id = writingRepository.create(
                type = type,
                customTypeName = customTypeName?.trim()?.ifBlank { null },
                // Writing from a shelf puts the piece on that shelf.
                collectionId = filters.value.collectionId,
            )
            onCreated(id)
        }
    }

    fun setFavorite(writing: WritingEntity, isFavorite: Boolean) {
        viewModelScope.launch {
            writingRepository.setFavorite(writing.id, isFavorite)
        }
    }

    fun setPinned(writing: WritingEntity, isPinned: Boolean) {
        viewModelScope.launch {
            writingRepository.setPinned(writing.id, isPinned)
        }
    }

    fun moveToCollection(writing: WritingEntity, collectionId: Long?) {
        viewModelScope.launch {
            writingRepository.setCollection(writing.id, collectionId)
        }
    }

    fun setTheme(writing: WritingEntity, themeId: String?) {
        viewModelScope.launch { writingRepository.setTheme(writing.id, themeId) }
    }

    fun moveToTrash(writing: WritingEntity) {
        viewModelScope.launch { writingRepository.moveToTrash(writing.id) }
    }

    fun restoreFromTrash(writing: WritingEntity) {
        viewModelScope.launch {
            writingRepository.restoreFromTrash(writing.id)
        }
    }

    // --- Collections ------------------------------------------------------

    fun createCollection(
        name: String,
        description: String?,
        onCreated: (Long) -> Unit = {},
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            _message.value = "A shelf needs a name."
            return
        }
        viewModelScope.launch {
            try {
                val id = collectionRepository.create(trimmed, description)
                onCreated(id)
            } catch (e: Exception) {
                // Unique name index: the shelf already exists.
                _message.value =
                    "A collection named \u201C$trimmed\u201D already exists."
            }
        }
    }

    fun renameCollection(id: Long, name: String, description: String?) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            _message.value = "A shelf needs a name."
            return
        }
        viewModelScope.launch {
            try {
                collectionRepository.rename(id, trimmed, description)
            } catch (e: Exception) {
                _message.value =
                    "A collection named \u201C$trimmed\u201D already exists."
            }
        }
    }

    /**
     * Deleting a shelf un-shelves its writings (FK SET_NULL); the
     * pieces themselves are never deleted. If the deleted shelf was
     * the active filter, the filter clears with it.
     */
    fun deleteCollection(id: Long) {
        viewModelScope.launch {
            collectionRepository.delete(id)
            if (filters.value.collectionId == id) {
                filters.value = filters.value.copy(collectionId = null)
            }
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MS = 5_000L

        fun factory(
            container: AppContainer,
            initialCollectionId: Long? = null,
            initialTagId: Long? = null,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(LibraryViewModel::class.java)) {
                    "Unknown ViewModel class: $modelClass"
                }
                return LibraryViewModel(
                    writingRepository = container.writingRepository,
                    collectionRepository = container.collectionRepository,
                    tagRepository = container.tagRepository,
                    appPreferences = container.appPreferences,
                    initialCollectionId = initialCollectionId,
                    initialTagId = initialTagId,
                ) as T
            }
        }
    }
}
