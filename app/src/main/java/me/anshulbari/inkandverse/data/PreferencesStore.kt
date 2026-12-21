package me.anshulbari.inkandverse.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

/**
 * The one preferences file. Theme, editor, reading, and library
 * preferences all live here; writings themselves live in Room.
 */
internal val Context.inkVerseDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ink_and_verse_preferences",
)
