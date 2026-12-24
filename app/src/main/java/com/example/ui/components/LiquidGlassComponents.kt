package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material.icons.outlined.StickyNote2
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DockTabId
import com.example.ui.AgamiRoutes
import com.example.ui.theme.AgamiBackground
import com.example.ui.theme.AgamiOnSurface
import com.example.ui.theme.AgamiPrimaryContainer
import com.example.ui.theme.AgamiSurfaceBright
import com.example.ui.theme.AgamiSurfaceVariant
import com.example.ui.theme.FabGradientEnd
import com.example.ui.theme.FabGradientMid
import com.example.ui.theme.FabGradientStart
import com.example.ui.theme.LocalLiquidGlassEnabled
import com.example.ui.theme.MeshLavenderBlob
import com.example.ui.theme.MeshPeachBlob
import com.example.ui.theme.MeshSkyBlob
import com.example.ui.theme.MeshSoftBlueBlob
import kotlin.math.max

@Composable
fun AgamiMeshBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val glassEnabled = LocalLiquidGlassEnabled.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (glassEnabled) AgamiBackground else MaterialTheme.colorScheme.background)
    ) {
        if (glassEnabled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val maxDim = max(size.width, size.height)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(MeshSkyBlob, Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.10f),
                        radius = maxDim * 0.52f
                    ),
                    radius = maxDim * 0.52f,
                    center = Offset(size.width * 0.12f, size.height * 0.10f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(MeshPeachBlob, Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.35f),
                        radius = maxDim * 0.48f
                    ),
                    radius = maxDim * 0.48f,
                    center = Offset(size.width * 0.92f, size.height * 0.35f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(MeshLavenderBlob, Color.Transparent),
                        center = Offset(size.width * 0.18f, size.height * 0.82f),
                        radius = maxDim * 0.55f
                    ),
                    radius = maxDim * 0.55f,
                    center = Offset(size.width * 0.18f, size.height * 0.82f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(MeshSoftBlueBlob, Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.92f),
                        radius = maxDim * 0.50f
                    ),
                    radius = maxDim * 0.50f,
                    center = Offset(size.width * 0.85f, size.height * 0.92f)
                )

                // 3D Floating Atmospheric Glass Orbs
                drawOrb3d(
                    center = Offset(size.width - 20.dp.toPx(), 42.dp.toPx()),
                    radius = 80.dp.toPx(),
                    alpha = 0.75f
                )
                drawOrb3d(
                    center = Offset(10.dp.toPx(), size.height * 0.44f),
                    radius = 64.dp.toPx(),
                    alpha = 0.65f
                )
                drawOrb3d(
                    center = Offset(size.width - 14.dp.toPx(), size.height - 110.dp.toPx()),
                    radius = 56.dp.toPx(),
                    alpha = 0.60f
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
        ) {
            content()
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawOrb3d(
    center: Offset,
    radius: Float,
    alpha: Float
) {
    val highlightCenter = Offset(center.x - radius * 0.36f, center.y - radius * 0.42f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.85f * alpha),
                Color.White.copy(alpha = 0.25f * alpha),
                Color(0xFFA3D5FF).copy(alpha = 0.18f * alpha)
            ),
            center = highlightCenter,
            radius = radius * 1.45f
        ),
        radius = radius,
        center = center
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    containerColor: Color? = null,
    borderColor: Color = AgamiSurfaceBright.copy(alpha = 0.95f),
    borderWidth: Dp = 1.dp,
    elevation: Dp = 10.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val glassEnabled = LocalLiquidGlassEnabled.current
    val resolvedBg = containerColor
        ?: if (glassEnabled) AgamiSurfaceBright.copy(alpha = 0.62f) else AgamiSurfaceBright
    Surface(
        modifier = modifier
            .shadow(
                elevation = if (glassEnabled) elevation else 3.dp,
                shape = shape,
                ambientColor = AgamiOnSurface.copy(alpha = 0.10f),
                spotColor = AgamiOnSurface.copy(alpha = 0.12f)
            ),
        shape = shape,
        color = resolvedBg,
        border = BorderStroke(borderWidth, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun GlassRowSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    containerColor: Color = AgamiSurfaceBright.copy(alpha = 0.86f),
    borderColor: Color = AgamiSurfaceBright.copy(alpha = 0.95f),
    borderWidth: Dp = 1.dp,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.shadow(
            elevation = 4.dp,
            shape = shape,
            ambientColor = AgamiOnSurface.copy(alpha = 0.08f),
            spotColor = AgamiOnSurface.copy(alpha = 0.08f)
        ),
        shape = shape,
        color = containerColor,
        border = BorderStroke(borderWidth, borderColor),
        content = content
    )
}

@Composable
fun Icon3dOrb(
    icon: ImageVector,
    tint: Color,
    topColor: Color,
    bottomColor: Color,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    iconSize: Dp = 18.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = 5.dp,
                shape = CircleShape,
                ambientColor = AgamiOnSurface.copy(alpha = 0.14f),
                spotColor = AgamiOnSurface.copy(alpha = 0.14f)
            )
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(topColor, bottomColor))),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun TopCircleActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "",
    containerColor: Color = AgamiSurfaceBright.copy(alpha = 0.82f),
    iconTint: Color = AgamiOnSurface,
    visualSize: Dp = 38.dp
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .size(visualSize)
                .shadow(4.dp, CircleShape, ambientColor = AgamiOnSurface.copy(alpha = 0.08f)),
            shape = CircleShape,
            color = containerColor,
            border = BorderStroke(1.dp, AgamiSurfaceBright)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun BackCircleButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "back_button"
) {
    TopCircleActionButton(
        icon = Icons.AutoMirrored.Filled.ArrowBack,
        contentDescription = contentDescription,
        onClick = onClick,
        modifier = modifier,
        testTag = testTag
    )
}

@Composable
fun Fab3dButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    testTag: String = "primary_fab",
    icon: ImageVector = Icons.Default.Add
) {
    Box(
        modifier = modifier
            .imePadding()
            .size(56.dp)
            .shadow(
                elevation = 14.dp,
                shape = CircleShape,
                ambientColor = FabGradientMid.copy(alpha = 0.45f),
                spotColor = FabGradientMid.copy(alpha = 0.50f)
            )
            .clip(CircleShape)
            .background(
                Brush.linearGradient(listOf(FabGradientStart, FabGradientMid, FabGradientEnd))
            )
            .testTag(testTag)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(26.dp)
        )
    }
}

@Composable
fun PrimaryCta3dButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "",
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val bgBrush = if (enabled) {
        Brush.linearGradient(listOf(FabGradientStart, FabGradientMid, FabGradientEnd))
    } else {
        Brush.linearGradient(listOf(AgamiSurfaceVariant, AgamiSurfaceVariant))
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .shadow(
                elevation = if (enabled) 12.dp else 0.dp,
                shape = CircleShape,
                ambientColor = FabGradientMid.copy(alpha = 0.42f),
                spotColor = FabGradientMid.copy(alpha = 0.45f)
            )
            .clip(CircleShape)
            .background(bgBrush)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White
            )
        }
    }
}

@Composable
fun FloatingPillDock(
    currentRoute: String,
    middleTabs: List<DockTabId>,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val resolvedMiddle = if (middleTabs.isEmpty()) DockTabId.defaultMiddleTabs else middleTabs.take(4)
    val dockItems = buildList {
        add(
            DockSlotSpec(
                route = AgamiRoutes.HOME,
                label = "Home",
                selectedIcon = Icons.Filled.Home,
                unselectedIcon = Icons.Outlined.Home
            )
        )
        resolvedMiddle.forEach { tab ->
            add(tab.toDockSlotSpec())
        }
        add(
            DockSlotSpec(
                route = AgamiRoutes.MORE,
                label = "More",
                selectedIcon = Icons.Filled.MoreHoriz,
                unselectedIcon = Icons.Outlined.MoreHoriz
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .imePadding()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = 16.dp,
                    shape = CircleShape,
                    ambientColor = AgamiOnSurface.copy(alpha = 0.16f),
                    spotColor = AgamiOnSurface.copy(alpha = 0.18f)
                ),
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
                dockItems.forEach { item ->
                    val selected = currentRoute == item.route ||
                        (item.route == AgamiRoutes.MORE && currentRoute in setOf(
                            AgamiRoutes.SETTINGS,
                            AgamiRoutes.EDIT_DOCK,
                            AgamiRoutes.CALENDAR,
                            AgamiRoutes.GROCERIES,
                            AgamiRoutes.EDIT_BUDGET
                        ))
                    val tint = if (selected) AgamiPrimaryContainer else AgamiOnSurface
                    val itemBg = if (selected) AgamiSurfaceBright else Color.Transparent

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .testTag("dock_item_${item.route}")
                            .clickable(role = Role.Tab) { onNavigate(item.route) },
                        shape = CircleShape,
                        color = itemBg,
                        shadowElevation = if (selected) 3.dp else 0.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label,
                                tint = tint,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = tint,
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

data class DockSlotSpec(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

fun DockTabId.toDockSlotSpec(): DockSlotSpec = when (this) {
    DockTabId.NOTE -> DockSlotSpec(
        route = AgamiRoutes.NOTES,
        label = "Note",
        selectedIcon = Icons.Filled.StickyNote2,
        unselectedIcon = Icons.Outlined.StickyNote2
    )
    DockTabId.PLANNER -> DockSlotSpec(
        route = AgamiRoutes.PLANNER,
        label = "Planner",
        selectedIcon = Icons.Filled.GridView,
        unselectedIcon = Icons.Outlined.GridView
    )
    DockTabId.FOCUS -> DockSlotSpec(
        route = AgamiRoutes.FOCUS,
        label = "Focus",
        selectedIcon = Icons.Filled.Schedule,
        unselectedIcon = Icons.Outlined.Schedule
    )
    DockTabId.BUDGET -> DockSlotSpec(
        route = AgamiRoutes.BUDGET,
        label = "Budget",
        selectedIcon = Icons.Filled.CurrencyRupee,
        unselectedIcon = Icons.Filled.CurrencyRupee
    )
    DockTabId.ROUTINES -> DockSlotSpec(
        route = AgamiRoutes.ROUTINES,
        label = "Routines",
        selectedIcon = Icons.Filled.CheckCircle,
        unselectedIcon = Icons.Outlined.CheckCircle
    )
    DockTabId.OCCASIONS -> DockSlotSpec(
        route = AgamiRoutes.OCCASIONS,
        label = "Occasions",
        selectedIcon = Icons.Filled.Favorite,
        unselectedIcon = Icons.Outlined.FavoriteBorder
    )
    DockTabId.GROCERIES -> DockSlotSpec(
        route = AgamiRoutes.GROCERIES,
        label = "Groceries",
        selectedIcon = Icons.Filled.ShoppingBasket,
        unselectedIcon = Icons.Outlined.ShoppingBasket
    )
    DockTabId.CALENDAR -> DockSlotSpec(
        route = AgamiRoutes.CALENDAR,
        label = "Calendar",
        selectedIcon = Icons.Filled.CalendarToday,
        unselectedIcon = Icons.Outlined.CalendarToday
    )
}
