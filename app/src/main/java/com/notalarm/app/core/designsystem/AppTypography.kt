package com.notalarm.app.core.designsystem

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.notalarm.app.R
import com.notalarm.app.core.datastore.ThemePreset

@OptIn(ExperimentalTextApi::class)
object AppTypography {

    val SpaceGroteskFamily = FontFamily(
        Font(
            resId = R.font.space_grotesk_variable,
            weight = FontWeight.Normal,
            variationSettings = FontVariation.Settings(FontVariation.weight(400))
        ),
        Font(
            resId = R.font.space_grotesk_variable,
            weight = FontWeight.Medium,
            variationSettings = FontVariation.Settings(FontVariation.weight(500))
        ),
        Font(
            resId = R.font.space_grotesk_variable,
            weight = FontWeight.SemiBold,
            variationSettings = FontVariation.Settings(FontVariation.weight(600))
        ),
        Font(
            resId = R.font.space_grotesk_variable,
            weight = FontWeight.Bold,
            variationSettings = FontVariation.Settings(FontVariation.weight(700))
        )
    )

    val NewsreaderFamily = FontFamily(
        Font(
            resId = R.font.newsreader_semibold,
            weight = FontWeight.Medium,
            variationSettings = FontVariation.Settings(FontVariation.weight(500))
        ),
        Font(
            resId = R.font.newsreader_semibold,
            weight = FontWeight.SemiBold,
            variationSettings = FontVariation.Settings(FontVariation.weight(600))
        ),
        Font(
            resId = R.font.newsreader_semibold,
            weight = FontWeight.Bold,
            variationSettings = FontVariation.Settings(FontVariation.weight(700))
        )
    )

    val JetBrainsMonoFamily = FontFamily(
        Font(resId = R.font.jetbrains_mono_regular, weight = FontWeight.Normal),
        Font(resId = R.font.jetbrains_mono_medium, weight = FontWeight.Medium),
        Font(resId = R.font.jetbrains_mono_medium, weight = FontWeight.SemiBold)
    )

    fun resolve(preset: ThemePreset): AppTypographyTokens {
        val displayFamily = when (preset) {
            ThemePreset.PAPER -> NewsreaderFamily
            ThemePreset.STUDIO, ThemePreset.OBSIDIAN -> SpaceGroteskFamily
            ThemePreset.DYNAMIC -> FontFamily.SansSerif
        }
        val uiFamily = when (preset) {
            ThemePreset.STUDIO -> SpaceGroteskFamily
            ThemePreset.PAPER, ThemePreset.OBSIDIAN, ThemePreset.DYNAMIC -> FontFamily.SansSerif
        }
        return AppTypographyTokens(
            clockDisplay = TextStyle(
                fontFamily = displayFamily,
                fontWeight = if (preset == ThemePreset.PAPER) FontWeight.Medium else FontWeight.Bold,
                fontSize = 54.sp,
                lineHeight = 58.sp,
                letterSpacing = (-1.5).sp,
                fontFeatureSettings = "tnum"
            ),
            headline = TextStyle(
                fontFamily = displayFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 24.sp,
                lineHeight = 30.sp,
                letterSpacing = (-0.4).sp
            ),
            title = TextStyle(
                fontFamily = uiFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                letterSpacing = (-0.1).sp
            ),
            body = TextStyle(
                fontFamily = uiFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 21.sp,
                letterSpacing = 0.1.sp
            ),
            label = TextStyle(
                fontFamily = uiFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.35.sp
            ),
            monoMeta = TextStyle(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.1.sp,
                fontFeatureSettings = "tnum"
            )
        )
    }
}
