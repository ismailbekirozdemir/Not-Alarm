package com.notalarm.app.domain

import com.notalarm.app.domain.alarm.WeekdayMask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek

class WeekdayMaskTest {

    @Test
    fun bitMapping_matchesExpectedDays() {
        var mask = WeekdayMask.NONE
        mask = WeekdayMask.withDay(mask, DayOfWeek.MONDAY, true)
        mask = WeekdayMask.withDay(mask, DayOfWeek.FRIDAY, true)

        assertTrue(WeekdayMask.matches(mask, DayOfWeek.MONDAY))
        assertTrue(WeekdayMask.matches(mask, DayOfWeek.FRIDAY))
        assertFalse(WeekdayMask.matches(mask, DayOfWeek.WEDNESDAY))

        mask = WeekdayMask.withDay(mask, DayOfWeek.MONDAY, false)
        assertFalse(WeekdayMask.matches(mask, DayOfWeek.MONDAY))
        assertEquals("Cum", WeekdayMask.formatSummaryTr(mask))
    }

    @Test
    fun formatSummary_returnsTurkishPresets() {
        assertEquals("Tek seferlik", WeekdayMask.formatSummaryTr(WeekdayMask.NONE))
        assertEquals("Her gün", WeekdayMask.formatSummaryTr(WeekdayMask.EVERYDAY))
        assertEquals("Hafta içi", WeekdayMask.formatSummaryTr(WeekdayMask.WEEKDAYS))
        assertEquals("Hafta sonu", WeekdayMask.formatSummaryTr(WeekdayMask.WEEKENDS))
    }
}
