package me.anshulbari.inkandverse.ui.settings

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.anshulbari.inkandverse.data.AppContainer
import me.anshulbari.inkandverse.data.AppLockPreferences
import me.anshulbari.inkandverse.data.AutoLockTimeout
import me.anshulbari.inkandverse.data.EditorPreferences
import me.anshulbari.inkandverse.data.OpenTapDefault
import me.anshulbari.inkandverse.data.ReadingPreferences
import me.anshulbari.inkandverse.data.TextAlignment
import me.anshulbari.inkandverse.data.backup.BackupArchive
import me.anshulbari.inkandverse.data.backup.BackupData
import me.anshulbari.inkandverse.data.backup.BackupFormat
import me.anshulbari.inkandverse.data.backup.BackupFormatException
import me.anshulbari.inkandverse.data.backup.RestoreMode
import me.anshulbari.inkandverse.data.local.InkVerseDatabase
import me.anshulbari.inkandverse.data.importing.WritingImport
import me.anshulbari.inkandverse.data.local.WritingType

/** Everything Settings renders, from the one preferences store. */
data class SettingsUiState(
    val editor: EditorPreferences = EditorPreferences(),
    val reading: ReadingPreferences = ReadingPreferences(),
    val reduceMotion: Boolean = false,
    val appLock: AppLockPreferences = AppLockPreferences(),
    val storage: StorageInfo = StorageInfo(),
    val backup: BackupUiState = BackupUiState(),
    val importing: ImportUiState = ImportUiState(),
)

/** A validated backup waiting for the merge/replace choice. */
data class PendingRestore(
    val exportedAt: Long,
    val writings: Int,
    val trashed: Int,
    val fragments: Int,
    val collections: Int,
    val rememberedLines: Int,
)

/** Import progress and the last outcome, shown in Settings. */
data class ImportUiState(
    val busy: Boolean = false,
    val message: String? = null,
)

/** Backup/restore progress and the last outcome, shown in Settings. */
data class BackupUiState(
    val busy: Boolean = false,
    val message: String? = null,
    val pendingRestore: PendingRestore? = null,
)

class SettingsViewModel(
    private val container: AppContainer,
    appContext: Context,
) : ViewModel() {

    private val preferences = container.appPreferences
    private val databaseFile: File =
        appContext.getDatabasePath(InkVerseDatabase.NAME)
    private val databaseBytes = MutableStateFlow(databaseSizeBytes())

    private val backupState = MutableStateFlow(BackupUiState())
    private val importState = MutableStateFlow(ImportUiState())
    private var pendingBackup: BackupData? = null

    val uiState: StateFlow<SettingsUiState> = combine(
        combine(
            preferences.editor,
            preferences.reading,
            preferences.reduceMotion,
            preferences.appLock,
            storageFlow(),
        ) { editor, reading, reduceMotion, appLock, storage ->
            SettingsUiState(editor, reading, reduceMotion, appLock, storage)
        },
        backupState,
        importState,
    ) { base, backup, importing ->
        base.copy(backup = backup, importing = importing)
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

    // -- Backup & restore ----------------------------------------------
    // The system picker chooses where files live; the app itself
    // never writes outside its private space unasked.

    fun saveBackup(context: Context, uri: Uri, zip: Boolean) {
        if (backupState.value.busy) return
        backupState.value = BackupUiState(busy = true)
        viewModelScope.launch {
            val result = runCatching {
                val backup = container.backupRepository.createBackup()
                val bytes = if (zip) {
                    BackupArchive.createZip(backup)
                } else {
                    BackupFormat.encode(backup).toByteArray(Charsets.UTF_8)
                }
                withContext(Dispatchers.IO) {
                    val stream = context.contentResolver
                        .openOutputStream(uri, "wt")
                        ?: error("The chosen location could not be opened.")
                    stream.use { it.write(bytes) }
                }
                backup
            }
            backupState.value = result.fold(
                onSuccess = { backup ->
                    refreshStorageSize()
                    BackupUiState(
                        message = "Backup saved: " +
                            "${backup.writingCount} writings, " +
                            "${backup.fragments.size} fragments, " +
                            "${backup.collections.size} collections. " +
                            "Keep the file somewhere safe — it holds " +
                            "everything you have written here.",
                    )
                },
                onFailure = { error ->
                    BackupUiState(
                        message = "The backup could not be saved " +
                            "(${error.message ?: "unknown error"}).",
                    )
                },
            )
        }
    }

    /** Reads and validates a picked file; nothing is restored yet. */
    fun inspectRestore(context: Context, uri: Uri) {
        if (backupState.value.busy) return
        backupState.value = BackupUiState(busy = true)
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val stream = context.contentResolver
                        .openInputStream(uri)
                        ?: error("The chosen file could not be opened.")
                    stream.use { BackupArchive.readBackup(it) }
                }
            }
            backupState.value = result.fold(
                onSuccess = { backup ->
                    pendingBackup = backup
                    BackupUiState(
                        pendingRestore = PendingRestore(
                            exportedAt = backup.exportedAt,
                            writings = backup.writingCount,
                            trashed = backup.trashedCount,
                            fragments = backup.fragments
                                .count { it.deletedAt == null },
                            collections = backup.collections.size,
                            rememberedLines =
                                backup.rememberedLines.size,
                        ),
                    )
                },
                onFailure = { error ->
                    pendingBackup = null
                    BackupUiState(
                        message = (error as? BackupFormatException)
                            ?.message
                            ?: "That file could not be read as a " +
                            "backup (${error.message ?: "unknown error"}).",
                    )
                },
            )
        }
    }

    fun confirmRestore(mode: RestoreMode) {
        val backup = pendingBackup ?: return
        if (backupState.value.busy) return
        backupState.value = BackupUiState(busy = true)
        viewModelScope.launch {
            val result = runCatching {
                container.backupRepository.restore(backup, mode)
            }
            pendingBackup = null
            backupState.value = result.fold(
                onSuccess = { summary ->
                    refreshStorageSize()
                    BackupUiState(message = summary.describe(mode))
                },
                onFailure = { error ->
                    BackupUiState(
                        message = "Restore failed and nothing was " +
                            "changed (${error.message ?: "unknown error"}).",
                    )
                },
            )
        }
    }

    // -- Import ---------------------------------------------------------
    // Each picked file becomes one draft piece; a file that cannot be
    // read is counted and reported, never silently dropped.

    fun importFiles(context: Context, uris: List<Uri>) {
        if (importState.value.busy) return
        importState.value = ImportUiState(busy = true)
        viewModelScope.launch {
            var imported = 0
            var failed = 0
            var lastTitle: String? = null
            for (uri in uris) {
                val title = runCatching { importOne(context, uri) }
                    .getOrNull()
                if (title == null) {
                    failed++
                } else {
                    imported++
                    lastTitle = title
                }
            }
            refreshStorageSize()
            importState.value = ImportUiState(
                message = buildString {
                    when {
                        imported == 0 ->
                            append("Nothing was imported. ")
                        imported == 1 ->
                            append("Imported \u201C$lastTitle\u201D ")
                                .append("into the Library. ")
                        else ->
                            append("Imported $imported pieces ")
                                .append("into the Library. ")
                    }
                    if (failed > 0) {
                        append(
                            if (failed == 1) {
                                "1 file could not be read as text."
                            } else {
                                "$failed files could not be read as text."
                            },
                        )
                    }
                }.trim(),
            )
        }
    }

    /** Imports one file; returns its title, or null if unreadable. */
    private suspend fun importOne(context: Context, uri: Uri): String? {
        val (name, text) = withContext(Dispatchers.IO) {
            val displayName = context.contentResolver
                .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                } ?: "untitled.txt"
            val stream = context.contentResolver.openInputStream(uri)
                ?: error("The chosen file could not be opened.")
            val bytes = stream.use { input ->
                val buffer = ByteArray(MAX_IMPORT_BYTES + 1)
                var total = 0
                while (total < buffer.size) {
                    val read = input.read(buffer, total, buffer.size - total)
                    if (read < 0) break
                    total += read
                }
                if (total > MAX_IMPORT_BYTES) {
                    error("That file is too large to be one piece.")
                }
                buffer.copyOf(total)
            }
            displayName to String(bytes, Charsets.UTF_8)
        }
        val parsed = WritingImport.parse(name, text) ?: return null
        val collectionId = parsed.collectionName?.let {
            container.collectionRepository.findOrCreate(it)
        }
        val id = container.writingRepository.create(
            title = parsed.title,
            body = parsed.body,
            type = parsed.type,
            customTypeName = parsed.customTypeName,
            collectionId = collectionId,
            subtitle = parsed.subtitle,
            createdAt = parsed.createdAt,
        )
        if (parsed.tags.isNotEmpty()) {
            container.writingRepository.setTags(id, parsed.tags)
        }
        return parsed.title.ifBlank { "Untitled" }
    }

    fun dismissRestore() {
        pendingBackup = null
        if (!backupState.value.busy) backupState.value = BackupUiState()
    }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    companion object {
        /** One piece, not a library: 5 MB of text is a novel. */
        private const val MAX_IMPORT_BYTES = 5 * 1024 * 1024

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
