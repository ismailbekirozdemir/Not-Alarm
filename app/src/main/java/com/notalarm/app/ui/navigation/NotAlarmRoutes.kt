package com.notalarm.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.ui.graphics.vector.ImageVector
import com.notalarm.app.feature.notes.NoteCaptureMode

enum class TopLevelTab(
    val route: String,
    val labelTr: String,
    val icon: ImageVector
) {
    NOTES("notes", "Notlar", Icons.AutoMirrored.Outlined.StickyNote2),
    ALARMS("alarms", "Alarmlar", Icons.Outlined.Alarm),
    ROUTINES("routines", "Rutinler", Icons.Outlined.EventRepeat)
}

object AppRoutes {
    const val SETTINGS = "settings"
    const val NOTE_EDITOR_PATTERN = "note_editor?noteId={noteId}&mode={mode}"
    const val ALARM_EDITOR_PATTERN = "alarm_editor?alarmId={alarmId}"
    const val ROUTINE_EDITOR_PATTERN = "routine_editor?routineId={routineId}"
    const val ROUTINE_RUNNER_PATTERN = "routine_runner?routineId={routineId}"

    fun noteEditor(
        noteId: Long = 0L,
        mode: NoteCaptureMode = NoteCaptureMode.TEXT
    ): String = "note_editor?noteId=$noteId&mode=${mode.name}"

    fun alarmEditor(alarmId: Long = 0L): String = "alarm_editor?alarmId=$alarmId"

    fun routineEditor(routineId: Long = 0L): String = "routine_editor?routineId=$routineId"

    fun routineRunner(routineId: Long): String = "routine_runner?routineId=$routineId"
}
