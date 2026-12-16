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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TaskItem
import com.example.data.UserProfile
import com.example.ui.AgamiRoutes
import com.example.ui.FocusMode
import com.example.ui.FocusTimerState
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassRowSurface
import com.example.ui.components.Icon3dOrb
import com.example.ui.components.PrimaryCta3dButton
import com.example.ui.components.TopCircleActionButton
import com.example.ui.theme.AgamiOnSurface
import com.example.ui.theme.AgamiOnSurfaceVariant
import com.example.ui.theme.AgamiPrimaryContainer
import com.example.ui.theme.AgamiSecondary
import com.example.ui.theme.AgamiSurfaceBright
import com.example.ui.theme.DmMonoFontFamily
import com.example.ui.theme.IconSkyBottom
import com.example.ui.theme.IconSkyTop
import com.example.ui.theme.NoteMint
import com.example.ui.theme.QuadrantNotUrgentImportant
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun FocusScreen(
    profile: UserProfile,
    tasks: List<TaskItem>,
    timerState: FocusTimerState,
    onNavigate: (String) -> Unit,
    onSelectMode: (FocusMode) -> Unit,
    onSelectPreset: (Int) -> Unit,
    onAdjustMinutes: (Int) -> Unit,
    onReset: () -> Unit,
    onToggleRun: () -> Unit,
    onCycleTag: () -> Unit,
    onCycleAmbient: () -> Unit,
    onCycleTask: (Int) -> Unit,
    onMarkTaskDone: (TaskItem?) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTasks = tasks.filter { !it.completed }.ifEmpty { tasks }
    val currentTask = activeTasks.getOrNull(
        if (activeTasks.isEmpty()) 0 else timerState.linkedTaskIndex % activeTasks.size
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Focus",
                    style = MaterialTheme.typography.headlineLarge,
                    color = AgamiOnSurface
                )
                Text(
                    text = "Today · ${profile.focusMinutesToday}m completed · ${profile.focusSessionsToday} sessions",
                    style = MaterialTheme.typography.labelMedium,
                    color = AgamiOnSurfaceVariant
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .testTag("focus_ambient_button")
                        .clickable(role = Role.Button, onClick = onCycleAmbient),
                    contentAlignment = Alignment.Center
                ) {
                    GlassRowSurface(
                        shape = CircleShape,
                        containerColor = AgamiSurfaceBright.copy(alpha = 0.80f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MusicNote,
                                contentDescription = "Ambient sound",
                                tint = AgamiPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = timerState.ambientSound,
                                style = MaterialTheme.typography.labelMedium,
                                color = AgamiOnSurface
                            )
                        }
                    }
                }
                TopCircleActionButton(
                    icon = Icons.Filled.Tune,
                    contentDescription = "Timer settings",
                    onClick = { onNavigate(AgamiRoutes.SETTINGS) },
                    testTag = "focus_settings_button"
                )
            }
        }

        // Mode Switcher Pill
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = CircleShape,
            contentPadding = PaddingValues(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                FocusMode.entries.forEach { mode ->
                    val selected = timerState.mode == mode
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .testTag("focus_mode_${mode.name.lowercase()}")
                            .clickable(role = Role.Tab) { onSelectMode(mode) },
                        shape = CircleShape,
                        color = if (selected) AgamiSurfaceBright else Color.Transparent,
                        shadowElevation = if (selected) 3.dp else 0.dp
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 9.dp),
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

        // Interactive Linked Task Context Strip
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .testTag("focus_switch_task_button")
                        .clickable(role = Role.Button) { onCycleTask(activeTasks.size) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon3dOrb(
                        icon = Icons.Filled.Bolt,
                        tint = AgamiPrimaryContainer,
                        topColor = IconSkyTop,
                        bottomColor = IconSkyBottom,
                        contentDescription = "Linked task",
                        size = 34.dp,
                        iconSize = 18.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Linked task · tap to switch",
                            style = MaterialTheme.typography.labelSmall,
                            color = AgamiOnSurfaceVariant
                        )
                        Text(
                            text = currentTask?.title ?: "Deep focus block",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = AgamiOnSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .testTag("focus_done_task_button")
                            .clickable(role = Role.Button) { onMarkTaskDone(currentTask) },
                        contentAlignment = Alignment.Center
                    ) {
                        GlassRowSurface(shape = CircleShape, containerColor = NoteMint) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Mark linked task done",
                                    tint = QuadrantNotUrgentImportant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Done",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = QuadrantNotUrgentImportant
                                )
                            }
                        }
                    }

                    GlassRowSurface(
                        shape = CircleShape,
                        containerColor = AgamiSurfaceBright.copy(alpha = 0.88f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = "Sessions goal",
                                tint = AgamiSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${profile.focusSessionsToday.coerceAtMost(4)}/4",
                                style = MaterialTheme.typography.labelMedium,
                                color = AgamiOnSurface
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Activity Tag Chip
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .testTag("focus_activity_tag_button")
                .clickable(role = Role.Button, onClick = onCycleTag),
            contentAlignment = Alignment.Center
        ) {
            GlassRowSurface(
                shape = CircleShape,
                containerColor = AgamiSurfaceBright.copy(alpha = 0.84f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(AgamiPrimaryContainer)
                    )
                    Text(
                        text = timerState.activityTag,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AgamiOnSurface
                    )
                    Icon(
                        imageVector = Icons.Filled.ExpandMore,
                        contentDescription = "Cycle focus tag",
                        tint = AgamiOnSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // 3D Sculpted Liquid Glass Dial
        val mm = (timerState.secondsLeft / 60).toString().padStart(2, '0')
        val ss = (timerState.secondsLeft % 60).toString().padStart(2, '0')
        val dialRatio = (timerState.secondsLeft.toFloat() / 3600f).coerceIn(0.05f, 1f)

        Surface(
            modifier = Modifier
                .size(240.dp)
                .shadow(
                    elevation = 20.dp,
                    shape = CircleShape,
                    ambientColor = AgamiOnSurface.copy(alpha = 0.16f),
                    spotColor = AgamiOnSurface.copy(alpha = 0.18f)
                )
                .clip(CircleShape)
                .testTag("focus_dial_button")
                .clickable(role = Role.Button, onClick = onToggleRun),
            shape = CircleShape,
            color = AgamiSurfaceBright.copy(alpha = 0.86f),
            border = BorderStroke(1.5.dp, AgamiSurfaceBright)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.95f),
                                Color(0xFFEBF3FF).copy(alpha = 0.72f),
                                Color(0xFFD7E8FF).copy(alpha = 0.60f)
                            ),
                            center = Offset(180f, 150f),
                            radius = 500f
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val innerRadius = size.minDimension * 0.365f
                    val trackRadius = size.minDimension * 0.425f

                    drawCircle(
                        color = AgamiOnSurface.copy(alpha = 0.08f),
                        radius = innerRadius,
                        center = center,
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 10.dp.toPx()))
                        )
                    )

                    val arcTopLeft = Offset(center.x - trackRadius, center.y - trackRadius)
                    val arcSize = Size(trackRadius * 2f, trackRadius * 2f)
                    val arcStroke = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)

                    drawArc(
                        color = AgamiOnSurface.copy(alpha = 0.08f),
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = arcStroke
                    )

                    val sweep = 270f * dialRatio
                    drawArc(
                        color = AgamiPrimaryContainer,
                        startAngle = 135f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = arcStroke
                    )

                    val angleRad = ((135f + sweep) * PI / 180.0)
                    val thumbCenter = Offset(
                        x = center.x + (trackRadius * cos(angleRad)).toFloat(),
                        y = center.y + (trackRadius * sin(angleRad)).toFloat()
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 8.5.dp.toPx(),
                        center = thumbCenter
                    )
                    drawCircle(
                        color = AgamiPrimaryContainer,
                        radius = 6.dp.toPx(),
                        center = thumbCenter
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$mm:$ss",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = DmMonoFontFamily,
                            fontSize = 42.sp,
                            lineHeight = 46.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = AgamiOnSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (timerState.running) "Session in progress" else "Tap dial to start",
                        style = MaterialTheme.typography.labelSmall,
                        color = AgamiOnSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Presets Row (-5m, 15m, 25m, 45m, 60m, +5m)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TopCircleActionButton(
                icon = Icons.Filled.Remove,
                contentDescription = "Decrease 5 minutes",
                onClick = { onAdjustMinutes(-5) },
                testTag = "focus_minus_button",
                visualSize = 36.dp
            )
            listOf(15, 25, 45, 60).forEach { preset ->
                val isSelected = timerState.selectedMinutes == preset
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .testTag("focus_preset_$preset")
                        .clickable(role = Role.Button) { onSelectPreset(preset) }
                        .padding(horizontal = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GlassRowSurface(
                        shape = CircleShape,
                        containerColor = if (isSelected) AgamiPrimaryContainer else AgamiSurfaceBright.copy(alpha = 0.72f)
                    ) {
                        Text(
                            text = "${preset}m",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isSelected) Color.White else AgamiOnSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
            TopCircleActionButton(
                icon = Icons.Filled.Add,
                contentDescription = "Increase 5 minutes",
                onClick = { onAdjustMinutes(5) },
                testTag = "focus_plus_button",
                visualSize = 36.dp
            )
        }

        // Primary Thumb Action Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TopCircleActionButton(
                icon = Icons.Filled.Refresh,
                contentDescription = "Reset timer",
                onClick = onReset,
                testTag = "focus_reset_button",
                visualSize = 48.dp
            )
            PrimaryCta3dButton(
                text = when {
                    timerState.running -> "Pause"
                    timerState.mode == FocusMode.FOCUS -> "Start focus"
                    else -> "Start break"
                },
                icon = if (timerState.running) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                onClick = onToggleRun,
                testTag = "focus_start_button",
                modifier = Modifier.weight(1f)
            )
        }
    }
}
