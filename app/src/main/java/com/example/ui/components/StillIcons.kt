package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Ultra-thin line-drawn outline icons (1.25 stroke on a 24x24 viewport, Lucide/Feather style, zero fills).
 */
object StillIcons {
    private const val STROKE = 1.25f

    private fun thinIcon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(block).build()

    private fun ImageVector.Builder.strokePath(d: ImageVector.Builder.() -> Unit) = d()

    private fun linePath(
        builder: ImageVector.Builder,
        block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit,
    ) {
        builder.path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = STROKE,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathFillType = PathFillType.NonZero,
            pathBuilder = block,
        )
    }

    val Menu: ImageVector by lazy {
        thinIcon("StillMenu") {
            linePath(this) {
                moveTo(4f, 7f); lineTo(20f, 7f)
                moveTo(4f, 12f); lineTo(20f, 12f)
                moveTo(4f, 17f); lineTo(14f, 17f)
            }
        }
    }

    val PlusCircle: ImageVector by lazy {
        thinIcon("StillPlusCircle") {
            linePath(this) {
                // Circle center (12, 12) radius 9
                moveTo(21f, 12f)
                arcTo(9f, 9f, 0f, isMoreThanHalf = true, isPositiveArc = false, 3f, 12f)
                arcTo(9f, 9f, 0f, isMoreThanHalf = true, isPositiveArc = false, 21f, 12f)
                moveTo(12f, 8.2f); lineTo(12f, 15.8f)
                moveTo(8.2f, 12f); lineTo(15.8f, 12f)
            }
        }
    }

    val Expand: ImageVector by lazy {
        thinIcon("StillExpand") {
            linePath(this) {
                moveTo(15f, 4f); lineTo(20f, 4f); lineTo(20f, 9f)
                moveTo(9f, 20f); lineTo(4f, 20f); lineTo(4f, 15f)
                moveTo(20f, 4f); lineTo(14f, 10f)
                moveTo(4f, 20f); lineTo(10f, 14f)
            }
        }
    }

    val Shrink: ImageVector by lazy {
        thinIcon("StillShrink") {
            linePath(this) {
                moveTo(4f, 14f); lineTo(10f, 14f); lineTo(10f, 20f)
                moveTo(20f, 10f); lineTo(14f, 10f); lineTo(14f, 4f)
                moveTo(14f, 10f); lineTo(20f, 4f)
                moveTo(10f, 14f); lineTo(4f, 20f)
            }
        }
    }

    val Play: ImageVector by lazy {
        thinIcon("StillPlay") {
            linePath(this) {
                moveTo(7f, 5.2f)
                lineTo(18.5f, 12f)
                lineTo(7f, 18.8f)
                close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        thinIcon("StillPause") {
            linePath(this) {
                moveTo(8.5f, 5.5f); lineTo(8.5f, 18.5f)
                moveTo(15.5f, 5.5f); lineTo(15.5f, 18.5f)
            }
        }
    }

    val Reset: ImageVector by lazy {
        thinIcon("StillReset") {
            linePath(this) {
                moveTo(4.5f, 11.5f)
                arcTo(7.5f, 7.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 6.9f, 17.5f)
                moveTo(4.5f, 6.5f); lineTo(4.5f, 11.5f); lineTo(9.5f, 11.5f)
            }
        }
    }

    val Close: ImageVector by lazy {
        thinIcon("StillClose") {
            linePath(this) {
                moveTo(6f, 6f); lineTo(18f, 18f)
                moveTo(18f, 6f); lineTo(6f, 18f)
            }
        }
    }

    val Sun: ImageVector by lazy {
        thinIcon("StillSun") {
            linePath(this) {
                moveTo(16f, 12f)
                arcTo(4f, 4f, 0f, isMoreThanHalf = true, isPositiveArc = false, 8f, 12f)
                arcTo(4f, 4f, 0f, isMoreThanHalf = true, isPositiveArc = false, 16f, 12f)
                moveTo(12f, 2.5f); lineTo(12f, 4.5f)
                moveTo(12f, 19.5f); lineTo(12f, 21.5f)
                moveTo(4.9f, 4.9f); lineTo(6.3f, 6.3f)
                moveTo(17.7f, 17.7f); lineTo(19.1f, 19.1f)
                moveTo(2.5f, 12f); lineTo(4.5f, 12f)
                moveTo(19.5f, 12f); lineTo(21.5f, 12f)
                moveTo(4.9f, 19.1f); lineTo(6.3f, 17.7f)
                moveTo(17.7f, 6.3f); lineTo(19.1f, 4.9f)
            }
        }
    }

    val Moon: ImageVector by lazy {
        thinIcon("StillMoon") {
            linePath(this) {
                moveTo(20.5f, 14.5f)
                arcTo(8.5f, 8.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 9.5f, 3.5f)
                arcTo(6.8f, 6.8f, 0f, isMoreThanHalf = false, isPositiveArc = false, 20.5f, 14.5f)
                close()
            }
        }
    }

    val Volume: ImageVector by lazy {
        thinIcon("StillVolume") {
            linePath(this) {
                moveTo(11f, 5.5f)
                lineTo(6.5f, 9.2f)
                lineTo(3.5f, 9.2f)
                lineTo(3.5f, 14.8f)
                lineTo(6.5f, 14.8f)
                lineTo(11f, 18.5f)
                close()
                moveTo(15.2f, 8.8f)
                arcTo(4.5f, 4.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 15.2f, 15.2f)
                moveTo(17.8f, 6.2f)
                arcTo(8.2f, 8.2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 17.8f, 17.8f)
            }
        }
    }

    val VolumeOff: ImageVector by lazy {
        thinIcon("StillVolumeOff") {
            linePath(this) {
                moveTo(11f, 5.5f)
                lineTo(6.5f, 9.2f)
                lineTo(3.5f, 9.2f)
                lineTo(3.5f, 14.8f)
                lineTo(6.5f, 14.8f)
                lineTo(11f, 18.5f)
                close()
                moveTo(15.5f, 9.5f); lineTo(20.5f, 14.5f)
                moveTo(20.5f, 9.5f); lineTo(15.5f, 14.5f)
            }
        }
    }

    val Vibrate: ImageVector by lazy {
        thinIcon("StillVibrate") {
            linePath(this) {
                moveTo(9f, 5f); lineTo(15f, 5f); lineTo(15f, 19f); lineTo(9f, 19f); close()
                moveTo(5.5f, 8f); lineTo(4.2f, 10f); lineTo(5.5f, 12f); lineTo(4.2f, 14f); lineTo(5.5f, 16f)
                moveTo(18.5f, 8f); lineTo(19.8f, 10f); lineTo(18.5f, 12f); lineTo(19.8f, 14f); lineTo(18.5f, 16f)
            }
        }
    }

    val BellOff: ImageVector by lazy {
        thinIcon("StillBellOff") {
            linePath(this) {
                moveTo(9f, 17.5f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = false, 15f, 17.5f)
                moveTo(6f, 10f)
                arcTo(6f, 6f, 0f, isMoreThanHalf = false, isPositiveArc = true, 18f, 10f)
                lineTo(18f, 14.5f)
                lineTo(19.5f, 16.5f)
                lineTo(4.5f, 16.5f)
                lineTo(6f, 14.5f)
                close()
                moveTo(4f, 4f); lineTo(20f, 20f)
            }
        }
    }

    val Brightness: ImageVector by lazy {
        thinIcon("StillBrightness") {
            linePath(this) {
                moveTo(15f, 12f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = true, isPositiveArc = false, 9f, 12f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = true, isPositiveArc = false, 15f, 12f)
                moveTo(12f, 4f); lineTo(12f, 5.5f)
                moveTo(12f, 18.5f); lineTo(12f, 20f)
                moveTo(4f, 12f); lineTo(5.5f, 12f)
                moveTo(18.5f, 12f); lineTo(20f, 12f)
            }
        }
    }

    val Repeat: ImageVector by lazy {
        thinIcon("StillRepeat") {
            linePath(this) {
                moveTo(17f, 2.5f); lineTo(20.5f, 6f); lineTo(17f, 9.5f)
                moveTo(3.5f, 11f)
                lineTo(3.5f, 9.5f)
                arcTo(3.5f, 3.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 7f, 6f)
                lineTo(20.5f, 6f)
                moveTo(7f, 21.5f); lineTo(3.5f, 18f); lineTo(7f, 14.5f)
                moveTo(20.5f, 13f)
                lineTo(20.5f, 14.5f)
                arcTo(3.5f, 3.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 17f, 18f)
                lineTo(3.5f, 18f)
            }
        }
    }
}
