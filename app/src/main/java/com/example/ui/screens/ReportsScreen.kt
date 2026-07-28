package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CategoryEntity
import com.example.data.TransactionEntity
import com.example.viewmodel.AiReportState
import com.example.viewmodel.FinanceViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(viewModel: FinanceViewModel) {
    val selectedMonth by viewModel.selectedMonth.collectAsState()
    val categories by viewModel.allCategories.collectAsState()
    val transactions by viewModel.activeMonthTransactions.collectAsState()
    val aiReportState by viewModel.aiReportState.collectAsState()
    val currencySymbol by viewModel.userCurrencySymbol.collectAsState()

    var activeTab by remember { mutableStateOf(1) } // 0 = DAY, 1 = MONTH, 2 = YEAR
    val tabName = remember(activeTab) {
        when (activeTab) {
            0 -> "DAY"
            1 -> "MONTH"
            else -> "YEAR"
        }
    }

    // Auto-generate or reset report when tab changes
    LaunchedEffect(activeTab) {
        viewModel.generateAiReport(tabName)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text(
                            text = "AI ANALYTICS & CHARTS",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "AI-Аналитика & Графики", 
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Period Tabs styled as a sleek Segmented Control
            TabRow(
                selectedTabIndex = activeTab,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
                containerColor = MaterialTheme.colorScheme.surface,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[activeTab]),
                        color = MaterialTheme.colorScheme.primary,
                        height = 3.dp
                    )
                }
            ) {
                Tab(
                    selected = activeTab == 0, 
                    onClick = { activeTab = 0 },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ) {
                    Box(modifier = Modifier.padding(12.dp)) { 
                        Text("День", fontWeight = FontWeight.Bold, fontSize = 13.sp) 
                    }
                }
                Tab(
                    selected = activeTab == 1, 
                    onClick = { activeTab = 1 },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ) {
                    Box(modifier = Modifier.padding(12.dp)) { 
                        Text("Месяц", fontWeight = FontWeight.Bold, fontSize = 13.sp) 
                    }
                }
                Tab(
                    selected = activeTab == 2, 
                    onClick = { activeTab = 2 },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ) {
                    Box(modifier = Modifier.padding(12.dp)) { 
                        Text("Год", fontWeight = FontWeight.Bold, fontSize = 13.sp) 
                    }
                }
            }

            // Visual Charts Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        "Визуализация расходов",
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // Line Chart Trend
                    Text("Тренд расходов по дням", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                    ) {
                        ExpenseTrendChart(transactions = transactions)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Horizontal Breakdown bar chart
                    Text("Распределение по категориям", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                    CategoryBreakdownChart(transactions = transactions, categories = categories, currencySymbol = currencySymbol)
                }
            }

            // AI Report Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                ),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.AutoAwesome, 
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Отчёт AI-Консультанта",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        IconButton(
                            onClick = { viewModel.generateAiReport(tabName) },
                            modifier = Modifier.testTag("regenerate_report_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Обновить отчёт", tint = MaterialTheme.colorScheme.primary)
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))

                    when (val state = aiReportState) {
                        is AiReportState.Loading -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    "ИИ анализирует ваши транзакции...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        is AiReportState.Success -> {
                            Text(
                                text = state.reportText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("ai_report_content")
                            )
                        }
                        is AiReportState.Error -> {
                            Column(modifier = Modifier.padding(vertical = 16.dp)) {
                                Text("Не удалось сгенерировать отчёт", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                                Text(state.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error.copy(alpha = 0.8f))
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(onClick = { viewModel.generateAiReport(tabName) }) {
                                    Text("Попробовать снова")
                                }
                            }
                        }
                        else -> {}
                    }
                }
            }
        }
    }
}

@Composable
fun ExpenseTrendChart(transactions: List<TransactionEntity>) {
    val expenses = remember(transactions) {
        transactions.filter { it.type == "EXPENSE" }
    }

    if (expenses.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("Нет расходов в этом месяце", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    // Map each day's total expense
    val calendar = Calendar.getInstance()
    val dailyMap = remember(expenses) {
        val map = mutableMapOf<Int, Double>()
        for (tx in expenses) {
            calendar.timeInMillis = tx.dateTimestamp
            val day = calendar.get(Calendar.DAY_OF_MONTH)
            map[day] = (map[day] ?: 0.0) + tx.amount
        }
        map.toSortedMap()
    }

    val daysList = dailyMap.keys.toList()
    val spentList = dailyMap.values.toList()

    val maxSpent = spentList.maxOrNull() ?: 1.0
    val daysCount = daysList.size

    val primaryColor = MaterialTheme.colorScheme.primary

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
            .padding(8.dp)
    ) {
        val width = size.width
        val height = size.height

        // Draw grid lines
        val gridCount = 4
        for (i in 0..gridCount) {
            val y = (height / gridCount) * i
            drawLine(
                color = Color.LightGray.copy(alpha = 0.3f),
                start = Offset(0f, y),
                end = Offset(width, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        if (daysCount < 2) {
            // Draw single point bar
            val x = width / 2
            val y = height - ((spentList.firstOrNull() ?: 0.0) / maxSpent * height).toFloat()
            drawLine(
                color = primaryColor,
                start = Offset(x, height),
                end = Offset(x, y),
                strokeWidth = 8.dp.toPx(),
                cap = StrokeCap.Round
            )
            return@Canvas
        }

        // Draw spline curve
        val path = Path()
        val areaPath = Path()

        val stepX = width / (daysCount - 1)

        for (i in 0 until daysCount) {
            val x = stepX * i
            val ratioY = (spentList[i] / maxSpent).toFloat()
            val y = height - (ratioY * height * 0.8f) // reserve 20% top spacing

            if (i == 0) {
                path.moveTo(x, y)
                areaPath.moveTo(x, height)
                areaPath.lineTo(x, y)
            } else {
                // Bezier curve control points
                val prevX = stepX * (i - 1)
                val prevRatioY = (spentList[i - 1] / maxSpent).toFloat()
                val prevY = height - (prevRatioY * height * 0.8f)

                val controlX1 = prevX + (stepX / 2)
                val controlY1 = prevY
                val controlX2 = prevX + (stepX / 2)
                val controlY2 = y

                path.cubicTo(controlX1, controlY1, controlX2, controlY2, x, y)
                areaPath.cubicTo(controlX1, controlY1, controlX2, controlY2, x, y)
            }

            if (i == daysCount - 1) {
                areaPath.lineTo(x, height)
                areaPath.close()
            }
        }

        // Fill area under line with beautiful primary gradient
        drawPath(
            path = areaPath,
            brush = Brush.verticalGradient(
                colors = listOf(primaryColor.copy(alpha = 0.3f), Color.Transparent)
            )
        )

        // Draw line curve
        drawPath(
            path = path,
            color = primaryColor,
            style = Stroke(width = 3.dp.toPx())
        )

        // Draw circular dots on points
        for (i in 0 until daysCount) {
            val x = stepX * i
            val ratioY = (spentList[i] / maxSpent).toFloat()
            val y = height - (ratioY * height * 0.8f)

            drawCircle(
                color = primaryColor,
                radius = 4.dp.toPx(),
                center = Offset(x, y)
            )
            drawCircle(
                color = Color.White,
                radius = 2.dp.toPx(),
                center = Offset(x, y)
            )
        }
    }
}

@Composable
fun CategoryBreakdownChart(
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    currencySymbol: String
) {
    val expenses = remember(transactions) {
        transactions.filter { it.type == "EXPENSE" }
    }

    if (expenses.isEmpty()) {
        Text(
            "Нет данных для распределения расходов",
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }

    val breakdown = remember(expenses, categories) {
        val map = mutableMapOf<Long, Double>()
        for (tx in expenses) {
            map[tx.categoryId] = (map[tx.categoryId] ?: 0.0) + tx.amount
        }
        map.entries.map { (catId, amt) ->
            val cat = categories.find { it.id == catId }
            CategoryBreakdownItem(cat, amt)
        }.sortedByDescending { it.amount }
    }

    val totalSpent = breakdown.sumOf { it.amount }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        breakdown.take(5).forEach { item ->
            val percentage = if (totalSpent > 0) (item.amount / totalSpent).toFloat() else 0f
            val percentText = String.format("%.1f%%", percentage * 100)
            val color = item.category?.let { Color.parseHex(it.colorHex) } ?: Color.Gray

            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = getIconByName(item.category?.iconName ?: "help"),
                            contentDescription = null,
                            tint = color,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = item.category?.name ?: "Прочее",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = formatCurrency(item.amount, currencySymbol),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = percentText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Custom bar representing category weight
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(3.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(percentage)
                            .fillMaxHeight()
                            .background(color, RoundedCornerShape(3.dp))
                    )
                }
            }
        }
    }
}

data class CategoryBreakdownItem(
    val category: CategoryEntity?,
    val amount: Double
)
