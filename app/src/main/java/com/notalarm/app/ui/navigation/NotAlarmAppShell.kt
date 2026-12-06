package com.notalarm.app.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.notalarm.app.core.designsystem.LocalAppTokens
import com.notalarm.app.feature.alarms.AlarmEditorScreen
import com.notalarm.app.feature.alarms.AlarmsScreen
import com.notalarm.app.feature.notes.NoteCaptureMode
import com.notalarm.app.feature.notes.NoteEditorScreen
import com.notalarm.app.feature.notes.NotesScreen
import com.notalarm.app.feature.routines.RoutineEditorScreen
import com.notalarm.app.feature.routines.RoutineRunnerScreen
import com.notalarm.app.feature.routines.RoutinesScreen
import com.notalarm.app.feature.settings.SettingsScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotAlarmAppShell(
    openNoteId: Long? = null,
    launchRoutineId: Long? = null,
    onDeepLinkConsumed: () -> Unit = {}
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentTab = TopLevelTab.entries.firstOrNull { tab ->
        backStackEntry?.destination?.hierarchy?.any { it.route == tab.route } == true
    }
    val showChrome = currentTab != null
    val tokens = LocalAppTokens.current

    LaunchedEffect(openNoteId, launchRoutineId) {
        if (openNoteId != null && openNoteId > 0L) {
            navController.navigate(AppRoutes.noteEditor(noteId = openNoteId))
            onDeepLinkConsumed()
        } else if (launchRoutineId != null && launchRoutineId > 0L) {
            navController.navigate(AppRoutes.routineRunner(routineId = launchRoutineId))
            onDeepLinkConsumed()
        }
    }

    Scaffold(
        containerColor = tokens.colors.canvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (showChrome) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = tokens.colors.canvas,
                        titleContentColor = tokens.colors.inkPrimary,
                        actionIconContentColor = tokens.colors.inkPrimary
                    ),
                    title = {
                        Text(
                            text = currentTab?.labelTr ?: "NotAlarm",
                            style = tokens.typography.headline
                        )
                    },
                    actions = {
                        IconButton(onClick = { navController.navigate(AppRoutes.SETTINGS) }) {
                            Icon(
                                imageVector = Icons.Outlined.Palette,
                                contentDescription = "Görünüm & Ayarlar"
                            )
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (showChrome) {
                NotAlarmBottomBar(
                    selectedTab = currentTab,
                    onSelectTab = { tab ->
                        navController.navigate(tab.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelTab.NOTES.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(TopLevelTab.NOTES.route) {
                NotesScreen(
                    onOpenNote = { noteId ->
                        navController.navigate(AppRoutes.noteEditor(noteId = noteId))
                    },
                    onCreateNote = { mode ->
                        navController.navigate(AppRoutes.noteEditor(noteId = 0L, mode = mode))
                    }
                )
            }
            composable(
                route = AppRoutes.NOTE_EDITOR_PATTERN,
                arguments = listOf(
                    navArgument("noteId") {
                        type = NavType.LongType
                        defaultValue = 0L
                    },
                    navArgument("mode") {
                        type = NavType.StringType
                        defaultValue = NoteCaptureMode.TEXT.name
                    }
                )
            ) {
                NoteEditorScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(TopLevelTab.ALARMS.route) {
                AlarmsScreen(
                    onCreateAlarm = { navController.navigate(AppRoutes.alarmEditor(0L)) },
                    onEditAlarm = { alarmId -> navController.navigate(AppRoutes.alarmEditor(alarmId)) },
                    onOpenSettings = { navController.navigate(AppRoutes.SETTINGS) }
                )
            }
            composable(
                route = AppRoutes.ALARM_EDITOR_PATTERN,
                arguments = listOf(
                    navArgument("alarmId") {
                        type = NavType.LongType
                        defaultValue = 0L
                    }
                )
            ) {
                AlarmEditorScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(TopLevelTab.ROUTINES.route) {
                RoutinesScreen(
                    onCreateRoutine = { navController.navigate(AppRoutes.routineEditor(0L)) },
                    onEditRoutine = { id -> navController.navigate(AppRoutes.routineEditor(id)) },
                    onStartRunner = { id -> navController.navigate(AppRoutes.routineRunner(id)) }
                )
            }
            composable(
                route = AppRoutes.ROUTINE_EDITOR_PATTERN,
                arguments = listOf(
                    navArgument("routineId") {
                        type = NavType.LongType
                        defaultValue = 0L
                    }
                )
            ) {
                RoutineEditorScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = AppRoutes.ROUTINE_RUNNER_PATTERN,
                arguments = listOf(
                    navArgument("routineId") {
                        type = NavType.LongType
                        defaultValue = 0L
                    }
                )
            ) {
                RoutineRunnerScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(AppRoutes.SETTINGS) {
                SettingsScreen(
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}

@Composable
private fun NotAlarmBottomBar(
    selectedTab: TopLevelTab?,
    onSelectTab: (TopLevelTab) -> Unit
) {
    val tokens = LocalAppTokens.current
    val haptic = LocalHapticFeedback.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(tokens.colors.surface)
    ) {
        HorizontalDivider(color = tokens.colors.border, thickness = tokens.shapes.borderWidth)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TopLevelTab.entries.forEach { tab ->
                val isSelected = selectedTab == tab
                val pillShape = RoundedCornerShape(tokens.shapes.controlRadius)
                val interactionSource = remember { MutableInteractionSource() }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(pillShape)
                        .background(
                            if (isSelected) tokens.colors.surfaceSubtle else Color.Transparent
                        )
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) {
                            if (!isSelected) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTab(tab)
                            }
                        }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.labelTr,
                        tint = if (isSelected) tokens.colors.accent else tokens.colors.inkSecondary,
                        modifier = Modifier.size(21.dp)
                    )
                    Text(
                        text = tab.labelTr,
                        style = tokens.typography.label,
                        color = if (isSelected) tokens.colors.inkPrimary else tokens.colors.inkSecondary
                    )
                }
            }
        }
    }
}
