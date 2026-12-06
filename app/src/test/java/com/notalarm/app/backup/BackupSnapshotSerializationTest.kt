package com.notalarm.app.backup

import com.notalarm.app.core.backup.BackupAlarm
import com.notalarm.app.core.backup.BackupChecklistItem
import com.notalarm.app.core.backup.BackupMediaAttachment
import com.notalarm.app.core.backup.BackupNote
import com.notalarm.app.core.backup.BackupPreferences
import com.notalarm.app.core.backup.BackupRoutine
import com.notalarm.app.core.backup.BackupRoutineCompletion
import com.notalarm.app.core.backup.BackupRoutineStep
import com.notalarm.app.core.backup.BackupSnapshot
import com.notalarm.app.core.backup.LocalBackupManager
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class BackupSnapshotSerializationTest {

    @Test
    fun backupSnapshot_roundtripsJsonAndPortableMediaPaths() {
        val mediaRoot = File("files/media")
        val originalPath = File(mediaRoot, "images/img_123.jpg").path
        val relative = LocalBackupManager.toRelativeMediaPath(originalPath, mediaRoot)
        assertEquals("media/images/img_123.jpg", relative)

        val resolved = LocalBackupManager.resolveMediaPath(relative, File("newroot/media"))
        assertEquals(File("newroot/media", "images/img_123.jpg").absolutePath, resolved)

        val snapshot = BackupSnapshot(
            schemaVersion = BackupSnapshot.CURRENT_SCHEMA_VERSION,
            exportedAtEpochMs = 1_760_000_000_000L,
            preferences = BackupPreferences(
                themePreset = "PAPER",
                themeMode = "LIGHT",
                obsidianAccent = "AMBER",
                shapeStyle = "SHARP",
                clockFaceStyle = "ANALOG",
                notesLayout = "LIST",
                defaultChallengeType = "MATH",
                defaultSnoozeMinutes = 10,
                defaultFadeInSeconds = 15
            ),
            notes = listOf(
                BackupNote(
                    id = 1L,
                    title = "Not",
                    body = "İçerik",
                    isChecklist = false,
                    isPinned = true,
                    isArchived = false,
                    tintKey = "SAGE",
                    tagsCsv = "iş",
                    createdAt = 100L,
                    updatedAt = 200L
                )
            ),
            checklistItems = listOf(
                BackupChecklistItem(id = 1L, noteId = 1L, text = "Madde", isChecked = true, position = 0)
            ),
            attachments = listOf(
                BackupMediaAttachment(
                    id = 1L,
                    noteId = 1L,
                    type = "IMAGE",
                    relativePath = relative,
                    durationMs = 0L,
                    waveformCsv = "",
                    createdAt = 150L
                )
            ),
            routines = listOf(
                BackupRoutine(
                    id = 2L,
                    name = "Sabah",
                    description = "",
                    mode = "GUIDED_SEQUENCE",
                    repeatDaysMask = 0b1111111,
                    windowStartMinute = 420,
                    windowEndMinute = 540,
                    accentKey = "DEFAULT",
                    position = 0,
                    createdAt = 100L
                )
            ),
            routineSteps = listOf(
                BackupRoutineStep(id = 3L, routineId = 2L, title = "Su iç", durationSeconds = 60, position = 0)
            ),
            routineCompletions = listOf(
                BackupRoutineCompletion(id = 4L, routineId = 2L, stepId = null, dateEpochDay = 20500L, completedAt = 200L)
            ),
            alarms = listOf(
                BackupAlarm(
                    id = 5L,
                    label = "Kalk",
                    noteId = 1L,
                    routineId = null,
                    linkedRoutineId = 2L,
                    deliveryType = "ALARM",
                    escalateAfterMinutes = null,
                    hour = 7,
                    minute = 30,
                    triggerAtEpochMs = 1_760_050_000_000L,
                    repeatDaysMask = 0b0011111,
                    isEnabled = true,
                    challengeType = "MATH",
                    challengeDifficulty = "EASY",
                    challengeCount = 2,
                    challengeCustomText = "",
                    soundUri = null,
                    vibrate = true,
                    fadeInSeconds = 15,
                    snoozeMinutes = 10,
                    maxSnoozes = 3,
                    currentSnoozeCount = 0,
                    createdAt = 100L
                )
            )
        )

        val encoded = LocalBackupManager.encodeSnapshot(snapshot)
        val decoded = LocalBackupManager.decodeSnapshot(encoded)
        assertEquals(snapshot, decoded)
    }
}
