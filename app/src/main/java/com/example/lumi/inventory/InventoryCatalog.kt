package com.example.lumi.inventory

data class CatalogItem(
    val id: String,
    val name: String,
    val category: String = InventoryCategory.ESSENTIALS,
    val group: String = "",
    val note: String = ""
)

data class CatalogSection(val name: String, val items: List<CatalogItem>)

// YOUR ITEM LIST: edit this file to add, move, rename or remove items, then press Run.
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
) = CatalogItem(id = id, name = name, category = category, note = note)

// A group heading with its items underneath
private fun section(name: String, vararg items: CatalogItem) =
    CatalogSection(name, items.map { it.copy(group = name) })

object InventoryCatalog {
    val sections: List<CatalogSection> = listOf(
        section(
            "Toiletries",
            item("Tooth Paste"),
            item("Tooth Brush"),
            item("Soap"),
            item("Shampoo"),
            item("Body Scrubber"),
            item("")
        ),
        section(
            "Skin Care",
            item("Face wash"),
            item("Moisturiser"),
            item("Multani Mitti"),
            item ("Sunscreen")
        ),
        section(
            "Household",
            item("Detergent"),
        ),
        // To add a new group, copy a section(...) block and give it a name.
        // To add an item, add a line like item("Conditioner"), inside a group.
    )

    // All items in one flat list (other features, like shopping mode, will use this)
    val items: List<CatalogItem> = sections.flatMap { it.items }

    init {
        val duplicates = items.groupBy { it.id }.filter { it.value.size > 1 }.keys
        check(duplicates.isEmpty()) { "InventoryCatalog has duplicate items: $duplicates" }
    }
}