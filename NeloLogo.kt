package com.nelocut.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Minimalist Material You "N" video-strip cutout emblem rendered dynamically
 * using the user's wallpaper tonal palette.
 */
@Composable
fun NeloLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp
) {
    val containerColor = MaterialTheme.colorScheme.primaryContainer
    val pillarColor = MaterialTheme.colorScheme.primary
    val accentColor = MaterialTheme.colorScheme.tertiary

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        drawRoundRect(
            color = containerColor,
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(w * 0.28f, h * 0.28f)
        )

        val barWidth = w * 0.16f
        val barTop = h * 0.22f
        val barHeight = h * 0.56f
        val leftX = w * 0.22f
        val rightX = w * 0.62f
        val radius = CornerRadius(barWidth * 0.45f, barWidth * 0.45f)

        // Left & right film strip pillars
        drawRoundRect(
            color = pillarColor,
            topLeft = Offset(leftX, barTop),
            size = Size(barWidth, barHeight),
            cornerRadius = radius
        )
        drawRoundRect(
            color = pillarColor,
            topLeft = Offset(rightX, barTop),
            size = Size(barWidth, barHeight),
            cornerRadius = radius
        )

        // Upper diagonal tape segment
        val upperPath = Path().apply {
            moveTo(leftX + barWidth * 0.15f, barTop + barHeight * 0.04f)
            lineTo(leftX + barWidth * 0.95f, barTop + barHeight * 0.04f)
            lineTo(w * 0.525f, h * 0.46f)
            lineTo(w * 0.42f, h * 0.555f)
            close()
        }
        drawPath(path = upperPath, color = pillarColor)

        // Lower diagonal cut segment with subtle splice gap
        val lowerPath = Path().apply {
            moveTo(w * 0.565f, h * 0.465f)
            lineTo(rightX + barWidth * 0.85f, barTop + barHeight * 0.96f)
            lineTo(rightX + barWidth * 0.05f, barTop + barHeight * 0.96f)
            lineTo(w * 0.46f, h * 0.565f)
            close()
        }
        drawPath(path = lowerPath, color = accentColor)

        // Minimal sprocket notches on pillars
        val holeW = barWidth * 0.42f
        val holeH = barHeight * 0.10f
        val holeCorner = CornerRadius(holeW * 0.4f, holeW * 0.4f)
        drawRoundRect(
            color = containerColor,
            topLeft = Offset(leftX + (barWidth - holeW) / 2f, barTop + barHeight * 0.54f),
            size = Size(holeW, holeH),
            cornerRadius = holeCorner
        )
        drawRoundRect(
            color = containerColor,
            topLeft = Offset(leftX + (barWidth - holeW) / 2f, barTop + barHeight * 0.72f),
            size = Size(holeW, holeH),
            cornerRadius = holeCorner
        )
        drawRoundRect(
            color = containerColor,
            topLeft = Offset(rightX + (barWidth - holeW) / 2f, barTop + barHeight * 0.18f),
            size = Size(holeW, holeH),
            cornerRadius = holeCorner
        )
        drawRoundRect(
            color = containerColor,
            topLeft = Offset(rightX + (barWidth - holeW) / 2f, barTop + barHeight * 0.36f),
            size = Size(holeW, holeH),
            cornerRadius = holeCorner
        )
    }
}
