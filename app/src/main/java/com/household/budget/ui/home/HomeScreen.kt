package com.household.budget.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.household.budget.data.Categories
import com.household.budget.data.Transaction
import com.household.budget.data.TransactionType
import com.household.budget.ui.components.MonthSelector
import com.household.budget.ui.theme.ExpenseRed
import com.household.budget.ui.theme.ExpenseRedContainer
import com.household.budget.ui.theme.IncomeGreen
import com.household.budget.ui.theme.IncomeGreenContainer
import com.household.budget.ui.theme.Primary
import com.household.budget.ui.theme.PrimaryContainer
import com.household.budget.util.FormatUtils

@Composable
fun HomeScreen(
    viewModel: HomeViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            MonthSelector(
                year = uiState.year,
                month = uiState.month,
                onPrevious = viewModel::previousMonth,
                onNext = viewModel::nextMonth,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )

            SummaryCard(
                income = uiState.income,
                expense = uiState.expense,
                balance = uiState.balance,
                budget = uiState.budget,
                budgetRemaining = uiState.budgetRemaining,
                budgetUsagePercent = uiState.budgetUsagePercent,
                isOverBudget = uiState.isOverBudget,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "거래 내역",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            if (uiState.transactions.isEmpty()) {
                EmptyState(modifier = Modifier.weight(1f))
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.transactions, key = { it.id }) { transaction ->
                        SwipeableTransactionItem(
                            transaction = transaction,
                            customCategories = uiState.customCategories,
                            onDelete = { viewModel.deleteTransaction(transaction) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(
    income: Long,
    expense: Long,
    balance: Long,
    budget: Long,
    budgetRemaining: Long,
    budgetUsagePercent: Float,
    isOverBudget: Boolean,
    modifier: Modifier = Modifier
) {
    val hasBudget = budget > 0
    val mainLabel = if (hasBudget) "예산 잔액" else "이번 달 잔액"
    val mainAmount = if (hasBudget) budgetRemaining else balance
    val mainColor = when {
        hasBudget && isOverBudget -> ExpenseRed
        hasBudget -> Primary
        balance >= 0 -> Primary
        else -> ExpenseRed
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = PrimaryContainer)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = mainLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = FormatUtils.formatCurrency(mainAmount),
                style = MaterialTheme.typography.headlineLarge,
                color = mainColor,
                fontWeight = FontWeight.Bold
            )
            if (hasBudget) {
                Text(
                    text = "이번 달 잔액 ${FormatUtils.formatCurrency(balance)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SummaryChip(
                    label = "수입",
                    amount = income,
                    color = IncomeGreen,
                    containerColor = IncomeGreenContainer,
                    modifier = Modifier.weight(1f)
                )
                SummaryChip(
                    label = "지출",
                    amount = expense,
                    color = ExpenseRed,
                    containerColor = ExpenseRedContainer,
                    modifier = Modifier.weight(1f)
                )
            }
            if (hasBudget) {
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "예산 ${FormatUtils.formatCurrency(budget)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (isOverBudget) "초과!" else "${(budgetUsagePercent * 100).toInt()}%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isOverBudget) ExpenseRed else Primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { budgetUsagePercent.coerceAtMost(1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (isOverBudget) ExpenseRed else Primary,
                    trackColor = Primary.copy(alpha = 0.2f)
                )
            }
        }
    }
}

@Composable
private fun SummaryChip(
    label: String,
    amount: Long,
    color: androidx.compose.ui.graphics.Color,
    containerColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .padding(12.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = color)
        Text(
            text = FormatUtils.formatCurrency(amount),
            style = MaterialTheme.typography.titleMedium,
            color = color,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableTransactionItem(
    transaction: Transaction,
    customCategories: List<com.household.budget.data.CustomCategory>,
    onDelete: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else false
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ExpenseRed)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "삭제",
                    tint = androidx.compose.ui.graphics.Color.White
                )
            }
        }
    ) {
        TransactionItem(transaction = transaction, customCategories = customCategories)
    }
}

@Composable
private fun TransactionItem(
    transaction: Transaction,
    customCategories: List<com.household.budget.data.CustomCategory>
) {
    val category = Categories.findById(transaction.categoryId, customCategories)
    val isIncome = transaction.type == TransactionType.INCOME
    val amountColor = if (isIncome) IncomeGreen else ExpenseRed
    val prefix = if (isIncome) "+" else "-"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (isIncome) IncomeGreenContainer else ExpenseRedContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(text = category?.emoji ?: "📦", style = MaterialTheme.typography.titleMedium)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            ) {
                Text(
                    text = category?.name ?: "기타",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = FormatUtils.formatDate(transaction.dateMillis),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (transaction.memo.isNotBlank()) {
                    Text(
                        text = transaction.memo,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = "$prefix${FormatUtils.formatCurrency(transaction.amount)}",
                style = MaterialTheme.typography.titleMedium,
                color = amountColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = "📝", style = MaterialTheme.typography.headlineLarge)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "아직 거래 내역이 없습니다",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "하단 + 버튼으로 수입/지출을 추가하세요",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
