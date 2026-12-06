package com.notalarm.app.system.alarm

import android.content.Context
import com.notalarm.app.core.database.entity.AlarmEntity
import com.notalarm.app.core.model.AlarmDeliveryType
import com.notalarm.app.core.model.DismissChallengeType
import com.notalarm.app.core.model.MathDifficulty
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class MirrorAlarmEntry(
    val id: Long,
    val triggerAtEpochMs: Long,
    val label: String,
    val deliveryType: String,
    val repeatDaysMask: Int,
    val hour: Int,
    val minute: Int,
    val challengeType: String = DismissChallengeType.SWIPE.name,
    val challengeDifficulty: String = MathDifficulty.EASY.name,
    val challengeCount: Int = 3,
    val challengeCustomText: String = "",
    val soundUri: String? = null,
    val vibrate: Boolean = true,
    val fadeInSeconds: Int = 15,
    val snoozeMinutes: Int = 10,
    val maxSnoozes: Int = 3,
    val currentSnoozeCount: Int = 0
)

@Singleton
class DirectBootAlarmMirror @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs by lazy {
        context.createDeviceProtectedStorageContext()
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun saveMirror(entries: List<MirrorAlarmEntry>) {
        prefs.edit().putString(KEY_ALARMS, encode(entries)).commit()
    }

    fun upsertEntry(entry: MirrorAlarmEntry) {
        val current = loadMirror().filterNot { it.id == entry.id } + entry
        saveMirror(current)
    }

    fun removeEntry(alarmId: Long) {
        val current = loadMirror().filterNot { it.id == alarmId }
        saveMirror(current)
    }

    fun loadMirror(): List<MirrorAlarmEntry> {
        val raw = prefs.getString(KEY_ALARMS, null).orEmpty()
        return decode(raw)
    }

    fun findEntry(alarmId: Long): MirrorAlarmEntry? = loadMirror().firstOrNull { it.id == alarmId }

    companion object {
        private const val PREFS_NAME = "direct_boot_alarms"
        private const val KEY_ALARMS = "scheduled_alarms_json"
        private val json = Json { ignoreUnknownKeys = true }

        fun encode(entries: List<MirrorAlarmEntry>): String = json.encodeToString(entries)

        fun decode(raw: String): List<MirrorAlarmEntry> {
            if (raw.isBlank()) return emptyList()
            return runCatching { json.decodeFromString<List<MirrorAlarmEntry>>(raw) }
                .getOrDefault(emptyList())
        }

        fun fromEntity(alarm: AlarmEntity, triggerAtEpochMs: Long): MirrorAlarmEntry {
            return MirrorAlarmEntry(
                id = alarm.id,
                triggerAtEpochMs = triggerAtEpochMs,
                label = alarm.label,
                deliveryType = alarm.deliveryType.name,
                repeatDaysMask = alarm.repeatDaysMask,
                hour = alarm.hour,
                minute = alarm.minute,
                challengeType = alarm.challengeType.name,
                challengeDifficulty = alarm.challengeDifficulty.name,
                challengeCount = alarm.challengeCount,
                challengeCustomText = alarm.challengeCustomText,
                soundUri = alarm.soundUri,
                vibrate = alarm.vibrate,
                fadeInSeconds = alarm.fadeInSeconds,
                snoozeMinutes = alarm.snoozeMinutes,
                maxSnoozes = alarm.maxSnoozes,
                currentSnoozeCount = alarm.currentSnoozeCount
            )
        }

        fun MirrorAlarmEntry.toFallbackEntity(): AlarmEntity {
            return AlarmEntity(
                id = id,
                label = label,
                deliveryType = AlarmDeliveryType.entries.firstOrNull { it.name == deliveryType }
                    ?: AlarmDeliveryType.ALARM,
                hour = hour,
                minute = minute,
                triggerAtEpochMs = triggerAtEpochMs,
                repeatDaysMask = repeatDaysMask,
                isEnabled = true,
                challengeType = DismissChallengeType.entries.firstOrNull { it.name == challengeType }
                    ?: DismissChallengeType.SWIPE,
                challengeDifficulty = MathDifficulty.entries.firstOrNull { it.name == challengeDifficulty }
                    ?: MathDifficulty.EASY,
                challengeCount = challengeCount,
                challengeCustomText = challengeCustomText,
                soundUri = soundUri,
                vibrate = vibrate,
                fadeInSeconds = fadeInSeconds,
                snoozeMinutes = snoozeMinutes,
                maxSnoozes = maxSnoozes,
                currentSnoozeCount = currentSnoozeCount,
                createdAt = System.currentTimeMillis()
            )
        }
    }
}
