package com.codexrakib.webscraping.server

import com.codexrakib.webscraping.model.ProductSpec
import com.codexrakib.webscraping.model.ProductSpecGroup
import com.codexrakib.webscraping.model.ShopInfo
import com.codexrakib.webscraping.model.ShopTier
import com.codexrakib.webscraping.model.StockStatus
import com.codexrakib.webscraping.model.WarrantyType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

private const val USER_AGENT =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

enum class RequestPriority {
    INTERACTIVE,
    BACKGROUND,
}

enum class ShopHealthState {
    OK,
    COOLDOWN,
}

@Serializable
data class ShopHostStatus(
    val host: String,
    val state: ShopHealthState,
    val consecutiveBlocks: Int,
    val cooldownRemainingSeconds: Long,
    val totalRequests: Int,
)

class ShopBlockedException(
    val host: String,
    val statusCode: Int,
    val retryAfterSeconds: Long,
) : RuntimeException("HTTP $statusCode from $host (cooldown ${retryAfterSeconds}s)")

data class HttpFetchOutcome(
    val statusCode: Int,
    val retryAfterSeconds: Long? = null,
    val document: Document? = null,
    val rawBody: String? = null,
)

class ShopTrafficGuard(
    private val backgroundGapRangeMs: LongRange = 650L..1250L,
    private val interactiveGapRangeMs: LongRange = 250L..450L,
    private val firstBlockCooldownMs: Long = 10 * 60 * 1000L,
    private val maxBlockCooldownMs: Long = 30 * 60 * 1000L,
    private val nowMillis: () -> Long = { System.currentTimeMillis() },
    private val fetcher: (String, Int) -> HttpFetchOutcome = ::defaultJsoupFetch,
) {
    private data class HostSlot(
        val mutex: Mutex = Mutex(),
        @Volatile var lastRequestMillis: Long = 0L,
        @Volatile var cooldownUntilMillis: Long = 0L,
        @Volatile var consecutiveBlocks: Int = 0,
        @Volatile var lastBlockStatusCode: Int = 429,
        @Volatile var totalRequests: Int = 0,
    )

    private val slots = ConcurrentHashMap<String, HostSlot>()

    fun normalizeHost(url: String): String =
        runCatching { URI(url).host?.lowercase()?.removePrefix("www.") }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: "unknown"

    suspend fun fetchDocument(
        url: String,
        priority: RequestPriority = RequestPriority.BACKGROUND,
        timeoutMillis: Int = 9_000,
    ): Document? = executeRateLimited(url, priority, timeoutMillis)?.document

    suspend fun fetchText(
        url: String,
        priority: RequestPriority = RequestPriority.BACKGROUND,
        timeoutMillis: Int = 9_000,
    ): String? = executeRateLimited(url, priority, timeoutMillis)?.rawBody

    private suspend fun executeRateLimited(
        url: String,
        priority: RequestPriority,
        timeoutMillis: Int,
    ): HttpFetchOutcome? {
        val host = normalizeHost(url)
        val slot = slots.computeIfAbsent(host) { HostSlot() }

        return slot.mutex.withLock {
            val now = nowMillis()
            if (now < slot.cooldownUntilMillis) {
                val remainingSec = ((slot.cooldownUntilMillis - now) / 1000L).coerceAtLeast(1L)
                throw ShopBlockedException(host, slot.lastBlockStatusCode, remainingSec)
            }

            val gapRange = when (priority) {
                RequestPriority.INTERACTIVE -> interactiveGapRangeMs
                RequestPriority.BACKGROUND -> backgroundGapRangeMs
            }
            if (slot.lastRequestMillis > 0L && gapRange.last > 0L) {
                val targetGap = if (gapRange.first >= gapRange.last) {
                    gapRange.first
                } else {
                    Random.nextLong(gapRange.first, gapRange.last + 1L)
                }
                val elapsed = nowMillis() - slot.lastRequestMillis
                if (elapsed < targetGap) {
                    delay(targetGap - elapsed)
                }
            }

            slot.totalRequests += 1
            val outcome = withContext(Dispatchers.IO) {
                fetcher(url, timeoutMillis)
            }
            val afterMillis = nowMillis()
            slot.lastRequestMillis = afterMillis

            when {
                outcome.statusCode in setOf(429, 403, 503) -> {
                    slot.consecutiveBlocks += 1
                    slot.lastBlockStatusCode = outcome.statusCode
                    val computedCooldown = (firstBlockCooldownMs shl (slot.consecutiveBlocks - 1).coerceAtMost(2))
                        .coerceAtMost(maxBlockCooldownMs)
                    val retryAfterMs = outcome.retryAfterSeconds
                        ?.takeIf { it in 1L..3600L }
                        ?.times(1000L)
                        ?: computedCooldown
                    val effectiveCooldown = maxOf(retryAfterMs, computedCooldown).coerceAtMost(maxBlockCooldownMs)
                    slot.cooldownUntilMillis = afterMillis + effectiveCooldown
                    throw ShopBlockedException(host, outcome.statusCode, (effectiveCooldown / 1000L).coerceAtLeast(1L))
                }
                outcome.statusCode == 404 -> null
                outcome.statusCode >= 400 -> {
                    throw IllegalStateException("HTTP ${outcome.statusCode} for $url")
                }
                else -> {
                    slot.consecutiveBlocks = 0
                    slot.cooldownUntilMillis = 0L
                    outcome
                }
            }
        }
    }

    fun statuses(): List<ShopHostStatus> {
        val now = nowMillis()
        return slots.entries
            .sortedBy { it.key }
            .map { (host, slot) ->
                val remainingSec = if (now < slot.cooldownUntilMillis) {
                    ((slot.cooldownUntilMillis - now) / 1000L).coerceAtLeast(1L)
                } else {
                    0L
                }
                ShopHostStatus(
                    host = host,
                    state = if (remainingSec > 0L) ShopHealthState.COOLDOWN else ShopHealthState.OK,
                    consecutiveBlocks = slot.consecutiveBlocks,
                    cooldownRemainingSeconds = remainingSec,
                    totalRequests = slot.totalRequests,
                )
            }
    }
}

private fun defaultJsoupFetch(url: String, timeoutMillis: Int): HttpFetchOutcome {
    val response = Jsoup.connect(url)
        .userAgent(USER_AGENT)
        .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,application/json,*/*;q=0.8")
        .header("Accept-Language", "en-US,en;q=0.9")
        .timeout(timeoutMillis)
        .followRedirects(true)
        .ignoreHttpErrors(true)
        .ignoreContentType(true)
        .execute()
    val statusCode = response.statusCode()
    val retryAfter = response.header("Retry-After")?.trim()?.toLongOrNull()
    val body = if (statusCode in 200..299) response.body() else null
    val contentType = response.contentType().orEmpty()
    val document = if (body != null && !contentType.contains("json", ignoreCase = true)) {
        Jsoup.parse(body, response.url().toExternalForm())
    } else {
        null
    }
    return HttpFetchOutcome(
        statusCode = statusCode,
        retryAfterSeconds = retryAfter,
        document = document,
        rawBody = body,
    )
}

val DefaultShopTrafficGuard = ShopTrafficGuard()

private suspend fun fetchHtmlDocument(
    url: String,
    priority: RequestPriority = RequestPriority.BACKGROUND,
    timeoutMillis: Int = 9_000,
): Document? = DefaultShopTrafficGuard.fetchDocument(
    url = url,
    priority = priority,
    timeoutMillis = timeoutMillis,
)

private suspend fun fetchRawText(
    url: String,
    priority: RequestPriority = RequestPriority.BACKGROUND,
    timeoutMillis: Int = 9_000,
): String? = DefaultShopTrafficGuard.fetchText(
    url = url,
    priority = priority,
    timeoutMillis = timeoutMillis,
)

private fun encodeQuery(query: String): String =
    URLEncoder.encode(query.trim(), StandardCharsets.UTF_8)

private fun unwrapNextImageUrl(rawUrl: String): String {
    if (!rawUrl.contains("_next/image", ignoreCase = true) || !rawUrl.contains("url=")) {
        return rawUrl
    }
    val queryPart = rawUrl.substringAfter("?", "")
    val urlParam = queryPart.split("&")
        .firstOrNull { it.startsWith("url=") }
        ?.substringAfter("url=")
        ?: return rawUrl
    return runCatching { URLDecoder.decode(urlParam, StandardCharsets.UTF_8) }
        .getOrDefault(rawUrl)
}

internal fun isBadgeOrDecorationImageUrl(url: String, altText: String = ""): Boolean {
    val altLower = altText.trim().lowercase()
    if (altLower in setOf("official", "warranty", "warrenty", "badge", "new arrival")) {
        return true
    }
    val lower = url.trim().lowercase()
    return lower.contains("_badge") ||
        lower.contains("-badge") ||
        lower.contains("warrenty") ||
        lower.contains("warranty_badge") ||
        lower.contains("warranty-badge") ||
        lower.contains("new-arrival") ||
        lower.contains("/_ipx/w_55") ||
        lower.contains("product-load.gif") ||
        lower.contains("sticker")
}

private fun extractImageUrl(element: Element): String? {
    val images = element.select("img")
    for (img in images) {
        val alt = img.attr("alt")
        val srcPreview = img.attr("src")
        val dataSrcPreview = img.attr("data-src")
        if (isBadgeOrDecorationImageUrl(srcPreview, alt) && dataSrcPreview.isBlank()) {
            continue
        }
        val candidates = listOf(
            img.absUrl("data-src"),
            img.absUrl("data-original"),
            img.absUrl("src"),
        ).map(::unwrapNextImageUrl)
        val valid = candidates.firstOrNull { url ->
            (url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)) &&
                !isBadgeOrDecorationImageUrl(url, alt)
        }
        if (valid != null) return valid
    }
    return null
}

private val PriorityCategoryKeywords = listOf(
    "laptop", "macbook", "mac-mini", "mac_mini", "mac", "phone", "mobile", "smartphone",
    "iphone", "tablet", "ipad", "watch", "headphone", "earbud", "speaker", "audio", "camera",
    "drone", "gaming", "console", "mouse", "keyboard", "router", "network", "gadget", "accessor", "power-bank",
    "charger", "apple", "desktop",
)

private val ExcludedNavFragments = listOf(
    "#", "javascript:", "tel:", "mailto:", "/login", "/register", "/cart", "/checkout",
    "/account", "/wishlist", "/compare", "/product/search", "route=product/search",
    "/product/", "/blog", "/news", "/contact", "/about", "/privacy", "/terms", "/emi",
    "/offers", "/deal", "/pc_builder", "/tool/", "information/", "youtube.com",
    "facebook.com", "instagram.com", "linkedin.com", "twitter.com", "t.me/", "wa.me/",
)

private suspend fun scrapePageSlice(
    baseUrl: String,
    startPage: Int = 1,
    endPage: Int,
    priority: RequestPriority,
    parse: (Document) -> List<ScrapedListing>,
): PageSliceResult {
    val seenUrls = linkedSetOf<String>()
    val allListings = mutableListOf<ScrapedListing>()
    var reachedEnd = false

    for (page in startPage..endPage) {
        val pageUrl = if (page == 1) {
            baseUrl
        } else if (baseUrl.contains("?")) {
            "$baseUrl&page=$page"
        } else {
            "$baseUrl?page=$page"
        }

        val doc = try {
            fetchHtmlDocument(pageUrl, priority = priority)
        } catch (ce: CancellationException) {
            throw ce
        } catch (blocked: ShopBlockedException) {
            throw blocked
        } catch (_: Throwable) {
            null
        }

        if (doc == null) {
            reachedEnd = true
            break
        }

        val pageItems = runCatching { parse(doc) }.getOrDefault(emptyList())
        if (pageItems.isEmpty()) {
            reachedEnd = true
            break
        }

        val newItems = pageItems.filter { item -> seenUrls.add(item.productUrl) }
        if (newItems.isEmpty()) {
            reachedEnd = true
            break
        }
        allListings.addAll(newItems)
    }

    return PageSliceResult(
        listings = allListings,
        reachedEnd = reachedEnd,
    )
}

private suspend fun scrapeAllPages(
    baseUrl: String,
    maxPages: Int,
    priority: RequestPriority = RequestPriority.BACKGROUND,
    parse: (Document) -> List<ScrapedListing>,
): List<ScrapedListing> = scrapePageSlice(
    baseUrl = baseUrl,
    startPage = 1,
    endPage = maxPages,
    priority = priority,
    parse = parse,
).listings

private suspend fun discoverShopCategoryUrls(
    homeUrl: String,
    fallbackUrls: List<String>,
): List<String> {
    val baseHost = runCatching { URI(homeUrl).host?.lowercase().orEmpty() }.getOrDefault("")
    val discovered = try {
        val doc = fetchHtmlDocument(homeUrl, priority = RequestPriority.BACKGROUND, timeoutMillis = 9_000)
        doc?.select("nav a[href], header a[href], .navbar a[href], #menu a[href], .main-nav a[href]")
            ?.mapNotNull { el ->
                val rawHref = el.absUrl("href").trim().substringBefore('#').trimEnd('/')
                if (rawHref.isBlank()) return@mapNotNull null
                val uri = runCatching { URI(rawHref) }.getOrNull() ?: return@mapNotNull null
                val host = uri.host?.lowercase().orEmpty()
                if (host != baseHost && !host.endsWith(".$baseHost") && !baseHost.endsWith(".$host")) {
                    return@mapNotNull null
                }
                val path = uri.path.orEmpty().lowercase()
                if (path.isBlank() || path == "/" || ExcludedNavFragments.any { rawHref.lowercase().contains(it) }) {
                    return@mapNotNull null
                }
                rawHref
            }
            .orEmpty()
    } catch (ce: CancellationException) {
        throw ce
    } catch (_: ShopBlockedException) {
        return emptyList()
    } catch (_: Throwable) {
        emptyList()
    }

    val combined = (fallbackUrls.map { it.trimEnd('/') } + discovered)
        .distinct()

    return combined.sortedByDescending { url ->
        val lower = url.lowercase()
        if (PriorityCategoryKeywords.any { lower.contains(it) }) 1 else 0
    }.take(45)
}

class StarTechScraper : ShopScraper {
    override val shopInfo = ShopInfo(
        id = "startech",
        name = "Star Tech",
        tier = ShopTier.TECH_SPECIALIST,
        locationNote = "Multiplan / Panthapath / Online",
        deliveryFeeBdt = 100,
    )

    override suspend fun search(query: String): List<ScrapedListing> {
        val searchUrl = "https://www.startech.com.bd/product/search?search=${encodeQuery(query)}"
        return scrapeAllPages(searchUrl, maxPages = 5, priority = RequestPriority.INTERACTIVE, ::parseDocument)
    }

    override suspend fun discoverCategoryUrls(): List<String> = discoverShopCategoryUrls(
        homeUrl = "https://www.startech.com.bd",
        fallbackUrls = listOf(
            "https://www.startech.com.bd/laptop-notebook/laptop",
            "https://www.startech.com.bd/mobile-phone",
            "https://www.startech.com.bd/tablet-pc",
            "https://www.startech.com.bd/camera",
            "https://www.startech.com.bd/gaming",
            "https://www.startech.com.bd/accessories/mouse",
            "https://www.startech.com.bd/accessories/keyboard",
            "https://www.startech.com.bd/networking",
        ),
    )

    override suspend fun scrapeCategory(url: String): List<ScrapedListing> =
        scrapeAllPages(url, maxPages = 15, priority = RequestPriority.BACKGROUND, ::parseDocument)

    override suspend fun scrapeCategorySlice(url: String, startPage: Int, endPage: Int): PageSliceResult =
        scrapePageSlice(url, startPage = startPage, endPage = endPage.coerceAtMost(15), priority = RequestPriority.BACKGROUND, ::parseDocument)

    internal fun parseDocument(doc: Document): List<ScrapedListing> {
        val items = doc.select(".p-item").ifEmpty { doc.select(".product-layout") }
        return items.mapNotNull { item ->
            val linkEl = item.selectFirst(".p-item-name a, h4.p-item-name a, h4 a") ?: return@mapNotNull null
            val title = linkEl.text().trim()
            val href = linkEl.absUrl("href").ifBlank { linkEl.attr("href") }
            if (title.isBlank() || href.isBlank()) return@mapNotNull null

            val newPriceText = item.selectFirst(".p-item-price .price-new, .p-item-price span:first-child")
                ?.text()
                .orEmpty()
                .ifBlank { item.selectFirst(".p-item-price")?.text().orEmpty() }
            val oldPriceText = item.selectFirst(".p-item-price .price-old")?.text().orEmpty()
            val fullPriceText = item.selectFirst(".p-item-price")?.text().orEmpty()

            val price = ProductNormalizer.parseBdtPrice(newPriceText)
                ?: ProductNormalizer.parseBdtPrice(fullPriceText)
                ?: return@mapNotNull null
            val regularPrice = ProductNormalizer.parseBdtPrice(oldPriceText)
                ?.takeIf { it > price }

            val stockText = (item.selectFirst(".p-item-stock, .stock-status")?.text().orEmpty() + " " + fullPriceText)
                .lowercase()
            val stockStatus = when {
                stockText.contains("out of stock") || stockText.contains("upcoming") -> StockStatus.OUT_OF_STOCK
                stockText.contains("pre-order") || stockText.contains("pre order") -> StockStatus.PRE_ORDER
                else -> StockStatus.IN_STOCK
            }

            val bullets = item.select(".short-description li")
                .map { it.text().trim() }
                .filter { it.isNotBlank() }
                .take(3)

            ScrapedListing(
                shop = shopInfo,
                title = title,
                priceBdt = price,
                regularPriceBdt = regularPrice,
                warranty = WarrantyType.BRAND_WARRANTY,
                stockStatus = stockStatus,
                productUrl = href,
                imageUrl = extractImageUrl(item),
                keySpecs = bullets,
            )
        }.distinctBy { it.productUrl }
    }
}

class SkylandScraper : ShopScraper {
    override val shopInfo = ShopInfo(
        id = "skyland",
        name = "Skyland",
        tier = ShopTier.TECH_SPECIALIST,
        locationNote = "Multiplan / Panthapath",
        deliveryFeeBdt = 90,
    )

    override suspend fun search(query: String): List<ScrapedListing> {
        val searchUrl = "https://www.skyland.com.bd/index.php?route=product/search&search=${encodeQuery(query)}"
        return scrapeAllPages(searchUrl, maxPages = 5, priority = RequestPriority.INTERACTIVE, ::parseDocument)
    }

    override suspend fun discoverCategoryUrls(): List<String> = discoverShopCategoryUrls(
        homeUrl = "https://www.skyland.com.bd",
        fallbackUrls = listOf(
            "https://www.skyland.com.bd/laptop",
            "https://www.skyland.com.bd/smart-watch",
        ),
    )

    override suspend fun scrapeCategory(url: String): List<ScrapedListing> =
        scrapeAllPages(url, maxPages = 15, priority = RequestPriority.BACKGROUND, ::parseDocument)

    override suspend fun scrapeCategorySlice(url: String, startPage: Int, endPage: Int): PageSliceResult =
        scrapePageSlice(url, startPage = startPage, endPage = endPage.coerceAtMost(15), priority = RequestPriority.BACKGROUND, ::parseDocument)

    internal fun parseDocument(doc: Document): List<ScrapedListing> {
        val items = doc.select(".product-layout").ifEmpty { doc.select(".product-thumb") }
        return items.mapNotNull { item ->
            val linkEl = item.selectFirst(".caption h4 a, h4 a, .name a") ?: return@mapNotNull null
            val title = linkEl.text().trim()
            val href = linkEl.absUrl("href").ifBlank { linkEl.attr("href") }
            if (title.isBlank() || href.isBlank()) return@mapNotNull null

            val newPriceText = item.selectFirst(".price-new, .price-normal")
                ?.text()
                .orEmpty()
                .ifBlank { item.selectFirst(".price")?.text().orEmpty() }
            val oldPriceText = item.selectFirst(".price-old")?.text().orEmpty()

            val price = ProductNormalizer.parseBdtPrice(newPriceText) ?: return@mapNotNull null
            val regularPrice = ProductNormalizer.parseBdtPrice(oldPriceText)?.takeIf { it > price }

            val stockText = (item.selectFirst(".product-stock, .stock-label")?.text().orEmpty() + " " + newPriceText)
                .lowercase()
            val stockStatus = when {
                stockText.contains("out of stock") || stockText.contains("stock out") -> StockStatus.OUT_OF_STOCK
                stockText.contains("pre-order") || stockText.contains("pre order") -> StockStatus.PRE_ORDER
                else -> StockStatus.IN_STOCK
            }

            val bullets = item.select(".product-key-features-list li")
                .map { it.text().trim() }
                .filter { it.isNotBlank() }
                .take(3)

            ScrapedListing(
                shop = shopInfo,
                title = title,
                priceBdt = price,
                regularPriceBdt = regularPrice,
                warranty = WarrantyType.BRAND_WARRANTY,
                stockStatus = stockStatus,
                productUrl = href,
                imageUrl = extractImageUrl(item),
                keySpecs = bullets,
            )
        }.distinctBy { it.productUrl }
    }
}

class PcHouseScraper : ShopScraper {
    override val shopInfo = ShopInfo(
        id = "pc_house",
        name = "PC House",
        tier = ShopTier.TECH_SPECIALIST,
        locationNote = "Multiplan / Elephant Road",
        deliveryFeeBdt = 90,
    )

    override suspend fun search(query: String): List<ScrapedListing> {
        val searchUrl = "https://www.pchouse.com.bd/product/search?search=${encodeQuery(query)}"
        return scrapeAllPages(searchUrl, maxPages = 5, priority = RequestPriority.INTERACTIVE, ::parseDocument)
    }

    override suspend fun discoverCategoryUrls(): List<String> = discoverShopCategoryUrls(
        homeUrl = "https://www.pchouse.com.bd",
        fallbackUrls = listOf(
            "https://www.pchouse.com.bd/laptop",
            "https://www.pchouse.com.bd/smart-watch",
        ),
    )

    override suspend fun scrapeCategory(url: String): List<ScrapedListing> =
        scrapeAllPages(url, maxPages = 15, priority = RequestPriority.BACKGROUND, ::parseDocument)

    override suspend fun scrapeCategorySlice(url: String, startPage: Int, endPage: Int): PageSliceResult =
        scrapePageSlice(url, startPage = startPage, endPage = endPage.coerceAtMost(15), priority = RequestPriority.BACKGROUND, ::parseDocument)

    internal fun parseDocument(doc: Document): List<ScrapedListing> {
        val items = doc.select("article.card").ifEmpty { doc.select(".card") }
        return items.mapNotNull { item ->
            val linkEl = item.selectFirst("h4 a, h3 a, .title a") ?: return@mapNotNull null
            val title = linkEl.text().trim()
            val href = linkEl.absUrl("href").ifBlank { linkEl.attr("href") }
            if (title.isBlank() || href.isBlank()) return@mapNotNull null

            val priceText = item.selectFirst(".price b, .price .new, .price")?.text().orEmpty()
            val price = ProductNormalizer.parseBdtPrice(priceText) ?: return@mapNotNull null
            val oldPriceText = item.selectFirst(".price del, .price .old, .regular-price")?.text().orEmpty()
            val regularPrice = ProductNormalizer.parseBdtPrice(oldPriceText)?.takeIf { it > price }

            val stockText = item.selectFirst(".stock")?.text().orEmpty().lowercase()
            val stockStatus = when {
                stockText.contains("out of stock") || stockText.contains("upcoming") -> StockStatus.OUT_OF_STOCK
                stockText.contains("pre-order") || stockText.contains("pre order") -> StockStatus.PRE_ORDER
                else -> StockStatus.IN_STOCK
            }

            val bullets = item.select("ul.specs li")
                .map { it.text().trim() }
                .filter { it.isNotBlank() }
                .take(3)

            ScrapedListing(
                shop = shopInfo,
                title = title,
                priceBdt = price,
                regularPriceBdt = regularPrice,
                warranty = WarrantyType.BRAND_WARRANTY,
                stockStatus = stockStatus,
                productUrl = href,
                imageUrl = extractImageUrl(item),
                keySpecs = bullets,
            )
        }.distinctBy { it.productUrl }
    }
}

class PotakaItScraper : ShopScraper {
    override val shopInfo = ShopInfo(
        id = "potaka_it",
        name = "Potaka IT",
        tier = ShopTier.BASHUNDHARA_SHOP,
        locationNote = "Bashundhara City / Multiplan",
        deliveryFeeBdt = 80,
    )

    override suspend fun search(query: String): List<ScrapedListing> {
        val searchUrl = "https://www.potakait.com/product/search?search=${encodeQuery(query)}"
        return scrapeAllPages(searchUrl, maxPages = 5, priority = RequestPriority.INTERACTIVE, ::parseDocument)
    }

    override suspend fun discoverCategoryUrls(): List<String> = discoverShopCategoryUrls(
        homeUrl = "https://www.potakait.com",
        fallbackUrls = listOf(
            "https://www.potakait.com/laptop",
            "https://www.potakait.com/smartphone",
        ),
    )

    override suspend fun scrapeCategory(url: String): List<ScrapedListing> =
        scrapeAllPages(url, maxPages = 15, priority = RequestPriority.BACKGROUND, ::parseDocument)

    override suspend fun scrapeCategorySlice(url: String, startPage: Int, endPage: Int): PageSliceResult =
        scrapePageSlice(url, startPage = startPage, endPage = endPage.coerceAtMost(15), priority = RequestPriority.BACKGROUND, ::parseDocument)

    internal fun parseDocument(doc: Document): List<ScrapedListing> {
        val items = doc.select("div:has(> div.product-info)")
        return items.mapNotNull { item ->
            val linkEl = item.selectFirst(".product-info h2.title a, .product-info a") ?: return@mapNotNull null
            val title = linkEl.text().trim()
            val href = linkEl.absUrl("href").ifBlank { linkEl.attr("href") }
            if (title.isBlank() || href.isBlank()) return@mapNotNull null

            val priceText = item.selectFirst(".price-info .price, .price")?.text().orEmpty()
            val price = ProductNormalizer.parseBdtPrice(priceText) ?: return@mapNotNull null
            val oldPriceText = item.selectFirst(".price-info .old-price, .price-old, del")?.text().orEmpty()
            val regularPrice = ProductNormalizer.parseBdtPrice(oldPriceText)?.takeIf { it > price }

            val stockText = item.select(".add-to-cart, .stock-status").text().lowercase() +
                " " + item.select(".add-to-cart").attr("class").lowercase()
            val stockStatus = when {
                stockText.contains("out of stock") -> StockStatus.OUT_OF_STOCK
                stockText.contains("pre-order") || stockText.contains("pre order") -> StockStatus.PRE_ORDER
                else -> StockStatus.IN_STOCK
            }

            val bullets = item.select(".product-info__short-description li")
                .map { it.text().trim() }
                .filter { it.isNotBlank() }
                .take(3)

            ScrapedListing(
                shop = shopInfo,
                title = title,
                priceBdt = price,
                regularPriceBdt = regularPrice,
                warranty = WarrantyType.SHOP_WARRANTY,
                stockStatus = stockStatus,
                productUrl = href,
                imageUrl = extractImageUrl(item),
                keySpecs = bullets,
            )
        }.distinctBy { it.productUrl }
    }
}

class CreatusScraper : ShopScraper {
    override val shopInfo = ShopInfo(
        id = "creatus",
        name = "Creatus Computer",
        tier = ShopTier.TECH_SPECIALIST,
        locationNote = "Multiplan / Elephant Road",
        deliveryFeeBdt = 100,
    )

    override suspend fun search(query: String): List<ScrapedListing> {
        val searchUrl = "https://creatuscomputer.com/index.php?route=product/search&search=${encodeQuery(query)}"
        return scrapeAllPages(searchUrl, maxPages = 5, priority = RequestPriority.INTERACTIVE, ::parseDocument)
    }

    override suspend fun discoverCategoryUrls(): List<String> = discoverShopCategoryUrls(
        homeUrl = "https://creatuscomputer.com",
        fallbackUrls = listOf(
            "https://creatuscomputer.com/laptop",
            "https://creatuscomputer.com/smartphone",
        ),
    )

    override suspend fun scrapeCategory(url: String): List<ScrapedListing> =
        scrapeAllPages(url, maxPages = 15, priority = RequestPriority.BACKGROUND, ::parseDocument)

    override suspend fun scrapeCategorySlice(url: String, startPage: Int, endPage: Int): PageSliceResult =
        scrapePageSlice(url, startPage = startPage, endPage = endPage.coerceAtMost(15), priority = RequestPriority.BACKGROUND, ::parseDocument)

    internal fun parseDocument(doc: Document): List<ScrapedListing> {
        val items = doc.select(".product-layout").ifEmpty { doc.select(".product-thumb") }
        return items.mapNotNull { item ->
            val linkEl = item.selectFirst(".name a, .caption h4 a, h4 a") ?: return@mapNotNull null
            val title = linkEl.text().trim()
            val href = linkEl.absUrl("href").ifBlank { linkEl.attr("href") }
            if (title.isBlank() || href.isBlank()) return@mapNotNull null

            val newPriceText = item.selectFirst(".price-new, .price-normal")
                ?.text()
                .orEmpty()
                .ifBlank { item.selectFirst(".price")?.text().orEmpty() }
            val oldPriceText = item.selectFirst(".price-old")?.text().orEmpty()

            val price = ProductNormalizer.parseBdtPrice(newPriceText) ?: return@mapNotNull null
            val regularPrice = ProductNormalizer.parseBdtPrice(oldPriceText)?.takeIf { it > price }

            val stockText = item.selectFirst(".stock-label, .product-label")?.text().orEmpty().lowercase()
            val stockStatus = when {
                stockText.contains("out of stock") -> StockStatus.OUT_OF_STOCK
                stockText.contains("pre-order") -> StockStatus.PRE_ORDER
                else -> StockStatus.IN_STOCK
            }

            ScrapedListing(
                shop = shopInfo,
                title = title,
                priceBdt = price,
                regularPriceBdt = regularPrice,
                warranty = WarrantyType.BRAND_WARRANTY,
                stockStatus = stockStatus,
                productUrl = href,
                imageUrl = extractImageUrl(item),
            )
        }.distinctBy { it.productUrl }
    }
}

class AppleGadgetsScraper : ShopScraper {
    override val shopInfo = ShopInfo(
        id = "apple_gadgets",
        name = "Apple Gadgets",
        tier = ShopTier.BASHUNDHARA_SHOP,
        locationNote = "Bashundhara City, Level 6",
        deliveryFeeBdt = 80,
    )

    override suspend fun search(query: String): List<ScrapedListing> {
        val words = query.trim().split(Regex("""\s+""")).filter { it.isNotBlank() }
        if (words.isEmpty() || words.size > 2) return emptyList()
        val slug = words.joinToString("-") { it.lowercase() }
        val candidateUrl = "https://www.applegadgetsbd.com/category/$slug"
        val doc = fetchHtmlDocument(candidateUrl, priority = RequestPriority.INTERACTIVE) ?: return emptyList()
        return parseDocument(doc)
    }

    override suspend fun discoverCategoryUrls(): List<String> = discoverShopCategoryUrls(
        homeUrl = "https://www.applegadgetsbd.com",
        fallbackUrls = listOf(
            "https://www.applegadgetsbd.com/category/iphone",
            "https://www.applegadgetsbd.com/category/mobile-phone",
            "https://www.applegadgetsbd.com/category/laptop",
            "https://www.applegadgetsbd.com/category/smartwatch",
            "https://www.applegadgetsbd.com/category/tablet",
            "https://www.applegadgetsbd.com/category/airpods",
        ),
    )

    override suspend fun scrapeCategory(url: String): List<ScrapedListing> =
        scrapeAllPages(url, maxPages = 12, priority = RequestPriority.BACKGROUND, ::parseDocument)

    override suspend fun scrapeCategorySlice(url: String, startPage: Int, endPage: Int): PageSliceResult =
        scrapePageSlice(url, startPage = startPage, endPage = endPage.coerceAtMost(12), priority = RequestPriority.BACKGROUND, ::parseDocument)

    internal fun parseDocument(doc: Document): List<ScrapedListing> {
        val articles = doc.select("article:has(a[href*=\"/product/\"])")
        return articles.mapNotNull { item ->
            val linkEl = item.selectFirst("a[href*=\"/product/\"]") ?: return@mapNotNull null
            val href = linkEl.absUrl("href").ifBlank { linkEl.attr("href") }
            val title = linkEl.selectFirst("p")?.text()?.trim()
                ?.ifBlank { item.selectFirst("img")?.attr("alt")?.trim().orEmpty() }
                ?.ifBlank { linkEl.text().trim() }
                .orEmpty()
            if (title.isBlank() || href.isBlank()) return@mapNotNull null

            val regularEl = item.selectFirst("span.line-through")
            val regularPrice = regularEl?.text()?.let(ProductNormalizer::parseBdtPrice)
            val priceCandidates = item.select("div span")
                .filter { span -> !span.hasClass("line-through") && span.text().contains("৳") }
            val price = priceCandidates
                .mapNotNull { ProductNormalizer.parseBdtPrice(it.text()) }
                .firstOrNull()
                ?: return@mapNotNull null

            val textLower = item.text().lowercase()
            val stockStatus = when {
                textLower.contains("out of stock") -> StockStatus.OUT_OF_STOCK
                textLower.contains("pre-order") || textLower.contains("pre order") -> StockStatus.PRE_ORDER
                else -> StockStatus.IN_STOCK
            }

            ScrapedListing(
                shop = shopInfo,
                title = title,
                priceBdt = price,
                regularPriceBdt = regularPrice?.takeIf { it > price },
                warranty = if (textLower.contains("official")) WarrantyType.OFFICIAL else WarrantyType.SHOP_WARRANTY,
                stockStatus = stockStatus,
                productUrl = href,
                imageUrl = extractImageUrl(item),
            )
        }.distinctBy { it.productUrl }
    }
}

class SumashTechScraper : ShopScraper {
    override val shopInfo = ShopInfo(
        id = "sumash_tech",
        name = "Sumash Tech",
        tier = ShopTier.BASHUNDHARA_SHOP,
        locationNote = "Bashundhara City, Level 5",
        deliveryFeeBdt = 70,
    )

    override suspend fun search(query: String): List<ScrapedListing> {
        val words = query.trim().split(Regex("""\s+""")).filter { it.isNotBlank() }
        if (words.isEmpty() || words.size > 2) return emptyList()
        val slug = words.joinToString("-") { it.lowercase() }
        val url = "https://www.sumashtech.com/category/$slug"
        val doc = fetchHtmlDocument(url, priority = RequestPriority.INTERACTIVE) ?: return emptyList()
        return parseDocument(doc)
    }

    override suspend fun discoverCategoryUrls(): List<String> = discoverShopCategoryUrls(
        homeUrl = "https://www.sumashtech.com",
        fallbackUrls = listOf(
            "https://www.sumashtech.com/category/smartphone-iphone",
            "https://www.sumashtech.com/category/laptop",
            "https://www.sumashtech.com/category/smartwatch",
            "https://www.sumashtech.com/category/headphone",
            "https://www.sumashtech.com/category/tablet",
        ),
    )

    override suspend fun scrapeCategory(url: String): List<ScrapedListing> =
        scrapeAllPages(url, maxPages = 12, priority = RequestPriority.BACKGROUND, ::parseDocument)

    override suspend fun scrapeCategorySlice(url: String, startPage: Int, endPage: Int): PageSliceResult =
        scrapePageSlice(url, startPage = startPage, endPage = endPage.coerceAtMost(12), priority = RequestPriority.BACKGROUND, ::parseDocument)

    internal fun parseDocument(doc: Document): List<ScrapedListing> {
        val cards = doc.select("div:has(> a[href*=\"/product/\"]:has(h3))")
        return cards.mapNotNull { item ->
            val linkEl = item.selectFirst("a[href*=\"/product/\"]") ?: return@mapNotNull null
            val href = linkEl.absUrl("href").ifBlank { linkEl.attr("href") }
            val title = linkEl.selectFirst("h3")?.text()?.trim().orEmpty()
            if (title.isBlank() || href.isBlank()) return@mapNotNull null

            val priceText = item.selectFirst("strong")?.text().orEmpty()
            val price = ProductNormalizer.parseBdtPrice(priceText) ?: return@mapNotNull null
            val oldPriceText = item.selectFirst("del, span.line-through")?.text().orEmpty()
            val regularPrice = ProductNormalizer.parseBdtPrice(oldPriceText)?.takeIf { it > price }

            val itemHtmlLower = item.html().lowercase()
            val isOfficial = itemHtmlLower.contains("official_badge") || title.contains("official", ignoreCase = true)
            val stockStatus = when {
                itemHtmlLower.contains("out of stock") -> StockStatus.OUT_OF_STOCK
                itemHtmlLower.contains("pre-order") || itemHtmlLower.contains("pre order") -> StockStatus.PRE_ORDER
                else -> StockStatus.IN_STOCK
            }

            ScrapedListing(
                shop = shopInfo,
                title = title,
                priceBdt = price,
                regularPriceBdt = regularPrice,
                warranty = if (isOfficial) WarrantyType.OFFICIAL else WarrantyType.SHOP_WARRANTY,
                stockStatus = stockStatus,
                productUrl = href,
                imageUrl = extractImageUrl(item),
            )
        }.distinctBy { it.productUrl }
    }
}

class GadgetAndGearScraper : ShopScraper {
    override val shopInfo = ShopInfo(
        id = "gadget_and_gear",
        name = "Gadget & Gear",
        tier = ShopTier.BASHUNDHARA_SHOP,
        locationNote = "Bashundhara City / Official",
        deliveryFeeBdt = 0,
    )

    override suspend fun search(query: String): List<ScrapedListing> {
        val searchUrl = "https://gadgetandgear.com/search?keyword=${encodeQuery(query)}"
        return scrapeAllPages(searchUrl, maxPages = 4, priority = RequestPriority.INTERACTIVE, ::parseDocument)
    }

    override suspend fun discoverCategoryUrls(): List<String> = discoverShopCategoryUrls(
        homeUrl = "https://gadgetandgear.com",
        fallbackUrls = listOf(
            "https://gadgetandgear.com/category/iphone",
            "https://gadgetandgear.com/category/smartphones",
            "https://gadgetandgear.com/category/macbook",
            "https://gadgetandgear.com/category/smart-watch",
            "https://gadgetandgear.com/category/headphone",
            "https://gadgetandgear.com/category/speaker",
        ),
    )

    override suspend fun scrapeCategory(url: String): List<ScrapedListing> =
        scrapeAllPages(url, maxPages = 12, priority = RequestPriority.BACKGROUND, ::parseDocument)

    override suspend fun scrapeCategorySlice(url: String, startPage: Int, endPage: Int): PageSliceResult =
        scrapePageSlice(url, startPage = startPage, endPage = endPage.coerceAtMost(12), priority = RequestPriority.BACKGROUND, ::parseDocument)

    internal fun parseDocument(doc: Document): List<ScrapedListing> {
        val cards = doc.select("a[href*=\"/product/\"]:has(h4)")
        return cards.mapNotNull { linkEl ->
            val href = linkEl.absUrl("href").ifBlank { linkEl.attr("href") }
            val titleEl = linkEl.selectFirst("h4") ?: return@mapNotNull null
            val title = titleEl.attr("title").trim().ifBlank { titleEl.text().trim() }
            if (title.isBlank() || href.isBlank()) return@mapNotNull null

            val priceText = linkEl.selectFirst("[class*=\"__price\"], [class*=\"price\"]")?.text().orEmpty()
            val oldPriceText = linkEl.selectFirst("[class*=\"prePrice\"]")?.text().orEmpty()
            val price = ProductNormalizer.parseBdtPrice(priceText) ?: return@mapNotNull null
            val regularPrice = ProductNormalizer.parseBdtPrice(oldPriceText)?.takeIf { it > price }

            val textLower = linkEl.text().lowercase()
            val stockStatus = when {
                textLower.contains("out of stock") -> StockStatus.OUT_OF_STOCK
                textLower.contains("pre-order") || textLower.contains("pre order") -> StockStatus.PRE_ORDER
                else -> StockStatus.IN_STOCK
            }

            ScrapedListing(
                shop = shopInfo,
                title = title,
                priceBdt = price,
                regularPriceBdt = regularPrice,
                warranty = WarrantyType.OFFICIAL,
                stockStatus = stockStatus,
                productUrl = href,
                imageUrl = extractImageUrl(linkEl),
            )
        }.distinctBy { it.productUrl }
    }
}

class DazzleScraper : ShopScraper {
    override val shopInfo = ShopInfo(
        id = "dazzle",
        name = "Dazzle",
        tier = ShopTier.BASHUNDHARA_SHOP,
        locationNote = "Bashundhara City, Level 5",
        deliveryFeeBdt = 80,
    )

    override suspend fun search(query: String): List<ScrapedListing> {
        val words = query.trim().split(Regex("""\s+""")).filter { it.isNotBlank() }
        if (words.isEmpty() || words.size > 2) return emptyList()
        val slug = words.joinToString("-") { it.lowercase() }
        val url = "https://dazzle.com.bd/categories/$slug"
        val doc = fetchHtmlDocument(url, priority = RequestPriority.INTERACTIVE) ?: return emptyList()
        return parseDocument(doc)
    }

    override suspend fun discoverCategoryUrls(): List<String> = discoverShopCategoryUrls(
        homeUrl = "https://dazzle.com.bd",
        fallbackUrls = listOf(
            "https://dazzle.com.bd/categories/phones",
            "https://dazzle.com.bd/categories/laptop",
            "https://dazzle.com.bd/categories/tablet",
            "https://dazzle.com.bd/categories/smart-watch",
            "https://dazzle.com.bd/categories/gadget",
            "https://dazzle.com.bd/categories/accessories",
        ),
    )

    override suspend fun scrapeCategory(url: String): List<ScrapedListing> =
        scrapeAllPages(url, maxPages = 12, priority = RequestPriority.BACKGROUND, ::parseDocument)

    override suspend fun scrapeCategorySlice(url: String, startPage: Int, endPage: Int): PageSliceResult =
        scrapePageSlice(url, startPage = startPage, endPage = endPage.coerceAtMost(12), priority = RequestPriority.BACKGROUND, ::parseDocument)

    internal fun parseDocument(doc: Document): List<ScrapedListing> {
        val cards = doc.select("div.group:has(a[href*=\"/product/\"]):has(h3)")
            .ifEmpty { doc.select("div:has(> div a[href*=\"/product/\"]:has(h3))") }
        return cards.mapNotNull { card ->
            val titleLink = card.selectFirst("a[href*=\"/product/\"]:has(h3)")
                ?: card.selectFirst("a[href*=\"/product/\"]")
                ?: return@mapNotNull null
            val href = titleLink.absUrl("href").ifBlank { titleLink.attr("href") }
            val h3 = card.selectFirst("h3") ?: return@mapNotNull null
            val title = h3.attr("title").trim()
                .ifBlank { h3.selectFirst("span")?.text()?.trim().orEmpty() }
                .ifBlank { h3.text().trim() }
            if (title.isBlank() || href.isBlank()) return@mapNotNull null

            val priceSpans = card.select("a[href*=\"/product/\"]:not(:has(h3)):not(:has(img)) span")
                .filter { span ->
                    span.parents().none { it.tagName() == "h3" || it.attr("role") == "tooltip" } &&
                        !span.text().contains("%")
                }
            val price = priceSpans
                .firstOrNull { span -> !span.hasClass("line-through") && ProductNormalizer.parseBdtPrice(span.text()) != null }
                ?.let { ProductNormalizer.parseBdtPrice(it.text()) }
                ?: return@mapNotNull null
            val regularPrice = priceSpans
                .firstOrNull { span -> span.hasClass("line-through") }
                ?.let { ProductNormalizer.parseBdtPrice(it.text()) }
                ?.takeIf { it > price }

            val textLower = card.text().lowercase()
            val stockStatus = when {
                textLower.contains("out of stock") -> StockStatus.OUT_OF_STOCK
                textLower.contains("pre-order") || textLower.contains("pre order") -> StockStatus.PRE_ORDER
                else -> StockStatus.IN_STOCK
            }

            ScrapedListing(
                shop = shopInfo,
                title = title,
                priceBdt = price,
                regularPriceBdt = regularPrice,
                warranty = if (title.contains("official", ignoreCase = true)) WarrantyType.OFFICIAL else WarrantyType.SHOP_WARRANTY,
                stockStatus = stockStatus,
                productUrl = href,
                imageUrl = extractImageUrl(card),
            )
        }.distinctBy { it.productUrl }
    }
}

class KryInternationalScraper : ShopScraper {
    override val shopInfo = ShopInfo(
        id = "kry_international",
        name = "Kry International",
        tier = ShopTier.BASHUNDHARA_SHOP,
        locationNote = "Bashundhara City, Level 6",
        deliveryFeeBdt = 80,
    )

    private val jsonParser = Json { ignoreUnknownKeys = true }

    override suspend fun search(query: String): List<ScrapedListing> {
        val clean = query.trim()
        if (clean.isEmpty()) return emptyList()
        val url = "https://api.kryinternational.com/api/v1/product/get-product-search?page=1&size=24&search=${encodeQuery(clean)}"
        val raw = fetchRawText(url, priority = RequestPriority.INTERACTIVE) ?: return emptyList()
        return parseJsonResponse(raw)
    }

    override suspend fun discoverCategoryUrls(): List<String> = listOf(
        "https://api.kryinternational.com/api/v1/product/get-popular-products?size=30",
        "https://api.kryinternational.com/api/v1/product/get-product-search?size=24&search=iphone",
        "https://api.kryinternational.com/api/v1/product/get-product-search?size=24&search=samsung",
        "https://api.kryinternational.com/api/v1/product/get-product-search?size=24&search=macbook",
        "https://api.kryinternational.com/api/v1/product/get-product-search?size=24&search=watch",
        "https://api.kryinternational.com/api/v1/product/get-product-search?size=24&search=mouse",
        "https://api.kryinternational.com/api/v1/product/get-product-search?size=24&search=keyboard",
    )

    override suspend fun scrapeCategory(url: String): List<ScrapedListing> =
        scrapeCategorySlice(url, startPage = 1, endPage = 8).listings

    override suspend fun scrapeCategorySlice(url: String, startPage: Int, endPage: Int): PageSliceResult {
        val seenUrls = linkedSetOf<String>()
        val collected = mutableListOf<ScrapedListing>()
        var reachedEnd = false
        val cappedEnd = endPage.coerceAtMost(8)

        for (page in startPage..cappedEnd) {
            val pageUrl = if (url.contains("?")) "$url&page=$page" else "$url?page=$page"
            val raw = try {
                fetchRawText(pageUrl, priority = RequestPriority.BACKGROUND)
            } catch (ce: CancellationException) {
                throw ce
            } catch (blocked: ShopBlockedException) {
                throw blocked
            } catch (_: Throwable) {
                null
            }
            if (raw.isNullOrBlank()) {
                reachedEnd = true
                break
            }
            val parsed = parseJsonResponse(raw)
            if (parsed.isEmpty()) {
                reachedEnd = true
                break
            }
            val fresh = parsed.filter { seenUrls.add(it.productUrl) }
            if (fresh.isEmpty()) {
                reachedEnd = true
                break
            }
            collected.addAll(fresh)
        }
        return PageSliceResult(listings = collected, reachedEnd = reachedEnd)
    }

    internal fun parseJsonResponse(rawJson: String): List<ScrapedListing> {
        val root = runCatching { jsonParser.parseToJsonElement(rawJson).jsonObject }.getOrNull() ?: return emptyList()
        val dataArray = root["data"] as? JsonArray ?: return emptyList()
        return dataArray.mapNotNull { entry ->
            val obj = entry as? JsonObject ?: return@mapNotNull null
            val title = obj["productName"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val slug = obj["productLink"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (title.isBlank() || slug.isBlank()) return@mapNotNull null

            val imageUrl = (obj["ProductImage"] as? JsonArray)
                ?.firstNotNullOfOrNull { (it as? JsonObject)?.get("imageUrl")?.jsonPrimitive?.contentOrNull?.trim() }
                ?.takeIf { it.startsWith("http", ignoreCase = true) }

            val variations = (obj["VariationProduct"] as? JsonArray).orEmpty()
            var bestPrice: Int? = null
            var bestRegular: Int? = null
            var bestStock = StockStatus.IN_STOCK
            var ramRomSpec: String? = null

            for (vElement in variations) {
                val vObj = vElement as? JsonObject ?: continue
                val basePrice = vObj["price"]?.jsonPrimitive?.intOrNull ?: continue
                val discountAmt = vObj["discountPrice"]?.jsonPrimitive?.intOrNull ?: 0
                val finalPrice = if (discountAmt > 0 && discountAmt < basePrice) {
                    basePrice - discountAmt
                } else {
                    basePrice
                }
                if (finalPrice < 100) continue

                val isPreOrder = vObj["isPreOrder"]?.jsonPrimitive?.booleanOrNull == true
                val colorItems = vObj["ProductColor"] as? JsonArray
                val stockStatus = when {
                    isPreOrder -> StockStatus.PRE_ORDER
                    colorItems != null && colorItems.isNotEmpty() -> {
                        val anyInStock = colorItems.any { cEl ->
                            val cObj = cEl as? JsonObject ?: return@any false
                            cObj["inStock"]?.jsonPrimitive?.booleanOrNull == true ||
                                (cObj["stock"]?.jsonPrimitive?.intOrNull ?: 0) > 0
                        }
                        if (anyInStock) StockStatus.IN_STOCK else StockStatus.OUT_OF_STOCK
                    }
                    else -> StockStatus.IN_STOCK
                }

                if (bestPrice == null || finalPrice < bestPrice) {
                    bestPrice = finalPrice
                    bestRegular = if (discountAmt > 0 && discountAmt < basePrice) basePrice else null
                    bestStock = stockStatus
                    val ram = vObj["ram"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    val rom = vObj["rom"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    if (ram.isNotBlank() && rom.isNotBlank()) {
                        ramRomSpec = "${ram}GB/${rom}GB"
                    }
                }
            }

            val finalBestPrice = bestPrice ?: return@mapNotNull null
            ScrapedListing(
                shop = shopInfo,
                title = title,
                priceBdt = finalBestPrice,
                regularPriceBdt = bestRegular,
                warranty = if (title.contains("official", ignoreCase = true)) WarrantyType.OFFICIAL else WarrantyType.SHOP_WARRANTY,
                stockStatus = bestStock,
                productUrl = "https://kryinternational.com/products/$slug",
                imageUrl = imageUrl,
                keySpecs = listOfNotNull(ramRomSpec),
            )
        }.distinctBy { it.productUrl }
    }
}

class RioInternationalScraper : ShopScraper {
    override val shopInfo = ShopInfo(
        id = "rio_international",
        name = "Rio International",
        tier = ShopTier.BASHUNDHARA_SHOP,
        locationNote = "Bashundhara City, Level 4",
        deliveryFeeBdt = 80,
    )

    override suspend fun search(query: String): List<ScrapedListing> {
        val searchUrl = "https://riointernational.com.bd/search/product?keyword=${encodeQuery(query)}"
        return scrapeAllPages(searchUrl, maxPages = 4, priority = RequestPriority.INTERACTIVE, ::parseDocument)
    }

    override suspend fun discoverCategoryUrls(): List<String> = discoverShopCategoryUrls(
        homeUrl = "https://riointernational.com.bd",
        fallbackUrls = listOf(
            "https://riointernational.com.bd/category/mobile",
            "https://riointernational.com.bd/category/iphone",
            "https://riointernational.com.bd/category/samsung-mobile",
            "https://riointernational.com.bd/category/laptop",
            "https://riointernational.com.bd/category/macbook",
            "https://riointernational.com.bd/category/smart-watch",
            "https://riointernational.com.bd/category/tablet",
            "https://riointernational.com.bd/category/accessories",
        ),
    )

    override suspend fun scrapeCategory(url: String): List<ScrapedListing> =
        scrapeAllPages(url, maxPages = 10, priority = RequestPriority.BACKGROUND, ::parseDocument)

    override suspend fun scrapeCategorySlice(url: String, startPage: Int, endPage: Int): PageSliceResult =
        scrapePageSlice(url, startPage = startPage, endPage = endPage.coerceAtMost(10), priority = RequestPriority.BACKGROUND, ::parseDocument)

    internal fun parseDocument(doc: Document): List<ScrapedListing> {
        val cards = doc.select("div.product-item:has(figure.product-media), div.product:has(figure.product-media)")
        return cards.mapNotNull { card ->
            val linkEl = card.selectFirst("p.product-name a, .product-name a, a[href*=\"/product/\"]")
                ?: return@mapNotNull null
            val href = linkEl.absUrl("href").ifBlank { linkEl.attr("href") }
            val title = linkEl.text().trim()
                .ifBlank { card.selectFirst("img")?.attr("alt")?.trim().orEmpty() }
            if (title.isBlank() || href.isBlank()) return@mapNotNull null

            val price = ProductNormalizer.parseBdtPrice(
                card.selectFirst("div.product-price ins.new-price, ins.new-price")?.text().orEmpty(),
            )
                ?: card.selectFirst("input#product_discount_price")?.attr("value")?.trim()?.toIntOrNull()?.takeIf { it >= 100 }
                ?: ProductNormalizer.parseBdtPrice(card.selectFirst("div.product-price")?.text().orEmpty())
                ?: return@mapNotNull null

            val regularPrice = (
                ProductNormalizer.parseBdtPrice(
                    card.selectFirst("div.product-price del.old-price, del.old-price")?.text().orEmpty(),
                )
                    ?: card.selectFirst("input#product_price")?.attr("value")?.trim()?.toIntOrNull()
                )?.takeIf { it > price }

            val textLower = card.text().lowercase()
            val stockStatus = when {
                textLower.contains("out of stock") -> StockStatus.OUT_OF_STOCK
                textLower.contains("pre-order") || textLower.contains("pre order") -> StockStatus.PRE_ORDER
                else -> StockStatus.IN_STOCK
            }

            ScrapedListing(
                shop = shopInfo,
                title = title,
                priceBdt = price,
                regularPriceBdt = regularPrice,
                warranty = if (title.contains("official", ignoreCase = true)) WarrantyType.OFFICIAL else WarrantyType.SHOP_WARRANTY,
                stockStatus = stockStatus,
                productUrl = href,
                imageUrl = extractImageUrl(card),
            )
        }.distinctBy { it.productUrl }
    }
}

class MotionViewScraper : ShopScraper {
    override val shopInfo = ShopInfo(
        id = "motion_view",
        name = "Motion View",
        tier = ShopTier.TECH_SPECIALIST,
        locationNote = "Authorized Distributor / Dhaka",
        deliveryFeeBdt = 70,
    )

    override suspend fun search(query: String): List<ScrapedListing> {
        val words = query.trim().split(Regex("""\s+""")).filter { it.isNotBlank() }
        if (words.isEmpty() || words.size > 2) return emptyList()
        val slug = words.joinToString("-") { it.lowercase() }
        val url = "https://motionview.com.bd/categories/$slug"
        val doc = fetchHtmlDocument(url, priority = RequestPriority.INTERACTIVE) ?: return emptyList()
        return parseDocument(doc)
    }

    override suspend fun discoverCategoryUrls(): List<String> = discoverShopCategoryUrls(
        homeUrl = "https://motionview.com.bd",
        fallbackUrls = listOf(
            "https://motionview.com.bd/categories/smart-watches",
            "https://motionview.com.bd/categories/headphones",
            "https://motionview.com.bd/categories/speaker",
            "https://motionview.com.bd/categories/computer-accessories",
            "https://motionview.com.bd/categories/powerbanks",
            "https://motionview.com.bd/categories/charger-cables",
            "https://motionview.com.bd/categories/network-components",
            "https://motionview.com.bd/categories/camera-accessories",
        ),
    )

    override suspend fun scrapeCategory(url: String): List<ScrapedListing> =
        scrapeAllPages(url, maxPages = 10, priority = RequestPriority.BACKGROUND, ::parseDocument)

    override suspend fun scrapeCategorySlice(url: String, startPage: Int, endPage: Int): PageSliceResult =
        scrapePageSlice(url, startPage = startPage, endPage = endPage.coerceAtMost(10), priority = RequestPriority.BACKGROUND, ::parseDocument)

    internal fun parseDocument(doc: Document): List<ScrapedListing> {
        val cards = doc.select("div.group:has(a[href*=\"/product/\"]):has(p)")
        return cards.mapNotNull { card ->
            val linkEl = card.selectFirst("a[href*=\"/product/\"]:has(p)")
                ?: card.selectFirst("a[href*=\"/product/\"]")
                ?: return@mapNotNull null
            val href = linkEl.absUrl("href").ifBlank { linkEl.attr("href") }
            val pEl = linkEl.selectFirst("p")
            val title = pEl?.attr("title")?.trim()
                ?.ifBlank { pEl.text().trim() }
                ?.ifBlank { card.selectFirst("img")?.attr("alt")?.trim().orEmpty() }
                .orEmpty()
            if (title.isBlank() || href.isBlank()) return@mapNotNull null

            val priceSpans = card.select("span").filter { span ->
                val txt = span.text()
                txt.contains("৳") && !txt.contains("%")
            }
            val price = priceSpans
                .firstOrNull { !it.hasClass("line-through") && ProductNormalizer.parseBdtPrice(it.text()) != null }
                ?.let { ProductNormalizer.parseBdtPrice(it.text()) }
                ?: return@mapNotNull null
            val regularPrice = priceSpans
                .firstOrNull { it.hasClass("line-through") }
                ?.let { ProductNormalizer.parseBdtPrice(it.text()) }
                ?.takeIf { it > price }

            val textLower = card.text().lowercase()
            val stockStatus = when {
                textLower.contains("out of stock") || textLower.contains("stock out") -> StockStatus.OUT_OF_STOCK
                textLower.contains("pre-order") || textLower.contains("pre order") -> StockStatus.PRE_ORDER
                else -> StockStatus.IN_STOCK
            }

            ScrapedListing(
                shop = shopInfo,
                title = title,
                priceBdt = price,
                regularPriceBdt = regularPrice,
                warranty = WarrantyType.OFFICIAL,
                stockStatus = stockStatus,
                productUrl = href,
                imageUrl = extractImageUrl(card),
            )
        }.distinctBy { it.productUrl }
    }
}

class GadgetMonkeyBdScraper : ShopScraper {
    override val shopInfo = ShopInfo(
        id = "gadget_monkey",
        name = "Gadget Monkey BD",
        tier = ShopTier.TECH_SPECIALIST,
        locationNote = "Mirpur / Dhaka / Online",
        deliveryFeeBdt = 70,
    )

    override suspend fun search(query: String): List<ScrapedListing> {
        val searchUrl = "https://gadgetmonkeybd.com/search?q=${encodeQuery(query)}"
        return scrapeAllPages(searchUrl, maxPages = 3, priority = RequestPriority.INTERACTIVE, ::parseDocument)
    }

    override suspend fun discoverCategoryUrls(): List<String> = discoverShopCategoryUrls(
        homeUrl = "https://gadgetmonkeybd.com",
        fallbackUrls = listOf(
            "https://gadgetmonkeybd.com/collections/smartwatch",
            "https://gadgetmonkeybd.com/collections/audio-equipment",
            "https://gadgetmonkeybd.com/collections/wireless-headset",
            "https://gadgetmonkeybd.com/collections/tws",
            "https://gadgetmonkeybd.com/collections/speakers",
            "https://gadgetmonkeybd.com/collections/power-accessories",
        ),
    )

    override suspend fun scrapeCategory(url: String): List<ScrapedListing> =
        scrapeAllPages(url, maxPages = 10, priority = RequestPriority.BACKGROUND, ::parseDocument)

    override suspend fun scrapeCategorySlice(url: String, startPage: Int, endPage: Int): PageSliceResult =
        scrapePageSlice(url, startPage = startPage, endPage = endPage.coerceAtMost(10), priority = RequestPriority.BACKGROUND, ::parseDocument)

    internal fun parseDocument(doc: Document): List<ScrapedListing> {
        val cards = doc.select("div.sf-product-card:not(.sf-skeleton-card):has(a[href*=\"/p/\"])")
        return cards.mapNotNull { card ->
            val linkEl = card.selectFirst("a[href*=\"/p/\"]:has(h3)")
                ?: card.selectFirst("a[href*=\"/p/\"]")
                ?: return@mapNotNull null
            val href = linkEl.absUrl("href").ifBlank { linkEl.attr("href") }
            val title = card.selectFirst("h3.sf-product-card-title, h3")?.text()?.trim().orEmpty()
            if (title.isBlank() || href.isBlank()) return@mapNotNull null

            val priceContainer = card.selectFirst("div.sf-product-card-price") ?: return@mapNotNull null
            val priceSpans = priceContainer.select("span").filter { it.text().contains("৳") }
            val price = priceSpans
                .firstOrNull { !it.hasClass("line-through") && ProductNormalizer.parseBdtPrice(it.text()) != null }
                ?.let { ProductNormalizer.parseBdtPrice(it.text()) }
                ?: ProductNormalizer.parseBdtPrice(priceContainer.text())
                ?: return@mapNotNull null
            val regularPrice = priceSpans
                .firstOrNull { it.hasClass("line-through") }
                ?.let { ProductNormalizer.parseBdtPrice(it.text()) }
                ?.takeIf { it > price }

            val textLower = card.text().lowercase()
            val stockStatus = when {
                textLower.contains("out of stock") || textLower.contains("sold out") -> StockStatus.OUT_OF_STOCK
                textLower.contains("pre-order") || textLower.contains("pre order") -> StockStatus.PRE_ORDER
                else -> StockStatus.IN_STOCK
            }

            ScrapedListing(
                shop = shopInfo,
                title = title,
                priceBdt = price,
                regularPriceBdt = regularPrice,
                warranty = if (title.contains("official", ignoreCase = true)) WarrantyType.OFFICIAL else WarrantyType.SHOP_WARRANTY,
                stockStatus = stockStatus,
                productUrl = href,
                imageUrl = extractImageUrl(card),
            )
        }.distinctBy { it.productUrl }
    }
}

fun defaultShopScrapers(): List<ShopScraper> = listOf(
    StarTechScraper(),
    SkylandScraper(),
    PcHouseScraper(),
    PotakaItScraper(),
    CreatusScraper(),
    AppleGadgetsScraper(),
    SumashTechScraper(),
    GadgetAndGearScraper(),
    DazzleScraper(),
    KryInternationalScraper(),
    RioInternationalScraper(),
    MotionViewScraper(),
    GadgetMonkeyBdScraper(),
)

suspend fun fetchProductSpecifications(productUrl: String): List<ProductSpecGroup> {
    val doc = fetchHtmlDocument(productUrl, priority = RequestPriority.INTERACTIVE, timeoutMillis = 9_000)
        ?: return emptyList()
    return parseProductSpecificationsDocument(doc)
}

internal fun parseProductSpecificationsDocument(doc: Document): List<ProductSpecGroup> {
    val tieredCandidates = listOf(
        doc.select("table.data-table, #specification table, #tab-specification table, .specification table"),
        doc.select(".accordion-body table"),
        doc.select("table.table-bordered, main table, section table"),
        doc.select("table"),
    )

    for (rawTables in tieredCandidates) {
        val tables = rawTables.filter { table ->
            table.parents().none { it.tagName() in setOf("header", "footer", "nav", "aside") } &&
                !isPricingOrVariantTable(table)
        }
        if (tables.isEmpty()) continue

        val grouped = linkedMapOf<String, MutableList<ProductSpec>>()
        for (table in tables) {
            var currentGroup = resolveTableSectionHeading(table) ?: "Specifications"
            for (row in table.select("tr")) {
                val headingCell = row.selectFirst("td.heading-row, th.heading-row, td[colspan], th[colspan]")
                val cells = row.select("td, th")
                if (headingCell != null && cells.size == 1) {
                    val heading = headingCell.text().trim()
                    if (heading.isNotBlank()) {
                        currentGroup = heading
                    }
                } else if (cells.size >= 2) {
                    val label = cells[0].text().trim()
                    val value = cells[1].text().trim()
                    if (isSpecTableHeaderRow(label, value)) continue
                    if (label.isNotBlank() && value.isNotBlank() && !label.equals(value, ignoreCase = true)) {
                        val list = grouped.getOrPut(currentGroup) { mutableListOf() }
                        if (list.none { it.label.equals(label, ignoreCase = true) }) {
                            list.add(ProductSpec(label = label, value = value))
                        }
                    }
                }
            }
        }

        val groups = grouped.entries.mapNotNull { (title, specs) ->
            if (specs.isEmpty()) null else ProductSpecGroup(groupName = title, specs = specs)
        }
        if (groups.isNotEmpty()) {
            return groups
        }
    }

    val bullets = doc.select("#specification li, #tab-specification li, .short-description li, .product-info__short-description li")
        .map { it.text().trim() }
        .filter { it.isNotBlank() && it.length <= 160 }
        .distinct()
        .take(12)

    if (bullets.isNotEmpty()) {
        val specs = bullets.mapIndexed { index, text ->
            val colonIdx = text.indexOf(':')
            if (colonIdx in 2..36) {
                ProductSpec(
                    label = text.substring(0, colonIdx).trim(),
                    value = text.substring(colonIdx + 1).trim(),
                )
            } else {
                ProductSpec(label = "Feature ${index + 1}", value = text)
            }
        }.filter { it.label.isNotBlank() && it.value.isNotBlank() }

        if (specs.isNotEmpty()) {
            return listOf(ProductSpecGroup(groupName = "Key Highlights", specs = specs))
        }
    }

    return emptyList()
}

private fun isPricingOrVariantTable(table: Element): Boolean {
    val firstRow = table.selectFirst("tr") ?: return false
    val cells = firstRow.select("th, td")
    val headerLower = firstRow.text().lowercase()
    return cells.size >= 3 && (headerLower.contains("price") || headerLower.contains("bdt"))
}

private fun isSpecTableHeaderRow(label: String, value: String): Boolean {
    val l = label.trim().lowercase()
    val v = value.trim().lowercase()
    return (l == "feature" && v == "specification") ||
        ((l == "attribute" || l == "specification" || l == "spec") && (v == "value" || v == "details"))
}

private fun resolveTableSectionHeading(table: Element): String? {
    val accordionBody = table.closest(".accordion-body")
    if (accordionBody != null) {
        val header = accordionBody.previousElementSibling()?.text()?.trim()
        if (!header.isNullOrBlank() && header.length <= 50) {
            return header
        }
    }
    val prev = table.previousElementSibling()
    if (prev != null && prev.tagName() in setOf("h2", "h3", "h4", "h5")) {
        val text = prev.text().trim()
        if (text.length in 2..48) return text
    }
    return null
}

