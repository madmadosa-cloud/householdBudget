package com.household.budget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.household.budget.ui.add.AddTransactionViewModel
import com.household.budget.ui.category.CategoryManageViewModel
import com.household.budget.ui.home.HomeViewModel
import com.household.budget.ui.navigation.HouseholdBudgetNavGraph
import com.household.budget.ui.recurring.RecurringViewModel
import com.household.budget.ui.settings.SettingsViewModel
import com.household.budget.ui.stats.StatsViewModel
import com.household.budget.ui.theme.HouseholdBudgetTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as HouseholdBudgetApp
        val repository = app.repository

        setContent {
            val themeMode by app.preferences.themeMode.collectAsStateWithLifecycle(
                initialValue = com.household.budget.data.ThemeMode.SYSTEM
            )

            HouseholdBudgetTheme(themeMode = themeMode) {
                HouseholdBudgetNavGraph(
                    homeViewModelFactory = HomeViewModel.Factory(repository),
                    addViewModelFactory = AddTransactionViewModel.Factory(repository),
                    statsViewModelFactory = StatsViewModel.Factory(repository),
                    settingsViewModelFactory = SettingsViewModel.Factory(repository),
                    recurringViewModelFactory = RecurringViewModel.Factory(repository),
                    categoryManageViewModelFactory = CategoryManageViewModel.Factory(repository)
                )
            }
        }
    }
}
