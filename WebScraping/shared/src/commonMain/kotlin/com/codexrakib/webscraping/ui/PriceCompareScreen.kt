package com.codexrakib.webscraping.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.codexrakib.webscraping.data.AttributeFilterKey
import com.codexrakib.webscraping.data.CategoryFilterGroup
import com.codexrakib.webscraping.data.MockBdGadgetPriceRepository
import com.codexrakib.webscraping.data.RemotePriceRepository
import com.codexrakib.webscraping.data.UserDataStore
import com.codexrakib.webscraping.data.rememberIsNetworkOnline
import com.codexrakib.webscraping.data.rememberNetworkStatusProvider
import com.codexrakib.webscraping.data.rememberUserDataStore
import com.codexrakib.webscraping.model.GadgetCategory
import com.codexrakib.webscraping.model.GadgetProduct
import com.codexrakib.webscraping.model.ShopInfo
import com.codexrakib.webscraping.model.ShopTier
import com.codexrakib.webscraping.model.SortOption
import com.codexrakib.webscraping.model.formatBdt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds

private val CardShape = RoundedCornerShape(16.dp)
private val ImageStageShape = RoundedCornerShape(12.dp)
private val StorePillShape = RoundedCornerShape(8.dp)
private val LowestTagShape = RoundedCornerShape(6.dp)
private val CtaShape = RoundedCornerShape(10.dp)
private val SearchShape = RoundedCornerShape(14.dp)
private val PillChipShape = RoundedCornerShape(50)
private val BrandMarkShape = RoundedCornerShape(11.dp)

@Composable
fun PriceCompareRoute(
    userDataStore: UserDataStore = rememberUserDataStore(),
) {
    val isPreview = LocalInspectionMode.current
    val networkStatusProvider = rememberNetworkStatusProvider()
    val isNetworkOnline by rememberIsNetworkOnline()
    val repository = remember(isPreview, networkStatusProvider) {
        if (isPreview) {
            MockBdGadgetPriceRepository()
        } else {
            RemotePriceRepository(networkStatusProvider = networkStatusProvider)
        }
    }
    val viewModel: PriceCompareViewModel = viewModel(key = "price_compare") {
        PriceCompareViewModel(
            repository = repository,
            userDataStore = userDataStore,
            networkStatusProvider = networkStatusProvider,
        )
    }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(isNetworkOnline) {
        if (!isPreview) {
            viewModel.onNetworkAvailabilityChanged(isNetworkOnline)
        }
    }

    DamCompareTheme(themePreference = uiState.themePreference) {
        PriceCompareScreen(
            uiState = uiState,
            onSelectAppTab = viewModel::onSelectAppTab,
            onSearchQueryChange = viewModel::onSearchQueryChange,
            onSubmitSearch = viewModel::onSubmitSearch,
            onCategorySelected = viewModel::onCategorySelected,
            onSortSelected = viewModel::onSortSelected,
            onToggleOnlyInStock = viewModel::onToggleOnlyInStock,
            onToggleIncludeDelivery = viewModel::onToggleIncludeDelivery,
            onSelectShopTier = viewModel::onSelectShopTier,
            onToggleOfficialWarranty = viewModel::onToggleOfficialWarranty,
            onToggleAttributeFilter = viewModel::onToggleAttributeFilter,
            onClearAttributeFilters = viewModel::onClearAttributeFilters,
            onSetShowFilterSheet = viewModel::onSetShowFilterSheet,
            onApplyPriceRange = viewModel::onApplyPriceRange,
            onResetAllFilters = viewModel::onResetAllFilters,
            onRefresh = viewModel::onRefresh,
            onRetry = viewModel::onRetry,
            onToggleSaved = viewModel::onToggleSaved,
            onAddToCart = viewModel::onAddToCart,
            onToggleCart = viewModel::onToggleCart,
            onUpdateCartQuantity = viewModel::onUpdateCartQuantity,
            onRemoveFromCart = viewModel::onRemoveFromCart,
            onClearCart = viewModel::onClearCart,
            onSelectProduct = viewModel::onSelectProduct,
            onEnsureProductSpecsLoaded = viewModel::onEnsureProductSpecsLoaded,
            onSelectDetailTab = viewModel::onSelectDetailTab,
            onClearSelectedProduct = viewModel::onClearSelectedProduct,
            onSetShowTrackedShops = viewModel::onSetShowTrackedShops,
            onCycleThemePreference = viewModel::onCycleThemePreference,
            onSetTargetPrice = viewModel::onSetTargetPrice,
            onToggleCompareProduct = viewModel::onToggleCompareProduct,
            onSwapCompareProducts = viewModel::onSwapCompareProducts,
            onOpenSideBySideCompare = viewModel::onOpenSideBySideCompare,
            onClearCompareSelection = viewModel::onClearCompareSelection,
            onUpdateServerUrl = viewModel::onUpdateServerUrl,
            onLoadMoreProducts = viewModel::onLoadMoreProducts,
            onSearchCompareProducts = viewModel::onSearchCompareProducts,
        )
    }
}

@Suppress("DEPRECATION")
@Composable
fun PriceCompareScreen(
    uiState: PriceCompareUiState,
    onSelectAppTab: (AppTab) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onCategorySelected: (GadgetCategory) -> Unit,
    onSortSelected: (SortOption) -> Unit,
    onToggleOnlyInStock: () -> Unit,
    onToggleIncludeDelivery: () -> Unit,
    onSelectShopTier: (ShopTier?) -> Unit,
    onToggleOfficialWarranty: () -> Unit,
    onResetAllFilters: () -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onToggleSaved: (String) -> Unit,
    onAddToCart: (String) -> Unit,
    onToggleCart: (String) -> Unit,
    onUpdateCartQuantity: (String, Int) -> Unit,
    onRemoveFromCart: (String) -> Unit,
    onClearCart: () -> Unit,
    onSelectProduct: (String, DetailTab) -> Unit,
    onSelectDetailTab: (DetailTab) -> Unit,
    onClearSelectedProduct: () -> Unit,
    onSetShowTrackedShops: (Boolean) -> Unit,
    onCycleThemePreference: () -> Unit = {},
    onSetTargetPrice: (String, Int?) -> Unit = { _, _ -> },
    onToggleCompareProduct: (String) -> Unit = {},
    onSwapCompareProducts: () -> Unit = {},
    onOpenSideBySideCompare: (String?) -> Unit = {},
    onClearCompareSelection: () -> Unit = {},
    onUpdateServerUrl: (String) -> Unit = {},
    onToggleAttributeFilter: (AttributeFilterKey, String) -> Unit = { _, _ -> },
    onClearAttributeFilters: () -> Unit = {},
    onSetShowFilterSheet: (Boolean) -> Unit = {},
    onApplyPriceRange: (Int?, Int?) -> Unit = { _, _ -> },
    onEnsureProductSpecsLoaded: (String) -> Unit = {},
    onLoadMoreProducts: () -> Unit = {},
    onSearchCompareProducts: (String) -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    var exitArmed by remember { mutableStateOf(false) }
    var targetEditorProductId by remember { mutableStateOf<String?>(null) }
    var homeScrollToTopNonce by remember { mutableStateOf(0) }

    val handleTabClick: (AppTab) -> Unit = { tab ->
        if (tab == AppTab.HOME && uiState.activeAppTab == AppTab.HOME) {
            homeScrollToTopNonce++
        }
        onSelectAppTab(tab)
    }

    val showStatusSnackbar: (String) -> Unit = { message ->
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short,
            )
        }
    }

    val copyDealSummary: (GadgetProduct) -> Unit = { product ->
        val text = buildDealSummaryText(product, uiState.includeDeliveryInCompare)
        clipboardManager.setText(AnnotatedString(text))
        showStatusSnackbar("Deal summary copied")
    }

    val copyBasketSummary: () -> Unit = {
        val text = buildCartSummaryText(uiState.cartSummary, uiState.includeDeliveryInCompare)
        clipboardManager.setText(AnnotatedString(text))
        showStatusSnackbar("Smart Cart summary copied")
    }

    LaunchedEffect(exitArmed) {
        if (exitArmed) {
            delay(2.seconds)
            exitArmed = false
            snackbarHostState.currentSnackbarData?.dismiss()
        }
    }

    LaunchedEffect(uiState.activeAppTab, uiState.selectedProduct?.id, uiState.showTrackedShopsSheet) {
        if (exitArmed) {
            exitArmed = false
            snackbarHostState.currentSnackbarData?.dismiss()
        }
    }

    val isBackInterceptEnabled = uiState.showTrackedShopsSheet ||
        uiState.selectedProduct != null ||
        uiState.activeAppTab != AppTab.HOME ||
        (supportsPlatformBackExitPrompt && !exitArmed)

    PlatformBackHandler(
        enabled = isBackInterceptEnabled,
        onBack = {
            when {
                uiState.showTrackedShopsSheet -> onSetShowTrackedShops(false)
                uiState.selectedProduct != null -> onClearSelectedProduct()
                uiState.activeAppTab != AppTab.HOME -> onSelectAppTab(AppTab.HOME)
                supportsPlatformBackExitPrompt && !exitArmed -> {
                    exitArmed = true
                    coroutineScope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(
                            message = "Press back again to exit",
                            duration = SnackbarDuration.Short,
                        )
                    }
                }
            }
        },
    )

    CompositionLocalProvider(LocalImageProxyBaseUrl provides uiState.serverUrl) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = AppColors.Background,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                        )
                    )
                    .imePadding(),
                contentAlignment = Alignment.TopCenter,
            ) {
                val isWideLayout = maxWidth >= 860.dp
                val showScrollArrows = maxWidth >= 600.dp
                val savedCount = uiState.savedProductIds.size
                val cartCount = uiState.cartSummary.totalItemCount
                val compareCount = uiState.compareIds.size

                if (isWideLayout) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 1480.dp)
                            .fillMaxSize()
                            .navigationBarsPadding(),
                    ) {
                    AppNavigationRail(
                        activeTab = uiState.activeAppTab,
                        compareCount = compareCount,
                        savedCount = savedCount,
                        cartCount = cartCount,
                        onSelectTab = handleTabClick,
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        TopHeaderBar(
                            trackedShopCount = uiState.trackedShops.size,
                            themePreference = uiState.themePreference,
                            onCycleThemePreference = onCycleThemePreference,
                            onOpenTrackedShops = { onSetShowTrackedShops(true) },
                        )

                        if (uiState.activeAppTab == AppTab.HOME) {
                            CategoryIconStrip(
                                selectedCategory = uiState.selectedCategory,
                                onCategorySelected = onCategorySelected,
                                showScrollArrows = showScrollArrows,
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 16.dp, end = 16.dp, top = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            if (uiState.activeAppTab == AppTab.HOME) {
                                val sidebarWidth = if (this@BoxWithConstraints.maxWidth >= 1140.dp) 244.dp else 212.dp
                                WebFiltersSidebar(
                                    filterGroups = uiState.availableFilterGroups,
                                    selectedAttributeFilters = uiState.selectedAttributeFilters,
                                    minPriceBdt = uiState.minPriceBdt,
                                    maxPriceBdt = uiState.maxPriceBdt,
                                    sortOption = uiState.sortOption,
                                    onlyInStock = uiState.onlyInStock,
                                    onlyOfficialWarranty = uiState.onlyOfficialWarranty,
                                    selectedShopTier = uiState.selectedShopTier,
                                    includeDeliveryInCompare = uiState.includeDeliveryInCompare,
                                    onApplyPriceRange = onApplyPriceRange,
                                    onSortSelected = onSortSelected,
                                    onToggleOnlyInStock = onToggleOnlyInStock,
                                    onToggleOfficialWarranty = onToggleOfficialWarranty,
                                    onSelectShopTier = onSelectShopTier,
                                    onToggleIncludeDelivery = onToggleIncludeDelivery,
                                    onToggleAttributeFilter = onToggleAttributeFilter,
                                    onResetAllFilters = onResetAllFilters,
                                    modifier = Modifier
                                        .width(sidebarWidth)
                                        .fillMaxHeight()
                                        .padding(bottom = 16.dp),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1.05f)
                                    .fillMaxHeight(),
                            ) {
                                when (uiState.activeAppTab) {
                                    AppTab.HOME -> CatalogPane(
                                        uiState = uiState,
                                        includeScrollableTopHeader = false,
                                        showCategoryScrollArrows = showScrollArrows,
                                        scrollToTopNonce = homeScrollToTopNonce,
                                        onOpenTrackedShops = { onSetShowTrackedShops(true) },
                                        onCycleThemePreference = onCycleThemePreference,
                                        onSearchQueryChange = onSearchQueryChange,
                                        onSubmitSearch = onSubmitSearch,
                                        onCategorySelected = onCategorySelected,
                                        onSortSelected = onSortSelected,
                                        onToggleAttributeFilter = onToggleAttributeFilter,
                                        onClearAttributeFilters = onClearAttributeFilters,
                                        onOpenFilterSheet = { onSetShowFilterSheet(true) },
                                        onResetAllFilters = onResetAllFilters,
                                        onRefresh = onRefresh,
                                        onRetry = onRetry,
                                        onLoadMore = onLoadMoreProducts,
                                        onSelectProduct = onSelectProduct,
                                        onToggleSaved = onToggleSaved,
                                        onToggleCart = onToggleCart,
                                        onToggleCompare = onToggleCompareProduct,
                                        modifier = Modifier.fillMaxSize(),
                                    )

                                    AppTab.COMPARE -> {
                                        val comparePool = uiState.allCatalogProducts.ifEmpty { uiState.products }
                                        val selectedCompareProducts = uiState.compareIds.mapNotNull { id ->
                                            comparePool.firstOrNull { it.id == id }
                                        }
                                        SpecCompareScreen(
                                            selectedProducts = selectedCompareProducts,
                                            allProducts = comparePool,
                                            remotePickerResults = uiState.comparePickerResults,
                                            isCompareSearching = uiState.isCompareSearching,
                                            includeDelivery = uiState.includeDeliveryInCompare,
                                            onSearchCompareProducts = onSearchCompareProducts,
                                            onEnsureProductSpecsLoaded = onEnsureProductSpecsLoaded,
                                            onToggleCompareProduct = onToggleCompareProduct,
                                            onSwapCompareProducts = onSwapCompareProducts,
                                            onClearCompare = onClearCompareSelection,
                                            onOpenProduct = { productId ->
                                                onSelectProduct(productId, DetailTab.PRICES)
                                            },
                                            onExploreHome = { onSelectAppTab(AppTab.HOME) },
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }

                                    AppTab.SAVED -> SavedGadgetsScreen(
                                        savedCards = uiState.savedCardModels,
                                        selectedProductId = uiState.selectedProduct?.id,
                                        onSelectProduct = onSelectProduct,
                                        onToggleSaved = onToggleSaved,
                                        onToggleCart = onToggleCart,
                                        onToggleCompare = onToggleCompareProduct,
                                        onExploreHome = { onSelectAppTab(AppTab.HOME) },
                                    )

                                    AppTab.CART -> SmartCartScreen(
                                        cartSummary = uiState.cartSummary,
                                        includeDelivery = uiState.includeDeliveryInCompare,
                                        onToggleIncludeDelivery = onToggleIncludeDelivery,
                                        onUpdateQuantity = onUpdateCartQuantity,
                                        onRemoveItem = onRemoveFromCart,
                                        onClearCart = onClearCart,
                                        onCopyBasketSummary = copyBasketSummary,
                                        onOpenProduct = { productId ->
                                            onSelectProduct(productId, DetailTab.PRICES)
                                        },
                                        onExploreHome = { onSelectAppTab(AppTab.HOME) },
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .padding(bottom = 16.dp),
                                shape = CardShape,
                                color = AppColors.Background,
                                border = BorderStroke(1.dp, AppColors.Border),
                            ) {
                                val selected = uiState.selectedProduct ?: uiState.products.firstOrNull()
                                LaunchedEffect(selected?.id, uiState.isLiveFeed) {
                                    if (selected != null && uiState.isLiveFeed) {
                                        onEnsureProductSpecsLoaded(selected.id)
                                    }
                                }
                                if (selected != null) {
                                    ProductDetailPane(
                                        product = selected,
                                        activeTab = uiState.activeDetailTab,
                                        includeDelivery = uiState.includeDeliveryInCompare,
                                        isSaved = selected.id in uiState.savedProductIds,
                                        cartQuantity = uiState.cartQuantities[selected.id] ?: 0,
                                        targetPriceBdt = uiState.targetPrices[selected.id],
                                        isCompared = selected.id in uiState.compareIds,
                                        showBackButton = false,
                                        onBack = onClearSelectedProduct,
                                        onToggleIncludeDelivery = onToggleIncludeDelivery,
                                        onToggleSaved = { onToggleSaved(selected.id) },
                                        onAddToCart = { onAddToCart(selected.id) },
                                        onUpdateCartQuantity = { delta ->
                                            onUpdateCartQuantity(selected.id, delta)
                                        },
                                        onOpenTargetPrice = { targetEditorProductId = selected.id },
                                        onOpenSideBySideCompare = { onOpenSideBySideCompare(selected.id) },
                                        onCopyDealSummary = { copyDealSummary(selected) },
                                        isLoadingSpecs = uiState.isLoadingSpecs,
                                    )
                                } else {
                                    EmptyDetailPlaceholder()
                                }
                            }
                        }
                    }
                }
            } else {
                val selected = uiState.selectedProduct
                Column(modifier = Modifier.fillMaxSize()) {
                    if (selected != null) {
                        ProductDetailPane(
                            product = selected,
                            activeTab = uiState.activeDetailTab,
                            includeDelivery = uiState.includeDeliveryInCompare,
                            isSaved = selected.id in uiState.savedProductIds,
                            cartQuantity = uiState.cartQuantities[selected.id] ?: 0,
                            targetPriceBdt = uiState.targetPrices[selected.id],
                            isCompared = selected.id in uiState.compareIds,
                            showBackButton = true,
                            onBack = onClearSelectedProduct,
                            onToggleIncludeDelivery = onToggleIncludeDelivery,
                            onToggleSaved = { onToggleSaved(selected.id) },
                            onAddToCart = { onAddToCart(selected.id) },
                            onUpdateCartQuantity = { delta ->
                                onUpdateCartQuantity(selected.id, delta)
                            },
                            onOpenTargetPrice = { targetEditorProductId = selected.id },
                            onOpenSideBySideCompare = { onOpenSideBySideCompare(selected.id) },
                            onCopyDealSummary = { copyDealSummary(selected) },
                            isLoadingSpecs = uiState.isLoadingSpecs,
                            modifier = Modifier
                                .weight(1f)
                                .navigationBarsPadding(),
                        )
                    } else {
                        Box(modifier = Modifier.weight(1f)) {
                            when (uiState.activeAppTab) {
                                AppTab.HOME -> CatalogPane(
                                    uiState = uiState,
                                    includeScrollableTopHeader = true,
                                    showCategoryScrollArrows = showScrollArrows,
                                    scrollToTopNonce = homeScrollToTopNonce,
                                    onOpenTrackedShops = { onSetShowTrackedShops(true) },
                                    onCycleThemePreference = onCycleThemePreference,
                                    onSearchQueryChange = onSearchQueryChange,
                                    onSubmitSearch = onSubmitSearch,
                                    onCategorySelected = onCategorySelected,
                                    onSortSelected = onSortSelected,
                                    onToggleAttributeFilter = onToggleAttributeFilter,
                                    onClearAttributeFilters = onClearAttributeFilters,
                                    onOpenFilterSheet = { onSetShowFilterSheet(true) },
                                    onResetAllFilters = onResetAllFilters,
                                    onRefresh = onRefresh,
                                    onRetry = onRetry,
                                    onLoadMore = onLoadMoreProducts,
                                    onSelectProduct = onSelectProduct,
                                    onToggleSaved = onToggleSaved,
                                    onToggleCart = onToggleCart,
                                    onToggleCompare = onToggleCompareProduct,
                                    modifier = Modifier.fillMaxSize(),
                                )

                                AppTab.COMPARE -> Column(modifier = Modifier.fillMaxSize()) {
                                    TopHeaderBar(
                                        trackedShopCount = uiState.trackedShops.size,
                                        themePreference = uiState.themePreference,
                                        onCycleThemePreference = onCycleThemePreference,
                                        onOpenTrackedShops = { onSetShowTrackedShops(true) },
                                    )
                                    val comparePool = uiState.allCatalogProducts.ifEmpty { uiState.products }
                                    val selectedCompareProducts = uiState.compareIds.mapNotNull { id ->
                                        comparePool.firstOrNull { it.id == id }
                                    }
                                    SpecCompareScreen(
                                        selectedProducts = selectedCompareProducts,
                                        allProducts = comparePool,
                                        remotePickerResults = uiState.comparePickerResults,
                                        isCompareSearching = uiState.isCompareSearching,
                                        includeDelivery = uiState.includeDeliveryInCompare,
                                        onSearchCompareProducts = onSearchCompareProducts,
                                        onEnsureProductSpecsLoaded = onEnsureProductSpecsLoaded,
                                        onToggleCompareProduct = onToggleCompareProduct,
                                        onSwapCompareProducts = onSwapCompareProducts,
                                        onClearCompare = onClearCompareSelection,
                                        onOpenProduct = { productId ->
                                            onSelectProduct(productId, DetailTab.PRICES)
                                        },
                                        onExploreHome = { onSelectAppTab(AppTab.HOME) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }

                                AppTab.SAVED -> Column(modifier = Modifier.fillMaxSize()) {
                                    TopHeaderBar(
                                        trackedShopCount = uiState.trackedShops.size,
                                        themePreference = uiState.themePreference,
                                        onCycleThemePreference = onCycleThemePreference,
                                        onOpenTrackedShops = { onSetShowTrackedShops(true) },
                                    )
                                    SavedGadgetsScreen(
                                        savedCards = uiState.savedCardModels,
                                        selectedProductId = null,
                                        onSelectProduct = onSelectProduct,
                                        onToggleSaved = onToggleSaved,
                                        onToggleCart = onToggleCart,
                                        onToggleCompare = onToggleCompareProduct,
                                        onExploreHome = { onSelectAppTab(AppTab.HOME) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }

                                AppTab.CART -> Column(modifier = Modifier.fillMaxSize()) {
                                    TopHeaderBar(
                                        trackedShopCount = uiState.trackedShops.size,
                                        themePreference = uiState.themePreference,
                                        onCycleThemePreference = onCycleThemePreference,
                                        onOpenTrackedShops = { onSetShowTrackedShops(true) },
                                    )
                                    SmartCartScreen(
                                        cartSummary = uiState.cartSummary,
                                        includeDelivery = uiState.includeDeliveryInCompare,
                                        onToggleIncludeDelivery = onToggleIncludeDelivery,
                                        onUpdateQuantity = onUpdateCartQuantity,
                                        onRemoveItem = onRemoveFromCart,
                                        onClearCart = onClearCart,
                                        onCopyBasketSummary = copyBasketSummary,
                                        onOpenProduct = { productId ->
                                            onSelectProduct(productId, DetailTab.PRICES)
                                        },
                                        onExploreHome = { onSelectAppTab(AppTab.HOME) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }

                            SnackbarHost(
                                hostState = snackbarHostState,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                            ) { data ->
                                Snackbar(
                                    snackbarData = data,
                                    containerColor = AppColors.TextPrimary,
                                    contentColor = AppColors.Background,
                                    shape = RoundedCornerShape(12.dp),
                                )
                            }
                        }

                        AppBottomBar(
                            activeTab = uiState.activeAppTab,
                            compareCount = compareCount,
                            savedCount = savedCount,
                            cartCount = cartCount,
                            onSelectTab = handleTabClick,
                        )
                    }
                }
            }

            if (isWideLayout || uiState.selectedProduct != null) {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = 16.dp, end = 16.dp, bottom = 72.dp),
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = AppColors.TextPrimary,
                        contentColor = AppColors.Background,
                        shape = RoundedCornerShape(12.dp),
                    )
                }
            }

            if (uiState.showTrackedShopsSheet) {
                TrackedShopsDialog(
                    shops = uiState.trackedShops,
                    serverUrl = uiState.serverUrl,
                    isLiveFeed = uiState.isLiveFeed,
                    onUpdateServerUrl = onUpdateServerUrl,
                    onDismiss = { onSetShowTrackedShops(false) },
                )
            }

            if (uiState.showFilterSheet) {
                CategoryFiltersDialog(
                    category = uiState.selectedCategory,
                    filterGroups = uiState.availableFilterGroups,
                    selectedAttributes = uiState.selectedAttributeFilters,
                    sortOption = uiState.sortOption,
                    onlyInStock = uiState.onlyInStock,
                    onlyOfficialWarranty = uiState.onlyOfficialWarranty,
                    selectedShopTier = uiState.selectedShopTier,
                    includeDeliveryInCompare = uiState.includeDeliveryInCompare,
                    minPriceBdt = uiState.minPriceBdt,
                    maxPriceBdt = uiState.maxPriceBdt,
                    matchingCount = if (uiState.hasMoreProducts && uiState.totalMatchingCount > uiState.cardModels.size) {
                        uiState.totalMatchingCount
                    } else {
                        uiState.cardModels.size
                    },
                    onSortSelected = onSortSelected,
                    onToggleOnlyInStock = onToggleOnlyInStock,
                    onToggleOfficialWarranty = onToggleOfficialWarranty,
                    onSelectShopTier = onSelectShopTier,
                    onToggleIncludeDelivery = onToggleIncludeDelivery,
                    onApplyPriceRange = onApplyPriceRange,
                    onToggleAttribute = onToggleAttributeFilter,
                    onClearFilters = onResetAllFilters,
                    onDismiss = { onSetShowFilterSheet(false) },
                )
            }

            val editingProduct = targetEditorProductId?.let { editId ->
                uiState.allCatalogProducts.firstOrNull { it.id == editId }
                    ?: uiState.selectedProduct?.takeIf { it.id == editId }
            }
            if (editingProduct != null) {
                val lowestOffer = editingProduct.lowestAvailableOffer(uiState.includeDeliveryInCompare)
                val currentLowest = lowestOffer?.let {
                    if (uiState.includeDeliveryInCompare) it.totalWithDeliveryBdt else it.priceBdt
                }
                TargetPriceDialog(
                    productName = editingProduct.name,
                    currentLowestBdt = currentLowest,
                    existingTargetBdt = uiState.targetPrices[editingProduct.id],
                    onSaveTarget = { newTarget ->
                        onSetTargetPrice(editingProduct.id, newTarget)
                        targetEditorProductId = null
                        showStatusSnackbar(
                            if (newTarget != null) {
                                "Target set: ${formatBdt(newTarget)}"
                            } else {
                                "Target alert cleared"
                            }
                        )
                    },
                    onDismiss = { targetEditorProductId = null },
                )
            }
        }

            // Subtle tinted protection scrim behind the status bar matching header background so icons stay crisp while scrolling
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(AppColors.Background.copy(alpha = 0.94f)),
            )
        }
    }
    }
}

@Composable
private fun AppBottomBar(
    activeTab: AppTab,
    compareCount: Int,
    savedCount: Int,
    cartCount: Int,
    onSelectTab: (AppTab) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(color = AppColors.Border)
        NavigationBar(
            containerColor = AppColors.Surface,
            tonalElevation = 0.dp,
        ) {
            AppTab.entries.forEach { tab ->
                val isSelected = tab == activeTab
                val badgeCount = when (tab) {
                    AppTab.HOME -> 0
                    AppTab.COMPARE -> compareCount
                    AppTab.SAVED -> savedCount
                    AppTab.CART -> cartCount
                }
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onSelectTab(tab) },
                    icon = {
                        NavTabIcon(
                            tab = tab,
                            isSelected = isSelected,
                            badgeCount = badgeCount,
                        )
                    },
                    label = {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = AppColors.EmeraldDark,
                        selectedTextColor = AppColors.EmeraldDark,
                        indicatorColor = AppColors.EmeraldSoft,
                        unselectedIconColor = AppColors.TextSecondary,
                        unselectedTextColor = AppColors.TextSecondary,
                    ),
                )
            }
        }
    }
}

@Composable
private fun AppNavigationRail(
    activeTab: AppTab,
    compareCount: Int,
    savedCount: Int,
    cartCount: Int,
    onSelectTab: (AppTab) -> Unit,
) {
    Row(modifier = Modifier.fillMaxHeight()) {
        NavigationRail(
            containerColor = AppColors.Surface,
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            AppTab.entries.forEach { tab ->
                val isSelected = tab == activeTab
                val badgeCount = when (tab) {
                    AppTab.HOME -> 0
                    AppTab.COMPARE -> compareCount
                    AppTab.SAVED -> savedCount
                    AppTab.CART -> cartCount
                }
                NavigationRailItem(
                    selected = isSelected,
                    onClick = { onSelectTab(tab) },
                    icon = {
                        NavTabIcon(
                            tab = tab,
                            isSelected = isSelected,
                            badgeCount = badgeCount,
                        )
                    },
                    label = {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        )
                    },
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = AppColors.EmeraldDark,
                        selectedTextColor = AppColors.EmeraldDark,
                        indicatorColor = AppColors.EmeraldSoft,
                        unselectedIconColor = AppColors.TextSecondary,
                        unselectedTextColor = AppColors.TextSecondary,
                    ),
                )
            }
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(AppColors.Border),
        )
    }
}

@Composable
private fun NavTabIcon(
    tab: AppTab,
    isSelected: Boolean,
    badgeCount: Int,
) {
    val icon: ImageVector = when (tab) {
        AppTab.HOME -> UiIcons.Home
        AppTab.COMPARE -> UiIcons.CompareArrows
        AppTab.SAVED -> if (isSelected) UiIcons.HeartFilled else UiIcons.HeartOutline
        AppTab.CART -> UiIcons.Cart
    }
    BadgedBox(
        badge = {
            if (badgeCount > 0) {
                Badge(
                    containerColor = AppColors.Emerald,
                    contentColor = Color.White,
                ) {
                    Text(if (badgeCount > 99) "99+" else "$badgeCount")
                }
            }
        },
    ) {
        Icon(
            imageVector = icon,
            contentDescription = tab.label,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun TopHeaderBar(
    trackedShopCount: Int,
    themePreference: ThemePreference,
    onCycleThemePreference: () -> Unit,
    onOpenTrackedShops: () -> Unit,
    horizontalPadding: Dp = 16.dp,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(BrandMarkShape)
                    .background(AppColors.Emerald),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "৳",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                )
            }

            Text(
                text = "DamCompare",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 19.sp,
                ),
                fontWeight = FontWeight.ExtraBold,
                color = AppColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = onCycleThemePreference,
                shape = CircleShape,
                color = AppColors.Surface,
                border = BorderStroke(1.dp, AppColors.Border),
                modifier = Modifier.size(34.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (themePreference == ThemePreference.DARK) UiIcons.Moon else UiIcons.Sun,
                        contentDescription = "Theme: ${themePreference.label}",
                        tint = AppColors.TextPrimary,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }

            Surface(
                onClick = onOpenTrackedShops,
                shape = PillChipShape,
                color = AppColors.Surface,
                border = BorderStroke(1.dp, AppColors.Border),
            ) {
                Text(
                    text = "$trackedShopCount Shops",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.TextPrimary,
                    maxLines = 1,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CatalogPane(
    uiState: PriceCompareUiState,
    includeScrollableTopHeader: Boolean,
    showCategoryScrollArrows: Boolean,
    scrollToTopNonce: Int = 0,
    onOpenTrackedShops: () -> Unit,
    onCycleThemePreference: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onCategorySelected: (GadgetCategory) -> Unit,
    onSortSelected: (SortOption) -> Unit,
    onToggleAttributeFilter: (AttributeFilterKey, String) -> Unit,
    onClearAttributeFilters: () -> Unit,
    onOpenFilterSheet: () -> Unit,
    onResetAllFilters: () -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onSelectProduct: (String, DetailTab) -> Unit,
    onToggleSaved: (String) -> Unit,
    onToggleCart: (String) -> Unit,
    onToggleCompare: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val gridState = rememberLazyGridState()
    val focusManager = LocalFocusManager.current
    val horizontalPad = if (includeScrollableTopHeader) 16.dp else 0.dp
    val selectedProductId = if (!includeScrollableTopHeader) uiState.selectedProduct?.id else null

    var headerHeightPx by remember { mutableStateOf(0) }
    var headerOffsetPx by remember { mutableStateOf(0f) }
    var isSearchFocused by remember { mutableStateOf(false) }

    PlatformBackHandler(
        enabled = isSearchFocused && !uiState.showTrackedShopsSheet && !uiState.showFilterSheet,
        onBack = {
            focusManager.clearFocus()
            isSearchFocused = false
        },
    )

    LaunchedEffect(scrollToTopNonce) {
        if (scrollToTopNonce > 0) {
            headerOffsetPx = 0f
            gridState.animateScrollToItem(0)
        }
    }

    val collapsibleHeaderNestedScroll = remember(includeScrollableTopHeader) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!includeScrollableTopHeader || headerHeightPx <= 0) return Offset.Zero
                val delta = available.y
                if (delta < 0f && headerOffsetPx > -headerHeightPx.toFloat()) {
                    val prevOffset = headerOffsetPx
                    val nextOffset = (prevOffset + delta).coerceIn(-headerHeightPx.toFloat(), 0f)
                    headerOffsetPx = nextOffset
                    return Offset(0f, nextOffset - prevOffset)
                }
                if (
                    delta > 0f &&
                    headerOffsetPx < 0f &&
                    gridState.firstVisibleItemIndex == 0 &&
                    gridState.firstVisibleItemScrollOffset == 0
                ) {
                    val prevOffset = headerOffsetPx
                    val nextOffset = (prevOffset + delta).coerceIn(-headerHeightPx.toFloat(), 0f)
                    headerOffsetPx = nextOffset
                    return Offset(0f, nextOffset - prevOffset)
                }
                return Offset.Zero
            }
        }
    }

    Column(
        modifier = modifier.nestedScroll(collapsibleHeaderNestedScroll),
    ) {
        if (includeScrollableTopHeader) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clipToBounds()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints.copy(minHeight = 0))
                        headerHeightPx = placeable.height
                        headerOffsetPx = headerOffsetPx.coerceIn(-placeable.height.toFloat(), 0f)
                        val visibleHeight = (placeable.height + headerOffsetPx.roundToInt())
                            .coerceIn(0, placeable.height)
                        layout(placeable.width, visibleHeight) {
                            placeable.placeRelative(0, headerOffsetPx.roundToInt())
                        }
                    }
                    .padding(horizontal = horizontalPad),
            ) {
                TopHeaderBar(
                    trackedShopCount = uiState.trackedShops.size,
                    themePreference = uiState.themePreference,
                    onCycleThemePreference = onCycleThemePreference,
                    onOpenTrackedShops = onOpenTrackedShops,
                    horizontalPadding = 0.dp,
                )
            }
        }

        Box(modifier = Modifier.padding(horizontal = horizontalPad)) {
            StickySearchAndFiltersBar(
                searchQuery = uiState.searchQuery,
                isSearching = uiState.isSearching || (uiState.isLoading && uiState.searchQuery.isNotBlank()),
                isSearchFocused = isSearchFocused,
                showInlineFilters = includeScrollableTopHeader,
                selectedCategory = uiState.selectedCategory,
                showCategoryScrollArrows = showCategoryScrollArrows,
                sortOption = uiState.sortOption,
                onlyInStock = uiState.onlyInStock,
                onlyOfficialWarranty = uiState.onlyOfficialWarranty,
                selectedShopTier = uiState.selectedShopTier,
                includeDeliveryInCompare = uiState.includeDeliveryInCompare,
                minPriceBdt = uiState.minPriceBdt,
                maxPriceBdt = uiState.maxPriceBdt,
                onCategorySelected = onCategorySelected,
                onSortSelected = onSortSelected,
                onSearchQueryChange = onSearchQueryChange,
                onSubmitSearch = { submitted ->
                    focusManager.clearFocus()
                    isSearchFocused = false
                    onSubmitSearch(submitted)
                },
                onSearchFocusChanged = { focused -> isSearchFocused = focused },
                onCloseSearchFocus = {
                    focusManager.clearFocus()
                    isSearchFocused = false
                },
                filterGroups = uiState.availableFilterGroups,
                selectedAttributeFilters = uiState.selectedAttributeFilters,
                onToggleAttributeFilter = onToggleAttributeFilter,
                onClearAttributeFilters = onClearAttributeFilters,
                onOpenFilterSheet = onOpenFilterSheet,
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Adaptive(minSize = 152.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = horizontalPad, end = horizontalPad, top = 4.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!uiState.isOffline && (uiState.errorMessage == null || uiState.cardModels.isNotEmpty())) {
                item(
                    key = "results_summary",
                    contentType = "results_summary",
                    span = { GridItemSpan(maxLineSpan) },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = when {
                                uiState.isSearching -> "Searching BD stores..."
                                uiState.isLoading && uiState.cardModels.isEmpty() -> "Loading BD gadget prices..."
                                uiState.isLiveFeed && uiState.hasMoreProducts && uiState.totalMatchingCount > uiState.cardModels.size ->
                                    "${uiState.cardModels.size} / ${uiState.totalMatchingCount} gadgets (Live)"
                                uiState.isLiveFeed -> "${uiState.cardModels.size} gadgets found (Live BD scraper)"
                                else -> "${uiState.cardModels.size} gadgets found (Demo feed)"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = AppColors.TextSecondary,
                        )
                        Text(
                            text = "Sorted by ${uiState.sortOption.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = AppColors.EmeraldDark,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            when {
                uiState.isOffline || (uiState.errorMessage != null && uiState.cardModels.isEmpty()) -> {
                    item(
                        key = "error_state",
                        contentType = "error_state",
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        CatalogStatusPlaceholder(
                            title = when {
                                uiState.isOffline -> "No Internet Connection"
                                uiState.isServerUnreachable -> "Server Unreachable"
                                else -> "Could not load prices"
                            },
                            subtitle = uiState.errorMessage ?: "Please check your Wi-Fi or mobile data and tap Retry.",
                            buttonLabel = "Retry",
                            onAction = onRetry,
                            secondaryButtonLabel = if (uiState.isServerUnreachable) "Server URL" else null,
                            onSecondaryAction = if (uiState.isServerUnreachable) onOpenTrackedShops else null,
                        )
                    }
                }

                (uiState.isLoading || uiState.isSearching) && uiState.cardModels.isEmpty() -> {
                    items(
                        count = 6,
                        key = { index -> "skeleton_$index" },
                        contentType = { "skeleton_card" },
                    ) {
                        SkeletonProductGridCard()
                    }
                }

                uiState.cardModels.isEmpty() -> {
                    item(
                        key = "empty_state",
                        contentType = "empty_state",
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        CatalogStatusPlaceholder(
                            title = "No matching gadgets found",
                            subtitle = "Try another keyword, shop tier, or reset active filters.",
                            buttonLabel = "Reset All Filters",
                            onAction = onResetAllFilters,
                        )
                    }
                }

                else -> {
                    items(
                        items = uiState.cardModels,
                        key = { it.id },
                        contentType = { "product_card" },
                    ) { card ->
                        ProductCompareGridCard(
                            card = card,
                            isSelected = card.id == selectedProductId,
                            onSelectProduct = onSelectProduct,
                            onToggleSaved = onToggleSaved,
                            onToggleCart = onToggleCart,
                            onToggleCompare = onToggleCompare,
                        )
                    }

                    if (uiState.hasMoreProducts) {
                        item(
                            key = "load_more_footer",
                            contentType = "load_more",
                            span = { GridItemSpan(maxLineSpan) },
                        ) {
                            val remaining = (uiState.totalMatchingCount - uiState.cardModels.size).coerceAtLeast(1)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                OutlinedButton(
                                    onClick = onLoadMore,
                                    enabled = !uiState.isLoadingMore,
                                    shape = CtaShape,
                                ) {
                                    Text(
                                        text = if (uiState.isLoadingMore) "Loading more..." else "Load More ($remaining remaining)",
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }

            if (isSearchFocused && uiState.searchSuggestions.isNotEmpty()) {
                SearchSuggestionsOverlay(
                    query = uiState.searchQuery,
                    category = uiState.selectedCategory,
                    suggestions = uiState.searchSuggestions,
                    horizontalPadding = horizontalPad,
                    onSelectSuggestion = { suggestion ->
                        focusManager.clearFocus()
                        isSearchFocused = false
                        onSubmitSearch(suggestion)
                    },
                    onFillSuggestion = { suggestion ->
                        onSearchQueryChange(suggestion)
                    },
                    onDismiss = {
                        focusManager.clearFocus()
                        isSearchFocused = false
                    },
                )
            }
        }
    }
}

@Composable
private fun StickySearchAndFiltersBar(
    searchQuery: String,
    isSearching: Boolean,
    isSearchFocused: Boolean,
    showInlineFilters: Boolean,
    selectedCategory: GadgetCategory,
    showCategoryScrollArrows: Boolean,
    sortOption: SortOption,
    onlyInStock: Boolean,
    onlyOfficialWarranty: Boolean,
    selectedShopTier: ShopTier?,
    includeDeliveryInCompare: Boolean,
    minPriceBdt: Int?,
    maxPriceBdt: Int?,
    onCategorySelected: (GadgetCategory) -> Unit,
    onSortSelected: (SortOption) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onSearchFocusChanged: (Boolean) -> Unit,
    onCloseSearchFocus: () -> Unit,
    filterGroups: List<CategoryFilterGroup>,
    selectedAttributeFilters: Map<AttributeFilterKey, Set<String>>,
    onToggleAttributeFilter: (AttributeFilterKey, String) -> Unit,
    onClearAttributeFilters: () -> Unit,
    onOpenFilterSheet: () -> Unit,
) {
    val attrScrollState = rememberScrollState()
    val activeAttributeCount = selectedAttributeFilters.values.sumOf { it.size }
    val totalFilterBadgeCount = activeAttributeCount +
        (if (onlyInStock) 1 else 0) +
        (if (onlyOfficialWarranty) 1 else 0) +
        (if (selectedShopTier != null) 1 else 0) +
        (if (includeDeliveryInCompare) 1 else 0) +
        (if (minPriceBdt != null || maxPriceBdt != null) 1 else 0)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.Background)
            .padding(top = 4.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focusState -> onSearchFocusChanged(focusState.isFocused) },
            singleLine = true,
            shape = SearchShape,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = { onSubmitSearch(searchQuery) },
            ),
            leadingIcon = {
                if (isSearchFocused) {
                    IconButton(onClick = onCloseSearchFocus) {
                        Icon(
                            imageVector = UiIcons.ArrowBack,
                            contentDescription = "Close suggestions",
                            tint = AppColors.TextPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                } else {
                    Icon(
                        imageVector = UiIcons.Search,
                        contentDescription = null,
                        tint = AppColors.TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            },
            placeholder = {
                Text(
                    text = if (selectedCategory == GadgetCategory.ALL) {
                        "Search iPhone, MacBook, GPU..."
                    } else {
                        "Search in ${selectedCategory.label}..."
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = AppColors.TextSecondary,
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty() || isSearchFocused) {
                    Row(
                        modifier = Modifier.padding(end = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(AppColors.SurfaceMuted),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = UiIcons.Close,
                                        contentDescription = "Clear search",
                                        tint = AppColors.TextSecondary,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(PillChipShape)
                                .background(AppColors.Emerald)
                                .clickable(role = Role.Button) { onSubmitSearch(searchQuery) }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Search",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                            )
                        }
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = AppColors.Surface,
                unfocusedContainerColor = AppColors.Surface,
                focusedBorderColor = AppColors.Emerald,
                unfocusedBorderColor = AppColors.Border,
            ),
        )

        if (isSearching) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = AppColors.Emerald,
                trackColor = AppColors.EmeraldSoft,
            )
        }

        if (showInlineFilters) {
            CategoryIconStrip(
                selectedCategory = selectedCategory,
                onCategorySelected = onCategorySelected,
                showScrollArrows = showCategoryScrollArrows,
                showDividers = false,
            )

            if (selectedCategory != GadgetCategory.ALL) {
                val inlineOptions = remember(filterGroups, selectedAttributeFilters) {
                    filterGroups.flatMap { group ->
                        val selectedInGroup = selectedAttributeFilters[group.key].orEmpty()
                        val limit = when (group.key) {
                            AttributeFilterKey.OS -> group.options.size
                            AttributeFilterKey.BRAND -> 4
                            else -> 3
                        }
                        val selectedOptions = group.options.filter { it.id in selectedInGroup }
                        val unselectedOptions = group.options.filterNot { it.id in selectedInGroup }
                        (selectedOptions + unselectedOptions).take(maxOf(limit, selectedOptions.size))
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(attrScrollState),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = totalFilterBadgeCount > 0,
                        onClick = onOpenFilterSheet,
                        shape = PillChipShape,
                        leadingIcon = {
                            Icon(
                                imageVector = UiIcons.FilterSliders,
                                contentDescription = null,
                                tint = if (totalFilterBadgeCount > 0) AppColors.EmeraldDark else AppColors.TextSecondary,
                                modifier = Modifier.size(15.dp),
                            )
                        },
                        label = {
                            Text(
                                text = if (totalFilterBadgeCount > 0) "Filter ($totalFilterBadgeCount)" else "Filter",
                                fontWeight = FontWeight.SemiBold,
                            )
                        },
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = totalFilterBadgeCount > 0,
                            borderColor = AppColors.Border,
                            selectedBorderColor = AppColors.Emerald,
                        ),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AppColors.EmeraldSoft,
                            selectedLabelColor = AppColors.EmeraldDark,
                            containerColor = AppColors.Surface,
                            labelColor = AppColors.TextPrimary,
                        ),
                    )

                    listOf(SortOption.LOWEST_PRICE, SortOption.HIGHEST_SAVINGS).forEach { quickSort ->
                        val isSortSelected = sortOption == quickSort
                        FilterChip(
                            selected = isSortSelected,
                            onClick = {
                                onSortSelected(
                                    if (isSortSelected) SortOption.FEATURED else quickSort,
                                )
                            },
                            shape = PillChipShape,
                            label = {
                                Text(
                                    text = quickSort.label,
                                    fontWeight = if (isSortSelected) FontWeight.SemiBold else FontWeight.Medium,
                                )
                            },
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSortSelected,
                                borderColor = AppColors.Border,
                                selectedBorderColor = AppColors.Emerald,
                            ),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AppColors.EmeraldSoft,
                                selectedLabelColor = AppColors.EmeraldDark,
                                containerColor = AppColors.Surface,
                                labelColor = AppColors.TextPrimary,
                            ),
                        )
                    }

                    inlineOptions.forEach { option ->
                        val isSelected = option.id in selectedAttributeFilters[option.key].orEmpty()
                        FilterChip(
                            selected = isSelected,
                            onClick = { onToggleAttributeFilter(option.key, option.id) },
                            shape = PillChipShape,
                            label = { Text(option.label) },
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = AppColors.Border,
                                selectedBorderColor = AppColors.Emerald,
                            ),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AppColors.EmeraldSoft,
                                selectedLabelColor = AppColors.EmeraldDark,
                                containerColor = AppColors.Surface,
                                labelColor = AppColors.TextPrimary,
                            ),
                        )
                    }

                    if (activeAttributeCount > 0) {
                        TextButton(onClick = onClearAttributeFilters) {
                            Text("Clear", color = AppColors.Crimson, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = AppColors.Border.copy(alpha = 0.6f))
    }
}

@Composable
private fun SearchSuggestionsOverlay(
    query: String,
    category: GadgetCategory,
    suggestions: List<String>,
    horizontalPadding: Dp,
    onSelectSuggestion: (String) -> Unit,
    onFillSuggestion: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = AppColors.Surface,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.SurfaceSubtle)
                    .padding(horizontal = horizontalPadding.coerceAtLeast(16.dp), vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (query.isBlank()) {
                        "Popular in ${category.label}"
                    } else {
                        "Suggestions in ${category.label}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.EmeraldText,
                )
                Text(
                    text = "Close",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.TextSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(role = Role.Button, onClick = onDismiss)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            HorizontalDivider(color = AppColors.Border)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                items(
                    items = suggestions,
                    key = { it },
                ) { suggestion ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button) { onSelectSuggestion(suggestion) }
                                .padding(
                                    start = horizontalPadding.coerceAtLeast(16.dp),
                                    end = 8.dp,
                                    top = 4.dp,
                                    bottom = 4.dp,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = buildHighlightedSuggestion(suggestion, query),
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 8.dp),
                            )
                            IconButton(
                                onClick = { onFillSuggestion(suggestion) },
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = UiIcons.ArrowUpLeft,
                                    contentDescription = "Insert suggestion",
                                    tint = AppColors.TextSecondary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        HorizontalDivider(
                            color = AppColors.Border.copy(alpha = 0.55f),
                            modifier = Modifier.padding(horizontal = horizontalPadding.coerceAtLeast(16.dp)),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun buildHighlightedSuggestion(
    suggestion: String,
    query: String,
): AnnotatedString {
    val cleanQuery = query.trim().replace(Regex("""\s+"""), " ")
    val baseColor = AppColors.TextPrimary
    val mutedColor = AppColors.TextSecondary

    if (cleanQuery.isEmpty()) {
        return buildAnnotatedString {
            withStyle(SpanStyle(color = baseColor, fontWeight = FontWeight.Medium)) {
                append(suggestion)
            }
        }
    }

    val idx = suggestion.indexOf(cleanQuery, ignoreCase = true)
    if (idx == 0) {
        val prefix = suggestion.substring(0, cleanQuery.length)
        val suffix = suggestion.substring(cleanQuery.length)
        return buildAnnotatedString {
            withStyle(SpanStyle(color = mutedColor, fontWeight = FontWeight.Normal)) {
                append(prefix)
            }
            if (suffix.isNotEmpty()) {
                withStyle(SpanStyle(color = baseColor, fontWeight = FontWeight.Bold)) {
                    append(suffix)
                }
            }
        }
    }

    if (idx > 0) {
        return buildAnnotatedString {
            withStyle(SpanStyle(color = baseColor, fontWeight = FontWeight.Bold)) {
                append(suggestion.substring(0, idx))
            }
            withStyle(SpanStyle(color = mutedColor, fontWeight = FontWeight.Normal)) {
                append(suggestion.substring(idx, idx + cleanQuery.length))
            }
            val rest = suggestion.substring(idx + cleanQuery.length)
            if (rest.isNotEmpty()) {
                withStyle(SpanStyle(color = baseColor, fontWeight = FontWeight.Bold)) {
                    append(rest)
                }
            }
        }
    }

    return buildAnnotatedString {
        withStyle(SpanStyle(color = baseColor, fontWeight = FontWeight.Medium)) {
            append(suggestion)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryFiltersDialog(
    category: GadgetCategory,
    filterGroups: List<CategoryFilterGroup>,
    selectedAttributes: Map<AttributeFilterKey, Set<String>>,
    sortOption: SortOption,
    onlyInStock: Boolean,
    onlyOfficialWarranty: Boolean,
    selectedShopTier: ShopTier?,
    includeDeliveryInCompare: Boolean,
    minPriceBdt: Int?,
    maxPriceBdt: Int?,
    matchingCount: Int,
    onSortSelected: (SortOption) -> Unit,
    onToggleOnlyInStock: () -> Unit,
    onToggleOfficialWarranty: () -> Unit,
    onSelectShopTier: (ShopTier?) -> Unit,
    onToggleIncludeDelivery: () -> Unit,
    onApplyPriceRange: (Int?, Int?) -> Unit,
    onToggleAttribute: (AttributeFilterKey, String) -> Unit,
    onClearFilters: () -> Unit,
    onDismiss: () -> Unit,
) {
    var minPriceInput by remember(minPriceBdt) { mutableStateOf(minPriceBdt?.toString().orEmpty()) }
    var maxPriceInput by remember(maxPriceBdt) { mutableStateOf(maxPriceBdt?.toString().orEmpty()) }
    val activeCount = selectedAttributes.values.sumOf { it.size } +
        (if (onlyInStock) 1 else 0) +
        (if (onlyOfficialWarranty) 1 else 0) +
        (if (selectedShopTier != null) 1 else 0) +
        (if (includeDeliveryInCompare) 1 else 0) +
        (if (minPriceBdt != null || maxPriceBdt != null) 1 else 0) +
        (if (sortOption != SortOption.FEATURED) 1 else 0)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .heightIn(max = 640.dp),
            shape = CardShape,
            color = AppColors.Surface,
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${category.label} Filters",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.TextPrimary,
                        )
                        Text(
                            text = if (activeCount == 0) {
                                "Sort, price range, shop & specs"
                            } else {
                                "$activeCount active • $matchingCount matching"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.TextSecondary,
                        )
                    }
                    if (activeCount > 0) {
                        TextButton(onClick = onClearFilters) {
                            Text("Reset", color = AppColors.Crimson)
                        }
                    }
                }

                HorizontalDivider(color = AppColors.Border)

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    filterGroups.forEach { group ->
                        val selectedInGroup = selectedAttributes[group.key].orEmpty()
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = group.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.TextPrimary,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                group.options.forEach { option ->
                                    val selected = option.id in selectedInGroup
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onToggleAttribute(option.key, option.id) },
                                        label = { Text(option.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = AppColors.EmeraldSoft,
                                            selectedLabelColor = AppColors.EmeraldDark,
                                            containerColor = AppColors.Background,
                                        ),
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Sort By",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.TextPrimary,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SortOption.entries.forEach { option ->
                                FilterChip(
                                    selected = sortOption == option,
                                    onClick = { onSortSelected(option) },
                                    label = { Text(option.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AppColors.PrimaryContainer,
                                        selectedLabelColor = AppColors.OnPrimaryContainer,
                                        containerColor = AppColors.Background,
                                    ),
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Availability & Shop Tier",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.TextPrimary,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            FilterChip(
                                selected = onlyInStock,
                                onClick = onToggleOnlyInStock,
                                label = { Text("In Stock Only") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AppColors.EmeraldSoft,
                                    selectedLabelColor = AppColors.EmeraldDark,
                                    containerColor = AppColors.Background,
                                ),
                            )
                            FilterChip(
                                selected = onlyOfficialWarranty,
                                onClick = onToggleOfficialWarranty,
                                label = { Text("Official Warranty") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AppColors.EmeraldSoft,
                                    selectedLabelColor = AppColors.EmeraldDark,
                                    containerColor = AppColors.Background,
                                ),
                            )
                            FilterChip(
                                selected = includeDeliveryInCompare,
                                onClick = onToggleIncludeDelivery,
                                label = { Text("+ Delivery Fee") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AppColors.PrimaryContainer,
                                    selectedLabelColor = AppColors.OnPrimaryContainer,
                                    containerColor = AppColors.Background,
                                ),
                            )
                            ShopTier.entries.forEach { tier ->
                                FilterChip(
                                    selected = selectedShopTier == tier,
                                    onClick = { onSelectShopTier(tier) },
                                    label = { Text(tier.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AppColors.PrimaryContainer,
                                        selectedLabelColor = AppColors.OnPrimaryContainer,
                                        containerColor = AppColors.Background,
                                    ),
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Price Range (BDT)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.TextPrimary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = minPriceInput,
                                onValueChange = { minPriceInput = it.filter(Char::isDigit) },
                                label = { Text("Min ৳") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                            )
                            OutlinedTextField(
                                value = maxPriceInput,
                                onValueChange = { maxPriceInput = it.filter(Char::isDigit) },
                                label = { Text("Max ৳") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                            )
                            TextButton(
                                onClick = {
                                    onApplyPriceRange(
                                        minPriceInput.trim().toIntOrNull(),
                                        maxPriceInput.trim().toIntOrNull(),
                                    )
                                },
                            ) {
                                Text("Apply", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        val pendingMin = minPriceInput.trim().toIntOrNull()
                        val pendingMax = maxPriceInput.trim().toIntOrNull()
                        if (pendingMin != minPriceBdt || pendingMax != maxPriceBdt) {
                            onApplyPriceRange(pendingMin, pendingMax)
                        }
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.Primary,
                        contentColor = AppColors.OnPrimary,
                    ),
                ) {
                    Text(
                        text = "Show $matchingCount gadgets",
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun SkeletonProductGridCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(AppColors.Surface)
            .border(1.dp, AppColors.Border, CardShape)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(106.dp)
                .clip(ImageStageShape)
                .background(AppColors.SurfaceMuted),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .height(16.dp)
                .clip(StorePillShape)
                .background(AppColors.SurfaceMuted),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.5f)
                .height(22.dp)
                .clip(StorePillShape)
                .background(AppColors.SurfaceMuted),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .clip(StorePillShape)
                .background(AppColors.Background),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(CtaShape)
                .background(AppColors.SurfaceMuted),
        )
    }
}

@Composable
private fun CatalogStatusPlaceholder(
    title: String,
    subtitle: String,
    buttonLabel: String,
    onAction: () -> Unit,
    secondaryButtonLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp, horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = AppColors.TextPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.TextSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onAction,
                    shape = CtaShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.Emerald,
                        contentColor = Color.White,
                    ),
                ) {
                    Text(buttonLabel, fontWeight = FontWeight.SemiBold)
                }
                if (secondaryButtonLabel != null && onSecondaryAction != null) {
                    OutlinedButton(
                        onClick = onSecondaryAction,
                        shape = CtaShape,
                    ) {
                        Text(secondaryButtonLabel, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ProductCompareGridCard(
    card: ProductCardUiModel,
    isSelected: Boolean,
    onSelectProduct: (String, DetailTab) -> Unit,
    onToggleSaved: (String) -> Unit,
    onToggleCart: (String) -> Unit,
    onToggleCompare: (String) -> Unit = {},
) {
    val borderColor = if (isSelected) AppColors.Primary else AppColors.Border
    val borderWidth = if (isSelected) 2.dp else 1.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(AppColors.Surface)
            .border(borderWidth, borderColor, CardShape)
            .clickable { onSelectProduct(card.id, DetailTab.PRICES) },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp)
                .background(AppColors.ImageStage),
        ) {
            ProductImageBox(
                imageUrl = card.imageUrl,
                category = card.category,
                brand = card.brand,
                contentDescription = card.name,
                showBorder = false,
                shape = RectangleShape,
                imagePadding = 4.dp,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )

            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) {
                        onToggleSaved(card.id)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(AppColors.Surface)
                        .border(1.dp, AppColors.Border, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (card.isSaved) UiIcons.HeartFilled else UiIcons.HeartOutline,
                        contentDescription = if (card.isSaved) "Remove ${card.name} from saved" else "Save ${card.name}",
                        tint = if (card.isSaved) AppColors.Crimson else AppColors.TextSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) {
                        onSelectProduct(card.id, DetailTab.SPECIFICATIONS)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(AppColors.Surface)
                        .border(1.dp, AppColors.Border, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = UiIcons.Eye,
                        contentDescription = "View specifications for ${card.name}",
                        tint = AppColors.TextPrimary,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
                    .clip(LowestTagShape)
                    .background(if (card.isCompared) AppColors.Emerald else AppColors.Surface)
                    .border(
                        1.dp,
                        if (card.isCompared) AppColors.Emerald else AppColors.Border,
                        LowestTagShape,
                    )
                    .clickable(role = Role.Button) { onToggleCompare(card.id) }
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = if (card.isCompared) "vs ✓" else "vs",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (card.isCompared) Color.White else AppColors.TextSecondary,
                )
            }

            if (card.targetPriceBdt != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(LowestTagShape)
                        .background(
                            if (card.isTargetMet) AppColors.EmeraldSoft else AppColors.Surface,
                        )
                        .border(
                            1.dp,
                            if (card.isTargetMet) AppColors.Emerald else AppColors.Border,
                            LowestTagShape,
                        )
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = if (card.isTargetMet) "Target ✓" else "≤ ${formatBdt(card.targetPriceBdt)}",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (card.isTargetMet) AppColors.EmeraldDark else AppColors.TextSecondary,
                    )
                }
            }
        }

        HorizontalDivider(color = AppColors.Border.copy(alpha = 0.6f))

        Column(modifier = Modifier.padding(10.dp)) {

        Text(
            text = card.name,
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 12.sp,
                lineHeight = 16.sp,
            ),
            fontWeight = FontWeight.SemiBold,
            color = AppColors.TextPrimary,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(modifier = Modifier.height(2.dp))

        if (card.lowestPriceText != null && card.lowestShopName != null) {
            Text(
                text = card.lowestPriceText,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                ),
                fontWeight = FontWeight.ExtraBold,
                color = AppColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(StorePillShape)
                    .background(AppColors.EmeraldSoft.copy(alpha = 0.65f))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(AppColors.Emerald),
                )

                Spacer(modifier = Modifier.width(6.dp))

                Text(
                    text = card.lowestShopName,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.EmeraldDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.width(4.dp))

                Box(
                    modifier = Modifier
                        .clip(LowestTagShape)
                        .background(AppColors.EmeraldSoft)
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "LOWEST",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.EmeraldDark,
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                contentAlignment = Alignment.TopStart,
            ) {
                Text(
                    text = "Out of Stock",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.Crimson,
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${card.offerCount} stores",
                style = MaterialTheme.typography.labelSmall,
                color = AppColors.TextSecondary,
                maxLines = 1,
            )
            if (card.savingsText != null) {
                Text(
                    text = "• ${card.savingsText}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.EmeraldText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(CtaShape)
                    .background(AppColors.Emerald)
                    .clickable(role = Role.Button) {
                        onSelectProduct(card.id, DetailTab.PRICES)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Compare",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                )
            }

            val inCart = card.cartQuantity > 0
            Box(
                modifier = Modifier
                    .height(44.dp)
                    .widthIn(min = 44.dp)
                    .clip(CtaShape)
                    .background(if (inCart) AppColors.EmeraldSoft else AppColors.SurfaceMuted)
                    .border(
                        width = 1.dp,
                        color = if (inCart) AppColors.Emerald else AppColors.BorderStrong,
                        shape = CtaShape,
                    )
                    .clickable(role = Role.Button) {
                        onToggleCart(card.id)
                    }
                    .padding(horizontal = if (inCart) 12.dp else 0.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (inCart) {
                    Text(
                        text = "✓",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.EmeraldDark,
                    )
                } else {
                    Icon(
                        imageVector = UiIcons.Cart,
                        contentDescription = "Add ${card.name} to cart",
                        tint = AppColors.TextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun TrackedShopsDialog(
    shops: List<ShopInfo>,
    serverUrl: String,
    isLiveFeed: Boolean,
    onUpdateServerUrl: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var urlInput by remember(serverUrl) { mutableStateOf(serverUrl) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            shape = CardShape,
            color = AppColors.Surface,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tracked BD Gadget Shops",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.TextPrimary,
                        )
                        Text(
                            text = if (isLiveFeed) {
                                "Live Ktor + Jsoup backend connected"
                            } else {
                                "Offline demo mode (check backend URL below)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isLiveFeed) AppColors.EmeraldDark else AppColors.TextSecondary,
                        )
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Close")
                    }
                }

                if (serverUrl.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = { urlInput = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("Server URL") },
                            shape = RoundedCornerShape(12.dp),
                        )
                        Button(
                            onClick = { onUpdateServerUrl(urlInput) },
                            shape = CtaShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AppColors.Emerald,
                                contentColor = Color.White,
                            ),
                        ) {
                            Text("Connect", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(
                            "Wi-Fi" to "http://192.168.0.101:8088",
                            "USB" to "http://127.0.0.1:8088",
                            "Emulator" to "http://10.0.2.2:8088",
                        ).forEach { preset ->
                            Surface(
                                onClick = {
                                    urlInput = preset.second
                                    onUpdateServerUrl(preset.second)
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (serverUrl == preset.second) AppColors.EmeraldSoft else AppColors.Background,
                                border = BorderStroke(
                                    1.dp,
                                    if (serverUrl == preset.second) AppColors.Emerald else AppColors.BorderStrong,
                                ),
                            ) {
                                Text(
                                    text = "${preset.first}: ${preset.second.removePrefix("http://")}",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (serverUrl == preset.second) AppColors.EmeraldDark else AppColors.TextPrimary,
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = AppColors.Border)

                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(
                        items = shops,
                        key = { it.id },
                        contentType = { "tracked_shop" },
                    ) { shop ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = AppColors.Background,
                            border = BorderStroke(1.dp, AppColors.Border),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = shop.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = AppColors.TextPrimary,
                                    )
                                    Text(
                                        text = shop.locationNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AppColors.TextSecondary,
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                val tierColors = when (shop.tier) {
                                    ShopTier.BASHUNDHARA_SHOP -> AppColors.PrimaryContainer to AppColors.OnPrimaryContainer
                                    ShopTier.TECH_SPECIALIST -> AppColors.EmeraldSoft to AppColors.EmeraldDark
                                    ShopTier.MARKETPLACE -> AppColors.AmberSoft to AppColors.Amber
                                }
                                StatusBadge(
                                    text = shop.tier.label,
                                    containerColor = tierColors.first,
                                    contentColor = tierColors.second,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun buildDealSummaryText(
    product: GadgetProduct,
    includeDelivery: Boolean,
): String = buildString {
    val bestOffer = product.lowestAvailableOffer(includeDelivery)
    val sorted = product.sortedOffersForComparison(includeDelivery).take(3)
    appendLine("${product.name} (${product.variant})")
    if (bestOffer != null) {
        val effectivePrice = if (includeDelivery) bestOffer.totalWithDeliveryBdt else bestOffer.priceBdt
        appendLine("Lowest: ${formatBdt(effectivePrice)} at ${bestOffer.shop.name} (${bestOffer.warranty.label})")
        val savings = product.maxSavingsBdt(includeDelivery)
        if (savings > 0) {
            appendLine("Save up to ${formatBdt(savings)} across ${product.offers.size} BD shops")
        }
    }
    product.priceHistory?.let { history ->
        appendLine("30d Range: ${formatBdt(history.thirtyDayLowBdt)} - ${formatBdt(history.thirtyDayHighBdt)} (Avg ${formatBdt(history.thirtyDayAvgBdt)})")
    }
    if (sorted.isNotEmpty()) {
        appendLine("Top Offers:")
        sorted.forEach { offer ->
            val p = if (includeDelivery) offer.totalWithDeliveryBdt else offer.priceBdt
            appendLine("- ${offer.shop.name}: ${formatBdt(p)} [${offer.stockStatus.label}] ${offer.productUrl}")
        }
    }
}.trimEnd()

private fun buildCartSummaryText(
    cartSummary: CartSummaryUiModel,
    includeDelivery: Boolean,
): String = buildString {
    appendLine("DamCompare BD Smart Cart (${cartSummary.totalItemCount} items)")
    appendLine("Split Lowest Total${if (includeDelivery) " (+ Delivery)" else ""}: ${cartSummary.totalLowestPriceText}")
    if (cartSummary.totalSavingsBdt > 0) {
        appendLine("Total Savings: ${cartSummary.totalSavingsText}")
    }
    cartSummary.bestSingleShopBundle?.let { bundle ->
        val diffNote = if (bundle.extraVsSplitBdt == 0) {
            "matches split lowest!"
        } else {
            "+${formatBdt(bundle.extraVsSplitBdt)} vs split"
        }
        appendLine("Single-Shop Bundle: ${bundle.shopName} - ${bundle.totalText} ($diffNote)")
    }
    appendLine("Items:")
    cartSummary.items.forEach { item ->
        appendLine("- ${item.name} x${item.quantity}: ${item.lineLowestTotalText} (${item.bestShopName})")
    }
}.trimEnd()

