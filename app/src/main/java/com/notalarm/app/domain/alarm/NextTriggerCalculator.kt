package com.notalarm.app.domain.alarm

import java.time.Instant
import java.time.LocalTime
import java.time.ZonedDateTime

object NextTriggerCalculator {

    fun computeNextTrigger(
        hour: Int,
        minute: Int,
        repeatDaysMask: Int,
        explicitTriggerAtEpochMs: Long? = null,
        now: ZonedDateTime = ZonedDateTime.now()
    ): Long {
        require(hour in 0..23) { "Hour must be in 0..23, got $hour" }
        require(minute in 0..59) { "Minute must be in 0..59, got $minute" }

        val nowMs = now.toInstant().toEpochMilli()
        val maskedDays = repeatDaysMask and WeekdayMask.EVERYDAY
        val targetTime = LocalTime.of(hour, minute)

        if (maskedDays == WeekdayMask.NONE) {
            if (explicitTriggerAtEpochMs != null && explicitTriggerAtEpochMs > nowMs) {
                return explicitTriggerAtEpochMs
            }
            val todayCandidate = ZonedDateTime.of(now.toLocalDate(), targetTime, now.zone)
            val resolved = if (todayCandidate.isAfter(now)) {
                todayCandidate
            } else {
                ZonedDateTime.of(now.toLocalDate().plusDays(1), targetTime, now.zone)
            }
            return resolved.toInstant().toEpochMilli()
        }

        for (dayOffset in 0L..7L) {
            val candidateDate = now.toLocalDate().plusDays(dayOffset)
            if (WeekdayMask.matches(maskedDays, candidateDate.dayOfWeek)) {
                val candidate = ZonedDateTime.of(candidateDate, targetTime, now.zone)
                if (candidate.isAfter(now)) {
                    return candidate.toInstant().toEpochMilli()
                }
            }
        }

        // Fallback safety (unreachable for any non-zero 7-bit mask)
        return ZonedDateTime.of(now.toLocalDate().plusDays(1), targetTime, now.zone)
            .toInstant()
            .toEpochMilli()
    }

    fun computeSnoozeTrigger(
        nowEpochMs: Long,
        snoozeMinutes: Int
    ): Long {
        val safeMinutes = snoozeMinutes.coerceIn(1, 120)
        return nowEpochMs + safeMinutes * 60_000L
    }

    fun computeEscalationTrigger(
        nowEpochMs: Long,
        escalateAfterMinutes: Int
    ): Long {
        val safeMinutes = escalateAfterMinutes.coerceIn(1, 180)
        return nowEpochMs + safeMinutes * 60_000L
    }

    fun formatTimeUntilTr(
        targetEpochMs: Long,
        nowEpochMs: Long = Instant.now().toEpochMilli()
    ): String {
        val diffMs = targetEpochMs - nowEpochMs
        if (diffMs <= 0L) return "Şimdi"
        val totalMinutes = diffMs / 60_000L
        if (totalMinutes < 1L) return "1 dk'dan az"

        val days = totalMinutes / (24L * 60L)
        val hours = (totalMinutes % (24L * 60L)) / 60L
        val minutes = totalMinutes % 60L

        return buildString {
            if (days > 0L) {
                append("$days gün")
                if (hours > 0L) append(" $hours sa")
            } else if (hours > 0L) {
                append("$hours sa")
                if (minutes > 0L) append(" $minutes dk")
            } else {
                append("$minutes dk")
            }
            append(" sonra")
        }
    }
}
