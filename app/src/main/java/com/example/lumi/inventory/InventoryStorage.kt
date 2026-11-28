package com.example.lumi.inventory

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

object InventoryCategory {
    const val ESSENTIALS = "essentials"
}

object ItemStatus {
    const val AVAILABLE = "AVAILABLE"
    const val EMPTY = "EMPTY"
    // "LOW" can be added later without changing the database
}

@Entity(tableName = "inventory_items")
data class InventoryItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String = InventoryCategory.ESSENTIALS,
    val status: String = ItemStatus.AVAILABLE,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val lastEmptiedAt: Long? = null,
    val lastRestockedAt: Long? = null
)

@Dao
interface InventoryDao {
    @Query("SELECT * FROM inventory_items WHERE category = :category ORDER BY name COLLATE NOCASE ASC")
    fun observeCategory(category: String): Flow<List<InventoryItem>>

    // For shopping mode later: everything that is empty, across all categories
    @Query("SELECT * FROM inventory_items WHERE status = 'EMPTY' ORDER BY category, name COLLATE NOCASE ASC")
    fun observeEmpty(): Flow<List<InventoryItem>>

    @Insert
    suspend fun insert(item: InventoryItem): Long

    @Update
    suspend fun update(item: InventoryItem)

    @Delete
    suspend fun delete(item: InventoryItem)
}