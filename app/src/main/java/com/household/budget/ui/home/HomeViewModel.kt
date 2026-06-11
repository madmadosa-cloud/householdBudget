package com.household.budget.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.household.budget.data.AppRepository
import com.household.budget.data.CustomCategory
import com.household.budget.data.Transaction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class HomeUiState(
    val year: Int = Calendar.getInstance().get(Calendar.YEAR),
    val month: Int = Calendar.getInstance().get(Calendar.MONTH),
    val income: Long = 0,
    val expense: Long = 0,
    val budget: Long = 0,
    val transactions: List<Transaction> = emptyList(),
    val customCategories: List<CustomCategory> = emptyList()
) {
    val balance: Long get() = income - expense
    val budgetRemaining: Long get() = budget - expense
    val budgetUsagePercent: Float get() =
        if (budget > 0) (expense.toFloat() / budget).coerceIn(0f, 1.5f) else 0f
    val isOverBudget: Boolean get() = budget > 0 && expense > budget
}

class HomeViewModel(private val repository: AppRepository) : ViewModel() {

    private val _currentDate = MutableStateFlow(
        Calendar.getInstance().let { it.get(Calendar.YEAR) to it.get(Calendar.MONTH) }
    )

    val uiState: StateFlow<HomeUiState> = _currentDate
        .flatMapLatest { (year, month) ->
            combine(
                repository.getMonthlyIncome(year, month),
                repository.getMonthlyExpense(year, month),
                repository.getBudget(year, month),
                repository.getTransactionsForMonth(year, month),
                repository.getCustomCategories()
            ) { income, expense, budget, transactions, customCategories ->
                HomeUiState(
                    year = year,
                    month = month,
                    income = income,
                    expense = expense,
                    budget = budget?.amount ?: 0,
                    transactions = transactions,
                    customCategories = customCategories
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    fun previousMonth() {
        _currentDate.value = _currentDate.value.let { (year, month) ->
            if (month == 0) year - 1 to 11 else year to month - 1
        }
    }

    fun nextMonth() {
        _currentDate.value = _currentDate.value.let { (year, month) ->
            if (month == 11) year + 1 to 0 else year to month + 1
        }
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction)
        }
    }

    class Factory(private val repository: AppRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            HomeViewModel(repository) as T
    }
}
