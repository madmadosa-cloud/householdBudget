package com.household.budget.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "custom_categories")
data class CustomCategory(
    @PrimaryKey
    val id: String,
    val name: String,
    val type: TransactionType,
    val emoji: String = "📌"
)
