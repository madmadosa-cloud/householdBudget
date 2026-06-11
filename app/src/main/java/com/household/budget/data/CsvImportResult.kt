package com.household.budget.data

data class CsvImportResult(
    val imported: Int,
    val skipped: Int,
    val errors: List<String>,
    val transactions: List<Transaction> = emptyList()
)
