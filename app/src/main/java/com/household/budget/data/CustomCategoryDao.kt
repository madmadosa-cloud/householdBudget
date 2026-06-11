package com.household.budget.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomCategoryDao {

    @Query("SELECT * FROM custom_categories WHERE type = :type ORDER BY name ASC")
    fun getByType(type: TransactionType): Flow<List<CustomCategory>>

    @Query("SELECT * FROM custom_categories ORDER BY type ASC, name ASC")
    fun getAll(): Flow<List<CustomCategory>>

    @Query("SELECT * FROM custom_categories")
    suspend fun getAllOnce(): List<CustomCategory>

    @Query("SELECT * FROM custom_categories WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CustomCategory?

    @Insert
    suspend fun insert(category: CustomCategory)

    @Delete
    suspend fun delete(category: CustomCategory)
}
