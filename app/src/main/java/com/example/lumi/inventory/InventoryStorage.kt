package com.example.lumi.inventory

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

object InventoryCategory {
    const val ESSENTIALS = "essentials"
}

object ItemStatus {
    const val AVAILABLE = "AVAILABLE"
    const val EMPTY = "EMPTY"
    // "LOW" can be added later without changing the database
}

// Only the changing part is stored. What the items are lives in InventoryCatalog.
// An item with no row here counts as Available.
@Entity(tableName = "item_states")
data class ItemState(
    @PrimaryKey val itemId: String,
    val status: String = ItemStatus.AVAILABLE,
    val updatedAt: Long = System.currentTimeMillis(),
    val lastEmptiedAt: Long? = null,
    val lastRestockedAt: Long? = null
)

@Dao
interface InventoryDao {
    @Query("SELECT * FROM item_states")
    fun observeAll(): Flow<List<ItemState>>

    // For shopping mode later: the ids of everything that is empty
    @Query("SELECT * FROM item_states WHERE status = 'EMPTY'")
    fun observeEmpty(): Flow<List<ItemState>>

    @Upsert
    suspend fun upsert(state: ItemState)
}