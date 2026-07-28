package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CategoryEntity
import com.example.viewmodel.AiBudgetState
import com.example.viewmodel.FinanceViewModel
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetScreen(viewModel: FinanceViewModel) {
    val selectedMonth by viewModel.selectedMonth.collectAsState()
    val categories by viewModel.allCategories.collectAsState()
    val limits by viewModel.currentBudgetLimits.collectAsState()
    val budget by viewModel.currentMonthlyBudget.collectAsState()
    val aiBudgetState by viewModel.aiBudgetState.collectAsState()
    val currencySymbol by viewModel.userCurrencySymbol.collectAsState()

    var totalIncomeInput by remember(budget) {
        mutableStateOf(budget?.totalIncome?.toInt()?.toString() ?: "")
    }

    val expenseCategories = remember(categories) {
        categories.filter { !it.isIncome }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text(
                            text = "BUDGET PLANNING",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Планирование бюджета", 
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
                }
            )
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
            // Income Setup Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "Месячный доход",
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = totalIncomeInput,
                                onValueChange = { totalIncomeInput = it },
                                label = { Text("Ожидаемый доход") },
                                prefix = { Text("₽ ") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("budget_income_input"),
                                shape = RoundedCornerShape(12.dp)
                                )

                            Button(
                                onClick = {
                                    val income = totalIncomeInput.toDoubleOrNull() ?: 0.0
                                    if (income >= 0) {
                                        viewModel.updateMonthlyBudget(income)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(56.dp)
                                    .testTag("save_income_button")
                            ) {
                                Icon(Icons.Default.Save, contentDescription = "Сохранить")
                            }
                        }
                    }
                }
            }

            // AI Suggest Budget Card
            item {
                val plannedIncome = budget?.totalIncome ?: 0.0
                if (plannedIncome > 0) {
                    when (val state = aiBudgetState) {
                        is AiBudgetState.Idle -> {
                            Button(
                                onClick = { viewModel.suggestBudgetWithAi(plannedIncome) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ai_suggest_budget_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Предложить бюджет через AI")
                            }
                        }
                        is AiBudgetState.Loading -> {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onTertiaryContainer)
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Text("ИИ распределяет лимиты бюджета...", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        is AiBudgetState.Success -> {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        "ИИ подобрал лимиты для вас!",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )

                                    // Render small recap of suggested limits
                                    state.limits.forEach { (catId, amt) ->
                                        val cat = categories.find { it.id == catId }
                                        if (cat != null) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(cat.name, style = MaterialTheme.typography.bodyMedium)
                                                Text(formatCurrency(amt, currencySymbol), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { viewModel.applySuggestedBudget(state.limits) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Применить ИИ-Бюджет")
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.resetAiBudgetState() }
                                        ) {
                                            Text("Отмена")
                                        }
                                    }
                                }
                            }
                        }
                        is AiBudgetState.Error -> {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Ошибка ИИ-Бюджета", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                                    Text(state.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(onClick = { viewModel.resetAiBudgetState() }) {
                                        Text("ОК")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                    ) {
                        Text(
                            "Для использования ИИ-подбора лимитов сначала задайте и сохраните Месячный доход выше.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Category limits title
            item {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    Text(
                        text = "SPENDING LIMITS",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Лимиты расходов по категориям",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }

            // List of expense categories with limit text fields
            items(expenseCategories, key = { it.id }) { category ->
                val currentLimit = limits.find { it.categoryId == category.id }
                CategoryLimitRow(
                    category = category,
                    currentLimitAmount = currentLimit?.limitAmount,
                    onSaveLimit = { amount -> viewModel.updateBudgetLimit(category.id, amount) },
                    onDeleteLimit = { viewModel.removeBudgetLimit(category.id) },
                    currencySymbol = currencySymbol
                )
            }
        }
    }
}

@Composable
fun CategoryLimitRow(
    category: CategoryEntity,
    currentLimitAmount: Double?,
    onSaveLimit: (Double) -> Unit,
    onDeleteLimit: () -> Unit,
    currencySymbol: String
) {
    var limitInput by remember(currentLimitAmount) {
        mutableStateOf(currentLimitAmount?.toInt()?.toString() ?: "")
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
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
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        category.name,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (currentLimitAmount != null) {
                        Text(
                            "Лимит: ${formatCurrency(currentLimitAmount, currencySymbol)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Text(
                            "Без лимита",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = limitInput,
                    onValueChange = { limitInput = it },
                    placeholder = { Text("Лимит") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .width(95.dp)
                        .testTag("limit_input_${category.id}"),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium
                )

                IconButton(
                    onClick = {
                        val amount = limitInput.toDoubleOrNull() ?: 0.0
                        if (amount > 0) {
                            onSaveLimit(amount)
                        }
                    },
                    modifier = Modifier.testTag("save_limit_button_${category.id}")
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = "Сохранить",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                if (currentLimitAmount != null) {
                    IconButton(onClick = {
                        onDeleteLimit()
                        limitInput = ""
                    }) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Удалить лимит",
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    }
}
