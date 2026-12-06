package com.notalarm.app.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.notalarm.app.core.datastore.ClockFaceStyle
import com.notalarm.app.core.datastore.NotesLayout
import com.notalarm.app.core.datastore.ThemePreset

enum class NoteTintKey(val key: String, val labelTr: String) {
    DEFAULT("DEFAULT", "Varsayılan"),
    SAND("SAND", "Kum"),
    CLAY("CLAY", "Kil"),
    SAGE("SAGE", "Adaçayı"),
    MIST("MIST", "Sis"),
    SLATE("SLATE", "Kaya")
}

@Immutable
data class AppColorTokens(
    val canvas: Color,
    val surface: Color,
    val surfaceSubtle: Color,
    val surfaceHighlight: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val border: Color,
    val divider: Color,
    val danger: Color,
    val success: Color,
    val warning: Color,
    val isDark: Boolean,
    val noteTints: Map<String, Color>
) {
    fun noteSurface(tintKey: String?): Color =
        noteTints[tintKey] ?: surface
}

@Immutable
data class AppShapeTokens(
    val cardRadius: Dp,
    val controlRadius: Dp,
    val pillRadius: Dp = 999.dp,
    val borderWidth: Dp = 1.dp,
    val usesBorders: Boolean = true,
    val cardElevation: Dp = 0.dp
)

@Immutable
data class AppTypographyTokens(
    val clockDisplay: TextStyle,
    val headline: TextStyle,
    val title: TextStyle,
    val body: TextStyle,
    val label: TextStyle,
    val monoMeta: TextStyle
)

@Immutable
data class AppDesignTokens(
    val colors: AppColorTokens,
    val shapes: AppShapeTokens,
    val typography: AppTypographyTokens,
    val preset: ThemePreset,
    val clockFaceStyle: ClockFaceStyle,
    val notesLayout: NotesLayout
)

val LocalAppTokens = staticCompositionLocalOf<AppDesignTokens> {
    error("LocalAppTokens must be provided by NotAlarmTheme")
}
