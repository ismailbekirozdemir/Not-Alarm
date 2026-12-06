package com.notalarm.app.core.database

import androidx.room.TypeConverter
import com.notalarm.app.core.model.AlarmDeliveryType
import com.notalarm.app.core.model.AttachmentType
import com.notalarm.app.core.model.DismissChallengeType
import com.notalarm.app.core.model.MathDifficulty
import com.notalarm.app.core.model.RoutineMode

class RoomConverters {

    @TypeConverter
    fun fromAttachmentType(value: AttachmentType): String = value.name

    @TypeConverter
    fun toAttachmentType(raw: String): AttachmentType =
        AttachmentType.entries.firstOrNull { it.name == raw } ?: AttachmentType.IMAGE

    @TypeConverter
    fun fromAlarmDeliveryType(value: AlarmDeliveryType): String = value.name

    @TypeConverter
    fun toAlarmDeliveryType(raw: String): AlarmDeliveryType =
        AlarmDeliveryType.entries.firstOrNull { it.name == raw } ?: AlarmDeliveryType.ALARM

    @TypeConverter
    fun fromDismissChallengeType(value: DismissChallengeType): String = value.name

    @TypeConverter
    fun toDismissChallengeType(raw: String): DismissChallengeType =
        DismissChallengeType.entries.firstOrNull { it.name == raw } ?: DismissChallengeType.SWIPE

    @TypeConverter
    fun fromMathDifficulty(value: MathDifficulty): String = value.name

    @TypeConverter
    fun toMathDifficulty(raw: String): MathDifficulty =
        MathDifficulty.entries.firstOrNull { it.name == raw } ?: MathDifficulty.EASY

    @TypeConverter
    fun fromRoutineMode(value: RoutineMode): String = value.name

    @TypeConverter
    fun toRoutineMode(raw: String): RoutineMode =
        RoutineMode.entries.firstOrNull { it.name == raw } ?: RoutineMode.GUIDED_SEQUENCE
}
