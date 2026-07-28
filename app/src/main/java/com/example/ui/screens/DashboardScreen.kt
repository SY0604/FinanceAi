package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CategoryEntity
import com.example.data.TransactionEntity
import com.example.viewmodel.FinanceViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: FinanceViewModel,
    onNavigateToAddTransaction: () -> Unit,
    onNavigateToBudget: () -> Unit
) {
    val selectedMonth by viewModel.selectedMonth.collectAsState()
    val categories by viewModel.allCategories.collectAsState()
    val transactions by viewModel.activeMonthTransactions.collectAsState()
    val limits by viewModel.currentBudgetLimits.collectAsState()
    val budget by viewModel.currentMonthlyBudget.collectAsState()
    val currencySymbol by viewModel.userCurrencySymbol.collectAsState()

    val totalIncome = budget?.totalIncome ?: 0.0
    val totalExpense = transactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }
    val actualIncome = transactions.filter { it.type == "INCOME" }.sumOf { it.amount }
    val remaining = (if (totalIncome > 0) totalIncome else actualIncome) - totalExpense

    val recentTransactions = remember(transactions) {
        transactions.take(5)
    }

    val savingsCategory = categories.find { it.name.trim().lowercase() == "накопления" }
    var totalOtherOverspending = 0.0
    for (limit in limits) {
        if (savingsCategory != null && limit.categoryId == savingsCategory.id) continue
        val spent = transactions.filter { it.categoryId == limit.categoryId && it.type == "EXPENSE" }.sumOf { it.amount }
        val limitAmt = limit.limitAmount
        if (spent > limitAmt) {
            totalOtherOverspending += (spent - limitAmt)
        }
    }

    val savingsLimitEntity = limits.find { savingsCategory != null && it.categoryId == savingsCategory.id }
    val originalSavingsLimit = savingsLimitEntity?.limitAmount ?: 0.0
    val dynamicSavingsLimit = maxOf(0.0, originalSavingsLimit - totalOtherOverspending)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text(
                            text = "WALLET DASHBOARD",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Finance AI", 
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.titleLarge
                        ) 
                    }
                },
                actions = {
                    MonthSelector(
                        selectedMonth = selectedMonth,
                        onMonthSelected = { viewModel.selectMonth(it) }
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToAddTransaction,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_transaction_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Добавить транзакцию")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            // Balance Summary Card
            item {
                BalanceCard(
                    totalIncome = if (totalIncome > 0) totalIncome else actualIncome,
                    totalExpense = totalExpense,
                    remaining = remaining,
                    isPlannedIncome = totalIncome > 0,
                    currencySymbol = currencySymbol
                )
            }

            // Budget Limits Header
            if (limits.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "CATEGORY LIMITS",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Лимиты бюджета",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        TextButton(onClick = onNavigateToBudget) {
                            Text("Изменить")
                        }
                    }
                }

                // Dynamic Savings Buffer Card
                if (savingsCategory != null && savingsLimitEntity != null) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (totalOtherOverspending > 0) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
                                else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.12f)
                            ),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                1.dp,
                                if (totalOtherOverspending > 0) MaterialTheme.colorScheme.error.copy(alpha = 0.3f)
                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Savings,
                                        contentDescription = null,
                                        tint = if (totalOtherOverspending > 0) MaterialTheme.colorScheme.error
                                        else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Буфер Накоплений",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (totalOtherOverspending > 0) MaterialTheme.colorScheme.onErrorContainer
                                        else MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (totalOtherOverspending > 0) {
                                        "Внимание: Другие категории превысили свой лимит на сумму ${formatCurrency(totalOtherOverspending, currencySymbol)}. Из накоплений временно изъята эта сумма для покрытия дефицита. Текущий динамический резерв: ${formatCurrency(dynamicSavingsLimit, currencySymbol)}."
                                    } else {
                                        "Все категории укладываются в бюджет! Ваш фиксированный резерв в безопасности: ${formatCurrency(originalSavingsLimit, currencySymbol)}."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 20.sp
                                )
                                
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = { viewModel.transferRemainingToSavings() },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.TrendingUp,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Перенести остатки бюджета в Накопления", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // List of budget progress bars
                items(limits) { limit ->
                    val category = categories.find { it.id == limit.categoryId }
                    if (category != null) {
                        val spent = transactions
                            .filter { it.categoryId == category.id && it.type == "EXPENSE" }
                            .sumOf { it.amount }
                        val isSavings = category.id == savingsCategory?.id
                        val displayedLimit = if (isSavings) dynamicSavingsLimit else limit.limitAmount
                        BudgetProgressItem(
                            category = category,
                            spent = spent,
                            limit = displayedLimit,
                            currencySymbol = currencySymbol
                        )
                    }
                }
            } else {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToBudget() },
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.PieChart, 
                                contentDescription = null, 
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Бюджет не настроен",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                "Нажмите здесь, чтобы задать доход и лимиты расходов по категориям.",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Recent Transactions Header
            item {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    Text(
                        text = "RECENT ACTIVITY",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Последние транзакции",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }

            if (recentTransactions.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Нет транзакций в этом месяце. Нажмите + для добавления.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                items(recentTransactions, key = { it.id }) { tx ->
                    val category = categories.find { it.id == tx.categoryId }
                    TransactionListItem(
                        transaction = tx,
                        category = category,
                        onDelete = { viewModel.deleteTransaction(tx) },
                        currencySymbol = currencySymbol
                    )
                }
            }
        }
    }
}

@Composable
fun BalanceCard(
    totalIncome: Double,
    totalExpense: Double,
    remaining: Double,
    isPlannedIncome: Boolean,
    currencySymbol: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary
        )
    ) {
        Column(
            modifier = Modifier.padding(24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = "ОСТАТОК НА МЕСЯЦ",
                        color = Color.White.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = formatCurrency(remaining, currencySymbol),
                        color = Color.White,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .background(
                            color = Color.White.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(50)
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (remaining >= 0) "SAFE TO SPEND" else "OVER SPENT",
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
            }

            HorizontalDivider(
                color = Color.White.copy(alpha = 0.2f),
                modifier = Modifier.padding(vertical = 16.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = if (isPlannedIncome) "ПЛАНОВЫЙ ДОХОД" else "ФАКТИЧЕСКИЙ ДОХОД",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = formatCurrency(totalIncome, currencySymbol),
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "ПОТРАЧЕНО",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = formatCurrency(totalExpense, currencySymbol),
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun BudgetProgressItem(
    category: CategoryEntity,
    spent: Double,
    limit: Double,
    currencySymbol: String
) {
    val progress = if (limit > 0) (spent / limit).toFloat() else 0f
    val progressColor = when {
        progress >= 1.0f -> Color(0xFFEF4444) // Red-500
        progress >= 0.85f -> Color(0xFFF59E0B) // Amber-500
        else -> Color(0xFF10B981) // Emerald-500
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(
                                color = Color.parseHex(category.colorHex).copy(alpha = 0.12f),
                                shape = RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = getIconByName(category.iconName),
                            contentDescription = null,
                            tint = Color.parseHex(category.colorHex),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = category.name,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${((progress * 100).toInt()).coerceAtMost(100)}% использовано",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${formatCurrency(spent, currencySymbol)} из ${formatCurrency(limit, currencySymbol)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (spent > limit) {
                        Text(
                            text = "Превышение на ${formatCurrency(spent - limit, currencySymbol)}",
                            color = Color(0xFFEF4444),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { progress.coerceAtMost(1.0f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = progressColor,
                trackColor = progressColor.copy(alpha = 0.15f)
            )
        }
    }
}

@Composable
fun TransactionListItem(
    transaction: TransactionEntity,
    category: CategoryEntity?,
    onDelete: () -> Unit,
    currencySymbol: String
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("transaction_item_${transaction.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            color = category?.let { Color.parseHex(it.colorHex).copy(alpha = 0.12f) } ?: MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = getIconByName(category?.iconName ?: "help"),
                        contentDescription = null,
                        tint = category?.let { Color.parseHex(it.colorHex) } ?: MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = category?.name ?: "Без категории",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = transaction.note ?: formatTimestampDate(transaction.dateTimestamp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                val isIncome = transaction.type == "INCOME"
                val prefix = if (isIncome) "+" else "-"
                val textColor = if (isIncome) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurface

                Text(
                    text = "$prefix${formatCurrency(transaction.amount, currencySymbol)}",
                    fontWeight = FontWeight.ExtraBold,
                    color = textColor,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(end = 4.dp)
                )

                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Удалить",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun MonthSelector(
    selectedMonth: String,
    onMonthSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val months = remember {
        val list = mutableListOf<String>()
        val cal = Calendar.getInstance()
        val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
        for (i in 0..11) {
            list.add(sdf.format(cal.time))
            cal.add(Calendar.MONTH, -1)
        }
        list
    }

    Box {
        TextButton(
            onClick = { expanded = true },
            modifier = Modifier.testTag("month_selector_button")
        ) {
            Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = formatMonthDisplay(selectedMonth),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelLarge
            )
            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            months.forEach { month ->
                DropdownMenuItem(
                    text = { Text(formatMonthDisplay(month)) },
                    onClick = {
                        onMonthSelected(month)
                        expanded = false
                    }
                )
            }
        }
    }
}

// --- UTILS ---

fun Color.Companion.parseHex(hex: String): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (e: Exception) {
        Color.Gray
    }
}

fun formatCurrency(amount: Double, symbol: String = "₸"): String {
    val format = NumberFormat.getNumberInstance(Locale("ru", "RU"))
    format.maximumFractionDigits = 0
    return "${format.format(amount)} $symbol"
}

fun formatMonthDisplay(monthKey: String): String {
    return try {
        val sdfParse = SimpleDateFormat("yyyy-MM", Locale.US)
        val date = sdfParse.parse(monthKey) ?: return monthKey
        val sdfFormat = SimpleDateFormat("LLLL yyyy", Locale("ru"))
        sdfFormat.format(date).replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale("ru")) else it.toString() }
    } catch (e: Exception) {
        monthKey
    }
}

fun formatTimestampDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("d MMMM yyyy, HH:mm", Locale("ru"))
    return sdf.format(Date(timestamp))
}

fun getIconByName(name: String): ImageVector {
    return when (name) {
        "restaurant" -> Icons.Default.Restaurant
        "directions_car" -> Icons.Default.DirectionsCar
        "home" -> Icons.Default.Home
        "electrical_services" -> Icons.Default.ElectricalServices
        "sports_esports" -> Icons.Default.SportsEsports
        "medical_services" -> Icons.Default.MedicalServices
        "subscriptions" -> Icons.Default.Subscriptions
        "checkroom" -> Icons.Default.Checkroom
        "school" -> Icons.Default.School
        "category" -> Icons.Default.Category
        "payments" -> Icons.Default.Payments
        "work" -> Icons.Default.Work
        "account_balance_wallet" -> Icons.Default.AccountBalanceWallet
        "trending_up" -> Icons.Default.TrendingUp
        "trending_down" -> Icons.Default.TrendingDown
        "calendar_today" -> Icons.Default.CalendarToday
        "mic" -> Icons.Default.Mic
        "keyboard" -> Icons.Default.Keyboard
        "savings" -> Icons.Default.Savings
        else -> Icons.Default.Help
    }
}
