package com.notalarm.app.domain.alarm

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
    abstract fun bindAlarmSchedulingPort(impl: NoOpAlarmSchedulingPort): AlarmSchedulingPort
}
