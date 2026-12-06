package com.notalarm.app.core.database

import android.content.Context
import androidx.room.Room
import com.notalarm.app.core.database.dao.AlarmDao
import com.notalarm.app.core.database.dao.NoteDao
import com.notalarm.app.core.database.dao.RoutineDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context
    ): NotAlarmDatabase {
        return Room.databaseBuilder(
            context,
            NotAlarmDatabase::class.java,
            "notalarm.db"
        ).build()
    }

    @Provides
    fun provideNoteDao(database: NotAlarmDatabase): NoteDao = database.noteDao()

    @Provides
    fun provideAlarmDao(database: NotAlarmDatabase): AlarmDao = database.alarmDao()

    @Provides
    fun provideRoutineDao(database: NotAlarmDatabase): RoutineDao = database.routineDao()
}
