package com.notalarm.app.system.alarm

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.UserManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.ServiceCompat
import com.notalarm.app.core.database.entity.AlarmEntity
import com.notalarm.app.core.database.repository.AlarmRepository
import com.notalarm.app.core.database.repository.NoteRepository
import com.notalarm.app.domain.alarm.NextTriggerCalculator
import com.notalarm.app.system.alarm.DirectBootAlarmMirror.Companion.toFallbackEntity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AlarmForegroundService : Service() {

    @Inject lateinit var alarmRepository: AlarmRepository
    @Inject lateinit var noteRepository: NoteRepository
    @Inject lateinit var alarmScheduler: AlarmScheduler
    @Inject lateinit var directBootMirror: DirectBootAlarmMirror
    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var activeAlarmState: ActiveAlarmState

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var fadeJob: Job? = null
    private var autoSilenceJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var screenWakeLock: PowerManager.WakeLock? = null
    private var activeAlarmId: Long = -1L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        val alarmId = intent?.getLongExtra(AlarmContracts.EXTRA_ALARM_ID, activeAlarmId) ?: activeAlarmId

        when (action) {
            AlarmContracts.ACTION_DISMISS_ALARM -> {
                activeAlarmState.clearRinging(alarmId)
                serviceScope.launch(Dispatchers.IO) {
                    finalizeAlarmOnDismiss(alarmId)
                    stopRingingAndSelf()
                }
            }

            AlarmContracts.ACTION_SNOOZE_ALARM -> {
                activeAlarmState.clearRinging(alarmId)
                serviceScope.launch(Dispatchers.IO) {
                    val alarm = loadAlarmSafe(alarmId)
                    if (alarm != null && alarm.currentSnoozeCount < alarm.maxSnoozes) {
                        alarmScheduler.scheduleSnooze(alarm, alarm.snoozeMinutes)
                    }
                    stopRingingAndSelf()
                }
            }

            else -> {
                if (alarmId <= 0L) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                activeAlarmId = alarmId
                activeAlarmState.setRinging(alarmId)
                acquireWakeLock()
                wakeScreenBrieflyIfOff()

                val extraLabel = intent?.getStringExtra(AlarmContracts.EXTRA_ALARM_LABEL).orEmpty()
                val extraHour = intent?.getIntExtra(AlarmContracts.EXTRA_ALARM_HOUR, -1) ?: -1
                val extraMinute = intent?.getIntExtra(AlarmContracts.EXTRA_ALARM_MINUTE, -1) ?: -1
                val extraSnippet = intent?.getStringExtra(AlarmContracts.EXTRA_NOTE_SNIPPET)

                // Enter foreground immediately with the full-screen notification
                val initialNotif = notificationHelper.buildAlarmForegroundNotification(
                    alarmId = alarmId,
                    label = extraLabel.ifBlank { "Alarm" },
                    hour = if (extraHour in 0..23) extraHour else 0,
                    minute = if (extraMinute in 0..59) extraMinute else 0,
                    noteSnippet = extraSnippet
                )
                startForegroundCompat(alarmId, initialNotif)
                launchAlarmRingActivity(alarmId)

                serviceScope.launch {
                    val alarm = loadAlarmSafe(alarmId)
                    if (alarm == null) {
                        stopRingingAndSelf()
                        return@launch
                    }
                    val noteSnippet = extraSnippet ?: loadNoteSnippetSafe(alarm.noteId)
                    val richNotif = notificationHelper.buildAlarmForegroundNotification(
                        alarmId = alarmId,
                        label = alarm.label,
                        hour = alarm.hour,
                        minute = alarm.minute,
                        noteSnippet = noteSnippet
                    )
                    startForegroundCompat(alarmId, richNotif)
                    startAlarmAudio(alarm)
                    if (alarm.vibrate) startVibration()
                    scheduleAutoSilence(alarm)
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundCompat(alarmId: Long, notification: android.app.Notification) {
        val notifId = NotificationHelper.alarmForegroundNotificationId(alarmId)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                notifId,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(notifId, notification)
        }
    }

    private suspend fun loadAlarmSafe(alarmId: Long): AlarmEntity? {
        val userManager = getSystemService(Context.USER_SERVICE) as UserManager
        return if (userManager.isUserUnlocked) {
            alarmRepository.getAlarmById(alarmId) ?: directBootMirror.findEntry(alarmId)?.toFallbackEntity()
        } else {
            directBootMirror.findEntry(alarmId)?.toFallbackEntity()
        }
    }

    private suspend fun loadNoteSnippetSafe(noteId: Long?): String? {
        if (noteId == null) return null
        val userManager = getSystemService(Context.USER_SERVICE) as UserManager
        if (!userManager.isUserUnlocked) return null
        val detail = noteRepository.getNoteById(noteId) ?: return null
        return detail.note.title.ifBlank {
            detail.note.body.ifBlank {
                detail.checklistItems.firstOrNull()?.text.orEmpty()
            }
        }.takeIf { it.isNotBlank() }
    }

    private suspend fun finalizeAlarmOnDismiss(alarmId: Long) {
        if (alarmId <= 0L) return
        val userManager = getSystemService(Context.USER_SERVICE) as UserManager
        if (!userManager.isUserUnlocked) {
            directBootMirror.removeEntry(alarmId)
            return
        }
        val alarm = alarmRepository.getAlarmById(alarmId) ?: return
        if (alarm.repeatDaysMask != 0) {
            val next = NextTriggerCalculator.computeNextTrigger(
                hour = alarm.hour,
                minute = alarm.minute,
                repeatDaysMask = alarm.repeatDaysMask
            )
            alarmRepository.updateTriggerState(alarmId, next, 0, true)
            alarmScheduler.syncAlarm(alarm.copy(triggerAtEpochMs = next, currentSnoozeCount = 0, isEnabled = true))
        } else {
            alarmRepository.updateTriggerState(alarmId, null, 0, false)
            alarmScheduler.cancelAlarm(alarmId)
        }
    }

    private fun startAlarmAudio(alarm: AlarmEntity) {
        stopAudioAndVibration()
        val uri = alarm.soundUri?.let { Uri.parse(it) }
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val player = MediaPlayer()
        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setLegacyStreamType(AudioManager.STREAM_ALARM)
                    .build()
            )
            if (uri != null) {
                player.setDataSource(this, uri)
            }
            player.isLooping = true
            player.prepare()
            val fadeSeconds = alarm.fadeInSeconds.coerceIn(0, 60)
            if (fadeSeconds > 0) {
                player.setVolume(0.08f, 0.08f)
                player.start()
                fadeJob = serviceScope.launch {
                    val steps = fadeSeconds * 4
                    for (step in 1..steps) {
                        if (!isActive) break
                        val vol = (0.08f + (0.92f * step / steps.toFloat())).coerceIn(0.08f, 1f)
                        runCatching { player.setVolume(vol, vol) }
                        delay(250L)
                    }
                }
            } else {
                player.setVolume(1f, 1f)
                player.start()
            }
            mediaPlayer = player
        } catch (_: Exception) {
            runCatching { player.release() }
        }
    }

    private fun startVibration() {
        val pattern = longArrayOf(0L, 650L, 450L)
        val effect = VibrationEffect.createWaveform(pattern, 0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator.vibrate(effect)
        } else {
            @Suppress("DEPRECATION")
            val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            vibrator.vibrate(effect)
        }
    }

    private fun scheduleAutoSilence(alarm: AlarmEntity) {
        autoSilenceJob?.cancel()
        autoSilenceJob = serviceScope.launch {
            delay(AUTO_SILENCE_MS)
            kotlinx.coroutines.withContext(Dispatchers.IO) {
                finalizeAlarmOnDismiss(alarm.id)
            }
            notificationHelper.showMissedAlarmNotification(
                alarmId = alarm.id,
                label = alarm.label,
                hour = alarm.hour,
                minute = alarm.minute
            )
            stopRingingAndSelf()
        }
    }

    private fun stopAudioAndVibration() {
        fadeJob?.cancel()
        fadeJob = null
        autoSilenceJob?.cancel()
        autoSilenceJob = null
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator.cancel()
        } else {
            @Suppress("DEPRECATION")
            val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            vibrator.cancel()
        }
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "notalarm:AlarmRingWakeLock")
            .apply { acquire(AUTO_SILENCE_MS) }
    }

    @Suppress("DEPRECATION")
    private fun wakeScreenBrieflyIfOff() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!pm.isInteractive) {
            runCatching {
                screenWakeLock?.let { if (it.isHeld) it.release() }
                screenWakeLock = pm.newWakeLock(
                    PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                    "notalarm:AlarmScreenWakeLock"
                ).apply { acquire(3_500L) }
            }
        }
    }

    private fun launchAlarmRingActivity(alarmId: Long) {
        val ringIntent = Intent(this, AlarmRingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_NO_USER_ACTION
            putExtra(AlarmContracts.EXTRA_ALARM_ID, alarmId)
        }
        runCatching { startActivity(ringIntent) }
    }

    private fun stopRingingAndSelf() {
        serviceScope.launch(Dispatchers.Main.immediate) {
            stopAudioAndVibration()
            activeAlarmState.clearRinging(activeAlarmId)
            if (activeAlarmId > 0L) {
                notificationHelper.cancelAlarmNotification(activeAlarmId)
            }
            sendBroadcast(
                Intent(AlarmContracts.ACTION_ALARM_RING_FINISHED).setPackage(packageName)
            )
            runCatching {
                if (wakeLock?.isHeld == true) wakeLock?.release()
                if (screenWakeLock?.isHeld == true) screenWakeLock?.release()
            }
            wakeLock = null
            screenWakeLock = null
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onDestroy() {
        stopAudioAndVibration()
        activeAlarmState.clearRinging(activeAlarmId)
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
            if (screenWakeLock?.isHeld == true) screenWakeLock?.release()
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val AUTO_SILENCE_MS = 10 * 60_000L
    }
}
