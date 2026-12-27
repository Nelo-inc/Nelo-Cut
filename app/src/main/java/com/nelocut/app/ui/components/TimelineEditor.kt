package com.nelocut.app.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Forward5
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Replay5
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.nelocut.app.model.AudioTrackItem
import com.nelocut.app.model.StickerItem
import com.nelocut.app.model.SubtitleCue
import com.nelocut.app.model.TextOverlayItem
import com.nelocut.app.model.TimeRangeMs
import com.nelocut.app.model.TimelineClip
import com.nelocut.app.model.TimelineMarker
import com.nelocut.app.model.TransitionType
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
    modifier: Modifier = Modifier,
    // v2.0 Multi-track & advanced editing props (with safe defaults)
    clips: List<TimelineClip> = emptyList(),
    selectedClipId: String? = null,
    markers: List<TimelineMarker> = emptyList(),
    textOverlays: List<TextOverlayItem> = emptyList(),
    subtitles: List<SubtitleCue> = emptyList(),
    stickers: List<StickerItem> = emptyList(),
    audioTracks: List<AudioTrackItem> = emptyList(),
    canUndo: Boolean = false,
    canRedo: Boolean = false,
    onSelectClip: (String) -> Unit = {},
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    onAddMarker: (Long) -> Unit = {},
    onOpenTransitions: (String) -> Unit = {}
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

    var showMultiTrack by remember { mutableStateOf(false) }
    var snapToGrid by remember { mutableStateOf(true) }
    var timelineZoom by remember { mutableFloatStateOf(1f) }

    val snapMs: (Long) -> Long = { rawMs ->
        if (snapToGrid) ((rawMs / 100L) * 100L).coerceIn(0L, safeDuration) else rawMs.coerceIn(0L, safeDuration)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Timecode, Undo/Redo, Marker, Multi-track toggle & cut summary row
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
                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "/ ${formatPreciseTime(safeDuration)}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onUndo()
                        },
                        enabled = canUndo,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRedo()
                        },
                        enabled = canRedo,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo", modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAddMarker(clampedPos)
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Adaugă marcaj", modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showMultiTrack = !showMultiTrack
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            if (showMultiTrack) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Piste multi-track",
                            modifier = Modifier.size(20.dp)
                        )
                    }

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
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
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
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = "−${String.format("%.1f", removedSilenceMs / 1000f)}s",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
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
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Main interactive filmstrip timeline with trim handles, silence zones, clip cuts, markers & keyframes
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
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
                                val targetMs = snapMs((frac * latestDuration).toLong())
                                    .coerceIn(latestStart, latestEnd)
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSeek(targetMs)
                            }
                        }
                        .pointerInput(safeDuration, usableWidthPx) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                val targetMs = snapMs((frac * latestDuration).toLong())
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
                                    0 -> 0.45f; 1 -> 0.85f; 2 -> 0.62f; 3 -> 0.92f; else -> 0.50f
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(barFraction)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f))
                                )
                            }
                        }
                    }

                    // Silence zones (Clean Cut)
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
                                    if (cleanCutEnabled) MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                                )
                                .border(0.75.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.75f))
                        )
                    }

                    // v2.0 Clip split divider lines + Reverse/Freeze badges
                    if (clips.size > 1) {
                        clips.forEach { clip ->
                            val cStartFrac = (clip.startMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
                            val xPx = cStartFrac * usableWidthPx
                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(xPx.roundToInt(), 0) }
                                    .width(2.dp)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            if (clip.isFreezeFrame || clip.isReversed) {
                                Box(
                                    modifier = Modifier
                                        .offset { IntOffset((xPx + 6f).roundToInt(), 4) }
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.9f))
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = if (clip.isFreezeFrame) Icons.Rounded.AcUnit else Icons.Rounded.FastRewind,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                            }
                        }
                    }

                    // v2.0 Keyframe diamonds
                    clips.forEach { clip ->
                        clip.keyframes.forEach { kf ->
                            val kFrac = (kf.timeMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
                            Box(
                                modifier = Modifier
                                    .offset { IntOffset((kFrac * usableWidthPx).roundToInt() - 6, 4) }
                                    .size(9.dp)
                                    .rotate(45f)
                                    .background(MaterialTheme.colorScheme.tertiary)
                                    .border(1.dp, MaterialTheme.colorScheme.onTertiary)
                            )
                        }
                    }

                    // v2.0 Timeline markers
                    markers.forEach { marker ->
                        val mFrac = (marker.timeMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .offset { IntOffset((mFrac * usableWidthPx).roundToInt() - 2, 0) }
                                .width(3.dp)
                                .height(10.dp)
                                .clip(RoundedCornerShape(bottomStart = 2.dp, bottomEnd = 2.dp))
                                .background(MaterialTheme.colorScheme.secondary)
                        )
                    }

                    // Dimmed untrimmed overlays
                    if (startFraction > 0.001f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(with(density) { (startFraction * usableWidthPx).toDp() })
                                .align(Alignment.CenterStart)
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.68f))
                        )
                    }
                    if (endFraction < 0.999f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(with(density) { ((1f - endFraction) * usableWidthPx).toDp() })
                                .align(Alignment.CenterEnd)
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.68f))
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
                        .border(2.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                )

                // Left trim handle
                Box(
                    modifier = Modifier
                        .offset { IntOffset(startX.roundToInt(), 0) }
                        .width(handleWidthDp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .pointerInput(safeDuration, usableWidthPx) {
                            detectHorizontalDragGestures(onDragStart = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }) { change, dragAmount ->
                                change.consume()
                                val deltaMs = (dragAmount / usableWidthPx * latestDuration).toLong()
                                val newStart = snapMs(latestStart + deltaMs)
                                    .coerceIn(0L, (latestEnd - minTrimWindowMs).coerceAtLeast(0L))
                                onTrimChanged(newStart, latestEnd)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Început decupaj", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                }

                // Right trim handle
                Box(
                    modifier = Modifier
                        .offset { IntOffset(endX.roundToInt(), 0) }
                        .width(handleWidthDp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .pointerInput(safeDuration, usableWidthPx) {
                            detectHorizontalDragGestures(onDragStart = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }) { change, dragAmount ->
                                change.consume()
                                val deltaMs = (dragAmount / usableWidthPx * latestDuration).toLong()
                                val newEnd = snapMs(latestEnd + deltaMs)
                                    .coerceIn(latestStart + minTrimWindowMs, latestDuration)
                                onTrimChanged(latestStart, newEnd)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Sfârșit decupaj", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                }

                // Playhead needle
                Column(
                    modifier = Modifier
                        .offset { IntOffset((playheadX - with(density) { 5.dp.toPx() }).roundToInt(), -4) }
                        .width(10.dp)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface))
                    Box(modifier = Modifier.width(3.dp).weight(1f).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface))
                }
            }

            // Collapsible v2.0 Multi-Track Lanes (Video segments, Overlay/Stickers, Text/Subtitles, Audio)
            AnimatedVisibility(visible = showMultiTrack) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Snap-to-grid + Zoom controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = snapToGrid,
                            onClick = { snapToGrid = !snapToGrid },
                            leadingIcon = { Icon(Icons.Rounded.GridOn, contentDescription = null, modifier = Modifier.size(14.dp)) },
                            label = { Text("Snap", style = MaterialTheme.typography.labelSmall) },
                            shape = CircleShape
                        )
                        Text("Zoom ${String.format("%.1f×", timelineZoom)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Slider(
                            value = timelineZoom,
                            onValueChange = { timelineZoom = it },
                            valueRange = 1f..3f,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Video clips track
                    MultiTrackRow(icon = Icons.Rounded.Videocam, label = "Video") {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            clips.forEachIndexed { idx, clip ->
                                val isSel = clip.id == selectedClipId
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                                    modifier = Modifier.clickable { onSelectClip(clip.id) }
                                ) {
                                    Text(
                                        text = when {
                                            clip.isFreezeFrame -> "❄ ${clip.freezeDurationMs / 1000}s"
                                            clip.isReversed -> "◀ #${idx + 1}"
                                            else -> "#${idx + 1} (${formatPreciseTime(clip.durationMs)})"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                if (idx < clips.lastIndex) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (clip.transitionAfter != TransitionType.CUT) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.clickable { onOpenTransitions(clip.id) }
                                    ) {
                                        Icon(
                                            Icons.Rounded.SwapHoriz,
                                            contentDescription = "Tranziție",
                                            modifier = Modifier.padding(4.dp).size(12.dp),
                                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    }

                    MultiTrackRow(
                        icon = Icons.Rounded.Layers,
                        label = "Overlay",
                        summary = if (stickers.isEmpty()) "0 stickere/logo" else "${stickers.size} active"
                    )
                    MultiTrackRow(
                        icon = Icons.Rounded.TextFields,
                        label = "Text",
                        summary = "${textOverlays.size} texte · ${subtitles.size} subtitrări"
                    )
                    MultiTrackRow(
                        icon = Icons.Rounded.MusicNote,
                        label = "Audio",
                        summary = if (audioTracks.isEmpty()) "Doar sunet original" else "${audioTracks.size} piste extra"
                    )
                }
            }

            // Preserved Transport controls pill bar (Loop, -5s, Play/Pause, +5s, Reset)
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
                        containerColor = if (loopTrim) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (loopTrim) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Icon(Icons.Rounded.Repeat, contentDescription = "Buclă decupaj", modifier = Modifier.size(20.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalIconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSkipBy(-5_000L)
                        },
                        shape = CircleShape,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(Icons.Rounded.Replay5, contentDescription = "Înapoi 5 secunde")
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
                        Icon(Icons.Rounded.Forward5, contentDescription = "Înainte 5 secunde")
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
                    Icon(Icons.Rounded.RestartAlt, contentDescription = "Resetează decupajul", modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun MultiTrackRow(
    icon: ImageVector,
    label: String,
    summary: String? = null,
    content: (@Composable () -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.width(48.dp))
            if (content != null) {
                Box(modifier = Modifier.weight(1f)) { content() }
            } else if (summary != null) {
                Text(summary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
