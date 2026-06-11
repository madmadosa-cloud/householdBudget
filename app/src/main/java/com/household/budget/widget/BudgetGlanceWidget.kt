package com.household.budget.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.household.budget.HouseholdBudgetApp
import com.household.budget.MainActivity
import com.household.budget.util.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

class BudgetGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val (income, expense, budget) = withContext(Dispatchers.IO) {
            val app = context.applicationContext as HouseholdBudgetApp
            app.repository.getCurrentMonthSummary()
        }
        val balance = income - expense
        val monthLabel = FormatUtils.formatMonth(
            Calendar.getInstance().get(Calendar.YEAR),
            Calendar.getInstance().get(Calendar.MONTH)
        )

        provideContent {
            GlanceTheme {
                BudgetWidgetContent(
                    monthLabel = monthLabel,
                    balance = balance,
                    income = income,
                    expense = expense,
                    budget = budget
                )
            }
        }
    }
}

@Composable
private fun BudgetWidgetContent(
    monthLabel: String,
    balance: Long,
    income: Long,
    expense: Long,
    budget: Long
) {
    val context = LocalContext.current
    val launchIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }

    Column(
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(ColorProvider(Color(0xFF4F46E5)))
            .padding(16.dp)
            .clickable(actionStartActivity(launchIntent)),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Text(
            text = "가계부 · $monthLabel",
            style = TextStyle(color = ColorProvider(Color.White.copy(alpha = 0.8f)), fontSize = 12.sp)
        )
        Spacer(modifier = GlanceModifier.height(4.dp))
        Text(
            text = FormatUtils.formatCurrency(balance),
            style = TextStyle(
                color = ColorProvider(Color.White),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
        )
        Spacer(modifier = GlanceModifier.height(12.dp))
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            WidgetStatChip("수입", FormatUtils.formatCurrency(income), Color(0xFF6EE7B7))
            Spacer(modifier = GlanceModifier.width(24.dp))
            WidgetStatChip("지출", FormatUtils.formatCurrency(expense), Color(0xFFFCA5A5))
        }
        if (budget > 0) {
            Spacer(modifier = GlanceModifier.height(8.dp))
            val percent = (expense * 100 / budget).toInt()
            val budgetColor = if (expense > budget) Color(0xFFFCA5A5) else Color(0xFFE0E7FF)
            Text(
                text = "예산 ${FormatUtils.formatCurrency(budget)} · ${percent}% 사용",
                style = TextStyle(color = ColorProvider(budgetColor), fontSize = 11.sp)
            )
        }
    }
}

@Composable
private fun WidgetStatChip(label: String, amount: String, color: Color) {
    Column {
        Text(
            text = label,
            style = TextStyle(color = ColorProvider(color.copy(alpha = 0.8f)), fontSize = 10.sp)
        )
        Text(
            text = amount,
            style = TextStyle(color = ColorProvider(color), fontSize = 13.sp, fontWeight = FontWeight.Medium)
        )
    }
}

class BudgetGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BudgetGlanceWidget()
}
