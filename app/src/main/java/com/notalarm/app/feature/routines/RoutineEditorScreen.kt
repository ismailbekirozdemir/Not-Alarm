package com.notalarm.app.feature.routines

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AlarmAdd
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.notalarm.app.core.designsystem.LocalAppTokens
import com.notalarm.app.core.designsystem.components.NotAlarmCard
import com.notalarm.app.core.designsystem.components.SectionHeader
import com.notalarm.app.core.designsystem.components.SegmentedSelector
import com.notalarm.app.core.model.AlarmDeliveryType
import com.notalarm.app.core.model.RoutineMode
import com.notalarm.app.domain.alarm.WeekdayMask
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineEditorScreen(
    onBack: () -> Unit,
    viewModel: RoutineEditorViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tokens = LocalAppTokens.current

    var editingWindowStart by remember { mutableStateOf(false) }
    var editingWindowEnd by remember { mutableStateOf(false) }
    var showAlarmDialog by remember { mutableStateOf(false) }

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
                        text = if (state.routineId == 0L) "Yeni Rutin" else "Rutini Düzenle",
                        style = tokens.typography.headline
                    )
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
                    onClick = { viewModel.saveRoutine(onBack) },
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
                    Text("Rutini Kaydet", style = tokens.typography.title)
                }
            }
        }
    ) { innerPadding ->
        if (!state.isLoaded) return@Scaffold

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            state.validationError?.let { error ->
                NotAlarmCard(borderColor = tokens.colors.danger, contentPadding = PaddingValues(12.dp)) {
                    Text(text = error, style = tokens.typography.body, color = tokens.colors.danger)
                }
            }

            OutlinedTextField(
                value = state.name,
                onValueChange = viewModel::updateName,
                label = { Text("Rutin Adı") },
                placeholder = { Text("ör. Sabah Başlangıcı, Akşam Kapanışı") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(tokens.shapes.controlRadius)
            )

            OutlinedTextField(
                value = state.description,
                onValueChange = viewModel::updateDescription,
                label = { Text("Kısa Açıklama (isteğe bağlı)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(tokens.shapes.controlRadius)
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(title = "Rutin Türü")
                SegmentedSelector(
                    options = RoutineMode.entries,
                    selected = state.mode,
                    labelFor = { it.displayNameTr },
                    onSelect = viewModel::updateMode
                )
                Text(
                    text = if (state.mode == RoutineMode.GUIDED_SEQUENCE) {
                        "Adımlar sırayla ilerler; süreli adımlarda sayaç çalışır ve alarm kapatılınca otomatik açılabilir."
                    } else {
                        "Gün içinde sırası önemli olmadan işaretlenebilen esnek alışkanlık listesi."
                    },
                    style = tokens.typography.body,
                    color = tokens.colors.inkSecondary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    title = "Aktif Günler",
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
            }

            NotAlarmCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Zaman Aralığı", style = tokens.typography.title, color = tokens.colors.inkPrimary)
                            Text(
                                text = "İsteğe bağlı saat aralığı belirleyin (ör. 21:00 – 23:30)",
                                style = tokens.typography.body,
                                color = tokens.colors.inkSecondary
                            )
                        }
                        Switch(checked = state.hasWindow, onCheckedChange = viewModel::setWindowEnabled)
                    }
                    AnimatedVisibility(visible = state.hasWindow) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { editingWindowStart = true },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(tokens.shapes.controlRadius)
                            ) {
                                Text(
                                    text = "Başlangıç: ${formatMinuteOfDay(state.windowStartMinute)}",
                                    style = tokens.typography.monoMeta,
                                    color = tokens.colors.inkPrimary
                                )
                            }
                            OutlinedButton(
                                onClick = { editingWindowEnd = true },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(tokens.shapes.controlRadius)
                            ) {
                                Text(
                                    text = "Bitiş: ${formatMinuteOfDay(state.windowEndMinute)}",
                                    style = tokens.typography.monoMeta,
                                    color = tokens.colors.inkPrimary
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = "Adımlar", trailingText = "${state.steps.size}")
                state.steps.forEachIndexed { idx, step ->
                    NotAlarmCard(contentPadding = PaddingValues(12.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${idx + 1}.",
                                    style = tokens.typography.monoMeta,
                                    color = tokens.colors.accent
                                )
                                OutlinedTextField(
                                    value = step.title,
                                    onValueChange = { viewModel.updateStepTitle(step.localKey, it) },
                                    placeholder = { Text("Adım adı...") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(tokens.shapes.controlRadius)
                                )
                                if (idx > 0) {
                                    IconButton(
                                        onClick = { viewModel.moveStep(step.localKey, -1) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Outlined.ArrowUpward, contentDescription = "Yukarı", modifier = Modifier.size(16.dp))
                                    }
                                }
                                if (idx < state.steps.lastIndex) {
                                    IconButton(
                                        onClick = { viewModel.moveStep(step.localKey, 1) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Outlined.ArrowDownward, contentDescription = "Aşağı", modifier = Modifier.size(16.dp))
                                    }
                                }
                                IconButton(
                                    onClick = { viewModel.removeStep(step.localKey) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Sil", modifier = Modifier.size(16.dp))
                                }
                            }

                            if (state.mode == RoutineMode.GUIDED_SEQUENCE) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val durations = listOf<Int?>(null, 60, 120, 180, 300, 600, 900)
                                    durations.forEach { sec ->
                                        val selected = step.durationSeconds == sec
                                        val chipShape = RoundedCornerShape(tokens.shapes.pillRadius)
                                        Box(
                                            modifier = Modifier
                                                .clip(chipShape)
                                                .background(if (selected) tokens.colors.accent else tokens.colors.surfaceSubtle)
                                                .clickable { viewModel.updateStepDuration(step.localKey, sec) }
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = if (sec == null) "Süresiz" else "${sec / 60} dk",
                                                style = tokens.typography.monoMeta,
                                                color = if (selected) tokens.colors.onAccent else tokens.colors.inkSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = viewModel::addStep,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(tokens.shapes.controlRadius)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Adım Ekle", style = tokens.typography.title)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = "Bağlı Alarmlar & Hatırlatıcılar")
                state.linkedAlarms.forEach { alarm ->
                    NotAlarmCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (alarm.deliveryType == AlarmDeliveryType.ALARM) {
                                    Icons.Outlined.Alarm
                                } else {
                                    Icons.Outlined.NotificationsNone
                                },
                                contentDescription = null,
                                tint = tokens.colors.accent
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = String.format(Locale.US, "%02d:%02d", alarm.hour, alarm.minute),
                                    style = tokens.typography.title.copy(fontFeatureSettings = "tnum"),
                                    color = tokens.colors.inkPrimary
                                )
                                Text(
                                    text = if (alarm.linkedRoutineId != null) {
                                        "Kapatınca rutini otomatik başlatır"
                                    } else {
                                        "Rutin hatırlatıcısı"
                                    },
                                    style = tokens.typography.monoMeta,
                                    color = tokens.colors.inkSecondary
                                )
                            }
                            IconButton(onClick = { viewModel.deleteRoutineAlarm(alarm.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Kaldır", tint = tokens.colors.inkMuted)
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = { showAlarmDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(tokens.shapes.controlRadius)
                ) {
                    Icon(Icons.Outlined.AlarmAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Rutin Alarmı / Hatırlatıcı Ekle", style = tokens.typography.title)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (editingWindowStart) {
        MinutePickerDialog(
            title = "Başlangıç Saati",
            initialMinuteOfDay = state.windowStartMinute,
            onDismiss = { editingWindowStart = false },
            onConfirm = {
                viewModel.updateWindowStart(it)
                editingWindowStart = false
            }
        )
    }

    if (editingWindowEnd) {
        MinutePickerDialog(
            title = "Bitiş Saati",
            initialMinuteOfDay = state.windowEndMinute,
            onDismiss = { editingWindowEnd = false },
            onConfirm = {
                viewModel.updateWindowEnd(it)
                editingWindowEnd = false
            }
        )
    }

    if (showAlarmDialog) {
        RoutineAlarmDialog(
            supportsAutoLaunch = state.mode == RoutineMode.GUIDED_SEQUENCE,
            onDismiss = { showAlarmDialog = false },
            onConfirm = { hour, minute, deliveryType, autoLaunch ->
                viewModel.attachRoutineAlarm(hour, minute, deliveryType, autoLaunch)
                showAlarmDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MinutePickerDialog(
    title: String,
    initialMinuteOfDay: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val picker = rememberTimePickerState(
        initialHour = initialMinuteOfDay / 60,
        initialMinute = initialMinuteOfDay % 60,
        is24Hour = true
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { TimePicker(state = picker) },
        confirmButton = {
            TextButton(onClick = { onConfirm(picker.hour * 60 + picker.minute) }) {
                Text("Seç")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoutineAlarmDialog(
    supportsAutoLaunch: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int, deliveryType: AlarmDeliveryType, autoLaunch: Boolean) -> Unit
) {
    val tokens = LocalAppTokens.current
    val picker = rememberTimePickerState(initialHour = 7, initialMinute = 30, is24Hour = true)
    var deliveryType by remember { mutableStateOf(AlarmDeliveryType.ALARM) }
    var autoLaunch by remember { mutableStateOf(supportsAutoLaunch) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.colors.surface,
        title = { Text("Rutin Alarmı Ekle", style = tokens.typography.headline) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TimePicker(state = picker)
                }
                SegmentedSelector(
                    options = AlarmDeliveryType.entries,
                    selected = deliveryType,
                    labelFor = {
                        if (it == AlarmDeliveryType.ALARM) "Alarm" else "Bildirim"
                    },
                    onSelect = { deliveryType = it }
                )
                if (supportsAutoLaunch && deliveryType == AlarmDeliveryType.ALARM) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Alarm kapatılınca rutini otomatik aç",
                            style = tokens.typography.body,
                            color = tokens.colors.inkPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(checked = autoLaunch, onCheckedChange = { autoLaunch = it })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onConfirm(
                    picker.hour,
                    picker.minute,
                    deliveryType,
                    autoLaunch && supportsAutoLaunch
                )
            }) {
                Text("Ekle", color = tokens.colors.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}

private fun formatMinuteOfDay(minuteOfDay: Int): String {
    val safe = minuteOfDay.coerceIn(0, 1439)
    return String.format(Locale.US, "%02d:%02d", safe / 60, safe % 60)
}
