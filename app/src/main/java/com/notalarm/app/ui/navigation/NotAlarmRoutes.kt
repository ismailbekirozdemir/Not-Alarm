package com.notalarm.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.ui.graphics.vector.ImageVector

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
}
