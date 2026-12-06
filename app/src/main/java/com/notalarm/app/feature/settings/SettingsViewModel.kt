package com.notalarm.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences()
        )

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
}
