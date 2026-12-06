package com.notalarm.app.domain.alarm

import com.notalarm.app.system.alarm.AlarmScheduler
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AlarmPortModule {

    @Binds
    @Singleton
    abstract fun bindAlarmSchedulingPort(impl: AlarmScheduler): AlarmSchedulingPort
}
