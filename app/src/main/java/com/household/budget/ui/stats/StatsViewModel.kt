package com.household.budget.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.household.budget.data.AppRepository
import com.household.budget.data.Categories
import com.household.budget.data.CategoryTotal
import com.household.budget.data.CustomCategory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar

data class CategoryStat(
    val categoryId: String,
    val name: String,
    val emoji: String,
    val amount: Long,
    val percentage: Float
)

data class StatsUiState(
    val year: Int = Calendar.getInstance().get(Calendar.YEAR),
    val month: Int = Calendar.getInstance().get(Calendar.MONTH),
    val totalExpense: Long = 0,
    val categoryStats: List<CategoryStat> = emptyList()
)

class StatsViewModel(private val repository: AppRepository) : ViewModel() {

    private val _currentDate = MutableStateFlow(
        Calendar.getInstance().let { it.get(Calendar.YEAR) to it.get(Calendar.MONTH) }
    )

    val uiState = _currentDate
        .flatMapLatest { (year, month) ->
            combine(
                repository.getMonthlyExpense(year, month),
                repository.getExpenseByCategory(year, month),
                repository.getCustomCategories()
            ) { totalExpense, categoryTotals, customCategories ->
                buildStatsUiState(year, month, totalExpense, categoryTotals, customCategories)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StatsUiState())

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

    private fun buildStatsUiState(
        year: Int,
        month: Int,
        totalExpense: Long,
        categoryTotals: List<CategoryTotal>,
        customCategories: List<CustomCategory>
    ): StatsUiState {
        val stats = categoryTotals.map { ct ->
            val category = Categories.findById(ct.categoryId, customCategories)
            CategoryStat(
                categoryId = ct.categoryId,
                name = category?.name ?: "기타",
                emoji = category?.emoji ?: "📦",
                amount = ct.total,
                percentage = if (totalExpense > 0) ct.total.toFloat() / totalExpense else 0f
            )
        }
        return StatsUiState(year, month, totalExpense, stats)
    }

    class Factory(private val repository: AppRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            StatsViewModel(repository) as T
    }
}
