package com.household.budget.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class PreferencesRepository(private val context: Context) {

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        ThemeMode.entries.getOrElse(prefs[KEY_THEME]?.toInt() ?: 0) { ThemeMode.SYSTEM }
    }

    val budgetAlertEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_BUDGET_ALERT] ?: true
    }

    val lastBudgetAlertMonth: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[KEY_LAST_ALERT_MONTH]
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[KEY_THEME] = mode.ordinal }
    }

    suspend fun setBudgetAlertEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_BUDGET_ALERT] = enabled }
    }

    suspend fun setLastBudgetAlertMonth(monthKey: String) {
        context.dataStore.edit { it[KEY_LAST_ALERT_MONTH] = monthKey }
    }

    companion object {
        private val KEY_THEME = intPreferencesKey("theme_mode")
        private val KEY_BUDGET_ALERT = booleanPreferencesKey("budget_alert_enabled")
        private val KEY_LAST_ALERT_MONTH = stringPreferencesKey("last_budget_alert_month")
    }
}
