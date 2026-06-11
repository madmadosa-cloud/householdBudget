package com.household.budget.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.household.budget.data.AppRepository
import com.household.budget.data.Budget
import com.household.budget.data.ThemeMode
import com.household.budget.util.FormatUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val budgetAlertEnabled: Boolean = true,
    val budgetAmountText: String = "",
    val hasSavedBudget: Boolean = false,
    val budgetYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val budgetMonth: Int = Calendar.getInstance().get(Calendar.MONTH),
    val csvMessage: String? = null,
    val isExporting: Boolean = false,
    val isImporting: Boolean = false
) {
    val canSaveBudget: Boolean get() = budgetAmountText.isNotBlank()
}

private data class BudgetFormState(
    val isEditing: Boolean,
    val editDigits: String,
    val csvMessage: String?,
    val isExporting: Boolean,
    val isImporting: Boolean
)

class SettingsViewModel(private val repository: AppRepository) : ViewModel() {

    private val _isBudgetEditing = MutableStateFlow(false)
    private val _budgetEditDigits = MutableStateFlow("")
    private val _csvMessage = MutableStateFlow<String?>(null)
    private val _isExporting = MutableStateFlow(false)
    private val _isImporting = MutableStateFlow(false)

    private val cal = Calendar.getInstance()
    val budgetYear = cal.get(Calendar.YEAR)
    val budgetMonth = cal.get(Calendar.MONTH)

    private val repositoryState = combine(
        repository.themeMode,
        repository.budgetAlertEnabled,
        repository.getBudget(budgetYear, budgetMonth)
    ) { theme: ThemeMode, alertEnabled: Boolean, budget: Budget? ->
        Triple(theme, alertEnabled, budget)
    }

    private val formState = combine(
        _isBudgetEditing,
        _budgetEditDigits,
        _csvMessage,
        _isExporting,
        _isImporting
    ) { isEditing: Boolean, editDigits: String, csvMsg: String?, exporting: Boolean, importing: Boolean ->
        BudgetFormState(isEditing, editDigits, csvMsg, exporting, importing)
    }

    val uiState: StateFlow<SettingsUiState> = combine(repositoryState, formState) { triple, form ->
        val (theme, alertEnabled, budget) = triple
        val displayDigits = if (form.isEditing) {
            form.editDigits
        } else {
            budget?.amount?.toString() ?: ""
        }
        SettingsUiState(
            themeMode = theme,
            budgetAlertEnabled = alertEnabled,
            budgetAmountText = FormatUtils.formatDigitsWithCommas(displayDigits),
            hasSavedBudget = budget != null,
            budgetYear = budgetYear,
            budgetMonth = budgetMonth,
            csvMessage = form.csvMessage,
            isExporting = form.isExporting,
            isImporting = form.isImporting
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsUiState())

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setBudgetAlertEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setBudgetAlertEnabled(enabled) }
    }

    fun setBudgetAmount(text: String) {
        _isBudgetEditing.value = true
        _budgetEditDigits.value = FormatUtils.parseDigits(text)
    }

    fun saveBudget() {
        if (!_isBudgetEditing.value) return
        val amount = _budgetEditDigits.value.toLongOrNull() ?: return
        if (amount <= 0) return

        viewModelScope.launch {
            repository.setBudget(budgetYear, budgetMonth, amount)
            _isBudgetEditing.value = false
            _budgetEditDigits.value = ""
        }
    }

    fun deleteBudget() {
        viewModelScope.launch {
            repository.deleteBudget(budgetYear, budgetMonth)
            _isBudgetEditing.value = true
            _budgetEditDigits.value = ""
        }
    }

    fun exportCsv(onResult: (String) -> Unit) {
        viewModelScope.launch {
            _isExporting.value = true
            try {
                val csv = repository.exportCsv()
                onResult(csv)
                _csvMessage.value = "CSV보내기 완료"
            } catch (e: Exception) {
                _csvMessage.value = "보내기 실패: ${e.message}"
            } finally {
                _isExporting.value = false
            }
        }
    }

    fun importCsv(content: String) {
        viewModelScope.launch {
            _isImporting.value = true
            try {
                val result = repository.importCsv(content)
                _csvMessage.value = when {
                    result.errors.isNotEmpty() ->
                        "${result.imported}건 가져옴, ${result.errors.size}건 오류"
                    result.imported > 0 ->
                        "${result.imported}건 가져오기 완료 (건너뜀 ${result.skipped}건)"
                    else -> "가져올 데이터가 없습니다"
                }
            } catch (e: Exception) {
                _csvMessage.value = "가져오기 실패: ${e.message}"
            } finally {
                _isImporting.value = false
            }
        }
    }

    fun clearCsvMessage() {
        _csvMessage.value = null
    }

    class Factory(private val repository: AppRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SettingsViewModel(repository) as T
    }
}
