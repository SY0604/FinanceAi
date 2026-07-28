package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CategoryEntity
import com.example.data.TransactionEntity
import com.example.viewmodel.FinanceViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(viewModel: FinanceViewModel) {
    val categories by viewModel.allCategories.collectAsState()
    val transactions by viewModel.filteredTransactions.collectAsState()
    val currencySymbol by viewModel.userCurrencySymbol.collectAsState()

    val filterCategory by viewModel.filterCategory.collectAsState()
    val filterType by viewModel.filterType.collectAsState()
    val filterPeriod by viewModel.filterPeriod.collectAsState()

    // Group transactions by date string (Today, Yesterday, or formatted date)
    val groupedTransactions = remember(transactions) {
        transactions.groupBy { getDayStringFromTimestamp(it.dateTimestamp) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text(
                            text = "HISTORY LOGS",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "История транзакций", 
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.titleLarge
                        ) 
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Horizontal scrollable Filter row 1: Period
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val periods = listOf(
                    "ALL" to "За всё время",
                    "WEEK" to "Неделя",
                    "MONTH" to "Месяц",
                    "YEAR" to "Год"
                )
                items(periods) { (key, label) ->
                    val isSelected = filterPeriod == key
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.filterPeriod.value = key },
                        label = { Text(label) }
                    )
                }
            }

            // Horizontal scrollable Filter row 2: Type
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val types = listOf(
                    null to "Все типы",
                    "EXPENSE" to "Расходы",
                    "INCOME" to "Доходы"
                )
                items(types) { (key, label) ->
                    val isSelected = filterType == key
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.filterType.value = key },
                        label = { Text(label) }
                    )
                }
            }

            // Horizontal scrollable Filter row 3: Categories
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                item {
                    val isSelected = filterCategory == null
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.filterCategory.value = null },
                        label = { Text("Все категории") }
                    )
                }
                items(categories) { cat ->
                    val isSelected = filterCategory == cat.id
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.filterCategory.value = cat.id },
                        label = { Text(cat.name) },
                        leadingIcon = {
                            Icon(
                                getIconByName(cat.iconName),
                                contentDescription = null,
                                tint = Color.parseHex(cat.colorHex),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            if (groupedTransactions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.HistoryToggleOff,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            "Транзакций не найдено",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "Попробуйте изменить параметры фильтрации.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("history_list"),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    groupedTransactions.forEach { (dateStr, txs) ->
                        // Header for each group
                        item {
                            Text(
                                text = dateStr,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }

                        items(txs, key = { it.id }) { tx ->
                            val category = categories.find { it.id == tx.categoryId }
                            TransactionListItem(
                                transaction = tx,
                                category = category,
                                onDelete = { viewModel.deleteTransaction(tx) },
                                currencySymbol = currencySymbol
                            )
                        }

                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
    }
}

// --- UTILS ---

fun getDayStringFromTimestamp(timestamp: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val today = sdf.format(Date())
    val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val yesterday = sdf.format(cal.time)

    val dateStr = sdf.format(Date(timestamp))
    return when (dateStr) {
        today -> "Сегодня"
        yesterday -> "Вчера"
        else -> {
            val format = SimpleDateFormat("d MMMM yyyy", Locale("ru"))
            format.format(Date(timestamp))
        }
    }
}
