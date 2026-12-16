package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Dock
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.formatCompactInr
import com.example.ui.AgamiRoutes
import com.example.ui.AgamiWorkspaceData
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassRowSurface
import com.example.ui.components.Icon3dOrb
import com.example.ui.components.TopCircleActionButton
import com.example.ui.theme.AgamiOnSurface
import com.example.ui.theme.AgamiOnSurfaceVariant
import com.example.ui.theme.AgamiPrimaryContainer
import com.example.ui.theme.AgamiSecondary
import com.example.ui.theme.AgamiSurfaceBright
import com.example.ui.theme.AgamiTertiary
import com.example.ui.theme.BrandOrbDark
import com.example.ui.theme.BrandOrbLight
import com.example.ui.theme.IconLavenderBottom
import com.example.ui.theme.IconMintBottom
import com.example.ui.theme.IconMintTop
import com.example.ui.theme.IconPeachBottom
import com.example.ui.theme.IconPeachTop
import com.example.ui.theme.IconSandBottom
import com.example.ui.theme.IconSandTop
import com.example.ui.theme.IconSkyBottom
import com.example.ui.theme.IconSkyTop
import com.example.ui.theme.QuadrantNotUrgentImportant
import java.util.Calendar

@Composable
fun MoreScreen(
    data: AgamiWorkspaceData,
    isSignedIn: Boolean = true,
    onSignInWithGoogle: () -> Unit = {},
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val decBudget = data.budgets.firstOrNull { it.id == "2026-12" } ?: data.budgets.lastOrNull()
    val budgetLeft = ((decBudget?.takeHome ?: 65000) - (decBudget?.spent ?: 0) - (decBudget?.saved ?: 0))
        .coerceAtLeast(0)
    val doneRoutines = data.routines.count { it.doneToday }
    val todayTasksCount = data.tasks.count { !it.completed && it.dueDateLabel.equals("Today", true) }
    val nextOccasion = data.occasions.firstOrNull()
    val initial = data.profile.displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "A"
    val dayOfMonth = remember { Calendar.getInstance().get(Calendar.DAY_OF_MONTH).toString() }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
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
                        text = "More",
                        style = MaterialTheme.typography.headlineLarge,
                        color = AgamiOnSurface
                    )
                    Text(
                        text = "Life tools & workspace",
                        style = MaterialTheme.typography.labelMedium,
                        color = AgamiOnSurfaceVariant
                    )
                }
                TopCircleActionButton(
                    icon = Icons.Filled.Settings,
                    contentDescription = "Settings",
                    onClick = { onNavigate(AgamiRoutes.SETTINGS) },
                    testTag = "more_settings_button"
                )
            }
        }

        // Workspace Profile & Streak Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .shadow(6.dp, CircleShape, ambientColor = BrandOrbDark.copy(alpha = 0.35f))
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(BrandOrbLight, BrandOrbDark))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initial,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${data.profile.displayName}'s Workspace",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = AgamiOnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isSignedIn) {
                                    "${data.profile.streakDays}-day streak · ${data.profile.focusMinutesToday}m focus today"
                                } else {
                                    "Local mode · ${data.profile.streakDays}-day streak"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = AgamiOnSurfaceVariant
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .testTag(if (isSignedIn) "more_profile_button" else "more_sign_in_button")
                            .clickable(role = Role.Button) {
                                if (isSignedIn) onNavigate(AgamiRoutes.SETTINGS) else onSignInWithGoogle()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        GlassRowSurface(shape = CircleShape, containerColor = AgamiSurfaceBright.copy(alpha = 0.88f)) {
                            Text(
                                text = if (isSignedIn) "Profile" else "Sign in",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = AgamiPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Quick Actions (4 columns)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "QUICK ACTIONS",
                    style = MaterialTheme.typography.labelMedium,
                    color = AgamiOnSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MoreQuickAction(
                        icon = Icons.Filled.AddTask,
                        label = "+ Task",
                        tint = AgamiPrimaryContainer,
                        onClick = { onNavigate(AgamiRoutes.NEW_TASK) },
                        testTag = "more_quick_task",
                        modifier = Modifier.weight(1f)
                    )
                    MoreQuickAction(
                        icon = Icons.Filled.EditNote,
                        label = "+ Note",
                        tint = AgamiPrimaryContainer,
                        onClick = { onNavigate(AgamiRoutes.ADD_NOTE) },
                        testTag = "more_quick_note",
                        modifier = Modifier.weight(1f)
                    )
                    MoreQuickAction(
                        icon = Icons.Filled.Timer,
                        label = "25m Focus",
                        tint = AgamiSecondary,
                        onClick = { onNavigate(AgamiRoutes.FOCUS) },
                        testTag = "more_quick_focus",
                        modifier = Modifier.weight(1f)
                    )
                    MoreQuickAction(
                        icon = Icons.Filled.CurrencyRupee,
                        label = "+ Expense",
                        tint = QuadrantNotUrgentImportant,
                        onClick = { onNavigate(AgamiRoutes.EDIT_BUDGET) },
                        testTag = "more_quick_expense",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Daily Life (3 columns)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "DAILY LIFE",
                    style = MaterialTheme.typography.labelMedium,
                    color = AgamiOnSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DailyLifeTile(
                        icon = Icons.Filled.Favorite,
                        iconTint = AgamiSecondary,
                        orbTop = IconPeachTop,
                        orbBottom = IconPeachBottom,
                        badge = "${nextOccasion?.daysAway ?: 3}d",
                        badgeColor = AgamiSecondary,
                        title = "Occasions",
                        subtitle = "${data.occasions.size} upcoming",
                        onClick = { onNavigate(AgamiRoutes.OCCASIONS) },
                        testTag = "more_tile_occasions",
                        modifier = Modifier.weight(1f)
                    )
                    DailyLifeTile(
                        icon = Icons.Filled.CheckCircle,
                        iconTint = QuadrantNotUrgentImportant,
                        orbTop = IconMintTop,
                        orbBottom = IconMintBottom,
                        badge = "$doneRoutines/${data.routines.size}",
                        badgeColor = QuadrantNotUrgentImportant,
                        title = "Routines",
                        subtitle = "Habits & meds",
                        onClick = { onNavigate(AgamiRoutes.ROUTINES) },
                        testTag = "more_tile_routines",
                        modifier = Modifier.weight(1f)
                    )
                    DailyLifeTile(
                        icon = Icons.Filled.CalendarToday,
                        iconTint = AgamiPrimaryContainer,
                        orbTop = IconSkyTop,
                        orbBottom = IconSkyBottom,
                        badge = dayOfMonth,
                        badgeColor = AgamiPrimaryContainer,
                        title = "Calendar",
                        subtitle = "$todayTasksCount today",
                        onClick = { onNavigate(AgamiRoutes.CALENDAR) },
                        testTag = "more_tile_calendar",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Finance (2 columns)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "FINANCE",
                    style = MaterialTheme.typography.labelMedium,
                    color = AgamiOnSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(24.dp))
                            .testTag("more_tile_budget")
                            .clickable(role = Role.Button) { onNavigate(AgamiRoutes.BUDGET) },
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon3dOrb(
                                icon = Icons.Filled.CurrencyRupee,
                                tint = AgamiPrimaryContainer,
                                topColor = Color.White,
                                bottomColor = IconLavenderBottom,
                                contentDescription = "Budget",
                                size = 40.dp,
                                iconSize = 20.dp
                            )
                            Column {
                                Text(
                                    text = "Budget",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = AgamiOnSurface
                                )
                                Text(
                                    text = "${formatCompactInr(budgetLeft)} left",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AgamiOnSurfaceVariant
                                )
                            }
                        }
                    }

                    GlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(24.dp))
                            .testTag("more_tile_grocery")
                            .clickable(role = Role.Button) { onNavigate(AgamiRoutes.GROCERIES) },
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon3dOrb(
                                icon = Icons.Filled.ShoppingBasket,
                                tint = AgamiTertiary,
                                topColor = IconSandTop,
                                bottomColor = IconSandBottom,
                                contentDescription = "Grocery",
                                size = 40.dp,
                                iconSize = 20.dp
                            )
                            Column {
                                Text(
                                    text = "Grocery",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = AgamiOnSurface
                                )
                                Text(
                                    text = "${data.groceries.size} items",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AgamiOnSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Customize
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "CUSTOMIZE",
                    style = MaterialTheme.typography.labelMedium,
                    color = AgamiOnSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("more_edit_dock_row")
                            .clickable(role = Role.Button) { onNavigate(AgamiRoutes.EDIT_DOCK) }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon3dOrb(
                                icon = Icons.Filled.Dock,
                                tint = AgamiPrimaryContainer,
                                topColor = IconSkyTop,
                                bottomColor = IconSkyBottom,
                                contentDescription = "Edit Bottom Dock",
                                size = 34.dp,
                                iconSize = 18.dp
                            )
                            Column {
                                Text(
                                    text = "Edit Bottom Dock",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = AgamiOnSurface
                                )
                                Text(
                                    text = "Reorder your 6 quick tabs",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AgamiOnSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = AgamiOnSurfaceVariant
                        )
                    }

                    HorizontalDivider(color = AgamiSurfaceBright)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("more_settings_row")
                            .clickable(role = Role.Button) { onNavigate(AgamiRoutes.SETTINGS) }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon3dOrb(
                                icon = Icons.Filled.Settings,
                                tint = AgamiPrimaryContainer,
                                topColor = Color(0xFFF8FAFF),
                                bottomColor = Color(0xFFD9E6FA),
                                contentDescription = "Settings",
                                size = 34.dp,
                                iconSize = 18.dp
                            )
                            Column {
                                Text(
                                    text = "Settings",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = AgamiOnSurface
                                )
                                Text(
                                    text = "Reminders, backup & theme",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AgamiOnSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = AgamiOnSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MoreQuickAction(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    GlassRowSurface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(20.dp))
            .testTag(testTag)
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        containerColor = AgamiSurfaceBright.copy(alpha = 0.78f)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = AgamiOnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DailyLifeTile(
    icon: ImageVector,
    iconTint: Color,
    orbTop: Color,
    orbBottom: Color,
    badge: String,
    badgeColor: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier
            .heightIn(min = 108.dp)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(24.dp))
            .testTag(testTag)
            .clickable(role = Role.Button, onClick = onClick),
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon3dOrb(
                icon = icon,
                tint = iconTint,
                topColor = orbTop,
                bottomColor = orbBottom,
                contentDescription = title,
                size = 32.dp,
                iconSize = 17.dp
            )
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = badgeColor
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = AgamiOnSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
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
