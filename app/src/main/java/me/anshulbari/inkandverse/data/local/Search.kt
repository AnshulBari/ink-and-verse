package me.anshulbari.inkandverse.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.FtsOptions
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import me.anshulbari.inkandverse.data.TextFolding

/**
 * Full-text index over writing titles and bodies. Content-entity FTS4:
 * Room keeps the index in step with the writings table via triggers, so
 * autosave can never leave search stale. Trashed pieces stay indexed
 * but are filtered out at query time, which makes restore instant.
 * Diacritic folding is done by the folded shadow column (see
 * TextFolding), not left to tokenizer differences between SQLite builds.
 */
@Fts4(
    contentEntity = WritingEntity::class,
    tokenizer = FtsOptions.TOKENIZER_UNICODE61,
)
@Entity(tableName = "writings_fts")
data class WritingFts(
    val title: String,
    val subtitle: String?,
    val description: String?,
    val body: String,
    val foldedSearchText: String,
)

@Fts4(
    contentEntity = FragmentEntity::class,
    tokenizer = FtsOptions.TOKENIZER_UNICODE61,
)
@Entity(tableName = "fragments_fts")
data class FragmentFts(
    val text: String,
    val foldedText: String,
)

data class WritingSearchResult(
    @Embedded val writing: WritingEntity,
    /** Match context with [MATCH_START]/[MATCH_END] around hits. */
    val snippet: String,
)

data class FragmentSearchResult(
    @Embedded val fragment: FragmentEntity,
    val snippet: String,
)

const val MATCH_START = ""
const val MATCH_END = ""

@Dao
interface SearchDao {

    @Query(
        """
        SELECT w.*, snippet(writings_fts, '$MATCH_START', '$MATCH_END', '…', -1, 24)
            AS snippet
        FROM writings_fts
        INNER JOIN writings w ON w.id = writings_fts.rowid
        WHERE writings_fts MATCH :query AND w.deletedAt IS NULL
        ORDER BY w.updatedAt DESC
        LIMIT :limit
        """,
    )
    fun searchWritings(query: String, limit: Int = 50): Flow<List<WritingSearchResult>>

    @Query(
        """
        SELECT f.*, snippet(fragments_fts, '$MATCH_START', '$MATCH_END', '…', -1, 24)
            AS snippet
        FROM fragments_fts
        INNER JOIN fragments f ON f.id = fragments_fts.rowid
        WHERE fragments_fts MATCH :query AND f.deletedAt IS NULL
        ORDER BY f.createdAt DESC
        LIMIT :limit
        """,
    )
    fun searchFragments(query: String, limit: Int = 50): Flow<List<FragmentSearchResult>>

    /** Tag and collection names are short: a folded LIKE is enough. */
    @Query(
        "SELECT * FROM tags WHERE normalizedName LIKE '%' || :term || '%' " +
            "ORDER BY name COLLATE NOCASE ASC LIMIT :limit",
    )
    fun searchTags(term: String, limit: Int = 20): Flow<List<TagEntity>>

    @Query(
        "SELECT * FROM collections WHERE name LIKE '%' || :term || '%' " +
            "ORDER BY sortOrder ASC, name COLLATE NOCASE ASC LIMIT :limit",
    )
    fun searchCollections(term: String, limit: Int = 20): Flow<List<CollectionEntity>>
}

/**
 * Turns what the writer typed into a safe FTS4 MATCH expression: plain
 * words, AND by default, prefix-matched so results narrow as they type.
 * Anything that could be FTS syntax (quotes, operators, parentheses) is
 * stripped rather than interpreted — there are no operators to learn,
 * and a stray quote must never crash search.
 */
object FtsQuery {

    fun fromUserInput(raw: String): String? {
        val terms = TextFolding.fold(raw)
            .split(Regex("\\s+"))
            .map { term -> term.filter { it.isLetterOrDigit() } }
            .filter { it.isNotEmpty() }
        if (terms.isEmpty()) return null
        return terms.joinToString(" ") { term -> "$term*" }
    }

    /** The folded term for tag/collection LIKE searches. */
    fun likeTerm(raw: String): String = TagNames.normalize(raw)
}
