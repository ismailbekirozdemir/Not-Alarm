package com.notalarm.app.system.alarm

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ActiveAlarmState @Inject constructor() {
    private val _ringingAlarmId = MutableStateFlow<Long?>(null)
    val ringingAlarmId: StateFlow<Long?> = _ringingAlarmId.asStateFlow()

    fun setRinging(alarmId: Long) {
        if (alarmId > 0L) {
            _ringingAlarmId.value = alarmId
        }
    }

    fun clearRinging(alarmId: Long? = null) {
        if (alarmId == null || _ringingAlarmId.value == alarmId) {
            _ringingAlarmId.value = null
        }
    }
}
