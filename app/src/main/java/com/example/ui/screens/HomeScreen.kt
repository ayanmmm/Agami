package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.RoutineItem
import com.example.data.RoutineKind
import com.example.data.TaskItem
import com.example.data.TaskQuadrant
import com.example.data.formatCompactInr
import com.example.ui.AgamiRoutes
import com.example.ui.AgamiWorkspaceData
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassRowSurface
import com.example.ui.components.Icon3dOrb
import com.example.ui.components.TopCircleActionButton
import com.example.ui.theme.AgamiOnSurface
import com.example.ui.theme.AgamiOnSurfaceVariant
import com.example.ui.theme.AgamiOutline
import com.example.ui.theme.AgamiPrimary
import com.example.ui.theme.AgamiPrimaryContainer
import com.example.ui.theme.AgamiSecondary
import com.example.ui.theme.AgamiSurfaceBright
import com.example.ui.theme.BrandOrbDark
import com.example.ui.theme.BrandOrbLight
import com.example.ui.theme.IconLavenderBottom
import com.example.ui.theme.IconLavenderTop
import com.example.ui.theme.IconMintBottom
import com.example.ui.theme.IconMintTop
import com.example.ui.theme.IconPeachBottom
import com.example.ui.theme.IconPeachTop
import com.example.ui.theme.IconSkyBottom
import com.example.ui.theme.IconSkyTop
import com.example.ui.theme.NoteLavender
import com.example.ui.theme.NoteMint
import com.example.ui.theme.NotePeach
import com.example.ui.theme.NoteSky
import com.example.ui.theme.QuadrantNotUrgentImportant
import com.example.ui.theme.QuadrantNotUrgentUnimportant
import com.example.ui.theme.QuadrantUrgentImportant
import com.example.ui.theme.QuadrantUrgentUnimportant
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    data: AgamiWorkspaceData,
    onNavigate: (String) -> Unit,
    onToggleTask: (TaskItem) -> Unit,
    onCompleteAllToday: () -> Unit,
    onQuickAddTodayTask: (String) -> Unit,
    onLaunchFocusForTask: (Int) -> Unit,
    onToggleRoutine: (RoutineItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var quickTaskTitle by remember { mutableStateOf("") }

    val todayTasks = remember(data.tasks) {
        data.tasks.filter { it.dueDateLabel.equals("Today", ignoreCase = true) || it.quadrant == "Q1" }
    }
    val openTodayTasks = todayTasks.count { !it.completed }
    val urgentLeft = data.tasks.count { !it.completed && it.quadrant == "Q1" }
    val doneTodayTasks = todayTasks.count { it.completed }
    val doneRoutines = data.routines.count { it.doneToday }
    val openRoutines = data.routines.size - doneRoutines
    val totalDailyItems = (todayTasks.size + data.routines.size).coerceAtLeast(1)
    val totalDailyDone = doneTodayTasks + doneRoutines

    val decBudget = data.budgets.firstOrNull { it.id == "2026-12" } ?: data.budgets.lastOrNull()
    val budgetLeft = ((decBudget?.takeHome ?: 65000) - (decBudget?.spent ?: 0) - (decBudget?.saved ?: 0))
        .coerceAtLeast(0)
    val budgetUsedPct = if ((decBudget?.takeHome ?: 0) > 0) {
        (((decBudget?.spent ?: 0).toFloat() / decBudget!!.takeHome) * 100).toInt().coerceIn(0, 100)
    } else 0
    val nextOccasion = data.occasions.firstOrNull()

    val dateFormatted = remember {
        SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
    }
    val greetingPrefix = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top App Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .shadow(6.dp, CircleShape, ambientColor = BrandOrbDark.copy(alpha = 0.40f))
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(BrandOrbLight, BrandOrbDark))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = stringResource(R.string.app_name),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        color = AgamiOnSurface
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    TopCircleActionButton(
                        icon = Icons.Filled.CalendarToday,
                        contentDescription = "Calendar",
                        onClick = { onNavigate(AgamiRoutes.CALENDAR) },
                        testTag = "home_calendar_button"
                    )
                    TopCircleActionButton(
                        icon = Icons.Filled.Settings,
                        contentDescription = "Settings",
                        onClick = { onNavigate(AgamiRoutes.SETTINGS) },
                        testTag = "home_settings_button"
                    )
                }
            }
        }

        // Hero Greeting + Daily Pulse Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = dateFormatted,
                            style = MaterialTheme.typography.labelMedium,
                            color = AgamiOnSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$greetingPrefix, ${data.profile.displayName}",
                            style = MaterialTheme.typography.headlineLarge,
                            color = AgamiOnSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$openTodayTasks priority tasks & $openRoutines routines left today",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AgamiOnSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // 3D Sculpted Completion Ring
                    val fraction = (totalDailyDone.toFloat() / totalDailyItems.toFloat()).coerceIn(0f, 1f)
                    Surface(
                        modifier = Modifier
                            .size(66.dp)
                            .shadow(6.dp, CircleShape, ambientColor = AgamiOnSurface.copy(alpha = 0.10f)),
                        shape = CircleShape,
                        color = AgamiSurfaceBright.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, AgamiSurfaceBright)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.size(54.dp)) {
                                val stroke = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                                drawArc(
                                    color = AgamiOnSurface.copy(alpha = 0.08f),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = stroke
                                )
                                drawArc(
                                    brush = Brush.linearGradient(
                                        listOf(Color(0xFF3B82B6), AgamiPrimary)
                                    ),
                                    startAngle = -90f,
                                    sweepAngle = 360f * fraction,
                                    useCenter = false,
                                    style = stroke
                                )
                            }
                            Text(
                                text = "$totalDailyDone/$totalDailyItems",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = AgamiOnSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 3D Tactile Metric Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HomeMetricChip(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.Schedule,
                        iconTint = AgamiPrimaryContainer,
                        orbTop = IconSkyTop,
                        orbBottom = IconSkyBottom,
                        label = "Focus",
                        value = "${data.profile.focusMinutesToday}m",
                        onClick = { onNavigate(AgamiRoutes.FOCUS) },
                        testTag = "home_metric_focus"
                    )
                    HomeMetricChip(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.Bolt,
                        iconTint = AgamiSecondary,
                        orbTop = IconPeachTop,
                        orbBottom = IconPeachBottom,
                        label = "Urgent",
                        value = "$urgentLeft left",
                        onClick = { onNavigate(AgamiRoutes.PLANNER) },
                        testTag = "home_metric_urgent"
                    )
                    HomeMetricChip(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.CurrencyRupee,
                        iconTint = QuadrantNotUrgentImportant,
                        orbTop = IconMintTop,
                        orbBottom = IconMintBottom,
                        label = "Left",
                        value = formatCompactInr(budgetLeft),
                        onClick = { onNavigate(AgamiRoutes.BUDGET) },
                        testTag = "home_metric_budget"
                    )
                }
            }
        }

        // Today's Tasks Section
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Today's tasks",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = AgamiOnSurface
                        )
                        GlassRowSurface(
                            shape = CircleShape,
                            containerColor = AgamiSurfaceBright.copy(alpha = 0.92f)
                        ) {
                            Text(
                                text = "$openTodayTasks open",
                                style = MaterialTheme.typography.labelSmall,
                                color = AgamiOnSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .testTag("home_done_all_button")
                                .clickable(role = Role.Button, onClick = onCompleteAllToday),
                            contentAlignment = Alignment.Center
                        ) {
                            GlassRowSurface(
                                shape = CircleShape,
                                containerColor = AgamiSurfaceBright.copy(alpha = 0.88f)
                            ) {
                                Text(
                                    text = "Done all",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = AgamiPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(role = Role.Button) { onNavigate(AgamiRoutes.PLANNER) }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Matrix",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = AgamiPrimaryContainer
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (todayTasks.isEmpty()) {
                        Text(
                            text = "All clear for today. Add a priority below.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AgamiOnSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        todayTasks.forEachIndexed { index, task ->
                            HomeTaskRow(
                                task = task,
                                showFocusChip = index == 0 && !task.completed,
                                onToggle = { onToggleTask(task) },
                                onFocusClick = {
                                    val fullIndex = data.tasks.indexOfFirst { it.id == task.id }.coerceAtLeast(0)
                                    onLaunchFocusForTask(fullIndex)
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Inline 1-Tap Quick Add Task
                GlassRowSurface(
                    shape = CircleShape,
                    containerColor = AgamiSurfaceBright.copy(alpha = 0.86f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddTask,
                            contentDescription = null,
                            tint = AgamiPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (quickTaskTitle.isEmpty()) {
                                Text(
                                    text = "Quick add task for today...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AgamiOnSurfaceVariant
                                )
                            }
                            BasicTextField(
                                value = quickTaskTitle,
                                onValueChange = { quickTaskTitle = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = AgamiOnSurface),
                                cursorBrush = SolidColor(AgamiPrimaryContainer),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (quickTaskTitle.isNotBlank()) {
                                            onQuickAddTodayTask(quickTaskTitle)
                                            quickTaskTitle = ""
                                        }
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home_quick_task_input")
                            )
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .testTag("home_quick_task_add_button")
                                .clickable(role = Role.Button) {
                                    if (quickTaskTitle.isNotBlank()) {
                                        onQuickAddTodayTask(quickTaskTitle)
                                        quickTaskTitle = ""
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
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Routines Section
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Routines",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = AgamiOnSurface
                        )
                        GlassRowSurface(
                            shape = CircleShape,
                            containerColor = NoteMint
                        ) {
                            Text(
                                text = "${data.profile.streakDays}d streak",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = QuadrantNotUrgentImportant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(role = Role.Button) { onNavigate(AgamiRoutes.ROUTINES) }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "All",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = AgamiPrimaryContainer
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val displayedRoutines = data.routines.take(2)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    displayedRoutines.forEach { routine ->
                        RoutineTile(
                            routine = routine,
                            onClick = { onToggleRoutine(routine) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (displayedRoutines.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Bento Row: Upcoming Occasion + Dec Budget
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .testTag("home_occasion_bento")
                        .clickable(role = Role.Button) { onNavigate(AgamiRoutes.OCCASIONS) },
                    containerColor = NotePeach.copy(alpha = 0.80f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon3dOrb(
                            icon = Icons.Filled.Celebration,
                            tint = AgamiSecondary,
                            topColor = Color.White,
                            bottomColor = IconPeachBottom,
                            contentDescription = "Upcoming occasion",
                            size = 36.dp,
                            iconSize = 18.dp
                        )
                        GlassRowSurface(shape = CircleShape, containerColor = AgamiSurfaceBright.copy(alpha = 0.92f)) {
                            Text(
                                text = "In ${nextOccasion?.daysAway ?: 3}d",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = AgamiSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Upcoming",
                        style = MaterialTheme.typography.labelSmall,
                        color = AgamiOnSurfaceVariant
                    )
                    Text(
                        text = nextOccasion?.title ?: "Mom's Birthday",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AgamiOnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                GlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .testTag("home_budget_bento")
                        .clickable(role = Role.Button) { onNavigate(AgamiRoutes.BUDGET) },
                    containerColor = NoteLavender.copy(alpha = 0.80f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon3dOrb(
                            icon = Icons.Filled.AccountBalanceWallet,
                            tint = AgamiPrimaryContainer,
                            topColor = Color.White,
                            bottomColor = IconLavenderBottom,
                            contentDescription = "Monthly budget",
                            size = 36.dp,
                            iconSize = 18.dp
                        )
                        GlassRowSurface(shape = CircleShape, containerColor = AgamiSurfaceBright.copy(alpha = 0.92f)) {
                            Text(
                                text = "$budgetUsedPct% used",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = AgamiPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Dec Budget",
                        style = MaterialTheme.typography.labelSmall,
                        color = AgamiOnSurfaceVariant
                    )
                    Text(
                        text = "${formatCompactInr(decBudget?.spent ?: 28500)} / ${formatCompactInr(decBudget?.takeHome ?: 65000)}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AgamiOnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeMetricChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    orbTop: Color,
    orbBottom: Color,
    label: String,
    value: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    GlassRowSurface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .testTag(testTag)
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        containerColor = AgamiSurfaceBright.copy(alpha = 0.84f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon3dOrb(
                icon = icon,
                tint = iconTint,
                topColor = orbTop,
                bottomColor = orbBottom,
                contentDescription = label,
                size = 28.dp,
                iconSize = 15.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = AgamiOnSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = AgamiOnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HomeTaskRow(
    task: TaskItem,
    showFocusChip: Boolean,
    onToggle: () -> Unit,
    onFocusClick: () -> Unit
) {
    val quadrant = TaskQuadrant.fromCode(task.quadrant)
    val accent = when (quadrant) {
        TaskQuadrant.Q1 -> QuadrantUrgentImportant
        TaskQuadrant.Q2 -> QuadrantUrgentUnimportant
        TaskQuadrant.Q3 -> QuadrantNotUrgentImportant
        TaskQuadrant.Q4 -> QuadrantNotUrgentUnimportant
    }
    val subLabel = buildString {
        if (task.timeLabel.isNotBlank()) {
            append(task.timeLabel)
            append(" · ")
        } else if (task.dueDateLabel.isNotBlank()) {
            append(task.dueDateLabel)
            append(" · ")
        }
        append(if (quadrant == TaskQuadrant.Q2) "Errands" else quadrant.subtitle)
    }

    GlassRowSurface(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (task.completed) 0.62f else 1f),
        shape = RoundedCornerShape(16.dp),
        containerColor = AgamiSurfaceBright.copy(alpha = 0.88f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clickable(role = Role.Checkbox, onClick = onToggle)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (task.completed) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                contentDescription = if (task.completed) "Completed" else "Incomplete",
                tint = if (task.completed) QuadrantNotUrgentImportant else accent,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = AgamiOnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = AgamiOnSurfaceVariant,
                    maxLines = 1
                )
            }
            if (showFocusChip) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .testTag("home_task_focus_25m")
                        .clickable(role = Role.Button, onClick = onFocusClick),
                    contentAlignment = Alignment.Center
                ) {
                    GlassRowSurface(shape = CircleShape, containerColor = NoteSky) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Start 25m focus",
                                tint = AgamiPrimaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "25m",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = AgamiPrimaryContainer
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
            }
        }
    }
}

@Composable
private fun RoutineTile(
    routine: RoutineItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (routine.doneToday) NoteMint.copy(alpha = 0.88f) else AgamiSurfaceBright.copy(alpha = 0.88f)
    val kindLabel = RoutineKind.fromCode(routine.kind).label

    GlassRowSurface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .testTag("routine_tile_${routine.id}")
            .clickable(role = Role.Checkbox, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        containerColor = bg
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = routine.title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (routine.doneToday) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = AgamiOnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${routine.timeLabel} · $kindLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (routine.doneToday) AgamiOnSurface else AgamiOnSurfaceVariant,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = if (routine.doneToday) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                contentDescription = if (routine.doneToday) "Routine completed" else "Mark routine done",
                tint = if (routine.doneToday) QuadrantNotUrgentImportant else AgamiOutline,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
