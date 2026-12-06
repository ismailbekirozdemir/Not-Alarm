package com.notalarm.app.core.database.repository

import com.notalarm.app.core.database.dao.NoteDao
import com.notalarm.app.core.database.entity.ChecklistItemEntity
import com.notalarm.app.core.database.entity.MediaAttachmentEntity
import com.notalarm.app.core.database.entity.NoteEntity
import com.notalarm.app.core.database.entity.NoteWithDetails
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NoteRepository @Inject constructor(
    private val noteDao: NoteDao
) {
    fun observeActiveNotes(): Flow<List<NoteWithDetails>> = noteDao.observeActiveNotes()

    fun observeArchivedNotes(): Flow<List<NoteWithDetails>> = noteDao.observeArchivedNotes()

    fun observeNoteById(noteId: Long): Flow<NoteWithDetails?> = noteDao.observeNoteById(noteId)

    suspend fun getNoteById(noteId: Long): NoteWithDetails? = noteDao.getNoteById(noteId)

    suspend fun getAllMediaFilePaths(): List<String> = noteDao.getAllMediaFilePaths()

    suspend fun saveNote(
        note: NoteEntity,
        checklistItems: List<ChecklistItemEntity>
    ): Long {
        return noteDao.upsertNoteWithChildren(note, checklistItems)
    }

    suspend fun toggleChecklistItem(itemId: Long, checked: Boolean) {
        noteDao.updateChecklistItemChecked(itemId, checked)
    }

    suspend fun setPinned(noteId: Long, pinned: Boolean) {
        noteDao.setPinned(noteId, pinned, System.currentTimeMillis())
    }

    suspend fun setArchived(noteId: Long, archived: Boolean) {
        noteDao.setArchived(noteId, archived, System.currentTimeMillis())
    }

    suspend fun addAttachment(attachment: MediaAttachmentEntity): Long {
        return noteDao.insertAttachment(attachment)
    }

    suspend fun removeAttachment(attachmentId: Long) {
        noteDao.deleteAttachmentById(attachmentId)
    }

    /**
     * Deletes a note and returns the local media file paths previously attached to it
     * so the caller can clean up files on disk.
     */
    suspend fun deleteNoteAndReturnMediaPaths(noteId: Long): List<String> {
        val paths = noteDao.getMediaFilePathsForNote(noteId)
        noteDao.deleteNoteById(noteId)
        return paths
    }
}
