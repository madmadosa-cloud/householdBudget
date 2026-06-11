package com.household.budget.util

import com.household.budget.data.Categories
import com.household.budget.data.CsvImportResult
import com.household.budget.data.CustomCategory
import com.household.budget.data.Transaction
import com.household.budget.data.TransactionType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CsvHelper {
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.KOREA)
    private const val HEADER = "날짜,유형,카테고리,금액,메모"

    fun export(transactions: List<Transaction>, custom: List<CustomCategory> = emptyList()): String {
        val lines = buildList {
            add(HEADER)
            transactions.forEach { tx ->
                val category = Categories.findById(tx.categoryId, custom)?.name ?: tx.categoryId
                val type = if (tx.type == TransactionType.INCOME) "수입" else "지출"
                val date = dateFormat.format(Date(tx.dateMillis))
                val memo = tx.memo.replace("\"", "\"\"")
                add("$date,$type,$category,${tx.amount},\"$memo\"")
            }
        }
        return lines.joinToString("\n")
    }

    fun import(csvContent: String, custom: List<CustomCategory> = emptyList()): CsvImportResult {
        val lines = csvContent.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) {
            return CsvImportResult(0, 0, listOf("빈 파일입니다"))
        }

        val dataLines = if (lines.first().contains("날짜") || lines.first().lowercase().contains("date")) {
            lines.drop(1)
        } else {
            lines
        }

        val transactions = mutableListOf<Transaction>()
        val errors = mutableListOf<String>()
        var skipped = 0

        dataLines.forEachIndexed { index, line ->
            try {
                val parsed = parseLine(line, custom) ?: run {
                    skipped++
                    return@forEachIndexed
                }
                transactions.add(parsed)
            } catch (e: Exception) {
                errors.add("${index + 2}행: ${e.message}")
            }
        }

        return CsvImportResult(
            imported = transactions.size,
            skipped = skipped,
            errors = errors,
            transactions = transactions
        )
    }

    private fun parseLine(line: String, custom: List<CustomCategory>): Transaction? {
        val parts = parseCsvLine(line)
        if (parts.size < 4) return null

        val dateMillis = dateFormat.parse(parts[0])?.time ?: throw IllegalArgumentException("날짜 형식 오류")
        val type = when (parts[1].trim()) {
            "수입", "INCOME" -> TransactionType.INCOME
            "지출", "EXPENSE" -> TransactionType.EXPENSE
            else -> throw IllegalArgumentException("유형은 '수입' 또는 '지출'이어야 합니다")
        }
        val categoryId = findCategoryId(parts[2].trim(), type, custom)
            ?: throw IllegalArgumentException("알 수 없는 카테고리: ${parts[2]}")
        val amount = parts[3].trim().toLongOrNull()
            ?: throw IllegalArgumentException("금액 형식 오류")
        if (amount <= 0) throw IllegalArgumentException("금액은 0보다 커야 합니다")

        val memo = parts.getOrElse(4) { "" }.trim().removeSurrounding("\"")

        return Transaction(
            amount = amount,
            type = type,
            categoryId = categoryId,
            memo = memo,
            dateMillis = dateMillis
        )
    }

    private fun findCategoryId(name: String, type: TransactionType, custom: List<CustomCategory>): String? {
        Categories.forType(type, custom).find { it.name == name || it.id == name }?.let { return it.id }
        return null
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && !inQuotes -> inQuotes = true
                c == '"' && inQuotes -> {
                    if (i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                }
                c == ',' && !inQuotes -> {
                    result.add(current.toString())
                    current.clear()
                }
                else -> current.append(c)
            }
            i++
        }
        result.add(current.toString())
        return result
    }
}
