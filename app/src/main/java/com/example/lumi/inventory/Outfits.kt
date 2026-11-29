package com.example.lumi.inventory

data class Outfit(
    val id: String,
    val name: String,
    val emoji: String,
    val items: List<String>,
    val unavailableReason: String? = null
)

// The boundary between Routines and Inventory.
interface OutfitProvider {
    fun outfits(): List<Outfit>
}

// YOUR OUTFITS: edit this list to add, rename or change outfits, then press Run.
// For now each outfit is a name plus a plain-text list of what it is made of.
// Later these become real links to your clothes in Inventory, so spell each
// item exactly the way it is spelled in your clothes list.
object MyOutfitProvider : OutfitProvider {
    override fun outfits() = listOf(
        Outfit(
            id = "outfit_1",
            name = "Outfit 1",
            emoji = "👗",
            items = listOf(
                "Pink Kurti", "Black Formal Pant", "Pink socks",
                "Peacock earrings", "Muffler"
            )
        ),
        Outfit(
            id = "outfit_2",
            name = "Outfit 2",
            emoji = "👗",
            items = listOf(
                "Black Cargo", "Purple Top", "Black socks",
                "Purple butterfly earrings"
            )
        ),
        Outfit(
            id = "outfit_3",
            name = "Outfit 3",
            emoji = "👗",
            items = listOf(
                "Black tank top", "Black Formal Pant", "Grey socks",
                "Gold teardrop earrings", "Heart necklace", "Grey Cardigan"
            )
        ),
        Outfit(
            id = "outfit_4",
            name = "Outfit 4",
            emoji = "👗",
            items = listOf(
                "White black top", "Black Plasso", "Red Cardigan",
                "Seashell earrings", "Black socks"
            )
        ),
        Outfit(
            id = "outfit_5",
            name = "Outfit 5",
            emoji = "👗",
            items = listOf(
                "Brown short kurti", "White jeans", "White socks",
                "Gold teardrop earrings", "Heart necklace"
            )
        ),
    )
}

// The one line to change when outfits come from Inventory
val outfitProvider: OutfitProvider = MyOutfitProvider