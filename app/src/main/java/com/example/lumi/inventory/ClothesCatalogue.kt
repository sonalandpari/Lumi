package com.example.lumi.inventory

private fun slug(name: String) = name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')

// WEAR LIMITS: how many wears before a piece goes to Laundry. Change any number below.
private val TOP: Int? = 1      // tops, dresses, kurtis, fancy wear
private val BOTTOM: Int? = 7   // pants, jeans, cargos, shorts
private val LAYER: Int? = 5    // cardigans, jackets, hoodies
private val SOCKS: Int? = 1
private val NONE: Int? = null  // no automatic rule (belts, jewellery, towels, bedding)

private const val FANCY_PLACE = "Middle Wardrobe, last shelf"
private const val HOOKS = "Hooks"
private const val TOP_SHELF = "Wardrobe, top shelf"

// One piece of clothing. limit = wears before it goes to Laundry (NONE = no automatic rule).
// Normally the id is made from the name. To rename a piece and keep its history,
// pass the old id:  wear("New name", TOP, id = "old_name")
private fun wear(
    name: String,
    limit: Int? = 1,
    place: String = "",
    note: String = "",
    id: String = slug(name)
) = CatalogItem(
    id = id,
    name = name,
    category = InventoryCategory.CLOTHES,
    note = note,
    kind = ItemKind.WEARABLE,
    wearLimit = limit,
    place = place
)

// A card with its pieces inside. The emoji line is optional.
private fun wearSection(name: String, vararg items: CatalogItem, emoji: String = "👚") =
    CatalogSection(name, items.map { it.copy(group = name) }, emoji)

object ClothesCatalog {
    val sections: List<CatalogSection> = listOf(
        wearSection(
            "Everyday clothes",
            wear("Dress top", TOP),
            wear("Black Plasso", BOTTOM),
            wear("Black Cargo", BOTTOM),
            wear("Brown short kurti", TOP),
            wear("Black & pink wool top", TOP),
            wear("Pink Kurti", TOP),
            wear("Pink Formal Pant", BOTTOM),
            wear("Black Formal Pant", BOTTOM),
            wear("White flowy top", TOP),
            wear("Pink stripy top", TOP),
            wear("Black tank top", TOP),
            wear("Jeans", BOTTOM),
            wear("Blue belt", NONE),
            wear("Beige Belt", NONE),
            wear("White black dress", TOP),
            wear("White black top", TOP),
            wear("Purple Top", TOP),
            wear("Dark Stripy top", TOP),
            wear("White jeans", BOTTOM),
            wear("Faux Denim Jacket", LAYER),
            wear("White Flowy dress", TOP),
            wear("Grey Cardigan", LAYER),
            wear("Red Cardigan", LAYER),
            emoji = "👚",
        ),
        wearSection(
            "Room only",
            wear("Navy Blue Top", TOP),
            wear("Pink bow top", TOP),
            wear("Denim Shorts", BOTTOM),
            wear("Navy Blue Long Top", TOP),
            wear("Wine cargo", BOTTOM),
            wear("Black yoga pant", BOTTOM),
            wear("Navy Blue Cargo", BOTTOM),
            wear("Pink oversized shirt", TOP, note = "Can't find it"),
            emoji = "🏠",
        ),
        wearSection(
            "Socks",
            wear("Pink socks", SOCKS),
            wear("Black socks 1", SOCKS),
            wear("Black socks 2", SOCKS),
            wear("Grey socks", SOCKS),
            wear("White socks", SOCKS),
            emoji = "🧦",
        ),
        wearSection(
            "Accessories",
            wear("Peacock earrings", NONE),
            wear("Purple butterfly earrings", NONE),
            wear("Gold teardrop earrings", NONE),
            wear("Seashell earrings", NONE),
            wear("Heart necklace", NONE),
            emoji = "💎",
        ),
        wearSection(
            "Delicates and fancy wear",
            wear("Orange Gown", TOP, FANCY_PLACE),
            wear("Pink Chunni", TOP, FANCY_PLACE),
            wear("Wine Saree", TOP, FANCY_PLACE),
            wear("Golden Blouse", TOP, FANCY_PLACE),
            wear("Petticoat", TOP, FANCY_PLACE),
            wear("Pink Dress", TOP, FANCY_PLACE),
            wear("Wine Bodycon", TOP, FANCY_PLACE),
            wear("Red Mini-Dress", TOP, FANCY_PLACE),
            emoji = "👗",
        ),
        wearSection(
            "Warm clothes",
            wear("Pink Hoodie", LAYER, HOOKS),
            wear("Orange Jacket", LAYER, HOOKS),
            wear("Muffler", LAYER, HOOKS),
            emoji = "🧥",
        ),
        wearSection(
            "Towels and bedding",
            wear("Orange Blanket", NONE, TOP_SHELF),
            wear("Pink Blanket", NONE, TOP_SHELF),
            wear("Purple Bedsheet", NONE, TOP_SHELF, note = "With 2 pillow covers"),
            wear("Purple & white bedsheets", NONE, TOP_SHELF, note = "With 2 pillow covers"),
            wear("Yellow & white Bedsheet", NONE, TOP_SHELF),
            wear("Pink Towel", NONE, TOP_SHELF),
            wear("Brown & white Towel", NONE, TOP_SHELF),
            wear("Blue Hand Towel", NONE, TOP_SHELF),
            wear("Brown Hand Towel", NONE, TOP_SHELF),
            wear("Purple & white face towel", NONE, TOP_SHELF),
            emoji = "🛏️",
        ),
        // To add a card, copy a wearSection(...) block. To add a piece, add a wear("Name", TOP) line.
    )
}

// Everything in the Inventory, in one place. The screens read from here.
object Inventory {
    val sections: List<CatalogSection> = InventoryCatalog.sections + ClothesCatalog.sections
    val items: List<CatalogItem> = sections.flatMap { it.items }

    init {
        val duplicates = items.groupBy { it.id }.filter { it.value.size > 1 }.keys
        check(duplicates.isEmpty()) { "Inventory has duplicate items: $duplicates" }
        val sameNames = sections.groupBy { it.name }.filter { it.value.size > 1 }.keys
        check(sameNames.isEmpty()) { "Inventory has duplicate section names: $sameNames" }
    }
}