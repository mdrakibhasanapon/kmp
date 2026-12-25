package com.codexrakib.webscraping.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.codexrakib.webscraping.model.GadgetCategory
import kotlinx.coroutines.launch

private val CategoryPillShape = RoundedCornerShape(50)
private val ArrowShape = RoundedCornerShape(50)

@Composable
fun CategoryIconStrip(
    selectedCategory: GadgetCategory,
    onCategorySelected: (GadgetCategory) -> Unit,
    showScrollArrows: Boolean,
    showDividers: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(if (showDividers) AppColors.Surface else Color.Transparent),
    ) {
        if (showDividers) {
            HorizontalDivider(color = AppColors.Border)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (showScrollArrows) 10.dp else 0.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showScrollArrows) {
                val canScrollBack by remember(listState) {
                    derivedStateOf { listState.canScrollBackward }
                }
                StripArrowButton(
                    symbol = "‹",
                    enabled = canScrollBack,
                    onClick = {
                        coroutineScope.launch {
                            listState.animateScrollBy(-360f)
                        }
                    },
                )
            }

            LazyRow(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = if (showDividers) 8.dp else 0.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(
                    items = GadgetCategory.entries,
                    key = { it.name },
                    contentType = { "category_tile" },
                ) { category ->
                    CategoryIconItem(
                        category = category,
                        isSelected = selectedCategory == category,
                        onClick = { onCategorySelected(category) },
                    )
                }
            }

            if (showScrollArrows) {
                val canScrollNext by remember(listState) {
                    derivedStateOf { listState.canScrollForward }
                }
                StripArrowButton(
                    symbol = "›",
                    enabled = canScrollNext,
                    onClick = {
                        coroutineScope.launch {
                            listState.animateScrollBy(360f)
                        }
                    },
                )
            }
        }
        if (showDividers) {
            HorizontalDivider(color = AppColors.Border)
        }
    }
}

@Composable
private fun CategoryIconItem(
    category: GadgetCategory,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val containerColor = if (isSelected) AppColors.EmeraldSoft else AppColors.Surface
    val borderColor = if (isSelected) AppColors.Emerald else AppColors.Border
    val iconTint = if (isSelected) AppColors.EmeraldDark else AppColors.EmeraldText
    val textColor = if (isSelected) AppColors.EmeraldDark else AppColors.TextPrimary

    Row(
        modifier = Modifier
            .height(38.dp)
            .clip(CategoryPillShape)
            .background(containerColor)
            .border(1.dp, borderColor, CategoryPillShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = category.iconVector(),
            contentDescription = category.label,
            tint = iconTint,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = category.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StripArrowButton(
    symbol: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val bgColor = if (enabled) AppColors.EmeraldSoft else AppColors.SurfaceMuted
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(ArrowShape)
            .background(bgColor)
            .border(1.dp, AppColors.Border, ArrowShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (enabled) AppColors.EmeraldDark else AppColors.TextSecondary.copy(alpha = 0.45f),
        )
    }
}
