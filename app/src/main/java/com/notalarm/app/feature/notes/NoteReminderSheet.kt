package com.notalarm.app.feature.notes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.notalarm.app.core.designsystem.LocalAppTokens
import com.notalarm.app.core.designsystem.components.SectionHeader
import com.notalarm.app.core.designsystem.components.SegmentedSelector
import com.notalarm.app.core.model.AlarmDeliveryType
import com.notalarm.app.core.model.DismissChallengeType
import com.notalarm.app.core.model.MathDifficulty
import com.notalarm.app.domain.alarm.WeekdayMask
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteReminderSheet(
    defaultChallengeType: DismissChallengeType,
    onDismiss: () -> Unit,
    onConfirm: (
        hour: Int,
        minute: Int,
        deliveryType: AlarmDeliveryType,
        repeatDaysMask: Int,
        escalateAfterMinutes: Int?,
        challengeType: DismissChallengeType,
        challengeDifficulty: MathDifficulty,
        challengeCount: Int
    ) -> Unit
) {
    val tokens = LocalAppTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialTime = remember { LocalTime.now().plusMinutes(30) }
    val timePickerState = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute,
        is24Hour = true
    )

    var deliveryType by remember { mutableStateOf(AlarmDeliveryType.NOTIFICATION) }
    var repeatDaysMask by remember { mutableIntStateOf(WeekdayMask.NONE) }
    var enableEscalation by remember { mutableStateOf(false) }
    var escalateMinutes by remember { mutableIntStateOf(15) }
    var challengeType by remember { mutableStateOf(defaultChallengeType) }
    var challengeDifficulty by remember { mutableStateOf(MathDifficulty.EASY) }
    var challengeCount by remember { mutableIntStateOf(2) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.colors.surface,
        contentColor = tokens.colors.inkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Nota Hatırlatıcı Bağla",
                style = tokens.typography.headline,
                color = tokens.colors.inkPrimary
            )

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TimePicker(state = timePickerState)
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SectionHeader(title = "Teslimat Türü")
                SegmentedSelector(
                    options = AlarmDeliveryType.entries,
                    selected = deliveryType,
                    labelFor = {
                        when (it) {
                            AlarmDeliveryType.NOTIFICATION -> "Bildirim"
                            AlarmDeliveryType.ALARM -> "Tam Ekran Alarm"
                        }
                    },
                    onSelect = { deliveryType = it }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    title = "Tekrar",
                    trailingText = WeekdayMask.formatSummaryTr(repeatDaysMask)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    WeekdayMask.orderedDays.forEach { day ->
                        val selected = WeekdayMask.matches(repeatDaysMask, day)
                        val dayShape = RoundedCornerShape(tokens.shapes.controlRadius)
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(dayShape)
                                .background(
                                    if (selected) tokens.colors.accent else tokens.colors.surfaceSubtle
                                )
                                .then(
                                    if (!selected && tokens.shapes.usesBorders) {
                                        Modifier.border(tokens.shapes.borderWidth, tokens.colors.border, dayShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable {
                                    repeatDaysMask = WeekdayMask.withDay(repeatDaysMask, day, !selected)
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

            AnimatedVisibility(visible = deliveryType == AlarmDeliveryType.NOTIFICATION) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "İlgilenmezsem Alarma Yükselt",
                                style = tokens.typography.title,
                                color = tokens.colors.inkPrimary
                            )
                            Text(
                                text = "Bildirim kapatılmazsa seçilen süre sonunda alarm çalar",
                                style = tokens.typography.body,
                                color = tokens.colors.inkSecondary
                            )
                        }
                        Switch(
                            checked = enableEscalation,
                            onCheckedChange = { enableEscalation = it }
                        )
                    }
                    if (enableEscalation) {
                        SegmentedSelector(
                            options = listOf(10, 15, 30),
                            selected = escalateMinutes,
                            labelFor = { "$it dk sonra" },
                            onSelect = { escalateMinutes = it }
                        )
                    }
                }
            }

            AnimatedVisibility(visible = deliveryType == AlarmDeliveryType.ALARM) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = "Alarm Kapatma Görevi")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DismissChallengeType.entries.forEach { type ->
                            val selected = challengeType == type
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
                                    .clickable { challengeType = type }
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

                    if (challengeType == DismissChallengeType.MATH) {
                        SegmentedSelector(
                            options = MathDifficulty.entries,
                            selected = challengeDifficulty,
                            labelFor = { it.displayNameTr },
                            onSelect = { challengeDifficulty = it }
                        )
                        SegmentedSelector(
                            options = listOf(1, 2, 3, 5),
                            selected = challengeCount,
                            labelFor = { "$it soru" },
                            onSelect = { challengeCount = it }
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onConfirm(
                        timePickerState.hour,
                        timePickerState.minute,
                        deliveryType,
                        repeatDaysMask,
                        if (deliveryType == AlarmDeliveryType.NOTIFICATION && enableEscalation) escalateMinutes else null,
                        challengeType,
                        challengeDifficulty,
                        challengeCount
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(tokens.shapes.controlRadius),
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.colors.accent,
                    contentColor = tokens.colors.onAccent
                )
            ) {
                Text(
                    text = "Hatırlatıcıyı Kaydet",
                    style = tokens.typography.title
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
