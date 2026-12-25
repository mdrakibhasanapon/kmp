package com.codexrakib.webscraping.data

import androidx.compose.runtime.Immutable
import com.codexrakib.webscraping.model.GadgetCategory
import com.codexrakib.webscraping.model.GadgetProduct

enum class AttributeFilterKey(val label: String) {
    OS("OS"),
    VARIANTS("Variants"),
    BRAND("Brand"),
    PROCESSOR("Processor"),
    RAM("RAM"),
    STORAGE("Storage / SSD"),
    FEATURE("Features"),
}

@Immutable
data class CategoryFilterOption(
    val id: String,
    val label: String = id,
    val key: AttributeFilterKey,
)

@Immutable
data class CategoryFilterGroup(
    val key: AttributeFilterKey,
    val title: String,
    val options: List<CategoryFilterOption>,
)

fun buildCategoryFilterGroups(
    category: GadgetCategory,
    catalog: List<GadgetProduct>,
): List<CategoryFilterGroup> {
    val categoryProducts = if (category == GadgetCategory.ALL) {
        catalog
    } else {
        catalog.filter { it.category == category }
    }
    val dynamicBrands = categoryProducts
        .map { it.brand.trim() }
        .filter { it.isNotBlank() && it != "Gadget" }
    val curatedBrands = curatedBrandsForCategory(category)
    val mergedBrands = (dynamicBrands + curatedBrands)
        .distinctBy { it.lowercase() }
        .take(10)
        .map { CategoryFilterOption(id = it, label = it, key = AttributeFilterKey.BRAND) }

    val brandGroup = CategoryFilterGroup(
        key = AttributeFilterKey.BRAND,
        title = "Brand",
        options = mergedBrands,
    )

    return when (category) {
        GadgetCategory.LAPTOPS -> listOf(
            brandGroup,
            group(AttributeFilterKey.RAM, "RAM", "8GB", "16GB", "24GB", "32GB"),
            group(AttributeFilterKey.STORAGE, "SSD Storage", "256GB", "512GB", "1TB", "2TB"),
            group(
                AttributeFilterKey.PROCESSOR,
                "Processor",
                "Intel Core i3",
                "Intel Core i5",
                "Intel Core i7",
                "Intel Ultra",
                "AMD Ryzen 5",
                "AMD Ryzen 7",
                "Apple M-Series",
            ),
            group(AttributeFilterKey.OS, "Operating System", "Windows", "Mac"),
            group(AttributeFilterKey.VARIANTS, "Variants", "Official", "Global / Regular"),
        )

        GadgetCategory.SMARTPHONES -> listOf(
            brandGroup,
            group(AttributeFilterKey.RAM, "RAM", "4GB", "6GB", "8GB", "12GB", "16GB"),
            group(AttributeFilterKey.STORAGE, "Storage", "64GB", "128GB", "256GB", "512GB", "1TB"),
            group(
                AttributeFilterKey.PROCESSOR,
                "Processor",
                "Snapdragon",
                "Apple A-Series",
                "Dimensity",
                "Exynos",
                "Tensor",
            ),
            group(AttributeFilterKey.VARIANTS, "Variants", "Official", "Global / Regular", "Unofficial"),
        )

        GadgetCategory.TABLETS -> listOf(
            brandGroup,
            group(AttributeFilterKey.RAM, "RAM", "4GB", "8GB", "12GB", "16GB"),
            group(AttributeFilterKey.STORAGE, "Storage", "64GB", "128GB", "256GB", "512GB", "1TB"),
            group(AttributeFilterKey.PROCESSOR, "Processor", "Apple M-Series", "Snapdragon", "Dimensity"),
            group(AttributeFilterKey.OS, "OS", "iPadOS", "Android"),
        )

        GadgetCategory.SMARTWATCHES -> listOf(
            brandGroup,
            group(AttributeFilterKey.FEATURE, "Size & Features", "40-42mm", "44-49mm", "AMOLED", "GPS", "LTE"),
        )

        GadgetCategory.HEADPHONES -> listOf(
            brandGroup,
            group(AttributeFilterKey.FEATURE, "Type & Features", "ANC", "Earbuds / TWS", "Over-Ear", "Wireless"),
        )

        GadgetCategory.SPEAKERS -> listOf(
            brandGroup,
            group(AttributeFilterKey.FEATURE, "Type & Features", "Portable", "Waterproof", "Soundbar", "Party"),
        )

        GadgetCategory.CAMERAS -> listOf(
            brandGroup,
            group(AttributeFilterKey.FEATURE, "Type & Video", "Action Camera", "Drone", "Mirrorless / DSLR", "4K"),
        )

        GadgetCategory.GAMING -> listOf(
            brandGroup,
            group(AttributeFilterKey.STORAGE, "Storage", "512GB", "1TB", "2TB"),
            group(AttributeFilterKey.FEATURE, "Platform", "PlayStation", "Xbox", "Nintendo", "Handheld / Controller"),
        )

        GadgetCategory.MICE -> listOf(
            brandGroup,
            group(AttributeFilterKey.FEATURE, "Type & Connectivity", "Wireless", "Bluetooth", "Wired", "Gaming", "Silent"),
        )

        GadgetCategory.KEYBOARDS -> listOf(
            brandGroup,
            group(AttributeFilterKey.FEATURE, "Type & Features", "Mechanical", "Wireless", "Bluetooth", "Hot-Swappable", "RGB"),
        )

        GadgetCategory.NETWORKING -> listOf(
            brandGroup,
            group(AttributeFilterKey.FEATURE, "Wi-Fi Standard", "Wi-Fi 6", "Wi-Fi 7", "Dual-Band", "Mesh"),
        )

        GadgetCategory.ACCESSORIES -> listOf(
            brandGroup,
            group(AttributeFilterKey.FEATURE, "Accessory Type", "Power Bank", "Charger / GaN", "Cable / Hub", "Stand / Case"),
        )

        GadgetCategory.ALL -> listOf(
            brandGroup,
            group(AttributeFilterKey.RAM, "RAM", "8GB", "12GB", "16GB", "32GB"),
            group(AttributeFilterKey.STORAGE, "Storage / SSD", "128GB", "256GB", "512GB", "1TB"),
        )
    }.filter { it.options.isNotEmpty() }
}

fun filterProductsByAttributes(
    products: List<GadgetProduct>,
    selectedAttributes: Map<AttributeFilterKey, Set<String>>,
): List<GadgetProduct> {
    val activeGroups = selectedAttributes.filterValues { it.isNotEmpty() }
    if (activeGroups.isEmpty()) return products
    return products.filter { product ->
        val searchableText = buildProductSearchableText(product)
        activeGroups.all { (key, selectedIds) ->
            selectedIds.any { optionId ->
                matchesAttributeOption(product, searchableText, key, optionId)
            }
        }
    }
}

fun filterProductsByPriceRange(
    products: List<GadgetProduct>,
    minPriceBdt: Int?,
    maxPriceBdt: Int?,
    includeDelivery: Boolean,
): List<GadgetProduct> {
    if (minPriceBdt == null && maxPriceBdt == null) return products
    return products.filter { product ->
        val bestOffer = product.lowestAvailableOffer(includeDelivery)
            ?: product.offers.minByOrNull { if (includeDelivery) it.totalWithDeliveryBdt else it.priceBdt }
            ?: return@filter false
        val price = if (includeDelivery) bestOffer.totalWithDeliveryBdt else bestOffer.priceBdt
        val aboveMin = minPriceBdt == null || price >= minPriceBdt
        val belowMax = maxPriceBdt == null || price <= maxPriceBdt
        aboveMin && belowMax
    }
}

private fun group(
    key: AttributeFilterKey,
    title: String,
    vararg values: String,
): CategoryFilterGroup = CategoryFilterGroup(
    key = key,
    title = title,
    options = values.map { CategoryFilterOption(id = it, label = it, key = key) },
)

private fun curatedBrandsForCategory(category: GadgetCategory): List<String> = when (category) {
    GadgetCategory.ALL -> listOf("Apple", "Samsung", "Asus", "Lenovo", "HP", "Xiaomi", "Sony", "JBL", "TP-Link", "Anker")
    GadgetCategory.SMARTPHONES -> listOf("Apple", "Samsung", "Xiaomi", "OnePlus", "Google", "Realme", "Oppo", "Vivo", "Nothing")
    GadgetCategory.LAPTOPS -> listOf("Apple", "Asus", "Lenovo", "HP", "Dell", "Acer", "MSI")
    GadgetCategory.TABLETS -> listOf("Apple", "Samsung", "Xiaomi", "Lenovo", "OnePlus")
    GadgetCategory.SMARTWATCHES -> listOf("Apple", "Samsung", "Garmin", "Amazfit", "Huawei", "Xiaomi")
    GadgetCategory.HEADPHONES -> listOf("Sony", "Apple", "JBL", "Anker", "Soundcore", "Bose", "Sennheiser")
    GadgetCategory.SPEAKERS -> listOf("JBL", "Sony", "Marshall", "Anker", "Soundcore", "Bose")
    GadgetCategory.CAMERAS -> listOf("DJI", "GoPro", "Canon", "Nikon", "Sony", "Insta360")
    GadgetCategory.GAMING -> listOf("Sony", "Nintendo", "Microsoft", "Logitech", "Razer", "Asus")
    GadgetCategory.MICE -> listOf("Logitech", "Razer", "Rapoo", "A4Tech", "Corsair", "Asus", "Havit", "Apple")
    GadgetCategory.KEYBOARDS -> listOf("Keychron", "Logitech", "Razer", "Royal Kludge", "Aula", "Redragon", "Rapoo", "Corsair")
    GadgetCategory.NETWORKING -> listOf("TP-Link", "Asus", "Tenda", "Netgear", "D-Link", "Xiaomi", "Mercusys")
    GadgetCategory.ACCESSORIES -> listOf("Anker", "Ugreen", "Baseus", "Apple", "Samsung", "Hoco")
}

private fun buildProductSearchableText(product: GadgetProduct): String {
    val specsText = product.specifications.joinToString(" ") { group ->
        group.groupName + " " + group.specs.joinToString(" ") { "${it.label} ${it.value}" }
    }
    return listOf(
        product.name,
        product.brand,
        product.variant,
        product.keySpecs.joinToString(" "),
        specsText,
    ).joinToString(" ").lowercase()
}

private fun matchesAttributeOption(
    product: GadgetProduct,
    text: String,
    key: AttributeFilterKey,
    optionId: String,
): Boolean = when (key) {
    AttributeFilterKey.BRAND ->
        product.brand.equals(optionId, ignoreCase = true) ||
            Regex("""(?:^|[^a-z0-9])${Regex.escape(optionId.lowercase())}(?:[^a-z0-9]|$)""").containsMatchIn(text)

    AttributeFilterKey.OS -> when (optionId) {
        "Windows" -> product.category == GadgetCategory.LAPTOPS &&
            !isAppleDevice(product, text) &&
            !text.contains("chromebook") &&
            !text.contains("chrome os")
        "Mac" -> isAppleDevice(product, text) ||
            text.containsAny("macbook", "mac mini", "imac", "mac studio", "macos", "apple m1", "apple m2", "apple m3", "apple m4", "apple m5", "apple m6")
        "iPadOS" -> isAppleDevice(product, text) || text.containsAny("ipad", "ipados")
        "Android" -> !isAppleDevice(product, text) && !text.contains("windows")
        else -> text.contains(optionId.lowercase())
    }

    AttributeFilterKey.VARIANTS -> when (optionId) {
        "Official" -> product.offers.any { it.warranty == com.codexrakib.webscraping.model.WarrantyType.OFFICIAL } ||
            text.contains("official")
        "Global / Regular" -> !text.contains("chinese") &&
            (text.containsAny("global", "regular", "international", "standard") ||
                product.offers.any { it.warranty != com.codexrakib.webscraping.model.WarrantyType.SHOP_WARRANTY })
        "Unofficial" -> product.offers.any { it.warranty == com.codexrakib.webscraping.model.WarrantyType.SHOP_WARRANTY } ||
            text.containsAny("unofficial", "chinese")
        else -> text.contains(optionId.lowercase())
    }

    AttributeFilterKey.PROCESSOR -> when (optionId) {
        "Intel Core i3" -> text.containsAny("core i3", "i3-", "i3 ")
        "Intel Core i5" -> text.containsAny("core i5", "i5-", "i5 ")
        "Intel Core i7" -> text.containsAny("core i7", "i7-", "i7 ")
        "Intel Ultra" -> text.containsAny("core ultra", "ultra 5", "ultra 7", "ultra 9")
        "AMD Ryzen 5" -> text.containsAny("ryzen 5", "r5-", "r5 ")
        "AMD Ryzen 7" -> text.containsAny("ryzen 7", "r7-", "r7 ")
        "Apple M-Series" -> text.containsAny("apple m1", "apple m2", "apple m3", "apple m4", "apple m5", "apple m6") ||
            Regex("""(?:^|[^a-z0-9])m[1-9](?:\s?(?:pro|max|ultra))?(?:[^a-z0-9]|$)""").containsMatchIn(text)
        "Apple A-Series" -> text.containsAny("a15", "a16", "a17", "a18", "a19", "bionic")
        "Snapdragon" -> text.contains("snapdragon")
        "Dimensity" -> text.contains("dimensity")
        "Exynos" -> text.contains("exynos")
        "Tensor" -> text.contains("tensor")
        else -> text.contains(optionId.lowercase())
    }

    AttributeFilterKey.RAM -> when (optionId) {
        "4GB" -> matchesCapacity(text, "4", "gb")
        "6GB" -> matchesCapacity(text, "6", "gb")
        "8GB" -> matchesCapacity(text, "8", "gb")
        "12GB" -> matchesCapacity(text, "12", "gb")
        "16GB" -> matchesCapacity(text, "16", "gb")
        "24GB" -> matchesCapacity(text, "24", "gb")
        "32GB" -> matchesCapacity(text, "32", "gb")
        else -> text.contains(optionId.lowercase())
    }

    AttributeFilterKey.STORAGE -> when (optionId) {
        "64GB" -> matchesCapacity(text, "64", "gb")
        "128GB" -> matchesCapacity(text, "128", "gb")
        "256GB" -> matchesCapacity(text, "256", "gb")
        "512GB" -> matchesCapacity(text, "512", "gb")
        "1TB" -> matchesCapacity(text, "1", "tb")
        "2TB" -> matchesCapacity(text, "2", "tb")
        else -> text.contains(optionId.lowercase())
    }

    AttributeFilterKey.FEATURE -> when (optionId) {
        "40-42mm" -> text.containsAny("40mm", "41mm", "42mm", "40 mm", "41 mm", "42 mm")
        "44-49mm" -> text.containsAny("44mm", "45mm", "46mm", "47mm", "49mm", "44 mm", "45 mm", "46 mm", "49 mm")
        "AMOLED" -> text.containsAny("amoled", "oled")
        "GPS" -> text.contains("gps")
        "LTE" -> text.containsAny("lte", "cellular", "esim")
        "ANC" -> text.containsAny("anc", "noise cancel", "noise-cancel")
        "Earbuds / TWS" -> text.containsAny("earbud", "buds", "airpods", "tws", "in-ear")
        "Over-Ear" -> text.containsAny("over-ear", "over ear", "wh-1000", "headphone")
        "Wireless" -> text.containsAny("wireless", "bluetooth")
        "Portable" -> text.containsAny("portable", "flip", "clip", "go ")
        "Waterproof" -> text.containsAny("waterproof", "ip67", "ip68", "ipx7")
        "Soundbar" -> text.contains("soundbar")
        "Party" -> text.containsAny("party", "boombox", "xtreme")
        "Action Camera" -> text.containsAny("action", "gopro", "osmo", "insta360")
        "Drone" -> text.containsAny("drone", "mavic", "mini ", "avata")
        "Mirrorless / DSLR" -> text.containsAny("mirrorless", "dslr", "alpha", "eos")
        "4K" -> text.contains("4k")
        "PlayStation" -> text.containsAny("ps5", "ps4", "playstation", "dualsense")
        "Xbox" -> text.contains("xbox")
        "Nintendo" -> text.containsAny("nintendo", "switch")
        "Handheld / Controller" -> text.containsAny("controller", "gamepad", "joystick", "steam deck", "rog ally")
        "Wi-Fi 6" -> text.containsAny("wi-fi 6", "wifi 6", "ax1", "ax3", "ax5")
        "Wi-Fi 7" -> text.containsAny("wi-fi 7", "wifi 7", "be3", "be5", "be9")
        "Dual-Band" -> text.containsAny("dual-band", "dual band")
        "Mesh" -> text.containsAny("mesh", "deco")
        "Power Bank" -> text.containsAny("power bank", "powerbank", "mah")
        "Charger / GaN" -> text.containsAny("charger", "gan", "adapter", "magsafe")
        "Cable / Hub" -> text.containsAny("cable", "hub", "dock", "usb-c")
        "Stand / Case" -> text.containsAny("stand", "holder", "case", "cover", "sleeve")
        "Wired" -> text.containsAny("wired", "usb") && !text.contains("wireless")
        "Bluetooth" -> text.contains("bluetooth")
        "Gaming" -> text.contains("gaming")
        "Silent" -> text.contains("silent")
        "Mechanical" -> text.contains("mechanical")
        "Hot-Swappable" -> text.containsAny("hot-swap", "hot swap", "hotswap")
        "RGB" -> text.contains("rgb")
        else -> text.contains(optionId.lowercase())
    }
}

private fun isAppleDevice(product: GadgetProduct, text: String): Boolean =
    product.brand.equals("Apple", ignoreCase = true) ||
        text.containsAny("macbook", "mac mini", "imac", "mac studio", "iphone", "ipad", "apple m1", "apple m2", "apple m3", "apple m4", "apple m5", "apple m6")

private fun matchesCapacity(text: String, number: String, unit: String): Boolean =
    Regex("""(?:^|[^0-9])$number\s?$unit(?:[^a-z0-9]|$)""").containsMatchIn(text)

private fun String.containsAny(vararg needles: String): Boolean =
    needles.any { this.contains(it) }
