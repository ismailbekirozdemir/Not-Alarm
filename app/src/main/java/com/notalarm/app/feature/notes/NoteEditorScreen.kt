package com.notalarm.app.feature.notes

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AlarmAdd
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.notalarm.app.core.database.entity.AlarmEntity
import com.notalarm.app.core.database.entity.MediaAttachmentEntity
import com.notalarm.app.core.designsystem.LocalAppTokens
import com.notalarm.app.core.designsystem.NoteTintKey
import com.notalarm.app.core.designsystem.components.NotAlarmCard
import com.notalarm.app.core.designsystem.components.SectionHeader
import com.notalarm.app.core.media.VoicePlayerState
import com.notalarm.app.core.media.VoiceRecorderState
import com.notalarm.app.core.model.AlarmDeliveryType
import com.notalarm.app.core.model.AttachmentType
import com.notalarm.app.domain.alarm.WeekdayMask
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteEditorScreen(
    onBack: () -> Unit,
    viewModel: NoteEditorViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val recorderState by viewModel.recorderState.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    val tokens = LocalAppTokens.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showTintPicker by remember { mutableStateOf(false) }
    var showReminderSheet by remember { mutableStateOf(false) }
    var showTagDialog by remember { mutableStateOf(false) }
    var showPhotoSourceDialog by remember { mutableStateOf(false) }
    var lightboxAttachment by remember { mutableStateOf<MediaAttachmentEntity?>(null) }
    var initialActionHandled by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.importGalleryImage(uri)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        viewModel.onCameraCaptureResult(success)
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoiceRecording()
        }
    }

    val triggerVoiceRecord: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.startVoiceRecording()
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(state.isLoaded) {
        if (state.isLoaded && !initialActionHandled && state.noteId == 0L) {
            initialActionHandled = true
            when (state.initialMode) {
                NoteCaptureMode.VOICE -> triggerVoiceRecord()
                NoteCaptureMode.PHOTO -> showPhotoSourceDialog = true
                else -> Unit
            }
        }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    val saveAndNavigateBack: () -> Unit = {
        viewModel.saveAndClose(onBack)
    }

    BackHandler(onBack = saveAndNavigateBack)

    val noteBackground = tokens.colors.noteSurface(state.tintKey)
    val images = state.attachments.filter { it.type == AttachmentType.IMAGE }
    val audios = state.attachments.filter { it.type == AttachmentType.AUDIO }

    Scaffold(
        containerColor = noteBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = noteBackground,
                    titleContentColor = tokens.colors.inkPrimary,
                    navigationIconContentColor = tokens.colors.inkPrimary,
                    actionIconContentColor = tokens.colors.inkPrimary
                ),
                navigationIcon = {
                    IconButton(onClick = saveAndNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Kaydet ve Geri Dön"
                        )
                    }
                },
                title = {},
                actions = {
                    IconButton(onClick = { showTintPicker = !showTintPicker }) {
                        Icon(
                            imageVector = Icons.Outlined.Palette,
                            contentDescription = "Kart Tonu"
                        )
                    }
                    IconButton(onClick = viewModel::togglePin) {
                        Icon(
                            imageVector = Icons.Outlined.PushPin,
                            contentDescription = "Sabitle",
                            tint = if (state.isPinned) tokens.colors.accent else tokens.colors.inkPrimary
                        )
                    }
                    IconButton(onClick = viewModel::toggleArchive) {
                        Icon(
                            imageVector = if (state.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                            contentDescription = "Arşiv"
                        )
                    }
                    IconButton(onClick = { viewModel.deleteCurrentNote(onBack) }) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Notu Sil",
                            tint = tokens.colors.danger
                        )
                    }
                }
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.colors.surface)
                    .imePadding()
                    .navigationBarsPadding()
            ) {
                AnimatedVisibility(visible = showTintPicker) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NoteTintKey.entries.forEach { tint ->
                            val selected = state.tintKey == tint.key
                            val swatch = tokens.colors.noteSurface(tint.key)
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) tokens.colors.accent else tokens.colors.border,
                                        shape = CircleShape
                                    )
                                    .clickable { viewModel.selectTint(tint.key) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = tint.labelTr,
                                        tint = tokens.colors.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = tokens.colors.border, thickness = tokens.shapes.borderWidth)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = viewModel::toggleChecklistMode) {
                            Icon(
                                imageVector = Icons.Outlined.Checklist,
                                contentDescription = "Liste Modu",
                                tint = if (state.isChecklist) tokens.colors.accent else tokens.colors.inkPrimary
                            )
                        }
                        IconButton(onClick = { showPhotoSourceDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoCamera,
                                contentDescription = "Fotoğraf Ekle"
                            )
                        }
                        IconButton(onClick = {
                            if (recorderState.isRecording) {
                                viewModel.stopAndAttachVoiceRecording()
                            } else {
                                triggerVoiceRecord()
                            }
                        }) {
                            Icon(
                                imageVector = Icons.Outlined.Mic,
                                contentDescription = "Ses Kaydet",
                                tint = if (recorderState.isRecording) tokens.colors.danger else tokens.colors.inkPrimary
                            )
                        }
                        IconButton(onClick = { showReminderSheet = true }) {
                            Icon(
                                imageVector = Icons.Outlined.AlarmAdd,
                                contentDescription = "Hatırlatıcı Ekle",
                                tint = if (state.alarms.isNotEmpty()) tokens.colors.accent else tokens.colors.inkPrimary
                            )
                        }
                    }
                    TextButton(onClick = saveAndNavigateBack) {
                        Text(
                            text = "Kaydet",
                            style = tokens.typography.title,
                            color = tokens.colors.accent
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (images.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    images.forEach { image ->
                        Box(
                            modifier = Modifier
                                .size(width = 148.dp, height = 148.dp)
                                .clip(RoundedCornerShape(tokens.shapes.controlRadius))
                                .border(tokens.shapes.borderWidth, tokens.colors.border, RoundedCornerShape(tokens.shapes.controlRadius))
                                .clickable { lightboxAttachment = image }
                        ) {
                            AsyncImage(
                                model = File(image.filePath),
                                contentDescription = "Not görseli",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(tokens.colors.canvas.copy(alpha = 0.8f))
                                    .clickable { viewModel.removeAttachment(image) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Fotoğrafı Kaldır",
                                    tint = tokens.colors.inkPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }

            Box(modifier = Modifier.fillMaxWidth()) {
                if (state.title.isEmpty()) {
                    Text(
                        text = "Başlık",
                        style = tokens.typography.headline,
                        color = tokens.colors.inkMuted
                    )
                }
                BasicTextField(
                    value = state.title,
                    onValueChange = viewModel::updateTitle,
                    textStyle = tokens.typography.headline.copy(color = tokens.colors.inkPrimary),
                    cursorBrush = SolidColor(tokens.colors.accent),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            AnimatedVisibility(visible = recorderState.isRecording) {
                LiveVoiceRecordingPanel(
                    state = recorderState,
                    onTogglePause = viewModel::toggleVoiceRecordingPause,
                    onCancel = viewModel::cancelVoiceRecording,
                    onStopAndSave = viewModel::stopAndAttachVoiceRecording
                )
            }

            if (audios.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = "Ses Kayıtları", trailingText = "${audios.size}")
                    audios.forEach { audio ->
                        VoiceAttachmentCard(
                            attachment = audio,
                            playerState = playerState,
                            onTogglePlay = { viewModel.toggleAudioPlay(audio) },
                            onSeek = { pos -> viewModel.seekAudio(audio.id, pos) },
                            onDelete = { viewModel.removeAttachment(audio) }
                        )
                    }
                }
            }

            if (state.isChecklist) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = "Yapılacaklar Listesi")
                    state.checklistItems.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (item.isChecked) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                                contentDescription = null,
                                tint = if (item.isChecked) tokens.colors.accent else tokens.colors.inkSecondary,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.toggleChecklistItemChecked(item.localKey)
                                    }
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                if (item.text.isEmpty()) {
                                    Text(
                                        text = "Madde ekle...",
                                        style = tokens.typography.body,
                                        color = tokens.colors.inkMuted
                                    )
                                }
                                BasicTextField(
                                    value = item.text,
                                    onValueChange = { viewModel.updateChecklistItemText(item.localKey, it) },
                                    textStyle = tokens.typography.body.copy(
                                        color = if (item.isChecked) tokens.colors.inkMuted else tokens.colors.inkPrimary,
                                        textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    cursorBrush = SolidColor(tokens.colors.accent),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (idx > 0) {
                                IconButton(
                                    onClick = { viewModel.moveChecklistItem(item.localKey, -1) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ArrowUpward,
                                        contentDescription = "Yukarı Taşı",
                                        tint = tokens.colors.inkMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            if (idx < state.checklistItems.lastIndex) {
                                IconButton(
                                    onClick = { viewModel.moveChecklistItem(item.localKey, 1) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ArrowDownward,
                                        contentDescription = "Aşağı Taşı",
                                        tint = tokens.colors.inkMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = { viewModel.removeChecklistItem(item.localKey) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Sil",
                                    tint = tokens.colors.inkMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(tokens.shapes.controlRadius))
                            .clickable(onClick = viewModel::addChecklistItem)
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            tint = tokens.colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Madde ekle",
                            style = tokens.typography.title,
                            color = tokens.colors.accent
                        )
                    }
                }
            }

            Box(modifier = Modifier.fillMaxWidth()) {
                if (state.body.isEmpty()) {
                    Text(
                        text = if (state.isChecklist) "Ek açıklama (isteğe bağlı)..." else "Notunuzu yazın...",
                        style = tokens.typography.body,
                        color = tokens.colors.inkMuted
                    )
                }
                BasicTextField(
                    value = state.body,
                    onValueChange = viewModel::updateBody,
                    textStyle = tokens.typography.body.copy(color = tokens.colors.inkPrimary),
                    cursorBrush = SolidColor(tokens.colors.accent),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(title = "Etiketler")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.tags.forEach { tag ->
                        val shape = RoundedCornerShape(tokens.shapes.pillRadius)
                        Row(
                            modifier = Modifier
                                .clip(shape)
                                .background(tokens.colors.surfaceSubtle)
                                .border(tokens.shapes.borderWidth, tokens.colors.border, shape)
                                .padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "#$tag",
                                style = tokens.typography.monoMeta,
                                color = tokens.colors.inkPrimary
                            )
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Etiketi Kaldır",
                                tint = tokens.colors.inkMuted,
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { viewModel.removeTag(tag) }
                            )
                        }
                    }
                    val addShape = RoundedCornerShape(tokens.shapes.pillRadius)
                    Row(
                        modifier = Modifier
                            .clip(addShape)
                            .background(tokens.colors.surfaceSubtle)
                            .border(tokens.shapes.borderWidth, tokens.colors.border, addShape)
                            .clickable { showTagDialog = true }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            tint = tokens.colors.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Etiket",
                            style = tokens.typography.label,
                            color = tokens.colors.accent
                        )
                    }
                }
            }

            if (state.alarms.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = "Bağlı Hatırlatıcılar", trailingText = "${state.alarms.size}")
                    state.alarms.forEach { alarm ->
                        AttachedNoteAlarmRow(
                            alarm = alarm,
                            onToggle = { enabled -> viewModel.toggleNoteAlarm(alarm, enabled) },
                            onDelete = { viewModel.deleteNoteAlarm(alarm.id) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(36.dp))
        }
    }

    if (showPhotoSourceDialog) {
        AlertDialog(
            onDismissRequest = { showPhotoSourceDialog = false },
            containerColor = tokens.colors.surface,
            titleContentColor = tokens.colors.inkPrimary,
            textContentColor = tokens.colors.inkSecondary,
            title = { Text("Fotoğraf Ekle", style = tokens.typography.headline) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NotAlarmCard(
                        contentPadding = PaddingValues(14.dp),
                        onClick = {
                            showPhotoSourceDialog = false
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, tint = tokens.colors.accent)
                            Text("Galeriden Seç", style = tokens.typography.title, color = tokens.colors.inkPrimary)
                        }
                    }
                    NotAlarmCard(
                        contentPadding = PaddingValues(14.dp),
                        onClick = {
                            showPhotoSourceDialog = false
                            val uri = viewModel.prepareCameraCapture()
                            cameraLauncher.launch(uri)
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Outlined.PhotoCamera, contentDescription = null, tint = tokens.colors.accent)
                            Text("Kamera ile Çek", style = tokens.typography.title, color = tokens.colors.inkPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPhotoSourceDialog = false }) {
                    Text("Kapat")
                }
            }
        )
    }

    if (showTagDialog) {
        var newTag by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showTagDialog = false },
            containerColor = tokens.colors.surface,
            title = { Text("Etiket Ekle", style = tokens.typography.headline) },
            text = {
                OutlinedTextField(
                    value = newTag,
                    onValueChange = { newTag = it },
                    singleLine = true,
                    placeholder = { Text("ör. iş, fikir, alışveriş") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.addTag(newTag)
                    showTagDialog = false
                }) {
                    Text("Ekle")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTagDialog = false }) {
                    Text("İptal")
                }
            }
        )
    }

    if (showReminderSheet) {
        NoteReminderSheet(
            defaultChallengeType = prefs.defaultChallengeType,
            onDismiss = { showReminderSheet = false },
            onConfirm = { hour, minute, deliveryType, repeatDaysMask, escalateAfterMinutes, challengeType, difficulty, count ->
                viewModel.attachReminderToNote(
                    hour = hour,
                    minute = minute,
                    deliveryType = deliveryType,
                    repeatDaysMask = repeatDaysMask,
                    escalateAfterMinutes = escalateAfterMinutes,
                    challengeType = challengeType,
                    challengeDifficulty = difficulty,
                    challengeCount = count
                )
                showReminderSheet = false
            }
        )
    }

    lightboxAttachment?.let { attachment ->
        PhotoLightboxDialog(
            filePath = attachment.filePath,
            onDismiss = { lightboxAttachment = null },
            onDelete = {
                viewModel.removeAttachment(attachment)
                lightboxAttachment = null
            }
        )
    }
}

@Composable
private fun LiveVoiceRecordingPanel(
    state: VoiceRecorderState,
    onTogglePause: () -> Unit,
    onCancel: () -> Unit,
    onStopAndSave: () -> Unit
) {
    val tokens = LocalAppTokens.current
    NotAlarmCard(
        borderColor = tokens.colors.danger,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (state.isPaused) tokens.colors.warning else tokens.colors.danger)
                )
                Text(
                    text = if (state.isPaused) "Duraklatıldı" else "Kaydediliyor",
                    style = tokens.typography.title,
                    color = tokens.colors.inkPrimary
                )
            }
            Text(
                text = formatDurationMmSs(state.elapsedMs),
                style = tokens.typography.monoMeta,
                color = tokens.colors.inkPrimary
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        WaveformCanvas(
            amplitudes = state.liveAmplitudes.ifEmpty { List(24) { 0.12f } },
            progressRatio = 1f,
            activeColor = tokens.colors.danger,
            inactiveColor = tokens.colors.surfaceHighlight,
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onCancel) {
                Text("İptal", color = tokens.colors.inkSecondary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onTogglePause) {
                    Icon(
                        imageVector = if (state.isPaused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                        contentDescription = if (state.isPaused) "Devam Et" else "Duraklat",
                        tint = tokens.colors.inkPrimary
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(tokens.shapes.controlRadius))
                        .background(tokens.colors.accent)
                        .clickable(onClick = onStopAndSave)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Stop,
                        contentDescription = null,
                        tint = tokens.colors.onAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Ekle",
                        style = tokens.typography.label,
                        color = tokens.colors.onAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun VoiceAttachmentCard(
    attachment: MediaAttachmentEntity,
    playerState: VoicePlayerState,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onDelete: () -> Unit
) {
    val tokens = LocalAppTokens.current
    val isActive = playerState.activeAttachmentId == attachment.id
    val isPlaying = isActive && playerState.isPlaying
    val totalMs = if (isActive && playerState.durationMs > 0L) playerState.durationMs else attachment.durationMs.coerceAtLeast(1L)
    val currentMs = if (isActive) playerState.positionMs else 0L
    val progress = (currentMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)

    val bars = remember(attachment.waveformCsv) {
        attachment.waveformCsv
            .split(",")
            .mapNotNull { it.trim().toFloatOrNull() }
            .ifEmpty { List(28) { 0.35f } }
    }

    NotAlarmCard(contentPadding = PaddingValues(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(tokens.colors.accent)
                    .clickable(onClick = onTogglePlay),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                    contentDescription = if (isPlaying) "Duraklat" else "Oynat",
                    tint = tokens.colors.onAccent,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                WaveformCanvas(
                    amplitudes = bars,
                    progressRatio = progress,
                    activeColor = tokens.colors.accent,
                    inactiveColor = tokens.colors.surfaceHighlight,
                    onTapRatio = { ratio ->
                        if (isActive) {
                            onSeek((totalMs * ratio).toLong())
                        } else {
                            onTogglePlay()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatDurationMmSs(currentMs),
                        style = tokens.typography.monoMeta,
                        color = tokens.colors.inkSecondary
                    )
                    Text(
                        text = formatDurationMmSs(totalMs),
                        style = tokens.typography.monoMeta,
                        color = tokens.colors.inkMuted
                    )
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Ses Kaydını Sil",
                    tint = tokens.colors.inkMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun WaveformCanvas(
    amplitudes: List<Float>,
    progressRatio: Float,
    activeColor: androidx.compose.ui.graphics.Color,
    inactiveColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    onTapRatio: ((Float) -> Unit)? = null
) {
    val tapModifier = if (onTapRatio != null) {
        modifier.pointerInput(Unit) {
            detectTapGestures { offset ->
                val ratio = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                onTapRatio(ratio)
            }
        }
    } else {
        modifier
    }

    Canvas(modifier = tapModifier) {
        val count = amplitudes.size.coerceAtLeast(1)
        val gap = 3.dp.toPx()
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2.dp.toPx())
        val progressIndex = (progressRatio * count).toInt()

        amplitudes.forEachIndexed { idx, amp ->
            val barH = (size.height * amp.coerceIn(0.1f, 1f)).coerceAtLeast(4.dp.toPx())
            val x = idx * (barWidth + gap)
            val top = (size.height - barH) / 2f
            drawRoundRect(
                color = if (idx <= progressIndex) activeColor else inactiveColor,
                topLeft = Offset(x, top),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
private fun AttachedNoteAlarmRow(
    alarm: AlarmEntity,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val tokens = LocalAppTokens.current
    NotAlarmCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (alarm.deliveryType == AlarmDeliveryType.ALARM) {
                    Icons.Outlined.Alarm
                } else {
                    Icons.Outlined.NotificationsNone
                },
                contentDescription = null,
                tint = if (alarm.isEnabled) tokens.colors.accent else tokens.colors.inkMuted
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = String.format(Locale.US, "%02d:%02d", alarm.hour, alarm.minute),
                    style = tokens.typography.title.copy(fontFeatureSettings = "tnum"),
                    color = tokens.colors.inkPrimary
                )
                val modeDesc = buildString {
                    append(if (alarm.deliveryType == AlarmDeliveryType.ALARM) "Alarm" else "Bildirim")
                    append(" • ")
                    append(WeekdayMask.formatSummaryTr(alarm.repeatDaysMask))
                    if (alarm.escalateAfterMinutes != null) {
                        append(" • +${alarm.escalateAfterMinutes}dk yükselt")
                    }
                }
                Text(
                    text = modeDesc,
                    style = tokens.typography.monoMeta,
                    color = tokens.colors.inkSecondary
                )
            }
            Switch(
                checked = alarm.isEnabled,
                onCheckedChange = onToggle
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Hatırlatıcıyı Sil",
                    tint = tokens.colors.inkMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun PhotoLightboxDialog(
    filePath: String,
    onDismiss: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = LocalAppTokens.current
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.colors.canvas)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 4f)
                        offset = if (scale > 1f) offset + pan else Offset.Zero
                    }
                }
        ) {
            AsyncImage(
                model = File(filePath),
                contentDescription = "Tam ekran fotoğraf",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(tokens.colors.surface.copy(alpha = 0.85f))
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Kapat",
                        tint = tokens.colors.inkPrimary
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(tokens.colors.surface.copy(alpha = 0.85f))
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Fotoğrafı Sil",
                        tint = tokens.colors.danger
                    )
                }
            }
        }
    }
}
