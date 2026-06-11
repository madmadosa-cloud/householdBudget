package com.household.budget.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val amount: Long,
    val type: TransactionType,
    val categoryId: String,
    val memo: String = "",
    val dateMillis: Long = System.currentTimeMillis()
)
