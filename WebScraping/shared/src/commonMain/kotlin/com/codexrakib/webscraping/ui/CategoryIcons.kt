package com.codexrakib.webscraping.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.codexrakib.webscraping.model.GadgetCategory

fun GadgetCategory.iconVector(): ImageVector = when (this) {
    GadgetCategory.ALL -> CategoryVectors.AllGrid
    GadgetCategory.SMARTPHONES -> CategoryVectors.Smartphone
    GadgetCategory.SMARTWATCHES -> CategoryVectors.Smartwatch
    GadgetCategory.HEADPHONES -> CategoryVectors.Headphones
    GadgetCategory.SPEAKERS -> CategoryVectors.Speaker
    GadgetCategory.LAPTOPS -> CategoryVectors.Laptop
    GadgetCategory.TABLETS -> CategoryVectors.Tablet
    GadgetCategory.CAMERAS -> CategoryVectors.Camera
    GadgetCategory.GAMING -> CategoryVectors.Gamepad
    GadgetCategory.MICE -> CategoryVectors.Mouse
    GadgetCategory.KEYBOARDS -> CategoryVectors.Keyboard
    GadgetCategory.NETWORKING -> CategoryVectors.Router
    GadgetCategory.ACCESSORIES -> CategoryVectors.PowerAdapter
}

private object CategoryVectors {
    private val strokeColor = SolidColor(Color.Black)

    private fun outlineVector(
        name: String,
        block: PathBuilder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = null,
            fillAlpha = 1f,
            stroke = strokeColor,
            strokeAlpha = 1f,
            strokeLineWidth = 1.75f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            strokeLineMiter = 4f,
            pathFillType = PathFillType.NonZero,
            pathBuilder = block,
        )
    }.build()

    private fun PathBuilder.roundedRect(left: Float, top: Float, right: Float, bottom: Float) {
        moveTo(left, top)
        lineTo(right, top)
        lineTo(right, bottom)
        lineTo(left, bottom)
        close()
    }

    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        moveTo(cx + r, cy)
        arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = false, cx - r, cy)
        arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = false, cx + r, cy)
    }

    val AllGrid: ImageVector by lazy {
        outlineVector("AllGrid") {
            roundedRect(4f, 4f, 10f, 10f)
            roundedRect(14f, 4f, 20f, 10f)
            roundedRect(4f, 14f, 10f, 20f)
            roundedRect(14f, 14f, 20f, 20f)
        }
    }

    val Smartphone: ImageVector by lazy {
        outlineVector("Smartphone") {
            moveTo(8f, 3f)
            lineTo(16f, 3f)
            quadTo(17.5f, 3f, 17.5f, 4.5f)
            lineTo(17.5f, 19.5f)
            quadTo(17.5f, 21f, 16f, 21f)
            lineTo(8f, 21f)
            quadTo(6.5f, 21f, 6.5f, 19.5f)
            lineTo(6.5f, 4.5f)
            quadTo(6.5f, 3f, 8f, 3f)
            close()
            moveTo(10.5f, 5.5f)
            lineTo(13.5f, 5.5f)
            moveTo(11.5f, 18.5f)
            lineTo(12.5f, 18.5f)
        }
    }

    val Smartwatch: ImageVector by lazy {
        outlineVector("Smartwatch") {
            moveTo(9f, 6f)
            lineTo(9.5f, 2.5f)
            lineTo(14.5f, 2.5f)
            lineTo(15f, 6f)
            moveTo(9f, 18f)
            lineTo(9.5f, 21.5f)
            lineTo(14.5f, 21.5f)
            lineTo(15f, 18f)
            moveTo(8f, 6f)
            lineTo(16f, 6f)
            quadTo(17.5f, 6f, 17.5f, 7.5f)
            lineTo(17.5f, 16.5f)
            quadTo(17.5f, 18f, 16f, 18f)
            lineTo(8f, 18f)
            quadTo(6.5f, 18f, 6.5f, 16.5f)
            lineTo(6.5f, 7.5f)
            quadTo(6.5f, 6f, 8f, 6f)
            close()
            moveTo(12f, 9.5f)
            lineTo(12f, 12f)
            lineTo(14f, 13.5f)
        }
    }

    val Headphones: ImageVector by lazy {
        outlineVector("Headphones") {
            moveTo(4f, 14f)
            lineTo(4f, 12f)
            arcTo(8f, 8f, 0f, isMoreThanHalf = false, isPositiveArc = true, 20f, 12f)
            lineTo(20f, 14f)
            moveTo(4f, 14f)
            lineTo(6.5f, 14f)
            quadTo(7.5f, 14f, 7.5f, 15f)
            lineTo(7.5f, 19f)
            quadTo(7.5f, 20f, 6.5f, 20f)
            lineTo(4.5f, 20f)
            quadTo(3.5f, 20f, 3.5f, 19f)
            lineTo(3.5f, 15f)
            quadTo(3.5f, 14f, 4f, 14f)
            close()
            moveTo(17.5f, 14f)
            lineTo(20f, 14f)
            quadTo(20.5f, 14f, 20.5f, 15f)
            lineTo(20.5f, 19f)
            quadTo(20.5f, 20f, 19.5f, 20f)
            lineTo(17.5f, 20f)
            quadTo(16.5f, 20f, 16.5f, 19f)
            lineTo(16.5f, 15f)
            quadTo(16.5f, 14f, 17.5f, 14f)
            close()
        }
    }

    val Speaker: ImageVector by lazy {
        outlineVector("Speaker") {
            moveTo(8f, 3f)
            lineTo(16f, 3f)
            quadTo(17f, 3f, 17f, 4f)
            lineTo(17f, 20f)
            quadTo(17f, 21f, 16f, 21f)
            lineTo(8f, 21f)
            quadTo(7f, 21f, 7f, 20f)
            lineTo(7f, 4f)
            quadTo(7f, 3f, 8f, 3f)
            close()
            circle(12f, 8f, 1.8f)
            circle(12f, 15.5f, 3f)
        }
    }

    val Laptop: ImageVector by lazy {
        outlineVector("Laptop") {
            moveTo(5f, 5f)
            lineTo(19f, 5f)
            quadTo(20f, 5f, 20f, 6f)
            lineTo(20f, 15.5f)
            lineTo(4f, 15.5f)
            lineTo(4f, 6f)
            quadTo(4f, 5f, 5f, 5f)
            close()
            moveTo(2.5f, 18.5f)
            lineTo(21.5f, 18.5f)
        }
    }

    val Tablet: ImageVector by lazy {
        outlineVector("Tablet") {
            moveTo(6f, 3f)
            lineTo(18f, 3f)
            quadTo(19.5f, 3f, 19.5f, 4.5f)
            lineTo(19.5f, 19.5f)
            quadTo(19.5f, 21f, 18f, 21f)
            lineTo(6f, 21f)
            quadTo(4.5f, 21f, 4.5f, 19.5f)
            lineTo(4.5f, 4.5f)
            quadTo(4.5f, 3f, 6f, 3f)
            close()
            moveTo(11f, 18.5f)
            lineTo(13f, 18.5f)
        }
    }

    val Camera: ImageVector by lazy {
        outlineVector("Camera") {
            moveTo(4f, 7.5f)
            lineTo(8f, 7.5f)
            lineTo(9.5f, 5f)
            lineTo(14.5f, 5f)
            lineTo(16f, 7.5f)
            lineTo(20f, 7.5f)
            quadTo(21f, 7.5f, 21f, 8.5f)
            lineTo(21f, 18.5f)
            quadTo(21f, 19.5f, 20f, 19.5f)
            lineTo(4f, 19.5f)
            quadTo(3f, 19.5f, 3f, 18.5f)
            lineTo(3f, 8.5f)
            quadTo(3f, 7.5f, 4f, 7.5f)
            close()
            circle(12f, 13.5f, 3.5f)
        }
    }

    val Gamepad: ImageVector by lazy {
        outlineVector("Gamepad") {
            moveTo(6.5f, 8f)
            lineTo(17.5f, 8f)
            quadTo(21.5f, 8f, 21.5f, 12.5f)
            quadTo(21.5f, 17f, 17.5f, 17f)
            lineTo(15.5f, 17f)
            lineTo(14f, 15f)
            lineTo(10f, 15f)
            lineTo(8.5f, 17f)
            lineTo(6.5f, 17f)
            quadTo(2.5f, 17f, 2.5f, 12.5f)
            quadTo(2.5f, 8f, 6.5f, 8f)
            close()
            // D-pad
            moveTo(7.5f, 10.75f); lineTo(7.5f, 14.25f)
            moveTo(5.75f, 12.5f); lineTo(9.25f, 12.5f)
            // Action dots
            circle(15.5f, 11.5f, 0.7f)
            circle(17.5f, 13.5f, 0.7f)
        }
    }

    val Router: ImageVector by lazy {
        outlineVector("Router") {
            moveTo(4f, 14f)
            lineTo(20f, 14f)
            quadTo(21f, 14f, 21f, 15f)
            lineTo(21f, 19f)
            quadTo(21f, 20f, 20f, 20f)
            lineTo(4f, 20f)
            quadTo(3f, 20f, 3f, 19f)
            lineTo(3f, 15f)
            quadTo(3f, 14f, 4f, 14f)
            close()
            // LED dots
            moveTo(7f, 17f); lineTo(7.5f, 17f)
            moveTo(10f, 17f); lineTo(10.5f, 17f)
            // Wi-Fi arcs above
            moveTo(8f, 10.5f)
            arcTo(5.5f, 5.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 16f, 10.5f)
            moveTo(5.5f, 8f)
            arcTo(9f, 9f, 0f, isMoreThanHalf = false, isPositiveArc = true, 18.5f, 8f)
        }
    }

    val PowerAdapter: ImageVector by lazy {
        outlineVector("PowerAdapter") {
            moveTo(9.5f, 3f); lineTo(9.5f, 6f)
            moveTo(14.5f, 3f); lineTo(14.5f, 6f)
            moveTo(7.5f, 6f)
            lineTo(16.5f, 6f)
            quadTo(17.5f, 6f, 17.5f, 7f)
            lineTo(17.5f, 19.5f)
            quadTo(17.5f, 20.5f, 16.5f, 20.5f)
            lineTo(7.5f, 20.5f)
            quadTo(6.5f, 20.5f, 6.5f, 19.5f)
            lineTo(6.5f, 7f)
            quadTo(6.5f, 6f, 7.5f, 6f)
            close()
            // Lightning bolt
            moveTo(12.5f, 9.5f)
            lineTo(10f, 13.5f)
            lineTo(12.2f, 13.5f)
            lineTo(11.5f, 17f)
            lineTo(14f, 13f)
            lineTo(11.8f, 13f)
            close()
        }
    }

    val Mouse: ImageVector by lazy {
        outlineVector("Mouse") {
            moveTo(12f, 3.5f)
            curveTo(15.6f, 3.5f, 17.5f, 5.8f, 17.5f, 9.5f)
            lineTo(17.5f, 15f)
            curveTo(17.5f, 18.6f, 15.1f, 20.5f, 12f, 20.5f)
            curveTo(8.9f, 20.5f, 6.5f, 18.6f, 6.5f, 15f)
            lineTo(6.5f, 9.5f)
            curveTo(6.5f, 5.8f, 8.4f, 3.5f, 12f, 3.5f)
            close()
            moveTo(12f, 7f)
            lineTo(12f, 10.5f)
        }
    }

    val Keyboard: ImageVector by lazy {
        outlineVector("Keyboard") {
            moveTo(3.5f, 6.5f)
            lineTo(20.5f, 6.5f)
            quadTo(21.5f, 6.5f, 21.5f, 7.5f)
            lineTo(21.5f, 16.5f)
            quadTo(21.5f, 17.5f, 20.5f, 17.5f)
            lineTo(3.5f, 17.5f)
            quadTo(2.5f, 17.5f, 2.5f, 16.5f)
            lineTo(2.5f, 7.5f)
            quadTo(2.5f, 6.5f, 3.5f, 6.5f)
            close()
            moveTo(6f, 10f); lineTo(7.5f, 10f)
            moveTo(10f, 10f); lineTo(11.5f, 10f)
            moveTo(14f, 10f); lineTo(15.5f, 10f)
            moveTo(17.5f, 10f); lineTo(18.5f, 10f)
            moveTo(7.5f, 14f); lineTo(16.5f, 14f)
        }
    }
}
