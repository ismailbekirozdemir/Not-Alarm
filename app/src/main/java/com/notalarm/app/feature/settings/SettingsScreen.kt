package com.notalarm.app.feature.settings

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.notalarm.app.core.datastore.ClockFaceStyle
import com.notalarm.app.core.datastore.NotesLayout
import com.notalarm.app.core.datastore.ObsidianAccent
import com.notalarm.app.core.datastore.ShapeStyle
import com.notalarm.app.core.datastore.ThemeMode
import com.notalarm.app.core.datastore.ThemePreset
import com.notalarm.app.core.datastore.UserPreferences
import com.notalarm.app.core.designsystem.LocalAppTokens
import com.notalarm.app.core.designsystem.NoteTintKey
import com.notalarm.app.core.designsystem.ThemePalettes
import com.notalarm.app.core.designsystem.components.ClockFaceView
import com.notalarm.app.core.designsystem.components.NotAlarmCard
import com.notalarm.app.core.designsystem.components.SectionHeader
import com.notalarm.app.core.designsystem.components.SegmentedSelector
import com.notalarm.app.core.model.DismissChallengeType

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val tokens = LocalAppTokens.current
    val haptic = LocalHapticFeedback.current

    Scaffold(
        containerColor = tokens.colors.canvas,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = tokens.colors.canvas,
                    titleContentColor = tokens.colors.inkPrimary,
                    navigationIconContentColor = tokens.colors.inkPrimary
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Geri"
                        )
                    }
                },
                title = {
                    Text(
                        text = "Görünüm & Ayarlar",
                        style = tokens.typography.headline
                    )
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                LiveThemePreviewCard(prefs = prefs)
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = "Tema Karakteri", trailingText = prefs.themePreset.titleTr)
                    val presets = ThemePreset.entries
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        presets.chunked(2).forEach { rowPresets ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowPresets.forEach { preset ->
                                    ThemePresetOptionCard(
                                        preset = preset,
                                        selected = prefs.themePreset == preset,
                                        obsidianAccent = prefs.obsidianAccent,
                                        isDarkNow = tokens.colors.isDark,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.setThemePreset(preset)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                    if (prefs.themePreset == ThemePreset.DYNAMIC && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                        Text(
                            text = "Dynamic renkler Android 12 ve üzeri cihazlarda duvar kağıdından türetilir; bu sürümde Studio paleti uygulanır.",
                            style = tokens.typography.body,
                            color = tokens.colors.inkSecondary
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = "Aydınlık / Karanlık Mod")
                    if (prefs.themePreset == ThemePreset.OBSIDIAN) {
                        NotAlarmCard(contentPadding = PaddingValues(14.dp)) {
                            Text(
                                text = "Obsidian teması AMOLED enerji tasarrufu için her zaman saf siyah zeminde çalışır.",
                                style = tokens.typography.body,
                                color = tokens.colors.inkSecondary
                            )
                        }
                    } else {
                        SegmentedSelector(
                            options = ThemeMode.entries,
                            selected = prefs.themeMode,
                            labelFor = { it.titleTr },
                            onSelect = viewModel::setThemeMode
                        )
                    }
                }
            }

            item {
                AnimatedVisibility(visible = prefs.themePreset == ThemePreset.OBSIDIAN) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(
                            title = "Obsidian Vurgu Rengi",
                            trailingText = prefs.obsidianAccent.titleTr
                        )
                        NotAlarmCard(contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ObsidianAccent.entries.forEach { accent ->
                                    val selected = prefs.obsidianAccent == accent
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(Color(accent.hex))
                                            .then(
                                                if (selected) {
                                                    Modifier.border(2.5.dp, tokens.colors.inkPrimary, CircleShape)
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                viewModel.setObsidianAccent(accent)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Outlined.Check,
                                                contentDescription = accent.titleTr,
                                                tint = Color(0xFF0A0A0C),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SectionHeader(title = "Yapısal Tercihler")
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Saat Yüzü",
                            style = tokens.typography.title,
                            color = tokens.colors.inkPrimary
                        )
                        SegmentedSelector(
                            options = ClockFaceStyle.entries,
                            selected = prefs.clockFaceStyle,
                            labelFor = { it.titleTr },
                            onSelect = viewModel::setClockFaceStyle
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Not Görünümü",
                            style = tokens.typography.title,
                            color = tokens.colors.inkPrimary
                        )
                        SegmentedSelector(
                            options = NotesLayout.entries,
                            selected = prefs.notesLayout,
                            labelFor = { it.titleTr },
                            onSelect = viewModel::setNotesLayout
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Köşe Dili",
                            style = tokens.typography.title,
                            color = tokens.colors.inkPrimary
                        )
                        SegmentedSelector(
                            options = ShapeStyle.entries,
                            selected = prefs.shapeStyle,
                            labelFor = { it.titleTr },
                            onSelect = viewModel::setShapeStyle
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = "Varsayılan Alarm Davranışı")
                    NotAlarmCard(contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Varsayılan Kapatma Görevi",
                                    style = tokens.typography.title,
                                    color = tokens.colors.inkPrimary
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    DismissChallengeType.entries.forEach { challenge ->
                                        val isSelected = prefs.defaultChallengeType == challenge
                                        val chipShape = RoundedCornerShape(tokens.shapes.controlRadius)
                                        Box(
                                            modifier = Modifier
                                                .clip(chipShape)
                                                .background(
                                                    if (isSelected) tokens.colors.accent else tokens.colors.surfaceSubtle
                                                )
                                                .then(
                                                    if (!isSelected && tokens.shapes.usesBorders) {
                                                        Modifier.border(tokens.shapes.borderWidth, tokens.colors.border, chipShape)
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    viewModel.setDefaultChallengeType(challenge)
                                                }
                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = challenge.displayNameTr,
                                                style = tokens.typography.label,
                                                color = if (isSelected) tokens.colors.onAccent else tokens.colors.inkPrimary
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = tokens.colors.divider)

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Erteleme Süresi",
                                        style = tokens.typography.title,
                                        color = tokens.colors.inkPrimary
                                    )
                                    Text(
                                        text = "${prefs.defaultSnoozeMinutes} dk",
                                        style = tokens.typography.monoMeta,
                                        color = tokens.colors.accent
                                    )
                                }
                                SegmentedSelector(
                                    options = listOf(5, 10, 15, 20),
                                    selected = prefs.defaultSnoozeMinutes,
                                    labelFor = { "$it dk" },
                                    onSelect = viewModel::setDefaultSnoozeMinutes
                                )
                            }

                            HorizontalDivider(color = tokens.colors.divider)

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Ses Artışı (Fade-In)",
                                        style = tokens.typography.title,
                                        color = tokens.colors.inkPrimary
                                    )
                                    Text(
                                        text = if (prefs.defaultFadeInSeconds == 0) "Kapalı" else "${prefs.defaultFadeInSeconds} sn",
                                        style = tokens.typography.monoMeta,
                                        color = tokens.colors.accent
                                    )
                                }
                                SegmentedSelector(
                                    options = listOf(0, 10, 15, 30),
                                    selected = prefs.defaultFadeInSeconds,
                                    labelFor = { if (it == 0) "Yok" else "${it}s" },
                                    onSelect = viewModel::setDefaultFadeInSeconds
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = "Sistem & Veri")
                    NotAlarmCard(contentPadding = PaddingValues(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VerifiedUser,
                                contentDescription = null,
                                tint = tokens.colors.inkSecondary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Güvenilirlik & İzin Merkezi",
                                    style = tokens.typography.title,
                                    color = tokens.colors.inkPrimary
                                )
                                Text(
                                    text = "Tam zamanlı alarm, kilit ekranı ve pil kısıtlaması denetimleri Faz 4'te bağlanacak.",
                                    style = tokens.typography.body,
                                    color = tokens.colors.inkSecondary
                                )
                            }
                        }
                    }
                    NotAlarmCard(contentPadding = PaddingValues(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Backup,
                                contentDescription = null,
                                tint = tokens.colors.inkSecondary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Yerel Yedekleme (ZIP / JSON)",
                                    style = tokens.typography.title,
                                    color = tokens.colors.inkPrimary
                                )
                                Text(
                                    text = "Tüm notlar, medya dosyaları, alarmlar ve rutinleri dışa/içe aktarma Faz 6'da bağlanacak.",
                                    style = tokens.typography.body,
                                    color = tokens.colors.inkSecondary
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun LiveThemePreviewCard(prefs: UserPreferences) {
    val tokens = LocalAppTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(title = "Canlı Önizleme", trailingText = "${prefs.themePreset.titleTr} • ${prefs.shapeStyle.titleTr}")
        NotAlarmCard(contentPadding = PaddingValues(16.dp)) {
            ClockFaceView(
                style = prefs.clockFaceStyle,
                nextAlarmLabel = "07:30 • Matematik",
                compact = true
            )
            Spacer(modifier = Modifier.height(14.dp))
            NotAlarmCard(
                containerColor = tokens.colors.noteSurface(NoteTintKey.SAGE.key),
                contentPadding = PaddingValues(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sabah Kontrol Notu",
                        style = tokens.typography.title,
                        color = tokens.colors.inkPrimary
                    )
                    Icon(
                        imageVector = Icons.Outlined.Alarm,
                        contentDescription = null,
                        tint = tokens.colors.accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Notlar, fotoğraf/ses kayıtları ve alarmlar seçili tema karakteriyle anında güncellenir.",
                    style = tokens.typography.body,
                    color = tokens.colors.inkSecondary
                )
            }
        }
    }
}

@Composable
private fun ThemePresetOptionCard(
    preset: ThemePreset,
    selected: Boolean,
    obsidianAccent: ObsidianAccent,
    isDarkNow: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAppTokens.current
    val previewPalette = ThemePalettes.resolveColors(
        preset = preset,
        isDark = if (preset == ThemePreset.OBSIDIAN) true else isDarkNow,
        obsidianAccent = obsidianAccent,
        dynamicScheme = null
    )

    NotAlarmCard(
        modifier = modifier,
        highlighted = selected,
        contentPadding = PaddingValues(12.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                SwatchDot(color = previewPalette.canvas, borderColor = tokens.colors.border)
                SwatchDot(color = previewPalette.surface, borderColor = tokens.colors.border)
                SwatchDot(color = previewPalette.accent, borderColor = previewPalette.accent)
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = "Seçili",
                    tint = tokens.colors.accent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = preset.titleTr,
            style = tokens.typography.title,
            color = tokens.colors.inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = preset.subtitleTr,
            style = tokens.typography.body,
            color = tokens.colors.inkSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SwatchDot(color: Color, borderColor: Color) {
    Box(
        modifier = Modifier
            .size(14.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, borderColor, CircleShape)
    )
}
