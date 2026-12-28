package me.anshulbari.inkandverse.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import me.anshulbari.inkandverse.data.local.LibrarySort
import me.anshulbari.inkandverse.data.local.WritingType

enum class TextAlignment { START, CENTER }

enum class LibraryViewMode { LIST, GRID }

/** What tapping a piece in the Library opens. */
enum class OpenTapDefault { BY_STATUS, EDITOR, READING }

data class EditorPreferences(
    val defaultType: WritingType = WritingType.POEM,
    val fontSizeSp: Float = 18f,
    val lineSpacing: Float = 1.6f,
    val alignment: TextAlignment = TextAlignment.START,
    val showWordCount: Boolean = true,
    val openTapDefault: OpenTapDefault = OpenTapDefault.BY_STATUS,
)

data class ReadingPreferences(
    val fontSizeSp: Float = 19f,
    val lineSpacing: Float = 1.7f,
    val paragraphSpacing: Float = 1.0f,
    val alignment: TextAlignment = TextAlignment.START,
)

/**
 * Non-theme preferences, grouped as Settings will present them. Every
 * value has a sane default and is clamped on write, so a corrupt or
 * out-of-range stored value can never produce an unusable editor.
 */
class AppPreferences(private val dataStore: DataStore<Preferences>) {

    constructor(context: Context) : this(context.applicationContext.inkVerseDataStore)

    private val data: Flow<Preferences> = dataStore.data.catch { exception ->
        if (exception is IOException) emit(emptyPreferences()) else throw exception
    }

    val editor: Flow<EditorPreferences> = data.map { prefs ->
        EditorPreferences(
            defaultType = enumOrDefault(prefs[EDITOR_DEFAULT_TYPE], WritingType.POEM),
            fontSizeSp = (prefs[EDITOR_FONT_SIZE] ?: 18f)
                .coerceIn(MIN_FONT_SIZE, MAX_FONT_SIZE),
            lineSpacing = (prefs[EDITOR_LINE_SPACING] ?: 1.6f)
                .coerceIn(MIN_LINE_SPACING, MAX_LINE_SPACING),
            alignment = enumOrDefault(prefs[EDITOR_ALIGNMENT], TextAlignment.START),
            showWordCount = prefs[EDITOR_SHOW_WORD_COUNT] ?: true,
            openTapDefault = enumOrDefault(
                prefs[OPEN_TAP_DEFAULT],
                OpenTapDefault.BY_STATUS,
            ),
        )
    }

    val reading: Flow<ReadingPreferences> = data.map { prefs ->
        ReadingPreferences(
            fontSizeSp = (prefs[READING_FONT_SIZE] ?: 19f)
                .coerceIn(MIN_FONT_SIZE, MAX_FONT_SIZE),
            lineSpacing = (prefs[READING_LINE_SPACING] ?: 1.7f)
                .coerceIn(MIN_LINE_SPACING, MAX_LINE_SPACING),
            paragraphSpacing = (prefs[READING_PARAGRAPH_SPACING] ?: 1.0f)
                .coerceIn(0.5f, 2.5f),
            alignment = enumOrDefault(prefs[READING_ALIGNMENT], TextAlignment.START),
        )
    }

    val reduceMotion: Flow<Boolean> = data.map { it[REDUCE_MOTION] ?: false }

    val appLock: Flow<AppLockPreferences> = data.map { prefs ->
        AppLockPreferences(
            enabled = prefs[APP_LOCK_ENABLED] ?: false,
            timeout = enumOrDefault(
                prefs[APP_LOCK_TIMEOUT],
                AutoLockTimeout.ONE_MINUTE,
            ),
        )
    }

    val libraryViewMode: Flow<LibraryViewMode> = data.map {
        enumOrDefault(it[LIBRARY_VIEW_MODE], LibraryViewMode.LIST)
    }

    val librarySort: Flow<LibrarySort> = data.map {
        enumOrDefault(it[LIBRARY_SORT], LibrarySort.RECENTLY_MODIFIED)
    }

    /** Most recent first, capped; shown before typing in Search. */
    val recentSearches: Flow<List<String>> = data.map { prefs ->
        (prefs[RECENT_SEARCHES] ?: emptySet())
            .sortedByDescending { entry ->
                entry.substringBefore('\t').toLongOrNull() ?: 0L
            }
            .map { it.substringAfter('\t') }
    }

    suspend fun setEditorDefaultType(type: WritingType) =
        edit { it[EDITOR_DEFAULT_TYPE] = type.name }

    suspend fun setEditorFontSize(sp: Float) =
        edit { it[EDITOR_FONT_SIZE] = sp.coerceIn(MIN_FONT_SIZE, MAX_FONT_SIZE) }

    suspend fun setEditorLineSpacing(spacing: Float) =
        edit {
            it[EDITOR_LINE_SPACING] =
                spacing.coerceIn(MIN_LINE_SPACING, MAX_LINE_SPACING)
        }

    suspend fun setEditorAlignment(alignment: TextAlignment) =
        edit { it[EDITOR_ALIGNMENT] = alignment.name }

    suspend fun setShowWordCount(show: Boolean) =
        edit { it[EDITOR_SHOW_WORD_COUNT] = show }

    suspend fun setOpenTapDefault(value: OpenTapDefault) =
        edit { it[OPEN_TAP_DEFAULT] = value.name }

    suspend fun setReadingFontSize(sp: Float) =
        edit { it[READING_FONT_SIZE] = sp.coerceIn(MIN_FONT_SIZE, MAX_FONT_SIZE) }

    suspend fun setReadingLineSpacing(spacing: Float) =
        edit {
            it[READING_LINE_SPACING] =
                spacing.coerceIn(MIN_LINE_SPACING, MAX_LINE_SPACING)
        }

    suspend fun setReadingParagraphSpacing(spacing: Float) =
        edit { it[READING_PARAGRAPH_SPACING] = spacing.coerceIn(0.5f, 2.5f) }

    suspend fun setReadingAlignment(alignment: TextAlignment) =
        edit { it[READING_ALIGNMENT] = alignment.name }

    suspend fun setReduceMotion(reduce: Boolean) =
        edit { it[REDUCE_MOTION] = reduce }

    suspend fun setAppLockEnabled(enabled: Boolean) =
        edit { it[APP_LOCK_ENABLED] = enabled }

    suspend fun setAutoLockTimeout(timeout: AutoLockTimeout) =
        edit { it[APP_LOCK_TIMEOUT] = timeout.name }

    suspend fun setLibraryViewMode(mode: LibraryViewMode) =
        edit { it[LIBRARY_VIEW_MODE] = mode.name }

    suspend fun setLibrarySort(sort: LibrarySort) =
        edit { it[LIBRARY_SORT] = sort.name }

    suspend fun recordSearch(query: String, nowMillis: Long = System.currentTimeMillis()) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        dataStore.edit { prefs ->
            val existing = (prefs[RECENT_SEARCHES] ?: emptySet())
                .filter { it.substringAfter('\t') != trimmed }
                .sortedByDescending {
                    it.substringBefore('\t').toLongOrNull() ?: 0L
                }
                .take(MAX_RECENT_SEARCHES - 1)
            prefs[RECENT_SEARCHES] =
                (existing + "$nowMillis\t$trimmed").toSet()
        }
    }

    suspend fun clearRecentSearches() =
        edit { it.remove(RECENT_SEARCHES) }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        dataStore.edit(block)
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(
        stored: String?,
        default: T,
    ): T = enumValues<T>().firstOrNull { it.name == stored } ?: default

    companion object {
        const val MIN_FONT_SIZE = 14f
        const val MAX_FONT_SIZE = 28f
        const val MIN_LINE_SPACING = 1.2f
        const val MAX_LINE_SPACING = 2.2f
        const val MAX_RECENT_SEARCHES = 10

        private val EDITOR_DEFAULT_TYPE = stringPreferencesKey("editor_default_type")
        private val EDITOR_FONT_SIZE = floatPreferencesKey("editor_font_size_sp")
        private val EDITOR_LINE_SPACING = floatPreferencesKey("editor_line_spacing")
        private val EDITOR_ALIGNMENT = stringPreferencesKey("editor_alignment")
        private val EDITOR_SHOW_WORD_COUNT =
            booleanPreferencesKey("editor_show_word_count")
        private val OPEN_TAP_DEFAULT = stringPreferencesKey("open_tap_default")
        private val READING_FONT_SIZE = floatPreferencesKey("reading_font_size_sp")
        private val READING_LINE_SPACING =
            floatPreferencesKey("reading_line_spacing")
        private val READING_PARAGRAPH_SPACING =
            floatPreferencesKey("reading_paragraph_spacing")
        private val READING_ALIGNMENT = stringPreferencesKey("reading_alignment")
        private val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        private val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        private val APP_LOCK_TIMEOUT = stringPreferencesKey("app_lock_timeout")
        private val LIBRARY_VIEW_MODE = stringPreferencesKey("library_view_mode")
        private val LIBRARY_SORT = stringPreferencesKey("library_sort")
        private val RECENT_SEARCHES = stringSetPreferencesKey("recent_searches")
    }
}
