package me.anshulbari.inkandverse.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import me.anshulbari.inkandverse.ui.theme.LiteraryThemes
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ThemePreferencesTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun preferences(): ThemePreferences {
        val file = File(tempFolder.root, "preferences.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(produceFile = { file })
        return ThemePreferences(dataStore)
    }

    @Test
    fun `default theme until a choice is stored`() = runBlocking {
        assertEquals(LiteraryThemes.default, preferences().appTheme.first())
    }

    @Test
    fun `chosen theme persists`() = runBlocking {
        val preferences = preferences()
        preferences.setAppTheme(LiteraryThemes.Monsoon)
        assertEquals(LiteraryThemes.Monsoon, preferences.appTheme.first())
    }

    @Test
    fun `reset returns to the default theme`() = runBlocking {
        val preferences = preferences()
        preferences.setAppTheme(LiteraryThemes.Midnight)
        preferences.resetAppTheme()
        assertEquals(LiteraryThemes.default, preferences.appTheme.first())
    }
}
