package com.example.lumi.inventory

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

// This database holds real data. It must never wipe itself.
// Changes to its structure are made with migrations, using the exported schema files.
@Database(
    entities = [InventoryItem::class],
    version = 1,
    exportSchema = true
)
abstract class InventoryDatabase : RoomDatabase() {
    abstract fun inventoryDao(): InventoryDao

    companion object {
        @Volatile
        private var instance: InventoryDatabase? = null

        fun get(context: Context): InventoryDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    InventoryDatabase::class.java,
                    "inventory.db"
                ).build().also { instance = it }
            }
    }
}