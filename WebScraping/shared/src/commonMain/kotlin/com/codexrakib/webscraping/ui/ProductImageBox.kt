package com.codexrakib.webscraping.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.codexrakib.webscraping.data.defaultScraperBaseUrl
import com.codexrakib.webscraping.data.resolvePlatformImageUrl
import com.codexrakib.webscraping.model.GadgetCategory

private val ThumbnailShape = RoundedCornerShape(14.dp)

val LocalImageProxyBaseUrl = staticCompositionLocalOf { "" }

@Composable
fun ProductImageBox(
    imageUrl: String?,
    category: GadgetCategory,
    brand: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp? = null,
    showBorder: Boolean = true,
    shape: Shape = ThumbnailShape,
    imagePadding: Dp = 10.dp,
    contentScale: ContentScale = ContentScale.Fit,
) {
    val proxyBaseUrl = LocalImageProxyBaseUrl.current.ifBlank { defaultScraperBaseUrl() }
    val resolvedImageUrl = remember(imageUrl, proxyBaseUrl) {
        resolvePlatformImageUrl(imageUrl, proxyBaseUrl)
    }

    val baseModifier = (if (size != null) modifier.size(size) else modifier)
        .clip(shape)
        .background(AppColors.ImageStage)
        .let { if (showBorder) it.border(1.dp, AppColors.Border, shape) else it }

    Box(
        modifier = baseModifier,
        contentAlignment = Alignment.Center,
    ) {
        if (resolvedImageUrl.isNullOrBlank()) {
            CategoryThumbnailPlaceholder(
                category = category,
                brand = brand,
            )
        } else {
            var isLoaded by remember(resolvedImageUrl) { mutableStateOf(false) }

            if (!isLoaded) {
                CategoryThumbnailPlaceholder(
                    category = category,
                    brand = brand,
                )
            }

            AsyncImage(
                model = resolvedImageUrl,
                contentDescription = contentDescription,
                contentScale = contentScale,
                onSuccess = { isLoaded = true },
                onError = { isLoaded = false },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(imagePadding),
            )
        }
    }
}

@Composable
private fun CategoryThumbnailPlaceholder(
    category: GadgetCategory,
    brand: String,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.SurfaceSubtle)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        Icon(
            imageVector = category.iconVector(),
            contentDescription = null,
            tint = AppColors.EmeraldText,
            modifier = Modifier.size(34.dp),
        )
        Text(
            text = brand.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = AppColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
