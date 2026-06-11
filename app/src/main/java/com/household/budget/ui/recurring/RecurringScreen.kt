package com.household.budget.ui.recurring

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.household.budget.data.Categories
import com.household.budget.data.RecurringTransaction
import com.household.budget.data.TransactionType
import com.household.budget.ui.theme.ExpenseRed
import com.household.budget.ui.theme.IncomeGreen
import com.household.budget.util.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringScreen(
    onNavigateBack: () -> Unit,
    viewModel: RecurringViewModel = viewModel()
) {
    val recurringList by viewModel.recurringList.collectAsStateWithLifecycle()
    val formState by viewModel.formState.collectAsStateWithLifecycle()
    val customCategories by viewModel.customCategories.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("반복 거래") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = viewModel::showAddDialog) {
                Icon(Icons.Default.Add, contentDescription = "반복 거래 추가")
            }
        }
    ) { padding ->
        if (recurringList.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("🔁", style = MaterialTheme.typography.headlineLarge)
                Spacer(modifier = Modifier.height(8.dp))
                Text("등록된 반복 거래가 없습니다", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("월세, 구독료 등을 등록하세요", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(recurringList, key = { it.id }) { recurring ->
                    RecurringItem(
                        recurring = recurring,
                        customCategories = customCategories,
                        onToggle = { viewModel.toggleActive(recurring) },
                        onDelete = { viewModel.deleteRecurring(recurring) }
                    )
                }
            }
        }
    }

    if (formState.showAddDialog) {
        AddRecurringDialog(
            formState = formState,
            onDismiss = viewModel::hideAddDialog,
            onTypeChange = viewModel::setType,
            onAmountChange = viewModel::setAmount,
            onCategoryChange = viewModel::setCategory,
            onMemoChange = viewModel::setMemo,
            onDayChange = viewModel::setDayOfMonth,
            onSave = viewModel::saveRecurring
        )
    }
}

@Composable
private fun RecurringItem(
    recurring: RecurringTransaction,
    customCategories: List<com.household.budget.data.CustomCategory>,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val category = Categories.findById(recurring.categoryId, customCategories)
    val isIncome = recurring.type == TransactionType.INCOME
    val color = if (isIncome) IncomeGreen else ExpenseRed

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (recurring.isActive) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${category?.emoji ?: "📦"} ${category?.name ?: "기타"}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "매월 ${recurring.dayOfMonth}일 · ${recurring.memo.ifBlank { "반복 거래" }}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = FormatUtils.formatCurrency(recurring.amount),
                    style = MaterialTheme.typography.titleMedium,
                    color = color
                )
            }
            Switch(checked = recurring.isActive, onCheckedChange = { onToggle() })
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "삭제", tint = ExpenseRed)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddRecurringDialog(
    formState: RecurringFormState,
    onDismiss: () -> Unit,
    onTypeChange: (TransactionType) -> Unit,
    onAmountChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onMemoChange: (String) -> Unit,
    onDayChange: (String) -> Unit,
    onSave: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("반복 거래 추가") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = formState.editType == TransactionType.EXPENSE,
                        onClick = { onTypeChange(TransactionType.EXPENSE) },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.weight(1f)
                    ) { Text("지출") }
                    SegmentedButton(
                        selected = formState.editType == TransactionType.INCOME,
                        onClick = { onTypeChange(TransactionType.INCOME) },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.weight(1f)
                    ) { Text("수입") }
                }
                OutlinedTextField(
                    value = formState.editAmountDisplayText,
                    onValueChange = onAmountChange,
                    label = { Text("금액") },
                    placeholder = { Text("예: 500,000") },
                    suffix = { Text("원") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = formState.editDayOfMonth,
                    onValueChange = onDayChange,
                    label = { Text("매월 며칠 (1~28)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    formState.categories.forEach { cat ->
                        FilterChip(
                            selected = formState.editCategoryId == cat.id,
                            onClick = { onCategoryChange(cat.id) },
                            label = { Text("${cat.emoji} ${cat.name}") }
                        )
                    }
                }
                OutlinedTextField(
                    value = formState.editMemo,
                    onValueChange = onMemoChange,
                    label = { Text("메모 (예: 월세, 넷플릭스)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onSave, enabled = formState.canSave) {
                Text("저장")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        }
    )
}
