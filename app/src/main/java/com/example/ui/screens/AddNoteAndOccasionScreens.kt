package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.unit.dp
import com.example.data.ChecklistEntry
import com.example.data.NoteColorTint
import com.example.data.NoteItem
import com.example.data.NoteMode
import com.example.data.OccasionCategory
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassRowSurface
import com.example.ui.components.PrimaryCta3dButton
import com.example.ui.components.TopCircleActionButton
import com.example.ui.theme.AgamiError
import com.example.ui.theme.AgamiOnSurface
import com.example.ui.theme.AgamiOnSurfaceVariant
import com.example.ui.theme.AgamiOutline
import com.example.ui.theme.AgamiPrimaryContainer
import com.example.ui.theme.AgamiSurfaceBright
import com.example.ui.theme.NoteLavender
import com.example.ui.theme.NoteMint
import com.example.ui.theme.NotePeach
import com.example.ui.theme.NoteSand
import com.example.ui.theme.NoteSky

@Composable
fun AddNoteScreen(
    existingNote: NoteItem?,
    onSaveNote: (
        noteId: String?,
        title: String,
        body: String,
        mode: NoteMode,
        color: NoteColorTint,
        tag: String,
        pinned: Boolean,
        checklistItems: List<ChecklistEntry>
    ) -> Unit,
    onDeleteNote: ((String) -> Unit)?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    var title by remember(existingNote?.id) { mutableStateOf(existingNote?.title.orEmpty()) }
    var body by remember(existingNote?.id) { mutableStateOf(existingNote?.body.orEmpty()) }
    var tag by remember(existingNote?.id) { mutableStateOf(existingNote?.tag.orEmpty()) }
    var mode by remember(existingNote?.id) {
        mutableStateOf(NoteMode.fromCode(existingNote?.mode))
    }
    var tint by remember(existingNote?.id) {
        val parsed = NoteColorTint.fromCode(existingNote?.color)
        mutableStateOf(if (parsed == NoteColorTint.NEUTRAL) NoteColorTint.SKY else parsed)
    }
    var pinned by remember(existingNote?.id) { mutableStateOf(existingNote?.pinned ?: false) }

    val checklistItems = remember(existingNote?.id) {
        mutableStateListOf<ChecklistEntry>().apply {
            val existing = existingNote?.checklistItems.orEmpty()
            if (existing.isNotEmpty()) {
                addAll(existing)
            } else {
                add(ChecklistEntry(text = "", done = false))
                add(ChecklistEntry(text = "", done = false))
            }
        }
    }

    val cardColor = when (tint) {
        NoteColorTint.SKY -> NoteSky.copy(alpha = 0.88f)
        NoteColorTint.PEACH -> NotePeach.copy(alpha = 0.88f)
        NoteColorTint.LAVENDER -> NoteLavender.copy(alpha = 0.88f)
        NoteColorTint.MINT -> NoteMint.copy(alpha = 0.88f)
        NoteColorTint.SAND -> NoteSand.copy(alpha = 0.88f)
        NoteColorTint.NEUTRAL -> AgamiSurfaceBright.copy(alpha = 0.88f)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Capture",
                    style = MaterialTheme.typography.labelMedium,
                    color = AgamiOnSurfaceVariant
                )
                Text(
                    text = if (existingNote == null) "New note" else "Edit note",
                    style = MaterialTheme.typography.headlineLarge,
                    color = AgamiOnSurface
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                if (existingNote != null && onDeleteNote != null) {
                    TopCircleActionButton(
                        icon = Icons.Filled.DeleteOutline,
                        contentDescription = "Delete note",
                        onClick = { onDeleteNote(existingNote.id) },
                        iconTint = AgamiError,
                        testTag = "delete_note_button"
                    )
                }
                TopCircleActionButton(
                    icon = if (pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                    contentDescription = if (pinned) "Unpin note" else "Pin note",
                    onClick = { pinned = !pinned },
                    containerColor = if (pinned) AgamiPrimaryContainer else AgamiSurfaceBright.copy(alpha = 0.82f),
                    iconTint = if (pinned) Color.White else AgamiOnSurface,
                    testTag = "pin_note_button"
                )
                TopCircleActionButton(
                    icon = Icons.Filled.Close,
                    contentDescription = "Close",
                    onClick = onClose,
                    testTag = "close_note_button"
                )
            }
        }

        // Thumb-Zone Composer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Mode Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NoteMode.entries.forEach { tab ->
                    val selected = mode == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .testTag("note_mode_${tab.code}")
                            .clickable(role = Role.Tab) { mode = tab },
                        contentAlignment = Alignment.Center
                    ) {
                        GlassRowSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = CircleShape,
                            containerColor = if (selected) AgamiPrimaryContainer else AgamiSurfaceBright.copy(alpha = 0.80f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (selected) Color.White else AgamiOnSurface
                                )
                            }
                        }
                    }
                }
            }

            // Note Canvas Card
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                containerColor = cardColor,
                contentPadding = PaddingValues(16.dp)
            ) {
                // Title
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (title.isEmpty()) {
                        Text(
                            text = "Title",
                            style = MaterialTheme.typography.titleLarge,
                            color = AgamiOnSurfaceVariant
                        )
                    }
                    BasicTextField(
                        value = title,
                        onValueChange = { title = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleLarge.copy(color = AgamiOnSurface),
                        cursorBrush = SolidColor(AgamiPrimaryContainer),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("note_title_input")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (mode == NoteMode.CHECKLIST) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        checklistItems.forEachIndexed { idx, entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable(role = Role.Checkbox) {
                                            checklistItems[idx] = entry.copy(done = !entry.done)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (entry.done) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                                        contentDescription = if (entry.done) "Checked" else "Unchecked",
                                        tint = if (entry.done) AgamiPrimaryContainer else AgamiOutline,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    if (entry.text.isEmpty()) {
                                        Text(
                                            text = "List item ${idx + 1}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = AgamiOnSurfaceVariant
                                        )
                                    }
                                    BasicTextField(
                                        value = entry.text,
                                        onValueChange = { newText ->
                                            checklistItems[idx] = entry.copy(text = newText)
                                        },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = AgamiOnSurface),
                                        cursorBrush = SolidColor(AgamiPrimaryContainer),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (checklistItems.size > 1) {
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable(role = Role.Button) {
                                                checklistItems.removeAt(idx)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Remove item",
                                            tint = AgamiOnSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .testTag("add_checklist_item_button")
                                .clickable(role = Role.Button) {
                                    checklistItems.add(ChecklistEntry(text = "", done = false))
                                }
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Add item",
                                tint = AgamiPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Add item",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = AgamiPrimaryContainer
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                    ) {
                        if (body.isEmpty()) {
                            Text(
                                text = if (mode == NoteMode.IDEA) "Capture your spark or thought..." else "Write your note...",
                                style = MaterialTheme.typography.bodyLarge,
                                color = AgamiOnSurfaceVariant
                            )
                        }
                        BasicTextField(
                            value = body,
                            onValueChange = { body = it },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = AgamiOnSurface),
                            cursorBrush = SolidColor(AgamiPrimaryContainer),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("note_body_input")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Optional tag row
                GlassRowSurface(
                    shape = CircleShape,
                    containerColor = AgamiSurfaceBright.copy(alpha = 0.72f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Tag:",
                            style = MaterialTheme.typography.labelMedium,
                            color = AgamiOnSurfaceVariant
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (tag.isEmpty()) {
                                Text(
                                    text = "Work, Travel, Recipe, Ideas...",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AgamiOnSurfaceVariant
                                )
                            }
                            BasicTextField(
                                value = tag,
                                onValueChange = { tag = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.labelMedium.copy(color = AgamiOnSurface),
                                cursorBrush = SolidColor(AgamiPrimaryContainer),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // 1-Click Pastel Glass Color Tints
            val tintChoices = listOf(
                NoteColorTint.SKY to NoteSky,
                NoteColorTint.PEACH to NotePeach,
                NoteColorTint.LAVENDER to NoteLavender,
                NoteColorTint.MINT to NoteMint,
                NoteColorTint.SAND to NoteSand
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Card tint",
                    style = MaterialTheme.typography.labelMedium,
                    color = AgamiOnSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    tintChoices.forEach { (choice, swatchColor) ->
                        val selected = tint == choice
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.RadioButton) { tint = choice },
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                modifier = Modifier.size(30.dp),
                                shape = CircleShape,
                                color = swatchColor,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) AgamiPrimaryContainer else AgamiSurfaceBright
                                ),
                                shadowElevation = 3.dp
                            ) {}
                        }
                    }
                }
            }

            PrimaryCta3dButton(
                text = "Save note",
                testTag = "save_note_button",
                onClick = {
                    onSaveNote(
                        existingNote?.id,
                        title,
                        body,
                        mode,
                        tint,
                        tag,
                        pinned,
                        checklistItems.toList()
                    )
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddOccasionScreen(
    onSaveOccasion: (
        title: String,
        category: OccasionCategory,
        dateLabel: String,
        daysAway: Int,
        reminderNote: String,
        prepLabels: List<String>
    ) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(OccasionCategory.BIRTHDAY) }
    var dateLabel by remember { mutableStateOf("25 Dec") }
    var daysAway by remember { mutableIntStateOf(7) }
    var reminderNote by remember { mutableStateOf("Reminder 1 day before") }
    val selectedPrep = remember { mutableStateListOf("Gift", "Card") }
    val prepChoices = listOf("Gift", "Card", "Cake", "RSVP", "Plans", "Flowers")

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Daily Life",
                    style = MaterialTheme.typography.labelMedium,
                    color = AgamiOnSurfaceVariant
                )
                Text(
                    text = "New occasion",
                    style = MaterialTheme.typography.headlineLarge,
                    color = AgamiOnSurface
                )
            }
            TopCircleActionButton(
                icon = Icons.Filled.Close,
                contentDescription = "Close",
                onClick = onClose,
                testTag = "close_occasion_button"
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = NotePeach.copy(alpha = 0.80f)
            ) {
                Text(
                    text = "Event name",
                    style = MaterialTheme.typography.labelMedium,
                    color = AgamiOnSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (title.isEmpty()) {
                        Text(
                            text = "e.g. Ananya's Birthday",
                            style = MaterialTheme.typography.titleLarge,
                            color = AgamiOnSurfaceVariant
                        )
                    }
                    BasicTextField(
                        value = title,
                        onValueChange = { title = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleLarge.copy(color = AgamiOnSurface),
                        cursorBrush = SolidColor(AgamiPrimaryContainer),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("occasion_title_input")
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Date",
                            style = MaterialTheme.typography.labelSmall,
                            color = AgamiOnSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        GlassRowSurface(shape = RoundedCornerShape(12.dp)) {
                            BasicTextField(
                                value = dateLabel,
                                onValueChange = { dateLabel = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = AgamiOnSurface),
                                cursorBrush = SolidColor(AgamiPrimaryContainer),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Days away",
                            style = MaterialTheme.typography.labelSmall,
                            color = AgamiOnSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(3, 7, 14, 30).forEach { days ->
                                val active = daysAway == days
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable(role = Role.RadioButton) { daysAway = days },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (active) AgamiPrimaryContainer else AgamiSurfaceBright
                                    ) {
                                        Text(
                                            text = "${days}d",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) Color.White else AgamiOnSurface,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Category Pills
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelLarge,
                    color = AgamiOnSurface,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OccasionCategory.entries.forEach { cat ->
                        val active = category == cat
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(role = Role.RadioButton) { category = cat },
                            contentAlignment = Alignment.Center
                        ) {
                            GlassRowSurface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = CircleShape,
                                containerColor = if (active) AgamiPrimaryContainer else AgamiSurfaceBright.copy(alpha = 0.85f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = cat.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) Color.White else AgamiOnSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Reminder Note
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(14.dp)
            ) {
                Text(
                    text = "Reminder note",
                    style = MaterialTheme.typography.labelSmall,
                    color = AgamiOnSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                BasicTextField(
                    value = reminderNote,
                    onValueChange = { reminderNote = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = AgamiOnSurface),
                    cursorBrush = SolidColor(AgamiPrimaryContainer),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Prep checklist tags
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Prep checklist",
                    style = MaterialTheme.typography.labelLarge,
                    color = AgamiOnSurface,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    prepChoices.forEach { prep ->
                        val active = prep in selectedPrep
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(role = Role.Checkbox) {
                                    if (active) selectedPrep.remove(prep) else selectedPrep.add(prep)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (active) NoteMint else AgamiSurfaceBright.copy(alpha = 0.82f),
                                border = BorderStroke(
                                    1.dp,
                                    if (active) AgamiPrimaryContainer else AgamiSurfaceBright
                                )
                            ) {
                                Text(
                                    text = if (active) "✓ $prep" else "+ $prep",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AgamiOnSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            PrimaryCta3dButton(
                text = "Save occasion",
                enabled = title.isNotBlank(),
                testTag = "save_occasion_button",
                onClick = {
                    if (title.isNotBlank()) {
                        onSaveOccasion(
                            title.trim(),
                            category,
                            dateLabel.ifBlank { "Upcoming" },
                            daysAway,
                            reminderNote,
                            selectedPrep.toList()
                        )
                    }
                }
            )
        }
    }
}
