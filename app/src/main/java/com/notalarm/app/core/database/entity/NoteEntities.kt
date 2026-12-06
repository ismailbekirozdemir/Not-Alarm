package com.notalarm.app.core.database.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.notalarm.app.core.model.AttachmentType

@Entity(
    tableName = "notes",
    indices = [
        Index("isArchived"),
        Index("isPinned"),
        Index("updatedAt")
    ]
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String = "",
    val body: String = "",
    val isChecklist: Boolean = false,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val tintKey: String = "DEFAULT",
    val tagsCsv: String = "",
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "checklist_items",
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["noteId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("noteId")]
)
data class ChecklistItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val noteId: Long,
    val text: String,
    val isChecked: Boolean = false,
    val position: Int = 0
)

@Entity(
    tableName = "media_attachments",
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["noteId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("noteId")]
)
data class MediaAttachmentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val noteId: Long,
    val type: AttachmentType,
    val filePath: String,
    val durationMs: Long = 0L,
    val waveformCsv: String = "",
    val createdAt: Long
)

data class NoteWithDetails(
    @Embedded val note: NoteEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "noteId"
    )
    val checklistItems: List<ChecklistItemEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "noteId"
    )
    val attachments: List<MediaAttachmentEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "noteId"
    )
    val alarms: List<AlarmEntity>
)
