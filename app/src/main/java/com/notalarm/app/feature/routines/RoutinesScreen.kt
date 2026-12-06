package com.notalarm.app.feature.routines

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.notalarm.app.core.designsystem.LocalAppTokens
import com.notalarm.app.core.designsystem.components.NotAlarmCard
import com.notalarm.app.core.designsystem.components.NotAlarmEmptyState
import com.notalarm.app.core.designsystem.components.SectionHeader
import com.notalarm.app.core.model.RoutineMode
import com.notalarm.app.domain.alarm.WeekdayMask
import com.notalarm.app.domain.routine.DayCompletionStatus
import java.util.Locale

@Composable
fun RoutinesScreen(
    onCreateRoutine: () -> Unit,
    onEditRoutine: (Long) -> Unit,
    onStartRunner: (Long) -> Unit,
    viewModel: RoutinesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val tokens = LocalAppTokens.current
    var historyDialogCard by remember { mutableStateOf<RoutineCardModel?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!uiState.isLoading && uiState.todayRoutines.isEmpty() && uiState.otherRoutines.isEmpty()) {
                item {
                    NotAlarmEmptyState(
                        icon = Icons.Outlined.EventRepeat,
                        title = "Henüz rutin tanımlanmadı",
                        subtitle = "Adımlı sabah akışları veya gün içi esnek kontrol listeleri ekleyip alarmlara bağlayabilirsiniz."
                    )
                }
            } else {
                if (uiState.todayRoutines.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = "Bugünün Rutinleri",
                            trailingText = "${uiState.todayRoutines.size}"
                        )
                    }
                    items(uiState.todayRoutines, key = { it.routineWithSteps.routine.id }) { card ->
                        RoutineSummaryCard(
                            model = card,
                            onStartRunner = { onStartRunner(card.routineWithSteps.routine.id) },
                            onEdit = { onEditRoutine(card.routineWithSteps.routine.id) },
                            onShowHistory = { historyDialogCard = card },
                            onDelete = { viewModel.deleteRoutine(card.routineWithSteps.routine.id) },
                            onToggleStep = { stepId, currentlyDone ->
                                viewModel.toggleStepCompletion(
                                    card.routineWithSteps.routine.id,
                                    stepId,
                                    currentlyDone
                                )
                            }
                        )
                    }
                }

                if (uiState.otherRoutines.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        SectionHeader(
                            title = "Diğer Günlerin Rutinleri",
                            trailingText = "${uiState.otherRoutines.size}"
                        )
                    }
                    items(uiState.otherRoutines, key = { it.routineWithSteps.routine.id }) { card ->
                        RoutineSummaryCard(
                            model = card,
                            onStartRunner = { onStartRunner(card.routineWithSteps.routine.id) },
                            onEdit = { onEditRoutine(card.routineWithSteps.routine.id) },
                            onShowHistory = { historyDialogCard = card },
                            onDelete = { viewModel.deleteRoutine(card.routineWithSteps.routine.id) },
                            onToggleStep = { stepId, currentlyDone ->
                                viewModel.toggleStepCompletion(
                                    card.routineWithSteps.routine.id,
                                    stepId,
                                    currentlyDone
                                )
                            }
                        )
                    }
                }
            }
        }

        Button(
            onClick = onCreateRoutine,
            shape = RoundedCornerShape(tokens.shapes.controlRadius),
            colors = ButtonDefaults.buttonColors(
                containerColor = tokens.colors.accent,
                contentColor = tokens.colors.onAccent
            ),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .height(48.dp)
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = "Yeni Rutin", style = tokens.typography.title)
        }
    }

    historyDialogCard?.let { card ->
        RoutineHistory28Dialog(
            model = card,
            onDismiss = { historyDialogCard = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoutineSummaryCard(
    model: RoutineCardModel,
    onStartRunner: () -> Unit,
    onEdit: () -> Unit,
    onShowHistory: () -> Unit,
    onDelete: () -> Unit,
    onToggleStep: (stepId: Long, currentlyDone: Boolean) -> Unit
) {
    val tokens = LocalAppTokens.current
    val haptic = LocalHapticFeedback.current
    val routine = model.routineWithSteps.routine
    val progress = model.todayProgress

    NotAlarmCard(
        highlighted = progress.isCompletedToday,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = routine.name,
                    style = tokens.typography.title,
                    color = tokens.colors.inkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (routine.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = routine.description,
                        style = tokens.typography.body,
                        color = tokens.colors.inkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onShowHistory, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = "28 Günlük İz",
                        tint = tokens.colors.inkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Düzenle",
                        tint = tokens.colors.inkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Sil",
                        tint = tokens.colors.inkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RoutineTagPill(routine.mode.displayNameTr)
            RoutineTagPill(WeekdayMask.formatSummaryTr(routine.repeatDaysMask))
            model.windowLabel?.let { RoutineTagPill(it) }
            model.linkedAlarms.firstOrNull()?.let { alarm ->
                val timeStr = String.format(Locale.US, "%02d:%02d", alarm.hour, alarm.minute)
                RoutineTagPill(
                    text = if (alarm.linkedRoutineId == routine.id) "$timeStr alarmıyla başlar" else "$timeStr hatırlatıcı",
                    showAlarmIcon = true
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LinearProgressIndicator(
                progress = { progress.ratio },
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(tokens.shapes.pillRadius)),
                color = if (progress.isCompletedToday) tokens.colors.success else tokens.colors.accent,
                trackColor = tokens.colors.surfaceSubtle
            )
            Text(
                text = "${progress.completedSteps}/${progress.totalSteps}",
                style = tokens.typography.monoMeta,
                color = if (progress.isCompletedToday) tokens.colors.success else tokens.colors.inkSecondary
            )
        }

        if (routine.mode == RoutineMode.DAILY_CHECKLIST && model.sortedSteps.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                model.sortedSteps.forEach { step ->
                    val done = step.id in progress.completedStepIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(tokens.shapes.controlRadius))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleStep(step.id, done)
                            }
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (done) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                            contentDescription = null,
                            tint = if (done) tokens.colors.success else tokens.colors.inkSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = step.title,
                            style = tokens.typography.body.copy(
                                textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (done) tokens.colors.inkMuted else tokens.colors.inkPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable(onClick = onShowHistory)
            ) {
                model.last7Days.forEach { status ->
                    ConsistencyDot(status = status, sizeDp = 10)
                }
            }

            if (routine.mode == RoutineMode.GUIDED_SEQUENCE) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(tokens.shapes.controlRadius))
                        .background(if (progress.isCompletedToday) tokens.colors.surfaceSubtle else tokens.colors.accent)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onStartRunner()
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        tint = if (progress.isCompletedToday) tokens.colors.inkPrimary else tokens.colors.onAccent,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = if (progress.isCompletedToday) "Tekrar Başlat" else "Başlat",
                        style = tokens.typography.label,
                        color = if (progress.isCompletedToday) tokens.colors.inkPrimary else tokens.colors.onAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun RoutineTagPill(
    text: String,
    showAlarmIcon: Boolean = false
) {
    val tokens = LocalAppTokens.current
    val shape = RoundedCornerShape(tokens.shapes.pillRadius)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(tokens.colors.surfaceSubtle)
            .then(
                if (tokens.shapes.usesBorders) {
                    Modifier.border(tokens.shapes.borderWidth, tokens.colors.border, shape)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (showAlarmIcon) {
            Icon(
                imageVector = Icons.Outlined.Alarm,
                contentDescription = null,
                tint = tokens.colors.accent,
                modifier = Modifier.size(12.dp)
            )
        }
        Text(
            text = text,
            style = tokens.typography.monoMeta,
            color = tokens.colors.inkSecondary
        )
    }
}

@Composable
private fun ConsistencyDot(
    status: DayCompletionStatus,
    sizeDp: Int
) {
    val tokens = LocalAppTokens.current
    val fillColor = when (status) {
        DayCompletionStatus.COMPLETED -> tokens.colors.accent
        DayCompletionStatus.PARTIAL -> tokens.colors.warning
        DayCompletionStatus.MISSED -> tokens.colors.surfaceHighlight
        DayCompletionStatus.NOT_SCHEDULED -> Color.Transparent
    }
    val borderColor = when (status) {
        DayCompletionStatus.NOT_SCHEDULED -> tokens.colors.border
        else -> fillColor
    }
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(fillColor)
            .border(1.dp, borderColor, CircleShape)
    )
}

@Composable
private fun RoutineHistory28Dialog(
    model: RoutineCardModel,
    onDismiss: () -> Unit
) {
    val tokens = LocalAppTokens.current
    val completedCount = model.last28Days.count { it == DayCompletionStatus.COMPLETED }
    val scheduledCount = model.last28Days.count { it != DayCompletionStatus.NOT_SCHEDULED }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.colors.surface,
        titleContentColor = tokens.colors.inkPrimary,
        textContentColor = tokens.colors.inkSecondary,
        title = {
            Text(
                text = model.routineWithSteps.routine.name,
                style = tokens.typography.headline
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Son 28 gün: $completedCount / ${scheduledCount.coerceAtLeast(1)} planlı gün tamamlandı",
                    style = tokens.typography.monoMeta,
                    color = tokens.colors.inkPrimary
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    model.last28Days.chunked(7).forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            week.forEach { dayStatus ->
                                ConsistencyDot(status = dayStatus, sizeDp = 20)
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LegendItem(DayCompletionStatus.COMPLETED, "Tam")
                    LegendItem(DayCompletionStatus.PARTIAL, "Kısmi")
                    LegendItem(DayCompletionStatus.MISSED, "Eksik")
                    LegendItem(DayCompletionStatus.NOT_SCHEDULED, "Boş")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Kapat", color = tokens.colors.accent)
            }
        }
    )
}

@Composable
private fun LegendItem(status: DayCompletionStatus, label: String) {
    val tokens = LocalAppTokens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        ConsistencyDot(status = status, sizeDp = 10)
        Text(text = label, style = tokens.typography.monoMeta, color = tokens.colors.inkSecondary)
    }
}
