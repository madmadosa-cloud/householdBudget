package com.household.budget.data

data class Category(
    val id: String,
    val name: String,
    val type: TransactionType,
    val emoji: String,
    val isCustom: Boolean = false
)

object Categories {
    val income = listOf(
        Category("salary", "급여", TransactionType.INCOME, "💰"),
        Category("bonus", "보너스", TransactionType.INCOME, "🎁"),
        Category("investment", "투자수익", TransactionType.INCOME, "📈"),
        Category("other_income", "기타수입", TransactionType.INCOME, "💵")
    )

    val expense = listOf(
        Category("food", "식비", TransactionType.EXPENSE, "🍽️"),
        Category("transport", "교통", TransactionType.EXPENSE, "🚌"),
        Category("shopping", "쇼핑", TransactionType.EXPENSE, "🛍️"),
        Category("housing", "주거", TransactionType.EXPENSE, "🏠"),
        Category("utilities", "공과금", TransactionType.EXPENSE, "💡"),
        Category("health", "의료", TransactionType.EXPENSE, "🏥"),
        Category("education", "교육", TransactionType.EXPENSE, "📚"),
        Category("entertainment", "여가", TransactionType.EXPENSE, "🎮"),
        Category("other_expense", "기타지출", TransactionType.EXPENSE, "📦")
    )

    fun builtInForType(type: TransactionType): List<Category> =
        when (type) {
            TransactionType.INCOME -> income
            TransactionType.EXPENSE -> expense
        }

    fun fromCustom(custom: CustomCategory): Category =
        Category(custom.id, custom.name, custom.type, custom.emoji, isCustom = true)

    fun forType(type: TransactionType, custom: List<CustomCategory> = emptyList()): List<Category> =
        builtInForType(type) + custom.filter { it.type == type }.map { fromCustom(it) }

    fun findById(id: String, custom: List<CustomCategory> = emptyList()): Category? =
        (income + expense).find { it.id == id }
            ?: custom.find { it.id == id }?.let { fromCustom(it) }

    fun findByName(name: String, type: TransactionType, custom: List<CustomCategory> = emptyList()): Category? =
        forType(type, custom).find { it.name == name }
}
