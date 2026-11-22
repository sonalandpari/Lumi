package com.example.lumi.inventory

data class Outfit(
    val id: String,
    val name: String,
    val emoji: String,
    val items: List<String>,
    val unavailableReason: String? = null
)

// The boundary between Routines and Inventory.
// When Inventory exists, it will provide this instead of the placeholder below.
interface OutfitProvider {
    fun outfits(): List<Outfit>
}

// Placeholder outfits until Inventory exists
object SampleOutfitProvider : OutfitProvider {
    override fun outfits() = listOf(
        Outfit(
            "tee_jeans", "Tee + Jeans", "👕",
            listOf("White tee", "Blue jeans", "Sneakers")
        ),
        Outfit(
            "cozy_day", "Cozy Day", "🧥",
            listOf("Hoodie", "Joggers", "Slides")
        ),
        Outfit(
            "college_fit", "College Fit", "🎒",
            listOf("Shirt", "Trousers", "Loafers", "Watch")
        ),
        Outfit(
            "dressy", "Dressy", "✨",
            listOf("Shirt", "Skirt", "Shoes"),
            unavailableReason = "In laundry"
        )
    )
}

// The one line to change when Inventory exists
val outfitProvider: OutfitProvider = SampleOutfitProvider