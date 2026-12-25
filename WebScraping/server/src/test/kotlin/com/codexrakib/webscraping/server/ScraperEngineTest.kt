package com.codexrakib.webscraping.server

import com.codexrakib.webscraping.model.GadgetCategory
import com.codexrakib.webscraping.model.ProductSpec
import com.codexrakib.webscraping.model.ProductSpecGroup
import com.codexrakib.webscraping.model.ShopInfo
import com.codexrakib.webscraping.model.ShopTier
import com.codexrakib.webscraping.model.StockStatus
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.jsoup.Jsoup
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScraperEngineTest {

    @Test
    fun parseBdtPriceExtractsBangladeshiCurrencyAmountsAndSkipsTba() {
        assertEquals(149500, ProductNormalizer.parseBdtPrice("1,49,500৳"))
        assertEquals(5650, ProductNormalizer.parseBdtPrice("৳ 5,650"))
        assertEquals(null, ProductNormalizer.parseBdtPrice("Call for Price"))
        assertEquals(null, ProductNormalizer.parseBdtPrice("TBA"))
    }

    @Test
    fun mergeScrapedListingsCombinesSameProductAcrossMultipleShops() {
        val starTech = ShopInfo("startech", "Star Tech", ShopTier.TECH_SPECIALIST, "Multiplan", 100)
        val techLand = ShopInfo("techland", "TechLand BD", ShopTier.TECH_SPECIALIST, "Bashundhara", 100)

        val merged = mergeScrapedListings(
            listOf(
                ScrapedListing(
                    shop = starTech,
                    title = "Apple iPhone 16 Pro 256GB Desert Titanium",
                    priceBdt = 152000,
                    regularPriceBdt = 158000,
                    productUrl = "https://www.startech.com.bd/iphone-16-pro",
                ),
                ScrapedListing(
                    shop = techLand,
                    title = "iPhone 16 Pro 256GB",
                    priceBdt = 149500,
                    productUrl = "https://www.techlandbd.com/iphone-16-pro",
                ),
            )
        )

        assertEquals(1, merged.size)
        val product = merged.first()
        assertEquals("Apple", product.brand)
        assertEquals(GadgetCategory.SMARTPHONES, product.category)
        assertEquals(2, product.offers.size)
        assertEquals(149500, product.lowestAvailableOffer()?.priceBdt)
    }

    @Test
    fun jsoupParsersExtractAllSupportedBdShopLayoutsCleanly() {
        val starTechHtml = """
            <div class="p-item">
              <div class="p-item-img"><img src="https://www.startech.com.bd/image/iphone16.jpg" /></div>
              <div class="p-item-details">
                <h4 class="p-item-name"><a href="https://www.startech.com.bd/iphone-16-pro">Apple iPhone 16 Pro 256GB</a></h4>
                <div class="short-description"><ul><li>6.3" OLED</li><li>A18 Pro</li></ul></div>
                <div class="p-item-price"><span class="price-new">1,51,000৳</span><span class="price-old">1,56,000৳</span></div>
              </div>
            </div>
        """.trimIndent()
        val starTechResults = StarTechScraper().parseDocument(Jsoup.parse(starTechHtml, "https://www.startech.com.bd"))
        assertEquals(1, starTechResults.size)
        assertEquals(151000, starTechResults.first().priceBdt)

        val skylandHtml = """
            <div class="product-layout"><div class="product-thumb">
              <div class="image"><img src="https://www.skyland.com.bd/image/mic.webp" /></div>
              <div class="caption">
                <h4><a href="https://www.skyland.com.bd/hoco-l15">Hoco L15 Microphone</a></h4>
                <p class="price"><span class="price-new">899৳</span> <span class="price-old">990৳</span></p>
              </div>
            </div></div>
        """.trimIndent()
        val skylandResults = SkylandScraper().parseDocument(Jsoup.parse(skylandHtml, "https://www.skyland.com.bd"))
        assertEquals(1, skylandResults.size)
        assertEquals(899, skylandResults.first().priceBdt)

        val pcHouseHtml = """
            <article class="card">
              <img src="https://www.pchouse.com.bd/image/anker.jpg" />
              <h4><a href="https://www.pchouse.com.bd/anker-20w">Anker 20W Fast Charger</a></h4>
              <div class="price"><b>1,650৳</b></div>
              <div class="stock">In Stock</div>
            </article>
        """.trimIndent()
        val pcHouseResults = PcHouseScraper().parseDocument(Jsoup.parse(pcHouseHtml, "https://www.pchouse.com.bd"))
        assertEquals(1, pcHouseResults.size)
        assertEquals(1650, pcHouseResults.first().priceBdt)

        val potakaHtml = """
            <div class="card">
              <a><div><img src="https://potakait.com/image/iphone14.jpg" /></div></a>
              <div class="product-info">
                <h2 class="title"><a href="https://potakait.com/iphone-14-pro">Apple iPhone 14 Pro 256GB</a></h2>
                <div class="price-info"><p class="price">145,000৳</p></div>
              </div>
              <div class="cart-button-wrap"><a class="btn add-to-cart Out Of Stock">Out</a></div>
            </div>
        """.trimIndent()
        val potakaResults = PotakaItScraper().parseDocument(Jsoup.parse(potakaHtml, "https://www.potakait.com"))
        assertEquals(1, potakaResults.size)
        assertEquals(145000, potakaResults.first().priceBdt)
        assertEquals(StockStatus.OUT_OF_STOCK, potakaResults.first().stockStatus)

        val creatusHtml = """
            <div class="product-layout"><div class="product-thumb">
              <div class="image"><img src="data:image/png;base64,AAA" data-src="https://www.creatus.com.bd/img/monitor.webp" /></div>
              <div class="caption">
                <div class="name"><a href="https://www.creatus.com.bd/monitor">Gigabyte 144Hz Monitor</a></div>
                <div class="price"><span class="price-new">12,900৳</span></div>
              </div>
            </div></div>
        """.trimIndent()
        val creatusResults = CreatusScraper().parseDocument(Jsoup.parse(creatusHtml, "https://creatuscomputer.com"))
        assertEquals(1, creatusResults.size)
        assertEquals(12900, creatusResults.first().priceBdt)
        assertEquals("https://www.creatus.com.bd/img/monitor.webp", creatusResults.first().imageUrl)
    }

    @Test
    fun scraperServiceIsolatesFailuresAndCachesSuccessfulQueries() = runBlocking {
        var calls = 0
        val healthyScraper = object : ShopScraper {
            override val shopInfo = ShopInfo("s1", "Healthy Shop", ShopTier.TECH_SPECIALIST, "Dhaka", 80)
            override suspend fun search(query: String): List<ScrapedListing> {
                calls++
                return listOf(
                    ScrapedListing(
                        shop = shopInfo,
                        title = "Sony WH-1000XM5",
                        priceBdt = 36500,
                        productUrl = "https://example.com/xm5",
                    )
                )
            }
        }
        val failingScraper = object : ShopScraper {
            override val shopInfo = ShopInfo("s2", "Failing Shop", ShopTier.MARKETPLACE, "Online", 100)
            override suspend fun search(query: String): List<ScrapedListing> {
                throw IllegalStateException("HTTP 503")
            }
        }
        val slowScraper = object : ShopScraper {
            override val shopInfo = ShopInfo("s3", "Slow Shop", ShopTier.MARKETPLACE, "Online", 100)
            override suspend fun search(query: String): List<ScrapedListing> {
                delay(1_000)
                return emptyList()
            }
        }

        val service = ScraperService(
            scrapers = listOf(healthyScraper, failingScraper, slowScraper),
            perShopTimeoutMillis = 150L,
        )

        val first = service.search("Sony XM5")
        assertEquals(1, first.products.size)
        assertTrue(first.warnings.any { it.contains("Failing Shop") })
        assertTrue(first.warnings.any { it.contains("Slow Shop") })

        val second = service.search("sony xm5")
        assertEquals(1, second.products.size)
        assertEquals(1, calls) // Served from TTL cache
    }

    @Test
    fun parseProductSpecificationsDocumentExtractsGroupedTablesCleanly() {
        val html = """
            <section id="specification">
              <table class="data-table">
                <thead><tr><td class="heading-row" colspan="3">Technical Specification</td></tr></thead>
                <tbody>
                  <tr><td class="name">Driver Magnet</td><td class="value">27mm</td></tr>
                  <tr><td class="name">Impedance</td><td class="value">32 Ohm</td></tr>
                </tbody>
                <thead><tr><td class="heading-row" colspan="3">Warranty Information</td></tr></thead>
                <tbody>
                  <tr><td class="name">Manufacturing Warranty</td><td class="value">01 year warranty</td></tr>
                </tbody>
              </table>
            </section>
        """.trimIndent()
        val groups = parseProductSpecificationsDocument(Jsoup.parse(html))
        assertEquals(2, groups.size)
        assertEquals("Technical Specification", groups[0].groupName)
        assertEquals("Driver Magnet", groups[0].specs[0].label)
        assertEquals("27mm", groups[0].specs[0].value)
        assertEquals("Warranty Information", groups[1].groupName)
    }

    @Test
    fun inferCategoryClassifiesLaptopsAndDualBandRoutersAccurately() {
        assertEquals(
            GadgetCategory.LAPTOPS,
            ProductNormalizer.inferCategory("Apple MacBook Air 13.6-inch M3 with MagSafe 3 and 30W Adapter"),
        )
        assertEquals(
            GadgetCategory.LAPTOPS,
            ProductNormalizer.inferCategory("HP Victus 15 Core i5 13th Gen Dual-Band Wi-Fi 6"),
        )
        assertEquals(
            GadgetCategory.LAPTOPS,
            ProductNormalizer.inferCategory("Lenovo LOQ 15IAX9 RTX 3050 16GB RAM"),
        )
        assertEquals(
            GadgetCategory.ACCESSORIES,
            ProductNormalizer.inferCategory("Apple 67W USB-C MacBook Charger Adapter"),
        )
        assertEquals(
            GadgetCategory.NETWORKING,
            ProductNormalizer.inferCategory("TP-Link Archer AX55 AX3000 Dual-Band Wi-Fi 6 Router"),
        )
        assertEquals(
            GadgetCategory.LAPTOPS,
            ProductNormalizer.inferCategory("Apple Mac Mini M2 chip with 8GB Memory 256GB Storage"),
        )
        assertEquals("Apple", ProductNormalizer.inferBrand("Mac Mini M5 Pro Chip"))
        assertEquals(
            GadgetCategory.ACCESSORIES,
            ProductNormalizer.inferCategory("UGREEN CM841 11-in-1 USB-C Docking Station for Mac mini M4"),
        )
    }

    @Test
    fun scraperServiceScrapesCategorySeedsWhenQueryIsBlankAndCategorySelected() = runBlocking {
        val seenQueries = mutableListOf<String>()
        val laptopScraper = object : ShopScraper {
            override val shopInfo = ShopInfo("s1", "Tech Shop", ShopTier.TECH_SPECIALIST, "Dhaka", 100)
            override suspend fun search(query: String): List<ScrapedListing> {
                seenQueries.add(query)
                return listOf(
                    ScrapedListing(
                        shop = shopInfo,
                        title = "ASUS Vivobook 15 Core i5 Laptop ($query)",
                        priceBdt = 68500,
                        productUrl = "https://example.com/$query",
                    )
                )
            }
        }

        val service = ScraperService(scrapers = listOf(laptopScraper))
        val batch = service.search("", GadgetCategory.LAPTOPS)
        assertTrue(seenQueries.contains("laptop"))
        assertTrue(seenQueries.contains("macbook"))
        assertTrue(seenQueries.contains("mac mini"))
        assertTrue(batch.products.isNotEmpty())
        assertTrue(batch.products.all { it.category == GadgetCategory.LAPTOPS })
    }

    @Test
    fun scraperExtractsMoreThanTwelveItemsAndPreservesRamStorageVariants() {
        val htmlItems = (1..20).joinToString("\n") { idx ->
            """
            <div class="p-item">
              <div class="p-item-details">
                <h4 class="p-item-name"><a href="https://www.startech.com.bd/item-$idx">ASUS Vivobook 15 Core i5 13th Gen Model-$idx</a></h4>
                <div class="p-item-price"><span class="price-new">${60000 + idx * 500}৳</span></div>
              </div>
            </div>
            """.trimIndent()
        }
        val parsed = StarTechScraper().parseDocument(Jsoup.parse(htmlItems, "https://www.startech.com.bd"))
        assertEquals(20, parsed.size)

        val key8 = ProductNormalizer.canonicalKey("Lenovo IdeaPad Slim 3 15AMN8 Ryzen 5 7520U 8GB 256GB")
        val key16 = ProductNormalizer.canonicalKey("Lenovo IdeaPad Slim 3 15AMN8 Ryzen 5 7520U 16GB 512GB")
        assertTrue(key8 != key16, "Expected different canonical keys for 8GB/256GB vs 16GB/512GB")
    }

    @Test
    fun backgroundCatalogSyncIndexesDiscoveredCategoriesForSearch() = runBlocking {
        val crawlerScraper = object : ShopScraper {
            override val shopInfo = ShopInfo("c1", "Crawler Shop", ShopTier.TECH_SPECIALIST, "Dhaka", 100)
            override suspend fun search(query: String): List<ScrapedListing> = emptyList()
            override suspend fun discoverCategoryUrls(): List<String> = listOf(
                "https://example.com/laptops",
                "https://example.com/phones",
            )
            override suspend fun scrapeCategory(url: String): List<ScrapedListing> = (1..8).map { i ->
                ScrapedListing(
                    shop = shopInfo,
                    title = if (url.endsWith("laptops")) "HP Victus 1$i Laptop 16GB 512GB" else "Samsung Galaxy A5$i 8GB 256GB",
                    priceBdt = 40000 + i * 1000,
                    productUrl = "$url/$i",
                )
            }
        }

        val service = ScraperService(scrapers = listOf(crawlerScraper))
        val syncJob = kotlinx.coroutines.Job()
        val syncScope = kotlinx.coroutines.CoroutineScope(coroutineContext + syncJob)
        service.startBackgroundCatalogSync(syncScope, refreshIntervalMillis = 60_000L)
        var attempts = 0
        while (service.catalogStats().first < 16 && attempts < 50) {
            delay(30)
            attempts++
        }
        assertEquals(16, service.catalogStats().first)

        val all = service.search("", GadgetCategory.ALL)
        assertEquals(16, all.products.size)
        syncJob.cancel()
    }

    @Test
    fun bashundharaShopParsersExtractProductsImagesAndDiscountsCleanly() {
        val agHtml = """
            <article class="border rounded-3xl">
              <a href="https://www.applegadgetsbd.com/product/iphone-16-pro">
                <figure><img src="/_next/image?url=https%3A%2F%2Fadminapi.applegadgetsbd.com%2Fmedia%2Fiphone16.png&amp;w=640" alt="iPhone 16 Pro" /></figure>
                <p>iPhone 16 Pro</p>
              </a>
              <div><span>৳ 178,999</span><div><span class="line-through">৳185,500</span></div></div>
            </article>
        """.trimIndent()
        val agItems = AppleGadgetsScraper().parseDocument(Jsoup.parse(agHtml, "https://www.applegadgetsbd.com"))
        assertEquals(1, agItems.size)
        assertEquals(178999, agItems.first().priceBdt)
        assertEquals(185500, agItems.first().regularPriceBdt)
        assertEquals("https://adminapi.applegadgetsbd.com/media/iphone16.png", agItems.first().imageUrl)

        val sumashHtml = """
            <div>
              <a href="https://www.sumashtech.com/product/iphone-16-pro-official">
                <figure>
                  <img alt="official" src="/_ipx/w_55/images/official_badge.webp" />
                  <img alt="iPhone 16 Pro" src="https://sumashtech.sgp1.cdn.digitaloceanspaces.com/card_image/iphone16.webp" />
                </figure>
                <h3>iPhone 16 Pro (Official)</h3>
              </a>
              <div><strong><span>৳</span>174,999</strong></div>
            </div>
        """.trimIndent()
        val sumashItems = SumashTechScraper().parseDocument(Jsoup.parse(sumashHtml, "https://www.sumashtech.com"))
        assertEquals(1, sumashItems.size)
        assertEquals(174999, sumashItems.first().priceBdt)
        assertEquals("https://sumashtech.sgp1.cdn.digitaloceanspaces.com/card_image/iphone16.webp", sumashItems.first().imageUrl)

        val gngHtml = """
            <a href="https://gadgetandgear.com/product/iphone-16-pro">
              <div class="ProductCard-module__card">
                <img alt="iPhone 16 Pro" src="https://assets.gadgetandgear.com/upload/media/iphone16.jpeg" />
                <h4 class="ProductCard-module__cardTitle" title="iPhone 16 Pro">iPhone 16 Pro</h4>
                <p><span class="ProductCard-module__price">Tk. 1,89,999</span><span class="ProductCard-module__prePrice">Tk. 1,99,999</span></p>
              </div>
            </a>
        """.trimIndent()
        val gngItems = GadgetAndGearScraper().parseDocument(Jsoup.parse(gngHtml, "https://gadgetandgear.com"))
        assertEquals(1, gngItems.size)
        assertEquals(189999, gngItems.first().priceBdt)
        assertEquals(199999, gngItems.first().regularPriceBdt)

        val dazzleHtml = """
            <div class="group">
              <div><a href="https://dazzle.com.bd/product/iphone-16-pro"><img src="/_next/image?url=https%3A%2F%2Fdazzle.sgp1.cdn.digitaloceanspaces.com%2Fiphone16.png&amp;w=640" alt="iPhone 16 Pro" /></a></div>
              <div>
                <a href="https://dazzle.com.bd/product/iphone-16-pro"><h3 title="iPhone 16 Pro"><span>iPhone 16 Pro</span><span>In Stock</span></h3></a>
                <a href="https://dazzle.com.bd/product/iphone-16-pro"><span>1,76,490</span><span class="line-through">1,82,000</span></a>
              </div>
            </div>
        """.trimIndent()
        val dazzleItems = DazzleScraper().parseDocument(Jsoup.parse(dazzleHtml, "https://dazzle.com.bd"))
        assertEquals(1, dazzleItems.size)
        assertEquals(176490, dazzleItems.first().priceBdt)
        assertEquals(182000, dazzleItems.first().regularPriceBdt)
        assertEquals("https://dazzle.sgp1.cdn.digitaloceanspaces.com/iphone16.png", dazzleItems.first().imageUrl)

        assertEquals(13, defaultShopScrapers().size)
    }

    @Test
    fun shopTrafficGuardSerializesSameHostAllowsCrossHostParallelAndTripsCircuitOn429() = runBlocking {
        var now = 1_000L
        val activePerHost = mutableMapOf<String, Int>()
        val maxConcurrentPerHost = mutableMapOf<String, Int>()
        val requestCounts = mutableMapOf<String, Int>()
        var blockStarTech = false
        val totalCalls = AtomicInteger(0)

        val guard = ShopTrafficGuard(
            backgroundGapRangeMs = 20L..20L,
            interactiveGapRangeMs = 15L..15L,
            firstBlockCooldownMs = 60_000L,
            nowMillis = { now },
            fetcher = { url, _ ->
                totalCalls.incrementAndGet()
                val host = java.net.URI(url).host.removePrefix("www.")
                synchronized(activePerHost) {
                    val active = (activePerHost[host] ?: 0) + 1
                    activePerHost[host] = active
                    maxConcurrentPerHost[host] = maxOf(maxConcurrentPerHost[host] ?: 0, active)
                    requestCounts[host] = (requestCounts[host] ?: 0) + 1
                }
                try {
                    Thread.sleep(25)
                    when {
                        blockStarTech && host == "startech.com.bd" -> HttpFetchOutcome(statusCode = 429, retryAfterSeconds = 120)
                        url.endsWith("/missing") -> HttpFetchOutcome(statusCode = 404)
                        else -> HttpFetchOutcome(statusCode = 200, document = Jsoup.parse("<html><body>ok</body></html>", url))
                    }
                } finally {
                    synchronized(activePerHost) {
                        activePerHost[host] = (activePerHost[host] ?: 1) - 1
                    }
                }
            },
        )

        // Same host serialized, different host parallel
        val jobs = listOf(
            async { guard.fetchDocument("https://www.startech.com.bd/p1", RequestPriority.BACKGROUND) },
            async { guard.fetchDocument("https://startech.com.bd/p2", RequestPriority.BACKGROUND) },
            async { guard.fetchDocument("https://www.applegadgetsbd.com/p1", RequestPriority.BACKGROUND) },
        )
        jobs.awaitAll()
        assertEquals(1, maxConcurrentPerHost["startech.com.bd"])
        assertEquals(2, requestCounts["startech.com.bd"])
        assertEquals(1, requestCounts["applegadgetsbd.com"])

        // 404 returns null cleanly without activating cooldown
        assertNull(guard.fetchDocument("https://www.applegadgetsbd.com/missing", RequestPriority.INTERACTIVE))
        assertEquals(ShopHealthState.OK, guard.statuses().first { it.host == "applegadgetsbd.com" }.state)

        // 429 trips cooldown ONLY for StarTech and blocks follow-up call without hitting fetcher
        blockStarTech = true
        val callsBeforeCooldown = totalCalls.get()
        val blockedEx = assertFailsWith<ShopBlockedException> {
            guard.fetchDocument("https://www.startech.com.bd/p3", RequestPriority.BACKGROUND)
        }
        assertEquals("startech.com.bd", blockedEx.host)
        assertEquals(429, blockedEx.statusCode)
        assertEquals(callsBeforeCooldown + 1, totalCalls.get())

        // Second attempt during cooldown fails fast with ZERO fetcher invocations
        assertFailsWith<ShopBlockedException> {
            guard.fetchDocument("https://www.startech.com.bd/p4", RequestPriority.BACKGROUND)
        }
        assertEquals(callsBeforeCooldown + 1, totalCalls.get())

        // Other shop continues unaffected
        guard.fetchDocument("https://www.applegadgetsbd.com/p2", RequestPriority.INTERACTIVE)
        val starStatus = guard.statuses().first { it.host == "startech.com.bd" }
        val agStatus = guard.statuses().first { it.host == "applegadgetsbd.com" }
        assertEquals(ShopHealthState.COOLDOWN, starStatus.state)
        assertTrue(starStatus.cooldownRemainingSeconds >= 100L)
        assertEquals(ShopHealthState.OK, agStatus.state)

        // After cooldown expires and shop responds 200 again, status resets to OK
        blockStarTech = false
        now += 150_000L
        guard.fetchDocument("https://www.startech.com.bd/p5", RequestPriority.BACKGROUND)
        val recoveredStatus = guard.statuses().first { it.host == "startech.com.bd" }
        assertEquals(ShopHealthState.OK, recoveredStatus.state)
        assertEquals(0, recoveredStatus.consecutiveBlocks)
    }

    @Test
    fun twoPhaseCrawlSkipsFinishedHotSlicesAndHonorsColdCategoryInterval() = runBlocking {
        val now = 10_000L
        val recordedSlices = mutableListOf<Triple<String, Int, Int>>()

        val twoPhaseScraper = object : ShopScraper {
            override val shopInfo = ShopInfo("tp", "TwoPhase Shop", ShopTier.TECH_SPECIALIST, "Dhaka", 80)
            override suspend fun search(query: String): List<ScrapedListing> = emptyList()
            override suspend fun discoverCategoryUrls(): List<String> = listOf(
                "https://example.com/laptops", // hot, multi-page
                "https://example.com/iphone",  // hot, finishes in <=3 pages
                "https://example.com/cables",  // cold category
            )

            override suspend fun scrapeCategorySlice(url: String, startPage: Int, endPage: Int): PageSliceResult {
                synchronized(recordedSlices) {
                    recordedSlices.add(Triple(url, startPage, endPage))
                }
                return when {
                    url.endsWith("/laptops") && startPage == 1 -> PageSliceResult(
                        listings = listOf(ScrapedListing(shopInfo, "ASUS Laptop P1", 70000, productUrl = "$url/1")),
                        reachedEnd = false,
                    )
                    url.endsWith("/laptops") -> PageSliceResult(
                        listings = listOf(ScrapedListing(shopInfo, "ASUS Laptop P4", 72000, productUrl = "$url/4")),
                        reachedEnd = true,
                    )
                    url.endsWith("/iphone") -> PageSliceResult(
                        listings = listOf(ScrapedListing(shopInfo, "iPhone 16", 150000, productUrl = "$url/1")),
                        reachedEnd = true,
                    )
                    else -> PageSliceResult(
                        listings = listOf(ScrapedListing(shopInfo, "USB-C Cable", 500, productUrl = "$url/1")),
                        reachedEnd = true,
                    )
                }
            }
        }

        val service = ScraperService(
            scrapers = listOf(twoPhaseScraper),
            nowMillis = { now },
            coldCategoryRefreshMillis = 60_000L,
        )

        val job1 = kotlinx.coroutines.Job()
        service.startBackgroundCatalogSync(kotlinx.coroutines.CoroutineScope(coroutineContext + job1), refreshIntervalMillis = 50L)
        var attempts = 0
        while (service.catalogStats().first < 4 && attempts < 60) {
            delay(20)
            attempts++
        }
        // Let immediate second pass finish within 60s window
        delay(80)
        job1.cancel()

        assertTrue(recordedSlices.any { it == Triple("https://example.com/laptops", 1, 3) })
        assertTrue(recordedSlices.any { it == Triple("https://example.com/laptops", 4, 15) })
        assertTrue(recordedSlices.any { it == Triple("https://example.com/iphone", 1, 3) })
        // iPhone finished in Phase 1 (reachedEnd = true), so Phase 2 must NOT request startPage = 4
        assertTrue(recordedSlices.none { it.first == "https://example.com/iphone" && it.second == 4 })
        // Cold cables category crawled only once within the 60s cold refresh window
        assertEquals(1, recordedSlices.count { it.first == "https://example.com/cables" })
        assertTrue(service.catalogStats().first == 4)
    }

    @Test
    fun persistentDiskSpecsCacheAndSingleflightDeduplicateRequests() = runBlocking {
        val tempFile = File.createTempFile("damcompare-specs-test-", ".json").apply {
            delete()
            deleteOnExit()
        }
        val specFetchCalls = AtomicInteger(0)
        val searchCalls = AtomicInteger(0)

        val stubScraper = object : ShopScraper {
            override val shopInfo = ShopInfo("sf", "SingleFlight Shop", ShopTier.TECH_SPECIALIST, "Dhaka", 80)
            override suspend fun search(query: String): List<ScrapedListing> {
                searchCalls.incrementAndGet()
                delay(40)
                return listOf(ScrapedListing(shopInfo, "MacBook Air M3 16GB", 145000, productUrl = "https://example.com/mba"))
            }
        }

        val service1 = ScraperService(
            scrapers = listOf(stubScraper),
            specsCacheFile = tempFile,
            specsCacheTtlMillis = 86_400_000L,
        )

        // Concurrent identical searches deduplicate via singleflight
        val searchResults = (1..4).map { async { service1.search("macbook air m3") } }.awaitAll()
        assertTrue(searchResults.all { it.products.size == 1 })
        assertEquals(1, searchCalls.get())

        // Concurrent identical spec requests deduplicate via singleflight and persist to disk
        val specResults = (1..4).map {
            async {
                service1.fetchSpecifications("https://example.com/mba") {
                    specFetchCalls.incrementAndGet()
                    delay(40)
                    listOf(ProductSpecGroup("Hardware", listOf(ProductSpec("Chip", "Apple M3"))))
                }
            }
        }.awaitAll()
        assertTrue(specResults.all { it.firstOrNull()?.specs?.firstOrNull()?.value == "Apple M3" })
        assertEquals(1, specFetchCalls.get())
        assertTrue(tempFile.exists() && tempFile.length() > 0L)

        // Recreate ScraperService simulating server restart -> disk cache serves immediately with 0 fetches
        val service2 = ScraperService(
            scrapers = listOf(stubScraper),
            specsCacheFile = tempFile,
            specsCacheTtlMillis = 86_400_000L,
        )
        val reloadedSpecs = service2.fetchSpecifications("https://example.com/mba") {
            specFetchCalls.incrementAndGet()
            emptyList()
        }
        assertEquals("Apple M3", reloadedSpecs.first().specs.first().value)
        assertEquals(1, specFetchCalls.get())
    }

    @Test
    fun dazzleParserIgnoresModelNumbersInTitleSpansAndNormalizerFiltersLaptopAccessories() {
        val dazzleLaptopHtml = """
            <div class="group">
              <div class="badges"><span>10%</span></div>
              <a href="/product/asus-rog-strix-g16-g615lp">
                <img src="/_next/image?url=https%3A%2F%2Fdazzle.sgp1.cdn.digitaloceanspaces.com%2Fg615.jpg&amp;w=640" alt="Asus ROG Strix G16 G615LP" />
              </a>
              <div class="text-left">
                <a href="/product/asus-rog-strix-g16-g615lp">
                  <h3 title="Asus ROG Strix G16 G615LP Intel Core Ultra 9 Laptop">
                    <span class="hidden sm:inline">Asus ROG Strix G16 G615LP...</span>
                    <span class="inline sm:hidden">Asus ROG Strix G16 G615LP...</span>
                    <span>In Stock</span>
                  </h3>
                </a>
                <div role="tooltip">Asus ROG Strix G16 G615LP 1504<span>999</span></div>
              </div>
              <a class="flex items-baseline" href="/product/asus-rog-strix-g16-g615lp">
                <span class="font-bold"><svg width="12" height="14"></svg>3,49,990</span>
                <span class="line-through"><svg width="12" height="14"></svg>3,87,900</span>
              </a>
            </div>
        """.trimIndent()
        val parsed = DazzleScraper().parseDocument(Jsoup.parse(dazzleLaptopHtml, "https://dazzle.com.bd"))
        assertEquals(1, parsed.size)
        assertEquals(349990, parsed.first().priceBdt)
        assertEquals(387900, parsed.first().regularPriceBdt)

        assertEquals("Asus", ProductNormalizer.inferBrand("ASUS Vivobook 15-F1504VA Intel Core i7-1355U Laptop"))
        assertEquals(GadgetCategory.ACCESSORIES, ProductNormalizer.inferCategory("Laptop Battery For Toshiba Satellite 1305"))
        assertEquals(GadgetCategory.ACCESSORIES, ProductNormalizer.inferCategory("TEAM VULCAN SO-DIMM DDR4 16GB 2666MHz Laptop RAM"))
        assertEquals(GadgetCategory.ACCESSORIES, ProductNormalizer.inferCategory("ASUS TUF Gaming VG249Q5R 24\" 200Hz FHD Fast IPS Gaming Monitor"))
        assertEquals(GadgetCategory.MICE, ProductNormalizer.inferCategory("Lenovo Legion M200 RGB Wired Black Gaming Mouse"))
        assertEquals(GadgetCategory.KEYBOARDS, ProductNormalizer.inferCategory("Keychron K2 Pro Wireless Mechanical Keyboard"))
        assertEquals(GadgetCategory.ACCESSORIES, ProductNormalizer.inferCategory("SteelSeries QcK Heavy Gaming Mousepad"))
        assertEquals(GadgetCategory.LAPTOPS, ProductNormalizer.inferCategory("ASUS ROG Strix G16 RGB Backlit Keyboard Laptop"))
        assertEquals(GadgetCategory.SMARTPHONES, ProductNormalizer.inferCategory("Oppo A6x Official"))
        assertEquals(GadgetCategory.SMARTPHONES, ProductNormalizer.inferCategory("VIVO Y03 Official"))
        assertEquals(GadgetCategory.SMARTPHONES, ProductNormalizer.inferCategory("Honor Magic 5 Pro"))
        assertEquals(GadgetCategory.SMARTPHONES, ProductNormalizer.inferCategory("Nokia 150 2023"))
        assertEquals(GadgetCategory.SMARTPHONES, ProductNormalizer.inferCategory("iQOO Z11i"))
        assertEquals(GadgetCategory.SMARTPHONES, ProductNormalizer.inferCategory("Motorola Moto G57 Power"))
        assertEquals(GadgetCategory.SMARTPHONES, ProductNormalizer.inferCategory("Infinix Hot 50 Pro Official"))
        assertEquals(GadgetCategory.SMARTPHONES, ProductNormalizer.inferCategory("Tecno SPARK 30 Pro OFFICIAL"))
        assertEquals(GadgetCategory.SMARTPHONES, ProductNormalizer.inferCategory("Poco X7 Pro"))
        assertEquals(GadgetCategory.SMARTPHONES, ProductNormalizer.inferCategory("Nothing CMF Phone 1"))
        assertEquals(GadgetCategory.ACCESSORIES, ProductNormalizer.inferCategory("Green Lion Armor Plus Camera Lens for Galaxy S26 Ultra"))
        assertEquals(GadgetCategory.ACCESSORIES, ProductNormalizer.inferCategory("S Pen for Galaxy S24 Ultra"))
        assertEquals(GadgetCategory.ACCESSORIES, ProductNormalizer.inferCategory("HONOR Choice Handheld Fan"))
        assertEquals(GadgetCategory.NETWORKING, ProductNormalizer.inferCategory("ASUS TUF Gaming BE3600 Dual Band WiFi 7 Gaming Router"))
        assertEquals(GadgetCategory.GAMING, ProductNormalizer.inferCategory("Watch Dogs: Legion for PS4 and PS5"))
        assertEquals(
            GadgetCategory.LAPTOPS,
            ProductNormalizer.inferCategory("Acer Predator Helios Neo 16 Core Ultra 9 32GB DDR5 RAM 16 Inch OLED Gaming Laptop"),
        )
    }

    @Test
    fun snapshotLoaderRemovesCorruptGlitchOffersAndReclassifiesAccessories() {
        val snapshotFile = File.createTempFile("damcompare-snapshot-sanitize-", ".json").apply {
            deleteOnExit()
        }
        snapshotFile.writeText(
            """
            [
              {
                "id": "rog-g615",
                "name": "Asus ROG Strix G16 G615LP Laptop",
                "brand": "Asus",
                "category": "LAPTOPS",
                "variant": "Standard Variant",
                "keySpecs": ["Asus", "Laptops"],
                "offers": [
                  {
                    "shop": {"id": "dazzle", "name": "Dazzle", "tier": "BASHUNDHARA_SHOP", "locationNote": "Bashundhara", "deliveryFeeBdt": 80},
                    "priceBdt": 615,
                    "regularPriceBdt": 387900,
                    "warranty": "SHOP_WARRANTY",
                    "stockStatus": "IN_STOCK",
                    "productUrl": "https://dazzle.com.bd/product/g615",
                    "lastUpdated": "Just now"
                  }
                ]
              },
              {
                "id": "batt-1305",
                "name": "Laptop Battery For Toshiba Satellite 1305",
                "brand": "Laptop",
                "category": "LAPTOPS",
                "variant": "Standard Variant",
                "keySpecs": [],
                "offers": [
                  {
                    "shop": {"id": "potaka_it", "name": "Potaka IT", "tier": "BASHUNDHARA_SHOP", "locationNote": "Bashundhara", "deliveryFeeBdt": 80},
                    "priceBdt": 2100,
                    "warranty": "SHOP_WARRANTY",
                    "stockStatus": "IN_STOCK",
                    "productUrl": "https://potakait.com/batt",
                    "lastUpdated": "Just now"
                  }
                ]
              }
            ]
            """.trimIndent()
        )
        val service = ScraperService(scrapers = emptyList(), catalogSnapshotFile = snapshotFile)
        val catalog = runBlocking { service.search("", GadgetCategory.ALL) }.products
        assertTrue(catalog.none { it.id == "rog-g615" })
        val battery = catalog.first { it.id == "batt-1305" }
        assertEquals(GadgetCategory.ACCESSORIES, battery.category)
    }

    @Test
    fun parseProductSpecificationsSkipsPricingTableAndMergesMultiAccordionGroups() {
        val dazzleHtml = """
            <main>
              <table>
                <tr><th>Storage &amp; RAM</th><th>Color</th><th>Price (Estimated)</th></tr>
                <tr><td>8GB + 128GB</td><td>Jetblack</td><td>BDT 61,499</td></tr>
              </table>
              <table>
                <tr><th>Feature</th><th>Specification</th></tr>
                <tr><td>Display</td><td>6.7-inch Dynamic AMOLED 2X, 120Hz</td></tr>
                <tr><td>Processor</td><td>Exynos 2400 (4nm)</td></tr>
                <tr><td>Battery</td><td>4900 mAh</td></tr>
              </table>
            </main>
        """.trimIndent()
        val dazzleGroups = parseProductSpecificationsDocument(Jsoup.parse(dazzleHtml))
        assertEquals(1, dazzleGroups.size)
        assertEquals(3, dazzleGroups.first().specs.size)
        assertEquals("Display", dazzleGroups.first().specs[0].label)

        val sumashHtml = """
            <div>
              <div><span class="text-base font-semibold">Physical Specification</span></div>
              <div class="is-open accordion-body">
                <div class="accordion-inner"><table>
                  <tr><th>Build</th><td>Glass front, titanium frame</td></tr>
                  <tr><th>Weight</th><td>227 g</td></tr>
                </table></div>
              </div>
              <div><span class="text-base font-semibold">Display</span></div>
              <div class="is-open accordion-body">
                <div class="accordion-inner"><table>
                  <tr><th>Size</th><td>6.9 inches</td></tr>
                  <tr><th>Type</th><td>LTPO Super Retina XDR OLED</td></tr>
                </table></div>
              </div>
              <div><span class="text-base font-semibold">Platform</span></div>
              <div class="is-open accordion-body">
                <div class="accordion-inner"><table>
                  <tr><th>Chipset</th><td>Apple A18 Pro</td></tr>
                </table></div>
              </div>
            </div>
        """.trimIndent()
        val sumashGroups = parseProductSpecificationsDocument(Jsoup.parse(sumashHtml))
        assertEquals(3, sumashGroups.size)
        assertEquals("Physical Specification", sumashGroups[0].groupName)
        assertEquals(2, sumashGroups[0].specs.size)
        assertEquals("Display", sumashGroups[1].groupName)
        assertEquals("Platform", sumashGroups[2].groupName)
    }

    @Test
    fun fetchSpecificationsFallsBackToSecondaryShopAndCachesUnderPrimaryUrl() = runBlocking {
        val requestedUrls = mutableListOf<String>()
        val service = ScraperService(scrapers = emptyList())
        val specs = service.fetchSpecifications(
            productUrl = "https://www.potakait.com/phone-x",
            fallbackUrls = listOf("https://www.applegadgetsbd.com/product/phone-x"),
        ) { url ->
            requestedUrls.add(url)
            if (url.contains("applegadgetsbd.com")) {
                listOf(
                    ProductSpecGroup(
                        groupName = "Specifications",
                        specs = listOf(
                            ProductSpec("Brand", "Apple"),
                            ProductSpec("Display", "6.3 inches OLED"),
                            ProductSpec("Chipset", "A19"),
                            ProductSpec("Memory", "256GB 8GB RAM"),
                        ),
                    )
                )
            } else {
                emptyList()
            }
        }
        assertEquals(4, specs.sumOf { it.specs.size })
        assertEquals(
            listOf("https://www.potakait.com/phone-x", "https://www.applegadgetsbd.com/product/phone-x"),
            requestedUrls,
        )

        // Cached under primaryUrl -> 0 network calls on next open
        val cached = service.fetchSpecifications(productUrl = "https://www.potakait.com/phone-x") {
            requestedUrls.add("unexpected")
            emptyList()
        }
        assertEquals(4, cached.sumOf { it.specs.size })
        assertEquals(2, requestedUrls.size)
    }

    @Test
    fun imageExtractorSkipsWarrantyBadgeAssetsButKeepsOfficialProductPhotos() {
        val sumashHtml = """
            <div>
              <a href="https://www.sumashtech.com/product/iphone-16-pro">
                <figure>
                  <img alt="Warranty" src="/_ipx/w_55&amp;q_100/images/warrenty_badge.webp" />
                  <img alt="iPhone 16 Pro" src="https://sumashtech.sgp1.cdn.digitaloceanspaces.com/card_image/iphone16.webp" />
                </figure>
                <h3>iPhone 16 Pro</h3>
              </a>
              <div><strong>৳163,990</strong></div>
            </div>
        """.trimIndent()
        val parsed = SumashTechScraper().parseDocument(Jsoup.parse(sumashHtml, "https://www.sumashtech.com"))
        assertEquals(1, parsed.size)
        assertEquals(
            "https://sumashtech.sgp1.cdn.digitaloceanspaces.com/card_image/iphone16.webp",
            parsed.first().imageUrl,
        )

        val validOfficialUrl =
            "https://www.startech.com.bd/image/cache/catalog/mobile/apple/iphone-17/iphone-17-mist-blue-official-03-228x228.webp"
        assertTrue(!isBadgeOrDecorationImageUrl(validOfficialUrl, "iPhone 17"))

        val snapshotFile = File.createTempFile("damcompare-badge-clean-", ".json").apply { deleteOnExit() }
        snapshotFile.writeText(
            """
            [
              {
                "id": "iphone-16-pro",
                "name": "iPhone 16 Pro",
                "brand": "Apple",
                "category": "SMARTPHONES",
                "variant": "Standard Variant",
                "keySpecs": [],
                "imageUrl": "https://www.sumashtech.com/_ipx/w_55&q_100/images/warrenty_badge.webp",
                "offers": [
                  {
                    "shop": {"id": "sumash_tech", "name": "Sumash Tech", "tier": "BASHUNDHARA_SHOP", "locationNote": "Bashundhara", "deliveryFeeBdt": 70},
                    "priceBdt": 163990,
                    "warranty": "OFFICIAL",
                    "stockStatus": "IN_STOCK",
                    "productUrl": "https://www.sumashtech.com/product/iphone-16-pro",
                    "lastUpdated": "Just now"
                  }
                ]
              }
            ]
            """.trimIndent()
        )
        val service = ScraperService(scrapers = emptyList(), catalogSnapshotFile = snapshotFile)
        val products = runBlocking { service.search("", GadgetCategory.ALL) }.products
        assertEquals(1, products.size)
        assertNull(products.first().imageUrl)
    }

    @Test
    fun canonicalKeyPreservesHardwareTiersAndFindProductsByIdsReturnsExactMatches() = runBlocking {
        val rtx4050Key = ProductNormalizer.canonicalKey(
            "ASUS TUF Gaming F16 FX608JHI Core i5 13th Gen RTX 4050 16GB 512GB"
        )
        val rtx5050Key = ProductNormalizer.canonicalKey(
            "ASUS TUF Gaming F16 FX608JHI Core i7 14th Gen RTX 5050 16GB 512GB"
        )
        assertTrue(rtx4050Key != rtx5050Key, "Expected distinct canonical keys for i5/RTX4050 vs i7/RTX5050")

        val shop = ShopInfo("s1", "Shop", ShopTier.TECH_SPECIALIST, "Dhaka", 80)
        val stub = object : ShopScraper {
            override val shopInfo = shop
            override suspend fun search(query: String): List<ScrapedListing> = emptyList()
            override suspend fun discoverCategoryUrls(): List<String> = listOf("https://example.com/laptops")
            override suspend fun scrapeCategory(url: String): List<ScrapedListing> = listOf(
                ScrapedListing(shop, "Lenovo LOQ RTX 4050 Laptop", 115000, productUrl = "https://example.com/loq4050"),
                ScrapedListing(shop, "Mac Mini M4 16GB 256GB", 78000, productUrl = "https://example.com/m4"),
            )
        }
        val service = ScraperService(scrapers = listOf(stub))
        val syncJob = kotlinx.coroutines.Job()
        service.startBackgroundCatalogSync(kotlinx.coroutines.CoroutineScope(coroutineContext + syncJob), refreshIntervalMillis = 60_000L)
        var attempts = 0
        while (service.catalogStats().first < 2 && attempts < 40) {
            delay(20)
            attempts++
        }
        syncJob.cancel()

        val all = service.search("", GadgetCategory.ALL).products
        val targetId = all.first { it.name.contains("Mac Mini") }.id
        val found = service.findProductsByIds(listOf(targetId, "non-existent"))
        assertEquals(listOf(targetId), found.map { it.id })
    }

    @Test
    fun parsesKryRioMotionViewAndGadgetMonkeyListings() {
        val kryJson = """
            {
              "success": true,
              "data": [
                {
                  "id": 243,
                  "productName": "iPhone 15 Plus Official",
                  "productLink": "iphone-15-plus-official",
                  "ProductImage": [{"imageUrl": "https://images.kryinternational.com/uploads/iphone-15-plus.jpg"}],
                  "VariationProduct": [
                    {"price": 179999, "discountPrice": 64000, "ram": "6", "rom": "128", "isPreOrder": false}
                  ]
                }
              ]
            }
        """.trimIndent()
        val kryParsed = KryInternationalScraper().parseJsonResponse(kryJson)
        assertEquals(1, kryParsed.size)
        assertEquals(115999, kryParsed.first().priceBdt)
        assertEquals(179999, kryParsed.first().regularPriceBdt)
        assertEquals("https://kryinternational.com/products/iphone-15-plus-official", kryParsed.first().productUrl)

        val rioHtml = """
            <div class="product-item">
              <div class="product style-2">
                <figure class="product-media">
                  <a href="https://riointernational.com.bd/product/honor-200-5g">
                    <img src="https://riointernational.com.bd/assets/img/product-load.gif"
                         data-src="https://app-area.riointernational.com.bd/productImages/honor.png"
                         alt="Honor 200 5G" />
                  </a>
                </figure>
                <div class="product-details">
                  <p class="product-name"><a href="https://riointernational.com.bd/product/honor-200-5g">Honor 200 5G</a></p>
                  <div class="product-price">
                    <ins class="new-price">৳31,499</ins>
                    <input type="hidden" id="product_discount_price" value="31499">
                    <input type="hidden" id="product_price" value="38000">
                  </div>
                </div>
              </div>
            </div>
        """.trimIndent()
        val rioParsed = RioInternationalScraper().parseDocument(Jsoup.parse(rioHtml, "https://riointernational.com.bd"))
        assertEquals(1, rioParsed.size)
        assertEquals(31499, rioParsed.first().priceBdt)
        assertEquals(38000, rioParsed.first().regularPriceBdt)
        assertEquals("https://app-area.riointernational.com.bd/productImages/honor.png", rioParsed.first().imageUrl)

        val mvHtml = """
            <div class="group relative flex h-full flex-col rounded-md border bg-white p-2.5 shadow-sm">
              <a href="/product/imiki-muse-1-smart-watch">
                <img src="/_next/image?url=https%3A%2F%2Fmotionview.s3.amazonaws.com%2Fmuse.webp&w=1080&q=75" alt="IMIKI Muse-1"/>
                <p title="IMIKI Muse-1 Smart Watch for Women">IMIKI Muse-1 Smart Watch</p>
              </a>
              <div>
                <span class="text-sm font-bold">৳ <!-- -->4,499</span>
                <span class="text-xs line-through">৳ <!-- -->4,999</span>
              </div>
            </div>
        """.trimIndent()
        val mvParsed = MotionViewScraper().parseDocument(Jsoup.parse(mvHtml, "https://motionview.com.bd"))
        assertEquals(1, mvParsed.size)
        assertEquals("IMIKI Muse-1 Smart Watch for Women", mvParsed.first().title)
        assertEquals(4499, mvParsed.first().priceBdt)
        assertEquals(4999, mvParsed.first().regularPriceBdt)
        assertEquals("https://motionview.s3.amazonaws.com/muse.webp", mvParsed.first().imageUrl)

        val gmHtml = """
            <div class="sf-product-card sf-skeleton-card"></div>
            <div class="group/card sf-brand-card sf-product-card">
              <div class="sf-product-card-media">
                <a href="https://gadgetmonkeybd.com/p/keychron-k2-pro">
                  <img src="/storage/media/k2.jpg" alt="Keychron K2 Pro"/>
                </a>
              </div>
              <div class="sf-product-card-body">
                <a href="https://gadgetmonkeybd.com/p/keychron-k2-pro">
                  <h3 class="sf-product-card-title">Keychron K2 Pro Mechanical Keyboard</h3>
                </a>
                <div class="sf-product-card-price">
                  <span class="text-sm font-semibold">৳11,500 </span>
                </div>
              </div>
            </div>
        """.trimIndent()
        val gmParsed = GadgetMonkeyBdScraper().parseDocument(Jsoup.parse(gmHtml, "https://gadgetmonkeybd.com"))
        assertEquals(1, gmParsed.size)
        assertEquals(11500, gmParsed.first().priceBdt)
        assertEquals("https://gadgetmonkeybd.com/storage/media/k2.jpg", gmParsed.first().imageUrl)
    }
}
