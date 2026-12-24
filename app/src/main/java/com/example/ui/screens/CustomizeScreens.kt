package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Dock
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DockTabId
import com.example.data.UserProfile
import com.example.ui.AgamiRoutes
import com.example.ui.components.BackCircleButton
import com.example.ui.components.DockSlotSpec
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassRowSurface
import com.example.ui.components.Icon3dOrb
import com.example.ui.components.PrimaryCta3dButton
import com.example.ui.components.toDockSlotSpec
import com.example.ui.theme.AgamiError
import com.example.ui.theme.AgamiErrorContainer
import com.example.ui.theme.AgamiOnSurface
import com.example.ui.theme.AgamiOnSurfaceVariant
import com.example.ui.theme.AgamiPrimaryContainer
import com.example.ui.theme.AgamiSecondary
import com.example.ui.theme.AgamiSurfaceBright
import com.example.ui.theme.AgamiTertiary
import com.example.ui.theme.BrandOrbDark
import com.example.ui.theme.BrandOrbLight
import com.example.ui.theme.IconLavenderBottom
import com.example.ui.theme.IconLavenderTop
import com.example.ui.theme.IconMintBottom
import com.example.ui.theme.IconMintTop
import com.example.ui.theme.IconPeachBottom
import com.example.ui.theme.IconPeachTop
import com.example.ui.theme.IconSandBottom
import com.example.ui.theme.IconSandTop
import com.example.ui.theme.IconSkyBottom
import com.example.ui.theme.IconSkyTop
import com.example.ui.theme.NoteMint
import com.example.ui.theme.QuadrantNotUrgentImportant
import com.example.ui.theme.QuadrantUrgentImportant

@Composable
fun EditDockScreen(
    currentMiddleTabs: List<DockTabId>,
    onSaveDock: (List<DockTabId>) -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val selectedTabs = remember(currentMiddleTabs) {
        mutableStateListOf<DockTabId>().apply {
            val initial = if (currentMiddleTabs.isEmpty()) DockTabId.defaultMiddleTabs else currentMiddleTabs.take(4)
            addAll(initial)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Header with design subtitle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BackCircleButton(
                    contentDescription = "Back to More",
                    onClick = onBack,
                    testTag = "edit_dock_back_button"
                )
                Column {
                    Text(
                        text = "Edit Dock",
                        style = MaterialTheme.typography.headlineLarge,
                        color = AgamiOnSurface
                    )
                    Text(
                        text = "Add or remove up to 4 shortcuts",
                        style = MaterialTheme.typography.labelMedium,
                        color = AgamiOnSurfaceVariant
                    )
                }
            }
        }

        // Live Dock Preview
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Live Dock Preview (tap − to remove)",
                    style = MaterialTheme.typography.labelMedium,
                    color = AgamiOnSurfaceVariant
                )
                Text(
                    text = "${2 + selectedTabs.size} / 6 slots",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = AgamiPrimaryContainer
                )
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(14.dp, CircleShape, ambientColor = AgamiOnSurface.copy(alpha = 0.14f)),
                shape = CircleShape,
                color = AgamiSurfaceBright.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, AgamiSurfaceBright)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PreviewDockSlot(
                        icon = Icons.Filled.Home,
                        label = "Home",
                        selected = true,
                        modifier = Modifier.weight(1f)
                    )
                    selectedTabs.forEach { tab ->
                        val spec = tab.toDockSlotSpec()
                        PreviewDockSlot(
                            icon = spec.unselectedIcon,
                            label = spec.label,
                            selected = false,
                            hasRemoveBadge = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    PreviewDockSlot(
                        icon = Icons.Filled.MoreHoriz,
                        label = "More",
                        selected = false,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Text(
                text = "Home and More stay fixed. Remove a shortcut to free a slot.",
                style = MaterialTheme.typography.bodyMedium,
                color = AgamiOnSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        // Sections: In your dock / Available to add
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            DockSectionHeader(
                title = "In your dock",
                countLabel = "${selectedTabs.size} active",
                accent = QuadrantUrgentImportant
            )
            val allTabs = DockTabId.entries
            val availableTabs = allTabs.filter { it !in selectedTabs }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                selectedTabs.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { tab ->
                            val spec = tab.toDockSlotSpec()
                            DockToggleTile(
                                spec = spec,
                                active = true,
                                actionLabel = "−",
                                testTag = "dock_remove_${tab.code}",
                                onClick = { selectedTabs.remove(tab) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            DockSectionHeader(
                title = "Available to add",
                countLabel = "${availableTabs.size} ready",
                accent = AgamiPrimaryContainer
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                availableTabs.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { tab ->
                            val spec = tab.toDockSlotSpec()
                            DockToggleTile(
                                spec = spec,
                                active = false,
                                actionLabel = "+",
                                testTag = "dock_add_${tab.code}",
                                onClick = {
                                    if (selectedTabs.size < 4) {
                                        selectedTabs.add(tab)
                                    } else {
                                        onShowMessage("Unpin a shortcut first (max 4 middle tabs)")
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Bottom controls: Reset (left) + Save CTA (right)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .testTag("reset_dock_button")
                    .clickable(role = Role.Button) {
                        selectedTabs.clear()
                        selectedTabs.addAll(DockTabId.defaultMiddleTabs)
                    },
                contentAlignment = Alignment.Center
            ) {
                GlassRowSurface(shape = CircleShape, containerColor = AgamiSurfaceBright.copy(alpha = 0.9f)) {
                    Text(
                        text = "Reset",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = AgamiOnSurface,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                    )
                }
            }
            PrimaryCta3dButton(
                text = "Save dock layout",
                testTag = "save_dock_button",
                modifier = Modifier.weight(1f),
                onClick = { onSaveDock(selectedTabs.toList()) }
            )
        }
    }
}

@Composable
private fun DockSectionHeader(
    title: String,
    countLabel: String,
    accent: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = AgamiOnSurfaceVariant
        )
        Text(
            text = countLabel,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = accent
        )
    }
}

@Composable
private fun DockToggleTile(
    spec: DockSlotSpec,
    active: Boolean,
    actionLabel: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(20.dp))
            .testTag(testTag)
            .clickable(role = Role.Checkbox, onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        containerColor = if (active) AgamiSurfaceBright.copy(alpha = 0.9f) else AgamiSurfaceBright.copy(alpha = 0.5f),
        borderColor = if (active) AgamiPrimaryContainer else AgamiSurfaceBright,
        borderWidth = if (active) 1.dp else 1.dp,
        elevation = if (active) 6.dp else 3.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (active) spec.selectedIcon else spec.unselectedIcon,
                    contentDescription = spec.label,
                    tint = if (active) AgamiPrimaryContainer else AgamiOnSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = spec.label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = if (active) AgamiOnSurface else AgamiOnSurfaceVariant
                )
            }
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (active) AgamiErrorContainer else AgamiSurfaceBright.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (active) AgamiError else AgamiOnSurfaceVariant,
                    modifier = Modifier
                        .size(16.dp)
                        .align(Alignment.Center)
                )
            }
        }
    }
}

@Composable
private fun PreviewDockSlot(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    hasRemoveBadge: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = if (selected) AgamiSurfaceBright else Color.Transparent,
        shadowElevation = if (selected) 2.dp else 0.dp
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (selected) AgamiPrimaryContainer else AgamiOnSurface,
                    modifier = Modifier.size(18.dp)
                )
                if (hasRemoveBadge) {
                    Text(
                        text = "−",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(QuadrantUrgentImportant)
                            .align(Alignment.TopEnd)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = if (selected) AgamiPrimaryContainer else AgamiOnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SettingsScreen(
    profile: UserProfile,
    isSignedIn: Boolean = true,
    onSignInWithGoogle: () -> Unit = {},
    onSignedOut: () -> Unit = {},
    onUpdateSettings: (liquidGlass: Boolean, alerts: Boolean, haptics: Boolean) -> Unit,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var syncStatus by remember { mutableStateOf("Synced") }

    val initial = profile.displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "A"

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BackCircleButton(
                    contentDescription = "Back",
                    onClick = onBack,
                    testTag = "settings_back_button"
                )
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineLarge,
                    color = AgamiOnSurface
                )
            }

            // Profile Card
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
                                .size(48.dp)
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
                                text = profile.displayName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = AgamiOnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Personal Workspace · INR (₹)",
                                style = MaterialTheme.typography.labelMedium,
                                color = AgamiOnSurfaceVariant
                            )
                        }
                    }

                    GlassRowSurface(shape = CircleShape, containerColor = NoteMint) {
                        Text(
                            text = "Synced",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = QuadrantNotUrgentImportant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Preferences
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Preferences",
                    style = MaterialTheme.typography.labelMedium,
                    color = AgamiOnSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    SettingsSwitchRow(
                        icon = Icons.Filled.BlurOn,
                        iconTint = AgamiPrimaryContainer,
                        orbTop = IconSkyTop,
                        orbBottom = IconSkyBottom,
                        title = "Liquid Glass Theme",
                        checked = profile.liquidGlassEnabled,
                        testTag = "settings_liquid_glass_switch",
                        onCheckedChange = { enabled ->
                            onUpdateSettings(enabled, profile.alertsEnabled, profile.hapticsEnabled)
                        }
                    )
                    HorizontalDivider(color = AgamiSurfaceBright)
                    SettingsSwitchRow(
                        icon = Icons.Filled.Notifications,
                        iconTint = AgamiSecondary,
                        orbTop = IconPeachTop,
                        orbBottom = IconPeachBottom,
                        title = "Focus & Routine Alerts",
                        checked = profile.alertsEnabled,
                        testTag = "settings_alerts_switch",
                        onCheckedChange = { enabled ->
                            onUpdateSettings(profile.liquidGlassEnabled, enabled, profile.hapticsEnabled)
                        }
                    )
                    HorizontalDivider(color = AgamiSurfaceBright)
                    SettingsSwitchRow(
                        icon = Icons.Filled.Vibration,
                        iconTint = AgamiPrimaryContainer,
                        orbTop = IconLavenderTop,
                        orbBottom = IconLavenderBottom,
                        title = "Haptic Feedback",
                        checked = profile.hapticsEnabled,
                        testTag = "settings_haptics_switch",
                        onCheckedChange = { enabled ->
                            onUpdateSettings(profile.liquidGlassEnabled, profile.alertsEnabled, enabled)
                        }
                    )
                }
            }

            // Workspace & Data
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Workspace & Data",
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
                            .testTag("settings_customize_dock_row")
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
                                tint = AgamiTertiary,
                                topColor = IconSandTop,
                                bottomColor = IconSandBottom,
                                contentDescription = "Customize Bottom Dock",
                                size = 36.dp,
                                iconSize = 18.dp
                            )
                            Text(
                                text = "Customize Bottom Dock",
                                style = MaterialTheme.typography.titleMedium,
                                color = AgamiOnSurface
                            )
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
                            .testTag("settings_cloud_sync_row")
                            .clickable(role = Role.Button) {
                                if (isSignedIn) {
                                    syncStatus = "Synced just now"
                                } else {
                                    onSignInWithGoogle()
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon3dOrb(
                                icon = Icons.Filled.CloudDone,
                                tint = QuadrantNotUrgentImportant,
                                topColor = IconMintTop,
                                bottomColor = IconMintBottom,
                                contentDescription = "Local Backup & Sync",
                                size = 36.dp,
                                iconSize = 18.dp
                            )
                            Text(
                                text = "Local Backup & Sync",
                                style = MaterialTheme.typography.titleMedium,
                                color = AgamiOnSurface
                            )
                        }
                        Text(
                            text = if (isSignedIn) syncStatus else "Device only",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = AgamiPrimaryContainer
                        )
                    }

                    if (!isSignedIn) {
                        HorizontalDivider(color = AgamiSurfaceBright)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("settings_sign_in_row")
                                .clickable(role = Role.Button) { onSignInWithGoogle() }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon3dOrb(
                                    icon = Icons.AutoMirrored.Filled.Login,
                                    tint = AgamiPrimaryContainer,
                                    topColor = IconSkyTop,
                                    bottomColor = IconSkyBottom,
                                    contentDescription = "Sign in with Google",
                                    size = 36.dp,
                                    iconSize = 18.dp
                                )
                                Column {
                                    Text(
                                        text = "Sign in with Google",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = AgamiPrimaryContainer
                                    )
                                    Text(
                                        text = "Optional · Sync across devices",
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

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = stringResource(R.string.agami_edition_footer),
            style = MaterialTheme.typography.labelMedium,
            color = AgamiOnSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    iconTint: Color,
    orbTop: Color,
    orbBottom: Color,
    title: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon3dOrb(
                icon = icon,
                tint = iconTint,
                topColor = orbTop,
                bottomColor = orbBottom,
                contentDescription = title,
                size = 36.dp,
                iconSize = 18.dp
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = AgamiOnSurface
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = AgamiPrimaryContainer
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
