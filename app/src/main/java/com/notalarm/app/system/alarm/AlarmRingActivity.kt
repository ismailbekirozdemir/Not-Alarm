package com.notalarm.app.system.alarm

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.os.UserManager
import android.view.WindowManager
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.notalarm.app.MainActivity
import com.notalarm.app.core.database.entity.NoteWithDetails
import com.notalarm.app.core.designsystem.LocalAppTokens
import com.notalarm.app.core.designsystem.NotAlarmTheme
import com.notalarm.app.core.designsystem.components.ClockFaceView
import com.notalarm.app.core.designsystem.components.NotAlarmCard
import com.notalarm.app.core.model.AttachmentType
import com.notalarm.app.domain.alarm.DismissChallenge
import com.notalarm.app.feature.alarms.ring.AlarmRingUiState
import com.notalarm.app.feature.alarms.ring.AlarmRingViewModel
import com.notalarm.app.feature.alarms.ring.MathDismissChallenge
import com.notalarm.app.feature.alarms.ring.ShakeDismissChallenge
import com.notalarm.app.feature.alarms.ring.SwipeDismissChallenge
import com.notalarm.app.feature.alarms.ring.TypingDismissChallenge
import dagger.hilt.android.AndroidEntryPoint
import java.io.File

@AndroidEntryPoint
class AlarmRingActivity : ComponentActivity() {

    private val viewModel: AlarmRingViewModel by viewModels()
    private var alarmId: Long = -1L

    private val ringFinishedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AlarmContracts.ACTION_ALARM_RING_FINISHED) {
                finishAndRemoveTask()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureLockScreenWindow()
        enableEdgeToEdge()
        ContextCompat.registerReceiver(
            this,
            ringFinishedReceiver,
            IntentFilter(AlarmContracts.ACTION_ALARM_RING_FINISHED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        alarmId = intent.getLongExtra(AlarmContracts.EXTRA_ALARM_ID, -1L)
        val userManager = getSystemService(Context.USER_SERVICE) as UserManager
        viewModel.loadAlarm(alarmId, userManager.isUserUnlocked)

        setContent {
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            BackHandler(enabled = true) {
                // Intentionally block accidental back-dismiss while alarm is active
            }

            NotAlarmTheme(preferences = prefs) {
                AlarmRingScreen(
                    uiState = uiState,
                    clockFaceStyle = prefs.clockFaceStyle,
                    onSnooze = { snoozeAlarm() },
                    onDismiss = { dismissAlarm(uiState.alarm?.linkedRoutineId) }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        alarmId = intent.getLongExtra(AlarmContracts.EXTRA_ALARM_ID, -1L)
        val userManager = getSystemService(Context.USER_SERVICE) as UserManager
        viewModel.loadAlarm(alarmId, userManager.isUserUnlocked)
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(ringFinishedReceiver) }
        super.onDestroy()
    }

    private fun configureLockScreenWindow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun snoozeAlarm() {
        val serviceIntent = Intent(this, AlarmForegroundService::class.java).apply {
            action = AlarmContracts.ACTION_SNOOZE_ALARM
            putExtra(AlarmContracts.EXTRA_ALARM_ID, alarmId)
        }
        startService(serviceIntent)
        finishAndRemoveTask()
    }

    private fun dismissAlarm(linkedRoutineId: Long?) {
        val serviceIntent = Intent(this, AlarmForegroundService::class.java).apply {
            action = AlarmContracts.ACTION_DISMISS_ALARM
            putExtra(AlarmContracts.EXTRA_ALARM_ID, alarmId)
        }
        startService(serviceIntent)

        if (linkedRoutineId != null && linkedRoutineId > 0L) {
            val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            if (keyguard.isKeyguardLocked) {
                keyguard.requestDismissKeyguard(
                    this,
                    object : KeyguardManager.KeyguardDismissCallback() {
                        override fun onDismissSucceeded() {
                            launchRoutineRunner(linkedRoutineId)
                        }

                        override fun onDismissCancelled() {
                            finishAndRemoveTask()
                        }
                    }
                )
            } else {
                launchRoutineRunner(linkedRoutineId)
            }
        } else {
            finishAndRemoveTask()
        }
    }

    private fun launchRoutineRunner(routineId: Long) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AlarmContracts.EXTRA_LAUNCH_ROUTINE_ID, routineId)
        }
        startActivity(intent)
        finishAndRemoveTask()
    }
}

@Composable
private fun AlarmRingScreen(
    uiState: AlarmRingUiState,
    clockFaceStyle: com.notalarm.app.core.datastore.ClockFaceStyle,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalAppTokens.current
    val alarm = uiState.alarm

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = tokens.colors.canvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                NotAlarmCard(contentPadding = PaddingValues(18.dp)) {
                    ClockFaceView(
                        style = clockFaceStyle,
                        compact = true,
                        nextAlarmLabel = alarm?.label?.ifBlank { "Alarm" } ?: "Alarm"
                    )
                }

                uiState.linkedRoutine?.let { routine ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(tokens.shapes.controlRadius))
                            .background(tokens.colors.surfaceSubtle)
                            .border(tokens.shapes.borderWidth, tokens.colors.border, RoundedCornerShape(tokens.shapes.controlRadius))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EventRepeat,
                            contentDescription = null,
                            tint = tokens.colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Kapatınca başlayacak rutin: ${routine.name}",
                            style = tokens.typography.label,
                            color = tokens.colors.inkPrimary
                        )
                    }
                }

                uiState.linkedNote?.let { note ->
                    LinkedNoteRingPreview(note = note)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                when (val challenge = uiState.challenge) {
                    DismissChallenge.Swipe -> SwipeDismissChallenge(onSuccess = onDismiss)
                    is DismissChallenge.Math -> MathDismissChallenge(
                        problems = uiState.mathProblems,
                        onSuccess = onDismiss
                    )
                    is DismissChallenge.Typing -> TypingDismissChallenge(
                        promptText = challenge.promptText,
                        onSuccess = onDismiss
                    )
                    is DismissChallenge.Shake -> ShakeDismissChallenge(
                        requiredShakes = challenge.requiredShakes,
                        onSuccess = onDismiss
                    )
                }

                if (alarm != null && alarm.currentSnoozeCount < alarm.maxSnoozes) {
                    OutlinedButton(
                        onClick = onSnooze,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(tokens.shapes.controlRadius)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Snooze,
                            contentDescription = null,
                            tint = tokens.colors.inkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = "Ertele (${alarm.snoozeMinutes} dk • Kalan: ${alarm.maxSnoozes - alarm.currentSnoozeCount})",
                            style = tokens.typography.label,
                            color = tokens.colors.inkPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LinkedNoteRingPreview(note: NoteWithDetails) {
    val tokens = LocalAppTokens.current
    val firstPhoto = note.attachments.firstOrNull { it.type == AttachmentType.IMAGE }

    NotAlarmCard(
        containerColor = tokens.colors.noteSurface(note.note.tintKey),
        contentPadding = PaddingValues(14.dp)
    ) {
        Text(
            text = "BAĞLI NOT",
            style = tokens.typography.monoMeta,
            color = tokens.colors.inkMuted
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = note.note.title.ifBlank { "Başlıksız Not" },
            style = tokens.typography.title,
            color = tokens.colors.inkPrimary
        )
        if (note.note.body.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = note.note.body,
                style = tokens.typography.body,
                color = tokens.colors.inkSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        val items = note.checklistItems.sortedBy { it.position }.take(3)
        if (items.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items.forEach { item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (item.isChecked) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                            contentDescription = null,
                            tint = if (item.isChecked) tokens.colors.accent else tokens.colors.inkMuted,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = item.text,
                            style = tokens.typography.body,
                            color = tokens.colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        if (firstPhoto != null) {
            Spacer(modifier = Modifier.height(10.dp))
            AsyncImage(
                model = File(firstPhoto.filePath),
                contentDescription = "Not görseli",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(108.dp)
                    .clip(RoundedCornerShape(tokens.shapes.controlRadius))
            )
        }
    }
}
