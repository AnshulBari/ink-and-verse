package me.anshulbari.inkandverse.ui.navigation

/**
 * Every destination in the app, named in one place. Four top-level
 * destinations live in the bottom bar (Home, Library, Fragments,
 * Archive); everything else is pushed on top of them and hides the bar.
 * Settings is reached from the Home gear, Search from the Home and
 * Library icons — neither earns a tab (see docs/UI_UX_SPEC.md).
 */
object Routes {
    const val HOME = "home"
    const val LIBRARY = "library?collectionId={collectionId}&tagId={tagId}"
    const val FRAGMENTS = "fragments?fragmentId={fragmentId}"
    const val ARCHIVE = "archive"

    const val SEARCH = "search"
    const val SETTINGS = "settings"
    const val THEME_GALLERY = "settings/appearance"
    const val TRASH = "settings/trash"
    const val EDITOR = "editor/{writingId}"
    const val READING = "reading/{writingId}"

    const val ARG_COLLECTION_ID = "collectionId"
    const val ARG_TAG_ID = "tagId"
    const val ARG_FRAGMENT_ID = "fragmentId"
    const val ARG_WRITING_ID = "writingId"

    /** Sentinels for "no filter" in the Library route. */
    const val NO_COLLECTION = -1L
    const val NO_TAG = -1L
    const val NO_FRAGMENT = -1L

    val topLevel: List<String> = listOf(HOME, LIBRARY, FRAGMENTS, ARCHIVE)

    fun library(collectionId: Long? = null, tagId: Long? = null): String =
        "library?collectionId=${collectionId ?: NO_COLLECTION}" +
            "&tagId=${tagId ?: NO_TAG}"

    fun fragments(fragmentId: Long? = null): String =
        "fragments?fragmentId=${fragmentId ?: NO_FRAGMENT}"

    fun editor(writingId: Long): String = "editor/$writingId"

    fun reading(writingId: Long): String = "reading/$writingId"

    /** True when [route] is one of the four bottom-bar destinations. */
    fun isTopLevel(route: String?): Boolean = route in topLevel
}
