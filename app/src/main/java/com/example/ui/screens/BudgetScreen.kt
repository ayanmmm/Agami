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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BudgetCategoryEntry
import com.example.data.MonthlyBudget
import com.example.data.formatInr
import com.example.ui.AgamiRoutes
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassRowSurface
import com.example.ui.components.Icon3dOrb
import com.example.ui.components.TopCircleActionButton
import com.example.ui.theme.AgamiOnSurface
import com.example.ui.theme.AgamiOnSurfaceVariant
import com.example.ui.theme.AgamiOutlineVariant
import com.example.ui.theme.AgamiPrimaryContainer
import com.example.ui.theme.AgamiSecondary
import com.example.ui.theme.AgamiSurfaceBright
import com.example.ui.theme.AgamiSurfaceContainer
import com.example.ui.theme.AgamiSurfaceContainerHighest
import com.example.ui.theme.AgamiTertiary
import com.example.ui.theme.FabGradientEnd
import com.example.ui.theme.FabGradientMid
import com.example.ui.theme.FabGradientStart
import com.example.ui.theme.IconLavenderBottom
import com.example.ui.theme.IconMintBottom
import com.example.ui.theme.IconMintTop
import com.example.ui.theme.IconPeachBottom
import com.example.ui.theme.IconPeachTop
import com.example.ui.theme.IconSkyBottom
import com.example.ui.theme.IconSkyTop
import com.example.ui.theme.NoteMint
import com.example.ui.theme.QuadrantNotUrgentImportant

@Composable
fun BudgetScreen(
    budgets: List<MonthlyBudget>,
    selectedIndex: Int,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onQuickSpend: (MonthlyBudget, Int) -> Unit,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeIndex = if (budgets.isEmpty()) 0 else selectedIndex.coerceIn(0, budgets.lastIndex)
    val budget = budgets.getOrNull(safeIndex) ?: MonthlyBudget()
    val income = budget.takeHome.coerceAtLeast(1)
    val left = (budget.takeHome - budget.spent - budget.saved).coerceAtLeast(0)
    val spentPct = ((budget.spent.toFloat() / income) * 100f).toInt().coerceIn(0, 100)
    val savedPct = ((budget.saved.toFloat() / income) * 100f).toInt().coerceIn(0, 100 - spentPct)
    val leftPct = ((left.toFloat() / income) * 100f).toInt().coerceIn(0, 100)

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
                        text = "Budget",
                        style = MaterialTheme.typography.headlineLarge,
                        color = AgamiOnSurface
                    )
                    Text(
                        text = "Monthly plan & spending",
                        style = MaterialTheme.typography.labelMedium,
                        color = AgamiOnSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .testTag("budget_groceries_button")
                            .clickable(role = Role.Button) { onNavigate(AgamiRoutes.GROCERIES) },
                        contentAlignment = Alignment.Center
                    ) {
                        GlassRowSurface(
                            shape = CircleShape,
                            containerColor = AgamiSurfaceBright.copy(alpha = 0.80f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ShoppingBasket,
                                    contentDescription = "Groceries",
                                    tint = AgamiTertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Groceries",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AgamiOnSurface
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clip(CircleShape)
                            .testTag("budget_edit_fab")
                            .clickable(role = Role.Button) { onNavigate(AgamiRoutes.EDIT_BUDGET) },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .shadow(8.dp, CircleShape, ambientColor = FabGradientMid.copy(alpha = 0.42f))
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(FabGradientStart, FabGradientMid, FabGradientEnd))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Edit budget",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Month Selector
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
                contentPadding = PaddingValues(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TopCircleActionButton(
                        icon = Icons.Filled.ChevronLeft,
                        contentDescription = "Previous month",
                        onClick = onPrevMonth,
                        testTag = "budget_prev_month",
                        visualSize = 34.dp
                    )
                    Text(
                        text = budget.monthLabel,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AgamiPrimaryContainer
                    )
                    TopCircleActionButton(
                        icon = Icons.Filled.ChevronRight,
                        contentDescription = "Next month",
                        onClick = onNextMonth,
                        testTag = "budget_next_month",
                        visualSize = 34.dp
                    )
                }
            }
        }

        // Summary Glass Card with Segmented Bar
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Text(
                            text = "Left this month",
                            style = MaterialTheme.typography.labelMedium,
                            color = AgamiOnSurfaceVariant
                        )
                        Text(
                            text = "₹${formatInr(left)}",
                            style = MaterialTheme.typography.displayLarge,
                            color = AgamiOnSurface
                        )
                    }
                    GlassRowSurface(shape = CircleShape, containerColor = NoteMint) {
                        Text(
                            text = "$leftPct% left",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = QuadrantNotUrgentImportant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Segmented Allocation Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(AgamiSurfaceContainer)
                ) {
                    if (spentPct > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(spentPct.toFloat())
                                .background(AgamiPrimaryContainer)
                        )
                    }
                    if (savedPct > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(savedPct.toFloat())
                                .background(QuadrantNotUrgentImportant)
                        )
                    }
                    val remWeight = (100 - spentPct - savedPct).coerceAtLeast(1)
                    if (spentPct + savedPct < 100) {
                        Spacer(modifier = Modifier.weight(remWeight.toFloat()))
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LegendDot("Spent $spentPct%", AgamiPrimaryContainer)
                    LegendDot("Saved $savedPct%", QuadrantNotUrgentImportant)
                    LegendDot("Remaining", AgamiSurfaceContainerHighest)
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 3-Column Metrics
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassRowSurface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(role = Role.Button) { onNavigate(AgamiRoutes.EDIT_BUDGET) },
                        shape = RoundedCornerShape(16.dp),
                        containerColor = AgamiSurfaceBright.copy(alpha = 0.84f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Take-home",
                                style = MaterialTheme.typography.labelSmall,
                                color = AgamiOnSurfaceVariant
                            )
                            Text(
                                text = "₹${formatInr(budget.takeHome)}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = AgamiOnSurface,
                                maxLines = 1
                            )
                        }
                    }

                    GlassRowSurface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        containerColor = AgamiSurfaceBright.copy(alpha = 0.84f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Spent",
                                style = MaterialTheme.typography.labelSmall,
                                color = AgamiOnSurfaceVariant
                            )
                            Text(
                                text = "₹${formatInr(budget.spent)}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = AgamiSecondary,
                                maxLines = 1
                            )
                        }
                    }

                    GlassRowSurface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        containerColor = AgamiSurfaceBright.copy(alpha = 0.84f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Saved",
                                style = MaterialTheme.typography.labelSmall,
                                color = AgamiOnSurfaceVariant
                            )
                            Text(
                                text = "₹${formatInr(budget.saved)}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = QuadrantNotUrgentImportant,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = AgamiOutlineVariant.copy(alpha = 0.4f))
                Spacer(modifier = Modifier.height(8.dp))

                // 1-Tap Quick Expense Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Quick log",
                        style = MaterialTheme.typography.labelSmall,
                        color = AgamiOnSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(100, 250, 500).forEach { amount ->
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .testTag("budget_quick_spend_$amount")
                                    .clickable(role = Role.Button) { onQuickSpend(budget, amount) },
                                contentAlignment = Alignment.Center
                            ) {
                                GlassRowSurface(
                                    shape = CircleShape,
                                    containerColor = AgamiSurfaceBright.copy(alpha = 0.88f)
                                ) {
                                    Text(
                                        text = "+₹$amount",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (amount == 500) AgamiSecondary else AgamiOnSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Categories Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Categories",
                    style = MaterialTheme.typography.titleLarge,
                    color = AgamiOnSurface
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { onNavigate(AgamiRoutes.EDIT_BUDGET) }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Edit plan",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = AgamiPrimaryContainer
                    )
                }
            }
        }

        // Spending Categories Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    budget.categories.forEach { category ->
                        BudgetCategoryRow(
                            category = category,
                            onClick = { onNavigate(AgamiRoutes.EDIT_BUDGET) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = AgamiOnSurfaceVariant
        )
    }
}

@Composable
private fun BudgetCategoryRow(
    category: BudgetCategoryEntry,
    onClick: () -> Unit
) {
    val overLimit = category.limit > 0 && category.spent > category.limit
    val progress = if (category.limit > 0) {
        (category.spent.toFloat() / category.limit.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val (icon, tint, topCol, botCol, barCol) = when (category.iconKey) {
        "GROCERIES" -> CategoryStyle(
            Icons.Filled.ShoppingBasket,
            QuadrantNotUrgentImportant,
            IconMintTop,
            IconMintBottom,
            if (overLimit) AgamiSecondary else QuadrantNotUrgentImportant
        )
        "TRANSPORT" -> CategoryStyle(
            Icons.Filled.DirectionsCar,
            AgamiSecondary,
            IconPeachTop,
            IconPeachBottom,
            if (overLimit) AgamiSecondary else AgamiPrimaryContainer
        )
        "UTILITIES" -> CategoryStyle(
            Icons.Filled.Bolt,
            AgamiPrimaryContainer,
            Color.White,
            IconLavenderBottom,
            if (overLimit) AgamiSecondary else AgamiPrimaryContainer
        )
        else -> CategoryStyle(
            Icons.Filled.Home,
            AgamiPrimaryContainer,
            IconSkyTop,
            IconSkyBottom,
            if (overLimit) AgamiSecondary else AgamiPrimaryContainer
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon3dOrb(
                    icon = icon,
                    tint = tint,
                    topColor = topCol,
                    bottomColor = botCol,
                    contentDescription = category.name,
                    size = 34.dp,
                    iconSize = 18.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = category.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AgamiOnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = category.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (overLimit) AgamiSecondary else AgamiOnSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "₹${formatInr(category.spent)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (overLimit) AgamiSecondary else AgamiOnSurface
                )
                Text(
                    text = "of ₹${formatInr(category.limit)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AgamiOnSurfaceVariant
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(AgamiSurfaceContainer)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(barCol)
            )
        }
    }
}

private data class CategoryStyle(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val tint: Color,
    val topCol: Color,
    val botCol: Color,
    val barCol: Color
)
