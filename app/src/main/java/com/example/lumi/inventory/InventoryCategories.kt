package com.example.lumi.inventory

data class CatalogCategory(
    val id: String,
    val name: String,
    val emoji: String,
    val sections: List<CatalogSection>
) {
    val items: List<CatalogItem> get() = sections.flatMap { it.items }
}

// THE CATEGORY LIST: every category here becomes a card on the Inventory home screen.
// To add a category, add a line below. Its items live in their own catalog file.
object InventoryCategories {
    val all: List<CatalogCategory> = listOf(
        CatalogCategory("essentials", "Essentials", "🧴", InventoryCatalog.sections),
        // Clothes and the other categories will be added here
    )
}