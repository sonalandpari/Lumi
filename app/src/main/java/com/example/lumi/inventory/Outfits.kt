package com.example.lumi.inventory

// An outfit is made of real pieces from your Inventory.
data class Outfit(
    val id: String,
    val name: String,
    val emoji: String,
    val pieces: List<CatalogItem>
)

// The boundary between Routines and Inventory.
interface OutfitProvider {
    fun outfits(): List<Outfit>
}

private fun slugOf(name: String) = name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')

// Looks each name up in your Inventory. A name that isn't found is reported clearly.
private fun outfit(id: String, name: String, emoji: String, vararg pieceNames: String): Outfit {
    val byId = Inventory.items.associateBy { it.id }
    val missing = pieceNames.filter { slugOf(it) !in byId }
    check(missing.isEmpty()) {
        "Outfit \"$name\" uses clothes that are not in your Inventory: $missing. " +
                "Check the spelling against ClothesCatalog.kt."
    }
    return Outfit(id, name, emoji, pieceNames.map { byId.getValue(slugOf(it)) })
}

// YOUR OUTFITS: edit this list, then press Run.
// Spell each piece exactly as it is in ClothesCatalog.kt.
object MyOutfitProvider : OutfitProvider {
    override fun outfits() = listOf(
        outfit(
            "outfit_1", "Outfit 1", "👗",
            "Pink Kurti", "Black Formal Pant", "Pink socks", "Peacock earrings", "Muffler"
        ),
        outfit(
            "outfit_2", "Outfit 2", "👗",
            "Black Cargo", "Purple Top", "Black socks 1", "Purple butterfly earrings"
        ),
        outfit(
            "outfit_3", "Outfit 3", "👗",
            "Black tank top", "Black Formal Pant", "Grey socks", "Gold teardrop earrings",
            "Heart necklace", "Grey Cardigan"
        ),
        outfit(
            "outfit_4", "Outfit 4", "👗",
            "White black top", "Black Plasso", "Red Cardigan", "Seashell earrings", "Black socks 2"
        ),
        outfit(
            "outfit_5", "Outfit 5", "👗",
            "Brown short kurti", "White jeans", "White socks", "Gold teardrop earrings",
            "Heart necklace"
        ),
    )
}

// The one line to change if outfits ever come from somewhere else
val outfitProvider: OutfitProvider = MyOutfitProvider