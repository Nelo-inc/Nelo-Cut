package com.nelocut.app.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Forward5
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Replay5
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nelocut.app.model.AudioTrackItem
import com.nelocut.app.model.OverlayItem
import com.nelocut.app.model.OverlayMediaType
import com.nelocut.app.model.StickerItem
import com.nelocut.app.model.SubtitleCue
import com.nelocut.app.model.TextOverlayItem
import com.nelocut.app.model.TimeRangeMs
import com.nelocut.app.model.TimelineClip
import com.nelocut.app.model.TimelineMarker
import com.nelocut.app.model.TimelineSelection
import com.nelocut.app.model.TransitionType
import com.nelocut.app.model.formatPreciseTime
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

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
    // v3.0 Multi-track props
    clips: List<TimelineClip> = emptyList(),
    selectedClipId: String? = null,
    markers: List<TimelineMarker> = emptyList(),
    overlays: List<OverlayItem> = emptyList(),
    textOverlays: List<TextOverlayItem> = emptyList(),
    subtitles: List<SubtitleCue> = emptyList(),
    stickers: List<StickerItem> = emptyList(),
    audioTracks: List<AudioTrackItem> = emptyList(),
    selection: TimelineSelection? = null,
    canUndo: Boolean = false,
    canRedo: Boolean = false,
    onSelectItem: (TimelineSelection?) -> Unit = {},
    onSelectClip: (String) -> Unit = {},
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    onAddMarker: (Long) -> Unit = {},
    onSplitAtPlayhead: () -> Unit = {},
    onDeleteSelected: () -> Unit = {},
    onAppendClipClick: () -> Unit = {},
    onOpenTransitions: (String) -> Unit = {},
    onTrimClip: (clipId: String, startDeltaMs: Long, endDeltaMs: Long) -> Unit = { _, _, _ -> },
    onTrimOverlay: (overlayId: String, newStartMs: Long, newEndMs: Long) -> Unit = { _, _, _ -> },
    onTrimAudio: (audioId: String, newStartMs: Long, newEndMs: Long) -> Unit = { _, _, _ -> },
    onTrimText: (textId: String, newStartMs: Long, newEndMs: Long) -> Unit = { _, _, _ -> },
    onTrimSticker: (stickerId: String, newStartMs: Long, newEndMs: Long) -> Unit = { _, _, _ -> }
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val safeDuration = durationMs.coerceAtLeast(1000L)
    val clampedPos = currentPositionMs.coerceIn(0L, safeDuration)
    val removedSilenceMs = silenceSegments.sumOf { it.durationMs }

    var timelineZoom by remember { mutableFloatStateOf(1f) }
    val scrollState = rememberScrollState()
    var isUserScrubbing by remember { mutableStateOf(false) }

    val latestDuration by rememberUpdatedState(safeDuration)
    val latestOnSeek by rememberUpdatedState(onSeek)
    val latestOnTrimClip by rememberUpdatedState(onTrimClip)
    val latestOnTrimOverlay by rememberUpdatedState(onTrimOverlay)
    val latestOnTrimAudio by rememberUpdatedState(onTrimAudio)
    val latestOnTrimText by rememberUpdatedState(onTrimText)
    val latestOnTrimSticker by rememberUpdatedState(onTrimSticker)

    // Keep pixel-per-second proportional to zoom (0.3x overview to 5.0x frame precision)
    val baseTrackWidthDp = remember(safeDuration, timelineZoom) {
        val sec = (safeDuration / 1000f).coerceAtLeast(4f)
        (sec * 36f * timelineZoom).coerceIn(180f, 9600f).dp
    }
    val trackWidthPx = with(density) { baseTrackWidthDp.toPx() }.coerceAtLeast(1f)
    val msPerPx = safeDuration.toFloat() / trackWidthPx
    val latestPositionMs by rememberUpdatedState(clampedPos)

    // Keep centered playhead anchored to the same timestamp when zoom changes
    LaunchedEffect(timelineZoom, trackWidthPx) {
        if (scrollState.maxValue > 0 && !scrollState.isScrollInProgress) {
            val fraction = (latestPositionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
            val targetScroll = (fraction * scrollState.maxValue).roundToInt()
            scrollState.scrollTo(targetScroll)
        }
    }

    // Sync scroll offset to playhead during playback
    LaunchedEffect(clampedPos, isPlaying, trackWidthPx) {
        if (isPlaying && !isUserScrubbing && scrollState.maxValue > 0) {
            val fraction = (clampedPos.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
            val targetScroll = (fraction * scrollState.maxValue).roundToInt()
            scrollState.scrollTo(targetScroll)
        }
    }

    // Update seek position when user drags the scrollable ruler/tracks area
    LaunchedEffect(scrollState.value, scrollState.isScrollInProgress) {
        if (scrollState.isScrollInProgress && scrollState.maxValue > 0) {
            isUserScrubbing = true
            val fraction = (scrollState.value.toFloat() / scrollState.maxValue.toFloat()).coerceIn(0f, 1f)
            latestOnSeek((fraction * latestDuration).toLong())
        } else if (!scrollState.isScrollInProgress && isUserScrubbing) {
            isUserScrubbing = false
        }
    }

    val activeSelection = selection ?: selectedClipId?.let { TimelineSelection.MainClip(it) }
    val canDeleteCurrent = when (activeSelection) {
        is TimelineSelection.MainClip -> clips.size > 1
        is TimelineSelection.Overlay,
        is TimelineSelection.Audio,
        is TimelineSelection.Text,
        is TimelineSelection.Sticker -> true
        null -> false
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // ---- Top Control Row: Timecode + Undo/Redo/Marker/Zoom + CleanCut Badge ----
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
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRedo()
                        },
                        enabled = canRedo,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo", modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            timelineZoom = (timelineZoom - 0.35f).coerceAtLeast(0.3f)
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out", modifier = Modifier.size(18.dp))
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            timelineZoom = 1f
                        }
                    ) {
                        Text(
                            text = "${String.format("%.1f", timelineZoom)}×",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            timelineZoom = (timelineZoom + 0.35f).coerceAtMost(5.0f)
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in", modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAddMarker(clampedPos)
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Add marker", modifier = Modifier.size(18.dp))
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
                                    modifier = Modifier.size(11.dp)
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
                }
            }

            // ---- CapCut-style Multi-Track Area with Fixed Centered Playhead ----
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(vertical = 6.dp)
            ) {
                val halfViewportDp = (maxWidth - 44.dp) / 2
                val safeHalfViewport = if (halfViewportDp > 0.dp) halfViewportDp else 120.dp
                val verticalScrollState = rememberScrollState()

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                do {
                                    val event = awaitPointerEvent()
                                    if (event.changes.count { it.pressed } >= 2) {
                                        val zoomChange = event.calculateZoom()
                                        if (zoomChange != 1f && !zoomChange.isNaN()) {
                                            timelineZoom = (timelineZoom * zoomChange).coerceIn(0.3f, 5.0f)
                                            event.changes.forEach { it.consume() }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(verticalScrollState)
                    ) {
                        // Left pinned track labels column
                        Column(
                            modifier = Modifier
                                .width(44.dp)
                                .padding(start = 6.dp, top = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                        TrackBadgeIcon(Icons.Rounded.Videocam, "Video", height = 46.dp, active = true)
                        TrackBadgeIcon(Icons.Rounded.PictureInPictureAlt, "PiP", height = 28.dp, active = overlays.isNotEmpty())
                        TrackBadgeIcon(Icons.Rounded.MusicNote, "Audio", height = 30.dp, active = audioTracks.isNotEmpty())
                        TrackBadgeIcon(Icons.Rounded.TextFields, "Text", height = 26.dp, active = textOverlays.isNotEmpty() || stickers.isNotEmpty())
                    }

                    // Scrollable multi-track lanes synchronized together
                    Box(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(scrollState)
                        ) {
                            Spacer(modifier = Modifier.width(safeHalfViewport))

                            Column(
                                modifier = Modifier.width(baseTrackWidthDp + 52.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // Time Ruler + Markers (seconds + frames when zoomed in)
                                TimeRulerRow(
                                    durationMs = safeDuration,
                                    widthDp = baseTrackWidthDp,
                                    zoom = timelineZoom,
                                    markers = markers,
                                    onTapTime = { ms -> onSeek(ms) }
                                )

                                // 1. MAIN VIDEO TRACK (with thumbnails, trim handles & + append button)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(baseTrackWidthDp)
                                            .height(46.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                            .pointerInput(safeDuration, trackWidthPx) {
                                                detectTapGestures { offset ->
                                                    val frac = (offset.x / trackWidthPx).coerceIn(0f, 1f)
                                                    onSeek((frac * latestDuration).toLong())
                                                }
                                            }
                                    ) {
                                        // Background filmstrip thumbnails
                                        if (frames.isNotEmpty()) {
                                            Row(modifier = Modifier.fillMaxSize()) {
                                                frames.forEach { bmp ->
                                                    Image(
                                                        bitmap = bmp.asImageBitmap(),
                                                        contentDescription = null,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .fillMaxHeight()
                                                    )
                                                }
                                            }
                                        }

                                        // Silence segments overlay (Clean Cut)
                                        if (silenceSegments.isNotEmpty()) {
                                            silenceSegments.forEach { seg ->
                                                val startFrac = (seg.startMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
                                                val widthFrac = (seg.durationMs.toFloat() / safeDuration.toFloat()).coerceIn(0.005f, 1f - startFrac)
                                                Box(
                                                    modifier = Modifier
                                                        .offset { IntOffset((startFrac * trackWidthPx).roundToInt(), 0) }
                                                        .width(with(density) { (widthFrac * trackWidthPx).toDp() })
                                                        .fillMaxHeight()
                                                        .background(
                                                            if (cleanCutEnabled) MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                                                            else MaterialTheme.colorScheme.tertiary.copy(alpha = 0.32f)
                                                        )
                                                )
                                            }
                                        }

                                        // Real Split clip segments overlay
                                        clips.forEach { clip ->
                                            val startFrac = (clip.startMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
                                            val durFrac = (clip.durationMs.toFloat() / safeDuration.toFloat()).coerceIn(0.02f, 1f - startFrac)
                                            val isSelected = activeSelection is TimelineSelection.MainClip && activeSelection.id == clip.id
                                            val segWidthDp = with(density) { (durFrac * trackWidthPx).toDp() }.coerceAtLeast(24.dp)

                                            Box(
                                                modifier = Modifier
                                                    .offset { IntOffset((startFrac * trackWidthPx).roundToInt(), 0) }
                                                    .width(segWidthDp)
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(
                                                        when {
                                                            clip.isFreezeFrame -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
                                                            isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                                            else -> Color.Transparent
                                                        }
                                                    )
                                                    .border(
                                                        width = if (isSelected) 2.5.dp else 1.dp,
                                                        color = if (isSelected) MaterialTheme.colorScheme.primary
                                                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f),
                                                        shape = RoundedCornerShape(8.dp)
                                                    )
                                                    .clickable {
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onSelectClip(clip.id)
                                                        onSelectItem(TimelineSelection.MainClip(clip.id))
                                                    }
                                            ) {
                                                // Clip badges (Freeze / Reverse / Speed / Transition)
                                                Row(
                                                    modifier = Modifier
                                                        .align(Alignment.TopStart)
                                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    if (clip.isFreezeFrame) {
                                                        Icon(Icons.Rounded.AcUnit, contentDescription = "Freeze", tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(11.dp))
                                                    }
                                                    if (clip.isReversed) {
                                                        Icon(Icons.Rounded.FastRewind, contentDescription = "Reverse", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(11.dp))
                                                    }
                                                    if (abs(clip.speed - 1f) > 0.05f) {
                                                        Text(
                                                            text = "${String.format("%.1f", clip.speed)}×",
                                                            fontSize = 9.sp,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier
                                                                .clip(CircleShape)
                                                                .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.82f))
                                                                .padding(horizontal = 4.dp)
                                                        )
                                                    }
                                                }

                                                // Transition icon at end of clip
                                                if (clips.size > 1 && clip.id != clips.lastOrNull()?.id) {
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.CenterEnd)
                                                            .padding(end = if (isSelected) 16.dp else 2.dp)
                                                            .size(18.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (clip.transitionAfter != TransitionType.CUT) MaterialTheme.colorScheme.primary
                                                                else MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.9f)
                                                            )
                                                            .clickable { onOpenTransitions(clip.id) },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.SwapHoriz,
                                                            contentDescription = "Transitions",
                                                            tint = if (clip.transitionAfter != TransitionType.CUT) MaterialTheme.colorScheme.onPrimary
                                                            else MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                    }
                                                }

                                                // Trim handles when selected
                                                if (isSelected && !clip.isFreezeFrame) {
                                                    TrackTrimHandle(
                                                        isLeft = true,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        iconColor = MaterialTheme.colorScheme.onPrimary,
                                                        modifier = Modifier.align(Alignment.CenterStart),
                                                        onDragPx = { dx ->
                                                            val deltaMs = (dx * msPerPx).toLong()
                                                            if (abs(deltaMs) >= 10L) {
                                                                latestOnTrimClip(clip.id, deltaMs, 0L)
                                                            }
                                                        }
                                                    )
                                                    TrackTrimHandle(
                                                        isLeft = false,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        iconColor = MaterialTheme.colorScheme.onPrimary,
                                                        modifier = Modifier.align(Alignment.CenterEnd),
                                                        onDragPx = { dx ->
                                                            val deltaMs = (dx * msPerPx).toLong()
                                                            if (abs(deltaMs) >= 10L) {
                                                                latestOnTrimClip(clip.id, 0L, deltaMs)
                                                            }
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // + Button at end of Main Video Track to append extra video clips
                                    FilledTonalIconButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onAppendClipClick()
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        modifier = Modifier.size(width = 38.dp, height = 46.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Add clip", modifier = Modifier.size(20.dp))
                                    }
                                }

                                // 2. OVERLAY / PiP TRACK
                                Box(
                                    modifier = Modifier
                                        .width(baseTrackWidthDp)
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainer)
                                ) {
                                    if (overlays.isEmpty()) {
                                        Text(
                                            text = "Overlay / PiP",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                            modifier = Modifier
                                                .align(Alignment.CenterStart)
                                                .padding(start = 8.dp)
                                        )
                                    }
                                    overlays.forEach { ov ->
                                        val isSelected = activeSelection is TimelineSelection.Overlay && activeSelection.id == ov.id
                                        DraggableTimelineItemBar(
                                            startMs = ov.startMs,
                                            endMs = ov.endMs,
                                            safeDuration = safeDuration,
                                            trackWidthPx = trackWidthPx,
                                            msPerPx = msPerPx,
                                            height = 28.dp,
                                            label = ov.title,
                                            icon = if (ov.type == OverlayMediaType.VIDEO) Icons.Rounded.Videocam else Icons.Rounded.Image,
                                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                            isSelected = isSelected,
                                            onSelect = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSelectItem(TimelineSelection.Overlay(ov.id))
                                            },
                                            onTrim = { newStart, newEnd ->
                                                latestOnTrimOverlay(ov.id, newStart, newEnd)
                                            }
                                        )
                                    }
                                }

                                // 3. AUDIO TRACK (with visual waveform)
                                Box(
                                    modifier = Modifier
                                        .width(baseTrackWidthDp)
                                        .height(30.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainer)
                                ) {
                                    if (audioTracks.isEmpty()) {
                                        Text(
                                            text = "Audio & Voiceover",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                            modifier = Modifier
                                                .align(Alignment.CenterStart)
                                                .padding(start = 8.dp)
                                        )
                                    }
                                    audioTracks.forEach { track ->
                                        val isSelected = activeSelection is TimelineSelection.Audio && activeSelection.id == track.id
                                        DraggableAudioWaveformBar(
                                            track = track,
                                            safeDuration = safeDuration,
                                            trackWidthPx = trackWidthPx,
                                            msPerPx = msPerPx,
                                            isSelected = isSelected,
                                            onSelect = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSelectItem(TimelineSelection.Audio(track.id))
                                            },
                                            onTrim = { newStart, newEnd ->
                                                latestOnTrimAudio(track.id, newStart, newEnd)
                                            }
                                        )
                                    }
                                }

                                // 4. TEXT & STICKERS TRACK
                                Box(
                                    modifier = Modifier
                                        .width(baseTrackWidthDp)
                                        .height(26.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainer)
                                ) {
                                    if (textOverlays.isEmpty() && stickers.isEmpty()) {
                                        Text(
                                            text = "Text & Stickers",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                            modifier = Modifier
                                                .align(Alignment.CenterStart)
                                                .padding(start = 8.dp)
                                        )
                                    }
                                    textOverlays.forEach { txt ->
                                        val isSelected = activeSelection is TimelineSelection.Text && activeSelection.id == txt.id
                                        DraggableTimelineItemBar(
                                            startMs = txt.startMs,
                                            endMs = txt.endMs,
                                            safeDuration = safeDuration,
                                            trackWidthPx = trackWidthPx,
                                            msPerPx = msPerPx,
                                            height = 26.dp,
                                            label = txt.text.ifBlank { "Text" },
                                            icon = Icons.Rounded.TextFields,
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                            isSelected = isSelected,
                                            onSelect = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSelectItem(TimelineSelection.Text(txt.id))
                                            },
                                            onTrim = { newStart, newEnd ->
                                                latestOnTrimText(txt.id, newStart, newEnd)
                                            }
                                        )
                                    }
                                    stickers.forEach { st ->
                                        val isSelected = activeSelection is TimelineSelection.Sticker && activeSelection.id == st.id
                                        DraggableTimelineItemBar(
                                            startMs = st.startMs,
                                            endMs = st.endMs,
                                            safeDuration = safeDuration,
                                            trackWidthPx = trackWidthPx,
                                            msPerPx = msPerPx,
                                            height = 26.dp,
                                            label = if (st.isWatermark) "Logo" else st.symbol,
                                            icon = Icons.Rounded.EmojiEmotions,
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            isSelected = isSelected,
                                            onSelect = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSelectItem(TimelineSelection.Sticker(st.id))
                                            },
                                            onTrim = { newStart, newEnd ->
                                                latestOnTrimSticker(st.id, newStart, newEnd)
                                            }
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(safeHalfViewport))
                        }
                    }
                    }

                    // Fixed Centered Playhead Line (pinned over visible track viewport)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 44.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxHeight()
                                .width(2.5.dp)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .offset(y = (-2).dp)
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }

            // ---- Bottom Transport + Quick Split/Delete Action Bar ----
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleLoop()
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Repeat,
                            contentDescription = "Loop",
                            tint = if (loopTrim) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSplitAtPlayhead()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.CallSplit, contentDescription = "Split", modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurface)
                            Text("Split", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }

                // Play/Pause cluster
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSkipBy(-5000L)
                        },
                        shape = CircleShape,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Rounded.Replay5, contentDescription = "Back 5s", modifier = Modifier.size(18.dp))
                    }

                    FilledIconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onTogglePlay()
                        },
                        shape = CircleShape,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    FilledTonalIconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSkipBy(5000L)
                        },
                        shape = CircleShape,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Rounded.Forward5, contentDescription = "Forward 5s", modifier = Modifier.size(18.dp))
                    }
                }

                // Delete selected item
                Surface(
                    shape = CircleShape,
                    color = if (canDeleteCurrent) MaterialTheme.colorScheme.errorContainer
                    else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(enabled = canDeleteCurrent) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDeleteSelected()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "Delete",
                            modifier = Modifier.size(15.dp),
                            tint = if (canDeleteCurrent) MaterialTheme.colorScheme.onErrorContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                        Text(
                            "Delete",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (canDeleteCurrent) MaterialTheme.colorScheme.onErrorContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackBadgeIcon(
    icon: ImageVector,
    label: String,
    height: Dp,
    active: Boolean
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (active) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
        else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f),
        modifier = Modifier
            .width(34.dp)
            .height(height)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) MaterialTheme.colorScheme.onSecondaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun TimeRulerRow(
    durationMs: Long,
    widthDp: Dp,
    zoom: Float,
    markers: List<TimelineMarker>,
    onTapTime: (Long) -> Unit
) {
    val density = LocalDensity.current
    val widthPx = with(density) { widthDp.toPx() }.coerceAtLeast(1f)
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(1L)
    val pxPerSec = widthPx / (durationMs / 1000f).coerceAtLeast(1f)
    val stepSec = when {
        pxPerSec >= 55f -> 1L
        pxPerSec >= 24f -> 2L
        totalSeconds <= 45 -> 5L
        else -> 10L
    }
    val showFrames = zoom >= 1.8f && pxPerSec >= 90f
    val tickColor = MaterialTheme.colorScheme.outlineVariant

    Box(
        modifier = Modifier
            .width(widthDp)
            .height(16.dp)
            .pointerInput(durationMs, widthPx) {
                detectTapGestures { offset ->
                    val frac = (offset.x / widthPx).coerceIn(0f, 1f)
                    onTapTime((frac * durationMs).toLong())
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            var s = 0L
            while (s <= totalSeconds) {
                val x = ((s * 1000f / durationMs.toFloat()).coerceIn(0f, 1f)) * size.width
                drawLine(
                    color = tickColor,
                    start = Offset(x, size.height - 5.dp.toPx()),
                    end = Offset(x, size.height),
                    strokeWidth = 1.dp.toPx()
                )
                if (showFrames) {
                    val subSteps = if (pxPerSec >= 180f) listOf(10, 20) else listOf(15)
                    subSteps.forEach { frame ->
                        val ms = s * 1000L + (frame * 1000L / 30L)
                        if (ms <= durationMs) {
                            val fx = (ms.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) * size.width
                            drawLine(
                                color = tickColor.copy(alpha = 0.65f),
                                start = Offset(fx, size.height - 3.dp.toPx()),
                                end = Offset(fx, size.height),
                                strokeWidth = 0.8.dp.toPx()
                            )
                        }
                    }
                }
                s += stepSec
            }
        }

        var s = 0L
        while (s <= totalSeconds) {
            val frac = (s * 1000f / durationMs.toFloat()).coerceIn(0f, 1f)
            Text(
                text = "${s}s",
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.offset { IntOffset((frac * widthPx).roundToInt() + 2, 0) }
            )
            if (showFrames && pxPerSec >= 140f && s < totalSeconds) {
                val frameMs = s * 1000L + 500L
                val fFrac = (frameMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                Text(
                    text = "15f",
                    fontSize = 7.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.offset { IntOffset((fFrac * widthPx).roundToInt() + 1, 1) }
                )
            }
            s += stepSec
        }

        // Markers diamond indicators
        markers.forEach { m ->
            val frac = (m.timeMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .offset { IntOffset((frac * widthPx).roundToInt() - 3, 10) }
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiary)
            )
        }
    }
}

@Composable
private fun DraggableTimelineItemBar(
    startMs: Long,
    endMs: Long,
    safeDuration: Long,
    trackWidthPx: Float,
    msPerPx: Float,
    height: Dp,
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onTrim: (newStartMs: Long, newEndMs: Long) -> Unit
) {
    val density = LocalDensity.current
    val clampedStart = startMs.coerceIn(0L, safeDuration)
    val clampedEnd = endMs.coerceIn(clampedStart + 300L, safeDuration)
    val startFrac = clampedStart.toFloat() / safeDuration.toFloat()
    val durFrac = ((clampedEnd - clampedStart).toFloat() / safeDuration.toFloat()).coerceIn(0.03f, 1f - startFrac)
    val barWidthDp = with(density) { (durFrac * trackWidthPx).toDp() }.coerceAtLeast(36.dp)

    val latestStart by rememberUpdatedState(clampedStart)
    val latestEnd by rememberUpdatedState(clampedEnd)

    Box(
        modifier = Modifier
            .offset { IntOffset((startFrac * trackWidthPx).roundToInt(), 0) }
            .width(barWidthDp)
            .height(height)
            .clip(RoundedCornerShape(8.dp))
            .background(containerColor)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable { onSelect() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isSelected) 16.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (isSelected) {
            TrackTrimHandle(
                isLeft = true,
                color = MaterialTheme.colorScheme.primary,
                iconColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.align(Alignment.CenterStart),
                onDragPx = { dx ->
                    val deltaMs = (dx * msPerPx).toLong()
                    val nextStart = (latestStart + deltaMs).coerceIn(0L, (latestEnd - 400L).coerceAtLeast(0L))
                    if (nextStart != latestStart) onTrim(nextStart, latestEnd)
                }
            )
            TrackTrimHandle(
                isLeft = false,
                color = MaterialTheme.colorScheme.primary,
                iconColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.align(Alignment.CenterEnd),
                onDragPx = { dx ->
                    val deltaMs = (dx * msPerPx).toLong()
                    val nextEnd = (latestEnd + deltaMs).coerceIn((latestStart + 400L).coerceAtMost(safeDuration), safeDuration)
                    if (nextEnd != latestEnd) onTrim(latestStart, nextEnd)
                }
            )
        }
    }
}

@Composable
private fun DraggableAudioWaveformBar(
    track: AudioTrackItem,
    safeDuration: Long,
    trackWidthPx: Float,
    msPerPx: Float,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onTrim: (newStartMs: Long, newEndMs: Long) -> Unit
) {
    val density = LocalDensity.current
    val clampedStart = track.startMs.coerceIn(0L, safeDuration)
    val clampedEnd = track.endMs.coerceIn(clampedStart + 300L, safeDuration)
    val startFrac = clampedStart.toFloat() / safeDuration.toFloat()
    val durFrac = ((clampedEnd - clampedStart).toFloat() / safeDuration.toFloat()).coerceIn(0.03f, 1f - startFrac)
    val barWidthDp = with(density) { (durFrac * trackWidthPx).toDp() }.coerceAtLeast(40.dp)

    val latestStart by rememberUpdatedState(clampedStart)
    val latestEnd by rememberUpdatedState(clampedEnd)
    val waveColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = if (track.isMuted) 0.3f else 0.78f)
    val seed = remember(track.id) { track.id.hashCode() }

    Box(
        modifier = Modifier
            .offset { IntOffset((startFrac * trackWidthPx).roundToInt(), 0) }
            .width(barWidthDp)
            .height(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (track.isMuted) 0.45f else 0.85f))
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable { onSelect() }
    ) {
        // Visual Waveform Canvas
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isSelected) 16.dp else 6.dp, vertical = 4.dp)
        ) {
            val step = 5.dp.toPx()
            val count = (size.width / step).toInt().coerceAtLeast(1)
            val midY = size.height / 2f
            for (i in 0 until count) {
                val x = i * step + step * 0.5f
                val amp = (0.25f + 0.7f * abs(sin((i + seed) * 0.65f))).coerceIn(0.18f, 0.95f)
                val halfH = midY * amp * track.volume.coerceIn(0.2f, 1f)
                drawLine(
                    color = waveColor,
                    start = Offset(x, midY - halfH),
                    end = Offset(x, midY + halfH),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // Track title pill overlay
        Text(
            text = track.title,
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = if (isSelected) 18.dp else 6.dp, top = 1.dp)
        )

        if (isSelected) {
            TrackTrimHandle(
                isLeft = true,
                color = MaterialTheme.colorScheme.primary,
                iconColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.align(Alignment.CenterStart),
                onDragPx = { dx ->
                    val deltaMs = (dx * msPerPx).toLong()
                    val nextStart = (latestStart + deltaMs).coerceIn(0L, (latestEnd - 400L).coerceAtLeast(0L))
                    if (nextStart != latestStart) onTrim(nextStart, latestEnd)
                }
            )
            TrackTrimHandle(
                isLeft = false,
                color = MaterialTheme.colorScheme.primary,
                iconColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.align(Alignment.CenterEnd),
                onDragPx = { dx ->
                    val deltaMs = (dx * msPerPx).toLong()
                    val nextEnd = (latestEnd + deltaMs).coerceIn((latestStart + 400L).coerceAtMost(safeDuration), safeDuration)
                    if (nextEnd != latestEnd) onTrim(latestStart, nextEnd)
                }
            )
        }
    }
}

@Composable
private fun TrackTrimHandle(
    isLeft: Boolean,
    color: Color,
    iconColor: Color,
    modifier: Modifier = Modifier,
    onDragPx: (Float) -> Unit
) {
    val latestOnDrag by rememberUpdatedState(onDragPx)
    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(14.dp)
            .clip(
                if (isLeft) RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp)
                else RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp)
            )
            .background(color)
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, dragAmount ->
                    change.consume()
                    latestOnDrag(dragAmount)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isLeft) Icons.Rounded.ChevronLeft else Icons.Rounded.ChevronRight,
            contentDescription = if (isLeft) "Trim start" else "Trim end",
            tint = iconColor,
            modifier = Modifier.size(12.dp)
        )
    }
}
