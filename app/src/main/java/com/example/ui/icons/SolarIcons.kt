package com.example.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Curated Solar-inspired rounded linear/broken icon pack (24dp grid, 1.85dp rounded strokes).
 * Clean geometric curves and soft open breaks tailored for Neumorphic surfaces.
 */
object SolarIcons {

    private fun solar(name: String, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = "Solar_$name",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = block
            )
        }.build()

    private fun solarFilled(name: String, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = "SolarFilled_$name",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color.Black),
                pathBuilder = block
            )
        }.build()

    val Home: ImageVector by lazy {
        solar("Home") {
            moveTo(2.5f, 11.2f)
            lineTo(10.3f, 4.4f)
            quadTo(12f, 3f, 13.7f, 4.4f)
            lineTo(21.5f, 11.2f)
            moveTo(5.2f, 9.5f)
            verticalLineTo(18.2f)
            quadTo(5.2f, 20.5f, 7.5f, 20.5f)
            horizontalLineTo(16.5f)
            quadTo(18.8f, 20.5f, 18.8f, 18.2f)
            verticalLineTo(12.2f)
            moveTo(9.8f, 20.5f)
            verticalLineTo(15.5f)
            quadTo(9.8f, 13.8f, 12f, 13.8f)
            quadTo(14.2f, 13.8f, 14.2f, 15.5f)
            verticalLineTo(20.5f)
        }
    }

    val HomeBold: ImageVector by lazy {
        solarFilled("HomeBold") {
            moveTo(12f, 3.1f)
            curveTo(11.3f, 3.1f, 10.6f, 3.35f, 10.1f, 3.8f)
            lineTo(3.4f, 9.7f)
            curveTo(2.8f, 10.2f, 2.5f, 11f, 2.7f, 11.8f)
            curveTo(2.9f, 12.6f, 3.6f, 13.1f, 4.4f, 13.1f)
            horizontalLineTo(4.8f)
            verticalLineTo(18.2f)
            curveTo(4.8f, 19.9f, 6.2f, 21.2f, 7.8f, 21.2f)
            horizontalLineTo(16.2f)
            curveTo(17.8f, 21.2f, 19.2f, 19.9f, 19.2f, 18.2f)
            verticalLineTo(13.1f)
            horizontalLineTo(19.6f)
            curveTo(20.4f, 13.1f, 21.1f, 12.6f, 21.3f, 11.8f)
            curveTo(21.5f, 11f, 21.2f, 10.2f, 20.6f, 9.7f)
            lineTo(13.9f, 3.8f)
            curveTo(13.4f, 3.35f, 12.7f, 3.1f, 12f, 3.1f)
            close()
            moveTo(10.5f, 16.5f)
            curveTo(10.5f, 15.7f, 11.2f, 15f, 12f, 15f)
            curveTo(12.8f, 15f, 13.5f, 15.7f, 13.5f, 16.5f)
            verticalLineTo(19.2f)
            horizontalLineTo(10.5f)
            close()
        }
    }

    val User: ImageVector by lazy {
        solar("User") {
            moveTo(12f, 6.2f)
            arcTo(3.6f, 3.6f, 0f, true, true, 11.99f, 6.2f)
            moveTo(4.8f, 19.6f)
            curveTo(4.8f, 15.8f, 8.0f, 13.8f, 12f, 13.8f)
            curveTo(16.0f, 13.8f, 19.2f, 15.8f, 19.2f, 19.6f)
        }
    }

    val Users: ImageVector by lazy {
        solar("Users") {
            // Primary circle head
            moveTo(9.5f, 6.5f)
            arcTo(3.2f, 3.2f, 0f, true, true, 9.49f, 6.5f)
            // Primary shoulder arc
            moveTo(3.5f, 19.2f)
            curveTo(3.5f, 15.8f, 6.2f, 14f, 9.5f, 14f)
            curveTo(12.8f, 14f, 15.5f, 15.8f, 15.5f, 19.2f)
            // Secondary head
            moveTo(15.6f, 6.9f)
            curveTo(17.2f, 6.5f, 18.8f, 7.6f, 18.8f, 9.3f)
            curveTo(18.8f, 10.6f, 17.8f, 11.7f, 16.5f, 11.9f)
            // Secondary shoulder
            moveTo(17.5f, 14.4f)
            curveTo(19.4f, 14.9f, 20.8f, 16.4f, 20.8f, 18.8f)
        }
    }

    val UsersBold: ImageVector by lazy {
        solar("UsersBold") {
            moveTo(9.5f, 6.2f)
            arcTo(3.3f, 3.3f, 0f, true, true, 9.49f, 6.2f)
            moveTo(3.2f, 19.4f)
            curveTo(3.2f, 15.6f, 6.1f, 13.7f, 9.5f, 13.7f)
            curveTo(12.9f, 13.7f, 15.8f, 15.6f, 15.8f, 19.4f)
            moveTo(15.5f, 6.7f)
            curveTo(17.3f, 6.3f, 19f, 7.5f, 19f, 9.3f)
            curveTo(19f, 10.8f, 17.9f, 11.9f, 16.5f, 12.1f)
            moveTo(17.4f, 14.3f)
            curveTo(19.5f, 14.8f, 21f, 16.5f, 21f, 19f)
        }
    }

    val Goals: ImageVector by lazy {
        solar("Goals") {
            // Piggy / Reserve ring target
            moveTo(12f, 3.5f)
            arcTo(8.5f, 8.5f, 0f, true, true, 11.99f, 3.5f)
            moveTo(12f, 7.5f)
            arcTo(4.5f, 4.5f, 0f, true, true, 11.99f, 7.5f)
            moveTo(12f, 12f)
            lineTo(18.2f, 5.8f)
            moveTo(15.5f, 5.8f)
            horizontalLineTo(18.2f)
            verticalLineTo(8.5f)
        }
    }

    val GoalsBold: ImageVector by lazy {
        solar("GoalsBold") {
            moveTo(12f, 3.3f)
            arcTo(8.7f, 8.7f, 0f, true, true, 11.99f, 3.3f)
            moveTo(12f, 7.2f)
            arcTo(4.8f, 4.8f, 0f, true, true, 11.99f, 7.2f)
            moveTo(12f, 12f)
            lineTo(18.6f, 5.4f)
            moveTo(15.2f, 5.4f)
            horizontalLineTo(18.6f)
            verticalLineTo(8.8f)
        }
    }

    val Settings: ImageVector by lazy {
        solar("Settings") {
            // Rounded Solar gear / sliders aesthetic
            moveTo(12f, 8.8f)
            arcTo(3.2f, 3.2f, 0f, true, true, 11.99f, 8.8f)
            moveTo(12f, 3.2f)
            lineTo(13.6f, 5.1f)
            lineTo(16.1f, 4.7f)
            lineTo(16.8f, 7.1f)
            lineTo(19.2f, 8f)
            lineTo(18.6f, 10.5f)
            lineTo(20.4f, 12.2f)
            lineTo(18.6f, 14f)
            lineTo(19.2f, 16.5f)
            lineTo(16.8f, 17.3f)
            lineTo(16.1f, 19.7f)
            lineTo(13.6f, 19.2f)
            lineTo(12f, 21f)
            lineTo(10.4f, 19.2f)
            lineTo(7.9f, 19.7f)
            lineTo(7.2f, 17.3f)
            lineTo(4.8f, 16.5f)
            lineTo(5.4f, 14f)
            lineTo(3.6f, 12.2f)
            lineTo(5.4f, 10.5f)
            lineTo(4.8f, 8f)
            lineTo(7.2f, 7.1f)
            lineTo(7.9f, 4.7f)
            lineTo(10.4f, 5.1f)
            close()
        }
    }

    val Plus: ImageVector by lazy {
        solar("Plus") {
            moveTo(12f, 5f)
            verticalLineTo(19f)
            moveTo(5f, 12f)
            horizontalLineTo(19f)
        }
    }

    val ArrowLeft: ImageVector by lazy {
        solar("ArrowLeft") {
            moveTo(19.5f, 12f)
            horizontalLineTo(4.8f)
            moveTo(10.5f, 6f)
            lineTo(4.5f, 12f)
            lineTo(10.5f, 18f)
        }
    }

    val ArrowRight: ImageVector by lazy {
        solar("ArrowRight") {
            moveTo(4.5f, 12f)
            horizontalLineTo(19.2f)
            moveTo(13.5f, 6f)
            lineTo(19.5f, 12f)
            lineTo(13.5f, 18f)
        }
    }

    val ChevronLeft: ImageVector by lazy {
        solar("ChevronLeft") {
            moveTo(14.5f, 6f)
            lineTo(8.5f, 12f)
            lineTo(14.5f, 18f)
        }
    }

    val ChevronRight: ImageVector by lazy {
        solar("ChevronRight") {
            moveTo(9.5f, 6f)
            lineTo(15.5f, 12f)
            lineTo(9.5f, 18f)
        }
    }

    val Bell: ImageVector by lazy {
        solar("Bell") {
            moveTo(12f, 3.5f)
            curveTo(8.4f, 3.5f, 6f, 6.2f, 6f, 9.6f)
            verticalLineTo(13.5f)
            lineTo(4.2f, 16.5f)
            horizontalLineTo(19.8f)
            lineTo(18f, 13.5f)
            verticalLineTo(9.6f)
            curveTo(18f, 6.2f, 15.6f, 3.5f, 12f, 3.5f)
            close()
            moveTo(9.6f, 19.2f)
            curveTo(10.2f, 20.3f, 11.1f, 20.8f, 12f, 20.8f)
            curveTo(12.9f, 20.8f, 13.8f, 20.3f, 14.4f, 19.2f)
        }
    }

    val QrCode: ImageVector by lazy {
        solar("QrCode") {
            // Top-left square
            moveTo(4f, 4f); horizontalLineTo(10f); verticalLineTo(10f); horizontalLineTo(4f); close()
            // Top-right square
            moveTo(14f, 4f); horizontalLineTo(20f); verticalLineTo(10f); horizontalLineTo(14f); close()
            // Bottom-left square
            moveTo(4f, 14f); horizontalLineTo(10f); verticalLineTo(20f); horizontalLineTo(4f); close()
            // Bottom-right pattern
            moveTo(14f, 14f); horizontalLineTo(16.5f); verticalLineTo(16.5f)
            moveTo(20f, 14f); verticalLineTo(20f); horizontalLineTo(16f)
            moveTo(14f, 20f); horizontalLineTo(14.2f)
        }
    }

    val ChartBars: ImageVector by lazy {
        solar("ChartBars") {
            moveTo(4f, 20f)
            horizontalLineTo(20f)
            moveTo(7f, 16.5f)
            verticalLineTo(12.5f)
            moveTo(12f, 16.5f)
            verticalLineTo(6.5f)
            moveTo(17f, 16.5f)
            verticalLineTo(9.5f)
        }
    }

    val ChartLine: ImageVector by lazy {
        solar("ChartLine") {
            moveTo(3.5f, 17f)
            lineTo(8.5f, 11.5f)
            lineTo(13f, 14.5f)
            lineTo(20.5f, 6.5f)
            moveTo(16f, 6.5f)
            horizontalLineTo(20.5f)
            verticalLineTo(11f)
        }
    }

    val Sun: ImageVector by lazy {
        solar("Sun") {
            moveTo(12f, 7.8f)
            arcTo(4.2f, 4.2f, 0f, true, true, 11.99f, 7.8f)
            moveTo(12f, 2.5f); verticalLineTo(4.5f)
            moveTo(12f, 19.5f); verticalLineTo(21.5f)
            moveTo(2.5f, 12f); horizontalLineTo(4.5f)
            moveTo(19.5f, 12f); horizontalLineTo(21.5f)
            moveTo(5.3f, 5.3f); lineTo(6.8f, 6.8f)
            moveTo(17.2f, 17.2f); lineTo(18.7f, 18.7f)
            moveTo(18.7f, 5.3f); lineTo(17.2f, 6.8f)
            moveTo(6.8f, 17.2f); lineTo(5.3f, 18.7f)
        }
    }

    val Moon: ImageVector by lazy {
        solar("Moon") {
            moveTo(19.2f, 14.6f)
            curveTo(17.9f, 15.2f, 16.4f, 15.4f, 14.8f, 15f)
            curveTo(11.6f, 14.1f, 9.6f, 11.2f, 10f, 8f)
            curveTo(10.2f, 6.5f, 10.9f, 5.2f, 12f, 4.2f)
            curveTo(7.4f, 4.3f, 3.8f, 8f, 3.8f, 12.6f)
            curveTo(3.8f, 17.3f, 7.6f, 21f, 12.2f, 21f)
            curveTo(15.6f, 21f, 18.5f, 19f, 19.8f, 16f)
            curveTo(20f, 15.3f, 19.7f, 14.4f, 19.2f, 14.6f)
            close()
        }
    }

    val Cloud: ImageVector by lazy {
        solar("Cloud") {
            moveTo(7.2f, 18f)
            horizontalLineTo(17.4f)
            curveTo(19.6f, 18f, 21.2f, 16.3f, 21.2f, 14.2f)
            curveTo(21.2f, 12.3f, 19.8f, 10.7f, 17.9f, 10.5f)
            curveTo(17.4f, 7.5f, 14.9f, 5.4f, 11.8f, 5.4f)
            curveTo(8.5f, 5.4f, 5.8f, 8f, 5.7f, 11.2f)
            curveTo(3.9f, 11.6f, 2.8f, 13.1f, 2.8f, 14.8f)
            curveTo(2.8f, 16.6f, 4.8f, 18f, 7.2f, 18f)
            close()
        }
    }

    val Rain: ImageVector by lazy {
        solar("Rain") {
            moveTo(6.8f, 15.2f)
            horizontalLineTo(17.4f)
            curveTo(19.4f, 15.2f, 21f, 13.7f, 21f, 11.8f)
            curveTo(21f, 10f, 19.6f, 8.6f, 17.9f, 8.4f)
            curveTo(17.4f, 5.8f, 15f, 3.8f, 12f, 3.8f)
            curveTo(8.8f, 3.8f, 6.2f, 6.2f, 6f, 9.2f)
            curveTo(4.2f, 9.6f, 3f, 11f, 3f, 12.6f)
            curveTo(3f, 14.1f, 4.7f, 15.2f, 6.8f, 15.2f)
            close()
            moveTo(8.5f, 18.2f); lineTo(7.5f, 20.5f)
            moveTo(12.5f, 18.2f); lineTo(11.5f, 20.5f)
            moveTo(16.5f, 18.2f); lineTo(15.5f, 20.5f)
        }
    }

    val Search: ImageVector by lazy {
        solar("Search") {
            moveTo(11f, 4.5f)
            arcTo(6.5f, 6.5f, 0f, true, true, 10.99f, 4.5f)
            moveTo(16f, 16f)
            lineTo(20.2f, 20.2f)
        }
    }

    val Close: ImageVector by lazy {
        solar("Close") {
            moveTo(6.2f, 6.2f); lineTo(17.8f, 17.8f)
            moveTo(17.8f, 6.2f); lineTo(6.2f, 17.8f)
        }
    }

    val Edit: ImageVector by lazy {
        solar("Edit") {
            moveTo(14.6f, 5.2f)
            lineTo(18.8f, 9.4f)
            moveTo(4.8f, 19.2f)
            lineTo(5.6f, 14.6f)
            lineTo(15.6f, 4.6f)
            curveTo(16.5f, 3.7f, 17.9f, 3.7f, 18.8f, 4.6f)
            lineTo(19.4f, 5.2f)
            curveTo(20.3f, 6.1f, 20.3f, 7.5f, 19.4f, 8.4f)
            lineTo(9.4f, 18.4f)
            close()
        }
    }

    val Trash: ImageVector by lazy {
        solar("Trash") {
            moveTo(4.5f, 6.5f); horizontalLineTo(19.5f)
            moveTo(9.2f, 6.5f); verticalLineTo(4.5f); horizontalLineTo(14.8f); verticalLineTo(6.5f)
            moveTo(6.5f, 6.5f); lineTo(7.4f, 18.8f)
            curveTo(7.5f, 20f, 8.4f, 20.8f, 9.6f, 20.8f)
            horizontalLineTo(14.4f)
            curveTo(15.6f, 20.8f, 16.5f, 20f, 16.6f, 18.8f)
            lineTo(17.5f, 6.5f)
            moveTo(10.2f, 10.5f); verticalLineTo(16.5f)
            moveTo(13.8f, 10.5f); verticalLineTo(16.5f)
        }
    }

    val Pin: ImageVector by lazy {
        solar("Pin") {
            moveTo(15.2f, 4f); lineTo(20f, 8.8f)
            moveTo(9.5f, 9.5f); lineTo(14.5f, 4.5f)
            moveTo(14.5f, 14.5f); lineTo(19.5f, 9.5f)
            moveTo(8f, 8f); lineTo(16f, 16f)
            moveTo(10.5f, 13.5f); lineTo(4.5f, 19.5f)
        }
    }

    val Share: ImageVector by lazy {
        solar("Share") {
            moveTo(18f, 3.5f); arcTo(2.4f, 2.4f, 0f, true, true, 17.99f, 3.5f)
            moveTo(6f, 9.6f); arcTo(2.4f, 2.4f, 0f, true, true, 5.99f, 9.6f)
            moveTo(18f, 15.7f); arcTo(2.4f, 2.4f, 0f, true, true, 17.99f, 15.7f)
            moveTo(8.2f, 10.8f); lineTo(15.8f, 7.1f)
            moveTo(8.2f, 13.2f); lineTo(15.8f, 16.9f)
        }
    }

    val Archive: ImageVector by lazy {
        solar("Archive") {
            moveTo(3.5f, 5f); horizontalLineTo(20.5f); verticalLineTo(9f); horizontalLineTo(3.5f); close()
            moveTo(5.2f, 9f); verticalLineTo(18.2f)
            curveTo(5.2f, 19.6f, 6.4f, 20.6f, 7.8f, 20.6f)
            horizontalLineTo(16.2f)
            curveTo(17.6f, 20.6f, 18.8f, 19.6f, 18.8f, 18.2f)
            verticalLineTo(9f)
            moveTo(10f, 13.5f); horizontalLineTo(14f)
        }
    }

    val Wallet: ImageVector by lazy {
        solar("Wallet") {
            moveTo(3.5f, 7.8f)
            curveTo(3.5f, 6f, 4.9f, 4.6f, 6.7f, 4.6f)
            horizontalLineTo(17.3f)
            curveTo(19.1f, 4.6f, 20.5f, 6f, 20.5f, 7.8f)
            verticalLineTo(16.4f)
            curveTo(20.5f, 18.2f, 19.1f, 19.6f, 17.3f, 19.6f)
            horizontalLineTo(6.7f)
            curveTo(4.9f, 19.6f, 3.5f, 18.2f, 3.5f, 16.4f)
            close()
            moveTo(15.2f, 12.1f); horizontalLineTo(20.5f)
            moveTo(16.2f, 12.1f); horizontalLineTo(16.3f)
        }
    }

    val Card: ImageVector by lazy {
        solar("Card") {
            moveTo(3f, 7.8f)
            curveTo(3f, 6.2f, 4.2f, 5f, 5.8f, 5f)
            horizontalLineTo(18.2f)
            curveTo(19.8f, 5f, 21f, 6.2f, 21f, 7.8f)
            verticalLineTo(16.2f)
            curveTo(21f, 17.8f, 19.8f, 19f, 18.2f, 19f)
            horizontalLineTo(5.8f)
            curveTo(4.2f, 19f, 3f, 17.8f, 3f, 16.2f)
            close()
            moveTo(3f, 9.8f); horizontalLineTo(21f)
            moveTo(6.8f, 14.5f); horizontalLineTo(10.8f)
        }
    }

    val ArrowDownLeft: ImageVector by lazy {
        solar("ArrowDownLeft") {
            moveTo(17.5f, 6.5f); lineTo(6.5f, 17.5f)
            moveTo(14.5f, 17.5f); horizontalLineTo(6.5f); verticalLineTo(9.5f)
        }
    }

    val ArrowUpRight: ImageVector by lazy {
        solar("ArrowUpRight") {
            moveTo(6.5f, 17.5f); lineTo(17.5f, 6.5f)
            moveTo(9.5f, 6.5f); horizontalLineTo(17.5f); verticalLineTo(14.5f)
        }
    }

    val MoreVertical: ImageVector by lazy {
        solarFilled("MoreVertical") {
            moveTo(12f, 4.6f); arcTo(1.6f, 1.6f, 0f, true, true, 11.99f, 4.6f)
            moveTo(12f, 10.4f); arcTo(1.6f, 1.6f, 0f, true, true, 11.99f, 10.4f)
            moveTo(12f, 16.2f); arcTo(1.6f, 1.6f, 0f, true, true, 11.99f, 16.2f)
        }
    }

    val Sort: ImageVector by lazy {
        solar("Sort") {
            moveTo(7.5f, 4.8f); verticalLineTo(19.2f)
            moveTo(4.2f, 8.2f); lineTo(7.5f, 4.8f); lineTo(10.8f, 8.2f)
            moveTo(16.5f, 19.2f); verticalLineTo(4.8f)
            moveTo(13.2f, 15.8f); lineTo(16.5f, 19.2f); lineTo(19.8f, 15.8f)
        }
    }

    val UserPlus: ImageVector by lazy {
        solar("UserPlus") {
            moveTo(9.5f, 6.2f); arcTo(3.3f, 3.3f, 0f, true, true, 9.49f, 6.2f)
            moveTo(3.2f, 19.2f)
            curveTo(3.2f, 15.6f, 6f, 13.8f, 9.5f, 13.8f)
            curveTo(12.3f, 13.8f, 14.7f, 15f, 15.5f, 17.2f)
            moveTo(18.5f, 8.2f); verticalLineTo(14.2f)
            moveTo(15.5f, 11.2f); horizontalLineTo(21.5f)
        }
    }

    val Copy: ImageVector by lazy {
        solar("Copy") {
            moveTo(8.5f, 8.5f)
            horizontalLineTo(18f); curveTo(19.1f, 8.5f, 20f, 9.4f, 20f, 10.5f)
            verticalLineTo(18f); curveTo(20f, 19.1f, 19.1f, 20f, 18f, 20f)
            horizontalLineTo(10.5f); curveTo(9.4f, 20f, 8.5f, 19.1f, 8.5f, 18f); close()
            moveTo(15.5f, 8.5f); verticalLineTo(6f)
            curveTo(15.5f, 4.9f, 14.6f, 4f, 13.5f, 4f)
            horizontalLineTo(6f); curveTo(4.9f, 4f, 4f, 4.9f, 4f, 6f)
            verticalLineTo(13.5f); curveTo(4f, 14.6f, 4.9f, 15.5f, 6f, 15.5f)
            horizontalLineTo(8.5f)
        }
    }

    val Backspace: ImageVector by lazy {
        solar("Backspace") {
            moveTo(9f, 5.5f)
            horizontalLineTo(19.2f)
            curveTo(20.4f, 5.5f, 21.2f, 6.4f, 21.2f, 7.6f)
            verticalLineTo(16.4f)
            curveTo(21.2f, 17.6f, 20.4f, 18.5f, 19.2f, 18.5f)
            horizontalLineTo(9f)
            lineTo(3.2f, 12f)
            close()
            moveTo(12f, 9.6f); lineTo(16.8f, 14.4f)
            moveTo(16.8f, 9.6f); lineTo(12f, 14.4f)
        }
    }

    val Download: ImageVector by lazy {
        solar("Download") {
            moveTo(12f, 4f); verticalLineTo(14.5f)
            moveTo(8f, 10.8f); lineTo(12f, 14.8f); lineTo(16f, 10.8f)
            moveTo(4.5f, 16.5f); verticalLineTo(18f)
            curveTo(4.5f, 19.3f, 5.5f, 20.2f, 6.8f, 20.2f)
            horizontalLineTo(17.2f)
            curveTo(18.5f, 20.2f, 19.5f, 19.3f, 19.5f, 18f)
            verticalLineTo(16.5f)
        }
    }

    val Bank: ImageVector by lazy {
        solar("Bank") {
            moveTo(3.5f, 9f); lineTo(12f, 4f); lineTo(20.5f, 9f); close()
            moveTo(6f, 9f); verticalLineTo(17f)
            moveTo(10f, 9f); verticalLineTo(17f)
            moveTo(14f, 9f); verticalLineTo(17f)
            moveTo(18f, 9f); verticalLineTo(17f)
            moveTo(3.5f, 20f); horizontalLineTo(20.5f)
        }
    }

    val Sms: ImageVector by lazy {
        solar("Sms") {
            moveTo(4f, 7.2f)
            curveTo(4f, 5.4f, 5.4f, 4f, 7.2f, 4f)
            horizontalLineTo(16.8f)
            curveTo(18.6f, 4f, 20f, 5.4f, 20f, 7.2f)
            verticalLineTo(13.8f)
            curveTo(20f, 15.6f, 18.6f, 17f, 16.8f, 17f)
            horizontalLineTo(10f)
            lineTo(5.5f, 20.2f)
            verticalLineTo(17f)
            curveTo(4.6f, 16.6f, 4f, 15.4f, 4f, 13.8f)
            close()
            moveTo(8.5f, 10.5f); horizontalLineTo(15.5f)
        }
    }

    val Location: ImageVector by lazy {
        solar("Location") {
            moveTo(12f, 21f)
            curveTo(12f, 21f, 5f, 15f, 5f, 9.8f)
            curveTo(5f, 5.9f, 8.1f, 3f, 12f, 3f)
            curveTo(15.9f, 3f, 19f, 5.9f, 19f, 9.8f)
            curveTo(19f, 15f, 12f, 21f, 12f, 21f)
            close()
            moveTo(12f, 7.2f); arcTo(2.5f, 2.5f, 0f, true, true, 11.99f, 7.2f)
        }
    }

    val ShieldCheck: ImageVector by lazy {
        solar("ShieldCheck") {
            moveTo(12f, 3f)
            lineTo(19f, 6f)
            verticalLineTo(11.6f)
            curveTo(19f, 16.1f, 16f, 19.6f, 12f, 21f)
            curveTo(8f, 19.6f, 5f, 16.1f, 5f, 11.6f)
            verticalLineTo(6f)
            close()
            moveTo(9f, 12.2f)
            lineTo(11.1f, 14.3f)
            lineTo(15.4f, 9.8f)
        }
    }

    val Volume: ImageVector by lazy {
        solar("Volume") {
            moveTo(4.5f, 9.5f); horizontalLineTo(8.2f); lineTo(13f, 5.5f)
            verticalLineTo(18.5f); lineTo(8.2f, 14.5f); horizontalLineTo(4.5f); close()
            moveTo(16.2f, 8.8f); curveTo(17.8f, 10.4f, 17.8f, 13.6f, 16.2f, 15.2f)
            moveTo(18.8f, 6.2f); curveTo(21.6f, 9f, 21.6f, 15f, 18.8f, 17.8f)
        }
    }

    val Tag: ImageVector by lazy {
        solar("Tag") {
            moveTo(4f, 4.5f)
            horizontalLineTo(11.2f)
            lineTo(20f, 13.3f)
            lineTo(13.3f, 20f)
            lineTo(4.5f, 11.2f)
            verticalLineTo(4.5f)
            close()
            moveTo(8.5f, 8.5f); horizontalLineTo(8.6f)
        }
    }

    val Phone: ImageVector by lazy {
        solar("Phone") {
            moveTo(6.2f, 4f)
            lineTo(9.4f, 4.6f)
            lineTo(10.6f, 8.6f)
            lineTo(8.2f, 10.6f)
            curveTo(9.4f, 13.1f, 10.9f, 14.6f, 13.4f, 15.8f)
            lineTo(15.4f, 13.4f)
            lineTo(19.4f, 14.6f)
            lineTo(20f, 17.8f)
            curveTo(20f, 19.3f, 18.7f, 20.5f, 17.2f, 20.3f)
            curveTo(9.6f, 19.3f, 4.7f, 14.4f, 3.7f, 6.8f)
            curveTo(3.5f, 5.3f, 4.7f, 4f, 6.2f, 4f)
            close()
        }
    }

    val Camera: ImageVector by lazy {
        solar("Camera") {
            moveTo(4f, 8.2f)
            curveTo(4f, 6.9f, 5f, 6f, 6.3f, 6f)
            horizontalLineTo(8.3f)
            lineTo(9.8f, 4.2f)
            horizontalLineTo(14.2f)
            lineTo(15.7f, 6f)
            horizontalLineTo(17.7f)
            curveTo(19f, 6f, 20f, 6.9f, 20f, 8.2f)
            verticalLineTo(17.2f)
            curveTo(20f, 18.5f, 19f, 19.5f, 17.7f, 19.5f)
            horizontalLineTo(6.3f)
            curveTo(5f, 19.5f, 4f, 18.5f, 4f, 17.2f)
            close()
            moveTo(12f, 9.2f)
            arcTo(3.5f, 3.5f, 0f, true, true, 11.99f, 9.2f)
        }
    }

    val Check: ImageVector by lazy {
        solar("Check") {
            moveTo(5.2f, 12.6f)
            lineTo(9.8f, 17.2f)
            lineTo(18.8f, 7.2f)
        }
    }

    val GripVertical: ImageVector by lazy {
        solar("GripVertical") {
            moveTo(9.5f, 6f); lineTo(9.5f, 6.1f)
            moveTo(14.5f, 6f); lineTo(14.5f, 6.1f)
            moveTo(9.5f, 12f); lineTo(9.5f, 12.1f)
            moveTo(14.5f, 12f); lineTo(14.5f, 12.1f)
            moveTo(9.5f, 18f); lineTo(9.5f, 18.1f)
            moveTo(14.5f, 18f); lineTo(14.5f, 18.1f)
        }
    }

    val Calendar: ImageVector by lazy {
        solar("Calendar") {
            moveTo(4f, 7.5f)
            curveTo(4f, 5.8f, 5.3f, 4.5f, 7f, 4.5f)
            horizontalLineTo(17f)
            curveTo(18.7f, 4.5f, 20f, 5.8f, 20f, 7.5f)
            verticalLineTo(17.5f)
            curveTo(20f, 19.2f, 18.7f, 20.5f, 17f, 20.5f)
            horizontalLineTo(7f)
            curveTo(5.3f, 20.5f, 4f, 19.2f, 4f, 17.5f)
            close()
            moveTo(4f, 9.5f); horizontalLineTo(20f)
            moveTo(8.5f, 3f); verticalLineTo(6f)
            moveTo(15.5f, 3f); verticalLineTo(6f)
        }
    }

    val Clock: ImageVector by lazy {
        solar("Clock") {
            moveTo(12f, 3.5f)
            arcTo(8.5f, 8.5f, 0f, true, true, 11.99f, 3.5f)
            moveTo(12f, 7.5f); verticalLineTo(12.2f); lineTo(15.2f, 14f)
        }
    }

    val Lock: ImageVector by lazy {
        solar("Lock") {
            moveTo(6f, 11f)
            curveTo(6f, 10f, 6.9f, 9.2f, 8f, 9.2f)
            horizontalLineTo(16f)
            curveTo(17.1f, 9.2f, 18f, 10f, 18f, 11f)
            verticalLineTo(18.2f)
            curveTo(18f, 19.3f, 17.1f, 20.2f, 16f, 20.2f)
            horizontalLineTo(8f)
            curveTo(6.9f, 20.2f, 6f, 19.3f, 6f, 18.2f)
            close()
            moveTo(8.5f, 9.2f)
            verticalLineTo(7f)
            curveTo(8.5f, 4.9f, 10.1f, 3.5f, 12f, 3.5f)
            curveTo(13.9f, 3.5f, 15.5f, 4.9f, 15.5f, 7f)
            verticalLineTo(9.2f)
            moveTo(12f, 14.2f); verticalLineTo(15.8f)
        }
    }

    val Fingerprint: ImageVector by lazy {
        solar("Fingerprint") {
            moveTo(12f, 10.5f)
            curveTo(12f, 13.8f, 11.1f, 16.9f, 9.6f, 19.5f)
            moveTo(8.8f, 10.6f)
            curveTo(8.8f, 8.7f, 10.2f, 7.2f, 12f, 7.2f)
            curveTo(13.8f, 7.2f, 15.2f, 8.7f, 15.2f, 10.6f)
            curveTo(15.2f, 13.6f, 14.6f, 16.8f, 13f, 19.6f)
            moveTo(5.8f, 10.8f)
            curveTo(5.8f, 7.1f, 8.6f, 4.2f, 12f, 4.2f)
            curveTo(15.4f, 4.2f, 18.2f, 7.1f, 18.2f, 10.8f)
            curveTo(18.2f, 13.1f, 17.8f, 15.8f, 16.8f, 18.4f)
            moveTo(5.8f, 14f)
            curveTo(5.8f, 15.3f, 5.5f, 16.6f, 5f, 17.8f)
            moveTo(9f, 13.4f)
            curveTo(8.8f, 15.2f, 8.2f, 17.1f, 7.2f, 18.9f)
        }
    }

    val LayoutGrid: ImageVector by lazy {
        solar("LayoutGrid") {
            // Top-left card
            moveTo(4f, 6.2f)
            curveTo(4f, 4.9f, 4.9f, 4f, 6.2f, 4f)
            horizontalLineTo(9.2f)
            curveTo(10.4f, 4f, 11.2f, 4.9f, 11.2f, 6.2f)
            verticalLineTo(9.2f)
            curveTo(11.2f, 10.4f, 10.4f, 11.2f, 9.2f, 11.2f)
            horizontalLineTo(6.2f)
            curveTo(4.9f, 11.2f, 4f, 10.4f, 4f, 9.2f)
            close()
            // Top-right wide card
            moveTo(13.8f, 6.2f)
            curveTo(13.8f, 4.9f, 14.6f, 4f, 15.8f, 4f)
            horizontalLineTo(18f)
            curveTo(19.2f, 4f, 20f, 4.9f, 20f, 6.2f)
            verticalLineTo(11.6f)
            curveTo(20f, 12.8f, 19.2f, 13.6f, 18f, 13.6f)
            horizontalLineTo(15.8f)
            curveTo(14.6f, 13.6f, 13.8f, 12.8f, 13.8f, 11.6f)
            close()
            // Bottom-left tall card
            moveTo(4f, 15.8f)
            curveTo(4f, 14.6f, 4.9f, 13.8f, 6.2f, 13.8f)
            horizontalLineTo(9.2f)
            curveTo(10.4f, 13.8f, 11.2f, 14.6f, 11.2f, 15.8f)
            verticalLineTo(18f)
            curveTo(11.2f, 19.2f, 10.4f, 20f, 9.2f, 20f)
            horizontalLineTo(6.2f)
            curveTo(4.9f, 20f, 4f, 19.2f, 4f, 18f)
            close()
            // Bottom-right square
            moveTo(13.8f, 17.6f)
            curveTo(13.8f, 16.6f, 14.6f, 16f, 15.6f, 16f)
            horizontalLineTo(18.2f)
            curveTo(19.2f, 16f, 20f, 16.6f, 20f, 17.6f)
            verticalLineTo(18.4f)
            curveTo(20f, 19.4f, 19.2f, 20f, 18.2f, 20f)
            horizontalLineTo(15.6f)
            curveTo(14.6f, 20f, 13.8f, 19.4f, 13.8f, 18.4f)
            close()
        }
    }

    val Layers: ImageVector by lazy {
        solar("Layers") {
            moveTo(12f, 3.8f)
            lineTo(20.5f, 8.2f)
            lineTo(12f, 12.6f)
            lineTo(3.5f, 8.2f)
            close()
            moveTo(3.5f, 12.3f)
            lineTo(12f, 16.7f)
            lineTo(20.5f, 12.3f)
            moveTo(3.5f, 16.2f)
            lineTo(12f, 20.6f)
            lineTo(20.5f, 16.2f)
        }
    }

    val FileText: ImageVector by lazy {
        solar("FileText") {
            moveTo(6f, 4.5f)
            curveTo(6f, 3.6f, 6.8f, 3f, 7.8f, 3f)
            horizontalLineTo(14f)
            lineTo(18.5f, 7.5f)
            verticalLineTo(19.2f)
            curveTo(18.5f, 20.2f, 17.7f, 21f, 16.7f, 21f)
            horizontalLineTo(7.8f)
            curveTo(6.8f, 21f, 6f, 20.2f, 6f, 19.2f)
            close()
            moveTo(13.8f, 3.2f)
            verticalLineTo(7.8f)
            horizontalLineTo(18.3f)
            moveTo(9f, 12.2f); horizontalLineTo(15.2f)
            moveTo(9f, 15.8f); horizontalLineTo(13.2f)
        }
    }
}


