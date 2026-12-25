package com.codexrakib.webscraping.server

import com.codexrakib.webscraping.data.specsForProduct
import com.codexrakib.webscraping.model.GadgetCategory
import com.codexrakib.webscraping.model.GadgetProduct
import com.codexrakib.webscraping.model.ProductSpec
import com.codexrakib.webscraping.model.ProductSpecGroup
import com.codexrakib.webscraping.model.ShopInfo
import com.codexrakib.webscraping.model.ShopOffer
import com.codexrakib.webscraping.model.StockStatus
import com.codexrakib.webscraping.model.WarrantyType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.slf4j.LoggerFactory
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.concurrent.ConcurrentHashMap

data class ScrapedListing(
    val shop: ShopInfo,
    val title: String,
    val priceBdt: Int,
    val regularPriceBdt: Int? = null,
    val warranty: WarrantyType = WarrantyType.SHOP_WARRANTY,
    val stockStatus: StockStatus = StockStatus.IN_STOCK,
    val productUrl: String,
    val imageUrl: String? = null,
    val keySpecs: List<String> = emptyList(),
    val lastUpdated: String = "Just now",
)

data class PageSliceResult(
    val listings: List<ScrapedListing>,
    val reachedEnd: Boolean,
)

interface ShopScraper {
    val shopInfo: ShopInfo
    suspend fun search(query: String): List<ScrapedListing>
    suspend fun discoverCategoryUrls(): List<String> = emptyList()
    suspend fun scrapeCategory(url: String): List<ScrapedListing> = emptyList()
    suspend fun scrapeCategorySlice(url: String, startPage: Int, endPage: Int): PageSliceResult =
        PageSliceResult(listings = scrapeCategory(url), reachedEnd = true)
}

data class ScrapeBatchResult(
    val products: List<GadgetProduct>,
    val warnings: List<String>,
)

@Serializable
private data class PersistedSpecEntry(
    val url: String,
    val timestampMillis: Long,
    val specs: List<ProductSpecGroup>,
)

@Serializable
data class ScraperHealthReport(
    val status: String,
    val shops: Int,
    val indexedProducts: Int,
    val syncing: Boolean,
    val cachedSpecs: Int,
    val hostStatuses: List<ShopHostStatus>,
)

private val CatalogJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

private val HotCategoryUrlTokens = listOf(
    "iphone", "smartphone", "mobile", "phone", "laptop", "macbook", "mac-mini", "mac_mini",
    "smartwatch", "smart-watch", "watch", "headphone", "earbud", "airpods", "speaker", "audio",
    "tablet", "ipad", "router", "network", "gaming", "mouse", "keyboard", "camera", "drone",
)

class ScraperService(
    private val scrapers: List<ShopScraper>,
    private val cacheTtlMillis: Long = 10 * 60 * 1000L,
    private val perShopTimeoutMillis: Long = 12_000L,
    private val nowMillis: () -> Long = { System.currentTimeMillis() },
    private val catalogSnapshotFile: File? = null,
    private val specsCacheFile: File? = null,
    private val specsCacheTtlMillis: Long = 7L * 24 * 60 * 60 * 1000L,
    private val coldCategoryRefreshMillis: Long = 6L * 60 * 60 * 1000L,
    private val trafficGuard: ShopTrafficGuard = DefaultShopTrafficGuard,
) {
    private val logger = LoggerFactory.getLogger(ScraperService::class.java)

    private data class CachedEntry(
        val timestampMillis: Long,
        val result: ScrapeBatchResult,
    )

    private data class CachedSpecsEntry(
        val timestampMillis: Long,
        val specs: List<ProductSpecGroup>,
    )

    private val cache = ConcurrentHashMap<String, CachedEntry>()
    private val specsCache = ConcurrentHashMap<String, CachedSpecsEntry>().apply {
        loadSpecsCacheEntries().forEach { entry ->
            this[entry.url] = CachedSpecsEntry(entry.timestampMillis, entry.specs)
        }
    }
    private val rawListingsByUrl = ConcurrentHashMap<String, ScrapedListing>()
    private val inFlightSearches = ConcurrentHashMap<String, CompletableDeferred<ScrapeBatchResult>>()
    private val inFlightSpecs = ConcurrentHashMap<String, CompletableDeferred<List<ProductSpecGroup>>>()
    private val rebuildMutex = Mutex()
    private val specsDiskMutex = Mutex()

    @Volatile
    private var snapshotProducts: List<GadgetProduct> = loadSnapshotProducts()

    @Volatile
    private var indexedCatalog: List<GadgetProduct> = snapshotProducts

    @Volatile
    private var lastRebuildMillis: Long = 0L

    @Volatile
    private var lastColdCrawlMillis: Long = 0L

    @Volatile
    var isCatalogSyncing: Boolean = false
        private set

    private var backgroundSyncJob: Job? = null

    fun trackedShops(): List<ShopInfo> = scrapers.map { it.shopInfo }

    fun suggestQueries(query: String, category: GadgetCategory, limit: Int = 8): List<String> =
        com.codexrakib.webscraping.data.buildCategorySearchSuggestions(
            catalog = indexedCatalog,
            query = query,
            category = category,
            limit = limit,
        )

    fun catalogStats(): Pair<Int, Boolean> = indexedCatalog.size to isCatalogSyncing

    fun findProductsByIds(ids: List<String>): List<GadgetProduct> {
        if (ids.isEmpty()) return emptyList()
        val byId = indexedCatalog.associateBy { it.id }
        return ids.distinct().mapNotNull { byId[it] }
    }

    fun healthReport(): ScraperHealthReport = ScraperHealthReport(
        status = "ok",
        shops = scrapers.size,
        indexedProducts = indexedCatalog.size,
        syncing = isCatalogSyncing,
        cachedSpecs = specsCache.size,
        hostStatuses = trafficGuard.statuses(),
    )

    fun startBackgroundCatalogSync(
        scope: CoroutineScope,
        refreshIntervalMillis: Long = 30 * 60 * 1000L,
    ) {
        if (backgroundSyncJob?.isActive == true) return
        backgroundSyncJob = scope.launch(Dispatchers.IO) {
            while (isActive) {
                isCatalogSyncing = true
                runCatching {
                    runFullCatalogCrawlPass()
                }.onFailure { error ->
                    if (error is CancellationException) throw error
                    logger.warn("Background catalog crawl failed: ${error.message}")
                }
                isCatalogSyncing = false
                delay(refreshIntervalMillis)
            }
        }
    }

    private suspend fun runFullCatalogCrawlPass() = coroutineScope {
        val discoveredByShop = scrapers.map { scraper ->
            async {
                val urls = withTimeoutOrNull(12_000L) {
                    runCatching { scraper.discoverCategoryUrls() }.getOrDefault(emptyList())
                }.orEmpty()
                scraper to urls
            }
        }.awaitAll().filter { it.second.isNotEmpty() }

        if (discoveredByShop.isEmpty()) return@coroutineScope

        val now = nowMillis()
        val shouldCrawlCold = lastColdCrawlMillis == 0L || (now - lastColdCrawlMillis >= coldCategoryRefreshMillis)
        val unfinishedHotByShop = ConcurrentHashMap<String, List<String>>()

        // Phase 1: Cross-shop parallel fast pass (1 sequential worker per shop, pages 1..3 of hot categories)
        discoveredByShop.map { (scraper, urls) ->
            async {
                val hotUrls = urls.filter(::isHotCategoryUrl).ifEmpty { urls }
                val remainingForDeepPass = mutableListOf<String>()
                for (url in hotUrls) {
                    val outcome = runCatching {
                        withTimeoutOrNull(45_000L) {
                            scraper.scrapeCategorySlice(url, startPage = 1, endPage = 3)
                        }
                    }
                    val blocked = outcome.exceptionOrNull() as? ShopBlockedException
                    if (blocked != null) {
                        logger.warn("${scraper.shopInfo.name} entering cooldown (${blocked.statusCode}, retry in ${blocked.retryAfterSeconds}s)")
                        return@async
                    }
                    val slice = outcome.getOrNull() ?: continue
                    if (slice.listings.isNotEmpty()) {
                        slice.listings.forEach { listing -> rawListingsByUrl[listing.productUrl] = listing }
                        maybeRebuildIndexedCatalog(force = false, saveToDisk = false)
                    }
                    if (!slice.reachedEnd) {
                        remainingForDeepPass.add(url)
                    }
                }
                if (remainingForDeepPass.isNotEmpty()) {
                    unfinishedHotByShop[scraper.shopInfo.id] = remainingForDeepPass
                }
            }
        }.awaitAll()

        maybeRebuildIndexedCatalog(force = true, saveToDisk = true)

        // Phase 2: Deep pass (pages 4..15 for unfinished hot categories + cold categories when due)
        discoveredByShop.map { (scraper, urls) ->
            async {
                val deepTasks = buildList {
                    unfinishedHotByShop[scraper.shopInfo.id].orEmpty().forEach { url ->
                        add(url to 4)
                    }
                    if (shouldCrawlCold) {
                        val hotSet = urls.filter(::isHotCategoryUrl).ifEmpty { urls }.toSet()
                        urls.filterNot { it in hotSet }.forEach { url ->
                            add(url to 1)
                        }
                    }
                }
                for ((url, startPage) in deepTasks) {
                    val outcome = runCatching {
                        withTimeoutOrNull(45_000L) {
                            scraper.scrapeCategorySlice(url, startPage = startPage, endPage = 15)
                        }
                    }
                    val blocked = outcome.exceptionOrNull() as? ShopBlockedException
                    if (blocked != null) {
                        logger.warn("${scraper.shopInfo.name} deep pass paused (${blocked.statusCode}, retry in ${blocked.retryAfterSeconds}s)")
                        return@async
                    }
                    val slice = outcome.getOrNull() ?: continue
                    if (slice.listings.isNotEmpty()) {
                        slice.listings.forEach { listing -> rawListingsByUrl[listing.productUrl] = listing }
                        maybeRebuildIndexedCatalog(force = false, saveToDisk = false)
                    }
                }
            }
        }.awaitAll()

        if (shouldCrawlCold) {
            lastColdCrawlMillis = nowMillis()
        }
        maybeRebuildIndexedCatalog(force = true, saveToDisk = true)
        logger.info("Catalog crawl pass finished: ${rawListingsByUrl.size} listings -> ${indexedCatalog.size} merged products")
    }

    private fun isHotCategoryUrl(url: String): Boolean {
        val lower = url.lowercase()
        return HotCategoryUrlTokens.any { lower.contains(it) }
    }

    private suspend fun maybeRebuildIndexedCatalog(force: Boolean, saveToDisk: Boolean) {
        if (!force) {
            val elapsed = nowMillis() - lastRebuildMillis
            if (indexedCatalog.size >= 40 && elapsed < 8_000L) return
        }
        rebuildMutex.withLock {
            if (!force) {
                val elapsed = nowMillis() - lastRebuildMillis
                if (indexedCatalog.size >= 40 && elapsed < 8_000L) return
            }
            rebuildIndexedCatalog(saveToDisk = saveToDisk)
            lastRebuildMillis = nowMillis()
        }
    }

    private fun rebuildIndexedCatalog(saveToDisk: Boolean) {
        val liveMerged = if (rawListingsByUrl.isNotEmpty()) {
            mergeScrapedListings(rawListingsByUrl.values.toList())
        } else {
            emptyList()
        }
        val combined = (liveMerged + snapshotProducts).distinctBy { it.id }
        if (combined.isNotEmpty()) {
            indexedCatalog = combined
            if (saveToDisk) {
                saveSnapshotProducts(combined)
            }
        }
    }

    private fun loadSnapshotProducts(): List<GadgetProduct> {
        val file = catalogSnapshotFile ?: return emptyList()
        if (!file.exists()) return emptyList()
        return runCatching {
            CatalogJson.decodeFromString(ListSerializer(GadgetProduct.serializer()), file.readText())
                .mapNotNull(::sanitizeSnapshotProduct)
        }.getOrDefault(emptyList())
    }

    private fun sanitizeSnapshotProduct(product: GadgetProduct): GadgetProduct? {
        val validOffers = product.offers.filterNot { offer ->
            val reg = offer.regularPriceBdt ?: return@filterNot false
            reg >= 25_000 && offer.priceBdt < reg / 4
        }
        if (validOffers.isEmpty()) return null
        val category = ProductNormalizer.inferCategory(product.name)
        val brand = ProductNormalizer.inferBrand(product.name)
        return product.copy(
            brand = brand,
            category = category,
            offers = validOffers,
            imageUrl = product.imageUrl?.takeUnless { isBadgeOrDecorationImageUrl(it) },
        )
    }

    private fun saveSnapshotProducts(products: List<GadgetProduct>) {
        val file = catalogSnapshotFile ?: return
        runCatching {
            writeTextAtomically(
                file = file,
                content = CatalogJson.encodeToString(ListSerializer(GadgetProduct.serializer()), products),
            )
        }.onFailure { err ->
            logger.warn("Could not save catalog snapshot: ${err.message}")
        }
    }

    private fun loadSpecsCacheEntries(): List<PersistedSpecEntry> {
        val file = specsCacheFile ?: return emptyList()
        if (!file.exists()) return emptyList()
        val now = nowMillis()
        return runCatching {
            CatalogJson.decodeFromString(ListSerializer(PersistedSpecEntry.serializer()), file.readText())
                .filter { now - it.timestampMillis < specsCacheTtlMillis && it.specs.isNotEmpty() }
        }.getOrDefault(emptyList())
    }

    private suspend fun persistSpecsCache() {
        val file = specsCacheFile ?: return
        val now = nowMillis()
        specsDiskMutex.withLock {
            val validEntries = specsCache.entries
                .asSequence()
                .filter { now - it.value.timestampMillis < specsCacheTtlMillis && it.value.specs.isNotEmpty() }
                .sortedByDescending { it.value.timestampMillis }
                .take(2_000)
                .map { PersistedSpecEntry(url = it.key, timestampMillis = it.value.timestampMillis, specs = it.value.specs) }
                .toList()
            runCatching {
                writeTextAtomically(
                    file = file,
                    content = CatalogJson.encodeToString(ListSerializer(PersistedSpecEntry.serializer()), validEntries),
                )
            }.onFailure { err ->
                logger.warn("Could not save specs cache: ${err.message}")
            }
        }
    }

    private fun writeTextAtomically(file: File, content: String) {
        val parent = file.absoluteFile.parentFile
        parent?.mkdirs()
        val tempFile = File(parent, "${file.name}.tmp")
        tempFile.writeText(content)
        try {
            Files.move(
                tempFile.toPath(),
                file.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE,
            )
        } catch (_: Exception) {
            Files.move(
                tempFile.toPath(),
                file.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
            )
        }
    }

    suspend fun search(
        rawQuery: String,
        category: GadgetCategory = GadgetCategory.ALL,
    ): ScrapeBatchResult {
        val normalizedQuery = rawQuery.trim()
        val currentIndex = indexedCatalog

        if (normalizedQuery.isEmpty()) {
            val categoryMatchesCount = if (category == GadgetCategory.ALL) {
                currentIndex.size
            } else {
                currentIndex.count { it.category == category }
            }
            val enoughIndexed = (category == GadgetCategory.ALL && currentIndex.size >= 30) ||
                (category != GadgetCategory.ALL && categoryMatchesCount >= 12) ||
                (!isCatalogSyncing && currentIndex.isNotEmpty())
            if (enoughIndexed) {
                return ScrapeBatchResult(products = currentIndex, warnings = emptyList())
            }

            val seedResult = if (category == GadgetCategory.ALL) {
                loadPopularHomeFeed()
            } else {
                loadCategoryFeed(category)
            }
            val merged = (seedResult.products + currentIndex).distinctBy { it.id }
            return ScrapeBatchResult(products = merged, warnings = seedResult.warnings)
        }

        val cacheKey = normalizedQuery.lowercase()
        val cached = cache[cacheKey]
        val now = nowMillis()
        val liveBatch = if (cached != null && now - cached.timestampMillis < cacheTtlMillis) {
            cached.result
        } else {
            val result = searchWithSingleflight(cacheKey, normalizedQuery)
            if (result.products.isNotEmpty()) {
                evictExpiredIfNeeded(nowMillis())
                cache[cacheKey] = CachedEntry(timestampMillis = nowMillis(), result = result)
            }
            result
        }

        val combined = (liveBatch.products + indexedCatalog).distinctBy { it.id }
        return ScrapeBatchResult(products = combined, warnings = liveBatch.warnings)
    }

    private suspend fun searchWithSingleflight(cacheKey: String, query: String): ScrapeBatchResult {
        while (true) {
            val existing = inFlightSearches[cacheKey]
            if (existing != null) {
                return existing.await()
            }
            val created = CompletableDeferred<ScrapeBatchResult>()
            if (inFlightSearches.putIfAbsent(cacheKey, created) == null) {
                try {
                    val result = scrapeSingleQuery(query)
                    created.complete(result)
                    return result
                } catch (ce: CancellationException) {
                    created.cancel(ce)
                    throw ce
                } catch (t: Throwable) {
                    created.completeExceptionally(t)
                    throw t
                } finally {
                    inFlightSearches.remove(cacheKey, created)
                }
            }
        }
    }

    private suspend fun loadPopularHomeFeed(): ScrapeBatchResult {
        return loadSeededFeed(
            cacheKey = "__home_feed__",
            seedQueries = listOf(
                "iphone",
                "laptop",
                "macbook",
                "mac mini",
                "samsung galaxy",
                "smartwatch",
                "headphone",
                "router",
            ),
        )
    }

    private suspend fun loadCategoryFeed(category: GadgetCategory): ScrapeBatchResult {
        val seedQueries = when (category) {
            GadgetCategory.ALL -> return loadPopularHomeFeed()
            GadgetCategory.SMARTPHONES -> listOf("iphone", "samsung galaxy")
            GadgetCategory.LAPTOPS -> listOf("laptop", "macbook", "mac mini")
            GadgetCategory.SMARTWATCHES -> listOf("smartwatch", "apple watch")
            GadgetCategory.HEADPHONES -> listOf("headphone", "earbuds")
            GadgetCategory.SPEAKERS -> listOf("bluetooth speaker", "soundbar")
            GadgetCategory.TABLETS -> listOf("ipad", "tablet")
            GadgetCategory.CAMERAS -> listOf("action camera", "drone")
            GadgetCategory.GAMING -> listOf("playstation", "gamepad")
            GadgetCategory.MICE -> listOf("gaming mouse", "wireless mouse")
            GadgetCategory.KEYBOARDS -> listOf("mechanical keyboard", "wireless keyboard")
            GadgetCategory.NETWORKING -> listOf("wifi router", "mesh router")
            GadgetCategory.ACCESSORIES -> listOf("power bank", "gan charger")
        }
        return loadSeededFeed(
            cacheKey = "__cat_${category.name}__",
            seedQueries = seedQueries,
        )
    }

    private suspend fun loadSeededFeed(
        cacheKey: String,
        seedQueries: List<String>,
    ): ScrapeBatchResult {
        val cached = cache[cacheKey]
        val now = nowMillis()
        if (cached != null && now - cached.timestampMillis < cacheTtlMillis) {
            return cached.result
        }

        val allBatches = mutableListOf<ScrapeBatchResult>()
        for (chunk in seedQueries.chunked(2)) {
            val chunkBatches = coroutineScope {
                chunk.map { q -> async { search(q) } }.awaitAll()
            }
            allBatches.addAll(chunkBatches)
        }

        val combinedProducts = allBatches
            .flatMap { it.products }
            .distinctBy { it.id }
        val combinedWarnings = allBatches
            .flatMap { it.warnings }
            .distinct()

        val result = ScrapeBatchResult(
            products = combinedProducts,
            warnings = combinedWarnings,
        )
        if (combinedProducts.isNotEmpty()) {
            evictExpiredIfNeeded(now)
            cache[cacheKey] = CachedEntry(timestampMillis = now, result = result)
        }
        return result
    }

    private suspend fun scrapeSingleQuery(query: String): ScrapeBatchResult {
        val warnings = mutableListOf<String>()
        val perShopResults = coroutineScope {
            scrapers.map { scraper ->
                async {
                    val outcome = withTimeoutOrNull(perShopTimeoutMillis) {
                        runCatching { scraper.search(query) }
                    }
                    when {
                        outcome == null -> {
                            val msg = "${scraper.shopInfo.name}: timed out"
                            logger.warn(msg)
                            warnings.add(msg)
                            emptyList()
                        }
                        outcome.isFailure -> {
                            val err = outcome.exceptionOrNull()?.message ?: "scrape error"
                            val msg = "${scraper.shopInfo.name}: $err"
                            logger.warn(msg)
                            warnings.add(msg)
                            emptyList()
                        }
                        else -> outcome.getOrDefault(emptyList())
                    }
                }
            }.awaitAll()
        }

        val listings = perShopResults.flatten()
        if (listings.isNotEmpty()) {
            listings.forEach { listing ->
                rawListingsByUrl[listing.productUrl] = listing
            }
            maybeRebuildIndexedCatalog(force = false, saveToDisk = false)
        }
        val merged = mergeScrapedListings(listings)
        return ScrapeBatchResult(products = merged, warnings = warnings)
    }

    suspend fun fetchSpecifications(
        productUrl: String,
        fallbackUrls: List<String> = emptyList(),
        fetcher: suspend (String) -> List<ProductSpecGroup> = { fetchProductSpecifications(it) },
    ): List<ProductSpecGroup> {
        val cleanUrl = productUrl.trim()
        if (cleanUrl.isBlank()) return emptyList()

        val now = nowMillis()
        val cached = specsCache[cleanUrl]
        if (cached != null && now - cached.timestampMillis < specsCacheTtlMillis) {
            return cached.specs
        }

        val candidates = (listOf(cleanUrl) + fallbackUrls.map { it.trim() }.filter { it.isNotBlank() && it != cleanUrl }.take(2))
            .distinct()

        while (true) {
            val existing = inFlightSpecs[cleanUrl]
            if (existing != null) {
                return existing.await()
            }
            val created = CompletableDeferred<List<ProductSpecGroup>>()
            if (inFlightSpecs.putIfAbsent(cleanUrl, created) == null) {
                try {
                    var bestSpecs: List<ProductSpecGroup> = emptyList()
                    var bestSourceUrl = cleanUrl
                    for (candidateUrl in candidates) {
                        val fetched = withTimeoutOrNull(perShopTimeoutMillis) {
                            runCatching { fetcher(candidateUrl) }.getOrDefault(emptyList())
                        }.orEmpty()
                        val totalSpecsCount = fetched.sumOf { it.specs.size }
                        if (totalSpecsCount > bestSpecs.sumOf { it.specs.size }) {
                            bestSpecs = fetched
                            bestSourceUrl = candidateUrl
                        }
                        if (totalSpecsCount >= 4) break
                    }

                    if (bestSpecs.isNotEmpty()) {
                        val savedAt = nowMillis()
                        specsCache[cleanUrl] = CachedSpecsEntry(timestampMillis = savedAt, specs = bestSpecs)
                        if (bestSourceUrl != cleanUrl) {
                            specsCache[bestSourceUrl] = CachedSpecsEntry(timestampMillis = savedAt, specs = bestSpecs)
                        }
                        persistSpecsCache()
                    }
                    created.complete(bestSpecs)
                    return bestSpecs
                } catch (ce: CancellationException) {
                    created.cancel(ce)
                    throw ce
                } catch (t: Throwable) {
                    created.completeExceptionally(t)
                    throw t
                } finally {
                    inFlightSpecs.remove(cleanUrl, created)
                }
            }
        }
    }

    private fun evictExpiredIfNeeded(now: Long) {
        if (cache.size < 60) return
        val iterator = cache.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (now - entry.value.timestampMillis >= cacheTtlMillis) {
                iterator.remove()
            }
        }
    }
}

object ProductNormalizer {

    private val bdtDigitRegex = Regex("""(\d[\d,]{2,})""")
    private val storageRegex = Regex("""\b(\d{2,4}\s?(?:GB|TB))\b""", RegexOption.IGNORE_CASE)
    private val mmRegex = Regex("""\b(\d{2}\s?mm)\b""", RegexOption.IGNORE_CASE)

    private val noiseWords = setOf(
        "official", "unofficial", "global", "international", "edition", "warranty",
        "bd", "smartphone", "mobile", "phone", "watch", "smartwatch", "original",
        "black", "white", "blue", "silver", "gold", "green", "pink", "purple",
        "titanium", "desert", "natural", "midnight", "starlight", "graphite", "gray", "grey",
    )

    fun parseBdtPrice(raw: String): Int? {
        val cleaned = raw
            .replace("\u09F3", "")
            .replace("BDT", "", ignoreCase = true)
            .replace("Tk", "", ignoreCase = true)
            .trim()
        if (cleaned.contains("call", ignoreCase = true) ||
            cleaned.contains("tba", ignoreCase = true) ||
            cleaned.contains("upcoming", ignoreCase = true)
        ) {
            return null
        }
        val match = bdtDigitRegex.find(cleaned) ?: return null
        val digits = match.groupValues[1].replace(",", "")
        return digits.toIntOrNull()?.takeIf { it >= 100 }
    }

    private val brandMatchRegexes: List<Pair<String, Regex>> by lazy {
        listOf(
            "Apple", "Samsung", "Xiaomi", "Redmi", "Poco", "OnePlus", "Realme",
            "Oppo", "Vivo", "Nothing", "Google", "Sony", "JBL", "Anker",
            "Soundcore", "Logitech", "TP-Link", "Asus", "Lenovo", "HP",
            "Dell", "Acer", "MSI", "Canon", "Nikon", "DJI", "GoPro",
            "Marshall", "Bose", "Sennheiser", "Garmin", "Amazfit", "Huawei",
            "Baseus", "Ugreen", "Hoco", "Razer", "Keychron", "Nintendo",
            "Chuwi", "Gigabyte", "Infinix", "Tecno", "A4Tech", "Rapoo",
            "Redragon", "Corsair", "Royal Kludge", "Aula", "Havit",
            "Kospet", "Imiki", "Colmi", "Oraimo", "Haylou",
            "Honor", "Nokia", "Motorola", "iQOO", "Symphony",
        ).map { brand ->
            brand to Regex("""(?:^|[^a-z0-9])${Regex.escape(brand.lowercase())}(?:[^a-z0-9]|$)""")
        }
    }

    private val smartphoneBrandRegex = Regex(
        """\b(iphone|samsung|galaxy\s+[msfazn]\d*|pixel|redmi|oneplus|xiaomi|realme|oppo|vivo|iqoo|honor|nokia|motorola|moto\s+[a-z0-9]+|infinix|tecno|poco|cmf\s+phone|nothing\s+phone|huawei|symphony|itel)\b""",
        RegexOption.IGNORE_CASE,
    )

    fun inferBrand(title: String): String {
        val lower = title.lowercase()
        brandMatchRegexes.firstOrNull { (_, regex) -> regex.containsMatchIn(lower) }?.let { return it.first }
        val isThirdPartyAccessory = lower.containsAny(
            "for iphone", "for ipad", "for macbook", "for mac mini", "for imac",
            "for laptop", "for samsung", "for galaxy", "compatible with", "docking station",
        )
        if (!isThirdPartyAccessory && lower.containsAny("iphone", "ipad", "macbook", "mac mini", "imac", "mac studio", "airpods")) {
            return "Apple"
        }
        if (!isThirdPartyAccessory && lower.contains("galaxy")) return "Samsung"
        if (!isThirdPartyAccessory && lower.contains("pixel")) return "Google"
        if (!isThirdPartyAccessory && lower.containsAny("wh-1000", "wf-1000")) return "Sony"
        if (!isThirdPartyAccessory && lower.containsAny("vivobook", "zenbook", "rog strix", "rog zephyrus", "tuf gaming")) return "Asus"
        if (!isThirdPartyAccessory && lower.containsAny("ideapad", "thinkpad", "thinkbook", "legion", "loq")) return "Lenovo"
        if (!isThirdPartyAccessory && lower.containsAny("pavilion", "victus", "elitebook", "probook", "omnibook")) return "HP"
        if (!isThirdPartyAccessory && lower.containsAny("inspiron", "latitude", "vostro", "xps")) return "Dell"
        if (!isThirdPartyAccessory && lower.containsAny("nitro", "aspire", "predator")) return "Acer"
        return title.trim().split(" ").firstOrNull()?.takeIf { it.isNotBlank() } ?: "Gadget"
    }

    fun inferCategory(title: String): GadgetCategory {
        val lower = title.lowercase()
        return when {
            lower.containsAny(
                "case for", "cover for", "for macbook", "for mac mini", "for imac",
                "for laptop", "for lenovo laptop", "for iphone", "for ipad", "for samsung", "for galaxy",
                "for oppo", "for vivo", "for honor", "for nokia", "for xiaomi", "for redmi",
                "for oneplus", "for realme", "for nothing", "for motorola", "for google", "for pixel",
                "docking station", "mac mini hub", "mac mini dock", "mac mini stand",
                "laptop bag", "laptop stand", "laptop mount", "laptop cooler",
                "laptop cooling", "laptop sleeve", "laptop charger", "laptop adapter",
                "laptop original adapter", "laptop battery", "laptop ram", "desktop ram",
                "so-dimm", "sodimm", "u-dimm", "udimm", "pc3l", "usb-c hub", "usb c hub",
                "converter for", "power adapter", "macbook charger", "macbook case",
                "macbook sleeve", "power bank", "powerbank", "microphone", "lavalier",
                "protector", "tempered glass", "camera lens", "stylus", "s pen", "m-pen",
                "phone drive", "tracker", "shutter grip", "gaming controller",
                "holder", "tripod", "gaming monitor", "curved monitor", "ips monitor", "programming monitor",
                "mouse pad", "mousepad", "wrist rest", "keycap", "keyboard cover",
                "keyboard protector", "ssd bundle", "combo with", "digital notebook", "huion",
                "printer", "all-in-one pc", "all in one desktop", "desktop pc",
                "air fryer", "airfryer", "handheld fan", "hair dryer", "vacuum cleaner", "tv box",
                "projector", "honor choice",
            ) -> GadgetCategory.ACCESSORIES
            lower.containsAny("router", "mesh", "modem", "deco", "archer") -> GadgetCategory.NETWORKING
            lower.containsAny("ps5", "ps4", "playstation", "xbox", "nintendo", "gamepad", "joystick", "steam deck", "rog ally") ->
                GadgetCategory.GAMING
            lower.containsAny("gaming mouse", "wireless mouse", "wired mouse", "bluetooth mouse", "mouse") ->
                GadgetCategory.MICE
            lower.containsAny("mechanical keyboard", "gaming keyboard", "wireless keyboard", "keyboard") &&
                !lower.containsAny("laptop", "notebook", "macbook", "chromebook") ->
                GadgetCategory.KEYBOARDS
            lower.containsAny(
                "macbook", "mac mini", "imac", "mac studio", "laptop", "notebook", "thinkpad",
                "thinkbook", "expertbook", "omnibook", "vivobook", "zenbook", "ideapad", "inspiron",
                "pavilion", "victus", "elitebook", "probook", "latitude", "vostro", "tuf gaming",
                "tuf a14", "tuf a15", "tuf a16", "tuf f16", "rog strix", "rog zephyrus",
                "legion", "loq", "nitro", "aspire", "predator", "modern 14", "modern 15",
                "cyborg", "katana", "thin 15", "thin a15", "chromebook", "surface laptop", "corebook",
            ) -> GadgetCategory.LAPTOPS
            lower.containsAny(
                "charger", "cable", "adapter", "hub", "magsafe", "gan ", "dongle",
            ) -> GadgetCategory.ACCESSORIES
            lower.containsAny(
                "watch", "smart band", "mi band", "galaxy fit", "band 7", "band 8", "band 9",
                "fitbit", "garmin", "amazfit",
            ) -> GadgetCategory.SMARTWATCHES
            lower.containsAny("headphone", "earbud", "airpods", "buds", "headset", "wh-1000", "wf-1000", "iem") ->
                GadgetCategory.HEADPHONES
            lower.containsAny("speaker", "soundbar", "flip 6", "charge 5", "boombox") -> GadgetCategory.SPEAKERS
            lower.containsAny("ipad", "tablet", "matepad", "galaxy tab", "tab s", "pad ") -> GadgetCategory.TABLETS
            lower.containsAny("camera", "drone", "gopro", "mavic", "osmo", "alpha", "eos ") -> GadgetCategory.CAMERAS
            lower.containsAny("wi-fi", "wifi") -> GadgetCategory.NETWORKING
            lower.containsAny("smartphone", "5g") || smartphoneBrandRegex.containsMatchIn(lower) ->
                GadgetCategory.SMARTPHONES
            else -> GadgetCategory.ACCESSORIES
        }
    }

    private val chipTierRegex = Regex(
        """\b(rtx\s?\d{4}(?:\s?ti|\s?super)?|gtx\s?\d{4}(?:\s?ti)?|core\s?(?:i[3579]|ultra\s?[579])|ryzen\s?[3579]|m[1-9](?:\s?(?:pro|max|ultra))?)\b""",
        RegexOption.IGNORE_CASE,
    )

    fun canonicalKey(title: String): String {
        val normalized = title.lowercase()
            .replace(Regex("""[()\[\]/|\\•\-–_+]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        val rawTokens = normalized.split(" ")
            .filter { token -> token.length > 1 && token !in noiseWords }
        val stripImpliedBrand = rawTokens.any {
            it in setOf("iphone", "ipad", "macbook", "airpods", "galaxy", "pixel")
        }
        val tokens = rawTokens
            .filterNot { stripImpliedBrand && it in setOf("apple", "samsung", "google") }
            .take(6)
            .toMutableList()
        chipTierRegex.findAll(title)
            .map { it.groupValues[1].replace(" ", "").lowercase() }
            .distinct()
            .take(2)
            .forEach { tier ->
                if (tier !in tokens && tokens.size < 10) {
                    tokens.add(tier)
                }
            }
        storageRegex.findAll(title)
            .map { it.groupValues[1].replace(" ", "").lowercase() }
            .distinct()
            .take(2)
            .forEach { cap ->
                if (cap !in tokens && tokens.size < 10) {
                    tokens.add(cap)
                }
            }
        return tokens.joinToString("-")
            .ifBlank { normalized.replace(" ", "-").take(40) }
    }

    fun extractVariant(title: String): String {
        val parts = mutableListOf<String>()
        storageRegex.find(title)?.groupValues?.getOrNull(1)?.let {
            parts.add(it.replace(" ", "").uppercase())
        }
        mmRegex.find(title)?.groupValues?.getOrNull(1)?.let {
            parts.add(it.replace(" ", "").lowercase())
        }
        return if (parts.isNotEmpty()) parts.joinToString(" • ") else "Standard Variant"
    }

    private fun String.containsAny(vararg needles: String): Boolean =
        needles.any { this.contains(it) }
}

fun mergeScrapedListings(listings: List<ScrapedListing>): List<GadgetProduct> {
    if (listings.isEmpty()) return emptyList()

    val grouped = listings.groupBy { ProductNormalizer.canonicalKey(it.title) }
    return grouped.entries.map { (key, items) ->
        val primary = items.first()
        val bestTitle = items.minByOrNull { it.title.length }?.title ?: primary.title
        val brand = ProductNormalizer.inferBrand(bestTitle)
        val category = ProductNormalizer.inferCategory(bestTitle)
        val variant = ProductNormalizer.extractVariant(bestTitle)
        val bestImage = items.firstNotNullOfOrNull { item ->
            item.imageUrl?.takeIf { it.isNotBlank() && !isBadgeOrDecorationImageUrl(it) }
        }

        val offers = items
            .groupBy { it.shop.id }
            .values
            .map { shopItems ->
                val cheapestForShop = shopItems.minByOrNull { it.priceBdt } ?: shopItems.first()
                ShopOffer(
                    shop = cheapestForShop.shop,
                    priceBdt = cheapestForShop.priceBdt,
                    regularPriceBdt = cheapestForShop.regularPriceBdt,
                    warranty = cheapestForShop.warranty,
                    stockStatus = cheapestForShop.stockStatus,
                    productUrl = cheapestForShop.productUrl,
                    lastUpdated = cheapestForShop.lastUpdated,
                )
            }

        val combinedKeySpecs = items
            .flatMap { it.keySpecs }
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(4)
            .ifEmpty {
                listOf(brand, category.label, variant)
            }

        val knownSpecs = specsForProduct(key)
        val resolvedSpecs = if (knownSpecs.isNotEmpty()) {
            knownSpecs
        } else {
            listOf(
                ProductSpecGroup(
                    groupName = "Overview",
                    specs = listOf(
                        ProductSpec("Brand", brand),
                        ProductSpec("Category", category.label),
                        ProductSpec("Variant", variant),
                        ProductSpec("Tracked Shops", "${offers.size} BD store(s)"),
                    ),
                )
            )
        }

        GadgetProduct(
            id = key,
            name = bestTitle,
            brand = brand,
            category = category,
            variant = variant,
            keySpecs = combinedKeySpecs,
            offers = offers,
            imageUrl = bestImage,
            specifications = resolvedSpecs,
        )
    }
}
