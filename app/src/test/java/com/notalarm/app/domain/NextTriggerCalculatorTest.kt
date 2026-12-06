package com.notalarm.app.domain

import com.notalarm.app.domain.alarm.NextTriggerCalculator
import com.notalarm.app.domain.alarm.WeekdayMask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class NextTriggerCalculatorTest {

    private val istanbul = ZoneId.of("Europe/Istanbul")

    @Test
    fun oneShot_schedulesTodayIfFuture_elseTomorrow() {
        val now = ZonedDateTime.of(2026, 5, 10, 9, 0, 0, 0, istanbul)

        val laterToday = NextTriggerCalculator.computeNextTrigger(
            hour = 14,
            minute = 30,
            repeatDaysMask = WeekdayMask.NONE,
            now = now
        )
        val expectedToday = ZonedDateTime.of(2026, 5, 10, 14, 30, 0, 0, istanbul)
        assertEquals(expectedToday.toInstant().toEpochMilli(), laterToday)

        val tomorrow = NextTriggerCalculator.computeNextTrigger(
            hour = 7,
            minute = 15,
            repeatDaysMask = WeekdayMask.NONE,
            now = now
        )
        val expectedTomorrow = ZonedDateTime.of(2026, 5, 11, 7, 15, 0, 0, istanbul)
        assertEquals(expectedTomorrow.toInstant().toEpochMilli(), tomorrow)
    }

    @Test
    fun oneShot_honorsExplicitFutureTriggerEpoch() {
        val now = ZonedDateTime.of(2026, 5, 10, 9, 0, 0, 0, istanbul)
        val explicitFuture = ZonedDateTime.of(2026, 5, 15, 18, 0, 0, 0, istanbul)
            .toInstant().toEpochMilli()

        val result = NextTriggerCalculator.computeNextTrigger(
            hour = 18,
            minute = 0,
            repeatDaysMask = WeekdayMask.NONE,
            explicitTriggerAtEpochMs = explicitFuture,
            now = now
        )
        assertEquals(explicitFuture, result)
    }

    @Test
    fun repeating_wrapsFromSundayToMonday() {
        // 2026-05-10 is Sunday
        val sundayEvening = ZonedDateTime.of(2026, 5, 10, 20, 0, 0, 0, istanbul)
        val result = NextTriggerCalculator.computeNextTrigger(
            hour = 7,
            minute = 0,
            repeatDaysMask = WeekdayMask.WEEKDAYS,
            now = sundayEvening
        )
        val expectedMonday = ZonedDateTime.of(2026, 5, 11, 7, 0, 0, 0, istanbul)
        assertEquals(expectedMonday.toInstant().toEpochMilli(), result)
    }

    @Test
    fun repeating_handlesDstSpringForwardAndFallBack() {
        val berlin = ZoneId.of("Europe/Berlin")
        // Spring forward in Berlin: 2026-03-29 02:00 jumps to 03:00
        val beforeSpring = ZonedDateTime.of(2026, 3, 29, 1, 0, 0, 0, berlin)
        val springTrigger = NextTriggerCalculator.computeNextTrigger(
            hour = 3,
            minute = 30,
            repeatDaysMask = WeekdayMask.EVERYDAY,
            now = beforeSpring
        )
        val resolvedSpring = Instant.ofEpochMilli(springTrigger).atZone(berlin)
        assertEquals(3, resolvedSpring.hour)
        assertEquals(30, resolvedSpring.minute)
        assertTrue(springTrigger > beforeSpring.toInstant().toEpochMilli())

        // Fall back in Berlin: 2026-10-25 03:00 moves back to 02:00
        val beforeFall = ZonedDateTime.of(2026, 10, 25, 0, 30, 0, 0, berlin)
        val fallTrigger = NextTriggerCalculator.computeNextTrigger(
            hour = 7,
            minute = 0,
            repeatDaysMask = WeekdayMask.EVERYDAY,
            now = beforeFall
        )
        val resolvedFall = Instant.ofEpochMilli(fallTrigger).atZone(berlin)
        assertEquals(7, resolvedFall.hour)
        assertEquals(0, resolvedFall.minute)
    }

    @Test
    fun snoozeAndEscalation_addExactMinutes() {
        val base = 1_700_000_000_000L
        assertEquals(base + 10 * 60_000L, NextTriggerCalculator.computeSnoozeTrigger(base, 10))
        assertEquals(base + 15 * 60_000L, NextTriggerCalculator.computeEscalationTrigger(base, 15))
    }

    @Test
    fun formatTimeUntil_rendersTurkishDurations() {
        val base = 1_700_000_000_000L
        assertEquals("Şimdi", NextTriggerCalculator.formatTimeUntilTr(base, base))
        assertEquals("1 dk'dan az", NextTriggerCalculator.formatTimeUntilTr(base + 30_000L, base))
        assertEquals("25 dk sonra", NextTriggerCalculator.formatTimeUntilTr(base + 25 * 60_000L, base))
        assertEquals(
            "3 sa 15 dk sonra",
            NextTriggerCalculator.formatTimeUntilTr(base + (3 * 60 + 15) * 60_000L, base)
        )
        assertEquals(
            "2 gün 4 sa sonra",
            NextTriggerCalculator.formatTimeUntilTr(base + ((2 * 24 + 4) * 60) * 60_000L, base)
        )
    }
}
