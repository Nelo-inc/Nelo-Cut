package com.nelocut.app.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Forward5
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Replay5
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.nelocut.app.model.TimeRangeMs
import com.nelocut.app.model.formatPreciseTime
import kotlin.math.roundToInt

@Composable
fun TimelineEditorPanel(
    frames: List<Bitmap>,
    durationMs: Long,
    currentPositionMs: Long,
    trimStartMs: Long,
    trimEndMs: Long,
    silenceSegments: List<TimeRangeMs>,
    cleanCutEnabled: Boolean,
    isPlaying: Boolean,
    loopTrim: Boolean,
    onSeek: (Long) -> Unit,
    onTrimChanged: (startMs: Long, endMs: Long) -> Unit,
    onTogglePlay: () -> Unit,
    onSkipBy: (Long) -> Unit,
    onResetTrim: () -> Unit,
    onToggleLoop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val safeDuration = durationMs.coerceAtLeast(1000L)
    val minTrimWindowMs = (safeDuration * 0.08f).toLong().coerceAtLeast(500L).coerceAtMost(safeDuration)
    val clampedStart = trimStartMs.coerceIn(0L, (safeDuration - minTrimWindowMs).coerceAtLeast(0L))
    val clampedEnd = trimEndMs.coerceIn(clampedStart + minTrimWindowMs, safeDuration)
    val clampedPos = currentPositionMs.coerceIn(0L, safeDuration)
    val removedSilenceMs = silenceSegments.sumOf { it.durationMs }

    val latestStart by rememberUpdatedState(clampedStart)
    val latestEnd by rememberUpdatedState(clampedEnd)
    val latestDuration by rememberUpdatedState(safeDuration)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Timecode & cut summary row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = formatPreciseTime(clampedPos),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "/ ${formatPreciseTime(safeDuration)}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (silenceSegments.isNotEmpty()) {
                        Surface(
                            shape = CircleShape,
                            color = if (cleanCutEnabled) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCut,
                                    contentDescription = null,
                                    tint = if (cleanCutEnabled) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "−${String.format("%.1f", removedSilenceMs / 1000f)}s",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (cleanCutEnabled) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        val effectiveLen = if (cleanCutEnabled && removedSilenceMs > 0L) {
                            (clampedEnd - clampedStart - removedSilenceMs).coerceAtLeast(0L)
                        } else {
                            (clampedEnd - clampedStart).coerceAtLeast(0L)
                        }
                        Text(
                            text = formatPreciseTime(effectiveLen),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Interactive scrubbable timeline strip with trim handles + silence overlays
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
            ) {
                val density = LocalDensity.current
                val handleWidthDp = 18.dp
                val handleWidthPx = with(density) { handleWidthDp.toPx() }
                val totalWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                val usableWidthPx = (totalWidthPx - handleWidthPx * 2f).coerceAtLeast(1f)

                val startFraction = clampedStart.toFloat() / safeDuration.toFloat()
                val endFraction = clampedEnd.toFloat() / safeDuration.toFloat()
                val playFraction = clampedPos.toFloat() / safeDuration.toFloat()

                val startX = startFraction * usableWidthPx
                val endX = handleWidthPx + endFraction * usableWidthPx
                val playheadX = handleWidthPx + playFraction * usableWidthPx

                // Base filmstrip background + tap/drag-to-seek
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = handleWidthDp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        .pointerInput(safeDuration, usableWidthPx) {
                            detectTapGestures { offset ->
                                val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                val targetMs = (frac * latestDuration).toLong()
                                    .coerceIn(latestStart, latestEnd)
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSeek(targetMs)
                            }
                        }
                        .pointerInput(safeDuration, usableWidthPx) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                val targetMs = (frac * latestDuration).toLong()
                                    .coerceIn(latestStart, latestEnd)
                                onSeek(targetMs)
                            }
                        }
                ) {
                    if (frames.isNotEmpty()) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            frames.forEach { bitmap ->
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 6.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(18) { idx ->
                                val barFraction = when (idx % 5) {
                                    0 -> 0.45f
                                    1 -> 0.85f
                                    2 -> 0.62f
                                    3 -> 0.92f
                                    else -> 0.50f
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(barFraction)
                                        .clip(CircleShape)
                                        .background(
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
                                        )
                                )
                            }
                        }
                    }

                    // Visual silence zones detected by Clean Cut (MediaExtractor + MediaCodec)
                    silenceSegments.forEach { silence ->
                        val sFrac = (silence.startMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
                        val eFrac = (silence.endMs.toFloat() / safeDuration.toFloat()).coerceIn(sFrac, 1f)
                        val segOffsetPx = sFrac * usableWidthPx
                        val segWidthPx = ((eFrac - sFrac) * usableWidthPx).coerceAtLeast(with(density) { 3.dp.toPx() })

                        Box(
                            modifier = Modifier
                                .offset { IntOffset(segOffsetPx.roundToInt(), 0) }
                                .width(with(density) { segWidthPx.toDp() })
                                .fillMaxHeight()
                                .background(
                                    if (cleanCutEnabled) {
                                        MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                                    }
                                )
                                .border(
                                    width = 0.75.dp,
                                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.75f)
                                )
                        )
                    }

                    // Dimmed untrimmed left overlay
                    if (startFraction > 0.001f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(with(density) { (startFraction * usableWidthPx).toDp() })
                                .align(Alignment.CenterStart)
                                .background(
                                    MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.68f)
                                )
                        )
                    }

                    // Dimmed untrimmed right overlay
                    if (endFraction < 0.999f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(with(density) { ((1f - endFraction) * usableWidthPx).toDp() })
                                .align(Alignment.CenterEnd)
                                .background(
                                    MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.68f)
                                )
                        )
                    }
                }

                // Active trim outline frame
                val activeWidthDp = with(density) {
                    ((endFraction - startFraction) * usableWidthPx + handleWidthPx * 2f).toDp()
                }
                Box(
                    modifier = Modifier
                        .offset { IntOffset(startX.roundToInt(), 0) }
                        .width(activeWidthDp)
                        .fillMaxHeight()
                        .border(
                            width = 2.5.dp,
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(16.dp)
                        )
                )

                // Left draggable trim pill handle
                Box(
                    modifier = Modifier
                        .offset { IntOffset(startX.roundToInt(), 0) }
                        .width(handleWidthDp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .pointerInput(safeDuration, usableWidthPx) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            ) { change, dragAmount ->
                                change.consume()
                                val deltaMs = (dragAmount / usableWidthPx * latestDuration).toLong()
                                val newStart = (latestStart + deltaMs)
                                    .coerceIn(0L, (latestEnd - minTrimWindowMs).coerceAtLeast(0L))
                                onTrimChanged(newStart, latestEnd)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = "Început decupaj",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                // Right draggable trim pill handle
                Box(
                    modifier = Modifier
                        .offset { IntOffset(endX.roundToInt(), 0) }
                        .width(handleWidthDp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .pointerInput(safeDuration, usableWidthPx) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            ) { change, dragAmount ->
                                change.consume()
                                val deltaMs = (dragAmount / usableWidthPx * latestDuration).toLong()
                                val newEnd = (latestEnd + deltaMs)
                                    .coerceIn(latestStart + minTrimWindowMs, latestDuration)
                                onTrimChanged(latestStart, newEnd)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Sfârșit decupaj",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                // Playhead needle with pill cap
                Column(
                    modifier = Modifier
                        .offset {
                            IntOffset((playheadX - with(density) { 5.dp.toPx() }).roundToInt(), -4)
                        }
                        .width(10.dp)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurface)
                    )
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .weight(1f)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurface)
                    )
                }
            }

            // Transport controls pill bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleLoop()
                    },
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = if (loopTrim) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        contentColor = if (loopTrim) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Repeat,
                        contentDescription = "Buclă decupaj",
                        modifier = Modifier.size(20.dp)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSkipBy(-5_000L)
                        },
                        shape = CircleShape,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay5,
                            contentDescription = "Înapoi 5 secunde"
                        )
                    }

                    FilledIconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTogglePlay()
                        },
                        shape = CircleShape,
                        modifier = Modifier.size(56.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pauză" else "Redare",
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    FilledTonalIconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSkipBy(5_000L)
                        },
                        shape = CircleShape,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Forward5,
                            contentDescription = "Înainte 5 secunde"
                        )
                    }
                }

                FilledTonalIconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onResetTrim()
                    },
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = "Resetează decupajul",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
