package com.example.lumi.inventory

import android.content.Context
import androidx.room.withTransaction
import java.util.Calendar

// What happened when an outfit was worn
data class WearResult(val toLaundry: List<String>, val inUse: List<String>)

// The wear rule for ONE piece. Plain logic, so it can be tested without the phone.
fun nextStateAfterWearing(current: ItemState?, piece: CatalogItem, now: Long): ItemState {
    val worn = (current?.wearCount ?: 0) + 1
    val limit = piece.wearLimit
    val status =
        if (limit != null && worn >= limit) ItemStatus.LAUNDRY else ItemStatus.IN_USE
    return ItemState(
        itemId = piece.id,
        status = status,
        updatedAt = now,
        lastEmptiedAt = current?.lastEmptiedAt,
        lastRestockedAt = current?.lastRestockedAt,
        wearCount = worn,
        lastWornAt = now
    )
}

fun startOfDayMillis(millis: Long): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = millis
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

// Applies the wear rule to every wearable piece of an outfit, all or nothing.
suspend fun markOutfitWorn(
    context: Context,
    outfit: Outfit,
    now: Long = System.currentTimeMillis()
): WearResult {
    val db = InventoryDatabase.get(context)
    val dao = db.inventoryDao()
    val toLaundry = mutableListOf<String>()
    val inUse = mutableListOf<String>()
    db.withTransaction {
        for (piece in outfit.pieces) {
            if (piece.kind != ItemKind.WEARABLE) continue
            val next = nextStateAfterWearing(dao.get(piece.id), piece, now)
            dao.upsert(next)
            if (next.status == ItemStatus.LAUNDRY) toLaundry.add(piece.name) else inUse.add(piece.name)
        }
    }
    return WearResult(toLaundry, inUse)
}

// In-use pieces from an earlier day become Available again.
suspend fun releaseStaleInUse(context: Context, now: Long = System.currentTimeMillis()) {
    InventoryDatabase.get(context).inventoryDao()
        .releaseInUseBefore(now, startOfDayMillis(now))
}


// What WOULD happen if this outfit were worn now. Changes nothing.
suspend fun previewOutfitWorn(
    context: Context,
    outfit: Outfit,
    now: Long = System.currentTimeMillis()
): WearResult {
    val dao = InventoryDatabase.get(context).inventoryDao()
    val toLaundry = mutableListOf<String>()
    val inUse = mutableListOf<String>()
    for (piece in outfit.pieces) {
        if (piece.kind != ItemKind.WEARABLE) continue
        val next = nextStateAfterWearing(dao.get(piece.id), piece, now)
        if (next.status == ItemStatus.LAUNDRY) toLaundry.add(piece.name) else inUse.add(piece.name)
    }
    return WearResult(toLaundry, inUse)
}