package com.codexrakib.webscraping.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.codexrakib.webscraping.model.formatBdt

private val SummaryCardShape = RoundedCornerShape(18.dp)
private val StepperShape = RoundedCornerShape(10.dp)
private val ActionButtonShape = RoundedCornerShape(10.dp)

@Composable
fun SavedGadgetsScreen(
    savedCards: List<ProductCardUiModel>,
    selectedProductId: String?,
    onSelectProduct: (String, DetailTab) -> Unit,
    onToggleSaved: (String) -> Unit,
    onToggleCart: (String) -> Unit,
    onToggleCompare: (String) -> Unit = {},
    onExploreHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (savedCards.isEmpty()) {
        EmptyTabPlaceholder(
            icon = UiIcons.HeartOutline,
            title = "No saved gadgets yet",
            subtitle = "Tap the heart icon on any gadget to track its lowest BD shop price here.",
            ctaLabel = "Browse Gadgets",
            onCtaClick = onExploreHome,
            modifier = modifier,
        )
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 152.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(
            key = "saved_header",
            contentType = "saved_header",
            span = { GridItemSpan(maxLineSpan) },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Saved Watchlist",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary,
                )
                Text(
                    text = "${savedCards.size} gadgets tracked for lowest price",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextSecondary,
                )
            }
        }

        items(
            items = savedCards,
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
    }
}

@Composable
fun SmartCartScreen(
    cartSummary: CartSummaryUiModel,
    includeDelivery: Boolean,
    onToggleIncludeDelivery: () -> Unit,
    onUpdateQuantity: (String, Int) -> Unit,
    onRemoveItem: (String) -> Unit,
    onClearCart: () -> Unit,
    onCopyBasketSummary: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onExploreHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (cartSummary.items.isEmpty()) {
        EmptyTabPlaceholder(
            icon = UiIcons.Cart,
            title = "Your Smart Basket is empty",
            subtitle = "Add gadgets to calculate the lowest multi-shop total and total savings across BD stores.",
            ctaLabel = "Explore Gadgets",
            onCtaClick = onExploreHome,
            modifier = modifier,
        )
        return
    }

    val uriHandler = LocalUriHandler.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "cart_summary_header", contentType = "cart_summary") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SummaryCardShape)
                    .background(AppColors.Surface)
                    .border(1.dp, AppColors.Border, SummaryCardShape)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Smart Multi-Shop Cart",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.TextPrimary,
                        )
                        Text(
                            text = "${cartSummary.totalItemCount} items • Lowest across ${cartSummary.uniqueBestShopCount} shops",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.TextSecondary,
                        )
                    }

                    TextButton(onClick = onClearCart) {
                        Text(
                            text = "Clear",
                            color = AppColors.Crimson,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                HorizontalDivider(color = AppColors.Border)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(AppColors.EmeraldSoft.copy(alpha = 0.6f))
                        .border(1.dp, AppColors.Emerald.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (includeDelivery) "LOWEST TOTAL (+ DELIVERY)" else "ESTIMATED LOWEST TOTAL",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.EmeraldDark,
                        )
                        if (cartSummary.totalSavingsBdt > 0) {
                            Text(
                                text = "You save ${cartSummary.totalSavingsText} vs highest shop",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = AppColors.EmeraldDark,
                            )
                        }
                    }

                    Text(
                        text = cartSummary.totalLowestPriceText,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AppColors.EmeraldDark,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onCopyBasketSummary) {
                        Icon(
                            imageVector = UiIcons.Share,
                            contentDescription = null,
                            tint = AppColors.EmeraldDark,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                        Text(
                            text = "Copy Basket",
                            color = AppColors.EmeraldDark,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    FilterChip(
                        selected = includeDelivery,
                        onClick = onToggleIncludeDelivery,
                        label = {
                            Text(
                                text = if (includeDelivery) "Delivery Included ✓" else "+ Include Delivery",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AppColors.PrimaryContainer,
                            selectedLabelColor = AppColors.OnPrimaryContainer,
                            containerColor = AppColors.Background,
                        ),
                    )
                }
            }
        }

        if (cartSummary.items.size >= 2) {
            item(key = "single_shop_bundle", contentType = "single_shop_bundle") {
                SingleShopBundleCard(
                    bundle = cartSummary.bestSingleShopBundle,
                    itemCount = cartSummary.items.size,
                    includeDelivery = includeDelivery,
                )
            }
        }

        items(
            items = cartSummary.items,
            key = { it.productId },
            contentType = { "cart_item" },
        ) { item ->
            CartItemCard(
                item = item,
                onOpenProduct = { onOpenProduct(item.productId) },
                onDecrement = { onUpdateQuantity(item.productId, -1) },
                onIncrement = { onUpdateQuantity(item.productId, 1) },
                onRemove = { onRemoveItem(item.productId) },
                onVisitBestShop = {
                    runCatching { uriHandler.openUri(item.bestProductUrl) }
                },
            )
        }
    }
}

@Composable
private fun CartItemCard(
    item: CartItemUiModel,
    onOpenProduct: () -> Unit,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onRemove: () -> Unit,
    onVisitBestShop: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SummaryCardShape)
            .background(AppColors.Surface)
            .border(1.dp, AppColors.Border, SummaryCardShape)
            .clickable(onClick = onOpenProduct)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            ProductImageBox(
                imageUrl = item.imageUrl,
                category = item.category,
                brand = item.brand,
                contentDescription = item.name,
                size = 70.dp,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.variant,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Best at ${item.bestShopName} • ${formatBdt(item.unitLowestPriceBdt)}/unit",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.EmeraldDark,
                )
            }
        }

        HorizontalDivider(color = AppColors.Border)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = item.lineLowestTotalText,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = AppColors.TextPrimary,
                )
                if (item.lineSavingsText != null) {
                    Text(
                        text = item.lineSavingsText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.EmeraldText,
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .clip(StepperShape)
                        .background(AppColors.Background)
                        .border(1.dp, AppColors.Border, StepperShape),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StepperButton(symbol = "−", onClick = onDecrement)
                    Text(
                        text = "${item.quantity}",
                        modifier = Modifier.padding(horizontal = 10.dp),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.TextPrimary,
                    )
                    StepperButton(symbol = "+", onClick = onIncrement)
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(StepperShape)
                        .background(AppColors.CrimsonSoft)
                        .clickable(role = Role.Button, onClick = onRemove),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = UiIcons.Trash,
                        contentDescription = "Remove ${item.name}",
                        tint = AppColors.Crimson,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(ActionButtonShape)
                .background(AppColors.Emerald)
                .clickable(role = Role.Button, onClick = onVisitBestShop),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Go to ${item.bestShopName} ↗",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SingleShopBundleCard(
    bundle: SingleShopBundleOption?,
    itemCount: Int,
    includeDelivery: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SummaryCardShape)
            .background(AppColors.Surface)
            .border(1.dp, AppColors.Border, SummaryCardShape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (bundle == null) {
            Text(
                text = "Single-Shop Bundle Check",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = AppColors.TextPrimary,
            )
            Text(
                text = "No single shop currently stocks all $itemCount items together — splitting across lowest shops gives the best deal.",
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.TextSecondary,
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "SINGLE-SHOP BUNDLE OPTION",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.Primary,
                    )
                    Text(
                        text = "Get all $itemCount items at ${bundle.shopName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.TextPrimary,
                    )
                    val deliveryLabel = when {
                        !includeDelivery -> bundle.shopLocation
                        bundle.deliveryFeeBdt == 0 -> "${bundle.shopLocation} • Free single delivery"
                        else -> "${bundle.shopLocation} • 1× delivery (${formatBdt(bundle.deliveryFeeBdt)})"
                    }
                    Text(
                        text = deliveryLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.TextSecondary,
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = bundle.totalText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = AppColors.TextPrimary,
                    )
                    val diffText = when {
                        bundle.extraVsSplitBdt < 0 -> "Saves ${formatBdt(-bundle.extraVsSplitBdt)} vs split"
                        bundle.extraVsSplitBdt == 0 -> "Matches split lowest"
                        else -> "+${formatBdt(bundle.extraVsSplitBdt)} vs split"
                    }
                    val diffColor = if (bundle.extraVsSplitBdt <= 0) AppColors.EmeraldDark else AppColors.Amber
                    Text(
                        text = diffText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = diffColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun StepperButton(
    symbol: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = AppColors.TextPrimary,
        )
    }
}

@Composable
private fun EmptyTabPlaceholder(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    ctaLabel: String,
    onCtaClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(AppColors.EmeraldSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = AppColors.EmeraldDark,
                    modifier = Modifier.size(30.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = AppColors.TextPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = AppColors.TextSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Button(
                onClick = onCtaClick,
                shape = ActionButtonShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.Emerald,
                    contentColor = Color.White,
                ),
            ) {
                Text(
                    text = ctaLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
