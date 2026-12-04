package com.example.lumi.inventory

import org.junit.Assert.assertEquals
import org.junit.Test

class WearRulesTest {

    private fun piece(limit: Int?) = CatalogItem(
        id = "x",
        name = "X",
        category = InventoryCategory.CLOTHES,
        kind = ItemKind.WEARABLE,
        wearLimit = limit
    )

    @Test
    fun limitOfOne_goesToLaundryOnFirstWear() {
        val next = nextStateAfterWearing(null, piece(1), 1000L)
        assertEquals(ItemStatus.LAUNDRY, next.status)
        assertEquals(1, next.wearCount)
    }

    @Test
    fun belowTheLimit_isInUse_andCountGoesUp() {
        val current = ItemState(itemId = "x", wearCount = 2)
        val next = nextStateAfterWearing(current, piece(7), 1000L)
        assertEquals(ItemStatus.IN_USE, next.status)
        assertEquals(3, next.wearCount)
    }

    @Test
    fun theWearThatReachesTheLimit_goesToLaundry() {
        val current = ItemState(itemId = "x", wearCount = 6)
        val next = nextStateAfterWearing(current, piece(7), 1000L)
        assertEquals(ItemStatus.LAUNDRY, next.status)
        assertEquals(7, next.wearCount)
    }

    @Test
    fun noLimit_isNeverSentToLaundry() {
        val current = ItemState(itemId = "x", wearCount = 50)
        val next = nextStateAfterWearing(current, piece(null), 1000L)
        assertEquals(ItemStatus.IN_USE, next.status)
        assertEquals(51, next.wearCount)
    }

    @Test
    fun setsTheWornTime_andKeepsOtherHistory() {
        val current = ItemState(itemId = "x", lastEmptiedAt = 5L, lastRestockedAt = 6L)
        val next = nextStateAfterWearing(current, piece(7), 1234L)
        assertEquals(1234L, next.lastWornAt)
        assertEquals(1234L, next.updatedAt)
        assertEquals(5L, next.lastEmptiedAt)
        assertEquals(6L, next.lastRestockedAt)
    }
}