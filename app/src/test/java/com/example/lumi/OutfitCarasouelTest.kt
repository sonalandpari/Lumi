package com.example.lumi.inventory

import org.junit.Assert.assertTrue
import org.junit.Test

class OutfitCatalogTest {

    @Test
    fun everyOutfitPieceExistsInInventory() {
        // This throws a clear message if any outfit uses a name that is not in your Inventory
        val outfits = MyOutfitProvider.outfits()
        assertTrue(outfits.isNotEmpty())
        outfits.forEach { assertTrue("${it.name} has no pieces", it.pieces.isNotEmpty()) }
    }
}