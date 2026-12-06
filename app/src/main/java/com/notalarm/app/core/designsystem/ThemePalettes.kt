package com.notalarm.app.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.notalarm.app.core.datastore.ObsidianAccent
import com.notalarm.app.core.datastore.ShapeStyle
import com.notalarm.app.core.datastore.ThemePreset

object ThemePalettes {

    fun resolveColors(
        preset: ThemePreset,
        isDark: Boolean,
        obsidianAccent: ObsidianAccent,
        dynamicScheme: ColorScheme? = null
    ): AppColorTokens {
        return when (preset) {
            ThemePreset.STUDIO -> if (isDark) studioDark() else studioLight()
            ThemePreset.PAPER -> if (isDark) paperDark() else paperLight()
            ThemePreset.OBSIDIAN -> obsidian(obsidianAccent)
            ThemePreset.DYNAMIC -> {
                if (dynamicScheme != null) {
                    fromMaterialDynamic(dynamicScheme, isDark)
                } else {
                    if (isDark) studioDark() else studioLight()
                }
            }
        }
    }

    fun resolveShapes(
        preset: ThemePreset,
        shapeStyle: ShapeStyle
    ): AppShapeTokens {
        val cardDp = shapeStyle.cardRadiusDp
        val controlDp = shapeStyle.controlRadiusDp
        return AppShapeTokens(
            cardRadius = androidx.compose.ui.unit.Dp(cardDp.toFloat()),
            controlRadius = androidx.compose.ui.unit.Dp(controlDp.toFloat()),
            pillRadius = if (shapeStyle == ShapeStyle.SHARP) {
                androidx.compose.ui.unit.Dp(6f)
            } else {
                androidx.compose.ui.unit.Dp(999f)
            },
            borderWidth = androidx.compose.ui.unit.Dp(1f),
            usesBorders = preset != ThemePreset.DYNAMIC,
            cardElevation = androidx.compose.ui.unit.Dp(0f)
        )
    }

    fun toMaterialColorScheme(tokens: AppColorTokens): ColorScheme {
        return if (tokens.isDark) {
            darkColorScheme(
                primary = tokens.accent,
                onPrimary = tokens.onAccent,
                secondary = tokens.inkSecondary,
                onSecondary = tokens.canvas,
                background = tokens.canvas,
                onBackground = tokens.inkPrimary,
                surface = tokens.surface,
                onSurface = tokens.inkPrimary,
                surfaceVariant = tokens.surfaceSubtle,
                onSurfaceVariant = tokens.inkSecondary,
                outline = tokens.border,
                outlineVariant = tokens.divider,
                error = tokens.danger,
                onError = Color.White
            )
        } else {
            lightColorScheme(
                primary = tokens.accent,
                onPrimary = tokens.onAccent,
                secondary = tokens.inkSecondary,
                onSecondary = tokens.surface,
                background = tokens.canvas,
                onBackground = tokens.inkPrimary,
                surface = tokens.surface,
                onSurface = tokens.inkPrimary,
                surfaceVariant = tokens.surfaceSubtle,
                onSurfaceVariant = tokens.inkSecondary,
                outline = tokens.border,
                outlineVariant = tokens.divider,
                error = tokens.danger,
                onError = Color.White
            )
        }
    }

    private fun studioLight() = AppColorTokens(
        canvas = Color(0xFFF2F0EC),
        surface = Color(0xFFFAF9F6),
        surfaceSubtle = Color(0xFFE9E6DF),
        surfaceHighlight = Color(0xFFE0DCD3),
        inkPrimary = Color(0xFF1A1918),
        inkSecondary = Color(0xFF524F4A),
        inkMuted = Color(0xFF848079),
        accent = Color(0xFFE04F16),
        onAccent = Color(0xFFFFFFFF),
        border = Color(0xFFD6D1C7),
        divider = Color(0xFFE4E0D8),
        danger = Color(0xFFC62828),
        success = Color(0xFF2E6B40),
        warning = Color(0xFFB76E00),
        isDark = false,
        noteTints = mapOf(
            NoteTintKey.DEFAULT.key to Color(0xFFFAF9F6),
            NoteTintKey.SAND.key to Color(0xFFF3EBDD),
            NoteTintKey.CLAY.key to Color(0xFFF5E4DF),
            NoteTintKey.SAGE.key to Color(0xFFE5EDE4),
            NoteTintKey.MIST.key to Color(0xFFE3EAEF),
            NoteTintKey.SLATE.key to Color(0xFFE8E8E6)
        )
    )

    private fun studioDark() = AppColorTokens(
        canvas = Color(0xFF151514),
        surface = Color(0xFF20201E),
        surfaceSubtle = Color(0xFF292926),
        surfaceHighlight = Color(0xFF33322E),
        inkPrimary = Color(0xFFF2F0EC),
        inkSecondary = Color(0xFFB8B4AC),
        inkMuted = Color(0xFF7D7971),
        accent = Color(0xFFF26419),
        onAccent = Color(0xFF141210),
        border = Color(0xFF33322E),
        divider = Color(0xFF292926),
        danger = Color(0xFFEF5350),
        success = Color(0xFF66BB6A),
        warning = Color(0xFFFFA726),
        isDark = true,
        noteTints = mapOf(
            NoteTintKey.DEFAULT.key to Color(0xFF20201E),
            NoteTintKey.SAND.key to Color(0xFF2A251D),
            NoteTintKey.CLAY.key to Color(0xFF2D201D),
            NoteTintKey.SAGE.key to Color(0xFF1E2820),
            NoteTintKey.MIST.key to Color(0xFF1D252C),
            NoteTintKey.SLATE.key to Color(0xFF252627)
        )
    )

    private fun paperLight() = AppColorTokens(
        canvas = Color(0xFFF6F2E9),
        surface = Color(0xFFFCF9F2),
        surfaceSubtle = Color(0xFFEDE6D8),
        surfaceHighlight = Color(0xFFE2DAC8),
        inkPrimary = Color(0xFF1C1A17),
        inkSecondary = Color(0xFF565047),
        inkMuted = Color(0xFF8B8376),
        accent = Color(0xFF314D3A),
        onAccent = Color(0xFFFCF9F2),
        border = Color(0xFFDCD5C7),
        divider = Color(0xFFE8E1D3),
        danger = Color(0xFFB3261E),
        success = Color(0xFF2E6B40),
        warning = Color(0xFFA66300),
        isDark = false,
        noteTints = mapOf(
            NoteTintKey.DEFAULT.key to Color(0xFFFCF9F2),
            NoteTintKey.SAND.key to Color(0xFFF5ECDA),
            NoteTintKey.CLAY.key to Color(0xFFF4E4DF),
            NoteTintKey.SAGE.key to Color(0xFFE6EDE5),
            NoteTintKey.MIST.key to Color(0xFFE4EBEF),
            NoteTintKey.SLATE.key to Color(0xFFEAE7E0)
        )
    )

    private fun paperDark() = AppColorTokens(
        canvas = Color(0xFF1B1916),
        surface = Color(0xFF24211D),
        surfaceSubtle = Color(0xFF2E2A25),
        surfaceHighlight = Color(0xFF39342D),
        inkPrimary = Color(0xFFECE5D8),
        inkSecondary = Color(0xFFB6ADA0),
        inkMuted = Color(0xFF81786C),
        accent = Color(0xFF7DA88B),
        onAccent = Color(0xFF121813),
        border = Color(0xFF38332C),
        divider = Color(0xFF2E2A24),
        danger = Color(0xFFE57373),
        success = Color(0xFF81C784),
        warning = Color(0xFFFFB74D),
        isDark = true,
        noteTints = mapOf(
            NoteTintKey.DEFAULT.key to Color(0xFF24211D),
            NoteTintKey.SAND.key to Color(0xFF2D271E),
            NoteTintKey.CLAY.key to Color(0xFF30221F),
            NoteTintKey.SAGE.key to Color(0xFF202A22),
            NoteTintKey.MIST.key to Color(0xFF1F272D),
            NoteTintKey.SLATE.key to Color(0xFF292724)
        )
    )

    private fun obsidian(accentChoice: ObsidianAccent): AppColorTokens {
        val accentColor = Color(accentChoice.hex)
        val onAccentColor = Color(0xFF0A0A0C)
        return AppColorTokens(
            canvas = Color(0xFF000000),
            surface = Color(0xFF0F0F12),
            surfaceSubtle = Color(0xFF18181D),
            surfaceHighlight = Color(0xFF23232A),
            inkPrimary = Color(0xFFF5F5F7),
            inkSecondary = Color(0xFFA8A8B3),
            inkMuted = Color(0xFF6B6B76),
            accent = accentColor,
            onAccent = onAccentColor,
            border = Color(0xFF24242B),
            divider = Color(0xFF19191F),
            danger = Color(0xFFFF6B6B),
            success = Color(0xFF6DD58C),
            warning = Color(0xFFFFB84D),
            isDark = true,
            noteTints = mapOf(
                NoteTintKey.DEFAULT.key to Color(0xFF0F0F12),
                NoteTintKey.SAND.key to Color(0xFF1A1711),
                NoteTintKey.CLAY.key to Color(0xFF1E1413),
                NoteTintKey.SAGE.key to Color(0xFF111A14),
                NoteTintKey.MIST.key to Color(0xFF11171E),
                NoteTintKey.SLATE.key to Color(0xFF17171B)
            )
        )
    }

    private fun fromMaterialDynamic(scheme: ColorScheme, isDark: Boolean): AppColorTokens {
        return AppColorTokens(
            canvas = scheme.background,
            surface = scheme.surfaceContainerLow,
            surfaceSubtle = scheme.surfaceContainer,
            surfaceHighlight = scheme.surfaceContainerHigh,
            inkPrimary = scheme.onSurface,
            inkSecondary = scheme.onSurfaceVariant,
            inkMuted = scheme.outline,
            accent = scheme.primary,
            onAccent = scheme.onPrimary,
            border = scheme.outlineVariant,
            divider = scheme.outlineVariant.copy(alpha = 0.6f),
            danger = scheme.error,
            success = if (isDark) Color(0xFF81C784) else Color(0xFF2E6B40),
            warning = if (isDark) Color(0xFFFFB74D) else Color(0xFFB76E00),
            isDark = isDark,
            noteTints = mapOf(
                NoteTintKey.DEFAULT.key to scheme.surfaceContainerLow,
                NoteTintKey.SAND.key to scheme.surfaceContainer,
                NoteTintKey.CLAY.key to scheme.tertiaryContainer.copy(alpha = if (isDark) 0.45f else 0.55f),
                NoteTintKey.SAGE.key to scheme.secondaryContainer.copy(alpha = if (isDark) 0.45f else 0.55f),
                NoteTintKey.MIST.key to scheme.primaryContainer.copy(alpha = if (isDark) 0.45f else 0.55f),
                NoteTintKey.SLATE.key to scheme.surfaceContainerHigh
            )
        )
    }
}
