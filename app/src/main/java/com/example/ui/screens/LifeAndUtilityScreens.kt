package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.OccasionCategory
import com.example.data.OccasionItem
import com.example.data.RoutineItem
import com.example.data.RoutineKind
import com.example.data.TaskItem
import com.example.data.TaskQuadrant
import com.example.ui.AgamiRoutes
import com.example.ui.AgamiWorkspaceData
import com.example.ui.components.BackCircleButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassRowSurface
import com.example.ui.components.Icon3dOrb
import com.example.ui.components.PrimaryCta3dButton
import com.example.ui.components.TopCircleActionButton
import com.example.ui.theme.AgamiOnSurface
import com.example.ui.theme.AgamiOnSurfaceVariant
import com.example.ui.theme.AgamiOutline
import com.example.ui.theme.AgamiPrimaryContainer
import com.example.ui.theme.AgamiSecondary
import com.example.ui.theme.AgamiSurfaceBright
import com.example.ui.theme.IconLavenderBottom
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
import com.example.ui.theme.QuadrantUrgentImportant
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OccasionsScreen(
    occasions: List<OccasionItem>,
    onTogglePrep: (OccasionItem, Int) -> Unit,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<OccasionCategory?>(null) }

    val filtered = remember(occasions, searchQuery, selectedCategory) {
        occasions.filter { item ->
            val matchesCat = selectedCategory == null || OccasionCategory.fromCode(item.category) == selectedCategory
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                item.title.contains(q, ignoreCase = true) ||
                item.reminderNote.contains(q, ignoreCase = true) ||
                item.dateLabel.contains(q, ignoreCase = true)
            matchesCat && matchesQuery
        }
    }
    val featured = filtered.firstOrNull()
    val upcomingRest = if (filtered.size > 1) filtered.drop(1) else emptyList()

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
                        text = "Daily Life",
                        style = MaterialTheme.typography.labelMedium,
                        color = AgamiOnSurfaceVariant
                    )
                    Text(
                        text = "Occasions",
                        style = MaterialTheme.typography.headlineLarge,
                        color = AgamiOnSurface
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    TopCircleActionButton(
                        icon = Icons.Filled.Search,
                        contentDescription = "Search occasions",
                        onClick = { searchVisible = !searchVisible },
                        testTag = "occasions_search_button"
                    )
                    TopCircleActionButton(
                        icon = Icons.Filled.CalendarToday,
                        contentDescription = "Calendar view",
                        onClick = { onNavigate(AgamiRoutes.CALENDAR) },
                        testTag = "occasions_calendar_button"
                    )
                    TopCircleActionButton(
                        icon = Icons.Filled.Add,
                        contentDescription = "Add occasion",
                        iconTint = AgamiPrimaryContainer,
                        onClick = { onNavigate(AgamiRoutes.ADD_OCCASION) },
                        testTag = "occasions_add_button"
                    )
                }
            }
        }

        // Collapsible Search Bar
        item {
            AnimatedVisibility(visible = searchVisible) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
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
                                    text = "Search occasions...",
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
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        // Category Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OccasionFilterChip(
                    label = "All (${occasions.size})",
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null }
                )
                OccasionCategory.entries.forEach { cat ->
                    OccasionFilterChip(
                        label = cat.label,
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat }
                    )
                }
            }
        }

        // Featured Next Up Card
        if (featured != null) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = NotePeach.copy(alpha = 0.85f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassRowSurface(
                            shape = CircleShape,
                            containerColor = AgamiSurfaceBright.copy(alpha = 0.92f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Cake,
                                    contentDescription = null,
                                    tint = AgamiSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (featured.daysAway == 0) "Today" else "In ${featured.daysAway} days",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = AgamiSecondary
                                )
                            }
                        }

                        Text(
                            text = featured.dateLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = AgamiOnSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = featured.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = AgamiOnSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = featured.reminderNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AgamiOnSurfaceVariant
                    )

                    if (featured.prepItems.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            featured.prepItems.forEachIndexed { idx, prep ->
                                PrepPillButton(
                                    label = prep.label,
                                    done = prep.done,
                                    unselectedBg = AgamiSurfaceBright.copy(alpha = 0.88f),
                                    onClick = { onTogglePrep(featured, idx) }
                                )
                            }
                        }
                    }
                }
            }
        } else {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No matching occasions yet.",
                        style = MaterialTheme.typography.titleMedium,
                        color = AgamiOnSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap + to add a birthday, anniversary, or holiday.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AgamiOnSurfaceVariant
                    )
                }
            }
        }

        // Upcoming Occasions List
        if (upcomingRest.isNotEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        upcomingRest.forEach { occ ->
                            val cat = OccasionCategory.fromCode(occ.category)
                            val (orbIcon, orbTint, orbBottom) = when (cat) {
                                OccasionCategory.BIRTHDAY -> Triple(Icons.Filled.Celebration, AgamiPrimaryContainer, IconLavenderBottom)
                                OccasionCategory.HOLIDAY -> Triple(Icons.Filled.AutoAwesome, AgamiPrimaryContainer, IconSkyBottom)
                                OccasionCategory.ANNIVERSARY -> Triple(Icons.Filled.Favorite, QuadrantNotUrgentImportant, IconMintBottom)
                            }
                            val prepTintBg = when (cat) {
                                OccasionCategory.BIRTHDAY -> NoteLavender
                                OccasionCategory.HOLIDAY -> NoteSky
                                OccasionCategory.ANNIVERSARY -> NoteMint
                            }

                            GlassRowSurface(
                                shape = RoundedCornerShape(16.dp),
                                containerColor = AgamiSurfaceBright.copy(alpha = 0.88f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon3dOrb(
                                            icon = orbIcon,
                                            tint = orbTint,
                                            topColor = Color.White,
                                            bottomColor = orbBottom,
                                            contentDescription = cat.label,
                                            size = 36.dp,
                                            iconSize = 18.dp
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = occ.title,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = AgamiOnSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${occ.dateLabel} · ${occ.daysAway}d",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = AgamiOnSurfaceVariant
                                            )
                                        }
                                    }
                                    val firstPrep = occ.prepItems.firstOrNull()
                                    if (firstPrep != null) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        PrepPillButton(
                                            label = firstPrep.label,
                                            done = firstPrep.done,
                                            unselectedBg = prepTintBg,
                                            onClick = { onTogglePrep(occ, 0) }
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

@Composable
private fun OccasionFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        GlassRowSurface(
            shape = CircleShape,
            containerColor = if (selected) AgamiPrimaryContainer else AgamiSurfaceBright.copy(alpha = 0.80f)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) Color.White else AgamiOnSurface,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
            )
        }
    }
}

@Composable
private fun PrepPillButton(
    label: String,
    done: Boolean,
    unselectedBg: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(role = Role.Checkbox, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        GlassRowSurface(
            shape = CircleShape,
            containerColor = if (done) NoteMint else unselectedBg
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                    contentDescription = if (done) "Completed" else "Pending",
                    tint = if (done) QuadrantNotUrgentImportant else AgamiOutline,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = if (done) QuadrantNotUrgentImportant else AgamiOnSurface
                )
            }
        }
    }
}

@Composable
fun RoutinesScreen(
    routines: List<RoutineItem>,
    streakDays: Int,
    onToggleRoutine: (RoutineItem) -> Unit,
    onAddRoutine: (title: String, timeLabel: String, kind: RoutineKind) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var title by remember { mutableStateOf("") }
    var timeLabel by remember { mutableStateOf("09:00") }
    var kind by remember { mutableStateOf(RoutineKind.HABIT) }

    val doneCount = routines.count { it.doneToday }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BackCircleButton(
                        contentDescription = "Back",
                        onClick = onBack,
                        testTag = "routines_back_button"
                    )
                    Column {
                        Text(
                            text = "Daily Life",
                            style = MaterialTheme.typography.labelMedium,
                            color = AgamiOnSurfaceVariant
                        )
                        Text(
                            text = "Routines",
                            style = MaterialTheme.typography.headlineLarge,
                            color = AgamiOnSurface
                        )
                    }
                }
                GlassRowSurface(shape = CircleShape, containerColor = NoteMint) {
                    Text(
                        text = "$doneCount/${routines.size} · ${streakDays}d",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = QuadrantNotUrgentImportant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Add Routine Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = AgamiSurfaceBright.copy(alpha = 0.72f)
            ) {
                Text(
                    text = "Add habit or medicine",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = AgamiOnSurface
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassRowSurface(
                        modifier = Modifier.weight(1.7f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp)) {
                            if (title.isEmpty()) {
                                Text(
                                    text = "e.g. Evening walk",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AgamiOnSurfaceVariant
                                )
                            }
                            BasicTextField(
                                value = title,
                                onValueChange = { title = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = AgamiOnSurface),
                                cursorBrush = SolidColor(AgamiPrimaryContainer),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("routine_title_input")
                            )
                        }
                    }

                    GlassRowSurface(
                        modifier = Modifier.weight(0.9f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 11.dp)) {
                            BasicTextField(
                                value = timeLabel,
                                onValueChange = { timeLabel = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = AgamiOnSurface),
                                cursorBrush = SolidColor(AgamiPrimaryContainer),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RoutineKind.entries.forEach { option ->
                        val active = kind == option
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(role = Role.RadioButton) { kind = option },
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (active) AgamiPrimaryContainer else AgamiSurfaceBright,
                                border = BorderStroke(1.dp, AgamiSurfaceBright)
                            ) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) Color.White else AgamiOnSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .testTag("add_routine_button")
                            .clickable(enabled = title.isNotBlank(), role = Role.Button) {
                                if (title.isNotBlank()) {
                                    onAddRoutine(title.trim(), timeLabel.ifBlank { "09:00" }, kind)
                                    title = ""
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (title.isNotBlank()) AgamiSecondary else AgamiSurfaceBright
                        ) {
                            Text(
                                text = "Add",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = if (title.isNotBlank()) Color.White else AgamiOnSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }
        }

        // Routine Items
        items(routines, key = { it.id }) { routine ->
            val rKind = RoutineKind.fromCode(routine.kind)
            val cardColor = if (routine.doneToday) NoteMint.copy(alpha = 0.88f) else AgamiSurfaceBright.copy(alpha = 0.86f)
            GlassRowSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(role = Role.Checkbox) { onToggleRoutine(routine) },
                shape = RoundedCornerShape(18.dp),
                containerColor = cardColor
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon3dOrb(
                            icon = if (rKind == RoutineKind.MEDICINE) Icons.Filled.Medication else Icons.Filled.Spa,
                            tint = if (rKind == RoutineKind.MEDICINE) AgamiSecondary else QuadrantNotUrgentImportant,
                            topColor = if (rKind == RoutineKind.MEDICINE) IconPeachTop else IconMintTop,
                            bottomColor = if (rKind == RoutineKind.MEDICINE) IconPeachBottom else IconMintBottom,
                            contentDescription = rKind.label,
                            size = 38.dp,
                            iconSize = 18.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = routine.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    textDecoration = if (routine.doneToday) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = AgamiOnSurface
                            )
                            Text(
                                text = "${routine.timeLabel} · ${rKind.label} · ${routine.streakDays}d streak",
                                style = MaterialTheme.typography.labelMedium,
                                color = AgamiOnSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = if (routine.doneToday) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                        contentDescription = if (routine.doneToday) "Completed" else "Pending",
                        tint = if (routine.doneToday) QuadrantNotUrgentImportant else AgamiOutline,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CalendarScreen(
    data: AgamiWorkspaceData,
    onToggleTask: (TaskItem) -> Unit,
    onToggleRoutine: (RoutineItem) -> Unit,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val weekDays = remember {
        val cal = Calendar.getInstance()
        val fmtDay = SimpleDateFormat("EEE", Locale.getDefault())
        val fmtNum = SimpleDateFormat("d", Locale.getDefault())
        List(7) { offset ->
            val dayCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            Triple(
                fmtDay.format(dayCal.time),
                fmtNum.format(dayCal.time),
                offset == 0
            )
        }
    }
    var selectedOffset by remember { mutableIntStateOf(0) }
    val monthHeader = remember {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Calendar.getInstance().time)
    }

    val dayTasks = remember(data.tasks, selectedOffset) {
        when (selectedOffset) {
            0 -> data.tasks.filter { it.dueDateLabel.equals("Today", true) || it.quadrant == "Q1" }
            1 -> data.tasks.filter { it.dueDateLabel.equals("Tomorrow", true) || it.dueDateLabel.equals("Thu", true) }
            else -> data.tasks.filter { !it.dueDateLabel.equals("Today", true) && !it.dueDateLabel.equals("Yesterday", true) }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BackCircleButton(
                        contentDescription = "Back",
                        onClick = onBack,
                        testTag = "calendar_back_button"
                    )
                    Column {
                        Text(
                            text = monthHeader,
                            style = MaterialTheme.typography.labelMedium,
                            color = AgamiOnSurfaceVariant
                        )
                        Text(
                            text = "Schedule",
                            style = MaterialTheme.typography.headlineLarge,
                            color = AgamiOnSurface
                        )
                    }
                }
                TopCircleActionButton(
                    icon = Icons.Filled.Add,
                    contentDescription = "Add task",
                    iconTint = AgamiPrimaryContainer,
                    onClick = { onNavigate(AgamiRoutes.NEW_TASK) },
                    testTag = "calendar_add_task_button"
                )
            }
        }

        // 7-Day Glass Strip
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    weekDays.forEachIndexed { idx, (dayName, dayNum, _) ->
                        val selected = selectedOffset == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(role = Role.Tab) { selectedOffset = idx },
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) AgamiPrimaryContainer else Color.Transparent
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = dayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) Color.White else AgamiOnSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = dayNum,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (selected) Color.White else AgamiOnSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Scheduled Tasks
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (selectedOffset == 0) "Today's Tasks" else "Upcoming Tasks",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = AgamiOnSurface
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (dayTasks.isEmpty()) {
                    Text(
                        text = "No tasks scheduled for this day.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AgamiOnSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        dayTasks.forEach { task ->
                            val q = TaskQuadrant.fromCode(task.quadrant)
                            GlassRowSurface(shape = RoundedCornerShape(14.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clickable(role = Role.Checkbox) { onToggleTask(task) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (task.completed) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                        contentDescription = if (task.completed) "Completed" else "Incomplete",
                                        tint = if (task.completed) QuadrantNotUrgentImportant else QuadrantUrgentImportant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = task.title,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                                            ),
                                            color = AgamiOnSurface
                                        )
                                        Text(
                                            text = "${task.timeLabel.ifBlank { task.dueDateLabel }} · ${q.label}",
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

        // Daily Routines & Occasions Summary
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Daily Routines",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AgamiOnSurface
                    )
                    Text(
                        text = "${data.routines.count { it.doneToday }}/${data.routines.size} done",
                        style = MaterialTheme.typography.labelMedium,
                        color = QuadrantNotUrgentImportant
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    data.routines.forEach { routine ->
                        GlassRowSurface(
                            shape = RoundedCornerShape(14.dp),
                            containerColor = if (routine.doneToday) NoteMint.copy(alpha = 0.85f) else AgamiSurfaceBright.copy(alpha = 0.86f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable(role = Role.Checkbox) { onToggleRoutine(routine) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${routine.timeLabel} · ${routine.title}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AgamiOnSurface
                                )
                                Icon(
                                    imageVector = if (routine.doneToday) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                    contentDescription = if (routine.doneToday) "Done" else "Mark done",
                                    tint = if (routine.doneToday) QuadrantNotUrgentImportant else AgamiOutline,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                PrimaryCta3dButton(
                    text = "View all occasions (${data.occasions.size})",
                    onClick = { onNavigate(AgamiRoutes.OCCASIONS) }
                )
            }
        }
    }
}
