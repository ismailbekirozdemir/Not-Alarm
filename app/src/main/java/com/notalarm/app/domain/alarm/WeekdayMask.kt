package com.notalarm.app.domain.alarm

import java.time.DayOfWeek

object WeekdayMask {
    const val NONE = 0
    const val MON = 1 shl 0
    const val TUE = 1 shl 1
    const val WED = 1 shl 2
    const val THU = 1 shl 3
    const val FRI = 1 shl 4
    const val SAT = 1 shl 5
    const val SUN = 1 shl 6

    const val WEEKDAYS = MON or TUE or WED or THU or FRI
    const val WEEKENDS = SAT or SUN
    const val EVERYDAY = WEEKDAYS or WEEKENDS

    val orderedDays: List<DayOfWeek> = listOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
        DayOfWeek.SATURDAY,
        DayOfWeek.SUNDAY
    )

    fun bitFor(day: DayOfWeek): Int = 1 shl (day.value - 1)

    fun matches(mask: Int, day: DayOfWeek): Boolean = (mask and bitFor(day)) != 0

    fun withDay(mask: Int, day: DayOfWeek, enabled: Boolean): Int {
        val bit = bitFor(day)
        return if (enabled) mask or bit else mask and bit.inv()
    }

    fun shortLabelTr(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "Pzt"
        DayOfWeek.TUESDAY -> "Sal"
        DayOfWeek.WEDNESDAY -> "Çar"
        DayOfWeek.THURSDAY -> "Per"
        DayOfWeek.FRIDAY -> "Cum"
        DayOfWeek.SATURDAY -> "Cmt"
        DayOfWeek.SUNDAY -> "Paz"
    }

    fun singleLetterTr(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "P"
        DayOfWeek.TUESDAY -> "S"
        DayOfWeek.WEDNESDAY -> "Ç"
        DayOfWeek.THURSDAY -> "P"
        DayOfWeek.FRIDAY -> "C"
        DayOfWeek.SATURDAY -> "C"
        DayOfWeek.SUNDAY -> "P"
    }

    fun formatSummaryTr(mask: Int): String = when (mask and EVERYDAY) {
        NONE -> "Tek seferlik"
        EVERYDAY -> "Her gün"
        WEEKDAYS -> "Hafta içi"
        WEEKENDS -> "Hafta sonu"
        else -> orderedDays
            .filter { matches(mask, it) }
            .joinToString(", ") { shortLabelTr(it) }
    }
}
