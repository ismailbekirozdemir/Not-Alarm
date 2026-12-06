package com.notalarm.app.feature.alarms

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.notalarm.app.core.designsystem.LocalAppTokens
import com.notalarm.app.core.designsystem.components.NotAlarmCard
import com.notalarm.app.core.designsystem.components.SectionHeader
import com.notalarm.app.core.designsystem.components.SegmentedSelector
import com.notalarm.app.core.model.AlarmDeliveryType
import com.notalarm.app.core.model.DismissChallengeType
import com.notalarm.app.core.model.MathDifficulty
import com.notalarm.app.domain.alarm.WeekdayMask

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AlarmEditorScreen(
    onBack: () -> Unit,
    viewModel: AlarmEditorViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val routines by viewModel.availableRoutines.collectAsStateWithLifecycle()
    val tokens = LocalAppTokens.current
    val context = LocalContext.current

    val ringtoneLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            viewModel.updateSoundUri(uri?.toString())
        }
    }

    val ringtoneTitle = remember(state.soundUri, context) {
        val uri = state.soundUri?.let { Uri.parse(it) }
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        runCatching {
            RingtoneManager.getRingtone(context, uri)?.getTitle(context)
        }.getOrNull() ?: "Varsayılan Alarm Sesi"
    }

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
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Geri")
                    }
                },
                title = {
                    Text(
                        text = if (state.alarmId == 0L) "Yeni Alarm" else "Alarmı Düzenle",
                        style = tokens.typography.headline
                    )
                },
                actions = {
                    if (state.alarmId > 0L) {
                        IconButton(onClick = { viewModel.deleteAlarm(onBack) }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Alarmı Sil",
                                tint = tokens.colors.danger
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.colors.surface)
                    .navigationBarsPadding()
            ) {
                HorizontalDivider(color = tokens.colors.border, thickness = tokens.shapes.borderWidth)
                Button(
                    onClick = { viewModel.saveAlarm(onBack) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(48.dp),
                    shape = RoundedCornerShape(tokens.shapes.controlRadius),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.colors.accent,
                        contentColor = tokens.colors.onAccent
                    )
                ) {
                    Text("Alarmı Kaydet", style = tokens.typography.title)
                }
            }
        }
    ) { innerPadding ->
        if (!state.isLoaded) return@Scaffold

        val timePickerState = rememberTimePickerState(
            initialHour = state.hour,
            initialMinute = state.minute,
            is24Hour = true
        )
        LaunchedEffect(timePickerState.hour, timePickerState.minute) {
            viewModel.updateTime(timePickerState.hour, timePickerState.minute)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TimePicker(state = timePickerState)
            }

            OutlinedTextField(
                value = state.label,
                onValueChange = viewModel::updateLabel,
                label = { Text("Etiket") },
                placeholder = { Text("ör. Sabah Uyanışı, İlaç, Toplantı") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(tokens.shapes.controlRadius)
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    title = "Tekrar Günleri",
                    trailingText = WeekdayMask.formatSummaryTr(state.repeatDaysMask)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    WeekdayMask.orderedDays.forEach { day ->
                        val selected = WeekdayMask.matches(state.repeatDaysMask, day)
                        val dayShape = RoundedCornerShape(tokens.shapes.controlRadius)
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(dayShape)
                                .background(if (selected) tokens.colors.accent else tokens.colors.surfaceSubtle)
                                .then(
                                    if (!selected && tokens.shapes.usesBorders) {
                                        Modifier.border(tokens.shapes.borderWidth, tokens.colors.border, dayShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable {
                                    viewModel.updateRepeatMask(
                                        WeekdayMask.withDay(state.repeatDaysMask, day, !selected)
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = WeekdayMask.singleLetterTr(day),
                                style = tokens.typography.label,
                                color = if (selected) tokens.colors.onAccent else tokens.colors.inkPrimary
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickMaskChip("Tek Seferlik", state.repeatDaysMask == WeekdayMask.NONE) {
                        viewModel.updateRepeatMask(WeekdayMask.NONE)
                    }
                    QuickMaskChip("Hafta İçi", state.repeatDaysMask == WeekdayMask.WEEKDAYS) {
                        viewModel.updateRepeatMask(WeekdayMask.WEEKDAYS)
                    }
                    QuickMaskChip("Hafta Sonu", state.repeatDaysMask == WeekdayMask.WEEKENDS) {
                        viewModel.updateRepeatMask(WeekdayMask.WEEKENDS)
                    }
                    QuickMaskChip("Her Gün", state.repeatDaysMask == WeekdayMask.EVERYDAY) {
                        viewModel.updateRepeatMask(WeekdayMask.EVERYDAY)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(title = "Teslimat Şekli")
                SegmentedSelector(
                    options = AlarmDeliveryType.entries,
                    selected = state.deliveryType,
                    labelFor = {
                        when (it) {
                            AlarmDeliveryType.ALARM -> "Tam Ekran Alarm"
                            AlarmDeliveryType.NOTIFICATION -> "Bildirim"
                        }
                    },
                    onSelect = viewModel::updateDeliveryType
                )
            }

            AnimatedVisibility(visible = state.deliveryType == AlarmDeliveryType.NOTIFICATION) {
                NotAlarmCard(contentPadding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Alarma Yükselt", style = tokens.typography.title, color = tokens.colors.inkPrimary)
                                Text(
                                    text = "Bildirime dokunulmazsa tam ekran alarma geç",
                                    style = tokens.typography.body,
                                    color = tokens.colors.inkSecondary
                                )
                            }
                            Switch(
                                checked = state.escalateAfterMinutes != null,
                                onCheckedChange = { on ->
                                    viewModel.updateEscalationMinutes(if (on) 15 else null)
                                }
                            )
                        }
                        if (state.escalateAfterMinutes != null) {
                            SegmentedSelector(
                                options = listOf(10, 15, 30),
                                selected = state.escalateAfterMinutes ?: 15,
                                labelFor = { "$it dk" },
                                onSelect = { viewModel.updateEscalationMinutes(it) }
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = state.deliveryType == AlarmDeliveryType.ALARM) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(title = "Kapatma Görevi")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DismissChallengeType.entries.forEach { type ->
                            val selected = state.challengeType == type
                            val chipShape = RoundedCornerShape(tokens.shapes.controlRadius)
                            Box(
                                modifier = Modifier
                                    .clip(chipShape)
                                    .background(if (selected) tokens.colors.accent else tokens.colors.surfaceSubtle)
                                    .then(
                                        if (!selected && tokens.shapes.usesBorders) {
                                            Modifier.border(tokens.shapes.borderWidth, tokens.colors.border, chipShape)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable { viewModel.updateChallengeType(type) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = type.displayNameTr,
                                    style = tokens.typography.label,
                                    color = if (selected) tokens.colors.onAccent else tokens.colors.inkPrimary
                                )
                            }
                        }
                    }

                    if (state.challengeType == DismissChallengeType.MATH) {
                        NotAlarmCard(contentPadding = PaddingValues(14.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Zorluk", style = tokens.typography.label, color = tokens.colors.inkMuted)
                                SegmentedSelector(
                                    options = MathDifficulty.entries,
                                    selected = state.challengeDifficulty,
                                    labelFor = { it.displayNameTr },
                                    onSelect = viewModel::updateChallengeDifficulty
                                )
                                Text("Soru Sayısı", style = tokens.typography.label, color = tokens.colors.inkMuted)
                                SegmentedSelector(
                                    options = listOf(1, 2, 3, 5),
                                    selected = state.challengeCount,
                                    labelFor = { "$it soru" },
                                    onSelect = viewModel::updateChallengeCount
                                )
                            }
                        }
                    }

                    if (state.challengeType == DismissChallengeType.TYPING) {
                        OutlinedTextField(
                            value = state.challengeCustomText,
                            onValueChange = viewModel::updateChallengeCustomText,
                            label = { Text("Onay Metni (isteğe bağlı)") },
                            placeholder = { Text("Boş bırakılırsa bağlı not başlığı veya varsayılan metin kullanılır") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(tokens.shapes.controlRadius)
                        )
                    }

                    if (state.challengeType == DismissChallengeType.SHAKE) {
                        NotAlarmCard(contentPadding = PaddingValues(14.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Sallama Sayısı", style = tokens.typography.label, color = tokens.colors.inkMuted)
                                SegmentedSelector(
                                    options = listOf(2, 3, 5, 8),
                                    selected = state.challengeCount.coerceIn(2, 8),
                                    labelFor = { "${it * 4} kez" },
                                    onSelect = viewModel::updateChallengeCount
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = "Ses, Titreşim & Erteleme")
                NotAlarmCard(
                    contentPadding = PaddingValues(14.dp),
                    onClick = {
                        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                            state.soundUri?.let {
                                putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(it))
                            }
                        }
                        ringtoneLauncher.launch(intent)
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = tokens.colors.accent)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Alarm Sesi", style = tokens.typography.title, color = tokens.colors.inkPrimary)
                            Text(ringtoneTitle, style = tokens.typography.body, color = tokens.colors.inkSecondary)
                        }
                    }
                }

                NotAlarmCard(contentPadding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Titreşim", style = tokens.typography.title, color = tokens.colors.inkPrimary)
                            Switch(checked = state.vibrate, onCheckedChange = viewModel::updateVibrate)
                        }
                        HorizontalDivider(color = tokens.colors.divider)
                        Text("Ses Artışı (Fade-In)", style = tokens.typography.label, color = tokens.colors.inkMuted)
                        SegmentedSelector(
                            options = listOf(0, 10, 15, 30),
                            selected = state.fadeInSeconds,
                            labelFor = { if (it == 0) "Yok" else "${it}s" },
                            onSelect = viewModel::updateFadeInSeconds
                        )
                        Text("Erteleme Süresi", style = tokens.typography.label, color = tokens.colors.inkMuted)
                        SegmentedSelector(
                            options = listOf(5, 10, 15, 20),
                            selected = state.snoozeMinutes,
                            labelFor = { "$it dk" },
                            onSelect = viewModel::updateSnoozeMinutes
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(title = "Kapatınca Rutin Başlat")
                NotAlarmCard(contentPadding = PaddingValues(14.dp)) {
                    if (routines.isEmpty()) {
                        Text(
                            text = "Henüz tanımlı rutin yok. Rutinler sekmesinden eklediğinizde buradan alarma bağlayabilirsiniz.",
                            style = tokens.typography.body,
                            color = tokens.colors.inkSecondary
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuickMaskChip(
                                label = "Yok",
                                selected = state.linkedRoutineId == null,
                                onClick = { viewModel.updateLinkedRoutineId(null) }
                            )
                            routines.forEach { routine ->
                                QuickMaskChip(
                                    label = routine.name,
                                    selected = state.linkedRoutineId == routine.id,
                                    onClick = { viewModel.updateLinkedRoutineId(routine.id) }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun QuickMaskChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalAppTokens.current
    val shape = RoundedCornerShape(tokens.shapes.pillRadius)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) tokens.colors.accent else tokens.colors.surfaceSubtle)
            .then(
                if (!selected && tokens.shapes.usesBorders) {
                    Modifier.border(tokens.shapes.borderWidth, tokens.colors.border, shape)
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = tokens.typography.label,
            color = if (selected) tokens.colors.onAccent else tokens.colors.inkPrimary
        )
    }
}
