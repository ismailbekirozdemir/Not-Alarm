package com.notalarm.app.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.notalarm.app.core.model.DismissChallengeType
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "notalarm_preferences"
)

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    val preferences: Flow<UserPreferences> = context.userPreferencesDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs -> mapPreferences(prefs) }

    suspend fun setThemePreset(preset: ThemePreset) {
        context.userPreferencesDataStore.edit { it[Keys.THEME_PRESET] = preset.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.userPreferencesDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setObsidianAccent(accent: ObsidianAccent) {
        context.userPreferencesDataStore.edit { it[Keys.OBSIDIAN_ACCENT] = accent.name }
    }

    suspend fun setShapeStyle(style: ShapeStyle) {
        context.userPreferencesDataStore.edit { it[Keys.SHAPE_STYLE] = style.name }
    }

    suspend fun setClockFaceStyle(style: ClockFaceStyle) {
        context.userPreferencesDataStore.edit { it[Keys.CLOCK_FACE_STYLE] = style.name }
    }

    suspend fun setNotesLayout(layout: NotesLayout) {
        context.userPreferencesDataStore.edit { it[Keys.NOTES_LAYOUT] = layout.name }
    }

    suspend fun setDefaultChallengeType(type: DismissChallengeType) {
        context.userPreferencesDataStore.edit { it[Keys.DEFAULT_CHALLENGE] = type.name }
    }

    suspend fun setDefaultSnoozeMinutes(minutes: Int) {
        context.userPreferencesDataStore.edit { it[Keys.DEFAULT_SNOOZE_MIN] = minutes.coerceIn(1, 60) }
    }

    suspend fun setDefaultFadeInSeconds(seconds: Int) {
        context.userPreferencesDataStore.edit { it[Keys.DEFAULT_FADE_SEC] = seconds.coerceIn(0, 60) }
    }

    suspend fun restoreFromBackup(userPreferences: UserPreferences) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.THEME_PRESET] = userPreferences.themePreset.name
            prefs[Keys.THEME_MODE] = userPreferences.themeMode.name
            prefs[Keys.OBSIDIAN_ACCENT] = userPreferences.obsidianAccent.name
            prefs[Keys.SHAPE_STYLE] = userPreferences.shapeStyle.name
            prefs[Keys.CLOCK_FACE_STYLE] = userPreferences.clockFaceStyle.name
            prefs[Keys.NOTES_LAYOUT] = userPreferences.notesLayout.name
            prefs[Keys.DEFAULT_CHALLENGE] = userPreferences.defaultChallengeType.name
            prefs[Keys.DEFAULT_SNOOZE_MIN] = userPreferences.defaultSnoozeMinutes
            prefs[Keys.DEFAULT_FADE_SEC] = userPreferences.defaultFadeInSeconds
        }
    }

    companion object {
        fun mapPreferences(prefs: Preferences): UserPreferences {
            return UserPreferences(
                themePreset = enumOrDefault(prefs[Keys.THEME_PRESET], ThemePreset.STUDIO),
                themeMode = enumOrDefault(prefs[Keys.THEME_MODE], ThemeMode.SYSTEM),
                obsidianAccent = enumOrDefault(prefs[Keys.OBSIDIAN_ACCENT], ObsidianAccent.AMBER),
                shapeStyle = enumOrDefault(prefs[Keys.SHAPE_STYLE], ShapeStyle.BALANCED),
                clockFaceStyle = enumOrDefault(prefs[Keys.CLOCK_FACE_STYLE], ClockFaceStyle.DIGITAL_BOLD),
                notesLayout = enumOrDefault(prefs[Keys.NOTES_LAYOUT], NotesLayout.GRID),
                defaultChallengeType = enumOrDefault(prefs[Keys.DEFAULT_CHALLENGE], DismissChallengeType.SWIPE),
                defaultSnoozeMinutes = prefs[Keys.DEFAULT_SNOOZE_MIN] ?: 10,
                defaultFadeInSeconds = prefs[Keys.DEFAULT_FADE_SEC] ?: 15
            )
        }

        private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
            if (raw.isNullOrBlank()) return default
            return enumValues<T>().firstOrNull { it.name == raw } ?: default
        }
    }

    private object Keys {
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val OBSIDIAN_ACCENT = stringPreferencesKey("obsidian_accent")
        val SHAPE_STYLE = stringPreferencesKey("shape_style")
        val CLOCK_FACE_STYLE = stringPreferencesKey("clock_face_style")
        val NOTES_LAYOUT = stringPreferencesKey("notes_layout")
        val DEFAULT_CHALLENGE = stringPreferencesKey("default_challenge")
        val DEFAULT_SNOOZE_MIN = intPreferencesKey("default_snooze_minutes")
        val DEFAULT_FADE_SEC = intPreferencesKey("default_fade_seconds")
    }
}
