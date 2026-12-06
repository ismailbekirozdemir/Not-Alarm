package com.notalarm.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.notalarm.app.core.database.dao.AlarmDao
import com.notalarm.app.core.database.dao.NoteDao
import com.notalarm.app.core.database.dao.RoutineDao
import com.notalarm.app.core.database.entity.AlarmEntity
import com.notalarm.app.core.database.entity.ChecklistItemEntity
import com.notalarm.app.core.database.entity.MediaAttachmentEntity
import com.notalarm.app.core.database.entity.NoteEntity
import com.notalarm.app.core.database.entity.RoutineCompletionEntity
import com.notalarm.app.core.database.entity.RoutineEntity
import com.notalarm.app.core.database.entity.RoutineStepEntity

@Database(
    entities = [
        NoteEntity::class,
        ChecklistItemEntity::class,
        MediaAttachmentEntity::class,
        AlarmEntity::class,
        RoutineEntity::class,
        RoutineStepEntity::class,
        RoutineCompletionEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(RoomConverters::class)
abstract class NotAlarmDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun alarmDao(): AlarmDao
    abstract fun routineDao(): RoutineDao
}
