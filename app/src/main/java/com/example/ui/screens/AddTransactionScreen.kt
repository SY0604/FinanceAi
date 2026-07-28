package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CategoryEntity
import com.example.viewmodel.AiParseState
import com.example.viewmodel.FinanceViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionScreen(
    viewModel: FinanceViewModel,
    onNavigateBack: () -> Unit
) {
    val categories by viewModel.allCategories.collectAsState()
    val aiParseState by viewModel.aiParseState.collectAsState()

    var activeTab by remember { mutableStateOf(0) } // 0 = AI Input, 1 = Manual Input

    // AI Tab State
    var aiTextInput by remember { mutableStateOf("") }
    val voiceTemplates = listOf(
        "Купил продукты в магните на 1450 рублей",
        "Потратил 2500 рублей на бензин вчера",
        "Получил зарплату 68000 рублей на карту",
        "Оплатил подписку на Яндекс Плюс 299р",
        "Подработка курьером принесла 3500р",
        "Сходил в кино, билет стоил 450 рублей"
    )

    // Manual Form State
    var amountInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("EXPENSE") } // "EXPENSE" or "INCOME"
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }

    val filteredCategories = remember(categories, selectedType) {
        categories.filter { it.isIncome == (selectedType == "INCOME") }
    }

    // When categories are loaded, preselect first category
    LaunchedEffect(filteredCategories) {
        if (selectedCategoryId == null || !filteredCategories.any { it.id == selectedCategoryId }) {
            selectedCategoryId = filteredCategories.firstOrNull()?.id
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text(
                            text = "NEW TRANSACTION",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Новая транзакция", 
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.titleLarge
                        ) 
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
                    }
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
            // Tab Selector
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                SegmentedButton(
                    selected = activeTab == 0,
                    onClick = { 
                        activeTab = 0 
                        viewModel.resetAiParseState()
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("AI-Ввод")
                }
                SegmentedButton(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) {
                    Icon(Icons.Default.Keyboard, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Вручную")
                }
            }

            if (activeTab == 0) {
                // --- AI INPUT TAB ---
                Text(
                    text = "Опишите транзакцию голосом или текстом",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = aiTextInput,
                    onValueChange = { aiTextInput = it },
                    placeholder = { Text("Например: вчера сходил в кафе и потратил 850 рублей...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .testTag("ai_input_field"),
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp)
                )

                // Voice recognition simulator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            if (aiTextInput.isNotBlank()) {
                                viewModel.parseTransactionWithAi(aiTextInput)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_parse_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Распознать с AI")
                    }

                    // Floating simulation microphone button
                    FilledIconButton(
                        onClick = {
                            // Pick random template to simulate speech
                            aiTextInput = voiceTemplates.random()
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.testTag("voice_mic_button")
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = "Симулировать голос")
                    }
                }

                Text(
                    text = "Или выберите пример для теста:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Horizontal scroll of preset templates
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(voiceTemplates) { template ->
                        SuggestionChip(
                            onClick = { aiTextInput = template },
                            label = { Text(template, fontSize = 12.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // AI Response handling
                when (val state = aiParseState) {
                    is AiParseState.Loading -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.width(16.dp))
                                Text("Gemini анализирует вашу фразу...", fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                    is AiParseState.Success -> {
                        var editAmount by remember { mutableStateOf(state.amount.toString()) }
                        var editNote by remember { mutableStateOf(state.note) }
                        var editCategoryId by remember { mutableStateOf(state.categoryId) }

                        val matchedCategory = categories.find { it.id == editCategoryId }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    "Результат распознавания AI (Превью)",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )

                                OutlinedTextField(
                                    value = editAmount,
                                    onValueChange = { editAmount = it },
                                    label = { Text("Сумма") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OutlinedTextField(
                                    value = editNote,
                                    onValueChange = { editNote = it },
                                    label = { Text("Заметка") },
                                    modifier = Modifier.fillMaxWidth()
                                )

                                // Category Picker inside preview
                                Text("Категория расходов:", style = MaterialTheme.typography.labelMedium)
                                
                                val catList = categories.filter { it.isIncome == (state.type == "INCOME") }

                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(catList) { cat ->
                                        val isSelected = cat.id == editCategoryId
                                        val chipColor = if (isSelected) {
                                            FilterChipDefaults.filterChipColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                                        } else {
                                            FilterChipDefaults.filterChipColors()
                                        }

                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { editCategoryId = cat.id },
                                            label = { Text(cat.name) },
                                            leadingIcon = {
                                                Icon(
                                                    getIconByName(cat.iconName),
                                                    contentDescription = null,
                                                    tint = if (isSelected) Color.parseHex(cat.colorHex) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = {
                                            val finalAmt = editAmount.toDoubleOrNull() ?: 0.0
                                            if (finalAmt > 0) {
                                                viewModel.addTransaction(
                                                    amount = finalAmt,
                                                    type = state.type,
                                                    categoryId = editCategoryId,
                                                    dateTimestamp = System.currentTimeMillis(),
                                                    note = editNote.ifBlank { null },
                                                    inputMethod = "TEXT_AI"
                                                )
                                                viewModel.resetAiParseState()
                                                onNavigateBack()
                                            }
                                        },
                                        modifier = Modifier.weight(1f).testTag("confirm_ai_button")
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Сохранить")
                                    }

                                    OutlinedButton(
                                        onClick = { viewModel.resetAiParseState() }
                                    ) {
                                        Text("Сбросить")
                                    }
                                }
                            }
                        }
                    }
                    is AiParseState.Error -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    "Не удалось распознать запись",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    state.message,
                                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                    else -> {}
                }

            } else {
                // --- MANUAL INPUT TAB ---
                Text(
                    text = "Заполните форму вручную",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                // Type Picker (Expense vs Income)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ElevatedFilterChip(
                        selected = selectedType == "EXPENSE",
                        onClick = { 
                            selectedType = "EXPENSE"
                            selectedCategoryId = null
                        },
                        label = { Text("Расход") },
                        modifier = Modifier.weight(1f),
                        leadingIcon = {
                            if (selectedType == "EXPENSE") {
                                Icon(Icons.Default.TrendingDown, contentDescription = null, tint = Color(0xFFD32F2F))
                            }
                        }
                    )

                    ElevatedFilterChip(
                        selected = selectedType == "INCOME",
                        onClick = { 
                            selectedType = "INCOME"
                            selectedCategoryId = null
                        },
                        label = { Text("Доход") },
                        modifier = Modifier.weight(1f),
                        leadingIcon = {
                            if (selectedType == "INCOME") {
                                Icon(Icons.Default.TrendingUp, contentDescription = null, tint = Color(0xFF4CAF50))
                            }
                        }
                    )
                }

                // Amount Textfield
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it },
                    label = { Text("Сумма") },
                    prefix = { Text("₽ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_amount_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                // Note Textfield
                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = { Text("Заметка (опционально)") },
                    placeholder = { Text("Например: Продукты, такси...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_note_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                // Category Grid Selection
                Text(
                    text = "Выберите категорию",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                if (filteredCategories.isEmpty()) {
                    Text(
                        "Нет категорий для данного типа.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    // Quick scrollable box of categories
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(8.dp)
                    ) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredCategories, key = { it.id }) { cat ->
                                val isSelected = cat.id == selectedCategoryId
                                val bkg = if (isSelected) {
                                    Color.parseHex(cat.colorHex).copy(alpha = 0.12f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                                val borderCol = if (isSelected) {
                                    Color.parseHex(cat.colorHex)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(72.dp)
                                        .clickable { selectedCategoryId = cat.id },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, borderCol),
                                    colors = CardDefaults.cardColors(containerColor = bkg),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = getIconByName(cat.iconName),
                                            contentDescription = null,
                                            tint = Color.parseHex(cat.colorHex),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = cat.name,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Save Manual Button
                Button(
                    onClick = {
                        val amount = amountInput.toDoubleOrNull() ?: 0.0
                        val catId = selectedCategoryId
                        if (amount > 0 && catId != null) {
                            viewModel.addTransaction(
                                amount = amount,
                                type = selectedType,
                                categoryId = catId,
                                dateTimestamp = System.currentTimeMillis(),
                                note = noteInput.ifBlank { null },
                                inputMethod = "MANUAL"
                            )
                            onNavigateBack()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_manual_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Сохранить транзакцию")
                }
            }
        }
    }
}
