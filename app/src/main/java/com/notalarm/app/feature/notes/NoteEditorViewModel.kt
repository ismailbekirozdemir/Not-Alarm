package com.notalarm.app.feature.notes

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.notalarm.app.core.database.entity.AlarmEntity
import com.notalarm.app.core.database.entity.ChecklistItemEntity
import com.notalarm.app.core.database.entity.MediaAttachmentEntity
import com.notalarm.app.core.database.entity.NoteEntity
import com.notalarm.app.core.database.repository.AlarmRepository
import com.notalarm.app.core.database.repository.NoteRepository
import com.notalarm.app.core.datastore.UserPreferences
import com.notalarm.app.core.datastore.UserPreferencesRepository
import com.notalarm.app.core.media.MediaStorageManager
import com.notalarm.app.core.media.VoicePlayerManager
import com.notalarm.app.core.media.VoicePlayerState
import com.notalarm.app.core.media.VoiceRecorderManager
import com.notalarm.app.core.media.VoiceRecorderState
import com.notalarm.app.core.model.AlarmDeliveryType
import com.notalarm.app.core.model.AttachmentType
import com.notalarm.app.core.model.DismissChallengeType
import com.notalarm.app.core.model.MathDifficulty
import com.notalarm.app.domain.alarm.AlarmSchedulingPort
import com.notalarm.app.domain.alarm.NextTriggerCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalTime
import javax.inject.Inject

enum class NoteCaptureMode {
    TEXT,
    CHECKLIST,
    VOICE,
    PHOTO
}

data class EditableChecklistItem(
    val localKey: Long,
    val text: String,
    val isChecked: Boolean
)

data class NoteEditorUiState(
    val noteId: Long = 0L,
    val title: String = "",
    val body: String = "",
    val isChecklist: Boolean = false,
    val checklistItems: List<EditableChecklistItem> = emptyList(),
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val tintKey: String = "DEFAULT",
    val tags: List<String> = emptyList(),
    val attachments: List<MediaAttachmentEntity> = emptyList(),
    val alarms: List<AlarmEntity> = emptyList(),
    val initialMode: NoteCaptureMode = NoteCaptureMode.TEXT,
    val isLoaded: Boolean = false,
    val statusMessage: String? = null
)

@HiltViewModel
class NoteEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val noteRepository: NoteRepository,
    private val alarmRepository: AlarmRepository,
    private val alarmSchedulingPort: AlarmSchedulingPort,
    private val mediaStorageManager: MediaStorageManager,
    private val voiceRecorderManager: VoiceRecorderManager,
    private val voicePlayerManager: VoicePlayerManager,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val argNoteId: Long = savedStateHandle.get<Long>("noteId") ?: 0L
    private val argMode: NoteCaptureMode = savedStateHandle.get<String>("mode")
        ?.let { raw -> NoteCaptureMode.entries.firstOrNull { it.name == raw } }
        ?: NoteCaptureMode.TEXT

    private val _uiState = MutableStateFlow(NoteEditorUiState(initialMode = argMode))
    val uiState: StateFlow<NoteEditorUiState> = _uiState.asStateFlow()

    val recorderState: StateFlow<VoiceRecorderState> = voiceRecorderManager.state
    val playerState: StateFlow<VoicePlayerState> = voicePlayerManager.state
    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    private var createdAtMs: Long = System.currentTimeMillis()
    private var nextLocalKey = 1L
    private var pendingCameraFile: File? = null
    private var hasUnsavedTextEdits = false
    private var isDeleted = false

    init {
        if (argNoteId > 0L) {
            loadExistingNote(argNoteId)
        } else {
            _uiState.update {
                it.copy(
                    isChecklist = argMode == NoteCaptureMode.CHECKLIST,
                    checklistItems = if (argMode == NoteCaptureMode.CHECKLIST) {
                        listOf(EditableChecklistItem(nextLocalKey++, "", false))
                    } else {
                        emptyList()
                    },
                    isLoaded = true
                )
            }
        }
    }

    private fun loadExistingNote(noteId: Long) {
        viewModelScope.launch {
            val detail = noteRepository.getNoteById(noteId)
            if (detail != null) {
                createdAtMs = detail.note.createdAt
                _uiState.update {
                    it.copy(
                        noteId = detail.note.id,
                        title = detail.note.title,
                        body = detail.note.body,
                        isChecklist = detail.note.isChecklist,
                        checklistItems = detail.checklistItems
                            .sortedBy { item -> item.position }
                            .map { item ->
                                EditableChecklistItem(nextLocalKey++, item.text, item.isChecked)
                            },
                        isPinned = detail.note.isPinned,
                        isArchived = detail.note.isArchived,
                        tintKey = detail.note.tintKey,
                        tags = NotesViewModel.parseTags(detail.note.tagsCsv),
                        attachments = detail.attachments.sortedBy { att -> att.createdAt },
                        alarms = detail.alarms,
                        isLoaded = true
                    )
                }
            } else {
                _uiState.update { it.copy(isLoaded = true) }
            }
            observeAttachmentsAndAlarms(noteId)
        }
    }

    private fun observeAttachmentsAndAlarms(noteId: Long) {
        if (noteId <= 0L) return
        viewModelScope.launch {
            noteRepository.observeNoteById(noteId).collect { detail ->
                if (detail != null) {
                    _uiState.update {
                        it.copy(
                            attachments = detail.attachments.sortedBy { att -> att.createdAt },
                            alarms = detail.alarms
                        )
                    }
                }
            }
        }
    }

    fun updateTitle(title: String) {
        hasUnsavedTextEdits = true
        _uiState.update { it.copy(title = title) }
    }

    fun updateBody(body: String) {
        hasUnsavedTextEdits = true
        _uiState.update { it.copy(body = body) }
    }

    fun toggleChecklistMode() {
        hasUnsavedTextEdits = true
        _uiState.update { state ->
            if (!state.isChecklist) {
                val converted = if (state.checklistItems.isEmpty() && state.body.isNotBlank()) {
                    state.body.lines()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .map { EditableChecklistItem(nextLocalKey++, it, false) }
                        .ifEmpty { listOf(EditableChecklistItem(nextLocalKey++, "", false)) }
                } else if (state.checklistItems.isEmpty()) {
                    listOf(EditableChecklistItem(nextLocalKey++, "", false))
                } else {
                    state.checklistItems
                }
                state.copy(isChecklist = true, checklistItems = converted)
            } else {
                val mergedBody = if (state.body.isBlank() && state.checklistItems.isNotEmpty()) {
                    state.checklistItems.mapNotNull { item ->
                        item.text.trim().takeIf { it.isNotEmpty() }
                    }.joinToString("\n")
                } else {
                    state.body
                }
                state.copy(isChecklist = false, body = mergedBody)
            }
        }
    }

    fun addChecklistItem() {
        hasUnsavedTextEdits = true
        _uiState.update { state ->
            state.copy(
                checklistItems = state.checklistItems + EditableChecklistItem(nextLocalKey++, "", false)
            )
        }
    }

    fun updateChecklistItemText(localKey: Long, text: String) {
        hasUnsavedTextEdits = true
        _uiState.update { state ->
            state.copy(
                checklistItems = state.checklistItems.map { item ->
                    if (item.localKey == localKey) item.copy(text = text) else item
                }
            )
        }
    }

    fun toggleChecklistItemChecked(localKey: Long) {
        hasUnsavedTextEdits = true
        _uiState.update { state ->
            state.copy(
                checklistItems = state.checklistItems.map { item ->
                    if (item.localKey == localKey) item.copy(isChecked = !item.isChecked) else item
                }
            )
        }
    }

    fun moveChecklistItem(localKey: Long, delta: Int) {
        hasUnsavedTextEdits = true
        _uiState.update { state ->
            val list = state.checklistItems.toMutableList()
            val idx = list.indexOfFirst { it.localKey == localKey }
            val targetIdx = idx + delta
            if (idx !in list.indices || targetIdx !in list.indices) return@update state
            val item = list.removeAt(idx)
            list.add(targetIdx, item)
            state.copy(checklistItems = list)
        }
    }

    fun removeChecklistItem(localKey: Long) {
        hasUnsavedTextEdits = true
        _uiState.update { state ->
            state.copy(checklistItems = state.checklistItems.filterNot { it.localKey == localKey })
        }
    }

    fun togglePin() {
        hasUnsavedTextEdits = true
        _uiState.update { it.copy(isPinned = !it.isPinned) }
    }

    fun toggleArchive() {
        hasUnsavedTextEdits = true
        _uiState.update {
            val nextArchived = !it.isArchived
            it.copy(isArchived = nextArchived, isPinned = if (nextArchived) false else it.isPinned)
        }
    }

    fun selectTint(tintKey: String) {
        hasUnsavedTextEdits = true
        _uiState.update { it.copy(tintKey = tintKey) }
    }

    fun addTag(rawTag: String) {
        val clean = rawTag.trim().removePrefix("#").replace(",", "")
        if (clean.isEmpty()) return
        hasUnsavedTextEdits = true
        _uiState.update { state ->
            if (state.tags.any { it.equals(clean, ignoreCase = true) }) state
            else state.copy(tags = state.tags + clean)
        }
    }

    fun removeTag(tag: String) {
        hasUnsavedTextEdits = true
        _uiState.update { state -> state.copy(tags = state.tags.filterNot { it == tag }) }
    }

    fun importGalleryImage(uri: Uri) {
        viewModelScope.launch {
            val savedPath = mediaStorageManager.importImageFromUri(uri)
            if (savedPath == null) {
                _uiState.update { it.copy(statusMessage = "Fotoğraf içe aktarılamadı") }
                return@launch
            }
            attachMedia(AttachmentType.IMAGE, savedPath, 0L, "")
        }
    }

    fun prepareCameraCapture(): Uri {
        val (file, uri) = mediaStorageManager.createCameraTempImage()
        pendingCameraFile = file
        return uri
    }

    fun onCameraCaptureResult(success: Boolean) {
        val file = pendingCameraFile
        pendingCameraFile = null
        if (!success || file == null) {
            file?.delete()
            return
        }
        viewModelScope.launch {
            val savedPath = mediaStorageManager.commitCameraImage(file)
            if (savedPath == null) {
                _uiState.update { it.copy(statusMessage = "Kamera görüntüsü kaydedilemedi") }
                return@launch
            }
            attachMedia(AttachmentType.IMAGE, savedPath, 0L, "")
        }
    }

    fun startVoiceRecording() {
        voicePlayerManager.stop()
        voiceRecorderManager.startRecording()
    }

    fun toggleVoiceRecordingPause() {
        voiceRecorderManager.togglePause()
    }

    fun cancelVoiceRecording() {
        voiceRecorderManager.cancelRecording()
    }

    fun stopAndAttachVoiceRecording() {
        val recorded = voiceRecorderManager.stopAndSave() ?: return
        viewModelScope.launch {
            attachMedia(
                type = AttachmentType.AUDIO,
                filePath = recorded.filePath,
                durationMs = recorded.durationMs,
                waveformCsv = recorded.waveformCsv
            )
        }
    }

    fun toggleAudioPlay(attachment: MediaAttachmentEntity) {
        voicePlayerManager.togglePlay(attachment.id, attachment.filePath)
    }

    fun seekAudio(attachmentId: Long, positionMs: Long) {
        voicePlayerManager.seekTo(attachmentId, positionMs)
    }

    fun removeAttachment(attachment: MediaAttachmentEntity) {
        viewModelScope.launch {
            if (playerState.value.activeAttachmentId == attachment.id) {
                voicePlayerManager.stop()
            }
            noteRepository.removeAttachment(attachment.id)
            mediaStorageManager.deleteFiles(listOf(attachment.filePath))
            _uiState.update { state ->
                state.copy(attachments = state.attachments.filterNot { it.id == attachment.id })
            }
        }
    }

    fun attachReminderToNote(
        hour: Int,
        minute: Int,
        deliveryType: AlarmDeliveryType,
        repeatDaysMask: Int,
        escalateAfterMinutes: Int?,
        challengeType: DismissChallengeType,
        challengeDifficulty: MathDifficulty,
        challengeCount: Int
    ) {
        viewModelScope.launch {
            val noteId = ensureNotePersisted()
            val currentState = _uiState.value
            val prefs = preferences.value
            val nextTrigger = NextTriggerCalculator.computeNextTrigger(
                hour = hour,
                minute = minute,
                repeatDaysMask = repeatDaysMask
            )
            val resolvedLabel = currentState.title.trim().ifEmpty { "Not Hatırlatıcısı" }
            val entity = AlarmEntity(
                label = resolvedLabel,
                noteId = noteId,
                deliveryType = deliveryType,
                escalateAfterMinutes = if (deliveryType == AlarmDeliveryType.NOTIFICATION) escalateAfterMinutes else null,
                hour = hour,
                minute = minute,
                triggerAtEpochMs = nextTrigger,
                repeatDaysMask = repeatDaysMask,
                isEnabled = true,
                challengeType = if (deliveryType == AlarmDeliveryType.ALARM) challengeType else DismissChallengeType.SWIPE,
                challengeDifficulty = challengeDifficulty,
                challengeCount = challengeCount,
                vibrate = true,
                fadeInSeconds = prefs.defaultFadeInSeconds,
                snoozeMinutes = prefs.defaultSnoozeMinutes,
                maxSnoozes = 3,
                createdAt = System.currentTimeMillis()
            )
            val alarmId = alarmRepository.saveAlarm(entity)
            val saved = entity.copy(id = alarmId)
            alarmSchedulingPort.syncAlarm(saved)
            _uiState.update { state ->
                if (state.alarms.any { it.id == alarmId }) state
                else state.copy(alarms = state.alarms + saved)
            }
        }
    }

    fun toggleNoteAlarm(alarm: AlarmEntity, enabled: Boolean) {
        viewModelScope.launch {
            val nextTrigger = if (enabled) {
                NextTriggerCalculator.computeNextTrigger(
                    hour = alarm.hour,
                    minute = alarm.minute,
                    repeatDaysMask = alarm.repeatDaysMask
                )
            } else {
                null
            }
            alarmRepository.setEnabled(alarm.id, enabled, nextTrigger)
            val updated = alarm.copy(isEnabled = enabled, triggerAtEpochMs = nextTrigger)
            if (enabled) {
                alarmSchedulingPort.syncAlarm(updated)
            } else {
                alarmSchedulingPort.cancelAlarm(alarm.id)
            }
            _uiState.update { state ->
                state.copy(alarms = state.alarms.map { if (it.id == alarm.id) updated else it })
            }
        }
    }

    fun deleteNoteAlarm(alarmId: Long) {
        viewModelScope.launch {
            alarmSchedulingPort.cancelAlarm(alarmId)
            alarmRepository.deleteAlarm(alarmId)
            _uiState.update { state ->
                state.copy(alarms = state.alarms.filterNot { it.id == alarmId })
            }
        }
    }

    fun deleteCurrentNote(onDeleted: () -> Unit) {
        isDeleted = true
        voiceRecorderManager.cancelRecording()
        voicePlayerManager.stop()
        viewModelScope.launch {
            val id = _uiState.value.noteId
            if (id > 0L) {
                _uiState.value.alarms.forEach { alarm ->
                    alarmSchedulingPort.cancelAlarm(alarm.id)
                    alarmRepository.deleteAlarm(alarm.id)
                }
                val paths = noteRepository.deleteNoteAndReturnMediaPaths(id)
                mediaStorageManager.deleteFiles(paths)
            }
            onDeleted()
        }
    }

    fun saveAndClose(onDone: () -> Unit) {
        if (voiceRecorderManager.state.value.isRecording) {
            stopAndAttachVoiceRecording()
        }
        voicePlayerManager.stop()
        viewModelScope.launch {
            persistCurrentState()
            onDone()
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private suspend fun attachMedia(
        type: AttachmentType,
        filePath: String,
        durationMs: Long,
        waveformCsv: String
    ) {
        val noteId = ensureNotePersisted()
        val entity = MediaAttachmentEntity(
            noteId = noteId,
            type = type,
            filePath = filePath,
            durationMs = durationMs,
            waveformCsv = waveformCsv,
            createdAt = System.currentTimeMillis()
        )
        val id = noteRepository.addAttachment(entity)
        val saved = entity.copy(id = id)
        _uiState.update { state ->
            if (state.attachments.any { it.id == id }) state
            else state.copy(attachments = state.attachments + saved)
        }
    }

    private suspend fun ensureNotePersisted(): Long {
        val current = _uiState.value
        if (current.noteId > 0L) return current.noteId
        val id = saveNoteSnapshot(current)
        _uiState.update { it.copy(noteId = id) }
        observeAttachmentsAndAlarms(id)
        return id
    }

    private suspend fun persistCurrentState() {
        if (isDeleted) return
        val state = _uiState.value
        val hasContent = state.title.isNotBlank() ||
            state.body.isNotBlank() ||
            state.checklistItems.any { it.text.isNotBlank() } ||
            state.attachments.isNotEmpty() ||
            state.alarms.isNotEmpty()

        if (!hasContent) {
            if (state.noteId > 0L) {
                noteRepository.deleteNoteAndReturnMediaPaths(state.noteId)
            }
            return
        }

        if (state.noteId == 0L || hasUnsavedTextEdits) {
            val savedId = saveNoteSnapshot(state)
            _uiState.update { it.copy(noteId = savedId) }
            hasUnsavedTextEdits = false
        }
    }

    private suspend fun saveNoteSnapshot(state: NoteEditorUiState): Long {
        val now = System.currentTimeMillis()
        val noteEntity = NoteEntity(
            id = state.noteId,
            title = state.title.trim(),
            body = state.body.trimEnd(),
            isChecklist = state.isChecklist,
            isPinned = state.isPinned,
            isArchived = state.isArchived,
            tintKey = state.tintKey,
            tagsCsv = state.tags.joinToString(","),
            createdAt = createdAtMs,
            updatedAt = now
        )
        val checklistEntities = state.checklistItems
            .filter { it.text.isNotBlank() }
            .mapIndexed { idx, item ->
                ChecklistItemEntity(
                    noteId = state.noteId,
                    text = item.text.trim(),
                    isChecked = item.isChecked,
                    position = idx
                )
            }
        return noteRepository.saveNote(noteEntity, checklistEntities)
    }

    override fun onCleared() {
        super.onCleared()
        voiceRecorderManager.cancelRecording()
        voicePlayerManager.stop()
    }

    companion object {
        fun defaultReminderTime(): LocalTime = LocalTime.now().plusMinutes(30)
    }
}
