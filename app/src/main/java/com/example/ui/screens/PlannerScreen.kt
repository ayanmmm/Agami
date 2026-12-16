package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.TaskItem
import com.example.data.TaskQuadrant
import com.example.data.TaskStatus
import com.example.ui.AgamiRoutes
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassRowSurface
import com.example.ui.components.TopCircleActionButton
import com.example.ui.theme.AgamiErrorContainer
import com.example.ui.theme.AgamiOnErrorContainer
import com.example.ui.theme.AgamiOnSurface
import com.example.ui.theme.AgamiOnSurfaceVariant
import com.example.ui.theme.AgamiOutline
import com.example.ui.theme.AgamiPrimary
import com.example.ui.theme.AgamiPrimaryContainer
import com.example.ui.theme.AgamiSecondary
import com.example.ui.theme.AgamiSurfaceBright
import com.example.ui.theme.DmMonoFontFamily
import com.example.ui.theme.NoteSky
import com.example.ui.theme.QuadrantNotUrgentImportant
import com.example.ui.theme.QuadrantNotUrgentUnimportant
import com.example.ui.theme.QuadrantUrgentImportant
import com.example.ui.theme.QuadrantUrgentUnimportant

private enum class PlannerViewMode(val label: String) {
    MATRIX("Matrix"),
    KANBAN("Kanban"),
    TIMELINE("Timeline")
}

@Composable
fun PlannerScreen(
    tasks: List<TaskItem>,
    onNavigate: (String) -> Unit,
    onToggleTask: (TaskItem) -> Unit,
    onCycleKanbanStatus: (TaskItem) -> Unit,
    onQuickAddDoFirst: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var viewMode by remember { mutableStateOf(PlannerViewMode.MATRIX) }
    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var hideDone by remember { mutableStateOf(false) }
    var quickAddText by remember { mutableStateOf("") }

    val activeCount = tasks.count { !it.completed }
    val todayCount = tasks.count { it.dueDateLabel.equals("Today", ignoreCase = true) }

    val visibleTasks = remember(tasks, searchQuery, hideDone) {
        val q = searchQuery.trim().lowercase()
        tasks.filter { task ->
            val matchesDone = !hideDone || !task.completed
            val matchesSearch = q.isEmpty() ||
                task.title.lowercase().contains(q) ||
                task.dueDateLabel.lowercase().contains(q) ||
                task.timeLabel.lowercase().contains(q)
            matchesDone && matchesSearch
        }
    }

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
                        text = "Planner",
                        style = MaterialTheme.typography.headlineLarge,
                        color = AgamiOnSurface
                    )
                    Text(
                        text = "$activeCount active · $todayCount due today",
                        style = MaterialTheme.typography.labelMedium,
                        color = AgamiOnSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    TopCircleActionButton(
                        icon = Icons.Filled.Search,
                        contentDescription = "Search tasks",
                        onClick = {
                            searchExpanded = !searchExpanded
                            if (!searchExpanded) searchQuery = ""
                        },
                        testTag = "planner_search_toggle"
                    )
                    TopCircleActionButton(
                        icon = Icons.Filled.CalendarToday,
                        contentDescription = "Calendar view",
                        onClick = { onNavigate(AgamiRoutes.CALENDAR) },
                        testTag = "planner_calendar_button"
                    )
                    TopCircleActionButton(
                        icon = Icons.Filled.MoreVert,
                        contentDescription = "More options",
                        onClick = { onNavigate(AgamiRoutes.MORE) },
                        testTag = "planner_more_button"
                    )
                }
            }
        }

        // Collapsible Search Bar
        item {
            AnimatedVisibility(visible = searchExpanded) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = AgamiOnSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Filter tasks...",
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
                                    .testTag("planner_search_input")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { searchQuery = "" },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear search",
                                    tint = AgamiOnSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Unified Segmented View Pill
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
                contentPadding = PaddingValues(4.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    PlannerViewMode.entries.forEach { mode ->
                        val selected = viewMode == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .testTag("planner_tab_${mode.name.lowercase()}")
                                .clickable(role = Role.Tab) { viewMode = mode },
                            shape = CircleShape,
                            color = if (selected) AgamiSurfaceBright else Color.Transparent,
                            shadowElevation = if (selected) 3.dp else 0.dp
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (selected) AgamiPrimaryContainer else AgamiOnSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Add + Hide Done Smart Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCard(
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                    contentPadding = PaddingValues(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = AgamiPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (quickAddText.isEmpty()) {
                                Text(
                                    text = "Quick add to Do First...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AgamiOnSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = quickAddText,
                                onValueChange = { quickAddText = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = AgamiOnSurface),
                                cursorBrush = SolidColor(AgamiPrimaryContainer),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (quickAddText.isNotBlank()) {
                                            onQuickAddDoFirst(quickAddText)
                                            quickAddText = ""
                                        }
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("planner_quick_add_input")
                            )
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .testTag("planner_quick_add_button")
                                .clickable(role = Role.Button) {
                                    if (quickAddText.isNotBlank()) {
                                        onQuickAddDoFirst(quickAddText)
                                        quickAddText = ""
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = AgamiPrimaryContainer
                            ) {
                                Text(
                                    text = "Add",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                GlassRowSurface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .testTag("planner_hide_done_button")
                        .clickable(role = Role.Switch) { hideDone = !hideDone },
                    shape = CircleShape,
                    containerColor = if (hideDone) AgamiPrimaryContainer else AgamiSurfaceBright.copy(alpha = 0.85f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VisibilityOff,
                            contentDescription = "Hide done",
                            tint = if (hideDone) Color.White else AgamiOnSurface,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Hide done",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (hideDone) Color.White else AgamiOnSurface
                        )
                    }
                }
            }
        }

        // Active View Content
        when (viewMode) {
            PlannerViewMode.MATRIX -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            QuadrantCard(
                                quadrant = TaskQuadrant.Q1,
                                accent = QuadrantUrgentImportant,
                                tasks = visibleTasks.filter { it.quadrant == "Q1" },
                                onToggleTask = onToggleTask,
                                modifier = Modifier.weight(1f)
                            )
                            QuadrantCard(
                                quadrant = TaskQuadrant.Q2,
                                accent = QuadrantUrgentUnimportant,
                                tasks = visibleTasks.filter { it.quadrant == "Q2" },
                                onToggleTask = onToggleTask,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            QuadrantCard(
                                quadrant = TaskQuadrant.Q3,
                                accent = QuadrantNotUrgentImportant,
                                tasks = visibleTasks.filter { it.quadrant == "Q3" },
                                onToggleTask = onToggleTask,
                                modifier = Modifier.weight(1f)
                            )
                            QuadrantCard(
                                quadrant = TaskQuadrant.Q4,
                                accent = QuadrantNotUrgentUnimportant,
                                tasks = visibleTasks.filter { it.quadrant == "Q4" },
                                onToggleTask = onToggleTask,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            PlannerViewMode.KANBAN -> {
                item {
                    val todoTasks = visibleTasks.filter { TaskStatus.fromCode(it.status) == TaskStatus.TODO && !it.completed }
                    val inProgressTasks = visibleTasks.filter { TaskStatus.fromCode(it.status) == TaskStatus.IN_PROGRESS && !it.completed }
                    val doneTasks = visibleTasks.filter { it.completed || TaskStatus.fromCode(it.status) == TaskStatus.DONE }

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        KanbanSectionCard(
                            title = "To Do",
                            dotColor = AgamiSecondary,
                            titleColor = AgamiOnSurface,
                            tasks = todoTasks,
                            onTaskClick = onCycleKanbanStatus
                        )
                        KanbanSectionCard(
                            title = "In Progress",
                            dotColor = AgamiPrimaryContainer,
                            titleColor = AgamiPrimary,
                            tasks = inProgressTasks,
                            onTaskClick = onCycleKanbanStatus
                        )
                        KanbanSectionCard(
                            title = "Done",
                            dotColor = QuadrantNotUrgentImportant,
                            titleColor = QuadrantNotUrgentImportant,
                            tasks = doneTasks,
                            onTaskClick = onCycleKanbanStatus,
                            isDoneColumn = true
                        )
                    }
                }
            }

            PlannerViewMode.TIMELINE -> {
                item {
                    val todayTimeline = visibleTasks.filter { it.dueDateLabel.equals("Today", ignoreCase = true) }
                        .sortedBy { it.timeLabel.ifBlank { "23:59" } }
                    val laterTasks = visibleTasks.filter { !it.dueDateLabel.equals("Today", ignoreCase = true) }

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Today",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = AgamiOnSurface
                                )
                                Surface(shape = CircleShape, color = NoteSky) {
                                    Text(
                                        text = "${todayTimeline.size} events",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = AgamiPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                todayTimeline.forEach { task ->
                                    val dotColor = when (TaskQuadrant.fromCode(task.quadrant)) {
                                        TaskQuadrant.Q1 -> QuadrantUrgentImportant
                                        TaskQuadrant.Q3 -> QuadrantNotUrgentImportant
                                        else -> AgamiPrimaryContainer
                                    }
                                    GlassRowSurface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .alpha(if (task.completed) 0.6f else 1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable(role = Role.Checkbox) { onToggleTask(task) },
                                        shape = RoundedCornerShape(14.dp),
                                        containerColor = AgamiSurfaceBright.copy(alpha = 0.85f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(9.dp)
                                                    .clip(CircleShape)
                                                    .background(dotColor)
                                            )
                                            Text(
                                                text = task.timeLabel.ifBlank { "Today" },
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontFamily = DmMonoFontFamily,
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                color = dotColor
                                            )
                                            Text(
                                                text = task.title,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                                                ),
                                                color = AgamiOnSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Later this week",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = AgamiOnSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                laterTasks.forEach { task ->
                                    GlassRowSurface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .alpha(if (task.completed) 0.6f else 1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable(role = Role.Checkbox) { onToggleTask(task) },
                                        shape = RoundedCornerShape(14.dp),
                                        containerColor = AgamiSurfaceBright.copy(alpha = 0.85f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(
                                                text = task.dueDateLabel.ifBlank { "Anytime" },
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontFamily = DmMonoFontFamily,
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                color = AgamiOnSurfaceVariant
                                            )
                                            Text(
                                                text = task.title,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                                                ),
                                                color = AgamiOnSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuadrantCard(
    quadrant: TaskQuadrant,
    accent: Color,
    tasks: List<TaskItem>,
    onToggleTask: (TaskItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val openCount = tasks.count { !it.completed }
    GlassCard(
        modifier = modifier.heightIn(min = 215.dp),
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Text(
                    text = quadrant.label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            GlassRowSurface(shape = CircleShape, containerColor = AgamiSurfaceBright.copy(alpha = 0.88f)) {
                Text(
                    text = openCount.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = AgamiOnSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            tasks.forEach { task ->
                GlassRowSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .alpha(if (task.completed) 0.6f else 1f)
                        .clip(RoundedCornerShape(14.dp))
                        .testTag("matrix_task_${task.id}")
                        .clickable(role = Role.Checkbox) { onToggleTask(task) },
                    shape = RoundedCornerShape(14.dp),
                    containerColor = AgamiSurfaceBright.copy(alpha = 0.82f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (task.completed) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                            contentDescription = if (task.completed) "Done" else "Not done",
                            tint = if (task.completed) QuadrantNotUrgentImportant else accent,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(15.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = AgamiOnSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val meta = listOfNotNull(
                                task.dueDateLabel.takeIf { it.isNotBlank() },
                                task.timeLabel.takeIf { it.isNotBlank() }
                            ).joinToString(", ")
                            if (meta.isNotBlank()) {
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AgamiOnSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KanbanSectionCard(
    title: String,
    dotColor: Color,
    titleColor: Color,
    tasks: List<TaskItem>,
    onTaskClick: (TaskItem) -> Unit,
    isDoneColumn: Boolean = false
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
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
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = titleColor
                )
            }
            GlassRowSurface(shape = CircleShape, containerColor = AgamiSurfaceBright.copy(alpha = 0.85f)) {
                Text(
                    text = tasks.size.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = AgamiOnSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (tasks.isEmpty()) {
                Text(
                    text = "Tap tasks to advance status",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AgamiOnSurfaceVariant
                )
            } else {
                tasks.forEach { task ->
                    GlassRowSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .alpha(if (isDoneColumn) 0.78f else 1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(role = Role.Button) { onTaskClick(task) },
                        shape = RoundedCornerShape(14.dp),
                        containerColor = AgamiSurfaceBright.copy(alpha = 0.84f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    textDecoration = if (task.completed || isDoneColumn) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = AgamiOnSurface,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            if (isDoneColumn) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Done",
                                    tint = QuadrantNotUrgentImportant,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else if (task.quadrant == "Q1" && task.status == TaskStatus.TODO.code) {
                                Surface(shape = CircleShape, color = AgamiErrorContainer) {
                                    Text(
                                        text = "Urgent",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AgamiOnErrorContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            } else if (task.timeLabel.isNotBlank()) {
                                Surface(shape = CircleShape, color = NoteSky) {
                                    Text(
                                        text = task.timeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AgamiPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            } else {
                                Text(
                                    text = task.dueDateLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AgamiOnSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
