package com.notalarm.app.feature.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.notalarm.app.core.database.entity.NoteWithDetails
import com.notalarm.app.core.database.repository.AlarmRepository
import com.notalarm.app.core.database.repository.NoteRepository
import com.notalarm.app.core.datastore.NotesLayout
import com.notalarm.app.core.datastore.UserPreferencesRepository
import com.notalarm.app.core.media.MediaStorageManager
import com.notalarm.app.core.model.AttachmentType
import com.notalarm.app.domain.alarm.AlarmSchedulingPort
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface NotesFilter {
    data object All : NotesFilter
    data object Pinned : NotesFilter
    data object WithReminders : NotesFilter
    data object WithVoice : NotesFilter
    data object Archived : NotesFilter
    data class Tag(val tag: String) : NotesFilter
}

data class NotesUiState(
    val notes: List<NoteWithDetails> = emptyList(),
    val availableTags: List<String> = emptyList(),
    val searchQuery: String = "",
    val activeFilter: NotesFilter = NotesFilter.All,
    val notesLayout: NotesLayout = NotesLayout.GRID,
    val isLoading: Boolean = true
)

@HiltViewModel
class NotesViewModel @Inject constructor(
    private val noteRepository: NoteRepository,
    private val alarmRepository: AlarmRepository,
    private val alarmSchedulingPort: AlarmSchedulingPort,
    private val mediaStorageManager: MediaStorageManager,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val activeFilter = MutableStateFlow<NotesFilter>(NotesFilter.All)
    private val pendingDeleteIds = MutableStateFlow<Set<Long>>(emptySet())

    val uiState: StateFlow<NotesUiState> = combine(
        noteRepository.observeActiveNotes(),
        noteRepository.observeArchivedNotes(),
        preferencesRepository.preferences,
        searchQuery,
        activeFilter,
        pendingDeleteIds
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val active = values[0] as List<NoteWithDetails>
        @Suppress("UNCHECKED_CAST")
        val archived = values[1] as List<NoteWithDetails>
        val prefs = values[2] as com.notalarm.app.core.datastore.UserPreferences
        val query = (values[3] as String).trim()
        val filter = values[4] as NotesFilter
        @Suppress("UNCHECKED_CAST")
        val hiddenIds = values[5] as Set<Long>

        val allTags = active
            .asSequence()
            .filter { it.note.id !in hiddenIds }
            .flatMap { parseTags(it.note.tagsCsv).asSequence() }
            .distinct()
            .sorted()
            .toList()

        val source = when (filter) {
            NotesFilter.Archived -> archived
            else -> active
        }.filter { it.note.id !in hiddenIds }

        val filteredByCategory = when (filter) {
            NotesFilter.All, NotesFilter.Archived -> source
            NotesFilter.Pinned -> source.filter { it.note.isPinned }
            NotesFilter.WithReminders -> source.filter { it.alarms.isNotEmpty() }
            NotesFilter.WithVoice -> source.filter { detail ->
                detail.attachments.any { it.type == AttachmentType.AUDIO }
            }
            is NotesFilter.Tag -> source.filter { detail ->
                parseTags(detail.note.tagsCsv).any { it.equals(filter.tag, ignoreCase = true) }
            }
        }

        val finalNotes = if (query.isBlank()) {
            filteredByCategory
        } else {
            filteredByCategory.filter { detail ->
                detail.note.title.contains(query, ignoreCase = true) ||
                    detail.note.body.contains(query, ignoreCase = true) ||
                    detail.note.tagsCsv.contains(query, ignoreCase = true) ||
                    detail.checklistItems.any { it.text.contains(query, ignoreCase = true) }
            }
        }

        NotesUiState(
            notes = finalNotes,
            availableTags = allTags,
            searchQuery = query,
            activeFilter = filter,
            notesLayout = prefs.notesLayout,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NotesUiState()
    )

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setFilter(filter: NotesFilter) {
        activeFilter.value = filter
    }

    fun togglePin(noteId: Long, currentlyPinned: Boolean) {
        viewModelScope.launch {
            noteRepository.setPinned(noteId, !currentlyPinned)
        }
    }

    fun toggleArchive(noteId: Long, currentlyArchived: Boolean) {
        viewModelScope.launch {
            noteRepository.setArchived(noteId, !currentlyArchived)
        }
    }

    fun toggleChecklistItem(itemId: Long, checked: Boolean) {
        viewModelScope.launch {
            noteRepository.toggleChecklistItem(itemId, checked)
        }
    }

    fun stageDelete(noteId: Long) {
        pendingDeleteIds.update { it + noteId }
    }

    fun undoDelete(noteId: Long) {
        pendingDeleteIds.update { it - noteId }
    }

    fun commitDelete(noteId: Long) {
        viewModelScope.launch {
            if (noteId !in pendingDeleteIds.value) return@launch
            val existing = noteRepository.getNoteById(noteId)
            existing?.alarms?.forEach { alarm ->
                alarmSchedulingPort.cancelAlarm(alarm.id)
                alarmRepository.deleteAlarm(alarm.id)
            }
            val paths = noteRepository.deleteNoteAndReturnMediaPaths(noteId)
            mediaStorageManager.deleteFiles(paths)
            pendingDeleteIds.update { it - noteId }
            val referenced = noteRepository.getAllMediaFilePaths().toSet()
            mediaStorageManager.cleanupOrphanFiles(referenced)
        }
    }

    companion object {
        fun parseTags(csv: String): List<String> =
            csv.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
    }
}
