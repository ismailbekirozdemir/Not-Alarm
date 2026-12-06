package com.notalarm.app.feature.notes

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.notalarm.app.core.database.entity.NoteWithDetails
import com.notalarm.app.core.datastore.NotesLayout
import com.notalarm.app.core.designsystem.LocalAppTokens
import com.notalarm.app.core.designsystem.components.NotAlarmCard
import com.notalarm.app.core.designsystem.components.NotAlarmEmptyState
import com.notalarm.app.core.model.AlarmDeliveryType
import com.notalarm.app.core.model.AttachmentType
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@Composable
fun NotesScreen(
    onOpenNote: (Long) -> Unit,
    onCreateNote: (NoteCaptureMode) -> Unit,
    viewModel: NotesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val tokens = LocalAppTokens.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val triggerUndoDelete: (Long) -> Unit = { noteId ->
        viewModel.stageDelete(noteId)
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = "Not silindi",
                actionLabel = "Geri Al",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoDelete(noteId)
            } else {
                viewModel.commitDelete(noteId)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            NotesSearchBar(
                query = uiState.searchQuery,
                onQueryChange = viewModel::setSearchQuery,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )

            NotesFilterStrip(
                activeFilter = uiState.activeFilter,
                tags = uiState.availableTags,
                onSelectFilter = viewModel::setFilter
            )

            Box(modifier = Modifier.weight(1f)) {
                if (!uiState.isLoading && uiState.notes.isEmpty()) {
                    NotAlarmEmptyState(
                        icon = Icons.AutoMirrored.Outlined.StickyNote2,
                        title = if (uiState.searchQuery.isNotBlank()) "Eşleşen not bulunamadı" else "Henüz not yok",
                        subtitle = if (uiState.searchQuery.isNotBlank()) {
                            "Arama terimini veya filtreyi temizlemeyi deneyin."
                        } else {
                            "Aşağıdaki hızlı yakalama çubuğundan metin, liste, ses veya fotoğraf notu başlatın."
                        }
                    )
                } else if (uiState.notesLayout == NotesLayout.GRID) {
                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 84.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalItemSpacing = 10.dp
                    ) {
                        items(uiState.notes, key = { it.note.id }) { detail ->
                            NoteSummaryCard(
                                detail = detail,
                                compactChecklistLimit = 4,
                                onClick = { onOpenNote(detail.note.id) },
                                onTogglePin = { viewModel.togglePin(detail.note.id, detail.note.isPinned) },
                                onToggleArchive = { viewModel.toggleArchive(detail.note.id, detail.note.isArchived) },
                                onDelete = { triggerUndoDelete(detail.note.id) },
                                onToggleChecklistItem = viewModel::toggleChecklistItem
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 84.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(uiState.notes, key = { it.note.id }) { detail ->
                            NoteSummaryCard(
                                detail = detail,
                                compactChecklistLimit = 6,
                                onClick = { onOpenNote(detail.note.id) },
                                onTogglePin = { viewModel.togglePin(detail.note.id, detail.note.isPinned) },
                                onToggleArchive = { viewModel.toggleArchive(detail.note.id, detail.note.isArchived) },
                                onDelete = { triggerUndoDelete(detail.note.id) },
                                onToggleChecklistItem = viewModel::toggleChecklistItem
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            QuickCaptureDock(onCreateNote = onCreateNote)
        }
    }
}

@Composable
private fun NotesSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAppTokens.current
    val shape = RoundedCornerShape(tokens.shapes.controlRadius)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tokens.colors.surface)
            .then(
                if (tokens.shapes.usesBorders) {
                    Modifier.border(tokens.shapes.borderWidth, tokens.colors.border, shape)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = null,
            tint = tokens.colors.inkMuted,
            modifier = Modifier.size(18.dp)
        )
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = "Notlarda, listelerde veya etiketlerde ara",
                    style = tokens.typography.body,
                    color = tokens.colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = tokens.typography.body.copy(color = tokens.colors.inkPrimary),
                cursorBrush = SolidColor(tokens.colors.accent),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (query.isNotEmpty()) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "Temizle",
                tint = tokens.colors.inkSecondary,
                modifier = Modifier
                    .size(18.dp)
                    .clickable { onQueryChange("") }
            )
        }
    }
}

@Composable
private fun NotesFilterStrip(
    activeFilter: NotesFilter,
    tags: List<String>,
    onSelectFilter: (NotesFilter) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterPill("Tümü", activeFilter == NotesFilter.All) { onSelectFilter(NotesFilter.All) }
        FilterPill("Sabitli", activeFilter == NotesFilter.Pinned) { onSelectFilter(NotesFilter.Pinned) }
        FilterPill("Hatırlatıcılı", activeFilter == NotesFilter.WithReminders) { onSelectFilter(NotesFilter.WithReminders) }
        FilterPill("Sesli", activeFilter == NotesFilter.WithVoice) { onSelectFilter(NotesFilter.WithVoice) }
        tags.forEach { tag ->
            val selected = activeFilter is NotesFilter.Tag && activeFilter.tag.equals(tag, ignoreCase = true)
            FilterPill("#$tag", selected) { onSelectFilter(NotesFilter.Tag(tag)) }
        }
        FilterPill("Arşiv", activeFilter == NotesFilter.Archived) { onSelectFilter(NotesFilter.Archived) }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalAppTokens.current
    val shape = RoundedCornerShape(tokens.shapes.pillRadius)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) tokens.colors.accent else tokens.colors.surfaceSubtle)
            .then(
                if (!selected && tokens.shapes.usesBorders) {
                    Modifier.border(tokens.shapes.borderWidth, tokens.colors.border, shape)
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = tokens.typography.label,
            color = if (selected) tokens.colors.onAccent else tokens.colors.inkSecondary
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun NoteSummaryCard(
    detail: NoteWithDetails,
    compactChecklistLimit: Int,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
    onDelete: () -> Unit,
    onToggleChecklistItem: (Long, Boolean) -> Unit
) {
    val tokens = LocalAppTokens.current
    val haptic = LocalHapticFeedback.current
    var showMenu by remember { mutableStateOf(false) }

    val images = detail.attachments.filter { it.type == AttachmentType.IMAGE }
    val audios = detail.attachments.filter { it.type == AttachmentType.AUDIO }
    val activeAlarms = detail.alarms.filter { it.isEnabled }
    val tags = NotesViewModel.parseTags(detail.note.tagsCsv)

    NotAlarmCard(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    showMenu = true
                }
            ),
        containerColor = tokens.colors.noteSurface(detail.note.tintKey),
        contentPadding = PaddingValues(12.dp)
    ) {
        if (images.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .clip(RoundedCornerShape(tokens.shapes.controlRadius))
                    .background(tokens.colors.surfaceSubtle)
            ) {
                AsyncImage(
                    model = File(images.first().filePath),
                    contentDescription = "Not görseli",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (images.size > 1) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(tokens.shapes.pillRadius))
                            .background(tokens.colors.canvas.copy(alpha = 0.85f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "+${images.size - 1}",
                            style = tokens.typography.monoMeta,
                            color = tokens.colors.inkPrimary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = detail.note.title.ifBlank { "Başlıksız Not" },
                style = tokens.typography.title,
                color = if (detail.note.title.isBlank()) tokens.colors.inkMuted else tokens.colors.inkPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (detail.note.isPinned) {
                    Icon(
                        imageVector = Icons.Outlined.PushPin,
                        contentDescription = "Sabitli",
                        tint = tokens.colors.accent,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = "Seçenekler",
                            tint = tokens.colors.inkMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (detail.note.isPinned) "Sabitlemeyi Kaldır" else "Sabitle") },
                            leadingIcon = { Icon(Icons.Outlined.PushPin, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onTogglePin()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (detail.note.isArchived) "Arşivden Çıkar" else "Arşivle") },
                            leadingIcon = {
                                Icon(
                                    if (detail.note.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                showMenu = false
                                onToggleArchive()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Sil") },
                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }

        if (detail.note.body.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = detail.note.body,
                style = tokens.typography.body,
                color = tokens.colors.inkSecondary,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis
            )
        }

        val sortedItems = detail.checklistItems.sortedBy { it.position }
        if (sortedItems.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                sortedItems.take(compactChecklistLimit).forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleChecklistItem(item.id, !item.isChecked)
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (item.isChecked) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                            contentDescription = null,
                            tint = if (item.isChecked) tokens.colors.accent else tokens.colors.inkMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = item.text,
                            style = tokens.typography.body.copy(
                                textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (item.isChecked) tokens.colors.inkMuted else tokens.colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (sortedItems.size > compactChecklistLimit) {
                    Text(
                        text = "+${sortedItems.size - compactChecklistLimit} madde daha",
                        style = tokens.typography.monoMeta,
                        color = tokens.colors.inkMuted
                    )
                }
            }
        }

        if (audios.isNotEmpty() || activeAlarms.isNotEmpty() || tags.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                audios.forEach { audio ->
                    MetaChip(
                        icon = Icons.Outlined.GraphicEq,
                        text = formatDurationMmSs(audio.durationMs),
                        highlight = false
                    )
                }
                activeAlarms.take(2).forEach { alarm ->
                    MetaChip(
                        icon = if (alarm.deliveryType == AlarmDeliveryType.ALARM) {
                            Icons.Outlined.Alarm
                        } else {
                            Icons.Outlined.NotificationsNone
                        },
                        text = String.format(Locale.US, "%02d:%02d", alarm.hour, alarm.minute),
                        highlight = true
                    )
                }
                tags.take(3).forEach { tag ->
                    MetaChip(
                        icon = null,
                        text = "#$tag",
                        highlight = false
                    )
                }
            }
        }
    }
}

@Composable
private fun MetaChip(
    icon: ImageVector?,
    text: String,
    highlight: Boolean
) {
    val tokens = LocalAppTokens.current
    val shape = RoundedCornerShape(tokens.shapes.pillRadius)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(if (highlight) tokens.colors.surfaceHighlight else tokens.colors.surfaceSubtle)
            .then(
                if (tokens.shapes.usesBorders) {
                    Modifier.border(tokens.shapes.borderWidth, tokens.colors.border, shape)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlight) tokens.colors.accent else tokens.colors.inkSecondary,
                modifier = Modifier.size(13.dp)
            )
        }
        Text(
            text = text,
            style = tokens.typography.monoMeta,
            color = if (highlight) tokens.colors.inkPrimary else tokens.colors.inkSecondary
        )
    }
}

@Composable
private fun QuickCaptureDock(
    onCreateNote: (NoteCaptureMode) -> Unit
) {
    val tokens = LocalAppTokens.current
    val haptic = LocalHapticFeedback.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(tokens.colors.surface)
    ) {
        HorizontalDivider(color = tokens.colors.border, thickness = tokens.shapes.borderWidth)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(tokens.shapes.controlRadius))
                    .background(tokens.colors.accent)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCreateNote(NoteCaptureMode.TEXT)
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    tint = tokens.colors.onAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Yeni Not",
                    style = tokens.typography.title,
                    color = tokens.colors.onAccent
                )
            }
            QuickCaptureIconButton(
                icon = Icons.Outlined.Checklist,
                description = "Liste Notu",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCreateNote(NoteCaptureMode.CHECKLIST)
                }
            )
            QuickCaptureIconButton(
                icon = Icons.Outlined.Mic,
                description = "Sesli Not",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCreateNote(NoteCaptureMode.VOICE)
                }
            )
            QuickCaptureIconButton(
                icon = Icons.Outlined.PhotoCamera,
                description = "Fotoğraflı Not",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCreateNote(NoteCaptureMode.PHOTO)
                }
            )
        }
    }
}

@Composable
private fun QuickCaptureIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit
) {
    val tokens = LocalAppTokens.current
    val shape = RoundedCornerShape(tokens.shapes.controlRadius)
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(shape)
            .background(tokens.colors.surfaceSubtle)
            .then(
                if (tokens.shapes.usesBorders) {
                    Modifier.border(tokens.shapes.borderWidth, tokens.colors.border, shape)
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = tokens.colors.inkPrimary,
            modifier = Modifier.size(20.dp)
        )
    }
}

fun formatDurationMmSs(durationMs: Long): String {
    val totalSec = (durationMs / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
