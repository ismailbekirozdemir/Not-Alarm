package com.notalarm.app.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.notalarm.app.core.model.AlarmDeliveryType
import com.notalarm.app.core.model.DismissChallengeType
import com.notalarm.app.core.model.MathDifficulty

@Entity(
    tableName = "alarms",
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["noteId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["linkedRoutineId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("noteId"),
        Index("routineId"),
        Index("linkedRoutineId"),
        Index("isEnabled")
    ]
)
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val label: String = "",
    val noteId: Long? = null,
    val routineId: Long? = null,
    val linkedRoutineId: Long? = null,
    val deliveryType: AlarmDeliveryType = AlarmDeliveryType.ALARM,
    val escalateAfterMinutes: Int? = null,
    val hour: Int,
    val minute: Int,
    val triggerAtEpochMs: Long? = null,
    val repeatDaysMask: Int = 0,
    val isEnabled: Boolean = true,
    val challengeType: DismissChallengeType = DismissChallengeType.SWIPE,
    val challengeDifficulty: MathDifficulty = MathDifficulty.EASY,
    val challengeCount: Int = 3,
    val challengeCustomText: String = "",
    val soundUri: String? = null,
    val vibrate: Boolean = true,
    val fadeInSeconds: Int = 15,
    val snoozeMinutes: Int = 10,
    val maxSnoozes: Int = 3,
    val currentSnoozeCount: Int = 0,
    val createdAt: Long
)
