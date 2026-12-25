package com.codexrakib.webscraping.server

import com.codexrakib.webscraping.data.AttributeFilterKey
import com.codexrakib.webscraping.data.filterAndSortProducts
import com.codexrakib.webscraping.data.filterProductsByAttributes
import com.codexrakib.webscraping.data.filterProductsByPriceRange
import com.codexrakib.webscraping.model.GadgetCategory
import com.codexrakib.webscraping.model.RemoteSearchResponse
import com.codexrakib.webscraping.model.ShopTier
import com.codexrakib.webscraping.model.SortOption
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.cors.routing.CORS
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URI

private val AllowedImageHosts = setOf(
    "startech.com.bd",
    "skyland.com.bd",
    "pchouse.com.bd",
    "potakait.com",
    "creatuscomputer.com",
    "creatus.com.bd",
    "techlandbd.com",
    "ryans.com",
    "applegadgetsbd.com",
    "sumashtech.com",
    "gadgetandgear.com",
    "dazzle.com.bd",
    "digitaloceanspaces.com",
    "pickaboo.com",
)

fun main() {
    val port = System.getenv("PORT")?.toIntOrNull() ?: 8088
    val service = ScraperService(
        scrapers = defaultShopScrapers(),
        catalogSnapshotFile = File("data/damcompare-catalog.json"),
        specsCacheFile = File("data/damcompare-specs-cache.json"),
    )
    embeddedServer(Netty, port = port, host = "0.0.0.0") {
        damCompareServerModule(
            scraperService = service,
            enableBackgroundSync = true,
        )
    }.start(wait = true)
}

fun Application.damCompareServerModule(
    scraperService: ScraperService = ScraperService(defaultShopScrapers()),
    enableBackgroundSync: Boolean = false,
) {
    if (enableBackgroundSync) {
        scraperService.startBackgroundCatalogSync(this)
    }

    install(ContentNegotiation) {
        json(
            Json {
                ignoreUnknownKeys = true
                encodeDefaults = true
            }
        )
    }

    install(CORS) {
        anyHost()
        allowHeader(HttpHeaders.ContentType)
        allowMethod(HttpMethod.Get)
    }

    routing {
        get("/health") {
            call.respond(scraperService.healthReport())
        }

        get("/api/shops") {
            call.respond(scraperService.trackedShops())
        }

        get("/api/suggestions") {
            val query = call.request.queryParameters["q"].orEmpty()
            val category = call.request.queryParameters["category"]
                ?.let { raw -> GadgetCategory.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } }
                ?: GadgetCategory.ALL
            val limit = (call.request.queryParameters["limit"]?.toIntOrNull() ?: 8).coerceIn(1, 15)
            call.respond(scraperService.suggestQueries(query = query, category = category, limit = limit))
        }

        get("/api/search") {
            val query = call.request.queryParameters["q"].orEmpty()
            val category = call.request.queryParameters["category"]
                ?.let { raw -> GadgetCategory.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } }
                ?: GadgetCategory.ALL
            val onlyInStock = call.request.queryParameters["onlyInStock"]?.toBooleanStrictOrNull() ?: false
            val includeDelivery = call.request.queryParameters["includeDelivery"]?.toBooleanStrictOrNull() ?: false
            val officialOnly = call.request.queryParameters["officialOnly"]?.toBooleanStrictOrNull() ?: false
            val sortOption = call.request.queryParameters["sort"]
                ?.let { raw -> SortOption.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } }
                ?: SortOption.FEATURED
            val shopTier = call.request.queryParameters["shopTier"]
                ?.let { raw -> ShopTier.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } }
            val minPrice = call.request.queryParameters["minPrice"]?.toIntOrNull()
            val maxPrice = call.request.queryParameters["maxPrice"]?.toIntOrNull()
            val limit = (call.request.queryParameters["limit"]?.toIntOrNull() ?: 120).coerceIn(1, 300)
            val offset = (call.request.queryParameters["offset"]?.toIntOrNull() ?: 0).coerceAtLeast(0)

            val attributeFilters = buildMap {
                fun addCsv(key: AttributeFilterKey, param: String) {
                    val values = call.request.queryParameters[param]
                        ?.split(",")
                        ?.map { it.trim() }
                        ?.filter { it.isNotEmpty() }
                        ?.toSet()
                        .orEmpty()
                    if (values.isNotEmpty()) put(key, values)
                }
                addCsv(AttributeFilterKey.BRAND, "brands")
                addCsv(AttributeFilterKey.OS, "os")
                addCsv(AttributeFilterKey.PROCESSOR, "processor")
                addCsv(AttributeFilterKey.RAM, "ram")
                addCsv(AttributeFilterKey.STORAGE, "storage")
                addCsv(AttributeFilterKey.VARIANTS, "variants")
                addCsv(AttributeFilterKey.FEATURE, "feature")
            }

            val batch = scraperService.search(query, category)
            val baseFiltered = filterAndSortProducts(
                catalog = batch.products,
                query = query,
                category = category,
                onlyInStock = onlyInStock,
                sortOption = sortOption,
                includeDelivery = includeDelivery,
                selectedShopTier = shopTier,
                onlyOfficialWarranty = officialOnly,
            )
            val attrFiltered = filterProductsByAttributes(baseFiltered, attributeFilters)
            val priceFiltered = filterProductsByPriceRange(attrFiltered, minPrice, maxPrice, includeDelivery)
            val paged = priceFiltered.drop(offset).take(limit)

            call.respond(
                RemoteSearchResponse(
                    products = paged,
                    shops = scraperService.trackedShops(),
                    warnings = batch.warnings,
                    totalCount = priceFiltered.size,
                    hasMore = offset + paged.size < priceFiltered.size,
                )
            )
        }

        get("/api/products") {
            val ids = call.request.queryParameters["ids"]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.distinct()
                ?.take(100)
                .orEmpty()
            call.respond(scraperService.findProductsByIds(ids))
        }

        get("/api/product-specs") {
            fun isAllowedProductUrl(candidate: String): Boolean {
                val uri = runCatching { URI(candidate) }.getOrNull() ?: return false
                if (uri.scheme != "https" && uri.scheme != "http") return false
                val host = uri.host?.lowercase().orEmpty()
                return AllowedImageHosts.any { allowed ->
                    host == allowed || host.endsWith(".$allowed")
                }
            }

            val rawUrl = call.request.queryParameters["url"]?.trim().orEmpty().replace(" ", "%20")
            if (!isAllowedProductUrl(rawUrl)) {
                call.respond(HttpStatusCode.BadRequest, "Unsupported or disallowed product URL")
                return@get
            }

            val fallbackUrls = call.request.queryParameters.getAll("fallbackUrl")
                .orEmpty()
                .map { it.trim().replace(" ", "%20") }
                .filter { it.isNotBlank() && it != rawUrl && isAllowedProductUrl(it) }
                .distinct()
                .take(2)

            val specs = scraperService.fetchSpecifications(
                productUrl = rawUrl,
                fallbackUrls = fallbackUrls,
            )
            call.respond(specs)
        }

        get("/api/image") {
            val rawUrl = call.request.queryParameters["url"]?.trim().orEmpty().replace(" ", "%20")
            val uri = runCatching { URI(rawUrl) }.getOrNull()
            val host = uri?.host?.lowercase().orEmpty()
            val isAllowedHost = AllowedImageHosts.any { allowed ->
                host == allowed || host.endsWith(".$allowed")
            }
            if (uri == null || (uri.scheme != "https" && uri.scheme != "http") || !isAllowedHost) {
                call.respond(HttpStatusCode.BadRequest, "Unsupported or disallowed image URL")
                return@get
            }

            val imagePayload = withContext(Dispatchers.IO) {
                runCatching {
                    val conn = (uri.toURL().openConnection() as HttpURLConnection).apply {
                        instanceFollowRedirects = true
                        connectTimeout = 6_000
                        readTimeout = 8_000
                        setRequestProperty(
                            "User-Agent",
                            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
                        )
                        setRequestProperty("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8")
                        setRequestProperty("Referer", "${uri.scheme}://${uri.host}/")
                    }
                    try {
                        if (conn.responseCode !in 200..299) {
                            return@runCatching null
                        }
                        val contentType = conn.contentType
                            ?.substringBefore(';')
                            ?.trim()
                            ?.let { raw -> runCatching { ContentType.parse(raw) }.getOrNull() }
                            ?: ContentType.Image.JPEG
                        val maxImageBytes = 5 * 1024 * 1024
                        val bytes = conn.inputStream.use { input ->
                            val buffer = ByteArray(8192)
                            val out = java.io.ByteArrayOutputStream()
                            var total = 0
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                total += read
                                if (total > maxImageBytes) return@use ByteArray(0)
                                out.write(buffer, 0, read)
                            }
                            out.toByteArray()
                        }
                        if (bytes.isEmpty()) null else contentType to bytes
                    } finally {
                        conn.disconnect()
                    }
                }.getOrNull()
            }

            if (imagePayload == null || imagePayload.second.isEmpty()) {
                call.respond(HttpStatusCode.NotFound, "Image unavailable")
            } else {
                call.response.headers.append(HttpHeaders.CacheControl, "public, max-age=86400")
                call.respondBytes(
                    bytes = imagePayload.second,
                    contentType = imagePayload.first,
                )
            }
        }
    }
}
