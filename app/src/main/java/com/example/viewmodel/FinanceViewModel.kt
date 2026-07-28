package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.network.GeminiClient
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import org.json.JSONObject

sealed interface AiParseState {
    object Idle : AiParseState
    object Loading : AiParseState
    data class Success(val amount: Double, val type: String, val categoryId: Long, val note: String) : AiParseState
    data class Error(val message: String) : AiParseState
}

sealed interface AiReportState {
    object Idle : AiReportState
    object Loading : AiReportState
    data class Success(val reportText: String) : AiReportState
    data class Error(val message: String) : AiReportState
}

sealed interface AiBudgetState {
    object Idle : AiBudgetState
    object Loading : AiBudgetState
    data class Success(val limits: Map<Long, Double>) : AiBudgetState
    data class Error(val message: String) : AiBudgetState
}

class FinanceViewModel(private val repository: FinanceRepository) : ViewModel() {

    companion object {
        fun provideFactory(repository: FinanceRepository): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return FinanceViewModel(repository) as T
            }
        }
    }

    // Selected Month (Format: "YYYY-MM")
    private val _selectedMonth = MutableStateFlow(getCurrentMonthKey())
    val selectedMonth: StateFlow<String> = _selectedMonth.asStateFlow()

    // Onboarding States
    val isOnboardingCompleted = MutableStateFlow(repository.isOnboardingCompleted())
    val userCountry = MutableStateFlow(repository.getUserCountry())
    val userCurrencySymbol = MutableStateFlow(repository.getUserCurrencySymbol())
    val countryEconomyAnalysis = MutableStateFlow(repository.getCountryEconomyAnalysis())
    val salaryComparisonText = MutableStateFlow(repository.getSalaryComparisonText())
    val userSalary = MutableStateFlow(repository.getUserSalary())

    val isAnalyzingEconomy = MutableStateFlow(false)
    val isAnalyzingSalary = MutableStateFlow(false)

    fun analyzeCountryEconomy(countryName: String) {
        isAnalyzingEconomy.value = true
        viewModelScope.launch {
            try {
                val (currencyCode, currencySymbol) = when (countryName) {
                    "Казахстан" -> "KZT" to "₸"
                    "Узбекистан" -> "UZS" to "сум"
                    "Кыргызстан" -> "KGS" to "сом"
                    "Таджикистан" -> "TJS" to "сомони"
                    "Туркменистан" -> "TMT" to "манат"
                    else -> "KZT" to "₸"
                }

                repository.setUserCountry(countryName)
                repository.setUserCurrency(currencyCode)
                repository.setUserCurrencySymbol(currencySymbol)

                userCountry.value = countryName
                userCurrencySymbol.value = currencySymbol

                val prompt = """
                    Проанализируй экономику страны $countryName. Напиши краткий обзор экономики на русском языке (3-4 предложения), включая среднюю зарплату, примерную стоимость жизни в месяц и день для обычного жителя, и особенности трат жителей. Ответ должен быть кратким, полезным и реалистичным.
                """.trimIndent()

                val analysis = GeminiClient.callGemini(prompt)
                val cleanAnalysis = if (analysis.startsWith("ERROR") || analysis == "ERROR_API_KEY_MISSING") {
                    "Обзор экономики временно недоступен. Но вы можете продолжить настройку!"
                } else {
                    analysis
                }

                repository.setCountryEconomyAnalysis(cleanAnalysis)
                countryEconomyAnalysis.value = cleanAnalysis
            } catch (e: Exception) {
                countryEconomyAnalysis.value = "Ошибка при анализе экономики: ${e.localizedMessage}"
            } finally {
                isAnalyzingEconomy.value = false
            }
        }
    }

    fun analyzeSalary(salaryAmount: Double) {
        isAnalyzingSalary.value = true
        userSalary.value = salaryAmount
        repository.setUserSalary(salaryAmount)
        viewModelScope.launch {
            try {
                val countryName = userCountry.value
                val currency = userCurrencySymbol.value
                val prompt = """
                    Пользователь выбрал страну $countryName и указал свою заработную плату: $salaryAmount $currency. 
                    Сравни эту сумму со средним уровнем зарплат в этой стране и классифицируй ее (например, Ниже среднего, Средний уровень, Выше среднего, Высокий доход). 
                    Напиши краткий вывод (2-3 предложения) на русском языке, насколько комфортно жить на эту сумму в этой стране и какие возможности это дает.
                """.trimIndent()

                val comparison = GeminiClient.callGemini(prompt)
                val cleanComparison = if (comparison.startsWith("ERROR") || comparison == "ERROR_API_KEY_MISSING") {
                    "Сумма $salaryAmount $currency сохранена. Вы можете продолжить работу!"
                } else {
                    comparison
                }

                repository.setSalaryComparisonText(cleanComparison)
                salaryComparisonText.value = cleanComparison
            } catch (e: Exception) {
                salaryComparisonText.value = "Ошибка при классификации дохода: ${e.localizedMessage}"
            } finally {
                isAnalyzingSalary.value = false
            }
        }
    }

    fun completeOnboarding(salaryAmount: Double) {
        viewModelScope.launch {
            repository.ensureDefaultCategoriesExist()
            repository.setUserSalary(salaryAmount)
            userSalary.value = salaryAmount
            repository.setOnboardingCompleted(true)
            isOnboardingCompleted.value = true
            // Automatically update monthly budget
            updateMonthlyBudget(salaryAmount)
        }
    }

    fun resetOnboarding() {
        viewModelScope.launch {
            repository.setOnboardingCompleted(false)
            isOnboardingCompleted.value = false
            repository.setUserCountry("Казахстан")
            repository.setUserCurrency("KZT")
            repository.setUserCurrencySymbol("₸")
            repository.setCountryEconomyAnalysis("")
            repository.setSalaryComparisonText("")
            repository.setUserSalary(0.0)

            userCountry.value = "Казахстан"
            userCurrencySymbol.value = "₸"
            countryEconomyAnalysis.value = ""
            salaryComparisonText.value = ""
            userSalary.value = 0.0
        }
    }

    // Database Flows
    val allCategories: StateFlow<List<CategoryEntity>> = repository.allCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTransactions: StateFlow<List<TransactionEntity>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Month Specific Flows
    val currentMonthlyBudget: StateFlow<MonthlyBudgetEntity?> = _selectedMonth
        .flatMapLatest { month -> repository.getMonthlyBudget(month) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val currentBudgetLimits: StateFlow<List<BudgetLimitEntity>> = _selectedMonth
        .flatMapLatest { month -> repository.getBudgetLimitsForMonth(month) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filter states
    val filterCategory = MutableStateFlow<Long?>(null)
    val filterType = MutableStateFlow<String?>(null) // "INCOME", "EXPENSE", null
    val filterPeriod = MutableStateFlow<String>("ALL") // "ALL", "WEEK", "MONTH", "YEAR"

    // Filtered transactions for History tab
    val filteredTransactions: StateFlow<List<TransactionEntity>> = combine(
        allTransactions,
        filterCategory,
        filterType,
        filterPeriod
    ) { txs, categoryId, type, period ->
        var list = txs
        if (categoryId != null) {
            list = list.filter { it.categoryId == categoryId }
        }
        if (type != null) {
            list = list.filter { it.type == type }
        }
        
        val now = System.currentTimeMillis()
        when (period) {
            "WEEK" -> {
                val oneWeekAgo = now - 7 * 24 * 60 * 60 * 1000L
                list = list.filter { it.dateTimestamp >= oneWeekAgo }
            }
            "MONTH" -> {
                val oneMonthAgo = now - 30 * 24 * 60 * 60 * 1000L
                list = list.filter { it.dateTimestamp >= oneMonthAgo }
            }
            "YEAR" -> {
                val oneYearAgo = now - 365 * 24 * 60 * 60 * 1000L
                list = list.filter { it.dateTimestamp >= oneYearAgo }
            }
        }
        list
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active month's transactions for Dashboard & Budget
    val activeMonthTransactions: StateFlow<List<TransactionEntity>> = combine(
        allTransactions,
        _selectedMonth
    ) { txs, month ->
        txs.filter { getMonthKeyFromTimestamp(it.dateTimestamp) == month }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // AI states
    private val _aiParseState = MutableStateFlow<AiParseState>(AiParseState.Idle)
    val aiParseState: StateFlow<AiParseState> = _aiParseState.asStateFlow()

    private val _aiReportState = MutableStateFlow<AiReportState>(AiReportState.Idle)
    val aiReportState: StateFlow<AiReportState> = _aiReportState.asStateFlow()

    private val _aiBudgetState = MutableStateFlow<AiBudgetState>(AiBudgetState.Idle)
    val aiBudgetState: StateFlow<AiBudgetState> = _aiBudgetState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultCategoriesExist()
        }
    }

    fun selectMonth(monthKey: String) {
        _selectedMonth.value = monthKey
    }

    // CRUD Transactions
    fun addTransaction(amount: Double, type: String, categoryId: Long, dateTimestamp: Long, note: String?, inputMethod: String) {
        viewModelScope.launch {
            repository.insertTransaction(
                TransactionEntity(
                    amount = amount,
                    type = type,
                    categoryId = categoryId,
                    dateTimestamp = dateTimestamp,
                    note = note,
                    inputMethod = inputMethod
                )
            )
        }
    }

    fun deleteTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction)
        }
    }

    // CRUD Categories
    fun addCategory(name: String, iconName: String, colorHex: String, isIncome: Boolean) {
        viewModelScope.launch {
            repository.insertCategory(
                CategoryEntity(
                    name = name,
                    iconName = iconName,
                    colorHex = colorHex,
                    isCustom = true,
                    isDefault = false,
                    isIncome = isIncome
                )
            )
        }
    }

    // Budget modifications
    fun updateMonthlyBudget(totalIncome: Double) {
        viewModelScope.launch {
            repository.saveMonthlyBudget(_selectedMonth.value, totalIncome)
        }
    }

    fun updateBudgetLimit(categoryId: Long, limitAmount: Double) {
        viewModelScope.launch {
            repository.saveBudgetLimit(_selectedMonth.value, categoryId, limitAmount)
        }
    }

    fun removeBudgetLimit(categoryId: Long) {
        viewModelScope.launch {
            repository.deleteBudgetLimit(_selectedMonth.value, categoryId)
        }
    }

    // --- AI LOGIC: Transaction Parsing ---
    fun parseTransactionWithAi(input: String) {
        if (input.isBlank()) return
        _aiParseState.value = AiParseState.Loading
        viewModelScope.launch {
            try {
                val categories = allCategories.value
                val categoriesString = categories.joinToString("\n") { 
                    "ID: ${it.id}, Name: '${it.name}', Type: ${if (it.isIncome) "INCOME" else "EXPENSE"}"
                }

                val prompt = """
                    Вы — финансовый ассистент. Распознайте следующую запись о транзакции на русском или английском языке.
                    Ввод пользователя: "$input"
                    
                    Доступные категории (используйте только существующие ID):
                    $categoriesString
                    
                    Извлеките:
                    1. amount (Положительное число Double)
                    2. type ("EXPENSE" для расходов, "INCOME" для доходов)
                    3. categoryId (ID наиболее подходящей категории. Если это расход, выбирайте из категорий EXPENSE. Если доход — из INCOME. Если ничего не подходит, найдите категорию "Прочее" соответствующего типа)
                    4. note (Короткое описание на русском языке без кавычек)
                    
                    Ответ должен быть строго в формате JSON, без разметки markdown, без ```json, только чистый JSON:
                    {
                      "amount": 0.0,
                      "type": "EXPENSE" или "INCOME",
                      "categoryId": 0,
                      "note": "описание"
                    }
                """.trimIndent()

                val result = GeminiClient.callGemini(prompt = prompt, isJson = true)
                if (result == "ERROR_API_KEY_MISSING") {
                    _aiParseState.value = AiParseState.Error("Ключ API Gemini не настроен. Настройте его в панели Secrets.")
                    return@launch
                }
                if (result.startsWith("ERROR")) {
                    _aiParseState.value = AiParseState.Error(result)
                    return@launch
                }

                // Parse the clean JSON
                val cleanedJson = sanitizeJson(result)
                val jsonObject = JSONObject(cleanedJson)
                val amount = jsonObject.optDouble("amount", 0.0)
                val type = jsonObject.optString("type", "EXPENSE")
                val categoryId = jsonObject.optLong("categoryId", -1L)
                val note = jsonObject.optString("note", "")

                if (amount <= 0 || categoryId == -1L) {
                    _aiParseState.value = AiParseState.Error("Не удалось распознать сумму или категорию. Попробуйте еще раз.")
                } else {
                    _aiParseState.value = AiParseState.Success(amount, type, categoryId, note)
                }
            } catch (e: Exception) {
                _aiParseState.value = AiParseState.Error("Ошибка распознавания: ${e.localizedMessage}")
            }
        }
    }

    fun resetAiParseState() {
        _aiParseState.value = AiParseState.Idle
    }

    // --- AI LOGIC: Budget Recommendation ---
    fun suggestBudgetWithAi(totalIncome: Double) {
        _aiBudgetState.value = AiBudgetState.Loading
        viewModelScope.launch {
            try {
                val categories = allCategories.value.filter { !it.isIncome }
                val categoriesString = categories.joinToString("\n") { "ID: ${it.id}, Name: ${it.name}" }

                // Group spendings over the last 6 months
                val calendar = Calendar.getInstance()
                calendar.add(Calendar.MONTH, -6)
                val sixMonthsAgo = calendar.timeInMillis
                
                val txs = allTransactions.value.filter { it.type == "EXPENSE" && it.dateTimestamp >= sixMonthsAgo }
                
                val monthlyCategorySpent = mutableMapOf<String, MutableMap<Long, Double>>()
                for (tx in txs) {
                    val mKey = getMonthKeyFromTimestamp(tx.dateTimestamp)
                    val catMap = monthlyCategorySpent.getOrPut(mKey) { mutableMapOf() }
                    catMap[tx.categoryId] = (catMap[tx.categoryId] ?: 0.0) + tx.amount
                }

                val historyBuilder = StringBuilder()
                for ((mKey, catMap) in monthlyCategorySpent.entries.sortedBy { it.key }) {
                    historyBuilder.append("Месяц $mKey:\n")
                    for ((catId, sum) in catMap) {
                        val catName = categories.find { it.id == catId }?.name ?: "Неизвестно"
                        historyBuilder.append("  - ID Категории $catId ($catName): потрачено $sum\n")
                    }
                }
                val spendingHistoryString = historyBuilder.toString()

                val country = userCountry.value
                val economyInfo = countryEconomyAnalysis.value
                val salaryInfo = salaryComparisonText.value
                val currency = userCurrencySymbol.value

                val prompt = """
                    Вы — умный финансовый консультант. Ваша цель — создать адаптивный и реалистичный месячный бюджет.
                    
                    ИНФОРМАЦИЯ О ПОЛЬЗОВАТЕЛЕ И СТРАНЕ:
                    Страна: $country (Валюта: $currency)
                    Обзор экономики страны от AI: $economyInfo
                    Анализ заработной платы пользователя: $salaryInfo
                    Общий месячный доход/зарплата пользователя: $totalIncome $currency
                    
                    ДОСТУПНЫЕ КАТЕГОРИИ РАСХОДОВ:
                    $categoriesString
                    
                    ИСТОРИЯ РАСХОДОВ ЗА ПОСЛЕДНИЕ 6 МЕСЯЦЕВ:
                    ${if (spendingHistoryString.isEmpty()) "История трат пуста (пользователь только начинает)" else spendingHistoryString}
                    
                    ПРАВИЛА АДАПТИВНОГО БЮДЖЕТИРОВАНИЯ:
                    1. Распределите ВЕСЬ доход $totalIncome $currency по доступным категориям в виде лимитов. Общая сумма лимитов не должна превышать $totalIncome.
                    2. Обязательно выделите фиксированную и значимую часть бюджета (например, 10-20% от дохода) в категорию "Накопления", если такая категория присутствует в списке.
                    3. АДАПТИВНОСТЬ: Проанализируйте историю за 6 месяцев. Если в какой-то категории расходы регулярно превышали установленные лимиты (или были высокими), увеличьте лимит для этой категории на следующий месяц, чтобы пользователь не выходил за рамки.
                    4. Если расходы в какой-то категории стабильно ниже или отсутствуют, уменьшите лимит для этой категории и перенаправьте остаток в категорию "Накопления" или другие приоритетные категории.
                    5. Бюджет должен отражать реальные цены в стране ($country) и уровень доходов жителя.
                    
                    Ответ должен быть строго в формате JSON (объект, где ключ — ID категории как строка, а значение — рекомендуемый лимит Double), без markdown (без ```json), только чистый валидный JSON:
                    {
                      "ID_категории_1": 5000.0,
                      "ID_категории_2": 15000.0
                    }
                """.trimIndent()

                val result = GeminiClient.callGemini(prompt = prompt, isJson = true)
                if (result == "ERROR_API_KEY_MISSING") {
                    _aiBudgetState.value = AiBudgetState.Error("Ключ API Gemini не настроен.")
                    return@launch
                }
                if (result.startsWith("ERROR")) {
                    _aiBudgetState.value = AiBudgetState.Error(result)
                    return@launch
                }

                val cleanedJson = sanitizeJson(result)
                val jsonObject = JSONObject(cleanedJson)
                val resultMap = mutableMapOf<Long, Double>()
                for (key in jsonObject.keys()) {
                    val catId = key.toLongOrNull()
                    if (catId != null) {
                        resultMap[catId] = jsonObject.optDouble(key, 0.0)
                    }
                }

                _aiBudgetState.value = AiBudgetState.Success(resultMap)
            } catch (e: Exception) {
                _aiBudgetState.value = AiBudgetState.Error("Ошибка получения рекомендаций: ${e.localizedMessage}")
            }
        }
    }

    fun transferRemainingToSavings() {
        val currentMonth = _selectedMonth.value
        viewModelScope.launch {
            try {
                val categories = allCategories.value
                val savingsCat = categories.find { it.name.trim().lowercase() == "накопления" } ?: return@launch
                val limits = currentBudgetLimits.value
                val txs = activeMonthTransactions.value.filter { it.type == "EXPENSE" }
                
                var totalRemaining = 0.0
                val updatedLimits = mutableMapOf<Long, Double>()
                
                // Collect existing limits first
                for (limitEntity in limits) {
                    updatedLimits[limitEntity.categoryId] = limitEntity.limitAmount
                }
                
                for (limitEntity in limits) {
                    if (limitEntity.categoryId == savingsCat.id) continue
                    
                    val spent = txs.filter { it.categoryId == limitEntity.categoryId }.sumOf { it.amount }
                    val remaining = limitEntity.limitAmount - spent
                    if (remaining > 0) {
                        totalRemaining += remaining
                        // Reduce this category's limit to exactly its spent amount (so leftover is 0)
                        updatedLimits[limitEntity.categoryId] = spent
                    }
                }
                
                if (totalRemaining > 0) {
                    val currentSavingsLimit = updatedLimits[savingsCat.id] ?: 0.0
                    updatedLimits[savingsCat.id] = currentSavingsLimit + totalRemaining
                    
                    val limitsList = updatedLimits.map { (catId, amt) ->
                        BudgetLimitEntity(currentMonth, catId, amt)
                    }
                    repository.saveBudgetLimits(limitsList)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun applySuggestedBudget(limits: Map<Long, Double>) {
        viewModelScope.launch {
            val limitsList = limits.map { (catId, amt) ->
                BudgetLimitEntity(_selectedMonth.value, catId, amt)
            }
            repository.saveBudgetLimits(limitsList)
            _aiBudgetState.value = AiBudgetState.Idle
        }
    }

    fun resetAiBudgetState() {
        _aiBudgetState.value = AiBudgetState.Idle
    }

    // --- AI LOGIC: Reports (Day / Month / Year) ---
    fun generateAiReport(type: String) { // "DAY", "MONTH", "YEAR"
        _aiReportState.value = AiReportState.Loading
        viewModelScope.launch {
            try {
                val txs = allTransactions.value
                val categories = allCategories.value

                val prompt = when (type) {
                    "DAY" -> {
                        // Requirements: Only if history >= 14 days, compare today's spending with average spending on the same day of the week over the last 4-8 weeks.
                        val oldestTx = txs.lastOrNull()
                        val diffMs = if (oldestTx != null) System.currentTimeMillis() - oldestTx.dateTimestamp else 0L
                        val diffDays = diffMs / (1000 * 60 * 60 * 24)

                        if (diffDays < 14) {
                            _aiReportState.value = AiReportState.Success("Недостаточно данных для сравнения. Накопите историю транзакций минимум за 14 дней (сейчас: $diffDays дней).")
                            return@launch
                        }

                        val calendar = Calendar.getInstance()
                        val todayDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
                        
                        // Parse today's expenses
                        val todayStart = getStartOfToday()
                        val todayEnd = getEndOfToday()
                        val todayExpenses = txs.filter { it.dateTimestamp in todayStart..todayEnd && it.type == "EXPENSE" }
                        val todayTotal = todayExpenses.sumOf { it.amount }

                        // Calculate average for the same day of week over the last 8 weeks
                        val sameDayOfWeekExpenses = mutableListOf<Double>()
                        for (w in 1..8) {
                            val wStart = todayStart - w * 7 * 24 * 60 * 60 * 1000L
                            val wEnd = todayEnd - w * 7 * 24 * 60 * 60 * 1000L
                            val weekEx = txs.filter { it.dateTimestamp in wStart..wEnd && it.type == "EXPENSE" }
                            sameDayOfWeekExpenses.add(weekEx.sumOf { it.amount })
                        }
                        val avgSameDay = sameDayOfWeekExpenses.average()

                        val stats = JSONObject().apply {
                            put("today_total_spending", todayTotal)
                            put("average_spending_on_this_day_of_week", avgSameDay)
                            put("day_of_week", getDayOfWeekName(todayDayOfWeek))
                        }

                        """
                            Вы — личный финансовый консультант. Напишите короткий дневной отчет по расходам.
                            Статистика трат сегодня по сравнению с тем же днем недели за последние 8 недель:
                            ${stats.toString(2)}
                            
                            Сделайте выводы, похвалите за экономию или тактично предупредите об избыточных тратах. Тон должен быть дружелюбным и конструктивным.
                        """.trimIndent()
                    }
                    "MONTH" -> {
                        // Compare plan vs fact, with previous month, top-3 growing categories, 2-4 recommendations.
                        val currentMonth = _selectedMonth.value
                        val prevMonth = getPreviousMonthKey(currentMonth)

                        val currentTxs = txs.filter { getMonthKeyFromTimestamp(it.dateTimestamp) == currentMonth }
                        val prevTxs = txs.filter { getMonthKeyFromTimestamp(it.dateTimestamp) == prevMonth }

                        val limits = currentBudgetLimits.value
                        val budget = currentMonthlyBudget.value

                        val totalIncome = budget?.totalIncome ?: 0.0
                        val totalSpent = currentTxs.filter { it.type == "EXPENSE" }.sumOf { it.amount }

                        val categoryStats = categories.filter { !it.isIncome }.map { cat ->
                            val spent = currentTxs.filter { it.categoryId == cat.id && it.type == "EXPENSE" }.sumOf { it.amount }
                            val limit = limits.find { it.categoryId == cat.id }?.limitAmount ?: 0.0
                            val prevSpent = prevTxs.filter { it.categoryId == cat.id && it.type == "EXPENSE" }.sumOf { it.amount }
                            JSONObject().apply {
                                put("category_name", cat.name)
                                put("limit", limit)
                                put("spent", spent)
                                put("previous_month_spent", prevSpent)
                                put("variance", spent - limit)
                            }
                        }

                        val stats = JSONObject().apply {
                            put("month", currentMonth)
                            put("total_income", totalIncome)
                            put("total_spent", totalSpent)
                            put("categories", categoryStats)
                        }

                        """
                            Вы — личный финансовый консультант. Напишите подробный месячный отчет о бюджете.
                            Данные о доходах, лимитах и тратах по категориям (в сравнении с прошлым месяцем):
                            ${stats.toString(2)}
                            
                            Напишите отчет, включающий:
                            1. Краткий анализ общего баланса (в рамках доходов или превысили?).
                            2. Топ-3 категорий с наибольшим ростом расходов по сравнению с прошлым месяцем.
                            3. Анализ превышений лимитов категорий (план vs факт).
                            4. 2-4 конкретные, применимые рекомендации по экономии на следующий месяц.
                            
                            Пишите на русском языке, структурировано в виде списков, тон конструктивный и конкретный.
                        """.trimIndent()
                    }
                    else -> { // YEAR
                        // Group by month of this year
                        val currentYear = getCurrentYearKey()
                        val yearTxs = txs.filter { getYearKeyFromTimestamp(it.dateTimestamp) == currentYear }

                        val monthlyTrends = mutableMapOf<String, JSONObject>()
                        for (tx in yearTxs) {
                            val mKey = getMonthKeyFromTimestamp(tx.dateTimestamp)
                            val obj = monthlyTrends.getOrPut(mKey) {
                                JSONObject().apply {
                                    put("income", 0.0)
                                    put("expense", 0.0)
                                }
                            }
                            if (tx.type == "INCOME") {
                                obj.put("income", obj.getDouble("income") + tx.amount)
                            } else {
                                obj.put("expense", obj.getDouble("expense") + tx.amount)
                            }
                        }

                        val categorySpent = categories.filter { !it.isIncome }.map { cat ->
                            val spent = yearTxs.filter { it.categoryId == cat.id && it.type == "EXPENSE" }.sumOf { it.amount }
                            JSONObject().apply {
                                put("category_name", cat.name)
                                put("spent", spent)
                            }
                        }

                        val stats = JSONObject().apply {
                            put("year", currentYear)
                            put("monthly_trends", monthlyTrends)
                            put("category_totals", categorySpent)
                        }

                        """
                            Вы — личный финансовый консультант. Напишите годовой финансовый отчет.
                            Данные о доходах, расходах и категориях за текущий год:
                            ${stats.toString(2)}
                            
                            Напишите отчет, включающий:
                            1. Общий тренд доходов и расходов за год, сезонность (в какие месяцы тратили больше всего).
                            2. Категории с максимальными тратами за весь год.
                            3. Рекомендации по оптимизации годовых бюджетов и долгосрочному планированию.
                            
                            Пишите на русском языке, профессионально и мотивирующе.
                        """.trimIndent()
                    }
                }

                val result = GeminiClient.callGemini(prompt = prompt)
                if (result == "ERROR_API_KEY_MISSING") {
                    _aiReportState.value = AiReportState.Error("Ключ API Gemini не настроен.")
                    return@launch
                }
                if (result.startsWith("ERROR")) {
                    _aiReportState.value = AiReportState.Error(result)
                    return@launch
                }

                _aiReportState.value = AiReportState.Success(result)
            } catch (e: Exception) {
                _aiReportState.value = AiReportState.Error("Ошибка генерации отчета: ${e.localizedMessage}")
            }
        }
    }

    // --- UTILS ---
    private fun getCurrentMonthKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
        return sdf.format(Calendar.getInstance().time)
    }

    private fun getCurrentYearKey(): String {
        val sdf = SimpleDateFormat("yyyy", Locale.US)
        return sdf.format(Calendar.getInstance().time)
    }

    private fun getMonthKeyFromTimestamp(timestamp: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
        return sdf.format(Date(timestamp))
    }

    private fun getYearKeyFromTimestamp(timestamp: Long): String {
        val sdf = SimpleDateFormat("yyyy", Locale.US)
        return sdf.format(Date(timestamp))
    }

    private fun getPreviousMonthKey(monthKey: String): String {
        try {
            val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
            val date = sdf.parse(monthKey) ?: return monthKey
            val cal = Calendar.getInstance().apply {
                time = date
                add(Calendar.MONTH, -1)
            }
            return sdf.format(cal.time)
        } catch (e: Exception) {
            return monthKey
        }
    }

    private fun getStartOfToday(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun getEndOfToday(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    private fun getDayOfWeekName(day: Int): String {
        return when (day) {
            Calendar.MONDAY -> "Понедельник"
            Calendar.TUESDAY -> "Вторник"
            Calendar.WEDNESDAY -> "Среда"
            Calendar.THURSDAY -> "Четверг"
            Calendar.FRIDAY -> "Пятница"
            Calendar.SATURDAY -> "Суббота"
            Calendar.SUNDAY -> "Воскресенье"
            else -> "Неизвестно"
        }
    }

    private fun sanitizeJson(json: String): String {
        var clean = json.trim()
        if (clean.startsWith("```json")) {
            clean = clean.substringAfter("```json").substringBeforeLast("```").trim()
        } else if (clean.startsWith("```")) {
            clean = clean.substringAfter("```").substringBeforeLast("```").trim()
        }
        return clean
    }
}
