package com.codexrakib.webscraping.data

import com.codexrakib.webscraping.model.GadgetCategory
import com.codexrakib.webscraping.model.GadgetProduct
import com.codexrakib.webscraping.model.ProductSpecGroup
import com.codexrakib.webscraping.model.RemoteSearchResponse
import com.codexrakib.webscraping.model.ShopInfo
import com.codexrakib.webscraping.model.ShopOffer
import com.codexrakib.webscraping.model.ShopTier
import com.codexrakib.webscraping.model.SortOption
import com.codexrakib.webscraping.model.StockStatus
import com.codexrakib.webscraping.model.WarrantyType
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.coroutines.CancellationException

interface PriceRepository {
    val isLiveFeed: Boolean
        get() = false

    val usesNetworkDebounce: Boolean
        get() = false

    fun currentServerUrl(): String = ""

    fun updateServerUrl(url: String) = Unit

    suspend fun getProductSpecifications(
        productUrl: String,
        fallbackUrls: List<String> = emptyList(),
    ): List<ProductSpecGroup> = emptyList()

    suspend fun suggestSearchQueries(
        query: String,
        category: GadgetCategory,
        limit: Int = 8,
    ): List<String> = buildCategorySearchSuggestions(
        catalog = getAllProducts(),
        query = query,
        category = category,
        limit = limit,
    )

    suspend fun searchProducts(
        query: String,
        category: GadgetCategory,
        onlyInStock: Boolean,
        sortOption: SortOption,
        includeDelivery: Boolean,
        selectedShopTier: ShopTier? = null,
        onlyOfficialWarranty: Boolean = false,
    ): List<GadgetProduct>

    suspend fun searchProductsFiltered(
        query: String,
        category: GadgetCategory,
        onlyInStock: Boolean,
        sortOption: SortOption,
        includeDelivery: Boolean,
        selectedShopTier: ShopTier? = null,
        onlyOfficialWarranty: Boolean = false,
        selectedAttributeFilters: Map<AttributeFilterKey, Set<String>> = emptyMap(),
        minPriceBdt: Int? = null,
        maxPriceBdt: Int? = null,
    ): List<GadgetProduct> {
        val base = searchProducts(
            query = query,
            category = category,
            onlyInStock = onlyInStock,
            sortOption = sortOption,
            includeDelivery = includeDelivery,
            selectedShopTier = selectedShopTier,
            onlyOfficialWarranty = onlyOfficialWarranty,
        )
        val byAttrs = filterProductsByAttributes(base, selectedAttributeFilters)
        return filterProductsByPriceRange(byAttrs, minPriceBdt, maxPriceBdt, includeDelivery)
    }

    suspend fun searchProductsPaged(
        query: String,
        category: GadgetCategory,
        onlyInStock: Boolean,
        sortOption: SortOption,
        includeDelivery: Boolean,
        selectedShopTier: ShopTier? = null,
        onlyOfficialWarranty: Boolean = false,
        selectedAttributeFilters: Map<AttributeFilterKey, Set<String>> = emptyMap(),
        minPriceBdt: Int? = null,
        maxPriceBdt: Int? = null,
        offset: Int = 0,
        limit: Int = 120,
    ): PagedSearchResult {
        val all = searchProductsFiltered(
            query = query,
            category = category,
            onlyInStock = onlyInStock,
            sortOption = sortOption,
            includeDelivery = includeDelivery,
            selectedShopTier = selectedShopTier,
            onlyOfficialWarranty = onlyOfficialWarranty,
            selectedAttributeFilters = selectedAttributeFilters,
            minPriceBdt = minPriceBdt,
            maxPriceBdt = maxPriceBdt,
        )
        val sliced = all.drop(offset.coerceAtLeast(0)).take(limit.coerceAtLeast(1))
        return PagedSearchResult(
            products = sliced,
            totalCount = all.size,
            hasMore = offset.coerceAtLeast(0) + sliced.size < all.size,
        )
    }

    suspend fun getProductsByIds(ids: Set<String>): List<GadgetProduct> {
        if (ids.isEmpty()) return emptyList()
        return getAllProducts().filter { it.id in ids }
    }

    suspend fun getAllProducts(): List<GadgetProduct>

    suspend fun getProductById(id: String): GadgetProduct?

    fun getTrackedShops(): List<ShopInfo>
}

data class PagedSearchResult(
    val products: List<GadgetProduct>,
    val totalCount: Int,
    val hasMore: Boolean,
)

fun filterAndSortProducts(
    catalog: List<GadgetProduct>,
    query: String,
    category: GadgetCategory,
    onlyInStock: Boolean,
    sortOption: SortOption,
    includeDelivery: Boolean,
    selectedShopTier: ShopTier? = null,
    onlyOfficialWarranty: Boolean = false,
): List<GadgetProduct> {
    val filtered = catalog.asSequence()
        .filter { product ->
            category == GadgetCategory.ALL || product.category == category
        }
        .filter { product ->
            matchesSearchQuery(product, query)
        }
        .mapNotNull { product ->
            val matchingOffers = product.offers.filter { offer ->
                val stockOk = !onlyInStock || offer.stockStatus == StockStatus.IN_STOCK
                val tierOk = selectedShopTier == null || offer.shop.tier == selectedShopTier
                val warrantyOk = !onlyOfficialWarranty || offer.warranty == WarrantyType.OFFICIAL
                stockOk && tierOk && warrantyOk
            }
            if (matchingOffers.isEmpty()) null else product.copy(offers = matchingOffers)
        }
        .toList()

    return when (sortOption) {
        SortOption.FEATURED -> filtered.sortedWith(
            compareBy<GadgetProduct> { featuredCategoryRank(it.category) }
                .thenByDescending { it.availableOffers.size }
                .thenBy {
                    val offer = it.lowestAvailableOffer(includeDelivery)
                    if (includeDelivery) offer?.totalWithDeliveryBdt ?: Int.MAX_VALUE
                    else offer?.priceBdt ?: Int.MAX_VALUE
                }
        )
        SortOption.LOWEST_PRICE -> filtered.sortedBy {
            val offer = it.lowestAvailableOffer(includeDelivery)
            if (includeDelivery) offer?.totalWithDeliveryBdt ?: Int.MAX_VALUE
            else offer?.priceBdt ?: Int.MAX_VALUE
        }
        SortOption.HIGHEST_SAVINGS -> filtered.sortedByDescending {
            it.maxSavingsBdt(includeDelivery)
        }
        SortOption.MOST_STORES -> filtered.sortedByDescending {
            it.availableOffers.size
        }
    }
}

private fun featuredCategoryRank(category: GadgetCategory): Int = when (category) {
    GadgetCategory.SMARTPHONES -> 0
    GadgetCategory.LAPTOPS -> 0
    GadgetCategory.SMARTWATCHES -> 1
    GadgetCategory.HEADPHONES -> 2
    GadgetCategory.TABLETS -> 3
    GadgetCategory.SPEAKERS -> 4
    GadgetCategory.CAMERAS -> 5
    GadgetCategory.GAMING -> 6
    GadgetCategory.MICE -> 6
    GadgetCategory.KEYBOARDS -> 6
    GadgetCategory.NETWORKING -> 7
    GadgetCategory.ACCESSORIES -> 8
    GadgetCategory.ALL -> 9
}

internal fun matchesSearchQuery(product: GadgetProduct, rawQuery: String): Boolean {
    val normalizedQuery = rawQuery.trim().lowercase()
    if (normalizedQuery.isEmpty()) return true
    val tokens = normalizedQuery.split(Regex("""\s+""")).filter { it.isNotBlank() }
    val searchableParts = buildList {
        add(product.name)
        add(product.brand)
        add(product.category.label)
        add(product.variant)
        addAll(product.keySpecs)
        product.offers.forEach { add(it.shop.name) }
    }
    val combined = searchableParts.joinToString(" ").lowercase()
    if (tokens.all { token -> combined.contains(token) }) return true
    val compactQuery = normalizedQuery.replace(" ", "")
    val compactCombined = combined.replace(" ", "")
    return compactQuery.isNotEmpty() && compactCombined.contains(compactQuery)
}

fun buildCategorySearchSuggestions(
    catalog: List<GadgetProduct>,
    query: String,
    category: GadgetCategory,
    recentSearches: List<String> = emptyList(),
    limit: Int = 8,
): List<String> {
    if (limit <= 0) return emptyList()
    val scopedCatalog = if (category == GadgetCategory.ALL) {
        catalog
    } else {
        catalog.filter { it.category == category }
    }
    val cleanQuery = query.trim().replace(Regex("""\s+"""), " ")
    val seen = linkedSetOf<String>()
    val suggestions = mutableListOf<String>()

    fun addSuggestion(raw: String): Boolean {
        val cleaned = raw.trim().replace(Regex("""\s+"""), " ")
        if (cleaned.isBlank()) return false
        val key = cleaned.lowercase()
        if (!seen.add(key)) return false
        suggestions.add(cleaned)
        return suggestions.size >= limit
    }

    if (cleanQuery.isEmpty()) {
        recentSearches.forEach { recent ->
            if (category == GadgetCategory.ALL || scopedCatalog.any { matchesSearchQuery(it, recent) }) {
                if (addSuggestion(recent)) return suggestions
            }
        }
        scopedCatalog
            .sortedWith(
                compareByDescending<GadgetProduct> { it.availableOffers.size }
                    .thenBy { it.name.length },
            )
            .forEach { product ->
                if (addSuggestion(product.name)) return suggestions
            }
        return suggestions
    }

    val queryLower = cleanQuery.lowercase()
    val queryWordCount = cleanQuery.split(' ').count { it.isNotBlank() }

    data class ScoredCandidate(
        val text: String,
        val matchRank: Int,
        val shopCount: Int,
    )

    val matchingProducts = scopedCatalog.filter { matchesSearchQuery(it, cleanQuery) }
    val candidates = mutableListOf<ScoredCandidate>()

    for (product in matchingProducts) {
        val shopCount = product.availableOffers.size
        val title = product.name.trim().replace(Regex("""\s+"""), " ")
        val words = title.split(' ').filter { it.isNotBlank() }
        val variantPhrases = buildList {
            if (words.size > queryWordCount + 1) {
                add(words.take(queryWordCount + 1).joinToString(" "))
            }
            if (words.size > queryWordCount + 2) {
                add(words.take(queryWordCount + 2).joinToString(" "))
            }
            add(title)
        }
        for (phrase in variantPhrases) {
            val lower = phrase.lowercase()
            val rank = when {
                lower == queryLower -> 0
                lower.startsWith(queryLower) -> 1
                Regex("""(?:^|[^a-z0-9])${Regex.escape(queryLower)}""").containsMatchIn(lower) -> 2
                else -> 3
            }
            candidates.add(ScoredCandidate(phrase, rank, shopCount))
        }
    }

    candidates
        .sortedWith(
            compareBy<ScoredCandidate> { it.matchRank }
                .thenByDescending { it.shopCount }
                .thenBy { it.text.length }
                .thenBy { it.text.lowercase() },
        )
        .forEach { candidate ->
            if (addSuggestion(candidate.text)) return suggestions
        }

    if (suggestions.isEmpty()) {
        recentSearches
            .filter { recent ->
                recent.lowercase().contains(queryLower) &&
                    (category == GadgetCategory.ALL || scopedCatalog.any { matchesSearchQuery(it, recent) })
            }
            .forEach { recent ->
                if (addSuggestion(recent)) return suggestions
            }
    }

    return suggestions
}

class NoInternetException(
    message: String = "No Internet Connection",
) : IllegalStateException(message)

class ServerUnreachableException(
    message: String,
) : IllegalStateException(message)

class RemotePriceRepository(
    private val baseUrlProvider: () -> String = { defaultScraperBaseUrl() },
    private val httpClient: HttpClient = createPlatformHttpClient(),
    private val networkStatusProvider: NetworkStatusProvider = NetworkStatusProvider { true },
) : PriceRepository {

    private var customBaseUrl: String? = null
    private var liveCatalogCache: List<GadgetProduct> = emptyList()
    private var liveShopsCache: List<ShopInfo> = emptyList()
    private val specsCache = mutableMapOf<String, List<ProductSpecGroup>>()
    override var isLiveFeed: Boolean = false
        private set

    override val usesNetworkDebounce: Boolean = true

    override fun currentServerUrl(): String =
        customBaseUrl?.takeIf { it.isNotBlank() } ?: baseUrlProvider()

    override fun updateServerUrl(url: String) {
        val trimmed = url.trim().trimEnd('/')
        customBaseUrl = if (trimmed.isEmpty()) null else trimmed
        liveCatalogCache = emptyList()
        specsCache.clear()
        isLiveFeed = false
    }

    override suspend fun getProductSpecifications(
        productUrl: String,
        fallbackUrls: List<String>,
    ): List<ProductSpecGroup> {
        if (!networkStatusProvider.isOnline()) return emptyList()
        val cleanUrl = productUrl.trim()
        if (cleanUrl.isBlank()) return emptyList()
        specsCache[cleanUrl]?.let { return it }

        val cleanFallbacks = fallbackUrls
            .map { it.trim() }
            .filter { it.isNotBlank() && it != cleanUrl }
            .distinct()
            .take(2)

        val baseUrl = currentServerUrl().trimEnd('/')
        val fetched = runCatching {
            httpClient.get("$baseUrl/api/product-specs") {
                parameter("url", cleanUrl)
                cleanFallbacks.forEach { fallback ->
                    parameter("fallbackUrl", fallback)
                }
            }.body<List<ProductSpecGroup>>()
        }.onFailure { if (it is CancellationException) throw it }
            .getOrDefault(emptyList())

        if (fetched.isNotEmpty()) {
            specsCache[cleanUrl] = fetched
        }
        return fetched
    }

    override suspend fun suggestSearchQueries(
        query: String,
        category: GadgetCategory,
        limit: Int,
    ): List<String> {
        val local = buildCategorySearchSuggestions(
            catalog = liveCatalogCache,
            query = query,
            category = category,
            limit = limit,
        )
        if (!networkStatusProvider.isOnline()) return local
        val baseUrl = currentServerUrl().trimEnd('/')
        val remote = runCatching {
            httpClient.get("$baseUrl/api/suggestions") {
                parameter("q", query)
                parameter("category", category.name)
                parameter("limit", limit.coerceIn(1, 15))
            }.body<List<String>>()
        }.onFailure { if (it is CancellationException) throw it }
            .getOrNull()
        return remote?.takeIf { it.isNotEmpty() } ?: local
    }

    override suspend fun searchProducts(
        query: String,
        category: GadgetCategory,
        onlyInStock: Boolean,
        sortOption: SortOption,
        includeDelivery: Boolean,
        selectedShopTier: ShopTier?,
        onlyOfficialWarranty: Boolean,
    ): List<GadgetProduct> = searchProductsFiltered(
        query = query,
        category = category,
        onlyInStock = onlyInStock,
        sortOption = sortOption,
        includeDelivery = includeDelivery,
        selectedShopTier = selectedShopTier,
        onlyOfficialWarranty = onlyOfficialWarranty,
    )

    override suspend fun searchProductsFiltered(
        query: String,
        category: GadgetCategory,
        onlyInStock: Boolean,
        sortOption: SortOption,
        includeDelivery: Boolean,
        selectedShopTier: ShopTier?,
        onlyOfficialWarranty: Boolean,
        selectedAttributeFilters: Map<AttributeFilterKey, Set<String>>,
        minPriceBdt: Int?,
        maxPriceBdt: Int?,
    ): List<GadgetProduct> = searchProductsPaged(
        query = query,
        category = category,
        onlyInStock = onlyInStock,
        sortOption = sortOption,
        includeDelivery = includeDelivery,
        selectedShopTier = selectedShopTier,
        onlyOfficialWarranty = onlyOfficialWarranty,
        selectedAttributeFilters = selectedAttributeFilters,
        minPriceBdt = minPriceBdt,
        maxPriceBdt = maxPriceBdt,
        offset = 0,
        limit = 120,
    ).products

    override suspend fun searchProductsPaged(
        query: String,
        category: GadgetCategory,
        onlyInStock: Boolean,
        sortOption: SortOption,
        includeDelivery: Boolean,
        selectedShopTier: ShopTier?,
        onlyOfficialWarranty: Boolean,
        selectedAttributeFilters: Map<AttributeFilterKey, Set<String>>,
        minPriceBdt: Int?,
        maxPriceBdt: Int?,
        offset: Int,
        limit: Int,
    ): PagedSearchResult {
        if (!networkStatusProvider.isOnline()) {
            isLiveFeed = false
            throw NoInternetException()
        }
        val baseUrl = currentServerUrl().trimEnd('/')
        val remoteResponse = runCatching {
            httpClient.get("$baseUrl/api/search") {
                parameter("q", query)
                parameter("category", category.name)
                parameter("onlyInStock", onlyInStock)
                parameter("sort", sortOption.name)
                parameter("includeDelivery", includeDelivery)
                if (selectedShopTier != null) {
                    parameter("shopTier", selectedShopTier.name)
                }
                parameter("officialOnly", onlyOfficialWarranty)
                parameter("limit", limit.coerceIn(1, 300))
                parameter("offset", offset.coerceAtLeast(0))
                if (minPriceBdt != null) parameter("minPrice", minPriceBdt)
                if (maxPriceBdt != null) parameter("maxPrice", maxPriceBdt)
                fun addFilterParam(key: AttributeFilterKey, paramName: String) {
                    val values = selectedAttributeFilters[key].orEmpty()
                    if (values.isNotEmpty()) {
                        parameter(paramName, values.joinToString(","))
                    }
                }
                addFilterParam(AttributeFilterKey.BRAND, "brands")
                addFilterParam(AttributeFilterKey.OS, "os")
                addFilterParam(AttributeFilterKey.PROCESSOR, "processor")
                addFilterParam(AttributeFilterKey.RAM, "ram")
                addFilterParam(AttributeFilterKey.STORAGE, "storage")
                addFilterParam(AttributeFilterKey.VARIANTS, "variants")
                addFilterParam(AttributeFilterKey.FEATURE, "feature")
            }.body<RemoteSearchResponse>()
        }.getOrElse { error ->
            if (error is CancellationException) throw error
            if (!networkStatusProvider.isOnline()) {
                isLiveFeed = false
                throw NoInternetException("No Internet Connection. Check your Wi-Fi, mobile data, or server.")
            }
            if (isUnreachableServerError(error)) {
                isLiveFeed = false
                throw ServerUnreachableException("Could not reach scraper server ($baseUrl). Check server or update Server URL in Shops.")
            }
            throw IllegalStateException("Search could not complete (${error.message ?: "timeout"}). Please retry.")
        }

        isLiveFeed = true
        if (remoteResponse.shops.isNotEmpty()) {
            liveShopsCache = remoteResponse.shops
        }
        if (remoteResponse.products.isNotEmpty()) {
            liveCatalogCache = (remoteResponse.products + liveCatalogCache)
                .distinctBy { it.id }
                .take(600)
        }
        return PagedSearchResult(
            products = remoteResponse.products,
            totalCount = remoteResponse.totalCount.coerceAtLeast(remoteResponse.products.size),
            hasMore = remoteResponse.hasMore,
        )
    }

    override suspend fun getProductsByIds(ids: Set<String>): List<GadgetProduct> {
        if (ids.isEmpty() || !networkStatusProvider.isOnline()) return emptyList()
        val missing = ids.filter { id -> liveCatalogCache.none { it.id == id } }.distinct().take(100)
        if (missing.isEmpty()) {
            return liveCatalogCache.filter { it.id in ids }
        }
        val baseUrl = currentServerUrl().trimEnd('/')
        val fetched = runCatching {
            httpClient.get("$baseUrl/api/products") {
                parameter("ids", missing.joinToString(","))
            }.body<List<GadgetProduct>>()
        }.onFailure { if (it is CancellationException) throw it }
            .getOrDefault(emptyList())

        if (fetched.isNotEmpty()) {
            liveCatalogCache = (fetched + liveCatalogCache).distinctBy { it.id }.take(600)
        }
        return liveCatalogCache.filter { it.id in ids }
    }

    override suspend fun getAllProducts(): List<GadgetProduct> {
        if (!networkStatusProvider.isOnline()) {
            isLiveFeed = false
            throw NoInternetException()
        }
        if (liveCatalogCache.isNotEmpty() && isLiveFeed) {
            return liveCatalogCache
        }
        val baseUrl = currentServerUrl().trimEnd('/')
        val remote = runCatching {
            httpClient.get("$baseUrl/api/search") {
                parameter("q", "")
            }.body<RemoteSearchResponse>()
        }.getOrElse { error ->
            if (error is CancellationException) throw error
            isLiveFeed = false
            if (!networkStatusProvider.isOnline()) {
                throw NoInternetException("No Internet Connection. Check your Wi-Fi or mobile data.")
            }
            throw ServerUnreachableException("Could not reach scraper server ($baseUrl). Check server or update Server URL in Shops.")
        }

        isLiveFeed = true
        liveCatalogCache = (remote.products + liveCatalogCache).distinctBy { it.id }.take(600)
        if (remote.shops.isNotEmpty()) {
            liveShopsCache = remote.shops
        }
        return liveCatalogCache
    }

    private fun isUnreachableServerError(error: Throwable): Boolean {
        val msg = error.message?.lowercase().orEmpty()
        return msg.contains("connect") ||
            msg.contains("connection refused") ||
            msg.contains("unknownhost") ||
            msg.contains("unable to resolve") ||
            msg.contains("unreachable") ||
            msg.contains("network")
    }

    override suspend fun getProductById(id: String): GadgetProduct? {
        return liveCatalogCache.firstOrNull { it.id == id }
    }

    override fun getTrackedShops(): List<ShopInfo> {
        return liveShopsCache
    }
}

class MockBdGadgetPriceRepository : PriceRepository {

    private val startech = ShopInfo(
        id = "startech",
        name = "Star Tech",
        tier = ShopTier.TECH_SPECIALIST,
        locationNote = "Multiplan / Panthapath / Online",
        deliveryFeeBdt = 100,
    )
    private val ryans = ShopInfo(
        id = "ryans",
        name = "Ryans Computers",
        tier = ShopTier.TECH_SPECIALIST,
        locationNote = "IDB / Banani / Online",
        deliveryFeeBdt = 120,
    )
    private val techland = ShopInfo(
        id = "techland",
        name = "TechLand BD",
        tier = ShopTier.TECH_SPECIALIST,
        locationNote = "Multiplan / Bashundhara",
        deliveryFeeBdt = 100,
    )
    private val appleGadgets = ShopInfo(
        id = "apple_gadgets",
        name = "Apple Gadgets",
        tier = ShopTier.BASHUNDHARA_SHOP,
        locationNote = "Bashundhara City, Level 6",
        deliveryFeeBdt = 80,
    )
    private val sumashTech = ShopInfo(
        id = "sumash_tech",
        name = "Sumash Tech",
        tier = ShopTier.BASHUNDHARA_SHOP,
        locationNote = "Bashundhara City, Level 5",
        deliveryFeeBdt = 70,
    )
    private val gadgetAndGear = ShopInfo(
        id = "gadget_and_gear",
        name = "Gadget & Gear",
        tier = ShopTier.BASHUNDHARA_SHOP,
        locationNote = "Bashundhara City / Official",
        deliveryFeeBdt = 0,
    )
    private val kryInternational = ShopInfo(
        id = "kry_international",
        name = "Kry International",
        tier = ShopTier.BASHUNDHARA_SHOP,
        locationNote = "Bashundhara City, Level 6",
        deliveryFeeBdt = 80,
    )
    private val dazzle = ShopInfo(
        id = "dazzle",
        name = "Dazzle",
        tier = ShopTier.BASHUNDHARA_SHOP,
        locationNote = "Bashundhara City, Level 5",
        deliveryFeeBdt = 80,
    )
    private val pickaboo = ShopInfo(
        id = "pickaboo",
        name = "Pickaboo",
        tier = ShopTier.MARKETPLACE,
        locationNote = "Online Marketplace",
        deliveryFeeBdt = 90,
    )
    private val daraz = ShopInfo(
        id = "daraz",
        name = "Daraz Mall",
        tier = ShopTier.MARKETPLACE,
        locationNote = "Online Marketplace",
        deliveryFeeBdt = 110,
    )
    private val othoba = ShopInfo(
        id = "othoba",
        name = "Othoba",
        tier = ShopTier.MARKETPLACE,
        locationNote = "Online Marketplace",
        deliveryFeeBdt = 100,
    )

    private val rioInternational = ShopInfo(
        id = "rio_international",
        name = "Rio International",
        tier = ShopTier.BASHUNDHARA_SHOP,
        locationNote = "Bashundhara City, Level 4",
        deliveryFeeBdt = 80,
    )
    private val motionView = ShopInfo(
        id = "motion_view",
        name = "Motion View",
        tier = ShopTier.TECH_SPECIALIST,
        locationNote = "Authorized Distributor / Dhaka",
        deliveryFeeBdt = 70,
    )
    private val gadgetMonkey = ShopInfo(
        id = "gadget_monkey",
        name = "Gadget Monkey BD",
        tier = ShopTier.TECH_SPECIALIST,
        locationNote = "Mirpur / Dhaka / Online",
        deliveryFeeBdt = 70,
    )

    private val allShops = listOf(
        startech,
        ryans,
        techland,
        appleGadgets,
        sumashTech,
        gadgetAndGear,
        kryInternational,
        dazzle,
        rioInternational,
        motionView,
        gadgetMonkey,
        pickaboo,
        daraz,
        othoba,
    )

    private val catalog = listOf(
        GadgetProduct(
            id = "iphone-16-pro-256",
            name = "iPhone 16 Pro",
            brand = "Apple",
            category = GadgetCategory.SMARTPHONES,
            variant = "256GB • Desert Titanium (Global)",
            keySpecs = listOf("6.3\" LTPO OLED 120Hz", "A18 Pro", "48MP Triple Cam"),
            offers = listOf(
                ShopOffer(
                    shop = sumashTech,
                    priceBdt = 149500,
                    regularPriceBdt = 154000,
                    warranty = WarrantyType.SHOP_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.sumashtech.com",
                    lastUpdated = "15 mins ago",
                ),
                ShopOffer(
                    shop = appleGadgets,
                    priceBdt = 151000,
                    regularPriceBdt = 155000,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.applegadgetsbd.com",
                    lastUpdated = "22 mins ago",
                ),
                ShopOffer(
                    shop = dazzle,
                    priceBdt = 149900,
                    regularPriceBdt = null,
                    warranty = WarrantyType.SHOP_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://dazzle.com.bd",
                    lastUpdated = "30 mins ago",
                ),
                ShopOffer(
                    shop = kryInternational,
                    priceBdt = 152500,
                    regularPriceBdt = 156000,
                    warranty = WarrantyType.SHOP_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://kryinternational.com",
                    lastUpdated = "45 mins ago",
                ),
                ShopOffer(
                    shop = gadgetAndGear,
                    priceBdt = 169999,
                    regularPriceBdt = 174999,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://gadgetandgear.com",
                    lastUpdated = "1 hr ago",
                ),
                ShopOffer(
                    shop = pickaboo,
                    priceBdt = 164990,
                    regularPriceBdt = 172000,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.OUT_OF_STOCK,
                    productUrl = "https://www.pickaboo.com",
                    lastUpdated = "2 hrs ago",
                ),
            ),
        ),
        GadgetProduct(
            id = "galaxy-s24-ultra-256",
            name = "Samsung Galaxy S24 Ultra",
            brand = "Samsung",
            category = GadgetCategory.SMARTPHONES,
            variant = "12GB / 256GB • Titanium Gray",
            keySpecs = listOf("6.8\" QHD+ AMOLED", "Snapdragon 8 Gen 3", "S-Pen Built-in"),
            offers = listOf(
                ShopOffer(
                    shop = kryInternational,
                    priceBdt = 104500,
                    regularPriceBdt = 109000,
                    warranty = WarrantyType.SHOP_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://kryinternational.com",
                    lastUpdated = "18 mins ago",
                ),
                ShopOffer(
                    shop = appleGadgets,
                    priceBdt = 105500,
                    regularPriceBdt = 110000,
                    warranty = WarrantyType.SHOP_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.applegadgetsbd.com",
                    lastUpdated = "25 mins ago",
                ),
                ShopOffer(
                    shop = sumashTech,
                    priceBdt = 106000,
                    regularPriceBdt = null,
                    warranty = WarrantyType.SHOP_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.sumashtech.com",
                    lastUpdated = "40 mins ago",
                ),
                ShopOffer(
                    shop = pickaboo,
                    priceBdt = 118990,
                    regularPriceBdt = 129990,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.pickaboo.com",
                    lastUpdated = "1 hr ago",
                ),
                ShopOffer(
                    shop = daraz,
                    priceBdt = 116500,
                    regularPriceBdt = 124999,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.daraz.com.bd",
                    lastUpdated = "50 mins ago",
                ),
            ),
        ),
        GadgetProduct(
            id = "apple-watch-s10-46",
            name = "Apple Watch Series 10",
            brand = "Apple",
            category = GadgetCategory.SMARTWATCHES,
            variant = "46mm GPS • Jet Black Aluminum",
            keySpecs = listOf("Wide-angle OLED", "S10 SiP", "50m Water Resistant"),
            offers = listOf(
                ShopOffer(
                    shop = dazzle,
                    priceBdt = 49500,
                    regularPriceBdt = 52000,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://dazzle.com.bd",
                    lastUpdated = "12 mins ago",
                ),
                ShopOffer(
                    shop = appleGadgets,
                    priceBdt = 49800,
                    regularPriceBdt = 52500,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.applegadgetsbd.com",
                    lastUpdated = "20 mins ago",
                ),
                ShopOffer(
                    shop = sumashTech,
                    priceBdt = 50500,
                    regularPriceBdt = null,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.sumashtech.com",
                    lastUpdated = "35 mins ago",
                ),
                ShopOffer(
                    shop = gadgetAndGear,
                    priceBdt = 56999,
                    regularPriceBdt = 59999,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://gadgetandgear.com",
                    lastUpdated = "1 hr ago",
                ),
                ShopOffer(
                    shop = startech,
                    priceBdt = 54900,
                    regularPriceBdt = null,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.PRE_ORDER,
                    productUrl = "https://www.startech.com.bd",
                    lastUpdated = "2 hrs ago",
                ),
            ),
        ),
        GadgetProduct(
            id = "galaxy-watch-7-44",
            name = "Samsung Galaxy Watch 7",
            brand = "Samsung",
            category = GadgetCategory.SMARTWATCHES,
            variant = "44mm Bluetooth • Green",
            keySpecs = listOf("3nm Exynos W1000", "Dual-Frequency GPS", "Sapphire Crystal"),
            offers = listOf(
                ShopOffer(
                    shop = sumashTech,
                    priceBdt = 25900,
                    regularPriceBdt = 28500,
                    warranty = WarrantyType.SHOP_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.sumashtech.com",
                    lastUpdated = "28 mins ago",
                ),
                ShopOffer(
                    shop = appleGadgets,
                    priceBdt = 26500,
                    regularPriceBdt = 29000,
                    warranty = WarrantyType.SHOP_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.applegadgetsbd.com",
                    lastUpdated = "33 mins ago",
                ),
                ShopOffer(
                    shop = pickaboo,
                    priceBdt = 29990,
                    regularPriceBdt = 33990,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.pickaboo.com",
                    lastUpdated = "1 hr ago",
                ),
                ShopOffer(
                    shop = daraz,
                    priceBdt = 28490,
                    regularPriceBdt = 31990,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.daraz.com.bd",
                    lastUpdated = "1 hr ago",
                ),
                ShopOffer(
                    shop = othoba,
                    priceBdt = 30500,
                    regularPriceBdt = null,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.OUT_OF_STOCK,
                    productUrl = "https://www.othoba.com",
                    lastUpdated = "3 hrs ago",
                ),
            ),
        ),
        GadgetProduct(
            id = "airpods-pro-2-usbc",
            name = "Apple AirPods Pro (2nd Gen)",
            brand = "Apple",
            category = GadgetCategory.HEADPHONES,
            variant = "USB-C MagSafe Case",
            keySpecs = listOf("H2 Chip", "Active Noise Cancellation", "30h Total Battery"),
            offers = listOf(
                ShopOffer(
                    shop = kryInternational,
                    priceBdt = 24800,
                    regularPriceBdt = 26500,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://kryinternational.com",
                    lastUpdated = "10 mins ago",
                ),
                ShopOffer(
                    shop = appleGadgets,
                    priceBdt = 25200,
                    regularPriceBdt = 27000,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.applegadgetsbd.com",
                    lastUpdated = "22 mins ago",
                ),
                ShopOffer(
                    shop = gadgetAndGear,
                    priceBdt = 29990,
                    regularPriceBdt = 32990,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://gadgetandgear.com",
                    lastUpdated = "45 mins ago",
                ),
                ShopOffer(
                    shop = startech,
                    priceBdt = 27900,
                    regularPriceBdt = null,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.startech.com.bd",
                    lastUpdated = "1 hr ago",
                ),
                ShopOffer(
                    shop = pickaboo,
                    priceBdt = 28500,
                    regularPriceBdt = 30990,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.pickaboo.com",
                    lastUpdated = "2 hrs ago",
                ),
            ),
        ),
        GadgetProduct(
            id = "sony-wh-1000xm5",
            name = "Sony WH-1000XM5 Wireless",
            brand = "Sony",
            category = GadgetCategory.HEADPHONES,
            variant = "Over-Ear ANC • Black",
            keySpecs = listOf("8-Mic ANC", "LDAC Hi-Res", "30h Battery + Fast Charge"),
            offers = listOf(
                ShopOffer(
                    shop = techland,
                    priceBdt = 33500,
                    regularPriceBdt = 36000,
                    warranty = WarrantyType.BRAND_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.techlandbd.com",
                    lastUpdated = "30 mins ago",
                ),
                ShopOffer(
                    shop = startech,
                    priceBdt = 34200,
                    regularPriceBdt = 36500,
                    warranty = WarrantyType.BRAND_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.startech.com.bd",
                    lastUpdated = "40 mins ago",
                ),
                ShopOffer(
                    shop = ryans,
                    priceBdt = 34900,
                    regularPriceBdt = null,
                    warranty = WarrantyType.BRAND_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.ryans.com",
                    lastUpdated = "55 mins ago",
                ),
                ShopOffer(
                    shop = gadgetAndGear,
                    priceBdt = 38990,
                    regularPriceBdt = 41990,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://gadgetandgear.com",
                    lastUpdated = "1 hr ago",
                ),
                ShopOffer(
                    shop = daraz,
                    priceBdt = 35800,
                    regularPriceBdt = 39990,
                    warranty = WarrantyType.BRAND_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.daraz.com.bd",
                    lastUpdated = "2 hrs ago",
                ),
            ),
        ),
        GadgetProduct(
            id = "macbook-air-m3-13",
            name = "Apple MacBook Air 13\" M3",
            brand = "Apple",
            category = GadgetCategory.LAPTOPS,
            variant = "16GB Unified RAM / 256GB SSD • Midnight",
            keySpecs = listOf("Apple M3 8-Core", "13.6\" Liquid Retina", "18h Battery"),
            offers = listOf(
                ShopOffer(
                    shop = appleGadgets,
                    priceBdt = 138500,
                    regularPriceBdt = 143000,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.applegadgetsbd.com",
                    lastUpdated = "15 mins ago",
                ),
                ShopOffer(
                    shop = startech,
                    priceBdt = 142000,
                    regularPriceBdt = 148000,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.startech.com.bd",
                    lastUpdated = "35 mins ago",
                ),
                ShopOffer(
                    shop = techland,
                    priceBdt = 141500,
                    regularPriceBdt = 146000,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.techlandbd.com",
                    lastUpdated = "42 mins ago",
                ),
                ShopOffer(
                    shop = ryans,
                    priceBdt = 143500,
                    regularPriceBdt = null,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.ryans.com",
                    lastUpdated = "1 hr ago",
                ),
                ShopOffer(
                    shop = gadgetAndGear,
                    priceBdt = 154999,
                    regularPriceBdt = 159999,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://gadgetandgear.com",
                    lastUpdated = "2 hrs ago",
                ),
            ),
        ),
        GadgetProduct(
            id = "asus-vivobook-15-x1504za",
            name = "ASUS Vivobook 15 X1504ZA Core i5 12th Gen",
            brand = "Asus",
            category = GadgetCategory.LAPTOPS,
            variant = "8GB RAM / 512GB SSD • Quiet Blue",
            keySpecs = listOf("Core i5-1235U", "15.6\" FHD Anti-Glare", "512GB NVMe SSD"),
            offers = listOf(
                ShopOffer(
                    shop = startech,
                    priceBdt = 68500,
                    regularPriceBdt = 72000,
                    warranty = WarrantyType.BRAND_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.startech.com.bd",
                    lastUpdated = "18 mins ago",
                ),
                ShopOffer(
                    shop = techland,
                    priceBdt = 67800,
                    regularPriceBdt = 71500,
                    warranty = WarrantyType.BRAND_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.techlandbd.com",
                    lastUpdated = "29 mins ago",
                ),
                ShopOffer(
                    shop = ryans,
                    priceBdt = 69000,
                    regularPriceBdt = null,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.ryans.com",
                    lastUpdated = "55 mins ago",
                ),
            ),
        ),
        GadgetProduct(
            id = "lenovo-ideapad-slim-3-15",
            name = "Lenovo IdeaPad Slim 3 Ryzen 5 7520U",
            brand = "Lenovo",
            category = GadgetCategory.LAPTOPS,
            variant = "16GB LPDDR5 / 512GB SSD • Arctic Grey",
            keySpecs = listOf("Ryzen 5 7520U", "16GB LPDDR5", "15.6\" FHD IPS"),
            offers = listOf(
                ShopOffer(
                    shop = techland,
                    priceBdt = 61500,
                    regularPriceBdt = 64500,
                    warranty = WarrantyType.BRAND_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.techlandbd.com",
                    lastUpdated = "22 mins ago",
                ),
                ShopOffer(
                    shop = startech,
                    priceBdt = 62500,
                    regularPriceBdt = 65000,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.startech.com.bd",
                    lastUpdated = "40 mins ago",
                ),
                ShopOffer(
                    shop = ryans,
                    priceBdt = 63000,
                    regularPriceBdt = 65500,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.ryans.com",
                    lastUpdated = "1 hr ago",
                ),
            ),
        ),
        GadgetProduct(
            id = "anker-737-powerbank",
            name = "Anker 737 Power Bank (PowerCore 24K)",
            brand = "Anker",
            category = GadgetCategory.ACCESSORIES,
            variant = "24,000mAh • 140W GaN Bi-Directional",
            keySpecs = listOf("140W PD 3.1 Output", "Smart Digital Display", "2x USB-C + 1x USB-A"),
            offers = listOf(
                ShopOffer(
                    shop = sumashTech,
                    priceBdt = 11400,
                    regularPriceBdt = 12800,
                    warranty = WarrantyType.BRAND_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.sumashtech.com",
                    lastUpdated = "20 mins ago",
                ),
                ShopOffer(
                    shop = techland,
                    priceBdt = 11900,
                    regularPriceBdt = 13200,
                    warranty = WarrantyType.BRAND_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.techlandbd.com",
                    lastUpdated = "50 mins ago",
                ),
                ShopOffer(
                    shop = startech,
                    priceBdt = 12500,
                    regularPriceBdt = null,
                    warranty = WarrantyType.BRAND_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.startech.com.bd",
                    lastUpdated = "1 hr ago",
                ),
                ShopOffer(
                    shop = daraz,
                    priceBdt = 12250,
                    regularPriceBdt = 13990,
                    warranty = WarrantyType.BRAND_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.daraz.com.bd",
                    lastUpdated = "1 hr ago",
                ),
                ShopOffer(
                    shop = othoba,
                    priceBdt = 13200,
                    regularPriceBdt = null,
                    warranty = WarrantyType.BRAND_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.othoba.com",
                    lastUpdated = "3 hrs ago",
                ),
            ),
        ),
        GadgetProduct(
            id = "jbl-flip-6",
            name = "JBL Flip 6 Portable Speaker",
            brand = "JBL",
            category = GadgetCategory.SPEAKERS,
            variant = "30W RMS • IP67 Waterproof (Black)",
            keySpecs = listOf("30W 2-Way Speaker", "12h Playtime", "IP67 Waterproof"),
            offers = listOf(
                ShopOffer(
                    shop = sumashTech,
                    priceBdt = 10800,
                    regularPriceBdt = 12000,
                    warranty = WarrantyType.SHOP_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.sumashtech.com",
                    lastUpdated = "15 mins ago",
                ),
                ShopOffer(
                    shop = startech,
                    priceBdt = 11500,
                    regularPriceBdt = null,
                    warranty = WarrantyType.BRAND_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.startech.com.bd",
                    lastUpdated = "45 mins ago",
                ),
                ShopOffer(
                    shop = gadgetAndGear,
                    priceBdt = 13990,
                    regularPriceBdt = 14990,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://gadgetandgear.com",
                    lastUpdated = "1 hr ago",
                ),
                ShopOffer(
                    shop = daraz,
                    priceBdt = 11900,
                    regularPriceBdt = 13500,
                    warranty = WarrantyType.BRAND_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.daraz.com.bd",
                    lastUpdated = "2 hrs ago",
                ),
            ),
        ),
        GadgetProduct(
            id = "ipad-air-m2-11",
            name = "Apple iPad Air 11\" M2",
            brand = "Apple",
            category = GadgetCategory.TABLETS,
            variant = "128GB Wi-Fi • Starlight",
            keySpecs = listOf("Apple M2 Chip", "11\" Liquid Retina", "Touch ID + Apple Pencil Pro"),
            offers = listOf(
                ShopOffer(
                    shop = dazzle,
                    priceBdt = 69500,
                    regularPriceBdt = 73000,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://dazzle.com.bd",
                    lastUpdated = "14 mins ago",
                ),
                ShopOffer(
                    shop = appleGadgets,
                    priceBdt = 70500,
                    regularPriceBdt = 74000,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.applegadgetsbd.com",
                    lastUpdated = "28 mins ago",
                ),
                ShopOffer(
                    shop = gadgetAndGear,
                    priceBdt = 78999,
                    regularPriceBdt = 82999,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://gadgetandgear.com",
                    lastUpdated = "1 hr ago",
                ),
            ),
        ),
        GadgetProduct(
            id = "dji-osmo-action-4",
            name = "DJI Osmo Action 4 Standard Combo",
            brand = "DJI",
            category = GadgetCategory.CAMERAS,
            variant = "4K/120fps • 1/1.3\" Sensor",
            keySpecs = listOf("4K 120fps", "18m Waterproof", "360° HorizonSteady"),
            offers = listOf(
                ShopOffer(
                    shop = kryInternational,
                    priceBdt = 33500,
                    regularPriceBdt = 36500,
                    warranty = WarrantyType.SHOP_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://kryinternational.com",
                    lastUpdated = "19 mins ago",
                ),
                ShopOffer(
                    shop = startech,
                    priceBdt = 35900,
                    regularPriceBdt = 38500,
                    warranty = WarrantyType.BRAND_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.startech.com.bd",
                    lastUpdated = "40 mins ago",
                ),
                ShopOffer(
                    shop = ryans,
                    priceBdt = 36500,
                    regularPriceBdt = null,
                    warranty = WarrantyType.BRAND_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.ryans.com",
                    lastUpdated = "1 hr ago",
                ),
            ),
        ),
        GadgetProduct(
            id = "sony-ps5-slim-1tb",
            name = "Sony PlayStation 5 Slim (Disc Edition)",
            brand = "Sony",
            category = GadgetCategory.GAMING,
            variant = "1TB SSD • CFI-2000 DualSense Included",
            keySpecs = listOf("1TB Custom SSD", "4K 120Hz Ray Tracing", "DualSense Haptic"),
            offers = listOf(
                ShopOffer(
                    shop = appleGadgets,
                    priceBdt = 63500,
                    regularPriceBdt = 67000,
                    warranty = WarrantyType.SHOP_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.applegadgetsbd.com",
                    lastUpdated = "25 mins ago",
                ),
                ShopOffer(
                    shop = techland,
                    priceBdt = 64900,
                    regularPriceBdt = 68500,
                    warranty = WarrantyType.SHOP_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.techlandbd.com",
                    lastUpdated = "45 mins ago",
                ),
                ShopOffer(
                    shop = pickaboo,
                    priceBdt = 71990,
                    regularPriceBdt = 75990,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.pickaboo.com",
                    lastUpdated = "2 hrs ago",
                ),
            ),
        ),
        GadgetProduct(
            id = "tplink-archer-ax55",
            name = "TP-Link Archer AX55 Wi-Fi 6 Router",
            brand = "TP-Link",
            category = GadgetCategory.NETWORKING,
            variant = "AX3000 Dual-Band Gigabit",
            keySpecs = listOf("3000 Mbps Wi-Fi 6", "4x High-Gain Antennas", "OFDMA + MU-MIMO"),
            offers = listOf(
                ShopOffer(
                    shop = techland,
                    priceBdt = 5650,
                    regularPriceBdt = 6300,
                    warranty = WarrantyType.BRAND_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.techlandbd.com",
                    lastUpdated = "30 mins ago",
                ),
                ShopOffer(
                    shop = startech,
                    priceBdt = 5850,
                    regularPriceBdt = 6500,
                    warranty = WarrantyType.BRAND_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.startech.com.bd",
                    lastUpdated = "50 mins ago",
                ),
                ShopOffer(
                    shop = ryans,
                    priceBdt = 5950,
                    regularPriceBdt = null,
                    warranty = WarrantyType.BRAND_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.ryans.com",
                    lastUpdated = "1 hr ago",
                ),
                ShopOffer(
                    shop = othoba,
                    priceBdt = 6190,
                    regularPriceBdt = 6700,
                    warranty = WarrantyType.BRAND_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.othoba.com",
                    lastUpdated = "3 hrs ago",
                ),
            ),
        ),
        GadgetProduct(
            id = "logitech-mx-master-3s-mouse",
            name = "Logitech MX Master 3S Wireless Mouse",
            brand = "Logitech",
            category = GadgetCategory.MICE,
            variant = "8000 DPI • Quiet Click",
            keySpecs = listOf("8000 DPI Sensor", "Bluetooth + Logi Bolt", "USB-C Quick Charge"),
            offers = listOf(
                ShopOffer(
                    shop = startech,
                    priceBdt = 10400,
                    regularPriceBdt = 11200,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.startech.com.bd",
                    lastUpdated = "35 mins ago",
                ),
                ShopOffer(
                    shop = gadgetMonkey,
                    priceBdt = 10200,
                    regularPriceBdt = 11000,
                    warranty = WarrantyType.SHOP_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://gadgetmonkeybd.com",
                    lastUpdated = "45 mins ago",
                ),
            ),
        ),
        GadgetProduct(
            id = "keychron-k2-pro-keyboard",
            name = "Keychron K2 Pro QMK/VIA Wireless Mechanical Keyboard",
            brand = "Keychron",
            category = GadgetCategory.KEYBOARDS,
            variant = "75% Hot-Swappable RGB",
            keySpecs = listOf("Hot-Swappable Switches", "Bluetooth 5.1 / Wired", "Aluminum Frame"),
            offers = listOf(
                ShopOffer(
                    shop = startech,
                    priceBdt = 11900,
                    regularPriceBdt = 12800,
                    warranty = WarrantyType.BRAND_WARRANTY,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://www.startech.com.bd",
                    lastUpdated = "40 mins ago",
                ),
                ShopOffer(
                    shop = motionView,
                    priceBdt = 11500,
                    regularPriceBdt = 12500,
                    warranty = WarrantyType.OFFICIAL,
                    stockStatus = StockStatus.IN_STOCK,
                    productUrl = "https://motionview.com.bd",
                    lastUpdated = "1 hr ago",
                ),
            ),
        ),
    ).map { product ->
        product.copy(
            specifications = specsForProduct(product.id),
            priceHistory = priceHistoryForProduct(product),
        )
    }

    override suspend fun searchProducts(
        query: String,
        category: GadgetCategory,
        onlyInStock: Boolean,
        sortOption: SortOption,
        includeDelivery: Boolean,
        selectedShopTier: ShopTier?,
        onlyOfficialWarranty: Boolean,
    ): List<GadgetProduct> = filterAndSortProducts(
        catalog = catalog,
        query = query,
        category = category,
        onlyInStock = onlyInStock,
        sortOption = sortOption,
        includeDelivery = includeDelivery,
        selectedShopTier = selectedShopTier,
        onlyOfficialWarranty = onlyOfficialWarranty,
    )

    override suspend fun getAllProducts(): List<GadgetProduct> = catalog

    override suspend fun getProductById(id: String): GadgetProduct? {
        return catalog.firstOrNull { it.id == id }
    }

    override fun getTrackedShops(): List<ShopInfo> = allShops
}
