package com.notalarm.app.core.designsystem

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.notalarm.app.core.datastore.ThemeMode
import com.notalarm.app.core.datastore.ThemePreset
import com.notalarm.app.core.datastore.UserPreferences

@Composable
fun NotAlarmTheme(
    preferences: UserPreferences = UserPreferences(),
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (preferences.themePreset) {
        ThemePreset.OBSIDIAN -> true
        else -> when (preferences.themeMode) {
            ThemeMode.SYSTEM -> systemDark
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
    }

    val context = LocalContext.current
    val dynamicScheme = remember(preferences.themePreset, isDark, context) {
        if (preferences.themePreset == ThemePreset.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            null
        }
    }

    val tokens = remember(preferences, isDark, dynamicScheme) {
        val colorTokens = ThemePalettes.resolveColors(
            preset = preferences.themePreset,
            isDark = isDark,
            obsidianAccent = preferences.obsidianAccent,
            dynamicScheme = dynamicScheme
        )
        val shapeTokens = ThemePalettes.resolveShapes(
            preset = preferences.themePreset,
            shapeStyle = preferences.shapeStyle
        )
        val typographyTokens = AppTypography.resolve(preferences.themePreset)
        AppDesignTokens(
            colors = colorTokens,
            shapes = shapeTokens,
            typography = typographyTokens,
            preset = preferences.themePreset,
            clockFaceStyle = preferences.clockFaceStyle,
            notesLayout = preferences.notesLayout
        )
    }

    val materialColors = remember(tokens.colors) {
        ThemePalettes.toMaterialColorScheme(tokens.colors)
    }

    val materialTypography = remember(tokens.typography) {
        Typography(
            displayLarge = tokens.typography.clockDisplay,
            headlineMedium = tokens.typography.headline,
            titleMedium = tokens.typography.title,
            bodyMedium = tokens.typography.body,
            labelMedium = tokens.typography.label
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !tokens.colors.isDark
                    isAppearanceLightNavigationBars = !tokens.colors.isDark
                }
            }
        }
    }

    CompositionLocalProvider(LocalAppTokens provides tokens) {
        MaterialTheme(
            colorScheme = materialColors,
            typography = materialTypography,
            content = content
        )
    }
}
