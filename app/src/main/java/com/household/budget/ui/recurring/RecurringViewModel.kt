package com.household.budget.ui.recurring

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.household.budget.data.AppRepository
import com.household.budget.data.Categories
import com.household.budget.data.Category
import com.household.budget.data.CustomCategory
import com.household.budget.data.RecurringTransaction
import com.household.budget.data.TransactionType
import com.household.budget.util.FormatUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RecurringFormState(
    val showAddDialog: Boolean = false,
    val editAmountDigits: String = "",
    val editType: TransactionType = TransactionType.EXPENSE,
    val editCategoryId: String = Categories.expense.first().id,
    val editMemo: String = "",
    val editDayOfMonth: String = "1",
    val categories: List<Category> = Categories.expense
) {
    val editAmountDisplayText: String get() = FormatUtils.formatDigitsWithCommas(editAmountDigits)
    val editDay: Int? get() = editDayOfMonth.toIntOrNull()?.coerceIn(1, 28)
    val editAmount: Long? get() = editAmountDigits.toLongOrNull()?.takeIf { it > 0 }
    val canSave: Boolean get() = editAmount != null && editDay != null
}

class RecurringViewModel(private val repository: AppRepository) : ViewModel() {

    private val _form = MutableStateFlow(RecurringFormState())

    val formState: StateFlow<RecurringFormState> = _form
        .flatMapLatest { form ->
            repository.getCategoriesForType(form.editType).map { categories ->
                val categoryId = if (categories.any { it.id == form.editCategoryId }) {
                    form.editCategoryId
                } else {
                    categories.firstOrNull()?.id ?: form.editCategoryId
                }
                form.copy(categories = categories, editCategoryId = categoryId)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RecurringFormState())

    val recurringList = repository.getRecurringTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customCategories = repository.getCustomCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun showAddDialog() {
        _form.update { RecurringFormState(showAddDialog = true) }
    }

    fun hideAddDialog() {
        _form.update { RecurringFormState() }
    }

    fun setType(type: TransactionType) {
        _form.update {
            it.copy(
                editType = type,
                editCategoryId = Categories.builtInForType(type).first().id
            )
        }
    }

    fun setAmount(text: String) {
        _form.update { it.copy(editAmountDigits = FormatUtils.parseDigits(text)) }
    }

    fun setCategory(categoryId: String) {
        _form.update { it.copy(editCategoryId = categoryId) }
    }

    fun setMemo(memo: String) {
        _form.update { it.copy(editMemo = memo) }
    }

    fun setDayOfMonth(text: String) {
        _form.update { it.copy(editDayOfMonth = text.filter { c -> c.isDigit() }.take(2)) }
    }

    fun saveRecurring() {
        val state = formState.value
        val amount = state.editAmount ?: return
        val day = state.editDay ?: return

        viewModelScope.launch {
            repository.addRecurringTransaction(
                RecurringTransaction(
                    amount = amount,
                    type = state.editType,
                    categoryId = state.editCategoryId,
                    memo = state.editMemo.trim(),
                    dayOfMonth = day
                )
            )
            hideAddDialog()
        }
    }

    fun toggleActive(recurring: RecurringTransaction) {
        viewModelScope.launch {
            repository.toggleRecurringActive(recurring)
        }
    }

    fun deleteRecurring(recurring: RecurringTransaction) {
        viewModelScope.launch {
            repository.deleteRecurringTransaction(recurring)
        }
    }

    class Factory(private val repository: AppRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            RecurringViewModel(repository) as T
    }
}
