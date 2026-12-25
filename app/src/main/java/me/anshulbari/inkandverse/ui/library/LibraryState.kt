package me.anshulbari.inkandverse.ui.library

import me.anshulbari.inkandverse.data.OpenTapDefault
import me.anshulbari.inkandverse.data.local.TagEntity
import me.anshulbari.inkandverse.data.local.WritingEntity
import me.anshulbari.inkandverse.data.local.WritingStatus
import me.anshulbari.inkandverse.data.local.WritingType

/**
 * The Library's quick-filter row. One chip is active at a time; each
 * chip is just a preset over the same axes the filter sheet edits —
 * type, status, favorite, pinned are independent and never conflated
 * ("Drafts" is a status filter, not a shelf).
 */
enum class LibraryCategory(
    val label: String,
    val type: WritingType? = null,
    val status: WritingStatus? = null,
    val favoritesOnly: Boolean = false,
    val pinnedOnly: Boolean = false,
) {
    ALL("All"),
    POEMS("Poems", type = WritingType.POEM),
    SHORT_STORIES("Short Stories", type = WritingType.SHORT_STORY),
    LONG_STORIES("Long Stories", type = WritingType.LONG_STORY),
    REFLECTIONS("Reflections", type = WritingType.REFLECTION),
    ESSAYS("Essays", type = WritingType.ESSAY),
    LETTERS("Letters", type = WritingType.LETTER),
    DRAFTS("Drafts", status = WritingStatus.DRAFT),
    FAVORITES("Favorites", favoritesOnly = true),
    PINNED("Pinned", pinnedOnly = true),
}

/**
 * The combinable filters from the sort/filter sheet. Null / false
 * means "not filtering on this axis". The collection also lives here:
 * tapping a shelf in the collections row sets [collectionId], and it
 * shows as a removable chip like every other active filter.
 */
data class LibraryFilters(
    val type: WritingType? = null,
    val status: WritingStatus? = null,
    val collectionId: Long? = null,
    val themeId: String? = null,
    val tagId: Long? = null,
    val favoritesOnly: Boolean = false,
) {
    val isEmpty: Boolean get() = this == LibraryFilters()

    val activeCount: Int
        get() = listOf(
            type != null,
            status != null,
            collectionId != null,
            themeId != null,
            tagId != null,
            favoritesOnly,
        ).count { it }
}

/** The one query the Library actually runs, category merged in. */
data class LibraryQuery(
    val type: WritingType? = null,
    val status: WritingStatus? = null,
    val collectionId: Long? = null,
    val themeId: String? = null,
    val tagId: Long? = null,
    val favoritesOnly: Boolean = false,
    val pinnedOnly: Boolean = false,
)

/**
 * Pure Library decisions, kept out of the screen so they are
 * unit-testable: how the category chip and the filter sheet merge,
 * chip counts, what a tap opens, pinned grouping, and the empty
 * state for every way the list can be empty.
 */
object LibraryLogic {

    /**
     * Sheet filters win on the axes they set; the category supplies
     * the rest. So "Poems" + status Completed shows completed poems,
     * while the sheet picking Essays replaces the Poems preset (the
     * category resets to All — see [categoryAfterFilterChange]).
     */
    fun effectiveQuery(
        category: LibraryCategory,
        filters: LibraryFilters,
    ): LibraryQuery = LibraryQuery(
        type = filters.type ?: category.type,
        status = filters.status ?: category.status,
        collectionId = filters.collectionId,
        themeId = filters.themeId,
        tagId = filters.tagId,
        favoritesOnly = filters.favoritesOnly || category.favoritesOnly,
        pinnedOnly = category.pinnedOnly,
    )

    /**
     * When the sheet sets an axis the active category also presets,
     * to a different value, the chip no longer describes the list —
     * fall back to All rather than showing two contradictory actives.
     * Axes the category does not preset combine freely.
     */
    fun categoryAfterFilterChange(
        category: LibraryCategory,
        filters: LibraryFilters,
    ): LibraryCategory {
        val typeClash = category.type != null && filters.type != null &&
            filters.type != category.type
        val statusClash = category.status != null && filters.status != null &&
            filters.status != category.status
        return if (typeClash || statusClash) {
            LibraryCategory.ALL
        } else {
            category
        }
    }

    /** Chip counts, from the unfiltered library. */
    fun countsByCategory(
        all: List<WritingEntity>,
    ): Map<LibraryCategory, Int> = LibraryCategory.entries.associateWith { category ->
        all.count { writing ->
            (category.type == null || writing.type == category.type) &&
                (category.status == null || writing.status == category.status) &&
                (!category.favoritesOnly || writing.isFavorite) &&
                (!category.pinnedOnly || writing.isPinned)
        }
    }

    enum class OpenTarget { EDITOR, READING }

    /**
     * What tapping a piece opens: the Settings preference, defaulting
     * to Editor for drafts and Reading for completed pieces.
     */
    fun openTarget(
        writing: WritingEntity,
        preference: OpenTapDefault,
    ): OpenTarget = when (preference) {
        OpenTapDefault.EDITOR -> OpenTarget.EDITOR
        OpenTapDefault.READING -> OpenTarget.READING
        OpenTapDefault.BY_STATUS ->
            if (writing.status == WritingStatus.DRAFT) {
                OpenTarget.EDITOR
            } else {
                OpenTarget.READING
            }
    }

    /**
     * Pinned pieces already sort first in the query; the screen shows
     * a quiet "Pinned" header only when both groups are present, so
     * an all-pinned or unpinned list stays headerless.
     */
    fun splitPinned(
        writings: List<WritingEntity>,
    ): Pair<List<WritingEntity>, List<WritingEntity>> =
        writings.partition { it.isPinned }

    fun showPinnedHeader(
        category: LibraryCategory,
        writings: List<WritingEntity>,
    ): Boolean {
        if (category == LibraryCategory.PINNED) return false
        val (pinned, rest) = splitPinned(writings)
        return pinned.isNotEmpty() && rest.isNotEmpty()
    }

    /** Entry tag chips: the first two, then "+n" for the remainder. */
    fun tagChips(tags: List<TagEntity>, max: Int = 2): List<String> {
        val shown = tags.take(max).map { it.name }
        val hidden = tags.size - shown.size
        return if (hidden > 0) shown + "+$hidden" else shown
    }

    enum class EmptyAction { NEW_WRITING, CLEAR_FILTERS }

    data class EmptyState(
        val message: String,
        val action: EmptyAction,
        val actionLabel: String,
        /** Type preset for New Writing, when the category names one. */
        val presetType: WritingType? = null,
    )

    /**
     * Never a blank screen: every empty list says why, with the
     * relevant next step — write the first one (type preset), or
     * clear the filters that hid everything.
     */
    fun emptyState(
        category: LibraryCategory,
        filters: LibraryFilters,
        totalPieces: Int,
        collectionName: String? = null,
    ): EmptyState = when {
        totalPieces == 0 -> EmptyState(
            message = "Nothing shelved yet. Your first piece will live here.",
            action = EmptyAction.NEW_WRITING,
            actionLabel = "New Writing",
            presetType = category.type,
        )
        filters.collectionId != null && filters.activeCount == 1 &&
            category == LibraryCategory.ALL -> EmptyState(
            message = "Nothing on the ${collectionName ?: "this"} shelf yet.",
            action = EmptyAction.NEW_WRITING,
            actionLabel = "Write something for this shelf",
        )
        !filters.isEmpty -> EmptyState(
            message = "Nothing matches these filters. " +
                "Your pieces are safe — they are just filtered out.",
            action = EmptyAction.CLEAR_FILTERS,
            actionLabel = "Clear filters",
        )
        else -> EmptyState(
            message = when (category) {
                LibraryCategory.ALL ->
                    "Nothing here yet."
                LibraryCategory.POEMS -> "No poems yet — write the first one."
                LibraryCategory.SHORT_STORIES ->
                    "No short stories yet — write the first one."
                LibraryCategory.LONG_STORIES ->
                    "No long stories yet — begin the first one."
                LibraryCategory.REFLECTIONS ->
                    "No reflections yet — write the first one."
                LibraryCategory.ESSAYS -> "No essays yet — write the first one."
                LibraryCategory.LETTERS -> "No letters yet — write the first one."
                LibraryCategory.DRAFTS ->
                    "No drafts in progress. Everything is finished, " +
                        "or nothing has begun."
                LibraryCategory.FAVORITES ->
                    "No favorites yet. Long-press a piece to keep it close."
                LibraryCategory.PINNED ->
                    "Nothing pinned. Pin a piece to keep it at the top."
            },
            action = EmptyAction.NEW_WRITING,
            actionLabel = "New Writing",
            presetType = category.type,
        )
    }
}
