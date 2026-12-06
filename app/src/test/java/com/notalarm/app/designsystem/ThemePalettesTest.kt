package com.notalarm.app.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.notalarm.app.core.datastore.ObsidianAccent
import com.notalarm.app.core.datastore.ShapeStyle
import com.notalarm.app.core.datastore.ThemePreset
import com.notalarm.app.core.datastore.UserPreferences
import com.notalarm.app.core.designsystem.NoteTintKey
import com.notalarm.app.core.designsystem.ThemePalettes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemePalettesTest {

    @Test
    fun obsidian_alwaysResolvesPureBlackAndSelectedAccent() {
        ObsidianAccent.entries.forEach { accent ->
            val colors = ThemePalettes.resolveColors(
                preset = ThemePreset.OBSIDIAN,
                isDark = false,
                obsidianAccent = accent
            )
            assertEquals(Color(0xFF000000), colors.canvas)
            assertEquals(Color(accent.hex), colors.accent)
            assertTrue(colors.isDark)
        }
    }

    @Test
    fun paperAndStudio_supportBothLightAndDarkWithAllNoteTints() {
        listOf(ThemePreset.STUDIO, ThemePreset.PAPER).forEach { preset ->
            listOf(false, true).forEach { dark ->
                val colors = ThemePalettes.resolveColors(
                    preset = preset,
                    isDark = dark,
                    obsidianAccent = ObsidianAccent.ICE
                )
                assertEquals(dark, colors.isDark)
                NoteTintKey.entries.forEach { tint ->
                    assertTrue(
                        "Missing note tint ${tint.key} for $preset dark=$dark",
                        colors.noteTints.containsKey(tint.key)
                    )
                }
            }
        }
    }

    @Test
    fun resolveShapes_respectsShapeStyleAndPresetBorders() {
        val sharp = ThemePalettes.resolveShapes(ThemePreset.STUDIO, ShapeStyle.SHARP)
        assertEquals(4.dp, sharp.cardRadius)
        assertTrue(sharp.usesBorders)

        val softDynamic = ThemePalettes.resolveShapes(ThemePreset.DYNAMIC, ShapeStyle.SOFT)
        assertEquals(20.dp, softDynamic.cardRadius)
        assertFalse(softDynamic.usesBorders)
    }

    @Test
    fun userPreferences_hasSaneDefaults() {
        val defaults = UserPreferences()
        assertEquals(ThemePreset.STUDIO, defaults.themePreset)
        assertEquals(10, defaults.defaultSnoozeMinutes)
        assertEquals(15, defaults.defaultFadeInSeconds)
    }
}
