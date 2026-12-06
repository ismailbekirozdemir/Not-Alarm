package com.notalarm.app.notes

import com.notalarm.app.feature.notes.NotesViewModel
import com.notalarm.app.feature.notes.formatDurationMmSs
import org.junit.Assert.assertEquals
import org.junit.Test

class NotesHelpersTest {

    @Test
    fun parseTags_splitsTrimsAndDropsEmptyEntries() {
        assertEquals(
            listOf("iş", "fikir", "alışveriş"),
            NotesViewModel.parseTags(" iş, , fikir , alışveriş , ")
        )
        assertEquals(emptyList<String>(), NotesViewModel.parseTags("   "))
    }

    @Test
    fun formatDurationMmSs_formatsMillisCleanly() {
        assertEquals("00:00", formatDurationMmSs(0L))
        assertEquals("00:45", formatDurationMmSs(45_900L))
        assertEquals("02:05", formatDurationMmSs(125_000L))
    }
}
