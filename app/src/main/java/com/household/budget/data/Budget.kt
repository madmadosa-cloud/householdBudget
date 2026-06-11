package com.household.budget.data

import androidx.room.Entity

@Entity(tableName = "budgets", primaryKeys = ["year", "month"])
data class Budget(
    val year: Int,
    val month: Int,
    val amount: Long
)
