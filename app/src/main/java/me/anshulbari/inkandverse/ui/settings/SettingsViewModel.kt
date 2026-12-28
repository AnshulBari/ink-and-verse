package me.anshulbari.inkandverse.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.anshulbari.inkandverse.data.AppContainer
import me.anshulbari.inkandverse.data.AppLockPreferences
import me.anshulbari.inkandverse.data.AutoLockTimeout
import me.anshulbari.inkandverse.data.EditorPreferences
import me.anshulbari.inkandverse.data.OpenTapDefault
import me.anshulbari.inkandverse.data.ReadingPreferences
import me.anshulbari.inkandverse.data.TextAlignment
import me.anshulbari.inkandverse.data.local.InkVerseDatabase
import me.anshulbari.inkandverse.data.local.WritingType

/** Everything Settings renders, from the one preferences store. */
data class SettingsUiState(
    val editor: EditorPreferences = EditorPreferences(),
    val reading: ReadingPreferences = ReadingPreferences(),
    val reduceMotion: Boolean = false,
    val appLock: AppLockPreferences = AppLockPreferences(),
    val storage: StorageInfo = StorageInfo(),
)

class SettingsViewModel(
    private val container: AppContainer,
    appContext: Context,
) : ViewModel() {

    private val preferences = container.appPreferences
    private val databaseFile: File =
        appContext.getDatabasePath(InkVerseDatabase.NAME)
    private val databaseBytes = MutableStateFlow(databaseSizeBytes())

    val uiState: StateFlow<SettingsUiState> = combine(
        preferences.editor,
        preferences.reading,
        preferences.reduceMotion,
        preferences.appLock,
        storageFlow(),
    ) { editor, reading, reduceMotion, appLock, storage ->
        SettingsUiState(editor, reading, reduceMotion, appLock, storage)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    private fun storageFlow() = combine(
        container.database.writingDao().observeCount(),
        container.database.writingDao().observeTotalWords(),
        container.database.fragmentDao().observeCount(),
        container.database.collectionDao().observeAll().map { it.size },
        databaseBytes,
    ) { writings, words, fragments, collections, bytes ->
        StorageInfo(
            writings = writings,
            fragments = fragments,
            collections = collections,
            totalWords = words,
            databaseBytes = bytes,
        )
    }

    /** The database file plus its WAL sidecars, as they are now. */
    fun refreshStorageSize() {
        databaseBytes.value = databaseSizeBytes()
    }

    private fun databaseSizeBytes(): Long = listOf(
        databaseFile,
        File(databaseFile.path + "-wal"),
        File(databaseFile.path + "-shm"),
    ).sumOf { if (it.exists()) it.length() else 0L }

    fun setReduceMotion(reduce: Boolean) = launch {
        preferences.setReduceMotion(reduce)
    }

    fun setEditorDefaultType(type: WritingType) = launch {
        preferences.setEditorDefaultType(type)
    }

    fun setEditorFontSize(sp: Float) = launch {
        preferences.setEditorFontSize(sp)
    }

    fun setEditorLineSpacing(spacing: Float) = launch {
        preferences.setEditorLineSpacing(spacing)
    }

    fun setEditorAlignment(alignment: TextAlignment) = launch {
        preferences.setEditorAlignment(alignment)
    }

    fun setShowWordCount(show: Boolean) = launch {
        preferences.setShowWordCount(show)
    }

    fun setOpenTapDefault(value: OpenTapDefault) = launch {
        preferences.setOpenTapDefault(value)
    }

    fun setReadingFontSize(sp: Float) = launch {
        preferences.setReadingFontSize(sp)
    }

    fun setReadingLineSpacing(spacing: Float) = launch {
        preferences.setReadingLineSpacing(spacing)
    }

    fun setReadingParagraphSpacing(spacing: Float) = launch {
        preferences.setReadingParagraphSpacing(spacing)
    }

    fun setReadingAlignment(alignment: TextAlignment) = launch {
        preferences.setReadingAlignment(alignment)
    }

    fun setAppLockEnabled(enabled: Boolean) = launch {
        preferences.setAppLockEnabled(enabled)
    }

    fun setAutoLockTimeout(timeout: AutoLockTimeout) = launch {
        preferences.setAutoLockTimeout(timeout)
    }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    companion object {
        fun factory(
            container: AppContainer,
            context: Context,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                SettingsViewModel(
                    container,
                    context.applicationContext,
                ) as T
        }
    }
}
