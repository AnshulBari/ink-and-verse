package me.anshulbari.inkandverse.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import me.anshulbari.inkandverse.ui.theme.LiteraryTheme
import me.anshulbari.inkandverse.ui.theme.LiteraryThemes

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ink_and_verse_preferences",
)

/**
 * Persisted appearance choices. The app theme lives here; per-writing
 * themes live on the writing row in Room (data-layer milestone), and the
 * temporary reading theme is never persisted at all.
 */
class ThemePreferences(private val dataStore: DataStore<Preferences>) {

    constructor(context: Context) : this(context.applicationContext.dataStore)

    /**
     * The chosen app theme. Emits the default until a choice is stored,
     * and falls back to the default if the stored id is unknown or the
     * preferences file is unreadable — a theme problem must never keep
     * the writer out of their own library.
     */
    val appTheme: Flow<LiteraryTheme> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences -> LiteraryThemes.byId(preferences[APP_THEME_ID]) }

    suspend fun setAppTheme(theme: LiteraryTheme) {
        dataStore.edit { preferences -> preferences[APP_THEME_ID] = theme.id }
    }

    suspend fun resetAppTheme() {
        dataStore.edit { preferences -> preferences.remove(APP_THEME_ID) }
    }

    private companion object {
        val APP_THEME_ID = stringPreferencesKey("app_theme_id")
    }
}
