package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.BudgetCategoryEntry
import com.example.data.GroceryItem
import com.example.data.MonthlyBudget
import com.example.data.formatInr
import com.example.ui.components.BackCircleButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassRowSurface
import com.example.ui.components.Icon3dOrb
import com.example.ui.components.PrimaryCta3dButton
import com.example.ui.theme.AgamiError
import com.example.ui.theme.AgamiOnSurface
import com.example.ui.theme.AgamiOnSurfaceVariant
import com.example.ui.theme.AgamiPrimaryContainer
import com.example.ui.theme.AgamiSecondary
import com.example.ui.theme.AgamiSurfaceBright
import com.example.ui.theme.AgamiTertiary
import com.example.ui.theme.IconSandBottom
import com.example.ui.theme.IconSandTop
import com.example.ui.theme.NoteLavender
import com.example.ui.theme.NoteMint

@Composable
fun EditBudgetScreen(
    budget: MonthlyBudget?,
    onQuickLogExpense: (MonthlyBudget, Int, String?) -> Unit,
    onUpdateBudget: (MonthlyBudget, Int, Int, Int, List<BudgetCategoryEntry>) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    if (budget == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(16.dp)
        ) {
            BackCircleButton(contentDescription = "Back", onClick = onBack)
            Spacer(modifier = Modifier.height(16.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Loading monthly budget...", style = MaterialTheme.typography.bodyLarge)
            }
        }
        return
    }

    var selectedCatId by remember(budget.id) {
        mutableStateOf(budget.categories.firstOrNull { it.id == "groceries" }?.id ?: budget.categories.firstOrNull()?.id)
    }
    var expenseAmountText by remember { mutableStateOf("") }

    var takeHomeText by remember(budget.id, budget.takeHome) { mutableStateOf(budget.takeHome.toString()) }
    var savedText by remember(budget.id, budget.saved) { mutableStateOf(budget.saved.toString()) }
    var spentText by remember(budget.id, budget.spent) { mutableStateOf(budget.spent.toString()) }
    val editableLimits = remember(budget.id, budget.categories) {
        mutableStateListOf<String>().apply {
            addAll(budget.categories.map { it.limit.toString() })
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BackCircleButton(
                    contentDescription = "Back to Budget",
                    onClick = onBack,
                    testTag = "edit_budget_back_button"
                )
                Column {
                    Text(
                        text = budget.monthLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = AgamiOnSurfaceVariant
                    )
                    Text(
                        text = "Plan & Log Expense",
                        style = MaterialTheme.typography.headlineLarge,
                        color = AgamiOnSurface
                    )
                }
            }
        }

        // Quick Log Expense Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = NoteLavender.copy(alpha = 0.80f)
            ) {
                Text(
                    text = "Quick log expense",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = AgamiOnSurface
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    budget.categories.forEach { cat ->
                        val active = cat.id == selectedCatId
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(role = Role.RadioButton) { selectedCatId = cat.id },
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (active) AgamiPrimaryContainer else AgamiSurfaceBright.copy(alpha = 0.90f),
                                border = BorderStroke(1.dp, AgamiSurfaceBright)
                            ) {
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) Color.White else AgamiOnSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassRowSurface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "₹",
                                style = MaterialTheme.typography.titleMedium,
                                color = AgamiPrimaryContainer
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (expenseAmountText.isEmpty()) {
                                    Text(
                                        text = "Amount",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = AgamiOnSurfaceVariant
                                    )
                                }
                                BasicTextField(
                                    value = expenseAmountText,
                                    onValueChange = { v -> expenseAmountText = v.filter { it.isDigit() } },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = AgamiOnSurface),
                                    cursorBrush = SolidColor(AgamiPrimaryContainer),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("expense_amount_input")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .testTag("log_expense_button")
                            .clickable(role = Role.Button) {
                                val amt = expenseAmountText.toIntOrNull() ?: 0
                                if (amt > 0) {
                                    onQuickLogExpense(budget, amt, selectedCatId)
                                    expenseAmountText = ""
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(shape = CircleShape, color = AgamiSecondary) {
                            Text(
                                text = "Log ₹",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(150, 500, 1200).forEach { preset ->
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(role = Role.Button) {
                                    onQuickLogExpense(budget, preset, selectedCatId)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            GlassRowSurface(shape = CircleShape) {
                                Text(
                                    text = "+ ₹$preset",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = AgamiPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Monthly Plan Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Monthly plan",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = AgamiOnSurface
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BudgetNumberField(
                        label = "Take-home ₹",
                        value = takeHomeText,
                        onValueChange = { takeHomeText = it.filter { ch -> ch.isDigit() } },
                        modifier = Modifier.weight(1f)
                    )
                    BudgetNumberField(
                        label = "Saved ₹",
                        value = savedText,
                        onValueChange = { savedText = it.filter { ch -> ch.isDigit() } },
                        modifier = Modifier.weight(1f)
                    )
                    BudgetNumberField(
                        label = "Spent ₹",
                        value = spentText,
                        onValueChange = { spentText = it.filter { ch -> ch.isDigit() } },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Category limits",
                    style = MaterialTheme.typography.labelMedium,
                    color = AgamiOnSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    budget.categories.forEachIndexed { idx, cat ->
                        val limitVal = editableLimits.getOrElse(idx) { cat.limit.toString() }
                        GlassRowSurface(shape = RoundedCornerShape(14.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = AgamiOnSurface
                                    )
                                    Text(
                                        text = "Spent ₹${formatInr(cat.spent)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AgamiOnSurfaceVariant
                                    )
                                }
                                GlassRowSurface(
                                    modifier = Modifier.width(110.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    containerColor = AgamiSurfaceBright
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("₹", style = MaterialTheme.typography.labelMedium, color = AgamiOnSurfaceVariant)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        BasicTextField(
                                            value = limitVal,
                                            onValueChange = { next ->
                                                if (idx < editableLimits.size) {
                                                    editableLimits[idx] = next.filter { ch -> ch.isDigit() }
                                                }
                                            },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            textStyle = MaterialTheme.typography.labelLarge.copy(color = AgamiOnSurface),
                                            cursorBrush = SolidColor(AgamiPrimaryContainer),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                PrimaryCta3dButton(
                    text = "Save monthly plan",
                    testTag = "save_budget_plan_button",
                    onClick = {
                        val updatedCats = budget.categories.mapIndexed { idx, cat ->
                            val newLimit = editableLimits.getOrNull(idx)?.toIntOrNull() ?: cat.limit
                            val diff = newLimit - cat.spent
                            val sub = if (cat.id == "rent") cat.subtitle
                            else if (diff >= 0) "₹${formatInr(diff)} left"
                            else "₹${formatInr(-diff)} over plan"
                            cat.copy(limit = newLimit, subtitle = sub)
                        }
                        onUpdateBudget(
                            budget,
                            takeHomeText.toIntOrNull() ?: budget.takeHome,
                            spentText.toIntOrNull() ?: budget.spent,
                            savedText.toIntOrNull() ?: budget.saved,
                            updatedCats
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun BudgetNumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = AgamiOnSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        GlassRowSurface(shape = RoundedCornerShape(12.dp)) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = MaterialTheme.typography.labelLarge.copy(color = AgamiOnSurface),
                cursorBrush = SolidColor(AgamiPrimaryContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
fun GroceryPricesScreen(
    groceries: List<GroceryItem>,
    onAddGrocery: (name: String, unit: String, price: Int, store: String) -> Unit,
    onDeleteGrocery: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var searchQuery by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("1 kg") }
    var priceText by remember { mutableStateOf("") }
    var store by remember { mutableStateOf("") }

    val filtered = remember(groceries, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) groceries
        else groceries.filter {
            it.name.contains(q, ignoreCase = true) || it.store.contains(q, ignoreCase = true)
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
                        testTag = "groceries_back_button"
                    )
                    Column {
                        Text(
                            text = "Finance",
                            style = MaterialTheme.typography.labelMedium,
                            color = AgamiOnSurfaceVariant
                        )
                        Text(
                            text = "Grocery Prices",
                            style = MaterialTheme.typography.headlineLarge,
                            color = AgamiOnSurface
                        )
                    }
                }
                GlassRowSurface(shape = CircleShape, containerColor = NoteMint) {
                    Text(
                        text = "${groceries.size} items",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AgamiOnSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Search
        item {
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
                                text = "Search item or store...",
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

        // Log New Grocery Price
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Log new price",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = AgamiOnSurface
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassRowSurface(modifier = Modifier.weight(1.5f), shape = RoundedCornerShape(14.dp)) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            if (name.isEmpty()) {
                                Text("Item name", style = MaterialTheme.typography.bodyMedium, color = AgamiOnSurfaceVariant)
                            }
                            BasicTextField(
                                value = name,
                                onValueChange = { name = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = AgamiOnSurface),
                                cursorBrush = SolidColor(AgamiPrimaryContainer),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("grocery_name_input")
                            )
                        }
                    }
                    GlassRowSurface(modifier = Modifier.weight(0.8f), shape = RoundedCornerShape(14.dp)) {
                        Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
                            BasicTextField(
                                value = unit,
                                onValueChange = { unit = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = AgamiOnSurface),
                                cursorBrush = SolidColor(AgamiPrimaryContainer),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassRowSurface(modifier = Modifier.weight(0.8f), shape = RoundedCornerShape(14.dp)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("₹", style = MaterialTheme.typography.bodyMedium, color = AgamiPrimaryContainer)
                            Spacer(modifier = Modifier.width(4.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (priceText.isEmpty()) {
                                    Text("Price", style = MaterialTheme.typography.bodyMedium, color = AgamiOnSurfaceVariant)
                                }
                                BasicTextField(
                                    value = priceText,
                                    onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = AgamiOnSurface),
                                    cursorBrush = SolidColor(AgamiPrimaryContainer),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("grocery_price_input")
                                )
                            }
                        }
                    }
                    GlassRowSurface(modifier = Modifier.weight(1.2f), shape = RoundedCornerShape(14.dp)) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            if (store.isEmpty()) {
                                Text("Store", style = MaterialTheme.typography.bodyMedium, color = AgamiOnSurfaceVariant)
                            }
                            BasicTextField(
                                value = store,
                                onValueChange = { store = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = AgamiOnSurface),
                                cursorBrush = SolidColor(AgamiPrimaryContainer),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .testTag("add_grocery_button")
                            .clickable(enabled = name.isNotBlank(), role = Role.Button) {
                                if (name.isNotBlank()) {
                                    onAddGrocery(
                                        name.trim(),
                                        unit.ifBlank { "1 pc" },
                                        priceText.toIntOrNull() ?: 0,
                                        store.trim()
                                    )
                                    name = ""
                                    priceText = ""
                                    store = ""
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (name.isNotBlank()) AgamiPrimaryContainer else AgamiSurfaceBright
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Add grocery item",
                                tint = if (name.isNotBlank()) Color.White else AgamiOnSurfaceVariant,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        items(filtered, key = { it.id }) { item ->
            GlassRowSurface(shape = RoundedCornerShape(18.dp)) {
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
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon3dOrb(
                            icon = Icons.Filled.ShoppingBasket,
                            tint = AgamiTertiary,
                            topColor = IconSandTop,
                            bottomColor = IconSandBottom,
                            contentDescription = item.name,
                            size = 36.dp,
                            iconSize = 18.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = AgamiOnSurface
                            )
                            Text(
                                text = listOf(item.unit, item.store).filter { it.isNotBlank() }.joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = AgamiOnSurfaceVariant
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "₹${formatInr(item.price)}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = AgamiPrimaryContainer
                        )
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(role = Role.Button) { onDeleteGrocery(item.id) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Delete ${item.name}",
                                tint = AgamiError,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
