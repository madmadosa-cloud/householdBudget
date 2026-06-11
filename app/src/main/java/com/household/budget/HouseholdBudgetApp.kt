package com.household.budget

import android.app.Application
import com.household.budget.data.AppDatabase
import com.household.budget.data.AppRepository
import com.household.budget.data.PreferencesRepository
import com.household.budget.util.BudgetNotificationHelper
import com.household.budget.worker.RecurringWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class HouseholdBudgetApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val preferences: PreferencesRepository by lazy {
        PreferencesRepository(this)
    }

    val repository: AppRepository by lazy {
        val db = AppDatabase.getInstance(this)
        AppRepository(
            transactionDao = db.transactionDao(),
            budgetDao = db.budgetDao(),
            recurringDao = db.recurringTransactionDao(),
            customCategoryDao = db.customCategoryDao(),
            preferences = preferences,
            context = this
        )
    }

    override fun onCreate() {
        super.onCreate()
        BudgetNotificationHelper.createChannel(this)
        RecurringWorker.schedule(this)
        appScope.launch {
            repository.processRecurringTransactions()
        }
    }
}
