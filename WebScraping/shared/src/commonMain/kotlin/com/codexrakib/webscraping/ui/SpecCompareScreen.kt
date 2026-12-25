package com.codexrakib.webscraping.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.codexrakib.webscraping.model.GadgetCategory
import com.codexrakib.webscraping.model.GadgetProduct
import com.codexrakib.webscraping.model.formatBdt

private data class GroupedSpecComparisonSection(
    val groupTitle: String,
    val rows: List<SpecComparisonRow>,
)

private data class SpecComparisonRow(
    val label: String,
    val valueA: String,
    val valueB: String,
    val isDifferent: Boolean,
)

@Composable
fun SpecCompareScreen(
    selectedProducts: List<GadgetProduct>,
    allProducts: List<GadgetProduct>,
    remotePickerResults: List<GadgetProduct> = emptyList(),
    isCompareSearching: Boolean = false,
    includeDelivery: Boolean,
    onSearchCompareProducts: (String) -> Unit = {},
    onEnsureProductSpecsLoaded: (String) -> Unit = {},
    onToggleCompareProduct: (String) -> Unit,
    onSwapCompareProducts: () -> Unit,
    onClearCompare: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onExploreHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val first = selectedProducts.getOrNull(0)
    val second = selectedProducts.getOrNull(1)
    var pickerSearchQuery by remember { mutableStateOf("") }
    var onlyDifferences by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(first?.id, second?.id) {
        listOfNotNull(first, second).forEach { product ->
            if (product.specifications.isEmpty() || product.specifications.singleOrNull()?.groupName == "Overview") {
                onEnsureProductSpecsLoaded(product.id)
            }
        }
    }

    val pickerProducts = remember(allProducts, remotePickerResults, pickerSearchQuery) {
        if (pickerSearchQuery.isBlank()) {
            emptyList()
        } else {
            val localMatches = filterComparePickerProducts(
                allProducts = allProducts,
                selectedCategory = GadgetCategory.ALL,
                query = pickerSearchQuery,
            )
            (remotePickerResults + localMatches).distinctBy { it.id }
        }
    }

    val groupedSections = remember(first, second) {
        if (first != null && second != null) {
            buildGroupedSpecComparison(first, second)
        } else {
            emptyList()
        }
    }
    val totalSpecRows = remember(groupedSections) {
        groupedSections.sumOf { it.rows.size }
    }
    val diffSpecRows = remember(groupedSections) {
        groupedSections.sumOf { section -> section.rows.count { it.isDifferent } }
    }
    val displayedSections = remember(groupedSections, onlyDifferences) {
        if (!onlyDifferences) {
            groupedSections
        } else {
            groupedSections.mapNotNull { section ->
                val filtered = section.rows.filter { it.isDifferent }
                if (filtered.isEmpty()) null else section.copy(rows = filtered)
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "compare_header", contentType = "compare_header") {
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
                        text = "Spec & Price Compare",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.TextPrimary,
                    )
                    Text(
                        text = "Compare any 2 gadgets specification by specification",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.TextSecondary,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (first != null && second != null) {
                        TextButton(onClick = onSwapCompareProducts) {
                            Text("Swap", color = AppColors.Primary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (selectedProducts.isNotEmpty()) {
                        TextButton(onClick = onClearCompare) {
                            Text("Clear", color = AppColors.Crimson, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        item(key = "compare_picker", contentType = "compare_picker") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = AppColors.Surface,
                border = BorderStroke(1.dp, AppColors.Border),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = when {
                            first == null -> "Pick 2 gadgets (0 / 2 selected)"
                            second == null -> "Slot A: ${first.name} (1 / 2)"
                            else -> "Comparing 2 gadgets"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (selectedProducts.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            selectedProducts.forEachIndexed { index, product ->
                                val slotPrefix = if (index == 0) "A" else "B"
                                FilterChip(
                                    selected = true,
                                    onClick = { onToggleCompareProduct(product.id) },
                                    label = {
                                        Text(
                                            text = "$slotPrefix • ${product.name} ×",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AppColors.EmeraldSoft,
                                        selectedLabelColor = AppColors.EmeraldDark,
                                        containerColor = AppColors.Background,
                                    ),
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = pickerSearchQuery,
                        onValueChange = {
                            pickerSearchQuery = it
                            onSearchCompareProducts(it)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { focusManager.clearFocus() },
                        ),
                        leadingIcon = {
                            Icon(
                                imageVector = UiIcons.Search,
                                contentDescription = null,
                                tint = AppColors.TextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        placeholder = {
                            Text(
                                text = "Search gadget, brand or spec to pick...",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = AppColors.TextSecondary,
                            )
                        },
                        trailingIcon = {
                            if (pickerSearchQuery.isNotEmpty()) {
                                TextButton(onClick = {
                                    pickerSearchQuery = ""
                                    onSearchCompareProducts("")
                                }) {
                                    Text("Clear", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = AppColors.Background,
                            unfocusedContainerColor = AppColors.Background,
                            focusedBorderColor = AppColors.Primary,
                            unfocusedBorderColor = AppColors.BorderStrong,
                        ),
                    )

                    if (pickerSearchQuery.isNotBlank()) {
                        if (pickerProducts.isEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (isCompareSearching) {
                                        "Searching catalog for \"$pickerSearchQuery\"..."
                                    } else {
                                        "No gadgets match \"$pickerSearchQuery\""
                                    },
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AppColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                TextButton(onClick = {
                                    pickerSearchQuery = ""
                                    onSearchCompareProducts("")
                                }) {
                                    Text("Clear", color = AppColors.Primary)
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                pickerProducts.take(6).forEach { product ->
                                    val slotLabel = when (product.id) {
                                        first?.id -> "Slot A ✓"
                                        second?.id -> "Slot B ✓"
                                        else -> null
                                    }
                                    val isPicked = slotLabel != null
                                    val lowestOffer = product.lowestAvailableOffer(includeDelivery)
                                    val lowestPrice = lowestOffer?.let {
                                        if (includeDelivery) it.totalWithDeliveryBdt else it.priceBdt
                                    }
                                    Surface(
                                        onClick = {
                                            onToggleCompareProduct(product.id)
                                            if (!isPicked) {
                                                pickerSearchQuery = ""
                                                onSearchCompareProducts("")
                                                focusManager.clearFocus()
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isPicked) AppColors.EmeraldSoft else AppColors.Background,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isPicked) AppColors.Emerald else AppColors.BorderStrong,
                                        ),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                            ) {
                                                Text(
                                                    text = product.name,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = AppColors.TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = "${product.brand} • ${product.category.label}${lowestPrice?.let { " • ${formatBdt(it)}" }.orEmpty()}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = AppColors.TextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = slotLabel ?: "+ Compare",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isPicked) AppColors.EmeraldDark else AppColors.Primary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (first == null || second == null) {
            item(key = "compare_empty_state", contentType = "empty_state") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = AppColors.Surface,
                    border = BorderStroke(1.dp, AppColors.Border),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(AppColors.EmeraldSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = UiIcons.CompareArrows,
                                contentDescription = null,
                                tint = AppColors.EmeraldDark,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        Text(
                            text = if (first == null) {
                                "Select 2 gadgets to start comparing"
                            } else {
                                "Slot A ready: ${first.name}"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.TextPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = if (first == null) {
                                "Use the search bar above or tap 'vs' on any gadget card to pick 2 gadgets."
                            } else {
                                "Search above to pick 1 more gadget and view side-by-side prices and specs."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.TextSecondary,
                            textAlign = TextAlign.Center,
                        )

                        Button(
                            onClick = onExploreHome,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AppColors.Emerald,
                                contentColor = Color.White,
                            ),
                        ) {
                            Text("Browse Home Catalog", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        } else {
            val offerA = first.lowestAvailableOffer(includeDelivery)
            val offerB = second.lowestAvailableOffer(includeDelivery)
            val priceA = offerA?.let { if (includeDelivery) it.totalWithDeliveryBdt else it.priceBdt }
            val priceB = offerB?.let { if (includeDelivery) it.totalWithDeliveryBdt else it.priceBdt }

            if (priceA != null && priceB != null) {
                item(key = "price_winner", contentType = "winner_banner") {
                    val bannerText = when {
                        priceA < priceB -> "${first.name} is ${formatBdt(priceB - priceA)} cheaper right now"
                        priceB < priceA -> "${second.name} is ${formatBdt(priceA - priceB)} cheaper right now"
                        else -> "Both gadgets have the same lowest price (${formatBdt(priceA)})"
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(AppColors.EmeraldSoft)
                            .border(1.dp, AppColors.Emerald.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                    ) {
                        Text(
                            text = bannerText,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.EmeraldDark,
                        )
                    }
                }
            }

            item(key = "compare_headers", contentType = "compare_headers") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CompareColumnCard(
                        slotLabel = "SLOT A",
                        product = first,
                        priceText = priceA?.let(::formatBdt) ?: "Out of Stock",
                        shopName = offerA?.shop?.name ?: "—",
                        isCheaper = priceA != null && priceB != null && priceA < priceB,
                        onOpen = { onOpenProduct(first.id) },
                        modifier = Modifier.weight(1f),
                    )
                    CompareColumnCard(
                        slotLabel = "SLOT B",
                        product = second,
                        priceText = priceB?.let(::formatBdt) ?: "Out of Stock",
                        shopName = offerB?.shop?.name ?: "—",
                        isCheaper = priceA != null && priceB != null && priceB < priceA,
                        onOpen = { onOpenProduct(second.id) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item(key = "price_overview_card", contentType = "price_overview") {
                val savingsA = first.maxSavingsBdt(includeDelivery)
                val savingsB = second.maxSavingsBdt(includeDelivery)
                SpecGroupCompareCard(
                    groupTitle = "Price & Store Summary",
                    rows = listOf(
                        SpecComparisonRow(
                            label = if (includeDelivery) "Lowest (+ Delivery)" else "Lowest Shop Price",
                            valueA = priceA?.let(::formatBdt) ?: "Out of Stock",
                            valueB = priceB?.let(::formatBdt) ?: "Out of Stock",
                            isDifferent = priceA != priceB,
                        ),
                        SpecComparisonRow(
                            label = "30d Lowest Price",
                            valueA = first.priceHistory?.let { formatBdt(it.thirtyDayLowBdt) } ?: "—",
                            valueB = second.priceHistory?.let { formatBdt(it.thirtyDayLowBdt) } ?: "—",
                            isDifferent = first.priceHistory?.thirtyDayLowBdt != second.priceHistory?.thirtyDayLowBdt,
                        ),
                        SpecComparisonRow(
                            label = "Available Stores",
                            valueA = "${first.availableOffers.size} / ${first.offers.size} shops",
                            valueB = "${second.availableOffers.size} / ${second.offers.size} shops",
                            isDifferent = first.availableOffers.size != second.availableOffers.size,
                        ),
                        SpecComparisonRow(
                            label = "Price Spread Savings",
                            valueA = if (savingsA > 0) "Up to ${formatBdt(savingsA)}" else "—",
                            valueB = if (savingsB > 0) "Up to ${formatBdt(savingsB)}" else "—",
                            isDifferent = savingsA != savingsB,
                        ),
                    ),
                )
            }

            item(key = "spec_filter_row", contentType = "spec_filter_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "$totalSpecRows specs • $diffSpecRows differences",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.TextSecondary,
                    )
                    FilterChip(
                        selected = onlyDifferences,
                        onClick = { onlyDifferences = !onlyDifferences },
                        label = { Text("Differences Only") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AppColors.PrimaryContainer,
                            selectedLabelColor = AppColors.OnPrimaryContainer,
                            containerColor = AppColors.Surface,
                        ),
                    )
                }
            }

            if (displayedSections.isEmpty()) {
                item(key = "no_spec_diffs", contentType = "empty_diffs") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = AppColors.Surface,
                        border = BorderStroke(1.dp, AppColors.Border),
                    ) {
                        Text(
                            text = "No specification differences found between these two gadgets.",
                            modifier = Modifier.padding(18.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.TextSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                items(
                    items = displayedSections,
                    key = { "group_${it.groupTitle}" },
                    contentType = { "spec_group_compare" },
                ) { section ->
                    SpecGroupCompareCard(
                        groupTitle = section.groupTitle,
                        rows = section.rows,
                    )
                }
            }
        }
    }
}

@Composable
private fun CompareColumnCard(
    slotLabel: String,
    product: GadgetProduct,
    priceText: String,
    shopName: String,
    isCheaper: Boolean,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onOpen,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = AppColors.Surface,
        border = BorderStroke(
            width = if (isCheaper) 1.5.dp else 1.dp,
            color = if (isCheaper) AppColors.Emerald else AppColors.Border,
        ),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = slotLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextSecondary,
                )
                if (isCheaper) {
                    StatusBadge(
                        text = "Cheaper",
                        containerColor = AppColors.EmeraldSoft,
                        contentColor = AppColors.EmeraldDark,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppColors.ImageStage),
                contentAlignment = Alignment.Center,
            ) {
                ProductImageBox(
                    imageUrl = product.imageUrl,
                    category = product.category,
                    brand = product.brand,
                    contentDescription = product.name,
                    showBorder = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .padding(6.dp),
                )
            }

            Text(
                text = product.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = AppColors.TextPrimary,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = product.variant,
                style = MaterialTheme.typography.labelSmall,
                color = AppColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = priceText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (isCheaper) AppColors.EmeraldDark else AppColors.TextPrimary,
            )
            Text(
                text = "Best: $shopName",
                style = MaterialTheme.typography.labelSmall,
                color = AppColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "View Offers →",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = AppColors.Primary,
            )
        }
    }
}

@Composable
private fun SpecGroupCompareCard(
    groupTitle: String,
    rows: List<SpecComparisonRow>,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = AppColors.Surface,
        border = BorderStroke(1.dp, AppColors.Border),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = groupTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = AppColors.Primary,
            )
            rows.forEach { row ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (row.isDifferent) {
                                AppColors.PrimaryContainer.copy(alpha = 0.28f)
                            } else {
                                AppColors.Background
                            }
                        )
                        .border(
                            1.dp,
                            if (row.isDifferent) {
                                AppColors.Primary.copy(alpha = 0.28f)
                            } else {
                                AppColors.Border
                            },
                            RoundedCornerShape(10.dp),
                        )
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = row.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.TextSecondary,
                        )
                        if (row.isDifferent) {
                            Text(
                                text = "DIFF",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.Primary,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = row.valueA,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = AppColors.TextPrimary,
                        )
                        Text(
                            text = row.valueB,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = AppColors.TextPrimary,
                        )
                    }
                }
            }
        }
    }
}

private fun buildGroupedSpecComparison(
    first: GadgetProduct,
    second: GadgetProduct,
): List<GroupedSpecComparisonSection> {
    val groupTitles = (first.specifications.map { it.groupName } + second.specifications.map { it.groupName }).distinct()
    val groupsA = first.specifications.associateBy { it.groupName }
    val groupsB = second.specifications.associateBy { it.groupName }

    return groupTitles.mapNotNull { title ->
        val specsA = groupsA[title]?.specs?.associate { it.label to it.value }.orEmpty()
        val specsB = groupsB[title]?.specs?.associate { it.label to it.value }.orEmpty()
        val labels = (specsA.keys + specsB.keys).distinct()
        if (labels.isEmpty()) return@mapNotNull null

        val rows = labels.map { label ->
            val a = specsA[label] ?: "—"
            val b = specsB[label] ?: "—"
            SpecComparisonRow(
                label = label,
                valueA = a,
                valueB = b,
                isDifferent = !a.equals(b, ignoreCase = true),
            )
        }
        GroupedSpecComparisonSection(
            groupTitle = title,
            rows = rows,
        )
    }
}

internal fun filterComparePickerProducts(
    allProducts: List<GadgetProduct>,
    selectedCategory: GadgetCategory,
    query: String,
): List<GadgetProduct> {
    val categoryFiltered = if (selectedCategory == GadgetCategory.ALL) {
        allProducts
    } else {
        allProducts.filter { it.category == selectedCategory }
    }
    return categoryFiltered.filter { product ->
        com.codexrakib.webscraping.data.matchesSearchQuery(product, query)
    }
}

