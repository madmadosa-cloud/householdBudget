package com.household.budget.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recurring_transactions")
data class RecurringTransaction(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val amount: Long,
    val type: TransactionType,
    val categoryId: String,
    val memo: String = "",
    val dayOfMonth: Int = 1,
    val isActive: Boolean = true,
    val lastProcessedYear: Int = -1,
    val lastProcessedMonth: Int = -1
)
