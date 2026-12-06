package com.notalarm.app.alarm

import com.notalarm.app.core.database.entity.AlarmEntity
import com.notalarm.app.core.model.AlarmDeliveryType
import com.notalarm.app.core.model.DismissChallengeType
import com.notalarm.app.core.model.MathDifficulty
import com.notalarm.app.domain.alarm.DismissChallenge
import com.notalarm.app.domain.alarm.WeekdayMask
import com.notalarm.app.system.alarm.DirectBootAlarmMirror
import com.notalarm.app.system.alarm.DirectBootAlarmMirror.Companion.toFallbackEntity
import com.notalarm.app.system.alarm.MirrorAlarmEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectBootMirrorAndChallengeTest {

    @Test
    fun mirrorSerialization_roundtripsCleanlyAndHandlesCorruptInput() {
        val entries = listOf(
            MirrorAlarmEntry(
                id = 7L,
                triggerAtEpochMs = 1_750_000_000_000L,
                label = "Sabah",
                deliveryType = AlarmDeliveryType.ALARM.name,
                repeatDaysMask = WeekdayMask.WEEKDAYS,
                hour = 7,
                minute = 30,
                challengeType = DismissChallengeType.MATH.name,
                challengeDifficulty = MathDifficulty.MEDIUM.name,
                challengeCount = 3,
                fadeInSeconds = 20,
                snoozeMinutes = 10,
                maxSnoozes = 3,
                currentSnoozeCount = 1
            )
        )

        val encoded = DirectBootAlarmMirror.encode(entries)
        val decoded = DirectBootAlarmMirror.decode(encoded)
        assertEquals(entries, decoded)

        val fallback = decoded.first().toFallbackEntity()
        assertEquals(DismissChallengeType.MATH, fallback.challengeType)
        assertEquals(MathDifficulty.MEDIUM, fallback.challengeDifficulty)
        assertEquals(1, fallback.currentSnoozeCount)

        assertTrue(DirectBootAlarmMirror.decode("{not-valid-json").isEmpty())
    }

    @Test
    fun dismissChallenge_fromAlarm_resolvesTypingFallbackOrder() {
        val base = AlarmEntity(
            id = 1L,
            hour = 8,
            minute = 0,
            challengeType = DismissChallengeType.TYPING,
            challengeCustomText = "   ",
            createdAt = 1L
        )
        val withNote = DismissChallenge.fromAlarm(base, linkedNoteTitle = "İlaç içmeyi unutma")
        assertEquals(DismissChallenge.Typing("İlaç içmeyi unutma"), withNote)

        val withDefault = DismissChallenge.fromAlarm(base, linkedNoteTitle = null)
        assertEquals(DismissChallenge.Typing(DismissChallenge.DEFAULT_TYPING_PROMPT), withDefault)

        val withCustom = DismissChallenge.fromAlarm(
            base.copy(challengeCustomText = "Odaklan"),
            linkedNoteTitle = "Başka"
        )
        assertEquals(DismissChallenge.Typing("Odaklan"), withCustom)
    }
}
