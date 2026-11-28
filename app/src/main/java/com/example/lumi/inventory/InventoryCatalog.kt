package com.example.lumi.inventory

data class CatalogItem(
    val id: String,
    val name: String,
    val category: String = InventoryCategory.ESSENTIALS,
    val note: String = ""
)

// YOUR ITEM LIST: edit this file to add, rename or remove items, then press Run.
//
// Each item has a hidden id that links it to its Empty/Available status.
// Normally the id is made from the name: "Face wash" becomes "face_wash".
// If you rename an item and want to keep its status, pass the old id:
//     item("Laundry detergent", id = "detergent")
private fun item(
    name: String,
    id: String = name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_'),
    category: String = InventoryCategory.ESSENTIALS,
    note: String = ""
) = CatalogItem(id, name, category, note)

object InventoryCatalog {
    val items: List<CatalogItem> = listOf(
        // ---- Essentials (toiletries and household) ----
        item("Face wash"),
        item("Moisturiser"),
        item("Shampoo"),
        item("Detergent"),
        item ("Tooth Paste"),
        item ("Tooth Brush"),
        item ("Soap"),
        item ("Multani Mitti"),

        // Add more below, one per line. Example: item("Toothpaste"),
    )

    init {
        val duplicates = items.groupBy { it.id }.filter { it.value.size > 1 }.keys
        check(duplicates.isEmpty()) { "InventoryCatalog has duplicate items: $duplicates" }
    }
}