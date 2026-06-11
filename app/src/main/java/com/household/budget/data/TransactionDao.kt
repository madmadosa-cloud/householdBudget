package com.household.budget.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Query("SELECT * FROM transactions ORDER BY dateMillis DESC")
    fun getAllTransactions(): Flow<List<Transaction>>

    @Query(
        """
        SELECT * FROM transactions
        WHERE dateMillis >= :startMillis AND dateMillis < :endMillis
        ORDER BY dateMillis DESC
        """
    )
    fun getTransactionsForMonth(startMillis: Long, endMillis: Long): Flow<List<Transaction>>

    @Query(
        """
        SELECT COALESCE(SUM(amount), 0) FROM transactions
        WHERE type = 'INCOME'
        AND dateMillis >= :startMillis AND dateMillis < :endMillis
        """
    )
    fun getMonthlyIncome(startMillis: Long, endMillis: Long): Flow<Long>

    @Query(
        """
        SELECT COALESCE(SUM(amount), 0) FROM transactions
        WHERE type = 'EXPENSE'
        AND dateMillis >= :startMillis AND dateMillis < :endMillis
        """
    )
    fun getMonthlyExpense(startMillis: Long, endMillis: Long): Flow<Long>

    @Query(
        """
        SELECT categoryId, SUM(amount) as total FROM transactions
        WHERE type = 'EXPENSE'
        AND dateMillis >= :startMillis AND dateMillis < :endMillis
        GROUP BY categoryId
        ORDER BY total DESC
        """
    )
    fun getExpenseByCategory(startMillis: Long, endMillis: Long): Flow<List<CategoryTotal>>

    @Query("SELECT * FROM transactions ORDER BY dateMillis DESC")
    suspend fun getAllTransactionsList(): List<Transaction>

    @Insert
    suspend fun insert(transaction: Transaction)

    @Insert
    suspend fun insertAll(transactions: List<Transaction>)

    @Delete
    suspend fun delete(transaction: Transaction)
}

data class CategoryTotal(
    val categoryId: String,
    val total: Long
)
