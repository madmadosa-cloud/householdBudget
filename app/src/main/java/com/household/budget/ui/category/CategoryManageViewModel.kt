package com.household.budget.ui.category

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.household.budget.data.AppRepository
import com.household.budget.data.CustomCategory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CategoryManageViewModel(private val repository: AppRepository) : ViewModel() {

    val customCategories = repository.getCustomCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun deleteCategory(category: CustomCategory) {
        viewModelScope.launch {
            repository.deleteCustomCategory(category.id)
        }
    }

    class Factory(private val repository: AppRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            CategoryManageViewModel(repository) as T
    }
}
