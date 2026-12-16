package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.TaskQuadrant
import com.example.ui.AgamiRoutes
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassRowSurface
import com.example.ui.components.PrimaryCta3dButton
import com.example.ui.components.TopCircleActionButton
import com.example.ui.theme.AgamiOnSurface
import com.example.ui.theme.AgamiOnSurfaceVariant
import com.example.ui.theme.AgamiPrimaryContainer
import com.example.ui.theme.AgamiSecondary
import com.example.ui.theme.AgamiSurfaceBright
import com.example.ui.theme.AgamiTertiary
import com.example.ui.theme.NoteLavender
import com.example.ui.theme.NoteMint
import com.example.ui.theme.NotePeach
import com.example.ui.theme.NoteSand
import com.example.ui.theme.NoteSky
import com.example.ui.theme.QuadrantNotUrgentImportant
import com.example.ui.theme.QuadrantNotUrgentUnimportant
import com.example.ui.theme.QuadrantUrgentImportant
import com.example.ui.theme.QuadrantUrgentUnimportant

@Composable
fun HomeQuickAddScreen(
    onNavigate: (String) -> Unit,
    onStart15mFocus: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Context Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Agami",
                style = MaterialTheme.typography.titleLarge,
                color = AgamiOnSurface
            )
            Text(
                text = "Quick Create",
                style = MaterialTheme.typography.labelMedium,
                color = AgamiOnSurfaceVariant
            )
        }

        // Thumb-Zone 1-Click Creation Hub
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                containerColor = AgamiSurfaceBright.copy(alpha = 0.78f),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Create something new",
                        style = MaterialTheme.typography.titleLarge,
                        color = AgamiOnSurface
                    )
                    GlassRowSurface(
                        shape = CircleShape,
                        containerColor = AgamiSurfaceBright.copy(alpha = 0.90f)
                    ) {
                        Text(
                            text = "1-tap",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = AgamiPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 2-Column 1-Click Action Grid
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickCreateTile(
                            title = "Task",
                            subtitle = "Matrix plan",
                            icon = Icons.Filled.TaskAlt,
                            iconTint = AgamiPrimaryContainer,
                            cardColor = NoteSky.copy(alpha = 0.88f),
                            iconBg = AgamiSurfaceBright,
                            testTag = "quick_add_task",
                            onClick = { onNavigate(AgamiRoutes.NEW_TASK) },
                            modifier = Modifier.weight(1f)
                        )
                        QuickCreateTile(
                            title = "Note",
                            subtitle = "List or idea",
                            icon = Icons.Filled.StickyNote2,
                            iconTint = AgamiPrimaryContainer,
                            cardColor = NoteLavender.copy(alpha = 0.88f),
                            iconBg = AgamiSurfaceBright,
                            testTag = "quick_add_note",
                            onClick = { onNavigate(AgamiRoutes.ADD_NOTE) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickCreateTile(
                            title = "Routine",
                            subtitle = "Habit or med",
                            icon = Icons.Filled.Spa,
                            iconTint = QuadrantNotUrgentImportant,
                            cardColor = NoteMint.copy(alpha = 0.88f),
                            iconBg = AgamiSurfaceBright,
                            testTag = "quick_add_routine",
                            onClick = { onNavigate(AgamiRoutes.ROUTINES) },
                            modifier = Modifier.weight(1f)
                        )
                        QuickCreateTile(
                            title = "Occasion",
                            subtitle = "Special day",
                            icon = Icons.Filled.Favorite,
                            iconTint = AgamiSecondary,
                            cardColor = NotePeach.copy(alpha = 0.88f),
                            iconBg = AgamiSurfaceBright,
                            testTag = "quick_add_occasion",
                            onClick = { onNavigate(AgamiRoutes.ADD_OCCASION) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickCreateTile(
                            title = "Grocery",
                            subtitle = "Log price",
                            icon = Icons.Filled.ShoppingBasket,
                            iconTint = AgamiTertiary,
                            cardColor = NoteSand.copy(alpha = 0.88f),
                            iconBg = AgamiSurfaceBright,
                            testTag = "quick_add_grocery",
                            onClick = { onNavigate(AgamiRoutes.GROCERIES) },
                            modifier = Modifier.weight(1f)
                        )
                        QuickCreateTile(
                            title = "Budget",
                            subtitle = "Plan month",
                            icon = Icons.Filled.CurrencyRupee,
                            iconTint = AgamiPrimaryContainer,
                            cardColor = AgamiSurfaceBright.copy(alpha = 0.86f),
                            iconBg = NoteLavender,
                            testTag = "quick_add_budget",
                            onClick = { onNavigate(AgamiRoutes.EDIT_BUDGET) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Quick Focus Row
                GlassRowSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .testTag("quick_add_focus_15m")
                        .clickable(role = Role.Button, onClick = onStart15mFocus),
                    shape = CircleShape,
                    containerColor = AgamiSurfaceBright.copy(alpha = 0.88f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = AgamiPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Start 15 min focus session",
                                style = MaterialTheme.typography.labelLarge,
                                color = AgamiOnSurface
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = AgamiOnSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Thumb-Anchored Close Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .shadow(10.dp, CircleShape, ambientColor = AgamiOnSurface.copy(alpha = 0.12f))
                        .clip(CircleShape)
                        .background(AgamiSurfaceBright.copy(alpha = 0.90f))
                        .testTag("quick_add_close_button")
                        .clickable(role = Role.Button, onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close quick add",
                        tint = AgamiOnSurface,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickCreateTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    cardColor: Color,
    iconBg: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassRowSurface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(22.dp))
            .testTag(testTag)
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        containerColor = cardColor
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier
                    .size(40.dp)
                    .shadow(4.dp, CircleShape, ambientColor = AgamiOnSurface.copy(alpha = 0.12f)),
                shape = CircleShape,
                color = iconBg
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = AgamiOnSurface,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = AgamiOnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun NewTaskScreen(
    onSaveTask: (
        title: String,
        quadrant: TaskQuadrant,
        dueDateLabel: String,
        remindMe: Boolean,
        repeatDaily: Boolean,
        noteText: String
    ) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    var title by remember { mutableStateOf("") }
    var selectedQuadrant by remember { mutableStateOf(TaskQuadrant.Q1) }
    var selectedDueDate by remember { mutableStateOf("Today") }
    var moreExpanded by remember { mutableStateOf(false) }
    var remindMe by remember { mutableStateOf(false) }
    var repeatDaily by remember { mutableStateOf(false) }
    var addNoteEnabled by remember { mutableStateOf(false) }
    var noteText by remember { mutableStateOf("") }

    val templates = remember {
        listOf(
            Triple("+ Pay bill", "Pay utility bill", TaskQuadrant.Q1),
            Triple("+ Groceries", "Grocery run", TaskQuadrant.Q2),
            Triple("+ Focus 25m", "Deep work 25m", TaskQuadrant.Q3),
            Triple("+ Call", "Quick call", TaskQuadrant.Q2)
        )
    }
    val dueOptions = listOf("Today", "Tomorrow", "Weekend", "No date")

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
                    text = "Eisenhower Matrix",
                    style = MaterialTheme.typography.labelMedium,
                    color = AgamiOnSurfaceVariant
                )
                Text(
                    text = "New task",
                    style = MaterialTheme.typography.headlineLarge,
                    color = AgamiOnSurface
                )
            }
            TopCircleActionButton(
                icon = Icons.Filled.Close,
                contentDescription = "Close new task",
                onClick = onClose,
                testTag = "new_task_close_button"
            )
        }

        // Thumb-Zone Form Content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // Title + 1-Tap Templates
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Title",
                    style = MaterialTheme.typography.labelLarge,
                    color = AgamiOnSurface,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    containerColor = AgamiSurfaceBright.copy(alpha = 0.78f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (title.isEmpty()) {
                            Text(
                                text = "What needs your focus?",
                                style = MaterialTheme.typography.bodyLarge,
                                color = AgamiOnSurfaceVariant
                            )
                        }
                        BasicTextField(
                            value = title,
                            onValueChange = { title = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = AgamiOnSurface),
                            cursorBrush = SolidColor(AgamiPrimaryContainer),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_task_title_input")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    templates.forEach { (chipLabel, templateTitle, templateQ) ->
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(role = Role.Button) {
                                    title = templateTitle
                                    selectedQuadrant = templateQ
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            GlassRowSurface(
                                shape = CircleShape,
                                containerColor = AgamiSurfaceBright.copy(alpha = 0.82f)
                            ) {
                                Text(
                                    text = chipLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AgamiOnSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2x2 Quadrant Radio Grid
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Quadrant",
                    style = MaterialTheme.typography.labelLarge,
                    color = AgamiOnSurface,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuadrantSelectTile(
                            quadrant = TaskQuadrant.Q1,
                            selected = selectedQuadrant == TaskQuadrant.Q1,
                            bg = NotePeach.copy(alpha = 0.90f),
                            accent = QuadrantUrgentImportant,
                            onClick = { selectedQuadrant = TaskQuadrant.Q1 },
                            modifier = Modifier.weight(1f)
                        )
                        QuadrantSelectTile(
                            quadrant = TaskQuadrant.Q2,
                            selected = selectedQuadrant == TaskQuadrant.Q2,
                            bg = NoteSand.copy(alpha = 0.88f),
                            accent = QuadrantUrgentUnimportant,
                            onClick = { selectedQuadrant = TaskQuadrant.Q2 },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuadrantSelectTile(
                            quadrant = TaskQuadrant.Q3,
                            selected = selectedQuadrant == TaskQuadrant.Q3,
                            bg = NoteMint.copy(alpha = 0.88f),
                            accent = QuadrantNotUrgentImportant,
                            onClick = { selectedQuadrant = TaskQuadrant.Q3 },
                            modifier = Modifier.weight(1f)
                        )
                        QuadrantSelectTile(
                            quadrant = TaskQuadrant.Q4,
                            selected = selectedQuadrant == TaskQuadrant.Q4,
                            bg = NoteSky.copy(alpha = 0.88f),
                            accent = QuadrantNotUrgentUnimportant,
                            onClick = { selectedQuadrant = TaskQuadrant.Q4 },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 1-Click Due Date Pills
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Due date",
                    style = MaterialTheme.typography.labelLarge,
                    color = AgamiOnSurface,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    dueOptions.forEach { due ->
                        val active = selectedDueDate == due
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(role = Role.RadioButton) { selectedDueDate = due },
                            contentAlignment = Alignment.Center
                        ) {
                            GlassRowSurface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = CircleShape,
                                containerColor = if (active) AgamiPrimaryContainer else AgamiSurfaceBright.copy(alpha = 0.80f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = due,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = if (active) Color.White else AgamiOnSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // More options expandable card
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(role = Role.Button) { moreExpanded = !moreExpanded },
                    shape = RoundedCornerShape(20.dp),
                    containerColor = AgamiSurfaceBright.copy(alpha = 0.62f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "More options",
                            style = MaterialTheme.typography.labelLarge,
                            color = AgamiOnSurface
                        )
                        Icon(
                            imageVector = if (moreExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (moreExpanded) "Collapse options" else "Expand options",
                            tint = AgamiOnSurfaceVariant
                        )
                    }
                }

                AnimatedVisibility(visible = moreExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TaskOptionChip(
                                label = "Remind me",
                                icon = Icons.Filled.Alarm,
                                active = remindMe,
                                onClick = { remindMe = !remindMe }
                            )
                            TaskOptionChip(
                                label = "Repeat daily",
                                icon = Icons.Filled.Repeat,
                                active = repeatDaily,
                                onClick = { repeatDaily = !repeatDaily }
                            )
                            TaskOptionChip(
                                label = "Add note",
                                icon = Icons.Filled.Notes,
                                active = addNoteEnabled,
                                onClick = { addNoteEnabled = !addNoteEnabled }
                            )
                        }

                        if (addNoteEnabled) {
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (noteText.isEmpty()) {
                                        Text(
                                            text = "Optional task note...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = AgamiOnSurfaceVariant
                                        )
                                    }
                                    BasicTextField(
                                        value = noteText,
                                        onValueChange = { noteText = it },
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = AgamiOnSurface),
                                        cursorBrush = SolidColor(AgamiPrimaryContainer),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            PrimaryCta3dButton(
                text = "Save task",
                enabled = title.isNotBlank(),
                testTag = "save_task_button",
                onClick = {
                    if (title.isNotBlank()) {
                        onSaveTask(
                            title.trim(),
                            selectedQuadrant,
                            selectedDueDate,
                            remindMe,
                            repeatDaily,
                            if (addNoteEnabled) noteText.trim() else ""
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun QuadrantSelectTile(
    quadrant: TaskQuadrant,
    selected: Boolean,
    bg: Color,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .testTag("quadrant_option_${quadrant.code}")
            .clickable(role = Role.RadioButton, onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        containerColor = bg,
        borderColor = if (selected) AgamiPrimaryContainer else AgamiSurfaceBright,
        borderWidth = if (selected) 2.dp else 1.dp,
        elevation = if (selected) 8.dp else 4.dp,
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                text = quadrant.label,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = accent
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = quadrant.subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = AgamiOnSurfaceVariant
        )
    }
}

@Composable
private fun TaskOptionChip(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(role = Role.Checkbox, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = if (active) AgamiPrimaryContainer else AgamiSurfaceBright.copy(alpha = 0.84f),
            border = BorderStroke(1.dp, if (active) AgamiPrimaryContainer else AgamiSurfaceBright)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (active) Color.White else AgamiPrimaryContainer,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (active) Color.White else AgamiOnSurface
                )
            }
        }
    }
}
