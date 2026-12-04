package com.example.lumi.inventory

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

object InventoryCategory {
    const val ESSENTIALS = "essentials"
    const val CLOTHES = "clothes"
}

// How an item behaves
object ItemKind {
    const val CONSUMABLE = "CONSUMABLE" // Available / Empty
    const val WEARABLE = "WEARABLE"     // Available / In use / Laundry
}

object ItemStatus {
    const val AVAILABLE = "AVAILABLE"
    const val EMPTY = "EMPTY"
    const val IN_USE = "IN_USE"
    const val LAUNDRY = "LAUNDRY"
}

// Only the changing part is stored. What the items are lives in the catalog files.
// An item with no row here counts as Available.
@Entity(tableName = "item_states")
data class ItemState(
    @PrimaryKey val itemId: String,
    val status: String = ItemStatus.AVAILABLE,
    val updatedAt: Long = System.currentTimeMillis(),
    val lastEmptiedAt: Long? = null,
    val lastRestockedAt: Long? = null,
    @ColumnInfo(defaultValue = "0") val wearCount: Int = 0,
    val lastWornAt: Long? = null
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

    @Query("SELECT * FROM item_states WHERE itemId = :itemId")
    suspend fun get(itemId: String): ItemState?

    // In-use pieces last changed before today go back to Available
    @Query("UPDATE item_states SET status = 'AVAILABLE', updatedAt = :now WHERE status = 'IN_USE' AND updatedAt < :startOfToday")
    suspend fun releaseInUseBefore(now: Long, startOfToday: Long): Int
}

