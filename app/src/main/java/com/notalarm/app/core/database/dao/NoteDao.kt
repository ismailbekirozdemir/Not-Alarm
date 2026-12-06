package com.notalarm.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.notalarm.app.core.database.entity.ChecklistItemEntity
import com.notalarm.app.core.database.entity.MediaAttachmentEntity
import com.notalarm.app.core.database.entity.NoteEntity
import com.notalarm.app.core.database.entity.NoteWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {

    @Transaction
    @Query("SELECT * FROM notes WHERE isArchived = 0 ORDER BY isPinned DESC, updatedAt DESC")
    fun observeActiveNotes(): Flow<List<NoteWithDetails>>

    @Transaction
    @Query("SELECT * FROM notes WHERE isArchived = 1 ORDER BY updatedAt DESC")
    fun observeArchivedNotes(): Flow<List<NoteWithDetails>>

    @Transaction
    @Query("SELECT * FROM notes WHERE id = :noteId")
    fun observeNoteById(noteId: Long): Flow<NoteWithDetails?>

    @Transaction
    @Query("SELECT * FROM notes WHERE id = :noteId")
    suspend fun getNoteById(noteId: Long): NoteWithDetails?

    @Transaction
    @Query("SELECT * FROM notes ORDER BY id ASC")
    suspend fun getAllNotesSnapshot(): List<NoteWithDetails>

    @Query("SELECT filePath FROM media_attachments")
    suspend fun getAllMediaFilePaths(): List<String>

    @Query("SELECT filePath FROM media_attachments WHERE noteId = :noteId")
    suspend fun getMediaFilePathsForNote(noteId: Long): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity): Long

    @Update
    suspend fun updateNote(note: NoteEntity)

    @Query("UPDATE notes SET isPinned = :pinned, updatedAt = :updatedAt WHERE id = :noteId")
    suspend fun setPinned(noteId: Long, pinned: Boolean, updatedAt: Long)

    @Query("UPDATE notes SET isArchived = :archived, isPinned = CASE WHEN :archived = 1 THEN 0 ELSE isPinned END, updatedAt = :updatedAt WHERE id = :noteId")
    suspend fun setArchived(noteId: Long, archived: Boolean, updatedAt: Long)

    @Query("DELETE FROM notes WHERE id = :noteId")
    suspend fun deleteNoteById(noteId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChecklistItems(items: List<ChecklistItemEntity>)

    @Query("DELETE FROM checklist_items WHERE noteId = :noteId")
    suspend fun deleteChecklistItemsForNote(noteId: Long)

    @Query("UPDATE checklist_items SET isChecked = :checked WHERE id = :itemId")
    suspend fun updateChecklistItemChecked(itemId: Long, checked: Boolean)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttachment(attachment: MediaAttachmentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttachments(attachments: List<MediaAttachmentEntity>)

    @Query("DELETE FROM media_attachments WHERE id = :attachmentId")
    suspend fun deleteAttachmentById(attachmentId: Long)

    @Query("DELETE FROM notes")
    suspend fun deleteAllNotes()

    @Transaction
    suspend fun upsertNoteWithChildren(
        note: NoteEntity,
        checklistItems: List<ChecklistItemEntity>
    ): Long {
        val noteId = if (note.id == 0L) {
            insertNote(note)
        } else {
            updateNote(note)
            note.id
        }
        deleteChecklistItemsForNote(noteId)
        if (checklistItems.isNotEmpty()) {
            insertChecklistItems(
                checklistItems.mapIndexed { idx, item ->
                    item.copy(id = 0L, noteId = noteId, position = idx)
                }
            )
        }
        return noteId
    }
}
