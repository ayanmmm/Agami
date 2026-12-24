package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ChecklistEntry
import com.example.data.NoteColorTint
import com.example.data.NoteItem
import com.example.data.NoteMode
import com.example.ui.AgamiRoutes
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassRowSurface
import com.example.ui.components.TopCircleActionButton
import com.example.ui.theme.AgamiOnSurface
import com.example.ui.theme.AgamiOnSurfaceVariant
import com.example.ui.theme.AgamiOutlineVariant
import com.example.ui.theme.AgamiPrimaryContainer
import com.example.ui.theme.AgamiSecondary
import com.example.ui.theme.AgamiSurfaceBright
import com.example.ui.theme.NoteLavender
import com.example.ui.theme.NoteMint
import com.example.ui.theme.NotePeach
import com.example.ui.theme.NoteSand
import com.example.ui.theme.NoteSky
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class NoteFilter(val label: String) {
    ALL("All"),
    PINNED("Pinned"),
    CHECKLISTS("Checklists"),
    IDEAS("Ideas")
}

@Composable
fun NotesScreen(
    notes: List<NoteItem>,
    showQuickModal: Boolean,
    onDismissQuickModal: () -> Unit,
    onOpenQuickModal: () -> Unit,
    onNavigateToEditor: (NoteItem?) -> Unit,
    onTogglePin: (NoteItem) -> Unit,
    onToggleChecklistItem: (NoteItem, Int) -> Unit,
    onToggleNotesViewMode: (Boolean) -> Unit,
    notesListView: Boolean = false,
    onQuickSaveNote: (title: String, body: String, mode: NoteMode, color: NoteColorTint) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(NoteFilter.ALL) }
    var isListView by remember { mutableStateOf(notesListView) }
    var modalTitle by remember { mutableStateOf("") }
    var modalBody by remember { mutableStateOf("") }
    var modalColor by remember { mutableStateOf(NoteColorTint.SKY) }
    var modalMode by remember { mutableStateOf(NoteMode.NOTE) }

    val filteredNotes = remember(notes, searchQuery, activeFilter) {
        val q = searchQuery.trim().lowercase()
        notes.filter { note ->
            val mode = NoteMode.fromCode(note.mode)
            val matchesFilter = when (activeFilter) {
                NoteFilter.ALL -> true
                NoteFilter.PINNED -> note.pinned
                NoteFilter.CHECKLISTS -> mode == NoteMode.CHECKLIST
                NoteFilter.IDEAS -> mode == NoteMode.IDEA || note.tag.equals("Ideas", true)
            }
            val matchesQuery = q.isEmpty() ||
                note.title.lowercase().contains(q) ||
                note.body.lowercase().contains(q) ||
                note.tag.lowercase().contains(q) ||
                note.checklistItems.any { it.text.lowercase().contains(q) }
            matchesFilter && matchesQuery
        }
    }

    val pinnedNotes = filteredNotes.filter { it.pinned }
    val otherNotes = filteredNotes.filter { !it.pinned }
    val totalPinnedCount = notes.count { it.pinned }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Notes",
                        style = MaterialTheme.typography.headlineLarge,
                        color = AgamiOnSurface
                    )
                    Text(
                        text = "${notes.size} notes · $totalPinnedCount pinned",
                        style = MaterialTheme.typography.labelMedium,
                        color = AgamiOnSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    TopCircleActionButton(
                        icon = if (isListView) Icons.Filled.GridView else Icons.Filled.ViewAgenda,
                        contentDescription = if (isListView) "Switch to grid view" else "Switch to list view",
                        onClick = { onToggleNotesViewMode(!isListView) },
                        testTag = "notes_layout_toggle"
                    )
                    TopCircleActionButton(
                        icon = Icons.Filled.EditNote,
                        contentDescription = "Full note editor",
                        onClick = { onNavigateToEditor(null) },
                        testTag = "notes_full_editor_btn"
                    )
                }
            }
        }

        // Frosted Search & Quick Capture Bar
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
                contentPadding = PaddingValues(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search notes",
                        tint = AgamiOnSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search notes, checklists, tags...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AgamiOnSurfaceVariant
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = AgamiOnSurface),
                            cursorBrush = SolidColor(AgamiPrimaryContainer),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("notes_search_input")
                        )
                    }
                    TopCircleActionButton(
                        icon = Icons.Filled.CheckBox,
                        contentDescription = "New checklist",
                        iconTint = AgamiPrimaryContainer,
                        visualSize = 32.dp,
                        onClick = {
                            modalTitle = "Quick Checklist"
                            modalBody = "• Item 1\n• Item 2\n• Item 3"
                            modalMode = NoteMode.CHECKLIST
                            modalColor = NoteColorTint.SKY
                            onOpenQuickModal()
                        },
                        testTag = "notes_quick_checklist_btn"
                    )
                    TopCircleActionButton(
                        icon = Icons.Filled.Mic,
                        contentDescription = "New voice memo",
                        iconTint = AgamiOnSurfaceVariant,
                        visualSize = 32.dp,
                        onClick = {
                            val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                            modalTitle = "Voice Memo"
                            modalBody = "Recorded at $time — "
                            modalMode = NoteMode.NOTE
                            modalColor = NoteColorTint.LAVENDER
                            onOpenQuickModal()
                        },
                        testTag = "notes_quick_voice_btn"
                    )
                }
            }
        }

        // Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NoteFilter.entries.forEach { filter ->
                    val selected = activeFilter == filter
                    GlassRowSurface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .testTag("notes_filter_${filter.name.lowercase()}")
                            .clickable(role = Role.Tab) { activeFilter = filter },
                        shape = CircleShape,
                        containerColor = if (selected) AgamiPrimaryContainer else AgamiSurfaceBright.copy(alpha = 0.78f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (filter == NoteFilter.PINNED) {
                                Icon(
                                    imageVector = Icons.Filled.PushPin,
                                    contentDescription = null,
                                    tint = if (selected) Color.White else AgamiOnSurface,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) Color.White else AgamiOnSurface
                            )
                        }
                    }
                }
            }
        }

        // Pinned Section
        if (pinnedNotes.isNotEmpty()) {
            item {
                Text(
                    text = "PINNED",
                    style = MaterialTheme.typography.labelMedium,
                    color = AgamiOnSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
            item {
                NotesGridOrList(
                    notes = pinnedNotes,
                    isListView = isListView,
                    onCardClick = onNavigateToEditor,
                    onTogglePin = onTogglePin,
                    onToggleChecklistItem = onToggleChecklistItem
                )
            }
        }

        // Others Section
        if (otherNotes.isNotEmpty()) {
            item {
                Text(
                    text = "OTHERS",
                    style = MaterialTheme.typography.labelMedium,
                    color = AgamiOnSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
            item {
                NotesGridOrList(
                    notes = otherNotes,
                    isListView = isListView,
                    onCardClick = onNavigateToEditor,
                    onTogglePin = onTogglePin,
                    onToggleChecklistItem = onToggleChecklistItem
                )
            }
        }

        if (filteredNotes.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No notes match this filter yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AgamiOnSurfaceVariant
                    )
                }
            }
        }
    }

    if (showQuickModal) {
        AlertDialog(
            onDismissRequest = onDismissQuickModal,
            containerColor = AgamiSurfaceBright,
            shape = RoundedCornerShape(24.dp),
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "New note",
                        style = MaterialTheme.typography.titleLarge,
                        color = AgamiOnSurface
                    )
                    TopCircleActionButton(
                        icon = Icons.Filled.Close,
                        contentDescription = "Close",
                        onClick = onDismissQuickModal,
                        visualSize = 32.dp
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = modalTitle,
                        onValueChange = { modalTitle = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = modalBody,
                        onValueChange = { modalBody = it },
                        label = { Text("Take a note...") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            NoteColorTint.SKY,
                            NoteColorTint.PEACH,
                            NoteColorTint.LAVENDER,
                            NoteColorTint.MINT,
                            NoteColorTint.SAND
                        ).forEach { tint ->
                            val selected = modalColor == tint
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(tint.toColor())
                                    .clickable { modalColor = tint },
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    modifier = Modifier.size(26.dp),
                                    shape = CircleShape,
                                    color = tint.toColor(),
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) AgamiPrimaryContainer else AgamiOutlineVariant
                                    )
                                ) {}
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onQuickSaveNote(modalTitle, modalBody, modalMode, modalColor)
                        modalTitle = ""
                        modalBody = ""
                        modalMode = NoteMode.NOTE
                        onDismissQuickModal()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AgamiSecondary),
                    shape = CircleShape
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissQuickModal) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun NotesGridOrList(
    notes: List<NoteItem>,
    isListView: Boolean,
    onCardClick: (NoteItem) -> Unit,
    onTogglePin: (NoteItem) -> Unit,
    onToggleChecklistItem: (NoteItem, Int) -> Unit
) {
    if (isListView) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            notes.forEach { note ->
                NoteGlassCard(
                    note = note,
                    onClick = { onCardClick(note) },
                    onTogglePin = { onTogglePin(note) },
                    onToggleChecklistItem = { idx -> onToggleChecklistItem(note, idx) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    } else {
        val leftColumn = notes.filterIndexed { index, _ -> index % 2 == 0 }
        val rightColumn = notes.filterIndexed { index, _ -> index % 2 == 1 }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                leftColumn.forEach { note ->
                    NoteGlassCard(
                        note = note,
                        onClick = { onCardClick(note) },
                        onTogglePin = { onTogglePin(note) },
                        onToggleChecklistItem = { idx -> onToggleChecklistItem(note, idx) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rightColumn.forEach { note ->
                    NoteGlassCard(
                        note = note,
                        onClick = { onCardClick(note) },
                        onTogglePin = { onTogglePin(note) },
                        onToggleChecklistItem = { idx -> onToggleChecklistItem(note, idx) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteGlassCard(
    note: NoteItem,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleChecklistItem: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = NoteColorTint.fromCode(note.color).toColor().copy(alpha = 0.90f)
    val isChecklist = NoteMode.fromCode(note.mode) == NoteMode.CHECKLIST && note.checklistItems.isNotEmpty()

    GlassCard(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .testTag("note_card_${note.id}")
            .clickable(role = Role.Button, onClick = onClick),
        containerColor = bgColor,
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = note.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = AgamiOnSurface,
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 4.dp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(CircleShape)
                    .testTag("note_pin_${note.id}")
                    .clickable(role = Role.Button, onClick = onTogglePin),
                contentAlignment = Alignment.TopEnd
            ) {
                Icon(
                    imageVector = if (note.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                    contentDescription = if (note.pinned) "Unpin note" else "Pin note",
                    tint = if (note.pinned) AgamiPrimaryContainer else AgamiOnSurfaceVariant,
                    modifier = Modifier
                        .padding(4.dp)
                        .size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        if (isChecklist) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                note.checklistItems.forEachIndexed { idx, entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Checkbox) { onToggleChecklistItem(idx) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (entry.done) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                            contentDescription = if (entry.done) "Checked" else "Unchecked",
                            tint = if (entry.done) AgamiPrimaryContainer else AgamiOnSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = entry.text,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                textDecoration = if (entry.done) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (entry.done) AgamiOnSurfaceVariant else AgamiOnSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else if (note.body.isNotBlank()) {
            Text(
                text = note.body,
                style = MaterialTheme.typography.bodyMedium,
                color = AgamiOnSurfaceVariant,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (note.tag.isNotBlank()) {
                GlassRowSurface(
                    shape = CircleShape,
                    containerColor = AgamiSurfaceBright.copy(alpha = 0.85f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (note.color == "NEUTRAL") {
                            Icon(
                                imageVector = Icons.Filled.Alarm,
                                contentDescription = null,
                                tint = AgamiPrimaryContainer,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Text(
                            text = note.tag,
                            style = MaterialTheme.typography.labelSmall,
                            color = AgamiOnSurface
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }

            val footerRight = if (isChecklist) {
                "${note.checklistItems.count { it.done }}/${note.checklistItems.size}"
            } else {
                note.dateLabel
            }
            Text(
                text = footerRight,
                style = MaterialTheme.typography.labelSmall,
                color = AgamiOnSurfaceVariant
            )
        }
    }
}

fun NoteColorTint.toColor(): Color = when (this) {
    NoteColorTint.SKY -> NoteSky
    NoteColorTint.PEACH -> NotePeach
    NoteColorTint.LAVENDER -> NoteLavender
    NoteColorTint.MINT -> NoteMint
    NoteColorTint.SAND -> NoteSand
    NoteColorTint.NEUTRAL -> AgamiSurfaceBright.copy(alpha = 0.78f)
}
