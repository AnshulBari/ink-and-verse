package me.anshulbari.inkandverse.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import me.anshulbari.inkandverse.data.local.CollectionEntity
import me.anshulbari.inkandverse.data.local.FragmentSearchResult
import me.anshulbari.inkandverse.data.local.FtsQuery
import me.anshulbari.inkandverse.data.local.SearchDao
import me.anshulbari.inkandverse.data.local.TagEntity
import me.anshulbari.inkandverse.data.local.WritingSearchResult

/** Unified search results, grouped as the spec lays them out. */
data class SearchResults(
    val writings: List<WritingSearchResult> = emptyList(),
    val fragments: List<FragmentSearchResult> = emptyList(),
    val tags: List<TagEntity> = emptyList(),
    val collections: List<CollectionEntity> = emptyList(),
) {
    val isEmpty: Boolean
        get() = writings.isEmpty() && fragments.isEmpty() &&
            tags.isEmpty() && collections.isEmpty()
}

class SearchRepository(private val searchDao: SearchDao) {

    fun search(rawQuery: String): Flow<SearchResults> {
        val ftsQuery = FtsQuery.fromUserInput(rawQuery)
            ?: return flowOf(SearchResults())
        val likeTerm = FtsQuery.likeTerm(rawQuery)
        return combine(
            searchDao.searchWritings(ftsQuery),
            searchDao.searchFragments(ftsQuery),
            searchDao.searchTags(likeTerm),
            searchDao.searchCollections(likeTerm),
        ) { writings, fragments, tags, collections ->
            SearchResults(writings, fragments, tags, collections)
        }
    }
}
