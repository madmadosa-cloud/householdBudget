package com.household.budget.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll

object WidgetUpdateHelper {
    suspend fun updateAll(context: Context) {
        BudgetGlanceWidget().updateAll(context)
    }
}
