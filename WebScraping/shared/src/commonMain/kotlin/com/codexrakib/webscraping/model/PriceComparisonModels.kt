package com.codexrakib.webscraping.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Serializable
enum class GadgetCategory(val label: String) {
    ALL("All Gadgets"),
    SMARTPHONES("Smartphones"),
    SMARTWATCHES("Smartwatches"),
    HEADPHONES("Headphones"),
    SPEAKERS("Bluetooth Speakers"),
    LAPTOPS("Laptops"),
    TABLETS("Tablets"),
    CAMERAS("Cameras & Drones"),
    GAMING("Gaming"),
    MICE("Mouse"),
    KEYBOARDS("Keyboard"),
    NETWORKING("Networking"),
    ACCESSORIES("Mobile Accessories"),
}

@Serializable
enum class ShopTier(val label: String) {
    TECH_SPECIALIST("Tech Store"),
    BASHUNDHARA_SHOP("Bashundhara City"),
    MARKETPLACE("Marketplace"),
}

@Serializable
enum class StockStatus(val label: String) {
    IN_STOCK("In Stock"),
    PRE_ORDER("Pre-Order"),
    OUT_OF_STOCK("Out of Stock"),
}

@Serializable
enum class WarrantyType(val label: String) {
    OFFICIAL("Official Warranty"),
    BRAND_WARRANTY("Brand Warranty"),
    SHOP_WARRANTY("Shop Warranty"),
}

@Serializable
enum class SortOption(val label: String) {
    FEATURED("Featured"),
    LOWEST_PRICE("Lowest Price"),
    HIGHEST_SAVINGS("Best Savings"),
    MOST_STORES("Most Stores"),
}

@Serializable
@Immutable
data class ShopInfo(
    val id: String,
    val name: String,
    val tier: ShopTier,
    val locationNote: String,
    val deliveryFeeBdt: Int,
)

@Serializable
@Immutable
data class ShopOffer(
    val shop: ShopInfo,
    val priceBdt: Int,
    val regularPriceBdt: Int? = null,
    val warranty: WarrantyType,
    val stockStatus: StockStatus,
    val productUrl: String,
    val lastUpdated: String,
) {
    val totalWithDeliveryBdt: Int
        get() = priceBdt + shop.deliveryFeeBdt

    val hasDiscount: Boolean
        get() = regularPriceBdt != null && regularPriceBdt > priceBdt
}

@Serializable
@Immutable
data class ProductSpec(
    val label: String,
    val value: String,
)

@Serializable
@Immutable
data class ProductSpecGroup(
    val groupName: String,
    val specs: List<ProductSpec>,
)

@Serializable
@Immutable
data class PriceHistoryPoint(
    val label: String,
    val priceBdt: Int,
)

@Serializable
@Immutable
data class PriceHistorySummary(
    val thirtyDayLowBdt: Int,
    val thirtyDayAvgBdt: Int,
    val thirtyDayHighBdt: Int,
    val recentPoints: List<PriceHistoryPoint>,
)

@Serializable
@Immutable
data class GadgetProduct(
    val id: String,
    val name: String,
    val brand: String,
    val category: GadgetCategory,
    val variant: String,
    val keySpecs: List<String>,
    val offers: List<ShopOffer>,
    val imageUrl: String? = null,
    val specifications: List<ProductSpecGroup> = emptyList(),
    val priceHistory: PriceHistorySummary? = null,
) {
    val availableOffers: List<ShopOffer>
        get() = offers.filter { it.stockStatus != StockStatus.OUT_OF_STOCK }

    fun lowestAvailableOffer(includeDelivery: Boolean = false): ShopOffer? {
        return availableOffers.minWithOrNull(
            compareBy<ShopOffer> {
                if (includeDelivery) it.totalWithDeliveryBdt else it.priceBdt
            }.thenBy { it.totalWithDeliveryBdt }
        )
    }

    fun highestAvailableOffer(includeDelivery: Boolean = false): ShopOffer? {
        val pool = availableOffers.ifEmpty { offers }
        return pool.maxByOrNull {
            if (includeDelivery) it.totalWithDeliveryBdt else it.priceBdt
        }
    }

    fun maxSavingsBdt(includeDelivery: Boolean = false): Int {
        val lowest = lowestAvailableOffer(includeDelivery) ?: return 0
        val highest = highestAvailableOffer(includeDelivery) ?: return 0
        val lowPrice = if (includeDelivery) lowest.totalWithDeliveryBdt else lowest.priceBdt
        val highPrice = if (includeDelivery) highest.totalWithDeliveryBdt else highest.priceBdt
        return (highPrice - lowPrice).coerceAtLeast(0)
    }

    fun sortedOffersForComparison(includeDelivery: Boolean = false): List<ShopOffer> {
        return offers.sortedWith(
            compareBy<ShopOffer> { availabilityRank(it.stockStatus) }
                .thenBy { if (includeDelivery) it.totalWithDeliveryBdt else it.priceBdt }
                .thenBy { it.totalWithDeliveryBdt }
        )
    }

    private fun availabilityRank(status: StockStatus): Int = when (status) {
        StockStatus.IN_STOCK -> 0
        StockStatus.PRE_ORDER -> 1
        StockStatus.OUT_OF_STOCK -> 2
    }
}

@Serializable
data class RemoteSearchResponse(
    val products: List<GadgetProduct>,
    val shops: List<ShopInfo>,
    val warnings: List<String> = emptyList(),
    val totalCount: Int = products.size,
    val hasMore: Boolean = false,
)

/**
 * Formats an integer amount in Bangladeshi Taka grouping (e.g., 145000 -> "৳1,45,000").
 */
fun formatBdt(amount: Int): String {
    if (amount < 0) return "-${formatBdt(-amount)}"
    val raw = amount.toString()
    if (raw.length <= 3) return "৳$raw"

    val lastThree = raw.takeLast(3)
    val remaining = raw.dropLast(3)
    val groupedPrefix = remaining
        .reversed()
        .chunked(2)
        .joinToString(",")
        .reversed()

    return "৳$groupedPrefix,$lastThree"
}
