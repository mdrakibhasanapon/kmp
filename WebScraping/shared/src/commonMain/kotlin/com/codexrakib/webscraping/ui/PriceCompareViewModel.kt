package com.codexrakib.webscraping.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.codexrakib.webscraping.data.AttributeFilterKey
import com.codexrakib.webscraping.data.CategoryFilterGroup
import com.codexrakib.webscraping.data.InMemoryUserDataStore
import com.codexrakib.webscraping.data.MockBdGadgetPriceRepository
import com.codexrakib.webscraping.data.NetworkStatusProvider
import com.codexrakib.webscraping.data.NoInternetException
import com.codexrakib.webscraping.data.PriceRepository
import com.codexrakib.webscraping.data.ServerUnreachableException
import com.codexrakib.webscraping.data.UserDataStore
import com.codexrakib.webscraping.data.buildCategoryFilterGroups
import com.codexrakib.webscraping.data.filterProductsByAttributes
import com.codexrakib.webscraping.data.filterProductsByPriceRange
import com.codexrakib.webscraping.model.GadgetCategory
import com.codexrakib.webscraping.model.GadgetProduct
import com.codexrakib.webscraping.model.ShopInfo
import com.codexrakib.webscraping.model.ShopTier
import com.codexrakib.webscraping.model.SortOption
import com.codexrakib.webscraping.model.StockStatus
import com.codexrakib.webscraping.model.formatBdt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    HOME("Home"),
    COMPARE("Compare"),
    SAVED("Saved"),
    CART("Cart"),
}

enum class DetailTab(val label: String) {
    PRICES("Compare Prices"),
    SPECIFICATIONS("Full Specifications"),
}

@Immutable
data class ProductCardUiModel(
    val id: String,
    val name: String,
    val brand: String,
    val category: GadgetCategory,
    val imageUrl: String?,
    val lowestPriceText: String?,
    val lowestShopName: String?,
    val lowestShopInitials: String,
    val offerCount: Int,
    val savingsText: String?,
    val isSaved: Boolean = false,
    val cartQuantity: Int = 0,
    val targetPriceBdt: Int? = null,
    val isTargetMet: Boolean = false,
    val isCompared: Boolean = false,
)

@Immutable
data class CartItemUiModel(
    val productId: String,
    val name: String,
    val brand: String,
    val variant: String,
    val category: GadgetCategory,
    val imageUrl: String?,
    val quantity: Int,
    val bestShopName: String,
    val bestShopLocation: String,
    val bestProductUrl: String,
    val unitLowestPriceBdt: Int,
    val lineLowestTotalText: String,
    val lineSavingsText: String?,
)

@Immutable
data class SingleShopBundleOption(
    val shopName: String,
    val shopLocation: String,
    val itemsSubtotalBdt: Int,
    val deliveryFeeBdt: Int,
    val totalBdt: Int,
    val totalText: String,
    val extraVsSplitBdt: Int,
)

@Immutable
data class CartSummaryUiModel(
    val items: List<CartItemUiModel> = emptyList(),
    val totalItemCount: Int = 0,
    val totalLowestPriceBdt: Int = 0,
    val totalLowestPriceText: String = "৳0",
    val totalSavingsBdt: Int = 0,
    val totalSavingsText: String = "৳0",
    val uniqueBestShopCount: Int = 0,
    val bestSingleShopBundle: SingleShopBundleOption? = null,
)

@Immutable
data class PriceCompareUiState(
    val activeAppTab: AppTab = AppTab.HOME,
    val themePreference: ThemePreference = ThemePreference.LIGHT,
    val searchQuery: String = "",
    val recentSearches: List<String> = emptyList(),
    val searchSuggestions: List<String> = emptyList(),
    val selectedCategory: GadgetCategory = GadgetCategory.ALL,
    val sortOption: SortOption = SortOption.FEATURED,
    val onlyInStock: Boolean = false,
    val includeDeliveryInCompare: Boolean = false,
    val selectedShopTier: ShopTier? = null,
    val onlyOfficialWarranty: Boolean = false,
    val minPriceBdt: Int? = null,
    val maxPriceBdt: Int? = null,
    val selectedAttributeFilters: Map<AttributeFilterKey, Set<String>> = emptyMap(),
    val availableFilterGroups: List<CategoryFilterGroup> = buildCategoryFilterGroups(GadgetCategory.ALL, emptyList()),
    val showFilterSheet: Boolean = false,
    val allCatalogProducts: List<GadgetProduct> = emptyList(),
    val products: List<GadgetProduct> = emptyList(),
    val cardModels: List<ProductCardUiModel> = emptyList(),
    val savedCardModels: List<ProductCardUiModel> = emptyList(),
    val savedProductIds: Set<String> = emptySet(),
    val targetPrices: Map<String, Int> = emptyMap(),
    val cartQuantities: Map<String, Int> = emptyMap(),
    val cartSummary: CartSummaryUiModel = CartSummaryUiModel(),
    val compareIds: List<String> = emptyList(),
    val showSideBySideCompare: Boolean = false,
    val selectedProduct: GadgetProduct? = null,
    val activeDetailTab: DetailTab = DetailTab.PRICES,
    val trackedShops: List<ShopInfo> = emptyList(),
    val showTrackedShopsSheet: Boolean = false,
    val serverUrl: String = "",
    val isLiveFeed: Boolean = false,
    val isOffline: Boolean = false,
    val isServerUnreachable: Boolean = false,
    val totalMatchingCount: Int = 0,
    val hasMoreProducts: Boolean = false,
    val isLoadingMore: Boolean = false,
    val comparePickerResults: List<GadgetProduct> = emptyList(),
    val isCompareSearching: Boolean = false,
    val isLoadingSpecs: Boolean = false,
    val isSearching: Boolean = false,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
)

class PriceCompareViewModel(
    private val repository: PriceRepository = MockBdGadgetPriceRepository(),
    private val userDataStore: UserDataStore = InMemoryUserDataStore(),
    private val scopeOverride: CoroutineScope? = null,
    private val networkStatusProvider: NetworkStatusProvider = NetworkStatusProvider { true },
) : ViewModel() {

    private val scope: CoroutineScope
        get() = scopeOverride ?: viewModelScope

    private val _uiState = MutableStateFlow(
        PriceCompareUiState(
            themePreference = userDataStore.loadThemePreference(),
            recentSearches = userDataStore.loadRecentSearches(),
            savedProductIds = userDataStore.loadSavedIds(),
            targetPrices = userDataStore.loadTargetPrices(),
            cartQuantities = userDataStore.loadCartQuantities(),
            trackedShops = repository.getTrackedShops(),
            serverUrl = userDataStore.loadServerUrl() ?: repository.currentServerUrl(),
            isOffline = !networkStatusProvider.isOnline(),
        )
    )
    val uiState: StateFlow<PriceCompareUiState> = _uiState.asStateFlow()

    private var allCatalogProducts: List<GadgetProduct> = emptyList()
    private var baseFetchedProducts: List<GadgetProduct> = emptyList()
    private var refreshJob: Job? = null
    private var loadMoreJob: Job? = null
    private var compareSearchJob: Job? = null
    private var suggestionsJob: Job? = null

    init {
        userDataStore.loadServerUrl()?.let { savedUrl ->
            if (!savedUrl.equals(repository.currentServerUrl(), ignoreCase = true)) {
                repository.updateServerUrl(savedUrl)
                _uiState.update { it.copy(serverUrl = repository.currentServerUrl()) }
            }
        }
        loadInitialAndRefresh(isPullToRefresh = false)
    }

    fun onCycleThemePreference() {
        val next = when (_uiState.value.themePreference) {
            ThemePreference.LIGHT -> ThemePreference.DARK
            ThemePreference.DARK -> ThemePreference.LIGHT
        }
        _uiState.update { it.copy(themePreference = next) }
        userDataStore.saveThemePreference(next)
    }

    fun onSelectAppTab(tab: AppTab) {
        _uiState.update {
            it.copy(
                activeAppTab = tab,
                selectedProduct = null,
                activeDetailTab = DetailTab.PRICES,
            )
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        updateSearchSuggestions(query = query, category = _uiState.value.selectedCategory)
        if (!repository.usesNetworkDebounce) {
            refreshProducts(debounceMillis = 0L)
            return
        }
        val trimmed = query.trim()
        when {
            trimmed.isEmpty() -> refreshProducts(debounceMillis = 0L)
            trimmed.length == 1 -> {
                refreshJob?.cancel()
                val localMatches = com.codexrakib.webscraping.data.filterAndSortProducts(
                    catalog = allCatalogProducts,
                    query = trimmed,
                    category = _uiState.value.selectedCategory,
                    onlyInStock = _uiState.value.onlyInStock,
                    sortOption = _uiState.value.sortOption,
                    includeDelivery = _uiState.value.includeDeliveryInCompare,
                    selectedShopTier = _uiState.value.selectedShopTier,
                    onlyOfficialWarranty = _uiState.value.onlyOfficialWarranty,
                )
                baseFetchedProducts = localMatches
                val filteredMatches = applyClientSideFilters(
                    products = localMatches,
                    attributes = _uiState.value.selectedAttributeFilters,
                    minPriceBdt = _uiState.value.minPriceBdt,
                    maxPriceBdt = _uiState.value.maxPriceBdt,
                    includeDelivery = _uiState.value.includeDeliveryInCompare,
                )
                _uiState.update { state ->
                    state.copy(
                        isSearching = false,
                        errorMessage = null,
                        products = filteredMatches,
                        cardModels = rebuildCards(
                            products = filteredMatches,
                            includeDelivery = state.includeDeliveryInCompare,
                            savedIds = state.savedProductIds,
                            cartQuantities = state.cartQuantities,
                            targetPrices = state.targetPrices,
                            compareIds = state.compareIds,
                        ),
                    )
                }
            }
            else -> refreshProducts(debounceMillis = 480L)
        }
    }

    private fun updateSearchSuggestions(
        query: String,
        category: GadgetCategory,
        catalog: List<GadgetProduct> = allCatalogProducts,
    ) {
        val localSuggestions = com.codexrakib.webscraping.data.buildCategorySearchSuggestions(
            catalog = catalog,
            query = query,
            category = category,
            recentSearches = _uiState.value.recentSearches,
            limit = 8,
        )
        _uiState.update { it.copy(searchSuggestions = localSuggestions) }

        suggestionsJob?.cancel()
        val trimmed = query.trim()
        if (!repository.usesNetworkDebounce || trimmed.isEmpty()) return

        suggestionsJob = scope.launch {
            delay(140L)
            val remote = runCatching {
                repository.suggestSearchQueries(
                    query = trimmed,
                    category = category,
                    limit = 8,
                )
            }.onFailure { if (it is CancellationException) throw it }
                .getOrDefault(emptyList())

            if (remote.isEmpty()) return@launch
            val currentState = _uiState.value
            if (currentState.searchQuery != query || currentState.selectedCategory != category) return@launch

            val seen = linkedSetOf<String>()
            val merged = (remote + localSuggestions)
                .filter { seen.add(it.lowercase()) }
                .take(8)
            _uiState.update { it.copy(searchSuggestions = merged) }
        }
    }

    fun onSubmitSearch(query: String = _uiState.value.searchQuery) {
        val trimmed = query.trim()
        _uiState.update { it.copy(searchQuery = query) }
        if (trimmed.length >= 2) {
            val updated = (listOf(trimmed) + _uiState.value.recentSearches.filterNot {
                it.equals(trimmed, ignoreCase = true)
            }).take(6)
            _uiState.update { it.copy(recentSearches = updated) }
            userDataStore.saveRecentSearches(updated)
        }
        updateSearchSuggestions(query = query, category = _uiState.value.selectedCategory)
        refreshProducts(debounceMillis = 0L)
    }

    fun onApplyQuickSearch(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        onSubmitSearch(query)
        refreshProducts()
    }

    fun onClearRecentSearches() {
        _uiState.update { it.copy(recentSearches = emptyList()) }
        userDataStore.saveRecentSearches(emptyList())
    }

    fun onCategorySelected(category: GadgetCategory) {
        _uiState.update { state ->
            state.copy(
                selectedCategory = category,
                selectedAttributeFilters = emptyMap(),
                availableFilterGroups = buildCategoryFilterGroups(category, allCatalogProducts),
            )
        }
        updateSearchSuggestions(query = _uiState.value.searchQuery, category = category)
        refreshProducts()
    }

    fun onToggleAttributeFilter(key: AttributeFilterKey, optionId: String) {
        _uiState.update { state ->
            val currentForKey = state.selectedAttributeFilters[key].orEmpty()
            val updatedForKey = if (optionId in currentForKey) {
                currentForKey - optionId
            } else {
                currentForKey + optionId
            }
            val nextFilters = if (updatedForKey.isEmpty()) {
                state.selectedAttributeFilters - key
            } else {
                state.selectedAttributeFilters + (key to updatedForKey)
            }
            val filtered = applyClientSideFilters(
                products = baseFetchedProducts,
                attributes = nextFilters,
                minPriceBdt = state.minPriceBdt,
                maxPriceBdt = state.maxPriceBdt,
                includeDelivery = state.includeDeliveryInCompare,
            )
            state.copy(
                selectedAttributeFilters = nextFilters,
                products = filtered,
                cardModels = rebuildCards(
                    products = filtered,
                    includeDelivery = state.includeDeliveryInCompare,
                    savedIds = state.savedProductIds,
                    cartQuantities = state.cartQuantities,
                    targetPrices = state.targetPrices,
                    compareIds = state.compareIds,
                ),
            )
        }
        if (repository.usesNetworkDebounce) {
            refreshProducts(debounceMillis = 180L)
        }
    }

    fun onClearAttributeFilters() {
        _uiState.update { state ->
            val filtered = applyClientSideFilters(
                products = baseFetchedProducts,
                attributes = emptyMap(),
                minPriceBdt = null,
                maxPriceBdt = null,
                includeDelivery = state.includeDeliveryInCompare,
            )
            state.copy(
                selectedAttributeFilters = emptyMap(),
                minPriceBdt = null,
                maxPriceBdt = null,
                products = filtered,
                cardModels = rebuildCards(
                    products = filtered,
                    includeDelivery = state.includeDeliveryInCompare,
                    savedIds = state.savedProductIds,
                    cartQuantities = state.cartQuantities,
                    targetPrices = state.targetPrices,
                    compareIds = state.compareIds,
                ),
            )
        }
        if (repository.usesNetworkDebounce) {
            refreshProducts(debounceMillis = 0L)
        }
    }

    fun onApplyPriceRange(minBdt: Int?, maxBdt: Int?) {
        val cleanMin = minBdt?.takeIf { it >= 0 }
        val cleanMax = maxBdt?.takeIf { it > 0 }
        val (normalizedMin, normalizedMax) = if (cleanMin != null && cleanMax != null && cleanMin > cleanMax) {
            cleanMax to cleanMin
        } else {
            cleanMin to cleanMax
        }
        _uiState.update { state ->
            val filtered = applyClientSideFilters(
                products = baseFetchedProducts,
                attributes = state.selectedAttributeFilters,
                minPriceBdt = normalizedMin,
                maxPriceBdt = normalizedMax,
                includeDelivery = state.includeDeliveryInCompare,
            )
            state.copy(
                minPriceBdt = normalizedMin,
                maxPriceBdt = normalizedMax,
                products = filtered,
                cardModels = rebuildCards(
                    products = filtered,
                    includeDelivery = state.includeDeliveryInCompare,
                    savedIds = state.savedProductIds,
                    cartQuantities = state.cartQuantities,
                    targetPrices = state.targetPrices,
                    compareIds = state.compareIds,
                ),
            )
        }
        if (repository.usesNetworkDebounce) {
            refreshProducts(debounceMillis = 0L)
        }
    }

    fun onSetShowFilterSheet(show: Boolean) {
        _uiState.update { it.copy(showFilterSheet = show) }
    }

    fun onSortSelected(sortOption: SortOption) {
        _uiState.update { it.copy(sortOption = sortOption) }
        refreshProducts()
    }

    fun onToggleOnlyInStock() {
        _uiState.update { it.copy(onlyInStock = !it.onlyInStock) }
        refreshProducts()
    }

    fun onSelectShopTier(tier: ShopTier?) {
        _uiState.update { state ->
            val nextTier = if (state.selectedShopTier == tier) null else tier
            state.copy(selectedShopTier = nextTier)
        }
        refreshProducts()
    }

    fun onToggleOfficialWarranty() {
        _uiState.update { it.copy(onlyOfficialWarranty = !it.onlyOfficialWarranty) }
        refreshProducts()
    }

    fun onResetAllFilters() {
        _uiState.update {
            it.copy(
                searchQuery = "",
                selectedCategory = GadgetCategory.ALL,
                onlyInStock = false,
                selectedShopTier = null,
                onlyOfficialWarranty = false,
                minPriceBdt = null,
                maxPriceBdt = null,
                selectedAttributeFilters = emptyMap(),
                availableFilterGroups = buildCategoryFilterGroups(GadgetCategory.ALL, allCatalogProducts),
            )
        }
        refreshProducts()
    }

    private fun applyClientSideFilters(
        products: List<GadgetProduct>,
        attributes: Map<AttributeFilterKey, Set<String>>,
        minPriceBdt: Int?,
        maxPriceBdt: Int?,
        includeDelivery: Boolean,
    ): List<GadgetProduct> {
        val byAttrs = filterProductsByAttributes(products, attributes)
        return filterProductsByPriceRange(byAttrs, minPriceBdt, maxPriceBdt, includeDelivery)
    }

    fun onRefresh() {
        loadInitialAndRefresh(isPullToRefresh = true)
    }

    fun onRetry() {
        _uiState.update {
            it.copy(
                isLoading = true,
                errorMessage = null,
                isOffline = !networkStatusProvider.isOnline(),
            )
        }
        loadInitialAndRefresh(isPullToRefresh = false)
    }

    fun onNetworkAvailabilityChanged(isOnline: Boolean) {
        val wasOffline = _uiState.value.isOffline
        if (!isOnline) {
            refreshJob?.cancel()
            _uiState.update {
                it.copy(
                    isOffline = true,
                    isLoading = false,
                    isRefreshing = false,
                    products = emptyList(),
                    cardModels = emptyList(),
                    errorMessage = "No Internet Connection. Check your Wi-Fi or mobile data and try again.",
                )
            }
        } else {
            _uiState.update { it.copy(isOffline = false) }
            if (wasOffline || _uiState.value.errorMessage != null || _uiState.value.cardModels.isEmpty()) {
                onRetry()
            }
        }
    }

    fun onToggleIncludeDelivery() {
        _uiState.update { state ->
            val nextIncludeDelivery = !state.includeDeliveryInCompare
            state.copy(
                includeDeliveryInCompare = nextIncludeDelivery,
                savedCardModels = buildSavedCardModels(
                    allProducts = allCatalogProducts,
                    savedIds = state.savedProductIds,
                    cartQuantities = state.cartQuantities,
                    targetPrices = state.targetPrices,
                    compareIds = state.compareIds,
                    includeDelivery = nextIncludeDelivery,
                ),
                cartSummary = computeCartSummary(
                    allProducts = allCatalogProducts,
                    cartQuantities = state.cartQuantities,
                    includeDelivery = nextIncludeDelivery,
                ),
            )
        }
        refreshProducts()
    }

    fun onToggleSaved(productId: String) {
        var persistedSaved: Set<String> = emptySet()
        _uiState.update { state ->
            val nextSaved = if (productId in state.savedProductIds) {
                state.savedProductIds - productId
            } else {
                state.savedProductIds + productId
            }
            persistedSaved = nextSaved
            state.copy(
                savedProductIds = nextSaved,
                cardModels = rebuildCards(
                    products = state.products,
                    includeDelivery = state.includeDeliveryInCompare,
                    savedIds = nextSaved,
                    cartQuantities = state.cartQuantities,
                    targetPrices = state.targetPrices,
                    compareIds = state.compareIds,
                ),
                savedCardModels = buildSavedCardModels(
                    allProducts = allCatalogProducts,
                    savedIds = nextSaved,
                    cartQuantities = state.cartQuantities,
                    targetPrices = state.targetPrices,
                    compareIds = state.compareIds,
                    includeDelivery = state.includeDeliveryInCompare,
                ),
            )
        }
        userDataStore.saveSavedIds(persistedSaved)
    }

    fun onSetTargetPrice(productId: String, targetBdt: Int?) {
        val nextTargets = if (targetBdt == null || targetBdt <= 0) {
            _uiState.value.targetPrices - productId
        } else {
            _uiState.value.targetPrices + (productId to targetBdt)
        }
        _uiState.update { state ->
            val nextSaved = if (targetBdt != null && targetBdt > 0) {
                state.savedProductIds + productId
            } else {
                state.savedProductIds
            }
            state.copy(
                savedProductIds = nextSaved,
                targetPrices = nextTargets,
                cardModels = rebuildCards(
                    products = state.products,
                    includeDelivery = state.includeDeliveryInCompare,
                    savedIds = nextSaved,
                    cartQuantities = state.cartQuantities,
                    targetPrices = nextTargets,
                    compareIds = state.compareIds,
                ),
                savedCardModels = buildSavedCardModels(
                    allProducts = allCatalogProducts,
                    savedIds = nextSaved,
                    cartQuantities = state.cartQuantities,
                    targetPrices = nextTargets,
                    compareIds = state.compareIds,
                    includeDelivery = state.includeDeliveryInCompare,
                ),
            )
        }
        userDataStore.saveTargetPrices(nextTargets)
        userDataStore.saveSavedIds(_uiState.value.savedProductIds)
    }

    fun onToggleCompareProduct(productId: String) {
        _uiState.update { state ->
            val nextCompare = when {
                productId in state.compareIds -> state.compareIds - productId
                state.compareIds.size < 2 -> state.compareIds + productId
                else -> listOf(state.compareIds.last(), productId)
            }
            state.copy(
                compareIds = nextCompare,
                cardModels = rebuildCards(
                    products = state.products,
                    includeDelivery = state.includeDeliveryInCompare,
                    savedIds = state.savedProductIds,
                    cartQuantities = state.cartQuantities,
                    targetPrices = state.targetPrices,
                    compareIds = nextCompare,
                ),
                savedCardModels = buildSavedCardModels(
                    allProducts = allCatalogProducts,
                    savedIds = state.savedProductIds,
                    cartQuantities = state.cartQuantities,
                    targetPrices = state.targetPrices,
                    compareIds = nextCompare,
                    includeDelivery = state.includeDeliveryInCompare,
                ),
            )
        }
    }

    fun onSelectComparePair(firstId: String, secondId: String) {
        val nextIds = listOf(firstId, secondId).distinct().take(2)
        _uiState.update { state ->
            state.copy(
                compareIds = nextIds,
                cardModels = rebuildCards(
                    products = state.products,
                    includeDelivery = state.includeDeliveryInCompare,
                    savedIds = state.savedProductIds,
                    cartQuantities = state.cartQuantities,
                    targetPrices = state.targetPrices,
                    compareIds = nextIds,
                ),
                savedCardModels = buildSavedCardModels(
                    allProducts = allCatalogProducts,
                    savedIds = state.savedProductIds,
                    cartQuantities = state.cartQuantities,
                    targetPrices = state.targetPrices,
                    compareIds = nextIds,
                    includeDelivery = state.includeDeliveryInCompare,
                ),
            )
        }
    }

    fun onSwapCompareProducts() {
        _uiState.update { state ->
            if (state.compareIds.size < 2) return@update state
            state.copy(compareIds = listOf(state.compareIds[1], state.compareIds[0]))
        }
    }

    fun onOpenSideBySideCompare(primaryProductId: String? = null) {
        _uiState.update { state ->
            val nextIds = if (primaryProductId != null && primaryProductId !in state.compareIds) {
                if (state.compareIds.size < 2) {
                    state.compareIds + primaryProductId
                } else {
                    listOf(state.compareIds.first(), primaryProductId)
                }
            } else {
                state.compareIds
            }
            state.copy(
                activeAppTab = AppTab.COMPARE,
                selectedProduct = null,
                compareIds = nextIds,
                showSideBySideCompare = false,
                cardModels = rebuildCards(
                    products = state.products,
                    includeDelivery = state.includeDeliveryInCompare,
                    savedIds = state.savedProductIds,
                    cartQuantities = state.cartQuantities,
                    targetPrices = state.targetPrices,
                    compareIds = nextIds,
                ),
                savedCardModels = buildSavedCardModels(
                    allProducts = allCatalogProducts,
                    savedIds = state.savedProductIds,
                    cartQuantities = state.cartQuantities,
                    targetPrices = state.targetPrices,
                    compareIds = nextIds,
                    includeDelivery = state.includeDeliveryInCompare,
                ),
            )
        }
    }

    fun onCloseSideBySideCompare() {
        _uiState.update { it.copy(showSideBySideCompare = false) }
    }

    fun onClearCompareSelection() {
        _uiState.update { state ->
            state.copy(
                compareIds = emptyList(),
                showSideBySideCompare = false,
                cardModels = rebuildCards(
                    products = state.products,
                    includeDelivery = state.includeDeliveryInCompare,
                    savedIds = state.savedProductIds,
                    cartQuantities = state.cartQuantities,
                    targetPrices = state.targetPrices,
                    compareIds = emptyList(),
                ),
                savedCardModels = buildSavedCardModels(
                    allProducts = allCatalogProducts,
                    savedIds = state.savedProductIds,
                    cartQuantities = state.cartQuantities,
                    targetPrices = state.targetPrices,
                    compareIds = emptyList(),
                    includeDelivery = state.includeDeliveryInCompare,
                ),
            )
        }
    }

    fun onAddToCart(productId: String) {
        if (productId in _uiState.value.cartQuantities) return
        onUpdateCartQuantity(productId, delta = 1)
    }

    fun onToggleCart(productId: String) {
        if (productId in _uiState.value.cartQuantities) {
            onRemoveFromCart(productId)
        } else {
            onUpdateCartQuantity(productId, delta = 1)
        }
    }

    fun onUpdateCartQuantity(productId: String, delta: Int) {
        val currentQty = _uiState.value.cartQuantities[productId] ?: 0
        val nextQty = (currentQty + delta).coerceAtLeast(0)
        val nextCart = if (nextQty == 0) {
            _uiState.value.cartQuantities - productId
        } else {
            _uiState.value.cartQuantities + (productId to nextQty)
        }
        applyCartUpdate(nextCart)
    }

    fun onRemoveFromCart(productId: String) {
        applyCartUpdate(_uiState.value.cartQuantities - productId)
    }

    fun onClearCart() {
        applyCartUpdate(emptyMap())
    }

    private fun applyCartUpdate(nextCart: Map<String, Int>) {
        _uiState.update { state ->
            state.copy(
                cartQuantities = nextCart,
                cardModels = rebuildCards(
                    products = state.products,
                    includeDelivery = state.includeDeliveryInCompare,
                    savedIds = state.savedProductIds,
                    cartQuantities = nextCart,
                    targetPrices = state.targetPrices,
                    compareIds = state.compareIds,
                ),
                savedCardModels = buildSavedCardModels(
                    allProducts = allCatalogProducts,
                    savedIds = state.savedProductIds,
                    cartQuantities = nextCart,
                    targetPrices = state.targetPrices,
                    compareIds = state.compareIds,
                    includeDelivery = state.includeDeliveryInCompare,
                ),
                cartSummary = computeCartSummary(
                    allProducts = allCatalogProducts,
                    cartQuantities = nextCart,
                    includeDelivery = state.includeDeliveryInCompare,
                ),
            )
        }
        userDataStore.saveCartQuantities(nextCart)
    }

    fun onSelectProduct(productId: String, initialTab: DetailTab = DetailTab.PRICES) {
        loadSpecsAndSelect(
            productId = productId,
            selectInUi = true,
            initialTab = initialTab,
        )
    }

    fun onEnsureProductSpecsLoaded(productId: String) {
        loadSpecsAndSelect(
            productId = productId,
            selectInUi = false,
            initialTab = _uiState.value.activeDetailTab,
        )
    }

    private fun loadSpecsAndSelect(
        productId: String,
        selectInUi: Boolean,
        initialTab: DetailTab,
    ) {
        scope.launch {
            val product = _uiState.value.products.firstOrNull { it.id == productId }
                ?: allCatalogProducts.firstOrNull { it.id == productId }
                ?: repository.getProductById(productId)

            val needsLiveSpecs = repository.isLiveFeed &&
                product != null &&
                (product.specifications.isEmpty() || product.specifications.singleOrNull()?.groupName == "Overview")

            if (selectInUi) {
                _uiState.update {
                    it.copy(
                        selectedProduct = product,
                        activeDetailTab = initialTab,
                        isLoadingSpecs = needsLiveSpecs,
                    )
                }
            } else if (needsLiveSpecs) {
                _uiState.update { it.copy(isLoadingSpecs = true) }
            }

            if (needsLiveSpecs) {
                val targetUrl = product.lowestAvailableOffer()?.productUrl
                    ?: product.offers.firstOrNull()?.productUrl
                val fallbackUrls = product.offers
                    .map { it.shop.id to it.productUrl }
                    .filter { (_, url) -> url.isNotBlank() && url != targetUrl }
                    .sortedBy { (shopId, _) -> specRichShopPriority(shopId) }
                    .map { (_, url) -> url }
                    .distinct()
                    .take(2)
                val fetchedSpecs = if (!targetUrl.isNullOrBlank()) {
                    runCatching { repository.getProductSpecifications(targetUrl, fallbackUrls) }
                        .onFailure { if (it is CancellationException) throw it }
                        .getOrDefault(emptyList())
                } else {
                    emptyList()
                }
                val enrichedProduct = if (fetchedSpecs.isNotEmpty()) {
                    product.copy(specifications = fetchedSpecs)
                } else {
                    product
                }
                if (fetchedSpecs.isNotEmpty()) {
                    allCatalogProducts = allCatalogProducts.map {
                        if (it.id == enrichedProduct.id) enrichedProduct else it
                    }
                    baseFetchedProducts = baseFetchedProducts.map {
                        if (it.id == enrichedProduct.id) enrichedProduct else it
                    }
                }
                _uiState.update { state ->
                    val updatedProducts = if (fetchedSpecs.isNotEmpty()) {
                        state.products.map {
                            if (it.id == enrichedProduct.id) enrichedProduct else it
                        }
                    } else {
                        state.products
                    }
                    val updatedSelected = if (state.selectedProduct?.id == enrichedProduct.id) {
                        enrichedProduct
                    } else {
                        state.selectedProduct
                    }
                    state.copy(
                        selectedProduct = updatedSelected,
                        allCatalogProducts = allCatalogProducts,
                        products = updatedProducts,
                        isLoadingSpecs = false,
                    )
                }
            }
        }
    }

    fun onSelectDetailTab(tab: DetailTab) {
        _uiState.update { it.copy(activeDetailTab = tab) }
    }

    fun onClearSelectedProduct() {
        _uiState.update {
            it.copy(
                selectedProduct = null,
                activeDetailTab = DetailTab.PRICES,
            )
        }
    }

    fun onSetShowTrackedShops(show: Boolean) {
        _uiState.update { it.copy(showTrackedShopsSheet = show) }
    }

    fun onUpdateServerUrl(url: String) {
        val cleanUrl = url.trim().trimEnd('/')
        userDataStore.saveServerUrl(cleanUrl)
        repository.updateServerUrl(cleanUrl)
        _uiState.update {
            it.copy(
                serverUrl = repository.currentServerUrl(),
                isRefreshing = true,
                isServerUnreachable = false,
                errorMessage = null,
            )
        }
        refreshProducts(forceCatalogReload = true)
    }

    fun onSearchCompareProducts(query: String) {
        val trimmed = query.trim()
        compareSearchJob?.cancel()
        if (trimmed.isEmpty()) {
            _uiState.update { it.copy(comparePickerResults = emptyList(), isCompareSearching = false) }
            return
        }
        val localPool = filterComparePickerProducts(
            allProducts = allCatalogProducts,
            selectedCategory = GadgetCategory.ALL,
            query = trimmed,
        )
        _uiState.update { it.copy(comparePickerResults = localPool) }
        if (!repository.usesNetworkDebounce || trimmed.length < 2) return

        compareSearchJob = scope.launch {
            delay(320L)
            _uiState.update { it.copy(isCompareSearching = true) }
            val remote = runCatching {
                repository.searchProductsPaged(
                    query = trimmed,
                    category = GadgetCategory.ALL,
                    onlyInStock = false,
                    sortOption = SortOption.FEATURED,
                    includeDelivery = _uiState.value.includeDeliveryInCompare,
                    offset = 0,
                    limit = 25,
                ).products
            }.onFailure { if (it is CancellationException) throw it }
                .getOrDefault(emptyList())

            if (remote.isNotEmpty()) {
                allCatalogProducts = (remote + allCatalogProducts).distinctBy { it.id }
            }
            val combined = filterComparePickerProducts(
                allProducts = (remote + allCatalogProducts).distinctBy { it.id },
                selectedCategory = GadgetCategory.ALL,
                query = trimmed,
            )
            _uiState.update {
                it.copy(
                    allCatalogProducts = allCatalogProducts,
                    comparePickerResults = combined,
                    isCompareSearching = false,
                )
            }
        }
    }

    fun onLoadMoreProducts() {
        val current = _uiState.value
        if (current.isLoadingMore || current.isLoading || !current.hasMoreProducts) return
        if (loadMoreJob?.isActive == true) return
        loadMoreJob = scope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            val nextOffset = baseFetchedProducts.size
            runCatching {
                repository.searchProductsPaged(
                    query = current.searchQuery,
                    category = current.selectedCategory,
                    onlyInStock = current.onlyInStock,
                    sortOption = current.sortOption,
                    includeDelivery = current.includeDeliveryInCompare,
                    selectedShopTier = current.selectedShopTier,
                    onlyOfficialWarranty = current.onlyOfficialWarranty,
                    selectedAttributeFilters = current.selectedAttributeFilters,
                    minPriceBdt = current.minPriceBdt,
                    maxPriceBdt = current.maxPriceBdt,
                    offset = nextOffset,
                    limit = 120,
                )
            }.onSuccess { page ->
                baseFetchedProducts = (baseFetchedProducts + page.products).distinctBy { it.id }
                if (repository.isLiveFeed && page.products.isNotEmpty()) {
                    allCatalogProducts = (allCatalogProducts + page.products).distinctBy { it.id }
                }
                _uiState.update { state ->
                    val filteredResults = applyClientSideFilters(
                        products = baseFetchedProducts,
                        attributes = state.selectedAttributeFilters,
                        minPriceBdt = state.minPriceBdt,
                        maxPriceBdt = state.maxPriceBdt,
                        includeDelivery = state.includeDeliveryInCompare,
                    )
                    state.copy(
                        allCatalogProducts = allCatalogProducts,
                        products = filteredResults,
                        cardModels = rebuildCards(
                            products = filteredResults,
                            includeDelivery = state.includeDeliveryInCompare,
                            savedIds = state.savedProductIds,
                            cartQuantities = state.cartQuantities,
                            targetPrices = state.targetPrices,
                            compareIds = state.compareIds,
                        ),
                        totalMatchingCount = maxOf(page.totalCount, filteredResults.size),
                        hasMoreProducts = page.hasMore && page.products.isNotEmpty(),
                        isLoadingMore = false,
                    )
                }
            }.onFailure { throwable ->
                if (throwable is CancellationException) throw throwable
                _uiState.update { it.copy(isLoadingMore = false) }
            }
        }
    }

    private fun loadInitialAndRefresh(isPullToRefresh: Boolean) {
        if (isPullToRefresh) {
            _uiState.update { it.copy(isRefreshing = true, errorMessage = null) }
        }
        refreshProducts(forceCatalogReload = isPullToRefresh)
    }

    private fun refreshProducts(
        debounceMillis: Long = 0L,
        forceCatalogReload: Boolean = false,
    ) {
        refreshJob?.cancel()
        loadMoreJob?.cancel()
        refreshJob = scope.launch {
            if (debounceMillis > 0L) {
                delay(debounceMillis)
            }
            val current = _uiState.value
            _uiState.update {
                it.copy(
                    isSearching = current.searchQuery.isNotBlank(),
                    isLoadingMore = false,
                    isServerUnreachable = false,
                    errorMessage = null,
                )
            }
            runCatching {
                if ((allCatalogProducts.isEmpty() && current.searchQuery.isBlank()) || forceCatalogReload) {
                    allCatalogProducts = repository.getAllProducts()
                }
                val trackedUserIds = (current.savedProductIds + current.cartQuantities.keys + current.compareIds)
                    .filter { id -> allCatalogProducts.none { it.id == id } }
                    .toSet()
                if (trackedUserIds.isNotEmpty()) {
                    val restored = runCatching { repository.getProductsByIds(trackedUserIds) }
                        .onFailure { if (it is CancellationException) throw it }
                        .getOrDefault(emptyList())
                    if (restored.isNotEmpty()) {
                        allCatalogProducts = (allCatalogProducts + restored).distinctBy { it.id }
                    }
                }
                repository.searchProductsPaged(
                    query = current.searchQuery,
                    category = current.selectedCategory,
                    onlyInStock = current.onlyInStock,
                    sortOption = current.sortOption,
                    includeDelivery = current.includeDeliveryInCompare,
                    selectedShopTier = current.selectedShopTier,
                    onlyOfficialWarranty = current.onlyOfficialWarranty,
                    selectedAttributeFilters = current.selectedAttributeFilters,
                    minPriceBdt = current.minPriceBdt,
                    maxPriceBdt = current.maxPriceBdt,
                    offset = 0,
                    limit = 120,
                )
            }.onSuccess { paged ->
                val results = paged.products
                baseFetchedProducts = results
                if (repository.isLiveFeed && results.isNotEmpty()) {
                    allCatalogProducts = (results + allCatalogProducts).distinctBy { it.id }
                }
                _uiState.update { state ->
                    val filteredResults = applyClientSideFilters(
                        products = results,
                        attributes = state.selectedAttributeFilters,
                        minPriceBdt = state.minPriceBdt,
                        maxPriceBdt = state.maxPriceBdt,
                        includeDelivery = state.includeDeliveryInCompare,
                    )
                    val cards = rebuildCards(
                        products = filteredResults,
                        includeDelivery = state.includeDeliveryInCompare,
                        savedIds = state.savedProductIds,
                        cartQuantities = state.cartQuantities,
                        targetPrices = state.targetPrices,
                        compareIds = state.compareIds,
                    )
                    val updatedSelection = state.selectedProduct?.let { selected ->
                        filteredResults.firstOrNull { it.id == selected.id } ?: selected
                    }
                    val mergedCatalog = (results + allCatalogProducts).distinctBy { it.id }
                    state.copy(
                        allCatalogProducts = allCatalogProducts,
                        searchSuggestions = com.codexrakib.webscraping.data.buildCategorySearchSuggestions(
                            catalog = mergedCatalog,
                            query = state.searchQuery,
                            category = state.selectedCategory,
                            recentSearches = state.recentSearches,
                            limit = 8,
                        ),
                        availableFilterGroups = buildCategoryFilterGroups(
                            category = state.selectedCategory,
                            catalog = mergedCatalog,
                        ),
                        products = filteredResults,
                        cardModels = cards,
                        totalMatchingCount = maxOf(paged.totalCount, filteredResults.size),
                        hasMoreProducts = paged.hasMore,
                        isLoadingMore = false,
                        savedCardModels = buildSavedCardModels(
                            allProducts = allCatalogProducts,
                            savedIds = state.savedProductIds,
                            cartQuantities = state.cartQuantities,
                            targetPrices = state.targetPrices,
                            compareIds = state.compareIds,
                            includeDelivery = state.includeDeliveryInCompare,
                        ),
                        cartSummary = computeCartSummary(
                            allProducts = allCatalogProducts,
                            cartQuantities = state.cartQuantities,
                            includeDelivery = state.includeDeliveryInCompare,
                        ),
                        selectedProduct = updatedSelection,
                        trackedShops = repository.getTrackedShops(),
                        serverUrl = repository.currentServerUrl(),
                        isLiveFeed = repository.isLiveFeed,
                        isOffline = !networkStatusProvider.isOnline(),
                        isServerUnreachable = false,
                        isSearching = false,
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = null,
                    )
                }
            }.onFailure { throwable ->
                if (throwable is CancellationException) throw throwable
                val offline = throwable is NoInternetException || !networkStatusProvider.isOnline()
                val serverUnreachable = !offline && throwable is ServerUnreachableException
                val clearResults = offline || serverUnreachable || current.searchQuery.isNotBlank()
                _uiState.update {
                    it.copy(
                        isOffline = offline,
                        isServerUnreachable = serverUnreachable,
                        isSearching = false,
                        isLoading = false,
                        isRefreshing = false,
                        isLoadingMore = false,
                        products = if (clearResults) emptyList() else it.products,
                        cardModels = if (clearResults) emptyList() else it.cardModels,
                        errorMessage = when {
                            offline -> "No Internet Connection. Check your Wi-Fi or mobile data and try again."
                            else -> throwable.message ?: "Failed to load gadget prices. Please try again."
                        },
                    )
                }
            }
        }
    }
}

private fun rebuildCards(
    products: List<GadgetProduct>,
    includeDelivery: Boolean,
    savedIds: Set<String>,
    cartQuantities: Map<String, Int>,
    targetPrices: Map<String, Int>,
    compareIds: List<String>,
): List<ProductCardUiModel> = products.map {
    it.toCardUiModel(
        includeDelivery = includeDelivery,
        isSaved = it.id in savedIds,
        cartQuantity = cartQuantities[it.id] ?: 0,
        targetPriceBdt = targetPrices[it.id],
        isCompared = it.id in compareIds,
    )
}

private fun buildSavedCardModels(
    allProducts: List<GadgetProduct>,
    savedIds: Set<String>,
    cartQuantities: Map<String, Int>,
    targetPrices: Map<String, Int>,
    compareIds: List<String>,
    includeDelivery: Boolean,
): List<ProductCardUiModel> {
    if (savedIds.isEmpty()) return emptyList()
    return allProducts
        .filter { it.id in savedIds }
        .map { product ->
            product.toCardUiModel(
                includeDelivery = includeDelivery,
                isSaved = true,
                cartQuantity = cartQuantities[product.id] ?: 0,
                targetPriceBdt = targetPrices[product.id],
                isCompared = product.id in compareIds,
            )
        }
}

internal fun computeCartSummary(
    allProducts: List<GadgetProduct>,
    cartQuantities: Map<String, Int>,
    includeDelivery: Boolean,
): CartSummaryUiModel {
    if (cartQuantities.isEmpty()) return CartSummaryUiModel()
    val productMap = allProducts.associateBy { it.id }
    val cartItems = mutableListOf<CartItemUiModel>()
    val shopIds = mutableSetOf<String>()
    var totalLowest = 0
    var totalSavings = 0
    var totalCount = 0

    for ((productId, qty) in cartQuantities) {
        if (qty <= 0) continue
        val product = productMap[productId] ?: continue
        val bestOffer = product.lowestAvailableOffer(includeDelivery) ?: continue
        val unitLowest = if (includeDelivery) bestOffer.totalWithDeliveryBdt else bestOffer.priceBdt
        val unitSavings = product.maxSavingsBdt(includeDelivery)
        val lineLowest = unitLowest * qty
        val lineSavings = unitSavings * qty

        shopIds.add(bestOffer.shop.id)
        totalLowest += lineLowest
        totalSavings += lineSavings
        totalCount += qty

        cartItems.add(
            CartItemUiModel(
                productId = product.id,
                name = product.name,
                brand = product.brand,
                variant = product.variant,
                category = product.category,
                imageUrl = product.imageUrl,
                quantity = qty,
                bestShopName = bestOffer.shop.name,
                bestShopLocation = bestOffer.shop.locationNote,
                bestProductUrl = bestOffer.productUrl,
                unitLowestPriceBdt = unitLowest,
                lineLowestTotalText = formatBdt(lineLowest),
                lineSavingsText = if (lineSavings > 0) "Save ${formatBdt(lineSavings)}" else null,
            )
        )
    }

    val singleShopBundle = computeBestSingleShopBundle(
        productMap = productMap,
        cartItems = cartItems,
        splitTotalBdt = totalLowest,
        includeDelivery = includeDelivery,
    )

    return CartSummaryUiModel(
        items = cartItems,
        totalItemCount = totalCount,
        totalLowestPriceBdt = totalLowest,
        totalLowestPriceText = formatBdt(totalLowest),
        totalSavingsBdt = totalSavings,
        totalSavingsText = formatBdt(totalSavings),
        uniqueBestShopCount = shopIds.size,
        bestSingleShopBundle = singleShopBundle,
    )
}

private fun computeBestSingleShopBundle(
    productMap: Map<String, GadgetProduct>,
    cartItems: List<CartItemUiModel>,
    splitTotalBdt: Int,
    includeDelivery: Boolean,
): SingleShopBundleOption? {
    if (cartItems.size < 2) return null
    val requestedProducts = cartItems.mapNotNull { item ->
        productMap[item.productId]?.let { it to item.quantity }
    }
    if (requestedProducts.size != cartItems.size) return null

    val candidateShops = requestedProducts.first().first.availableOffers.map { it.shop }
    var bestOption: SingleShopBundleOption? = null

    for (shop in candidateShops) {
        var subtotal = 0
        var coversAll = true
        for (entry in requestedProducts) {
            val product = entry.first
            val qty = entry.second
            val offer = product.availableOffers
                .filter { it.shop.id == shop.id }
                .minByOrNull { it.priceBdt }
            if (offer == null || offer.stockStatus == StockStatus.OUT_OF_STOCK) {
                coversAll = false
                break
            }
            subtotal += offer.priceBdt * qty
        }
        if (!coversAll) continue

        val deliveryFee = if (includeDelivery) shop.deliveryFeeBdt else 0
        val total = subtotal + deliveryFee
        if (bestOption == null || total < bestOption.totalBdt) {
            bestOption = SingleShopBundleOption(
                shopName = shop.name,
                shopLocation = shop.locationNote,
                itemsSubtotalBdt = subtotal,
                deliveryFeeBdt = deliveryFee,
                totalBdt = total,
                totalText = formatBdt(total),
                extraVsSplitBdt = total - splitTotalBdt,
            )
        }
    }
    return bestOption
}

private fun GadgetProduct.toCardUiModel(
    includeDelivery: Boolean,
    isSaved: Boolean,
    cartQuantity: Int,
    targetPriceBdt: Int?,
    isCompared: Boolean,
): ProductCardUiModel {
    val lowestOffer = lowestAvailableOffer(includeDelivery)
    val lowestPrice = lowestOffer?.let {
        if (includeDelivery) it.totalWithDeliveryBdt else it.priceBdt
    }
    val savings = maxSavingsBdt(includeDelivery)
    val targetMet = targetPriceBdt != null && lowestPrice != null && lowestPrice <= targetPriceBdt
    return ProductCardUiModel(
        id = id,
        name = name,
        brand = brand,
        category = category,
        imageUrl = imageUrl,
        lowestPriceText = lowestPrice?.let(::formatBdt),
        lowestShopName = lowestOffer?.shop?.name,
        lowestShopInitials = lowestOffer?.shop?.name?.let(::computeShopInitials) ?: "BD",
        offerCount = offers.size,
        savingsText = if (savings > 0) "Save ${formatBdt(savings)}" else null,
        isSaved = isSaved,
        cartQuantity = cartQuantity,
        targetPriceBdt = targetPriceBdt,
        isTargetMet = targetMet,
        isCompared = isCompared,
    )
}

private fun computeShopInitials(name: String): String {
    val parts = name.split(" ").filter { it.isNotBlank() && it != "&" }
    return when {
        parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "BD"
    }
}

private fun specRichShopPriority(shopId: String): Int = when (shopId) {
    "apple_gadgets" -> 0
    "gadget_and_gear" -> 1
    "startech" -> 2
    "sumash_tech" -> 3
    "dazzle" -> 4
    "skyland" -> 5
    "pc_house" -> 6
    "potaka_it" -> 7
    "creatus" -> 8
    else -> 9
}
