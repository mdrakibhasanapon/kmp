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

object UiIcons {
    private val strokeColor = SolidColor(Color.Black)

    private fun outlineIcon(
        name: String,
        fill: SolidColor? = null,
        block: PathBuilder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = fill,
            stroke = strokeColor,
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathFillType = PathFillType.NonZero,
            pathBuilder = block,
        )
    }.build()

    val Eye: ImageVector by lazy {
        outlineIcon("Eye") {
            moveTo(2.5f, 12f)
            curveTo(4.6f, 7.6f, 8.1f, 5.5f, 12f, 5.5f)
            curveTo(15.9f, 5.5f, 19.4f, 7.6f, 21.5f, 12f)
            curveTo(19.4f, 16.4f, 15.9f, 18.5f, 12f, 18.5f)
            curveTo(8.1f, 18.5f, 4.6f, 16.4f, 2.5f, 12f)
            close()
            moveTo(14.8f, 12f)
            arcTo(2.8f, 2.8f, 0f, isMoreThanHalf = true, isPositiveArc = false, 9.2f, 12f)
            arcTo(2.8f, 2.8f, 0f, isMoreThanHalf = true, isPositiveArc = false, 14.8f, 12f)
        }
    }

    val Search: ImageVector by lazy {
        outlineIcon("Search") {
            moveTo(15.8f, 15.8f)
            lineTo(20.5f, 20.5f)
            moveTo(17.2f, 10.8f)
            arcTo(6.4f, 6.4f, 0f, isMoreThanHalf = true, isPositiveArc = false, 4.4f, 10.8f)
            arcTo(6.4f, 6.4f, 0f, isMoreThanHalf = true, isPositiveArc = false, 17.2f, 10.8f)
        }
    }

    val Home: ImageVector by lazy {
        outlineIcon("Home") {
            moveTo(3.5f, 10.5f)
            lineTo(12f, 3.5f)
            lineTo(20.5f, 10.5f)
            moveTo(5.5f, 9.5f)
            lineTo(5.5f, 19.5f)
            quadTo(5.5f, 20.5f, 6.5f, 20.5f)
            lineTo(17.5f, 20.5f)
            quadTo(18.5f, 20.5f, 18.5f, 19.5f)
            lineTo(18.5f, 9.5f)
            moveTo(9.8f, 20.5f)
            lineTo(9.8f, 14f)
            lineTo(14.2f, 14f)
            lineTo(14.2f, 20.5f)
        }
    }

    val HeartOutline: ImageVector by lazy {
        outlineIcon("HeartOutline") {
            moveTo(12f, 20.2f)
            curveTo(12f, 20.2f, 4f, 14.8f, 4f, 9.2f)
            curveTo(4f, 6.4f, 6.2f, 4.3f, 8.8f, 4.3f)
            curveTo(10.3f, 4.3f, 11.4f, 5.1f, 12f, 6.2f)
            curveTo(12.6f, 5.1f, 13.7f, 4.3f, 15.2f, 4.3f)
            curveTo(17.8f, 4.3f, 20f, 6.4f, 20f, 9.2f)
            curveTo(20f, 14.8f, 12f, 20.2f, 12f, 20.2f)
            close()
        }
    }

    val HeartFilled: ImageVector by lazy {
        outlineIcon("HeartFilled", fill = strokeColor) {
            moveTo(12f, 20.2f)
            curveTo(12f, 20.2f, 4f, 14.8f, 4f, 9.2f)
            curveTo(4f, 6.4f, 6.2f, 4.3f, 8.8f, 4.3f)
            curveTo(10.3f, 4.3f, 11.4f, 5.1f, 12f, 6.2f)
            curveTo(12.6f, 5.1f, 13.7f, 4.3f, 15.2f, 4.3f)
            curveTo(17.8f, 4.3f, 20f, 6.4f, 20f, 9.2f)
            curveTo(20f, 14.8f, 12f, 20.2f, 12f, 20.2f)
            close()
        }
    }

    val Cart: ImageVector by lazy {
        outlineIcon("Cart") {
            moveTo(3f, 4.5f)
            lineTo(5.8f, 4.5f)
            lineTo(8.2f, 15.2f)
            quadTo(8.4f, 16.2f, 9.4f, 16.2f)
            lineTo(18.5f, 16.2f)
            quadTo(19.4f, 16.2f, 19.7f, 15.3f)
            lineTo(21f, 8.2f)
            lineTo(6.6f, 8.2f)
            moveTo(9.8f, 19.5f)
            arcTo(1.2f, 1.2f, 0f, isMoreThanHalf = true, isPositiveArc = false, 9.8f, 19.51f)
            moveTo(17.8f, 19.5f)
            arcTo(1.2f, 1.2f, 0f, isMoreThanHalf = true, isPositiveArc = false, 17.8f, 19.51f)
        }
    }

    val Trash: ImageVector by lazy {
        outlineIcon("Trash") {
            moveTo(4.5f, 6.5f)
            lineTo(19.5f, 6.5f)
            moveTo(9.5f, 6.5f)
            lineTo(9.5f, 4f)
            lineTo(14.5f, 4f)
            lineTo(14.5f, 6.5f)
            moveTo(6.8f, 6.5f)
            lineTo(7.6f, 19.2f)
            quadTo(7.7f, 20.2f, 8.7f, 20.2f)
            lineTo(15.3f, 20.2f)
            quadTo(16.3f, 20.2f, 16.4f, 19.2f)
            lineTo(17.2f, 6.5f)
            moveTo(10.2f, 10.5f)
            lineTo(10.2f, 16.5f)
            moveTo(13.8f, 10.5f)
            lineTo(13.8f, 16.5f)
        }
    }

    val Share: ImageVector by lazy {
        outlineIcon("Share") {
            moveTo(16.5f, 5.5f)
            arcTo(2.2f, 2.2f, 0f, isMoreThanHalf = true, isPositiveArc = false, 16.5f, 5.51f)
            moveTo(6.5f, 12f)
            arcTo(2.2f, 2.2f, 0f, isMoreThanHalf = true, isPositiveArc = false, 6.5f, 12.01f)
            moveTo(16.5f, 18.5f)
            arcTo(2.2f, 2.2f, 0f, isMoreThanHalf = true, isPositiveArc = false, 16.5f, 18.51f)
            moveTo(8.5f, 10.9f)
            lineTo(14.5f, 6.8f)
            moveTo(8.5f, 13.1f)
            lineTo(14.5f, 17.2f)
        }
    }

    val CompareArrows: ImageVector by lazy {
        outlineIcon("CompareArrows") {
            moveTo(4f, 8f)
            lineTo(19f, 8f)
            moveTo(15.5f, 4.5f)
            lineTo(19f, 8f)
            lineTo(15.5f, 11.5f)
            moveTo(20f, 16f)
            lineTo(5f, 16f)
            moveTo(8.5f, 12.5f)
            lineTo(5f, 16f)
            lineTo(8.5f, 19.5f)
        }
    }

    val ArrowBack: ImageVector by lazy {
        outlineIcon("ArrowBack") {
            moveTo(19f, 12f)
            lineTo(5f, 12f)
            moveTo(11f, 6f)
            lineTo(5f, 12f)
            lineTo(11f, 18f)
        }
    }

    val ChevronUp: ImageVector by lazy {
        outlineIcon("ChevronUp") {
            moveTo(6f, 14.5f)
            lineTo(12f, 8.5f)
            lineTo(18f, 14.5f)
        }
    }

    val ChevronDown: ImageVector by lazy {
        outlineIcon("ChevronDown") {
            moveTo(6f, 9.5f)
            lineTo(12f, 15.5f)
            lineTo(18f, 9.5f)
        }
    }

    val PlayArrow: ImageVector by lazy {
        outlineIcon("PlayArrow", fill = strokeColor) {
            moveTo(8f, 6f)
            lineTo(18f, 12f)
            lineTo(8f, 18f)
            close()
        }
    }

    val FilterSliders: ImageVector by lazy {
        outlineIcon("FilterSliders") {
            moveTo(4f, 7f)
            lineTo(20f, 7f)
            moveTo(7f, 12f)
            lineTo(17f, 12f)
            moveTo(10f, 17f)
            lineTo(14f, 17f)
        }
    }

    val Sun: ImageVector by lazy {
        outlineIcon("Sun") {
            moveTo(15.6f, 12f)
            arcTo(3.6f, 3.6f, 0f, isMoreThanHalf = true, isPositiveArc = false, 8.4f, 12f)
            arcTo(3.6f, 3.6f, 0f, isMoreThanHalf = true, isPositiveArc = false, 15.6f, 12f)
            moveTo(12f, 3f)
            lineTo(12f, 5f)
            moveTo(12f, 19f)
            lineTo(12f, 21f)
            moveTo(3f, 12f)
            lineTo(5f, 12f)
            moveTo(19f, 12f)
            lineTo(21f, 12f)
            moveTo(5.6f, 5.6f)
            lineTo(7f, 7f)
            moveTo(17f, 17f)
            lineTo(18.4f, 18.4f)
            moveTo(18.4f, 5.6f)
            lineTo(17f, 7f)
            moveTo(7f, 17f)
            lineTo(5.6f, 18.4f)
        }
    }

    val Moon: ImageVector by lazy {
        outlineIcon("Moon") {
            moveTo(19.5f, 14.5f)
            arcTo(7.5f, 7.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 9.5f, 4.5f)
            arcTo(6f, 6f, 0f, isMoreThanHalf = false, isPositiveArc = false, 19.5f, 14.5f)
            close()
        }
    }

    val Close: ImageVector by lazy {
        outlineIcon("Close") {
            moveTo(6.5f, 6.5f)
            lineTo(17.5f, 17.5f)
            moveTo(17.5f, 6.5f)
            lineTo(6.5f, 17.5f)
        }
    }

    val ArrowUpLeft: ImageVector by lazy {
        outlineIcon("ArrowUpLeft") {
            moveTo(17f, 17f)
            lineTo(7f, 7f)
            moveTo(7f, 15f)
            lineTo(7f, 7f)
            lineTo(15f, 7f)
        }
    }
}
