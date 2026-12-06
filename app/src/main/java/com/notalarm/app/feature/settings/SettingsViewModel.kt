package com.notalarm.app.feature.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.notalarm.app.core.backup.LocalBackupManager
import com.notalarm.app.core.datastore.ClockFaceStyle
import com.notalarm.app.core.datastore.NotesLayout
import com.notalarm.app.core.datastore.ObsidianAccent
import com.notalarm.app.core.datastore.ShapeStyle
import com.notalarm.app.core.datastore.ThemeMode
import com.notalarm.app.core.datastore.ThemePreset
import com.notalarm.app.core.datastore.UserPreferences
import com.notalarm.app.core.datastore.UserPreferencesRepository
import com.notalarm.app.core.model.DismissChallengeType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BackupUiState(
    val isWorking: Boolean = false,
    val statusMessage: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val localBackupManager: LocalBackupManager
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences()
        )

    private val _backupState = MutableStateFlow(BackupUiState())
    val backupState: StateFlow<BackupUiState> = _backupState.asStateFlow()

    fun setThemePreset(preset: ThemePreset) {
        viewModelScope.launch { preferencesRepository.setThemePreset(preset) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setObsidianAccent(accent: ObsidianAccent) {
        viewModelScope.launch { preferencesRepository.setObsidianAccent(accent) }
    }

    fun setShapeStyle(style: ShapeStyle) {
        viewModelScope.launch { preferencesRepository.setShapeStyle(style) }
    }

    fun setClockFaceStyle(style: ClockFaceStyle) {
        viewModelScope.launch { preferencesRepository.setClockFaceStyle(style) }
    }

    fun setNotesLayout(layout: NotesLayout) {
        viewModelScope.launch { preferencesRepository.setNotesLayout(layout) }
    }

    fun setDefaultChallengeType(type: DismissChallengeType) {
        viewModelScope.launch { preferencesRepository.setDefaultChallengeType(type) }
    }

    fun setDefaultSnoozeMinutes(minutes: Int) {
        viewModelScope.launch { preferencesRepository.setDefaultSnoozeMinutes(minutes) }
    }

    fun setDefaultFadeInSeconds(seconds: Int) {
        viewModelScope.launch { preferencesRepository.setDefaultFadeInSeconds(seconds) }
    }

    fun exportBackup(destinationUri: Uri) {
        viewModelScope.launch {
            _backupState.value = BackupUiState(isWorking = true)
            runCatching { localBackupManager.exportToZip(destinationUri) }
                .onSuccess { summary ->
                    _backupState.value = BackupUiState(
                        isWorking = false,
                        statusMessage = "Yedek kaydedildi: ${summary.notesCount} not, ${summary.alarmsCount} alarm, ${summary.routinesCount} rutin, ${summary.mediaCount} medya."
                    )
                }
                .onFailure { err ->
                    _backupState.value = BackupUiState(
                        isWorking = false,
                        statusMessage = "Yedekleme başarısız: ${err.localizedMessage ?: "Bilinmeyen hata"}"
                    )
                }
        }
    }

    fun importBackup(sourceUri: Uri) {
        viewModelScope.launch {
            _backupState.value = BackupUiState(isWorking = true)
            runCatching { localBackupManager.importFromZip(sourceUri) }
                .onSuccess { summary ->
                    _backupState.value = BackupUiState(
                        isWorking = false,
                        statusMessage = "Geri yükleme tamamlandı: ${summary.notesCount} not, ${summary.alarmsCount} alarm, ${summary.routinesCount} rutin."
                    )
                }
                .onFailure { err ->
                    _backupState.value = BackupUiState(
                        isWorking = false,
                        statusMessage = "Geri yükleme başarısız: ${err.localizedMessage ?: "Geçersiz yedek dosyası"}"
                    )
                }
        }
    }

    fun clearBackupMessage() {
        _backupState.value = _backupState.value.copy(statusMessage = null)
    }
}
