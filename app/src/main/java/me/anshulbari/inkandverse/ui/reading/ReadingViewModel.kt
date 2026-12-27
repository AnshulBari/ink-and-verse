package me.anshulbari.inkandverse.ui.reading

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.anshulbari.inkandverse.data.AppContainer
import me.anshulbari.inkandverse.data.AppPreferences
import me.anshulbari.inkandverse.data.RememberedLineRepository
import me.anshulbari.inkandverse.data.ReadingPreferences
import me.anshulbari.inkandverse.data.TextAlignment
import me.anshulbari.inkandverse.data.WritingRepository
import me.anshulbari.inkandverse.ui.theme.LiteraryTheme

/**
 * Everything Reading mode renders. [temporaryThemeId] is the heart of
 * the screen's promise: it re-skins this session only, lives solely in
 * this state, and is discarded when the screen leaves — the writing's
 * saved [themeId] is never touched from here.
 */
data class ReadingUiState(
    val isLoading: Boolean = true,
    val notFound: Boolean = false,
    val title: String = "",
    val subtitle: String? = null,
    val body: String = "",
    val typeLabel: String = "",
    val isFavorite: Boolean = false,
    /** The writing's saved theme; null follows the app theme. */
    val themeId: String? = null,
    /** For this reading only; null means no temporary override. */
    val temporaryThemeId: String? = null,
    val preferences: ReadingPreferences = ReadingPreferences(),
    /** Lines of this piece already in Lines I Want to Remember. */
    val rememberedLines: Set<String> = emptySet(),
) {
    val displayTitle: String get() = title.ifBlank { "Untitled" }
    val hasTemporaryTheme: Boolean get() = temporaryThemeId != null
}

class ReadingViewModel(
    private val writingId: Long,
    private val writingRepository: WritingRepository,
    private val appPreferences: AppPreferences,
    private val rememberedLineRepository: RememberedLineRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReadingUiState())
    val uiState: StateFlow<ReadingUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            writingRepository.observeWriting(writingId).collect { writing ->
                if (writing == null || writing.deletedAt != null) {
                    _uiState.update { it.copy(isLoading = false, notFound = true) }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            notFound = false,
                            title = writing.title,
                            subtitle = writing.subtitle,
                            body = writing.body,
                            typeLabel = writing.typeLabel,
                            isFavorite = writing.isFavorite,
                            themeId = writing.themeId,
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            rememberedLineRepository.observeLinesForWriting(writingId)
                .collect { lines ->
                    _uiState.update {
                        it.copy(
                            rememberedLines =
                                lines.map { line -> line.lineText }.toSet(),
                        )
                    }
                }
        }
        viewModelScope.launch {
            appPreferences.reading.collect { prefs ->
                _uiState.update { it.copy(preferences = prefs) }
            }
        }
    }

    /** Re-skin this reading only. Nothing is persisted. */
    fun setTemporaryTheme(theme: LiteraryTheme) {
        _uiState.update { it.copy(temporaryThemeId = theme.id) }
    }

    /** Back to the writing's saved theme (or the app theme). */
    fun clearTemporaryTheme() {
        _uiState.update { it.copy(temporaryThemeId = null) }
    }

    /** Keep a line of this piece in Lines I Want to Remember. */
    fun rememberLine(line: String) {
        viewModelScope.launch {
            rememberedLineRepository.remember(writingId, line)
        }
    }

    fun toggleFavorite() {
        val next = !_uiState.value.isFavorite
        _uiState.update { it.copy(isFavorite = next) }
        viewModelScope.launch { writingRepository.setFavorite(writingId, next) }
    }

    // Typography persists across readings (it is a reading preference,
    // not part of the piece); values are clamped by AppPreferences.

    fun setFontSize(sp: Float) {
        viewModelScope.launch { appPreferences.setReadingFontSize(sp) }
    }

    fun setLineSpacing(spacing: Float) {
        viewModelScope.launch { appPreferences.setReadingLineSpacing(spacing) }
    }

    fun setParagraphSpacing(spacing: Float) {
        viewModelScope.launch { appPreferences.setReadingParagraphSpacing(spacing) }
    }

    fun setAlignment(alignment: TextAlignment) {
        viewModelScope.launch { appPreferences.setReadingAlignment(alignment) }
    }

    companion object {
        fun factory(
            container: AppContainer,
            writingId: Long,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(ReadingViewModel::class.java)) {
                    "Unknown ViewModel class: $modelClass"
                }
                return ReadingViewModel(
                    writingId = writingId,
                    writingRepository = container.writingRepository,
                    appPreferences = container.appPreferences,
                    rememberedLineRepository =
                        container.rememberedLineRepository,
                ) as T
            }
        }
    }
}
