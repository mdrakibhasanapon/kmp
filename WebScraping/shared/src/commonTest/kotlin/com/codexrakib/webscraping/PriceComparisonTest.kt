package com.codexrakib.webscraping

import com.codexrakib.webscraping.data.MockBdGadgetPriceRepository
import com.codexrakib.webscraping.model.GadgetCategory
import com.codexrakib.webscraping.model.GadgetProduct
import com.codexrakib.webscraping.model.ShopInfo
import com.codexrakib.webscraping.model.ShopOffer
import com.codexrakib.webscraping.model.ShopTier
import com.codexrakib.webscraping.model.SortOption
import com.codexrakib.webscraping.model.StockStatus
import com.codexrakib.webscraping.model.WarrantyType
import com.codexrakib.webscraping.model.formatBdt
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PriceComparisonTest {

    private val cheapOutOfStockShop = ShopInfo("s1", "Shop A", ShopTier.MARKETPLACE, "Online", 100)
    private val lowestInStockShop = ShopInfo("s2", "Shop B", ShopTier.BASHUNDHARA_SHOP, "Bashundhara", 150)
    private val lowestTotalShop = ShopInfo("s3", "Shop C", ShopTier.TECH_SPECIALIST, "Multiplan", 0)
    private val expensiveShop = ShopInfo("s4", "Shop D", ShopTier.BASHUNDHARA_SHOP, "Official", 0)

    private val sampleProduct = GadgetProduct(
        id = "sample-watch",
        name = "Sample Watch",
        brand = "BrandX",
        category = GadgetCategory.SMARTWATCHES,
        variant = "44mm",
        keySpecs = listOf("AMOLED", "GPS"),
        offers = listOf(
            ShopOffer(cheapOutOfStockShop, 20000, null, WarrantyType.OFFICIAL, StockStatus.OUT_OF_STOCK, "https://a.test", "1h"),
            ShopOffer(lowestInStockShop, 24950, 26000, WarrantyType.SHOP_WARRANTY, StockStatus.IN_STOCK, "https://b.test", "10m"),
            ShopOffer(lowestTotalShop, 25000, null, WarrantyType.OFFICIAL, StockStatus.IN_STOCK, "https://c.test", "5m"),
            ShopOffer(expensiveShop, 29000, 31000, WarrantyType.OFFICIAL, StockStatus.IN_STOCK, "https://d.test", "20m"),
        ),
    )

    @Test
    fun formatBdtUsesBangladeshiGrouping() {
        assertEquals("৳500", formatBdt(500))
        assertEquals("৳1,500", formatBdt(1500))
        assertEquals("৳49,500", formatBdt(49500))
        assertEquals("৳1,45,000", formatBdt(145000))
        assertEquals("৳12,34,567", formatBdt(1234567))
    }

    @Test
    fun lowestAvailableOfferSkipsOutOfStockAndRespectsDeliveryToggle() {
        val lowestBase = sampleProduct.lowestAvailableOffer(includeDelivery = false)
        assertNotNull(lowestBase)
        assertEquals("s2", lowestBase.shop.id)
        assertEquals(24950, lowestBase.priceBdt)

        val lowestWithDelivery = sampleProduct.lowestAvailableOffer(includeDelivery = true)
        assertNotNull(lowestWithDelivery)
        assertEquals("s3", lowestWithDelivery.shop.id)
        assertEquals(25000, lowestWithDelivery.totalWithDeliveryBdt)
    }

    @Test
    fun sortedOffersPutInStockBeforeOutOfStock() {
        val sorted = sampleProduct.sortedOffersForComparison(includeDelivery = false)
        assertEquals(listOf("s2", "s3", "s4", "s1"), sorted.map { it.shop.id })
    }

    @Test
    fun maxSavingsComputesDifferenceBetweenHighestAndLowestAvailable() {
        assertEquals(4050, sampleProduct.maxSavingsBdt(includeDelivery = false))
        assertEquals(4000, sampleProduct.maxSavingsBdt(includeDelivery = true))
    }

    @Test
    fun mockRepositoryFiltersByCategoryAndQuery() {
        val repo = MockBdGadgetPriceRepository()
        val trackedShops = repo.getTrackedShops()
        assertTrue(trackedShops.any { it.name == "Star Tech" })
        assertTrue(trackedShops.any { it.name == "Sumash Tech" })
        assertTrue(trackedShops.any { it.name == "Daraz Mall" })

        val results = runImmediate {
            repo.searchProducts(
                query = "watch",
                category = GadgetCategory.SMARTWATCHES,
                onlyInStock = true,
                sortOption = SortOption.LOWEST_PRICE,
                includeDelivery = false,
            )
        }
        assertTrue(results.isNotEmpty())
        assertTrue(results.all { it.category == GadgetCategory.SMARTWATCHES })
        assertTrue(results.all { product -> product.offers.all { it.stockStatus == StockStatus.IN_STOCK } })
    }

    @Test
    fun cartSummaryComputesMultiShopLowestTotalAndSavings() {
        val repo = MockBdGadgetPriceRepository()
        val products = runImmediate { repo.getAllProducts() }
        val summary = com.codexrakib.webscraping.ui.computeCartSummary(
            allProducts = products,
            cartQuantities = mapOf(
                "jbl-flip-6" to 2,
                "tplink-archer-ax55" to 1,
            ),
            includeDelivery = false,
        )
        assertEquals(3, summary.totalItemCount)
        assertEquals(2, summary.items.size)
        // JBL Flip 6 lowest: 10800 * 2 = 21600; TP-Link lowest: 5650 * 1 = 5650 => 27250
        assertEquals(27250, summary.totalLowestPriceBdt)
        assertEquals("৳27,250", summary.totalLowestPriceText)
        assertEquals(2, summary.uniqueBestShopCount)
    }

    @Test
    fun userDataCodecRoundTripsSavedAndCartSafely() {
        val savedIds = setOf("iphone-16-pro-256", "jbl-flip-6")
        val encodedSaved = com.codexrakib.webscraping.data.UserDataCodec.encodeSavedIds(savedIds)
        assertEquals(savedIds, com.codexrakib.webscraping.data.UserDataCodec.decodeSavedIds(encodedSaved))
        assertTrue(com.codexrakib.webscraping.data.UserDataCodec.decodeSavedIds("").isEmpty())

        val cart = mapOf("iphone-16-pro-256" to 2, "tplink-archer-ax55" to 3)
        val encodedCart = com.codexrakib.webscraping.data.UserDataCodec.encodeCartQuantities(cart)
        assertEquals(cart, com.codexrakib.webscraping.data.UserDataCodec.decodeCartQuantities(encodedCart))
        // Ignores malformed lines and non-positive quantities
        val dirtyCart = "iphone-16-pro-256=2\nbad_line\njbl-flip-6=0\nanother=-3\n"
        assertEquals(
            mapOf("iphone-16-pro-256" to 2),
            com.codexrakib.webscraping.data.UserDataCodec.decodeCartQuantities(dirtyCart),
        )
    }

    @Test
    fun addToCartOnlyAddsOnceWhenTriggeredRepeatedly() {
        val store = com.codexrakib.webscraping.data.InMemoryUserDataStore()
        val viewModel = com.codexrakib.webscraping.ui.PriceCompareViewModel(
            userDataStore = store,
            scopeOverride = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined),
        )
        viewModel.onAddToCart("jbl-flip-6")
        viewModel.onAddToCart("jbl-flip-6")
        viewModel.onAddToCart("jbl-flip-6")
        assertEquals(1, viewModel.uiState.value.cartQuantities["jbl-flip-6"])
        assertEquals(mapOf("jbl-flip-6" to 1), store.loadCartQuantities())
    }

    @Test
    fun toggleCartAddsOnFirstClickAndRemovesOnSecondClick() {
        val store = com.codexrakib.webscraping.data.InMemoryUserDataStore()
        val viewModel = com.codexrakib.webscraping.ui.PriceCompareViewModel(
            userDataStore = store,
            scopeOverride = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined),
        )
        viewModel.onToggleCart("jbl-flip-6")
        assertEquals(1, viewModel.uiState.value.cartQuantities["jbl-flip-6"])
        assertEquals(mapOf("jbl-flip-6" to 1), store.loadCartQuantities())

        viewModel.onToggleCart("jbl-flip-6")
        assertTrue("jbl-flip-6" !in viewModel.uiState.value.cartQuantities)
        assertTrue(store.loadCartQuantities().isEmpty())
    }

    @Test
    fun repositoryFiltersByShopTierAndOfficialWarranty() {
        val repo = MockBdGadgetPriceRepository()
        val bashundharaOnly = runImmediate {
            repo.searchProducts(
                query = "",
                category = GadgetCategory.ALL,
                onlyInStock = true,
                sortOption = SortOption.LOWEST_PRICE,
                includeDelivery = false,
                selectedShopTier = ShopTier.BASHUNDHARA_SHOP,
                onlyOfficialWarranty = true,
            )
        }
        assertTrue(bashundharaOnly.isNotEmpty())
        assertTrue(
            bashundharaOnly.all { product ->
                product.offers.all {
                    it.shop.tier == ShopTier.BASHUNDHARA_SHOP &&
                        it.warranty == WarrantyType.OFFICIAL &&
                        it.stockStatus == StockStatus.IN_STOCK
                }
            }
        )
    }

    @Test
    fun demoCatalogIncludesThirtyDayPriceHistoryAndSingleShopBundle() {
        val repo = MockBdGadgetPriceRepository()
        val products = runImmediate { repo.getAllProducts() }
        assertTrue(
            products.all { product ->
                val history = product.priceHistory
                history != null &&
                    history.thirtyDayLowBdt <= history.thirtyDayAvgBdt &&
                    history.thirtyDayAvgBdt <= history.thirtyDayHighBdt &&
                    history.recentPoints.size == 6
            }
        )

        // Both iPhone 16 Pro & Apple Watch Series 10 are carried by Apple Gadgets & Dazzle
        val summary = com.codexrakib.webscraping.ui.computeCartSummary(
            allProducts = products,
            cartQuantities = mapOf(
                "iphone-16-pro-256" to 1,
                "apple-watch-s10-46" to 1,
            ),
            includeDelivery = true,
        )
        assertNotNull(summary.bestSingleShopBundle)
    }

    @Test
    fun viewModelHandlesRepositoryFailureAndRecoversOnRetry() {
        var shouldFail = true
        val delegate = MockBdGadgetPriceRepository()
        val flakyRepo = object : com.codexrakib.webscraping.data.PriceRepository {
            override suspend fun searchProducts(
                query: String,
                category: GadgetCategory,
                onlyInStock: Boolean,
                sortOption: SortOption,
                includeDelivery: Boolean,
                selectedShopTier: ShopTier?,
                onlyOfficialWarranty: Boolean,
            ): List<GadgetProduct> {
                if (shouldFail) throw IllegalStateException("Network timeout")
                return delegate.searchProducts(
                    query, category, onlyInStock, sortOption, includeDelivery, selectedShopTier, onlyOfficialWarranty
                )
            }

            override suspend fun getAllProducts(): List<GadgetProduct> = delegate.getAllProducts()
            override suspend fun getProductById(id: String): GadgetProduct? = delegate.getProductById(id)
            override fun getTrackedShops(): List<ShopInfo> = delegate.getTrackedShops()
        }

        val viewModel = com.codexrakib.webscraping.ui.PriceCompareViewModel(
            repository = flakyRepo,
            scopeOverride = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined),
        )
        assertEquals("Network timeout", viewModel.uiState.value.errorMessage)
        assertTrue(viewModel.uiState.value.cardModels.isEmpty())

        shouldFail = false
        viewModel.onRetry()
        assertEquals(null, viewModel.uiState.value.errorMessage)
        assertTrue(viewModel.uiState.value.cardModels.isNotEmpty())
    }

    @Test
    fun everyGadgetCategoryHasAtLeastOneProductInDemoCatalog() {
        val repo = MockBdGadgetPriceRepository()
        GadgetCategory.entries
            .filter { it != GadgetCategory.ALL }
            .forEach { category ->
                val items = runImmediate {
                    repo.searchProducts(
                        query = "",
                        category = category,
                        onlyInStock = false,
                        sortOption = SortOption.LOWEST_PRICE,
                        includeDelivery = false,
                    )
                }
                assertTrue(items.isNotEmpty(), "Expected at least one product for category ${category.label}")
                assertTrue(
                    items.all { it.specifications.isNotEmpty() && it.specifications.all { g -> g.specs.isNotEmpty() } },
                    "Expected full specifications for products in category ${category.label}",
                )
            }
    }

    @Test
    fun userDataCodecRoundTripsRecentSearchesTargetsAndThemePreference() {
        val recent = listOf("iPhone 16", "Apple Watch", "Sony XM5")
        val encodedRecent = com.codexrakib.webscraping.data.UserDataCodec.encodeRecentSearches(recent)
        assertEquals(recent, com.codexrakib.webscraping.data.UserDataCodec.decodeRecentSearches(encodedRecent))
        assertTrue(com.codexrakib.webscraping.data.UserDataCodec.decodeRecentSearches("").isEmpty())

        val targets = mapOf("iphone-16-pro-256" to 140000, "jbl-flip-6" to 9500)
        val encodedTargets = com.codexrakib.webscraping.data.UserDataCodec.encodeIntMap(targets)
        assertEquals(targets, com.codexrakib.webscraping.data.UserDataCodec.decodeIntMap(encodedTargets))

        assertEquals(
            com.codexrakib.webscraping.ui.ThemePreference.DARK,
            com.codexrakib.webscraping.data.UserDataCodec.decodeThemePreference(
                com.codexrakib.webscraping.data.UserDataCodec.encodeThemePreference(
                    com.codexrakib.webscraping.ui.ThemePreference.DARK
                )
            ),
        )
        assertEquals(
            com.codexrakib.webscraping.ui.ThemePreference.LIGHT,
            com.codexrakib.webscraping.data.UserDataCodec.decodeThemePreference("INVALID"),
        )
        assertEquals(
            com.codexrakib.webscraping.ui.ThemePreference.LIGHT,
            com.codexrakib.webscraping.data.UserDataCodec.decodeThemePreference("SYSTEM"),
        )
    }

    @Test
    fun viewModelPersistsThemeRecentSearchesTargetsAndComparePair() {
        val store = com.codexrakib.webscraping.data.InMemoryUserDataStore()
        val viewModel = com.codexrakib.webscraping.ui.PriceCompareViewModel(
            userDataStore = store,
            scopeOverride = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined),
        )

        // Theme toggles LIGHT -> DARK -> LIGHT and persists
        assertEquals(com.codexrakib.webscraping.ui.ThemePreference.LIGHT, viewModel.uiState.value.themePreference)
        viewModel.onCycleThemePreference()
        assertEquals(com.codexrakib.webscraping.ui.ThemePreference.DARK, viewModel.uiState.value.themePreference)
        assertEquals(com.codexrakib.webscraping.ui.ThemePreference.DARK, store.loadThemePreference())
        viewModel.onCycleThemePreference()
        assertEquals(com.codexrakib.webscraping.ui.ThemePreference.LIGHT, viewModel.uiState.value.themePreference)
        assertEquals(com.codexrakib.webscraping.ui.ThemePreference.LIGHT, store.loadThemePreference())

        // Recent search deduplicates and orders newest-first
        viewModel.onSubmitSearch("jbl")
        viewModel.onApplyQuickSearch("iphone")
        viewModel.onSubmitSearch("JBL")
        assertEquals(listOf("JBL", "iphone"), viewModel.uiState.value.recentSearches)
        assertEquals(listOf("JBL", "iphone"), store.loadRecentSearches())
        viewModel.onClearRecentSearches()
        assertTrue(viewModel.uiState.value.recentSearches.isEmpty())

        // Reset filter to all products before testing target price alert on jbl-flip-6
        viewModel.onSearchQueryChange("")
        val jblProduct = viewModel.uiState.value.products.first { it.id == "jbl-flip-6" }
        val currentLowest = jblProduct.lowestAvailableOffer(includeDelivery = false)?.priceBdt
        assertNotNull(currentLowest)
        viewModel.onSetTargetPrice("jbl-flip-6", currentLowest)
        val updatedCard = viewModel.uiState.value.cardModels.first { it.id == "jbl-flip-6" }
        assertEquals(currentLowest, updatedCard.targetPriceBdt)
        assertTrue(updatedCard.isTargetMet)
        assertEquals(currentLowest, store.loadTargetPrices()["jbl-flip-6"])

        // Side-by-side compare caps selection at 2 products and opens COMPARE tab
        viewModel.onToggleCompareProduct("iphone-16-pro-256")
        viewModel.onToggleCompareProduct("jbl-flip-6")
        viewModel.onToggleCompareProduct("tplink-archer-ax55")
        assertEquals(listOf("jbl-flip-6", "tplink-archer-ax55"), viewModel.uiState.value.compareIds)
        viewModel.onSwapCompareProducts()
        assertEquals(listOf("tplink-archer-ax55", "jbl-flip-6"), viewModel.uiState.value.compareIds)
        viewModel.onOpenSideBySideCompare()
        assertEquals(com.codexrakib.webscraping.ui.AppTab.COMPARE, viewModel.uiState.value.activeAppTab)
        viewModel.onSelectComparePair("iphone-16-pro-256", "jbl-flip-6")
        assertEquals(listOf("iphone-16-pro-256", "jbl-flip-6"), viewModel.uiState.value.compareIds)
    }

    @Test
    fun comparePickerSearchFiltersByQueryAndCategory() {
        val repo = MockBdGadgetPriceRepository()
        val products = runImmediate { repo.getAllProducts() }

        val sonyMatches = com.codexrakib.webscraping.ui.filterComparePickerProducts(
            allProducts = products,
            selectedCategory = GadgetCategory.ALL,
            query = "Sony",
        )
        assertTrue(sonyMatches.isNotEmpty())
        assertTrue(sonyMatches.all { it.brand.contains("Sony", ignoreCase = true) || it.name.contains("Sony", ignoreCase = true) })

        val phoneMatches = com.codexrakib.webscraping.ui.filterComparePickerProducts(
            allProducts = products,
            selectedCategory = GadgetCategory.SMARTPHONES,
            query = "iphone",
        )
        assertTrue(phoneMatches.isNotEmpty())
        assertTrue(phoneMatches.all { it.category == GadgetCategory.SMARTPHONES })

        val emptyMatches = com.codexrakib.webscraping.ui.filterComparePickerProducts(
            allProducts = products,
            selectedCategory = GadgetCategory.SMARTWATCHES,
            query = "Router",
        )
        assertTrue(emptyMatches.isEmpty())
    }

    @Test
    fun remoteSearchResponseRoundTripsJsonSafely() {
        val repo = MockBdGadgetPriceRepository()
        val products = runImmediate { repo.getAllProducts() }.take(2)
        val shops = repo.getTrackedShops()
        val payload = com.codexrakib.webscraping.model.RemoteSearchResponse(
            products = products,
            shops = shops,
            warnings = listOf("Sample warning"),
        )
        val encoded = com.codexrakib.webscraping.data.ScraperJson.encodeToString(
            com.codexrakib.webscraping.model.RemoteSearchResponse.serializer(),
            payload,
        )
        val decoded = com.codexrakib.webscraping.data.ScraperJson.decodeFromString(
            com.codexrakib.webscraping.model.RemoteSearchResponse.serializer(),
            encoded,
        )
        assertEquals(products.size, decoded.products.size)
        assertEquals(products.first().id, decoded.products.first().id)
        assertEquals(shops.size, decoded.shops.size)
        assertEquals(listOf("Sample warning"), decoded.warnings)
    }

    @Test
    fun offlineNetworkShowsNoInternetAndRecoversWhenBackOnline() {
        var online = false
        val delegate = MockBdGadgetPriceRepository()
        val networkStatus = com.codexrakib.webscraping.data.NetworkStatusProvider { online }
        val offlineAwareRepo = object : com.codexrakib.webscraping.data.PriceRepository {
            override suspend fun searchProducts(
                query: String,
                category: GadgetCategory,
                onlyInStock: Boolean,
                sortOption: SortOption,
                includeDelivery: Boolean,
                selectedShopTier: ShopTier?,
                onlyOfficialWarranty: Boolean,
            ): List<GadgetProduct> {
                if (!networkStatus.isOnline()) throw com.codexrakib.webscraping.data.NoInternetException()
                return delegate.searchProducts(
                    query, category, onlyInStock, sortOption, includeDelivery, selectedShopTier, onlyOfficialWarranty
                )
            }

            override suspend fun getAllProducts(): List<GadgetProduct> {
                if (!networkStatus.isOnline()) throw com.codexrakib.webscraping.data.NoInternetException()
                return delegate.getAllProducts()
            }

            override suspend fun getProductById(id: String): GadgetProduct? = delegate.getProductById(id)
            override fun getTrackedShops(): List<ShopInfo> = delegate.getTrackedShops()
        }

        val viewModel = com.codexrakib.webscraping.ui.PriceCompareViewModel(
            repository = offlineAwareRepo,
            scopeOverride = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined),
            networkStatusProvider = networkStatus,
        )

        assertTrue(viewModel.uiState.value.isOffline)
        assertTrue(viewModel.uiState.value.errorMessage?.contains("No Internet", ignoreCase = true) == true)
        assertTrue(viewModel.uiState.value.cardModels.isEmpty())

        online = true
        viewModel.onNetworkAvailabilityChanged(true)
        assertEquals(false, viewModel.uiState.value.isOffline)
        assertEquals(null, viewModel.uiState.value.errorMessage)
        assertTrue(viewModel.uiState.value.cardModels.isNotEmpty())
    }

    @Test
    fun featuredSortPrioritizesPhonesAndLaptopsFirstAndIncludesMultipleLaptops() {
        val repo = MockBdGadgetPriceRepository()
        val homeResults = runImmediate {
            repo.searchProducts(
                query = "",
                category = GadgetCategory.ALL,
                onlyInStock = false,
                sortOption = SortOption.FEATURED,
                includeDelivery = false,
            )
        }
        val firstNonPhoneOrLaptopIndex = homeResults.indexOfFirst {
            it.category != GadgetCategory.SMARTPHONES && it.category != GadgetCategory.LAPTOPS
        }
        val phoneAndLaptopCount = homeResults.count {
            it.category == GadgetCategory.SMARTPHONES || it.category == GadgetCategory.LAPTOPS
        }
        assertTrue(phoneAndLaptopCount > 0)
        assertEquals(phoneAndLaptopCount, firstNonPhoneOrLaptopIndex)

        val laptops = homeResults.filter { it.category == GadgetCategory.LAPTOPS }
        assertTrue(laptops.size >= 3)

        val laptopSearch = runImmediate {
            repo.searchProducts(
                query = "laptop",
                category = GadgetCategory.ALL,
                onlyInStock = false,
                sortOption = SortOption.FEATURED,
                includeDelivery = false,
            )
        }
        assertTrue(laptopSearch.any { it.id == "macbook-air-m3-13" })
    }

    @Test
    fun multiWordAndSpaceInsensitiveSearchMatchesAcrossFields() {
        val repo = MockBdGadgetPriceRepository()
        val products = runImmediate { repo.getAllProducts() }

        val sonyXm5 = com.codexrakib.webscraping.data.filterAndSortProducts(
            catalog = products,
            query = "sony xm5",
            category = GadgetCategory.ALL,
            onlyInStock = false,
            sortOption = SortOption.FEATURED,
            includeDelivery = false,
        )
        assertTrue(sonyXm5.any { it.id == "sony-wh-1000xm5" })

        val macbookM3 = com.codexrakib.webscraping.data.filterAndSortProducts(
            catalog = products,
            query = "macbook m3",
            category = GadgetCategory.ALL,
            onlyInStock = false,
            sortOption = SortOption.FEATURED,
            includeDelivery = false,
        )
        assertTrue(macbookM3.any { it.id == "macbook-air-m3-13" })

        val compactIphone = com.codexrakib.webscraping.data.filterAndSortProducts(
            catalog = products,
            query = "iphone16",
            category = GadgetCategory.ALL,
            onlyInStock = false,
            sortOption = SortOption.FEATURED,
            includeDelivery = false,
        )
        assertTrue(compactIphone.any { it.id == "iphone-16-pro-256" })

        val pickerSonyXm5 = com.codexrakib.webscraping.ui.filterComparePickerProducts(
            allProducts = products,
            selectedCategory = GadgetCategory.ALL,
            query = "sony xm5",
        )
        assertTrue(pickerSonyXm5.any { it.id == "sony-wh-1000xm5" })
    }

    @Test
    fun cancelledSearchDoesNotTriggerOfflineStateAndSubmitSearchesImmediately() {
        val delegate = MockBdGadgetPriceRepository()
        val queriesSeen = mutableListOf<String>()
        val remoteLikeRepo = object : com.codexrakib.webscraping.data.PriceRepository {
            override val usesNetworkDebounce: Boolean = true
            override suspend fun searchProducts(
                query: String,
                category: GadgetCategory,
                onlyInStock: Boolean,
                sortOption: SortOption,
                includeDelivery: Boolean,
                selectedShopTier: ShopTier?,
                onlyOfficialWarranty: Boolean,
            ): List<GadgetProduct> {
                queriesSeen.add(query)
                if (query == "ip") {
                    throw kotlinx.coroutines.CancellationException("Cancelled by newer search")
                }
                return delegate.searchProducts(
                    query, category, onlyInStock, sortOption, includeDelivery, selectedShopTier, onlyOfficialWarranty
                )
            }

            override suspend fun getAllProducts(): List<GadgetProduct> = delegate.getAllProducts()
            override suspend fun getProductById(id: String): GadgetProduct? = delegate.getProductById(id)
            override fun getTrackedShops(): List<ShopInfo> = delegate.getTrackedShops()
        }

        val viewModel = com.codexrakib.webscraping.ui.PriceCompareViewModel(
            repository = remoteLikeRepo,
            scopeOverride = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined),
        )

        viewModel.onSubmitSearch("ip")
        assertEquals(false, viewModel.uiState.value.isOffline)
        assertEquals(null, viewModel.uiState.value.errorMessage)

        viewModel.onSubmitSearch("sony xm5")
        assertTrue(queriesSeen.contains("sony xm5"))
        assertTrue(viewModel.uiState.value.cardModels.any { it.id == "sony-wh-1000xm5" })
        assertEquals(false, viewModel.uiState.value.isSearching)
    }

    @Test
    fun categoryAttributeFiltersWorkForLaptopsPhonesAndResetOnCategorySwitch() {
        val repo = MockBdGadgetPriceRepository()
        val products = runImmediate { repo.getAllProducts() }

        // Every category produces dedicated attribute filter groups
        GadgetCategory.entries.forEach { category ->
            val groups = com.codexrakib.webscraping.data.buildCategoryFilterGroups(category, products)
            assertTrue(groups.isNotEmpty(), "Expected filter groups for ${category.label}")
        }

        val laptopGroups = com.codexrakib.webscraping.data.buildCategoryFilterGroups(GadgetCategory.LAPTOPS, products)
        assertEquals(
            listOf(
                com.codexrakib.webscraping.data.AttributeFilterKey.BRAND,
                com.codexrakib.webscraping.data.AttributeFilterKey.RAM,
                com.codexrakib.webscraping.data.AttributeFilterKey.STORAGE,
                com.codexrakib.webscraping.data.AttributeFilterKey.PROCESSOR,
                com.codexrakib.webscraping.data.AttributeFilterKey.OS,
                com.codexrakib.webscraping.data.AttributeFilterKey.VARIANTS,
            ),
            laptopGroups.map { it.key },
        )

        val laptops = products.filter { it.category == GadgetCategory.LAPTOPS }
        val macOnly = com.codexrakib.webscraping.data.filterProductsByAttributes(
            laptops,
            mapOf(com.codexrakib.webscraping.data.AttributeFilterKey.OS to setOf("Mac")),
        )
        assertEquals(listOf("macbook-air-m3-13"), macOnly.map { it.id })

        val windowsSsd512 = com.codexrakib.webscraping.data.filterProductsByAttributes(
            laptops,
            mapOf(
                com.codexrakib.webscraping.data.AttributeFilterKey.OS to setOf("Windows"),
                com.codexrakib.webscraping.data.AttributeFilterKey.STORAGE to setOf("512GB"),
            ),
        )
        assertEquals(
            setOf("asus-vivobook-15-x1504za", "lenovo-ideapad-slim-3-15"),
            windowsSsd512.map { it.id }.toSet(),
        )

        val ram16 = com.codexrakib.webscraping.data.filterProductsByAttributes(
            laptops,
            mapOf(com.codexrakib.webscraping.data.AttributeFilterKey.RAM to setOf("16GB")),
        )
        assertTrue(ram16.any { it.id == "macbook-air-m3-13" })
        assertTrue(ram16.any { it.id == "lenovo-ideapad-slim-3-15" })
        assertTrue(ram16.none { it.id == "asus-vivobook-15-x1504za" })

        val viewModel = com.codexrakib.webscraping.ui.PriceCompareViewModel(
            repository = repo,
            scopeOverride = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined),
        )
        viewModel.onCategorySelected(GadgetCategory.LAPTOPS)
        viewModel.onToggleAttributeFilter(com.codexrakib.webscraping.data.AttributeFilterKey.OS, "Mac")
        assertEquals(listOf("macbook-air-m3-13"), viewModel.uiState.value.products.map { it.id })

        // Switching category clears previous category-specific attribute selections
        viewModel.onCategorySelected(GadgetCategory.SMARTPHONES)
        assertTrue(viewModel.uiState.value.selectedAttributeFilters.isEmpty())
        assertTrue(viewModel.uiState.value.products.isNotEmpty())

        // Price range filtering works cleanly across products
        viewModel.onCategorySelected(GadgetCategory.LAPTOPS)
        viewModel.onApplyPriceRange(minBdt = 60000, maxBdt = 75000)
        assertTrue(viewModel.uiState.value.products.isNotEmpty())
        assertTrue(
            viewModel.uiState.value.products.all { product ->
                val price = product.lowestAvailableOffer(false)?.priceBdt ?: 0
                price in 60000..75000
            }
        )
    }

    @Test
    fun webImageProxyUrlEncodesShopImageUrlsSafely() {
        val proxied = com.codexrakib.webscraping.data.buildProxiedImageUrl(
            rawImageUrl = "https://www.startech.com.bd/image/cache/MacBook Air M3.jpg?v=1",
            serverBaseUrl = "http://localhost:8088/",
        )
        assertEquals(
            "http://localhost:8088/api/image?url=https%3A%2F%2Fwww.startech.com.bd%2Fimage%2Fcache%2FMacBook%20Air%20M3.jpg%3Fv%3D1",
            proxied,
        )
        assertEquals(
            null,
            com.codexrakib.webscraping.data.buildProxiedImageUrl("  ", "http://localhost:8088"),
        )
        assertEquals(
            proxied,
            com.codexrakib.webscraping.data.buildProxiedImageUrl(proxied, "http://localhost:8088"),
        )
    }

    @Test
    fun serverUrlPersistsSavedItemsHydrateAndPaginationLoadsMore() {
        val repoProducts = runImmediate { MockBdGadgetPriceRepository().getAllProducts() }
        val extraSaved = repoProducts.last()
        val page1 = repoProducts.take(2)
        val page2 = repoProducts.drop(2).take(2)

        var configuredUrl = "http://initial:8088"
        var failUnreachable = false
        val fakeRepo = object : com.codexrakib.webscraping.data.PriceRepository {
            override val isLiveFeed: Boolean = true
            override fun currentServerUrl(): String = configuredUrl
            override fun updateServerUrl(url: String) {
                configuredUrl = url
            }

            override suspend fun searchProducts(
                query: String,
                category: GadgetCategory,
                onlyInStock: Boolean,
                sortOption: SortOption,
                includeDelivery: Boolean,
                selectedShopTier: ShopTier?,
                onlyOfficialWarranty: Boolean,
            ): List<com.codexrakib.webscraping.model.GadgetProduct> = page1

            override suspend fun searchProductsPaged(
                query: String,
                category: GadgetCategory,
                onlyInStock: Boolean,
                sortOption: SortOption,
                includeDelivery: Boolean,
                selectedShopTier: ShopTier?,
                onlyOfficialWarranty: Boolean,
                selectedAttributeFilters: Map<com.codexrakib.webscraping.data.AttributeFilterKey, Set<String>>,
                minPriceBdt: Int?,
                maxPriceBdt: Int?,
                offset: Int,
                limit: Int,
            ): com.codexrakib.webscraping.data.PagedSearchResult {
                if (failUnreachable) {
                    throw com.codexrakib.webscraping.data.ServerUnreachableException("Server offline")
                }
                val slice = if (offset == 0) page1 else page2
                return com.codexrakib.webscraping.data.PagedSearchResult(
                    products = slice,
                    totalCount = page1.size + page2.size,
                    hasMore = offset == 0,
                )
            }

            override suspend fun getProductsByIds(ids: Set<String>): List<com.codexrakib.webscraping.model.GadgetProduct> =
                listOf(extraSaved).filter { it.id in ids }

            override suspend fun getAllProducts(): List<com.codexrakib.webscraping.model.GadgetProduct> = page1
            override suspend fun getProductById(id: String) = repoProducts.firstOrNull { it.id == id }
            override fun getTrackedShops() = page1.first().offers.map { it.shop }
        }

        val store = com.codexrakib.webscraping.data.InMemoryUserDataStore(
            initialSavedIds = setOf(extraSaved.id),
            initialServerUrl = "http://192.168.1.55:8088",
        )
        val viewModel = com.codexrakib.webscraping.ui.PriceCompareViewModel(
            repository = fakeRepo,
            userDataStore = store,
            scopeOverride = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined),
        )

        // Saved server URL restored on startup & Saved product missing from page1 hydrated via getProductsByIds
        assertEquals("http://192.168.1.55:8088", viewModel.uiState.value.serverUrl)
        assertTrue(viewModel.uiState.value.savedCardModels.any { it.id == extraSaved.id })
        assertTrue(viewModel.uiState.value.hasMoreProducts)
        assertEquals(page1.size, viewModel.uiState.value.cardModels.size)

        // Pagination appends page 2
        viewModel.onLoadMoreProducts()
        assertEquals(page1.size + page2.size, viewModel.uiState.value.cardModels.size)
        assertEquals(false, viewModel.uiState.value.hasMoreProducts)

        // Updating server URL persists to UserDataStore
        viewModel.onUpdateServerUrl("http://10.0.0.15:8088")
        assertEquals("http://10.0.0.15:8088", store.loadServerUrl())

        // Server unreachable is separated from offline
        failUnreachable = true
        viewModel.onRetry()
        assertEquals(false, viewModel.uiState.value.isOffline)
        assertEquals(true, viewModel.uiState.value.isServerUnreachable)
    }

    @Test
    fun searchSuggestionsAreStrictlyScopedToSelectedCategory() {
        val store = com.codexrakib.webscraping.data.InMemoryUserDataStore()
        val viewModel = com.codexrakib.webscraping.ui.PriceCompareViewModel(
            userDataStore = store,
            scopeOverride = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined),
        )

        // When SMARTPHONES is selected and searching "i", suggestions only include Smartphone items
        viewModel.onCategorySelected(GadgetCategory.SMARTPHONES)
        viewModel.onSearchQueryChange("iphone")
        val phoneSuggestions = viewModel.uiState.value.searchSuggestions
        assertTrue(phoneSuggestions.isNotEmpty())
        assertTrue(phoneSuggestions.any { it.contains("iPhone", ignoreCase = true) })
        assertTrue(phoneSuggestions.none { it.contains("MacBook", ignoreCase = true) })
        assertTrue(phoneSuggestions.none { it.contains("Case", ignoreCase = true) })

        // Switching to LAPTOPS updates suggestions immediately to Laptop items only
        viewModel.onCategorySelected(GadgetCategory.LAPTOPS)
        viewModel.onSearchQueryChange("mac")
        val laptopSuggestions = viewModel.uiState.value.searchSuggestions
        assertTrue(laptopSuggestions.isNotEmpty())
        assertTrue(laptopSuggestions.any { it.contains("Mac", ignoreCase = true) })
        assertTrue(laptopSuggestions.none { it.contains("iPhone", ignoreCase = true) })

        // Selecting MICE scopes suggestions to Mice
        viewModel.onCategorySelected(GadgetCategory.MICE)
        viewModel.onSearchQueryChange("logitech")
        val mouseSuggestions = viewModel.uiState.value.searchSuggestions
        assertTrue(mouseSuggestions.any { it.contains("MX Master", ignoreCase = true) })
        assertTrue(mouseSuggestions.none { it.contains("Keychron", ignoreCase = true) })
    }

    private fun <T> runImmediate(block: suspend () -> T): T {
        var outcome: Result<T>? = null
        block.startCoroutine(object : Continuation<T> {
            override val context = EmptyCoroutineContext
            override fun resumeWith(result: Result<T>) {
                outcome = result
            }
        })
        return checkNotNull(outcome) { "Suspend block did not complete synchronously" }.getOrThrow()
    }
}
