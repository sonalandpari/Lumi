package com.example.lumi.inventory

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.DeleteTable
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.AutoMigrationSpec

// This database holds real data. It must never wipe itself.
// Changes to its structure are made with migrations, using the exported schema files.
@Database(
    entities = [ItemState::class],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2, spec = InventoryDatabase.Migration1To2::class)]
)
abstract class InventoryDatabase : RoomDatabase() {
    abstract fun inventoryDao(): InventoryDao

    // Version 1 stored the item list itself. From version 2 the list lives in InventoryCatalog.
    @DeleteTable(tableName = "inventory_items")
    class Migration1To2 : AutoMigrationSpec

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