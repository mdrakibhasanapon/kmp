package com.codexrakib.webscraping.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codexrakib.webscraping.data.AttributeFilterKey
import com.codexrakib.webscraping.data.CategoryFilterGroup
import com.codexrakib.webscraping.model.ShopTier
import com.codexrakib.webscraping.model.SortOption

@Composable
fun WebFiltersSidebar(
    filterGroups: List<CategoryFilterGroup>,
    selectedAttributeFilters: Map<AttributeFilterKey, Set<String>>,
    minPriceBdt: Int?,
    maxPriceBdt: Int?,
    sortOption: SortOption,
    onlyInStock: Boolean,
    onlyOfficialWarranty: Boolean,
    selectedShopTier: ShopTier?,
    includeDeliveryInCompare: Boolean,
    onApplyPriceRange: (Int?, Int?) -> Unit,
    onSortSelected: (SortOption) -> Unit,
    onToggleOnlyInStock: () -> Unit,
    onToggleOfficialWarranty: () -> Unit,
    onSelectShopTier: (ShopTier?) -> Unit,
    onToggleIncludeDelivery: () -> Unit,
    onToggleAttributeFilter: (AttributeFilterKey, String) -> Unit,
    onResetAllFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val focusManager = LocalFocusManager.current

    var priceExpanded by remember { mutableStateOf(true) }
    var sortExpanded by remember { mutableStateOf(true) }
    var shopExpanded by remember { mutableStateOf(true) }
    val expandedGroups = remember { mutableStateMapOf<AttributeFilterKey, Boolean>() }
    val groupQueries = remember { mutableStateMapOf<AttributeFilterKey, String>() }

    var minInput by remember(minPriceBdt) { mutableStateOf(minPriceBdt?.toString().orEmpty()) }
    var maxInput by remember(maxPriceBdt) { mutableStateOf(maxPriceBdt?.toString().orEmpty()) }

    val hasAnyActiveFilter = onlyInStock ||
        onlyOfficialWarranty ||
        selectedShopTier != null ||
        includeDeliveryInCompare ||
        minPriceBdt != null ||
        maxPriceBdt != null ||
        selectedAttributeFilters.values.any { it.isNotEmpty() }

    val submitPriceRange: () -> Unit = {
        focusManager.clearFocus()
        onApplyPriceRange(
            minInput.trim().toIntOrNull(),
            maxInput.trim().toIntOrNull(),
        )
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = AppColors.Surface,
        border = BorderStroke(1.dp, AppColors.Border),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Filters",
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary,
                )
                if (hasAnyActiveFilter) {
                    TextButton(onClick = onResetAllFilters) {
                        Text(
                            text = "Reset",
                            color = AppColors.Crimson,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            HorizontalDivider(color = AppColors.Border)

            // Price Range
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SidebarSectionHeader(
                    title = "Price Range",
                    expanded = priceExpanded,
                    onToggle = { priceExpanded = !priceExpanded },
                )

                if (priceExpanded) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CompactNumberBox(
                            value = minInput,
                            placeholder = "0",
                            onValueChange = { raw -> minInput = raw.filter(Char::isDigit) },
                            onDone = submitPriceRange,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "-",
                            color = AppColors.TextSecondary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        CompactNumberBox(
                            value = maxInput,
                            placeholder = "255000",
                            onValueChange = { raw -> maxInput = raw.filter(Char::isDigit) },
                            onDone = submitPriceRange,
                            modifier = Modifier.weight(1.25f),
                        )
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(AppColors.Surface)
                                .border(1.2.dp, AppColors.Primary, RoundedCornerShape(8.dp))
                                .clickable(role = Role.Button, onClick = submitPriceRange),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = UiIcons.PlayArrow,
                                contentDescription = "Apply Price Range",
                                tint = AppColors.Primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = AppColors.Border)

            // Exclude Out of Stock
            SidebarCheckboxRow(
                label = "Exclude Out of Stock",
                checked = onlyInStock,
                onClick = onToggleOnlyInStock,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )

            HorizontalDivider(color = AppColors.Border)

            // Sort By
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SidebarSectionHeader(
                    title = "Sort By",
                    expanded = sortExpanded,
                    onToggle = { sortExpanded = !sortExpanded },
                )
                if (sortExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        SortOption.entries.forEach { option ->
                            SidebarCheckboxRow(
                                label = option.label,
                                checked = sortOption == option,
                                onClick = { onSortSelected(option) },
                            )
                        }
                    }
                }
            }

            // Category-specific attribute filter groups (Brand -> Processor -> RAM -> Storage -> OS -> Variants -> Features)
            val orderedFilterGroups = remember(filterGroups) {
                filterGroups.sortedBy { webSidebarGroupOrder(it.key) }
            }
            orderedFilterGroups.forEach { group ->
                HorizontalDivider(color = AppColors.Border)
                val isExpanded = expandedGroups[group.key] ?: true
                val filterQuery = groupQueries[group.key].orEmpty()
                val selectedIds = selectedAttributeFilters[group.key].orEmpty()
                val filteredOptions = remember(group.options, filterQuery) {
                    val trimmed = filterQuery.trim()
                    if (trimmed.isEmpty()) {
                        group.options
                    } else {
                        group.options.filter { it.label.contains(trimmed, ignoreCase = true) }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SidebarSectionHeader(
                        title = group.title,
                        expanded = isExpanded,
                        onToggle = { expandedGroups[group.key] = !isExpanded },
                    )

                    if (isExpanded) {
                        if (group.options.size >= 4) {
                            SidebarSearchPill(
                                value = filterQuery,
                                placeholder = "Search ${group.title}",
                                onValueChange = { groupQueries[group.key] = it },
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            filteredOptions.forEach { option ->
                                SidebarCheckboxRow(
                                    label = option.label,
                                    checked = option.id in selectedIds,
                                    onClick = { onToggleAttributeFilter(group.key, option.id) },
                                )
                            }
                            if (filteredOptions.isEmpty()) {
                                Text(
                                    text = "No matching ${group.title.lowercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AppColors.TextSecondary,
                                    modifier = Modifier.padding(vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = AppColors.Border)

            // Shop Tier & Warranty
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SidebarSectionHeader(
                    title = "Shops & Warranty",
                    expanded = shopExpanded,
                    onToggle = { shopExpanded = !shopExpanded },
                )

                if (shopExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        SidebarCheckboxRow(
                            label = "Official Warranty",
                            checked = onlyOfficialWarranty,
                            onClick = onToggleOfficialWarranty,
                        )
                        ShopTier.entries.forEach { tier ->
                            SidebarCheckboxRow(
                                label = tier.label,
                                checked = selectedShopTier == tier,
                                onClick = { onSelectShopTier(tier) },
                            )
                        }
                        SidebarCheckboxRow(
                            label = "Include Delivery Fee",
                            checked = includeDeliveryInCompare,
                            onClick = onToggleIncludeDelivery,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SidebarSectionHeader(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .clickable(role = Role.Button, onClick = onToggle)
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = AppColors.TextPrimary,
        )
        Icon(
            imageVector = if (expanded) UiIcons.ChevronUp else UiIcons.ChevronDown,
            contentDescription = if (expanded) "Collapse $title" else "Expand $title",
            tint = AppColors.TextSecondary,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun SidebarCheckboxRow(
    label: String,
    checked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .clickable(role = Role.Checkbox, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(
                checkedColor = AppColors.Primary,
                uncheckedColor = AppColors.BorderStrong,
                checkmarkColor = AppColors.OnPrimary,
            ),
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (checked) AppColors.TextPrimary else AppColors.TextSecondary,
            fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CompactNumberBox(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(AppColors.Surface)
            .border(1.dp, AppColors.BorderStrong, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                fontSize = 13.sp,
                color = AppColors.TextPrimary,
                fontWeight = FontWeight.Medium,
            ),
            cursorBrush = SolidColor(AppColors.Primary),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { innerTextField ->
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        fontSize = 13.sp,
                        color = AppColors.TextSecondary.copy(alpha = 0.7f),
                        maxLines = 1,
                    )
                }
                innerTextField()
            },
        )
    }
}

@Composable
private fun SidebarSearchPill(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(AppColors.Background)
            .border(1.dp, AppColors.Border, RoundedCornerShape(17.dp))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(modifier = Modifier.width(2.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                fontSize = 13.sp,
                color = AppColors.TextPrimary,
            ),
            cursorBrush = SolidColor(AppColors.Primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { innerTextField ->
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        fontSize = 13.sp,
                        color = AppColors.TextSecondary.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                innerTextField()
            },
        )
    }
}

private fun webSidebarGroupOrder(key: AttributeFilterKey): Int = when (key) {
    AttributeFilterKey.BRAND -> 0
    AttributeFilterKey.PROCESSOR -> 1
    AttributeFilterKey.RAM -> 2
    AttributeFilterKey.STORAGE -> 3
    AttributeFilterKey.OS -> 4
    AttributeFilterKey.VARIANTS -> 5
    AttributeFilterKey.FEATURE -> 6
}
