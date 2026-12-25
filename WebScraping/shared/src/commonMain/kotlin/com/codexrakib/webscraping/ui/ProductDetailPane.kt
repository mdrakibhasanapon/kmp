package com.codexrakib.webscraping.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codexrakib.webscraping.model.GadgetProduct
import com.codexrakib.webscraping.model.PriceHistorySummary
import com.codexrakib.webscraping.model.ProductSpecGroup
import com.codexrakib.webscraping.model.ShopOffer
import com.codexrakib.webscraping.model.ShopTier
import com.codexrakib.webscraping.model.StockStatus
import com.codexrakib.webscraping.model.formatBdt
import kotlin.math.roundToInt

private fun openDirectProductLink(uriHandler: UriHandler, rawUrl: String) {
    val trimmed = rawUrl.trim().replace(" ", "%20")
    if (trimmed.isBlank()) return
    val normalized = if (trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true)
    ) {
        trimmed
    } else {
        "https://$trimmed"
    }
    runCatching { uriHandler.openUri(normalized) }
}
@Composable
fun ProductDetailPane(
    product: GadgetProduct,
    activeTab: DetailTab,
    includeDelivery: Boolean,
    isSaved: Boolean,
    cartQuantity: Int,
    targetPriceBdt: Int?,
    isCompared: Boolean,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onToggleIncludeDelivery: () -> Unit,
    onToggleSaved: () -> Unit,
    onAddToCart: () -> Unit,
    onUpdateCartQuantity: (Int) -> Unit,
    onOpenTargetPrice: () -> Unit,
    onOpenSideBySideCompare: () -> Unit,
    onCopyDealSummary: () -> Unit,
    modifier: Modifier = Modifier,
    isLoadingSpecs: Boolean = false,
) {
    val uriHandler = LocalUriHandler.current
    val listState = rememberLazyListState()
    val sortedOffers = product.sortedOffersForComparison(includeDelivery)
    val bestOffer = product.lowestAvailableOffer(includeDelivery)
    val highestOffer = product.highestAvailableOffer(includeDelivery)
    val bestComparablePrice = bestOffer?.let {
        if (includeDelivery) it.totalWithDeliveryBdt else it.priceBdt
    }
    val strikePrice = when {
        bestOffer?.regularPriceBdt != null && bestComparablePrice != null && bestOffer.regularPriceBdt > bestComparablePrice ->
            bestOffer.regularPriceBdt
        highestOffer != null && bestComparablePrice != null -> {
            val high = if (includeDelivery) highestOffer.totalWithDeliveryBdt else highestOffer.priceBdt
            high.takeIf { it > bestComparablePrice }
        }
        else -> null
    }
    val savings = product.maxSavingsBdt(includeDelivery)
    val isTargetMet = targetPriceBdt != null &&
        bestComparablePrice != null &&
        bestComparablePrice <= targetPriceBdt

    LaunchedEffect(product.id, activeTab) {
        if (activeTab == DetailTab.SPECIFICATIONS) {
            val hasMerchant = if (bestOffer != null) 1 else 0
            val hasTrend = if (product.priceHistory != null && bestOffer != null) 1 else 0
            val specsIndex = 2 + hasMerchant + hasTrend + 1 + sortedOffers.size
            listState.animateScrollToItem(specsIndex.coerceAtLeast(0))
        } else {
            listState.scrollToItem(0)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.Background),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "image_gallery", contentType = "image_gallery") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (showBackButton) 300.dp else 230.dp)
                        .background(AppColors.ImageStage),
                ) {
                    ProductImageBox(
                        imageUrl = product.imageUrl,
                        category = product.category,
                        brand = product.brand,
                        contentDescription = product.name,
                        showBorder = false,
                        shape = RectangleShape,
                        imagePadding = 12.dp,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )

                    if (showBackButton) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp)
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(AppColors.Surface.copy(alpha = 0.9f))
                                .border(1.dp, AppColors.Border, CircleShape)
                                .clickable(onClick = onBack),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = UiIcons.ArrowBack,
                                contentDescription = "Back",
                                tint = AppColors.TextPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    if (savings > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(12.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(AppColors.Emerald)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = "SAVE ${formatBdt(savings)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "${product.offers.size.coerceAtLeast(1)} shops",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                    }
                }
            }

            item(key = "price_and_title", contentType = "price_title") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = AppColors.Surface,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (savings > 0) {
                            Text(
                                text = "Save up to ${formatBdt(savings)} across ${product.offers.size} BD shops",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.EmeraldDark,
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = bestComparablePrice?.let(::formatBdt) ?: "Out of Stock",
                                fontSize = 27.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (bestComparablePrice != null) AppColors.EmeraldDark else AppColors.Crimson,
                            )
                            if (strikePrice != null) {
                                Text(
                                    text = formatBdt(strikePrice),
                                    fontSize = 15.sp,
                                    color = AppColors.TextSecondary,
                                    textDecoration = TextDecoration.LineThrough,
                                    modifier = Modifier.padding(bottom = 3.dp),
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (bestOffer != null) {
                                StatusBadge(
                                    text = "Best at ${bestOffer.shop.name}",
                                    containerColor = AppColors.EmeraldSoft,
                                    contentColor = AppColors.EmeraldDark,
                                )
                            }
                            if (targetPriceBdt != null) {
                                StatusBadge(
                                    text = if (isTargetMet) "Target Met ✓" else "Target ≤ ${formatBdt(targetPriceBdt)}",
                                    containerColor = if (isTargetMet) AppColors.EmeraldSoft else AppColors.PrimaryContainer,
                                    contentColor = if (isTargetMet) AppColors.EmeraldDark else AppColors.OnPrimaryContainer,
                                )
                            }
                        }

                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.TextPrimary,
                        )

                        if (product.variant.isNotBlank()) {
                            Text(
                                text = product.variant,
                                style = MaterialTheme.typography.bodySmall,
                                color = AppColors.TextSecondary,
                            )
                        }

                        if (product.keySpecs.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                product.keySpecs.forEach { spec ->
                                    StatusBadge(
                                        text = spec,
                                        containerColor = AppColors.SurfaceMuted,
                                        contentColor = AppColors.TextSecondary,
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${product.brand} • ${product.availableOffers.size}/${product.offers.size} shops in stock",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = AppColors.TextSecondary,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = onToggleSaved,
                                    modifier = Modifier.size(38.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isSaved) UiIcons.HeartFilled else UiIcons.HeartOutline,
                                        contentDescription = if (isSaved) "Remove from saved" else "Save",
                                        tint = if (isSaved) AppColors.Crimson else AppColors.TextSecondary,
                                        modifier = Modifier.size(21.dp),
                                    )
                                }
                                IconButton(
                                    onClick = onCopyDealSummary,
                                    modifier = Modifier.size(38.dp),
                                ) {
                                    Icon(
                                        imageVector = UiIcons.Share,
                                        contentDescription = "Copy Deal",
                                        tint = AppColors.TextSecondary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (bestOffer != null) {
                item(key = "merchant_delivery_info", contentType = "delivery_info") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = AppColors.Surface,
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(color = AppColors.Border)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${bestOffer.warranty.label} • ${bestOffer.shop.tier.label}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = AppColors.TextPrimary,
                                )
                                Text(
                                    text = bestOffer.stockStatus.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppColors.EmeraldDark,
                                )
                            }
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = AppColors.Border,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleIncludeDelivery() }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = "Best Shop: ${bestOffer.shop.name}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AppColors.TextPrimary,
                                    )
                                    Text(
                                        text = "${bestOffer.shop.locationNote} • Tap to ${if (includeDelivery) "exclude" else "include"} delivery",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AppColors.TextSecondary,
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = if (bestOffer.shop.deliveryFeeBdt == 0) {
                                        "Free Delivery"
                                    } else {
                                        formatBdt(bestOffer.shop.deliveryFeeBdt)
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.TextPrimary,
                                )
                            }
                            HorizontalDivider(color = AppColors.Border)
                        }
                    }
                }
            }

            val priceHistory = product.priceHistory
            if (priceHistory != null && bestOffer != null) {
                item(key = "price_history_card", contentType = "price_history") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        PriceHistoryTrendCard(
                            history = priceHistory,
                            currentLowestBdt = bestOffer.priceBdt,
                        )
                    }
                }
            }

            item(key = "compare_controls", contentType = "compare_controls") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Compare Prices (${sortedOffers.size} shops)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.TextPrimary,
                    )
                    FilterChip(
                        selected = includeDelivery,
                        onClick = onToggleIncludeDelivery,
                        label = {
                            Text(
                                text = if (includeDelivery) "Delivery Included ✓" else "Include Delivery",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AppColors.PrimaryContainer,
                            selectedLabelColor = AppColors.OnPrimaryContainer,
                        ),
                    )
                }
            }

            itemsIndexed(
                items = sortedOffers,
                key = { _, offer -> offer.shop.id },
                contentType = { _, _ -> "shop_offer" },
            ) { index, offer ->
                val isBestDeal = bestOffer != null &&
                    offer.shop.id == bestOffer.shop.id &&
                    offer.stockStatus != StockStatus.OUT_OF_STOCK
                val comparablePrice = if (includeDelivery) offer.totalWithDeliveryBdt else offer.priceBdt
                val deltaFromBest = if (bestComparablePrice != null && offer.stockStatus != StockStatus.OUT_OF_STOCK) {
                    (comparablePrice - bestComparablePrice).coerceAtLeast(0)
                } else {
                    null
                }

                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    ShopOfferCard(
                        rank = index + 1,
                        offer = offer,
                        isBestDeal = isBestDeal,
                        includeDelivery = includeDelivery,
                        deltaFromBestBdt = deltaFromBest,
                        onOpenStore = {
                            openDirectProductLink(uriHandler, offer.productUrl)
                        },
                    )
                }
            }

            item(key = "full_specs_header", contentType = "specs_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Full Specifications",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.TextPrimary,
                    )
                    if (isLoadingSpecs) {
                        Text(
                            text = "Loading from web...",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = AppColors.EmeraldDark,
                        )
                    } else if (product.specifications.isNotEmpty()) {
                        Text(
                            text = "${product.specifications.sumOf { it.specs.size }} specs",
                            style = MaterialTheme.typography.labelSmall,
                            color = AppColors.TextSecondary,
                        )
                    }
                }
            }

            if (product.specifications.isEmpty()) {
                item(key = "empty_specs", contentType = "empty_specs") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = AppColors.Surface,
                        border = BorderStroke(1.dp, AppColors.Border),
                    ) {
                        Text(
                            text = if (isLoadingSpecs) {
                                "Fetching full specifications from shop page..."
                            } else {
                                "Detailed specifications are not listed on the shop page for this item."
                            },
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.TextSecondary,
                        )
                    }
                }
            } else {
                items(
                    items = product.specifications,
                    key = { it.groupName },
                    contentType = { "spec_group" },
                ) { group ->
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        SpecificationGroupCard(group = group)
                    }
                }
            }
        }

        DetailStickyBottomBar(
            targetPriceBdt = targetPriceBdt,
            isTargetMet = isTargetMet,
            isCompared = isCompared,
            cartQuantity = cartQuantity,
            hasBestOffer = bestOffer != null,
            onOpenTargetPrice = onOpenTargetPrice,
            onOpenCompare = onOpenSideBySideCompare,
            onVisitBestShop = {
                bestOffer?.let { offer ->
                    openDirectProductLink(uriHandler, offer.productUrl)
                }
            },
            onAddToCart = onAddToCart,
            onUpdateCartQuantity = onUpdateCartQuantity,
        )
    }
}

@Composable
private fun DetailStickyBottomBar(
    targetPriceBdt: Int?,
    isTargetMet: Boolean,
    isCompared: Boolean,
    cartQuantity: Int,
    hasBestOffer: Boolean,
    onOpenTargetPrice: () -> Unit,
    onOpenCompare: () -> Unit,
    onVisitBestShop: () -> Unit,
    onAddToCart: () -> Unit,
    onUpdateCartQuantity: (Int) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppColors.Surface,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = AppColors.Border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenTargetPrice)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(if (isTargetMet) AppColors.EmeraldSoft else AppColors.SurfaceMuted),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (isTargetMet) "✓" else "৳",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isTargetMet) AppColors.EmeraldDark else AppColors.TextPrimary,
                        )
                    }
                    Text(
                        text = if (targetPriceBdt != null) "Target" else "Alert",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = if (isTargetMet) AppColors.EmeraldDark else AppColors.TextSecondary,
                    )
                }

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenCompare)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = UiIcons.CompareArrows,
                        contentDescription = "Compare specs",
                        tint = if (isCompared) AppColors.Primary else AppColors.TextPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Compare",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = if (isCompared) AppColors.Primary else AppColors.TextSecondary,
                    )
                }

                Button(
                    onClick = onVisitBestShop,
                    enabled = hasBestOffer,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.AmberCta,
                        contentColor = Color.White,
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                    Text(
                        text = "Best Shop ↗",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }

                if (cartQuantity == 0) {
                    Button(
                        onClick = onAddToCart,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppColors.Emerald,
                            contentColor = Color.White,
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) {
                        Text(
                            text = "Add to Cart",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(AppColors.EmeraldSoft)
                            .border(1.dp, AppColors.Emerald, RoundedCornerShape(10.dp))
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = { onUpdateCartQuantity(-1) },
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(32.dp),
                        ) {
                            Text("−", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = AppColors.EmeraldDark)
                        }
                        Text(
                            text = "In Cart ($cartQuantity)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.EmeraldDark,
                            maxLines = 1,
                        )
                        TextButton(
                            onClick = { onUpdateCartQuantity(1) },
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(32.dp),
                        ) {
                            Text("+", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = AppColors.EmeraldDark)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PriceHistoryTrendCard(
    history: PriceHistorySummary,
    currentLowestBdt: Int,
) {
    val isLowestIn30d = currentLowestBdt <= history.thirtyDayLowBdt
    val isBelowAvg = currentLowestBdt <= history.thirtyDayAvgBdt
    val verdictLabel = when {
        isLowestIn30d -> "Lowest in 30 Days"
        isBelowAvg -> "Below 30d Avg • Good Deal"
        else -> "Above 30d Avg"
    }
    val verdictColors = when {
        isLowestIn30d || isBelowAvg -> AppColors.EmeraldSoft to AppColors.EmeraldDark
        else -> AppColors.AmberSoft to AppColors.Amber
    }
    val minPrice = history.recentPoints.minOfOrNull { it.priceBdt } ?: currentLowestBdt
    val maxPrice = history.recentPoints.maxOfOrNull { it.priceBdt } ?: currentLowestBdt
    val range = (maxPrice - minPrice).coerceAtLeast(1)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = AppColors.Surface,
        border = BorderStroke(1.dp, AppColors.Border),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "30-Day Price Trend",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary,
                )
                StatusBadge(
                    text = verdictLabel,
                    containerColor = verdictColors.first,
                    contentColor = verdictColors.second,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PriceMetricPill(
                    label = "30d Low",
                    value = formatBdt(history.thirtyDayLowBdt),
                    highlight = true,
                    modifier = Modifier.weight(1f),
                )
                PriceMetricPill(
                    label = "30d Avg",
                    value = formatBdt(history.thirtyDayAvgBdt),
                    highlight = false,
                    modifier = Modifier.weight(1f),
                )
                PriceMetricPill(
                    label = "30d High",
                    value = formatBdt(history.thirtyDayHighBdt),
                    highlight = false,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                history.recentPoints.forEachIndexed { index, point ->
                    val isToday = index == history.recentPoints.lastIndex
                    val normalized = ((point.priceBdt - minPrice).toFloat() / range.toFloat())
                    val barHeightDp = (18 + (normalized * 32f).roundToInt()).dp

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.65f)
                                .height(barHeightDp)
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                .background(
                                    if (isToday) AppColors.Emerald else AppColors.PrimaryContainer
                                ),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = point.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                            color = if (isToday) AppColors.EmeraldDark else AppColors.TextSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PriceMetricPill(
    label: String,
    value: String,
    highlight: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (highlight) AppColors.EmeraldSoft.copy(alpha = 0.5f) else AppColors.Background)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = AppColors.TextSecondary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (highlight) AppColors.EmeraldDark else AppColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SpecificationGroupCard(
    group: ProductSpecGroup,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = AppColors.Surface,
        border = BorderStroke(1.dp, AppColors.Border),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = AppColors.Background,
            ) {
                Text(
                    text = group.groupName,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.Primary,
                )
            }

            HorizontalDivider(color = AppColors.Border)

            group.specs.forEachIndexed { index, spec ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        text = spec.label,
                        modifier = Modifier.weight(0.38f),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.TextSecondary,
                    )
                    Text(
                        text = spec.value,
                        modifier = Modifier.weight(0.62f),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.TextPrimary,
                    )
                }
                if (index < group.specs.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = AppColors.Border.copy(alpha = 0.65f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ShopOfferCard(
    rank: Int,
    offer: ShopOffer,
    isBestDeal: Boolean,
    includeDelivery: Boolean,
    deltaFromBestBdt: Int?,
    onOpenStore: () -> Unit,
) {
    val borderColor = if (isBestDeal) AppColors.Emerald else AppColors.Border
    val borderWidth = if (isBestDeal) 1.5.dp else 1.dp
    val displayedPrice = if (includeDelivery) offer.totalWithDeliveryBdt else offer.priceBdt

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = AppColors.Surface,
        border = BorderStroke(borderWidth, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusBadge(
                            text = if (isBestDeal) "#1 LOWEST" else "#$rank",
                            containerColor = if (isBestDeal) AppColors.Emerald else AppColors.SurfaceMuted,
                            contentColor = if (isBestDeal) Color.White else AppColors.TextSecondary,
                        )
                        Text(
                            text = offer.shop.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "${offer.shop.tier.label} • ${offer.shop.locationNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.TextSecondary,
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatBdt(displayedPrice),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = when {
                            offer.stockStatus == StockStatus.OUT_OF_STOCK -> AppColors.TextSecondary
                            isBestDeal -> AppColors.EmeraldDark
                            else -> AppColors.TextPrimary
                        },
                    )
                    if (offer.hasDiscount && !includeDelivery) {
                        Text(
                            text = formatBdt(offer.regularPriceBdt!!),
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.TextSecondary,
                            textDecoration = TextDecoration.LineThrough,
                        )
                    }
                    if (deltaFromBestBdt != null && deltaFromBestBdt > 0) {
                        Text(
                            text = "+${formatBdt(deltaFromBestBdt)} higher",
                            style = MaterialTheme.typography.labelSmall,
                            color = AppColors.Amber,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StockBadge(offer.stockStatus)
                StatusBadge(
                    text = offer.warranty.label,
                    containerColor = AppColors.SurfaceMuted,
                    contentColor = AppColors.TextSecondary,
                )
                val tierColor = when (offer.shop.tier) {
                    ShopTier.BASHUNDHARA_SHOP -> AppColors.PrimaryContainer to AppColors.OnPrimaryContainer
                    ShopTier.TECH_SPECIALIST -> AppColors.SurfaceMuted to AppColors.TextPrimary
                    ShopTier.MARKETPLACE -> AppColors.AmberSoft to AppColors.Amber
                }
                StatusBadge(
                    text = if (offer.shop.deliveryFeeBdt == 0) {
                        "Free Delivery"
                    } else {
                        "Delivery ${formatBdt(offer.shop.deliveryFeeBdt)}"
                    },
                    containerColor = tierColor.first,
                    contentColor = tierColor.second,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Synced ${offer.lastUpdated}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AppColors.TextSecondary,
                )

                if (isBestDeal) {
                    Button(
                        onClick = onOpenStore,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppColors.Emerald,
                            contentColor = Color.White,
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = "Go to Shop ↗",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onOpenStore,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = "Visit Shop ↗",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyDetailPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(24.dp),
        ) {
            Text(
                text = "Select a gadget to compare prices",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.TextPrimary,
            )
            Text(
                text = "See live shop-by-shop prices across Star Tech, Ryans, TechLand, Daraz, Pickaboo & Bashundhara City stores.",
                style = MaterialTheme.typography.bodyMedium,
                color = AppColors.TextSecondary,
            )
        }
    }
}

@Composable
fun StockBadge(status: StockStatus) {
    val colors = when (status) {
        StockStatus.IN_STOCK -> AppColors.EmeraldSoft to AppColors.EmeraldDark
        StockStatus.PRE_ORDER -> AppColors.AmberSoft to AppColors.Amber
        StockStatus.OUT_OF_STOCK -> AppColors.CrimsonSoft to AppColors.Crimson
    }
    StatusBadge(text = status.label, containerColor = colors.first, contentColor = colors.second)
}

@Composable
fun StatusBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
