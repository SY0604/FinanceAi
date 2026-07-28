package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class FinanceRepository(
    private val categoryDao: CategoryDao,
    private val transactionDao: TransactionDao,
    private val budgetDao: BudgetDao,
    private val context: android.content.Context
) {
    private val sharedPrefs = context.getSharedPreferences("finance_prefs", android.content.Context.MODE_PRIVATE)

    fun isOnboardingCompleted(): Boolean = sharedPrefs.getBoolean("onboarding_completed", false)
    fun setOnboardingCompleted(completed: Boolean) = sharedPrefs.edit().putBoolean("onboarding_completed", completed).apply()

    fun getUserCountry(): String = sharedPrefs.getString("user_country", "Казахстан") ?: "Казахстан"
    fun setUserCountry(country: String) = sharedPrefs.edit().putString("user_country", country).apply()

    fun getUserCurrency(): String = sharedPrefs.getString("user_currency", "KZT") ?: "KZT"
    fun setUserCurrency(currency: String) = sharedPrefs.edit().putString("user_currency", currency).apply()

    fun getUserCurrencySymbol(): String = sharedPrefs.getString("user_currency_symbol", "₸") ?: "₸"
    fun setUserCurrencySymbol(symbol: String) = sharedPrefs.edit().putString("user_currency_symbol", symbol).apply()

    fun getUserSalary(): Double = sharedPrefs.getFloat("user_salary", 0f).toDouble()
    fun setUserSalary(salary: Double) = sharedPrefs.edit().putFloat("user_salary", salary.toFloat()).apply()

    fun getCountryEconomyAnalysis(): String = sharedPrefs.getString("economy_analysis", "") ?: ""
    fun setCountryEconomyAnalysis(text: String) = sharedPrefs.edit().putString("economy_analysis", text).apply()

    fun getSalaryComparisonText(): String = sharedPrefs.getString("salary_comparison", "") ?: ""
    fun setSalaryComparisonText(text: String) = sharedPrefs.edit().putString("salary_comparison", text).apply()

    val allCategories: Flow<List<CategoryEntity>> = categoryDao.getAllCategories()
    val allTransactions: Flow<List<TransactionEntity>> = transactionDao.getAllTransactions()

    fun getCategoriesByType(isIncome: Boolean): Flow<List<CategoryEntity>> {
        return categoryDao.getCategoriesByType(isIncome)
    }

    fun getTransactionsBetweenDates(start: Long, end: Long): Flow<List<TransactionEntity>> {
        return transactionDao.getTransactionsBetweenDates(start, end)
    }

    suspend fun insertTransaction(transaction: TransactionEntity): Long {
        return transactionDao.insertTransaction(transaction)
    }

    suspend fun deleteTransaction(transaction: TransactionEntity) {
        transactionDao.deleteTransaction(transaction)
    }

    suspend fun insertCategory(category: CategoryEntity): Long {
        return categoryDao.insertCategory(category)
    }

    suspend fun deleteCategory(category: CategoryEntity) {
        categoryDao.deleteCategory(category)
    }

    fun getMonthlyBudget(monthKey: String): Flow<MonthlyBudgetEntity?> {
        return budgetDao.getMonthlyBudget(monthKey)
    }

    fun getBudgetLimitsForMonth(monthKey: String): Flow<List<BudgetLimitEntity>> {
        return budgetDao.getBudgetLimitsForMonth(monthKey)
    }

    suspend fun saveMonthlyBudget(monthKey: String, totalIncome: Double) {
        budgetDao.insertMonthlyBudget(MonthlyBudgetEntity(monthKey, totalIncome))
    }

    suspend fun saveBudgetLimits(limits: List<BudgetLimitEntity>) {
        budgetDao.insertBudgetLimits(limits)
    }

    suspend fun saveBudgetLimit(monthKey: String, categoryId: Long, limitAmount: Double) {
        budgetDao.insertBudgetLimit(monthKey, categoryId, limitAmount)
    }

    suspend fun deleteBudgetLimit(monthKey: String, categoryId: Long) {
        budgetDao.deleteBudgetLimit(monthKey, categoryId)
    }

    suspend fun ensureDefaultCategoriesExist() {
        if (categoryDao.getCategoriesCount() == 0) {
            val defaults = listOf(
                // Expenses (isIncome = false)
                CategoryEntity(name = "Еда", iconName = "restaurant", colorHex = "#FF9800", isCustom = false, isDefault = true, isIncome = false),
                CategoryEntity(name = "Транспорт", iconName = "directions_car", colorHex = "#2196F3", isCustom = false, isDefault = true, isIncome = false),
                CategoryEntity(name = "Жильё", iconName = "home", colorHex = "#3F51B5", isCustom = false, isDefault = true, isIncome = false),
                CategoryEntity(name = "Коммуналка", iconName = "electrical_services", colorHex = "#9C27B0", isCustom = false, isDefault = true, isIncome = false),
                CategoryEntity(name = "Развлечения", iconName = "sports_esports", colorHex = "#E91E63", isCustom = false, isDefault = true, isIncome = false),
                CategoryEntity(name = "Здоровье", iconName = "medical_services", colorHex = "#4CAF50", isCustom = false, isDefault = true, isIncome = false),
                CategoryEntity(name = "Подписки", iconName = "subscriptions", colorHex = "#00BCD4", isCustom = false, isDefault = true, isIncome = false),
                CategoryEntity(name = "Одежда", iconName = "checkroom", colorHex = "#FF5722", isCustom = false, isDefault = true, isIncome = false),
                CategoryEntity(name = "Образование", iconName = "school", colorHex = "#FFEB3B", isCustom = false, isDefault = true, isIncome = false),
                CategoryEntity(name = "Накопления", iconName = "savings", colorHex = "#00897B", isCustom = false, isDefault = true, isIncome = false),
                CategoryEntity(name = "Прочее", iconName = "category", colorHex = "#9E9E9E", isCustom = false, isDefault = true, isIncome = false),
                
                // Income (isIncome = true)
                CategoryEntity(name = "Зарплата", iconName = "payments", colorHex = "#4CAF50", isCustom = false, isDefault = true, isIncome = true),
                CategoryEntity(name = "Подработка", iconName = "work", colorHex = "#8BC34A", isCustom = false, isDefault = true, isIncome = true),
                CategoryEntity(name = "Прочее (Доход)", iconName = "account_balance_wallet", colorHex = "#009688", isCustom = false, isDefault = true, isIncome = true)
            )
            for (category in defaults) {
                categoryDao.insertCategory(category)
            }
        }
    }
}
