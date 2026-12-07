package com.notalarm.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewModelScope
import com.notalarm.app.core.datastore.UserPreferences
import com.notalarm.app.core.datastore.UserPreferencesRepository
import com.notalarm.app.core.designsystem.NotAlarmTheme
import com.notalarm.app.system.alarm.ActiveAlarmState
import com.notalarm.app.system.alarm.AlarmContracts
import com.notalarm.app.system.alarm.AlarmRingActivity
import com.notalarm.app.ui.navigation.NotAlarmAppShell
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    preferencesRepository: UserPreferencesRepository,
    activeAlarmState: ActiveAlarmState
) : ViewModel() {
    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences()
        )

    val ringingAlarmId: StateFlow<Long?> = activeAlarmState.ringingAlarmId
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val mainViewModel: MainViewModel by viewModels()
    private var openNoteId by mutableStateOf<Long?>(null)
    private var launchRoutineId by mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        parseIntentExtras(intent)
        setContent {
            val preferences by mainViewModel.preferences.collectAsStateWithLifecycle()
            val ringingAlarmId by mainViewModel.ringingAlarmId.collectAsStateWithLifecycle()
            val lifecycleOwner = LocalLifecycleOwner.current

            LaunchedEffect(lifecycleOwner, ringingAlarmId) {
                val activeId = ringingAlarmId ?: return@LaunchedEffect
                lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                    val ringIntent = Intent(this@MainActivity, AlarmRingActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
                        putExtra(AlarmContracts.EXTRA_ALARM_ID, activeId)
                    }
                    startActivity(ringIntent)
                }
            }

            NotAlarmTheme(preferences = preferences) {
                NotAlarmAppShell(
                    openNoteId = openNoteId,
                    launchRoutineId = launchRoutineId,
                    onDeepLinkConsumed = {
                        openNoteId = null
                        launchRoutineId = null
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseIntentExtras(intent)
    }

    private fun parseIntentExtras(intent: Intent?) {
        if (intent == null) return
        val noteId = intent.getLongExtra(AlarmContracts.EXTRA_OPEN_NOTE_ID, -1L)
        if (noteId > 0L) openNoteId = noteId
        val routineId = intent.getLongExtra(AlarmContracts.EXTRA_LAUNCH_ROUTINE_ID, -1L)
        if (routineId > 0L) launchRoutineId = routineId
    }
}
