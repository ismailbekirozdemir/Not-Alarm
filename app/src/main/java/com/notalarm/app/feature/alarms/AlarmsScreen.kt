package com.notalarm.app.feature.alarms

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.notalarm.app.core.designsystem.LocalAppTokens
import com.notalarm.app.core.designsystem.components.ClockFaceView
import com.notalarm.app.core.designsystem.components.NotAlarmCard
import com.notalarm.app.core.designsystem.components.NotAlarmEmptyState
import com.notalarm.app.core.designsystem.components.SegmentedSelector
import com.notalarm.app.core.model.AlarmDeliveryType
import com.notalarm.app.core.model.DismissChallengeType
import com.notalarm.app.domain.alarm.WeekdayMask
import com.notalarm.app.system.alarm.AlarmContracts
import com.notalarm.app.system.alarm.AlarmRingActivity
import java.util.Locale

@Composable
fun AlarmsScreen(
    onCreateAlarm: () -> Unit,
    onEditAlarm: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: AlarmsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val tokens = LocalAppTokens.current
    val context = LocalContext.current

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            uiState.ringingAlarmId?.let { activeId ->
                item {
                    NotAlarmCard(
                        highlighted = true,
                        contentPadding = PaddingValues(12.dp),
                        onClick = {
                            val ringIntent = Intent(context, AlarmRingActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                                putExtra(AlarmContracts.EXTRA_ALARM_ID, activeId)
                            }
                            context.startActivity(ringIntent)
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Alarm,
                                contentDescription = null,
                                tint = tokens.colors.accent
                            )
                            Text(
                                text = "Alarm çalıyor — Kapatma ekranını aç",
                                style = tokens.typography.title,
                                color = tokens.colors.inkPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item {
                NotAlarmCard(contentPadding = PaddingValues(18.dp)) {
                    ClockFaceView(
                        style = tokens.clockFaceStyle,
                        nextAlarmLabel = uiState.nextAlarmLabel
                    )
                }
            }

            if (!uiState.exactAlarmsAllowed) {
                item {
                    NotAlarmCard(
                        borderColor = tokens.colors.warning,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = tokens.colors.warning
                            )
                            Text(
                                text = "Tam zamanlı alarm izni verilmemiş.",
                                style = tokens.typography.body,
                                color = tokens.colors.inkPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onOpenSettings) {
                                Text("Düzelt", color = tokens.colors.accent)
                            }
                        }
                    }
                }
            }

            item {
                SegmentedSelector(
                    options = AlarmListFilter.entries,
                    selected = uiState.filter,
                    labelFor = { it.labelTr },
                    onSelect = viewModel::setFilter
                )
            }

            if (!uiState.isLoading && uiState.items.isEmpty()) {
                item {
                    NotAlarmEmptyState(
                        icon = Icons.Outlined.Alarm,
                        title = "Henüz alarm veya hatırlatıcı yok",
                        subtitle = "Bağımsız sabah alarmları kurabilir veya notlara bildirim/alarm bağlayabilirsiniz."
                    )
                }
            } else {
                items(uiState.items, key = { it.alarm.id }) { item ->
                    AlarmSummaryCard(
                        item = item,
                        onClick = { onEditAlarm(item.alarm.id) },
                        onToggle = { enabled -> viewModel.toggleAlarm(item.alarm, enabled) },
                        onDelete = { viewModel.deleteAlarm(item.alarm.id) }
                    )
                }
            }
        }

        Button(
            onClick = onCreateAlarm,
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
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = "Yeni Alarm", style = tokens.typography.title)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlarmSummaryCard(
    item: AlarmListItem,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val tokens = LocalAppTokens.current
    val alarm = item.alarm

    NotAlarmCard(
        highlighted = alarm.isEnabled,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "%02d:%02d", alarm.hour, alarm.minute),
                        style = tokens.typography.headline.copy(
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (alarm.isEnabled) tokens.colors.inkPrimary else tokens.colors.inkMuted
                    )
                    item.countdownTr?.let { countdown ->
                        Text(
                            text = countdown,
                            style = tokens.typography.monoMeta,
                            color = tokens.colors.accent,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }
                }
                if (alarm.label.isNotBlank()) {
                    Text(
                        text = alarm.label,
                        style = tokens.typography.title,
                        color = tokens.colors.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = alarm.isEnabled,
                    onCheckedChange = onToggle
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Sil",
                        tint = tokens.colors.inkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AlarmBadge(
                icon = if (alarm.deliveryType == AlarmDeliveryType.ALARM) {
                    Icons.Outlined.Alarm
                } else {
                    Icons.Outlined.NotificationsNone
                },
                text = if (alarm.deliveryType == AlarmDeliveryType.ALARM) "Alarm" else "Bildirim"
            )
            AlarmBadge(
                icon = null,
                text = WeekdayMask.formatSummaryTr(alarm.repeatDaysMask)
            )
            if (alarm.deliveryType == AlarmDeliveryType.ALARM && alarm.challengeType != DismissChallengeType.SWIPE) {
                AlarmBadge(
                    icon = null,
                    text = alarm.challengeType.displayNameTr
                )
            }
            if (alarm.deliveryType == AlarmDeliveryType.NOTIFICATION && alarm.escalateAfterMinutes != null) {
                AlarmBadge(
                    icon = null,
                    text = "+${alarm.escalateAfterMinutes}dk Alarm"
                )
            }
            item.noteTitle?.let { noteTitle ->
                AlarmBadge(
                    icon = Icons.AutoMirrored.Outlined.StickyNote2,
                    text = noteTitle.ifBlank { "Bağlı Not" }
                )
            }
            item.linkedRoutineName?.let { routineName ->
                AlarmBadge(
                    icon = Icons.Outlined.EventRepeat,
                    text = "→ $routineName"
                )
            }
        }
    }
}

@Composable
private fun AlarmBadge(
    icon: ImageVector?,
    text: String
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
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tokens.colors.accent,
                modifier = Modifier.size(13.dp)
            )
        }
        Text(
            text = text,
            style = tokens.typography.monoMeta,
            color = tokens.colors.inkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
