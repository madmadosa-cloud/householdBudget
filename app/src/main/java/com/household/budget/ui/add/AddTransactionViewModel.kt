package com.household.budget.ui.add

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.household.budget.data.AppRepository
import com.household.budget.data.Categories
import com.household.budget.data.Category
import com.household.budget.data.Transaction
import com.household.budget.data.TransactionType
import com.household.budget.util.FormatUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AddTransactionUiState(
    val type: TransactionType = TransactionType.EXPENSE,
    val amountDigits: String = "",
    val selectedCategoryId: String = Categories.expense.first().id,
    val categories: List<Category> = Categories.expense,
    val memo: String = "",
    val dateMillis: Long = System.currentTimeMillis(),
    val showDatePicker: Boolean = false,
    val showAddCategoryDialog: Boolean = false,
    val newCategoryName: String = "",
    val newCategoryEmoji: String = "📌",
    val isSaving: Boolean = false,
    val saved: Boolean = false
) {
    val amountDisplayText: String get() = FormatUtils.formatDigitsWithCommas(amountDigits)
    val amount: Long? get() = amountDigits.toLongOrNull()?.takeIf { it > 0 }
    val selectedCategory: Category get() =
        categories.find { it.id == selectedCategoryId } ?: categories.first()
    val isValid: Boolean get() = amount != null
    val canAddCategory: Boolean get() = newCategoryName.trim().isNotEmpty()
}

data class FormState(
    val type: TransactionType = TransactionType.EXPENSE,
    val amountDigits: String = "",
    val selectedCategoryId: String = Categories.expense.first().id,
    val memo: String = "",
    val dateMillis: Long = System.currentTimeMillis(),
    val showDatePicker: Boolean = false,
    val showAddCategoryDialog: Boolean = false,
    val newCategoryName: String = "",
    val newCategoryEmoji: String = "📌",
    val isSaving: Boolean = false,
    val saved: Boolean = false
)

class AddTransactionViewModel(private val repository: AppRepository) : ViewModel() {

    private val _form = MutableStateFlow(FormState())

    val uiState: StateFlow<AddTransactionUiState> = _form
        .flatMapLatest { form ->
            repository.getCategoriesForType(form.type).map { categories ->
                val selectedId = if (categories.any { it.id == form.selectedCategoryId }) {
                    form.selectedCategoryId
                } else {
                    categories.firstOrNull()?.id ?: form.selectedCategoryId
                }
                AddTransactionUiState(
                    type = form.type,
                    amountDigits = form.amountDigits,
                    selectedCategoryId = selectedId,
                    categories = categories,
                    memo = form.memo,
                    dateMillis = form.dateMillis,
                    showDatePicker = form.showDatePicker,
                    showAddCategoryDialog = form.showAddCategoryDialog,
                    newCategoryName = form.newCategoryName,
                    newCategoryEmoji = form.newCategoryEmoji,
                    isSaving = form.isSaving,
                    saved = form.saved
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AddTransactionUiState())

    fun setType(type: TransactionType) {
        val defaultId = Categories.builtInForType(type).first().id
        _form.update { it.copy(type = type, selectedCategoryId = defaultId) }
    }

    fun setAmount(text: String) {
        _form.update { it.copy(amountDigits = FormatUtils.parseDigits(text)) }
    }

    fun selectCategory(category: Category) {
        _form.update { it.copy(selectedCategoryId = category.id) }
    }

    fun setMemo(memo: String) {
        _form.update { it.copy(memo = memo) }
    }

    fun showDatePicker() {
        _form.update { it.copy(showDatePicker = true) }
    }

    fun hideDatePicker() {
        _form.update { it.copy(showDatePicker = false) }
    }

    fun setDate(millis: Long) {
        _form.update { it.copy(dateMillis = millis, showDatePicker = false) }
    }

    fun showAddCategoryDialog() {
        _form.update { it.copy(showAddCategoryDialog = true, newCategoryName = "", newCategoryEmoji = "📌") }
    }

    fun hideAddCategoryDialog() {
        _form.update { it.copy(showAddCategoryDialog = false) }
    }

    fun setNewCategoryName(name: String) {
        _form.update { it.copy(newCategoryName = name) }
    }

    fun setNewCategoryEmoji(emoji: String) {
        _form.update { it.copy(newCategoryEmoji = emoji.take(2)) }
    }

    fun addCustomCategory() {
        val form = _form.value
        val name = form.newCategoryName.trim()
        if (name.isEmpty()) return

        viewModelScope.launch {
            val category = repository.addCustomCategory(name, form.type, form.newCategoryEmoji)
            _form.update {
                it.copy(
                    selectedCategoryId = category.id,
                    showAddCategoryDialog = false,
                    newCategoryName = "",
                    newCategoryEmoji = "📌"
                )
            }
        }
    }

    fun save() {
        val state = uiState.value
        val amount = state.amount ?: return

        viewModelScope.launch {
            _form.update { it.copy(isSaving = true) }
            repository.addTransaction(
                Transaction(
                    amount = amount,
                    type = state.type,
                    categoryId = state.selectedCategoryId,
                    memo = state.memo.trim(),
                    dateMillis = state.dateMillis
                )
            )
            _form.update { it.copy(isSaving = false, saved = true) }
        }
    }

    class Factory(private val repository: AppRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            AddTransactionViewModel(repository) as T
    }
}
