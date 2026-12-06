package com.notalarm.app.core.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.notalarm.app.core.database.NotAlarmDatabase
import com.notalarm.app.core.database.entity.AlarmEntity
import com.notalarm.app.core.database.entity.ChecklistItemEntity
import com.notalarm.app.core.database.entity.MediaAttachmentEntity
import com.notalarm.app.core.database.entity.NoteEntity
import com.notalarm.app.core.database.entity.RoutineCompletionEntity
import com.notalarm.app.core.database.entity.RoutineEntity
import com.notalarm.app.core.database.entity.RoutineStepEntity
import com.notalarm.app.core.datastore.ClockFaceStyle
import com.notalarm.app.core.datastore.NotesLayout
import com.notalarm.app.core.datastore.ObsidianAccent
import com.notalarm.app.core.datastore.ShapeStyle
import com.notalarm.app.core.datastore.ThemeMode
import com.notalarm.app.core.datastore.ThemePreset
import com.notalarm.app.core.datastore.UserPreferences
import com.notalarm.app.core.datastore.UserPreferencesRepository
import com.notalarm.app.core.media.MediaStorageManager
import com.notalarm.app.core.model.AlarmDeliveryType
import com.notalarm.app.core.model.AttachmentType
import com.notalarm.app.core.model.DismissChallengeType
import com.notalarm.app.core.model.MathDifficulty
import com.notalarm.app.core.model.RoutineMode
import com.notalarm.app.system.alarm.AlarmScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class BackupPreferences(
    val themePreset: String,
    val themeMode: String,
    val obsidianAccent: String,
    val shapeStyle: String,
    val clockFaceStyle: String,
    val notesLayout: String,
    val defaultChallengeType: String,
    val defaultSnoozeMinutes: Int,
    val defaultFadeInSeconds: Int
)

@Serializable
data class BackupNote(
    val id: Long,
    val title: String,
    val body: String,
    val isChecklist: Boolean,
    val isPinned: Boolean,
    val isArchived: Boolean,
    val tintKey: String,
    val tagsCsv: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class BackupChecklistItem(
    val id: Long,
    val noteId: Long,
    val text: String,
    val isChecked: Boolean,
    val position: Int
)

@Serializable
data class BackupMediaAttachment(
    val id: Long,
    val noteId: Long,
    val type: String,
    val relativePath: String,
    val durationMs: Long,
    val waveformCsv: String,
    val createdAt: Long
)

@Serializable
data class BackupAlarm(
    val id: Long,
    val label: String,
    val noteId: Long? = null,
    val routineId: Long? = null,
    val linkedRoutineId: Long? = null,
    val deliveryType: String,
    val escalateAfterMinutes: Int? = null,
    val hour: Int,
    val minute: Int,
    val triggerAtEpochMs: Long? = null,
    val repeatDaysMask: Int,
    val isEnabled: Boolean,
    val challengeType: String,
    val challengeDifficulty: String,
    val challengeCount: Int,
    val challengeCustomText: String,
    val soundUri: String? = null,
    val vibrate: Boolean,
    val fadeInSeconds: Int,
    val snoozeMinutes: Int,
    val maxSnoozes: Int,
    val currentSnoozeCount: Int,
    val createdAt: Long
)

@Serializable
data class BackupRoutine(
    val id: Long,
    val name: String,
    val description: String,
    val mode: String,
    val repeatDaysMask: Int,
    val windowStartMinute: Int? = null,
    val windowEndMinute: Int? = null,
    val accentKey: String,
    val position: Int,
    val createdAt: Long
)

@Serializable
data class BackupRoutineStep(
    val id: Long,
    val routineId: Long,
    val title: String,
    val durationSeconds: Int? = null,
    val position: Int
)

@Serializable
data class BackupRoutineCompletion(
    val id: Long,
    val routineId: Long,
    val stepId: Long? = null,
    val dateEpochDay: Long,
    val completedAt: Long
)

@Serializable
data class BackupSnapshot(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAtEpochMs: Long,
    val preferences: BackupPreferences,
    val notes: List<BackupNote>,
    val checklistItems: List<BackupChecklistItem>,
    val attachments: List<BackupMediaAttachment>,
    val routines: List<BackupRoutine>,
    val routineSteps: List<BackupRoutineStep>,
    val routineCompletions: List<BackupRoutineCompletion>,
    val alarms: List<BackupAlarm>
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

data class BackupSummary(
    val notesCount: Int,
    val alarmsCount: Int,
    val routinesCount: Int,
    val mediaCount: Int
)

@Singleton
class LocalBackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: NotAlarmDatabase,
    private val preferencesRepository: UserPreferencesRepository,
    private val mediaStorageManager: MediaStorageManager,
    private val alarmScheduler: AlarmScheduler
) {
    suspend fun exportToZip(destinationUri: Uri): BackupSummary = withContext(Dispatchers.IO) {
        val noteDao = database.noteDao()
        val alarmDao = database.alarmDao()
        val routineDao = database.routineDao()

        val prefs = preferencesRepository.preferences.first()
        val notesWithDetails = noteDao.getAllNotesSnapshot()
        val alarms = alarmDao.getAllAlarmsSnapshot()
        val routinesWithSteps = routineDao.getAllRoutinesSnapshot()
        val completions = routineDao.getAllCompletionsSnapshot()

        val mediaRoot = mediaStorageManager.mediaRootDir
        val allAttachments = notesWithDetails.flatMap { it.attachments }

        val snapshot = BackupSnapshot(
            schemaVersion = BackupSnapshot.CURRENT_SCHEMA_VERSION,
            exportedAtEpochMs = System.currentTimeMillis(),
            preferences = prefs.toBackup(),
            notes = notesWithDetails.map { it.note.toBackup() },
            checklistItems = notesWithDetails.flatMap { it.checklistItems }.map { it.toBackup() },
            attachments = allAttachments.map { att ->
                att.toBackup(toRelativeMediaPath(att.filePath, mediaRoot))
            },
            routines = routinesWithSteps.map { it.routine.toBackup() },
            routineSteps = routinesWithSteps.flatMap { it.steps }.map { it.toBackup() },
            routineCompletions = completions.map { it.toBackup() },
            alarms = alarms.map { it.toBackup() }
        )

        val outputStream = context.contentResolver.openOutputStream(destinationUri)
            ?: error("Hedef dosya açılamadı")

        var bundledMediaCount = 0
        outputStream.use { rawOut ->
            ZipOutputStream(BufferedOutputStream(rawOut)).use { zipOut ->
                zipOut.putNextEntry(ZipEntry(BACKUP_JSON_ENTRY))
                zipOut.write(encodeSnapshot(snapshot).toByteArray(Charsets.UTF_8))
                zipOut.closeEntry()

                val addedPaths = mutableSetOf<String>()
                allAttachments.forEach { att ->
                    val file = File(att.filePath)
                    val rel = toRelativeMediaPath(att.filePath, mediaRoot)
                    if (file.exists() && file.isFile && addedPaths.add(rel)) {
                        zipOut.putNextEntry(ZipEntry(rel))
                        FileInputStream(file).use { input ->
                            input.copyTo(zipOut)
                        }
                        zipOut.closeEntry()
                        bundledMediaCount++
                    }
                }
            }
        }

        BackupSummary(
            notesCount = snapshot.notes.size,
            alarmsCount = snapshot.alarms.size,
            routinesCount = snapshot.routines.size,
            mediaCount = bundledMediaCount
        )
    }

    suspend fun importFromZip(sourceUri: Uri): BackupSummary = withContext(Dispatchers.IO) {
        val inputStream = context.contentResolver.openInputStream(sourceUri)
            ?: error("Yedek dosyası açılamadı")

        val stagingDir = File(context.cacheDir, "restore_${UUID.randomUUID()}").apply { mkdirs() }
        val stagingCanonical = stagingDir.canonicalPath + File.separator
        var snapshotJson: String? = null

        try {
            inputStream.use { rawIn ->
                ZipInputStream(BufferedInputStream(rawIn)).use { zipIn ->
                    var entry = zipIn.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            if (entry.name == BACKUP_JSON_ENTRY) {
                                snapshotJson = zipIn.readBytes().toString(Charsets.UTF_8)
                            } else if (entry.name.startsWith("media/")) {
                                val outFile = File(stagingDir, entry.name)
                                // Prevent Zip Slip path traversal
                                if (!outFile.canonicalPath.startsWith(stagingCanonical)) {
                                    error("Geçersiz yedek dosya yolu: ${entry.name}")
                                }
                                outFile.parentFile?.mkdirs()
                                FileOutputStream(outFile).use { out ->
                                    zipIn.copyTo(out)
                                }
                            }
                        }
                        zipIn.closeEntry()
                        entry = zipIn.nextEntry
                    }
                }
            }

            val rawJson = snapshotJson ?: error("Yedek içinde $BACKUP_JSON_ENTRY bulunamadı")
            val snapshot = decodeSnapshot(rawJson)
            require(snapshot.schemaVersion == BackupSnapshot.CURRENT_SCHEMA_VERSION) {
                "Desteklenmeyen yedek sürümü: ${snapshot.schemaVersion}"
            }

            val existingAlarms = database.alarmDao().getEnabledAlarms()
            existingAlarms.forEach { alarmScheduler.cancelAlarm(it.id) }

            val mediaRoot = mediaStorageManager.mediaRootDir
            mediaRoot.deleteRecursively()
            mediaRoot.mkdirs()

            val stagedMediaDir = File(stagingDir, "media")
            var restoredMediaCount = 0
            if (stagedMediaDir.exists()) {
                stagedMediaDir.walkTopDown().filter { it.isFile }.forEach { srcFile ->
                    val relUnderMedia = srcFile.relativeTo(stagedMediaDir).path
                    val dstFile = File(mediaRoot, relUnderMedia)
                    dstFile.parentFile?.mkdirs()
                    srcFile.copyTo(dstFile, overwrite = true)
                    restoredMediaCount++
                }
            }

            val noteDao = database.noteDao()
            val alarmDao = database.alarmDao()
            val routineDao = database.routineDao()

            database.withTransaction {
                alarmDao.deleteAllAlarms()
                noteDao.deleteAllNotes()
                routineDao.deleteAllRoutines()

                snapshot.notes.forEach { noteDao.insertNote(it.toEntity()) }
                noteDao.insertChecklistItems(snapshot.checklistItems.map { it.toEntity() })
                noteDao.insertAttachments(
                    snapshot.attachments.map { att ->
                        att.toEntity(resolveMediaPath(att.relativePath, mediaRoot))
                    }
                )

                snapshot.routines.forEach { routineDao.insertRoutine(it.toEntity()) }
                routineDao.insertSteps(snapshot.routineSteps.map { it.toEntity() })
                routineDao.insertCompletions(snapshot.routineCompletions.map { it.toEntity() })

                alarmDao.insertAlarms(snapshot.alarms.map { it.toEntity() })
            }

            preferencesRepository.restoreFromBackup(snapshot.preferences.toDomain())
            alarmScheduler.rescheduleAllFromDb()

            BackupSummary(
                notesCount = snapshot.notes.size,
                alarmsCount = snapshot.alarms.size,
                routinesCount = snapshot.routines.size,
                mediaCount = restoredMediaCount
            )
        } finally {
            stagingDir.deleteRecursively()
        }
    }

    companion object {
        const val BACKUP_JSON_ENTRY = "backup.json"
        private val json = Json {
            ignoreUnknownKeys = true
            prettyPrint = true
        }

        fun encodeSnapshot(snapshot: BackupSnapshot): String = json.encodeToString(snapshot)

        fun decodeSnapshot(raw: String): BackupSnapshot = json.decodeFromString(raw)

        fun toRelativeMediaPath(absolutePath: String, mediaRootDir: File): String {
            val file = File(absolutePath)
            return runCatching {
                val rel = file.relativeTo(mediaRootDir).invariantSeparatorsPath
                "media/$rel"
            }.getOrElse {
                "media/${file.name}"
            }
        }

        fun resolveMediaPath(relativePath: String, mediaRootDir: File): String {
            val trimmed = relativePath.removePrefix("media/").removePrefix("media\\")
            return File(mediaRootDir, trimmed).absolutePath
        }
    }
}

private fun UserPreferences.toBackup() = BackupPreferences(
    themePreset = themePreset.name,
    themeMode = themeMode.name,
    obsidianAccent = obsidianAccent.name,
    shapeStyle = shapeStyle.name,
    clockFaceStyle = clockFaceStyle.name,
    notesLayout = notesLayout.name,
    defaultChallengeType = defaultChallengeType.name,
    defaultSnoozeMinutes = defaultSnoozeMinutes,
    defaultFadeInSeconds = defaultFadeInSeconds
)

private fun BackupPreferences.toDomain() = UserPreferences(
    themePreset = enumOrDefault(themePreset, ThemePreset.STUDIO),
    themeMode = enumOrDefault(themeMode, ThemeMode.SYSTEM),
    obsidianAccent = enumOrDefault(obsidianAccent, ObsidianAccent.AMBER),
    shapeStyle = enumOrDefault(shapeStyle, ShapeStyle.BALANCED),
    clockFaceStyle = enumOrDefault(clockFaceStyle, ClockFaceStyle.DIGITAL_BOLD),
    notesLayout = enumOrDefault(notesLayout, NotesLayout.GRID),
    defaultChallengeType = enumOrDefault(defaultChallengeType, DismissChallengeType.SWIPE),
    defaultSnoozeMinutes = defaultSnoozeMinutes,
    defaultFadeInSeconds = defaultFadeInSeconds
)

private fun NoteEntity.toBackup() = BackupNote(
    id = id,
    title = title,
    body = body,
    isChecklist = isChecklist,
    isPinned = isPinned,
    isArchived = isArchived,
    tintKey = tintKey,
    tagsCsv = tagsCsv,
    createdAt = createdAt,
    updatedAt = updatedAt
)

private fun BackupNote.toEntity() = NoteEntity(
    id = id,
    title = title,
    body = body,
    isChecklist = isChecklist,
    isPinned = isPinned,
    isArchived = isArchived,
    tintKey = tintKey,
    tagsCsv = tagsCsv,
    createdAt = createdAt,
    updatedAt = updatedAt
)

private fun ChecklistItemEntity.toBackup() = BackupChecklistItem(
    id = id,
    noteId = noteId,
    text = text,
    isChecked = isChecked,
    position = position
)

private fun BackupChecklistItem.toEntity() = ChecklistItemEntity(
    id = id,
    noteId = noteId,
    text = text,
    isChecked = isChecked,
    position = position
)

private fun MediaAttachmentEntity.toBackup(relPath: String) = BackupMediaAttachment(
    id = id,
    noteId = noteId,
    type = type.name,
    relativePath = relPath,
    durationMs = durationMs,
    waveformCsv = waveformCsv,
    createdAt = createdAt
)

private fun BackupMediaAttachment.toEntity(absolutePath: String) = MediaAttachmentEntity(
    id = id,
    noteId = noteId,
    type = enumOrDefault(type, AttachmentType.IMAGE),
    filePath = absolutePath,
    durationMs = durationMs,
    waveformCsv = waveformCsv,
    createdAt = createdAt
)

private fun RoutineEntity.toBackup() = BackupRoutine(
    id = id,
    name = name,
    description = description,
    mode = mode.name,
    repeatDaysMask = repeatDaysMask,
    windowStartMinute = windowStartMinute,
    windowEndMinute = windowEndMinute,
    accentKey = accentKey,
    position = position,
    createdAt = createdAt
)

private fun BackupRoutine.toEntity() = RoutineEntity(
    id = id,
    name = name,
    description = description,
    mode = enumOrDefault(mode, RoutineMode.GUIDED_SEQUENCE),
    repeatDaysMask = repeatDaysMask,
    windowStartMinute = windowStartMinute,
    windowEndMinute = windowEndMinute,
    accentKey = accentKey,
    position = position,
    createdAt = createdAt
)

private fun RoutineStepEntity.toBackup() = BackupRoutineStep(
    id = id,
    routineId = routineId,
    title = title,
    durationSeconds = durationSeconds,
    position = position
)

private fun BackupRoutineStep.toEntity() = RoutineStepEntity(
    id = id,
    routineId = routineId,
    title = title,
    durationSeconds = durationSeconds,
    position = position
)

private fun RoutineCompletionEntity.toBackup() = BackupRoutineCompletion(
    id = id,
    routineId = routineId,
    stepId = stepId,
    dateEpochDay = dateEpochDay,
    completedAt = completedAt
)

private fun BackupRoutineCompletion.toEntity() = RoutineCompletionEntity(
    id = id,
    routineId = routineId,
    stepId = stepId,
    dateEpochDay = dateEpochDay,
    completedAt = completedAt
)

private fun AlarmEntity.toBackup() = BackupAlarm(
    id = id,
    label = label,
    noteId = noteId,
    routineId = routineId,
    linkedRoutineId = linkedRoutineId,
    deliveryType = deliveryType.name,
    escalateAfterMinutes = escalateAfterMinutes,
    hour = hour,
    minute = minute,
    triggerAtEpochMs = triggerAtEpochMs,
    repeatDaysMask = repeatDaysMask,
    isEnabled = isEnabled,
    challengeType = challengeType.name,
    challengeDifficulty = challengeDifficulty.name,
    challengeCount = challengeCount,
    challengeCustomText = challengeCustomText,
    soundUri = soundUri,
    vibrate = vibrate,
    fadeInSeconds = fadeInSeconds,
    snoozeMinutes = snoozeMinutes,
    maxSnoozes = maxSnoozes,
    currentSnoozeCount = currentSnoozeCount,
    createdAt = createdAt
)

private fun BackupAlarm.toEntity() = AlarmEntity(
    id = id,
    label = label,
    noteId = noteId,
    routineId = routineId,
    linkedRoutineId = linkedRoutineId,
    deliveryType = enumOrDefault(deliveryType, AlarmDeliveryType.ALARM),
    escalateAfterMinutes = escalateAfterMinutes,
    hour = hour,
    minute = minute,
    triggerAtEpochMs = triggerAtEpochMs,
    repeatDaysMask = repeatDaysMask,
    isEnabled = isEnabled,
    challengeType = enumOrDefault(challengeType, DismissChallengeType.SWIPE),
    challengeDifficulty = enumOrDefault(challengeDifficulty, MathDifficulty.EASY),
    challengeCount = challengeCount,
    challengeCustomText = challengeCustomText,
    soundUri = soundUri,
    vibrate = vibrate,
    fadeInSeconds = fadeInSeconds,
    snoozeMinutes = snoozeMinutes,
    maxSnoozes = maxSnoozes,
    currentSnoozeCount = currentSnoozeCount,
    createdAt = createdAt
)

private inline fun <reified T : Enum<T>> enumOrDefault(raw: String, fallback: T): T =
    enumValues<T>().firstOrNull { it.name == raw } ?: fallback
