package com.household.budget.data

import android.content.Context
import com.household.budget.util.BudgetNotificationHelper
import com.household.budget.util.CsvHelper
import com.household.budget.widget.WidgetUpdateHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Calendar
import java.util.UUID

class AppRepository(
    private val transactionDao: TransactionDao,
    private val budgetDao: BudgetDao,
    private val recurringDao: RecurringTransactionDao,
    private val customCategoryDao: CustomCategoryDao,
    private val preferences: PreferencesRepository,
    private val context: Context
) {
    fun getTransactionsForMonth(year: Int, month: Int): Flow<List<Transaction>> {
        val (start, end) = monthRange(year, month)
        return transactionDao.getTransactionsForMonth(start, end)
    }

    fun getMonthlyIncome(year: Int, month: Int): Flow<Long> {
        val (start, end) = monthRange(year, month)
        return transactionDao.getMonthlyIncome(start, end)
    }

    fun getMonthlyExpense(year: Int, month: Int): Flow<Long> {
        val (start, end) = monthRange(year, month)
        return transactionDao.getMonthlyExpense(start, end)
    }

    fun getExpenseByCategory(year: Int, month: Int): Flow<List<CategoryTotal>> {
        val (start, end) = monthRange(year, month)
        return transactionDao.getExpenseByCategory(start, end)
    }

    fun getBudget(year: Int, month: Int): Flow<Budget?> =
        budgetDao.getBudget(year, month)

    fun getRecurringTransactions(): Flow<List<RecurringTransaction>> =
        recurringDao.getAll()

    fun getCustomCategories(): Flow<List<CustomCategory>> =
        customCategoryDao.getAll()

    fun getCategoriesForType(type: TransactionType): Flow<List<Category>> =
        customCategoryDao.getByType(type).map { custom ->
            Categories.forType(type, custom)
        }

    suspend fun addCustomCategory(name: String, type: TransactionType, emoji: String = "📌"): Category {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "분류 이름을 입력하세요" }
        val category = CustomCategory(
            id = "custom_${UUID.randomUUID()}",
            name = trimmed,
            type = type,
            emoji = emoji.ifBlank { "📌" }
        )
        customCategoryDao.insert(category)
        return Categories.fromCustom(category)
    }

    suspend fun deleteCustomCategory(id: String) {
        customCategoryDao.getById(id)?.let { customCategoryDao.delete(it) }
    }

    suspend fun findCategory(id: String): Category? {
        Categories.findById(id)?.let { return it }
        return customCategoryDao.getById(id)?.let { Categories.fromCustom(it) }
    }

    val themeMode: Flow<ThemeMode> = preferences.themeMode
    val budgetAlertEnabled: Flow<Boolean> = preferences.budgetAlertEnabled

    suspend fun addTransaction(transaction: Transaction) {
        transactionDao.insert(transaction)
        checkBudgetOverrun(transactionDateMillis = transaction.dateMillis)
        WidgetUpdateHelper.updateAll(context)
    }

    suspend fun deleteTransaction(transaction: Transaction) {
        transactionDao.delete(transaction)
        WidgetUpdateHelper.updateAll(context)
    }

    suspend fun setBudget(year: Int, month: Int, amount: Long) {
        budgetDao.upsert(Budget(year, month, amount))
        checkBudgetOverrun(year, month)
        WidgetUpdateHelper.updateAll(context)
    }

    suspend fun deleteBudget(year: Int, month: Int) {
        budgetDao.delete(year, month)
        WidgetUpdateHelper.updateAll(context)
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        preferences.setThemeMode(mode)
    }

    suspend fun setBudgetAlertEnabled(enabled: Boolean) {
        preferences.setBudgetAlertEnabled(enabled)
    }

    suspend fun addRecurringTransaction(recurring: RecurringTransaction) {
        recurringDao.insert(recurring)
    }

    suspend fun updateRecurringTransaction(recurring: RecurringTransaction) {
        recurringDao.update(recurring)
    }

    suspend fun deleteRecurringTransaction(recurring: RecurringTransaction) {
        recurringDao.delete(recurring)
    }

    suspend fun toggleRecurringActive(recurring: RecurringTransaction) {
        recurringDao.update(recurring.copy(isActive = !recurring.isActive))
    }

    suspend fun processRecurringTransactions() {
        val now = Calendar.getInstance()
        val year = now.get(Calendar.YEAR)
        val month = now.get(Calendar.MONTH)
        val day = now.get(Calendar.DAY_OF_MONTH)

        recurringDao.getActive().forEach { recurring ->
            if (day >= recurring.dayOfMonth &&
                (recurring.lastProcessedYear != year || recurring.lastProcessedMonth != month)
            ) {
                val dateCal = Calendar.getInstance().apply {
                    set(year, month, recurring.dayOfMonth.coerceAtMost(getActualMaximum(Calendar.DAY_OF_MONTH)), 9, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                transactionDao.insert(
                    Transaction(
                        amount = recurring.amount,
                        type = recurring.type,
                        categoryId = recurring.categoryId,
                        memo = recurring.memo.ifBlank { "반복 거래" },
                        dateMillis = dateCal.timeInMillis
                    )
                )
                recurringDao.update(
                    recurring.copy(lastProcessedYear = year, lastProcessedMonth = month)
                )
            }
        }
        checkBudgetOverrun(year, month)
        WidgetUpdateHelper.updateAll(context)
    }

    suspend fun exportCsv(): String {
        val transactions = transactionDao.getAllTransactionsList()
        val custom = customCategoryDao.getAllOnce()
        return CsvHelper.export(transactions, custom)
    }

    suspend fun importCsv(csvContent: String): CsvImportResult {
        val custom = customCategoryDao.getAllOnce()
        val result = CsvHelper.import(csvContent, custom)
        if (result.transactions.isNotEmpty()) {
            transactionDao.insertAll(result.transactions)
            WidgetUpdateHelper.updateAll(context)
        }
        return result
    }

    suspend fun getCurrentMonthSummary(): Triple<Long, Long, Long> {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH)
        val (start, end) = monthRange(year, month)
        val income = transactionDao.getMonthlyIncome(start, end).first()
        val expense = transactionDao.getMonthlyExpense(start, end).first()
        val budget = budgetDao.getBudgetOnce(year, month)?.amount ?: 0L
        return Triple(income, expense, budget)
    }

    private suspend fun checkBudgetOverrun(transactionDateMillis: Long) {
        val cal = Calendar.getInstance().apply { timeInMillis = transactionDateMillis }
        checkBudgetOverrun(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
    }

    private suspend fun checkBudgetOverrun(year: Int, month: Int) {
        if (!preferences.budgetAlertEnabled.first()) return

        val budget = budgetDao.getBudgetOnce(year, month) ?: return
        if (budget.amount <= 0) return

        val (start, end) = monthRange(year, month)
        val expense = transactionDao.getMonthlyExpense(start, end).first()
        if (expense <= budget.amount) return

        val monthKey = "$year-$month"
        if (preferences.lastBudgetAlertMonth.first() == monthKey) return

        BudgetNotificationHelper.showOverBudgetNotification(
            context = context,
            expense = expense,
            budget = budget.amount
        )
        preferences.setLastBudgetAlertMonth(monthKey)
    }

    private fun monthRange(year: Int, month: Int): Pair<Long, Long> {
        val start = Calendar.getInstance().apply {
            set(year, month, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val end = Calendar.getInstance().apply {
            set(year, month, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MONTH, 1)
        }.timeInMillis

        return start to end
    }
}
