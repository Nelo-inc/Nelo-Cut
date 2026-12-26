package com.nelocut.app.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.nelocut.app.data.ExportStatus
import com.nelocut.app.data.FaceTrackingAnalyzer
import com.nelocut.app.data.VideoMetadataHelper
import com.nelocut.app.model.ReframeRatio
import com.nelocut.app.model.StudioTool
import com.nelocut.app.model.VideoProject
import com.nelocut.app.ui.components.StudioToolBottomSheet
import com.nelocut.app.ui.components.TimelineEditorPanel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioScreen(
    project: VideoProject,
    exportStatus: ExportStatus,
    isAnalyzingAudio: Boolean,
    audioAnalysisProgress: Float,
    audioAnalysisMessage: String?,
    hasCachedAudio: Boolean,
    isAnalyzingFaces: Boolean,
    faceAnalysisProgress: Float,
    faceAnalysisMessage: String?,
    onBack: () -> Unit,
    onUpdateProject: ((VideoProject) -> VideoProject) -> Unit,
    onStartExport: () -> Unit,
    onCancelExport: () -> Unit,
    onResetExportStatus: () -> Unit,
    onAnalyzeAudio: () -> Unit,
    onUpdateCleanCutThresholds: (thresholdDb: Float, minPauseSec: Float) -> Unit,
    onApplyJumpCuts: () -> Boolean,
    onResetCleanCut: () -> Unit,
    onAnalyzeFaces: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var activeTool by remember { mutableStateOf<StudioTool?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var loopTrim by remember { mutableStateOf(true) }
    var playerError by remember { mutableStateOf(false) }
    var durationMs by remember(project.id) { mutableLongStateOf(project.durationMs.coerceAtLeast(0L)) }
    var currentPositionMs by remember(project.id) { mutableLongStateOf(project.trimStartMs) }
    var timelineFrames by remember(project.id) { mutableStateOf<List<Bitmap>>(emptyList()) }

    val exoPlayer = remember(project.videoUri) {
        ExoPlayer.Builder(context).build().apply {
            val mediaItem = MediaItem.fromUri(Uri.parse(project.videoUri))
            setMediaItem(mediaItem)
            prepare()
            playWhenReady = false
            seekTo(project.trimStartMs.coerceAtLeast(0L))
        }
    }

    LaunchedEffect(project.videoUri, durationMs) {
        if (durationMs > 0L && timelineFrames.isEmpty()) {
            timelineFrames = VideoMetadataHelper.extractTimelineFrames(
                context = context,
                uriString = project.videoUri,
                durationMs = durationMs,
                frameCount = 8
            )
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY && exoPlayer.duration > 0L) {
                    durationMs = exoPlayer.duration
                    if (project.durationMs <= 0L || project.trimEndMs <= 0L) {
                        onUpdateProject {
                            it.copy(
                                durationMs = exoPlayer.duration,
                                trimEndMs = if (it.trimEndMs <= 0L) exoPlayer.duration else it.trimEndMs
                            )
                        }
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                playerError = true
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                exoPlayer.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Sync playhead smoothly + live Clean Cut jump-cut skipping + trim loop
    LaunchedEffect(
        exoPlayer,
        project.trimStartMs,
        project.trimEndMs,
        project.cleanCutEnabled,
        project.keepSegments,
        loopTrim
    ) {
        while (true) {
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            currentPositionMs = pos
            val effectiveEnd = if (project.trimEndMs > project.trimStartMs) project.trimEndMs else durationMs

            if (exoPlayer.isPlaying) {
                // Live jump-cut skipping across detected silence segments
                if (project.cleanCutEnabled && project.keepSegments.isNotEmpty()) {
                    val inKeep = project.keepSegments.any { pos in it.startMs..it.endMs }
                    if (!inKeep) {
                        val nextKeep = project.keepSegments.firstOrNull { it.startMs > pos }
                        if (nextKeep != null && nextKeep.startMs < effectiveEnd) {
                            exoPlayer.seekTo(nextKeep.startMs)
                            currentPositionMs = nextKeep.startMs
                        } else if (loopTrim) {
                            val restartAt = project.keepSegments.first().startMs.coerceAtLeast(project.trimStartMs)
                            exoPlayer.seekTo(restartAt)
                            currentPositionMs = restartAt
                        } else {
                            exoPlayer.pause()
                        }
                    }
                } else if (effectiveEnd > 0L && pos >= effectiveEnd) {
                    if (loopTrim) {
                        exoPlayer.seekTo(project.trimStartMs.coerceAtLeast(0L))
                    } else {
                        exoPlayer.pause()
                        exoPlayer.seekTo(effectiveEnd)
                    }
                }
            }
            delay(40L)
        }
    }

    val effectiveDuration = durationMs.coerceAtLeast(1000L)
    val effectiveTrimEnd = if (project.trimEndMs > project.trimStartMs) {
        project.trimEndMs.coerceAtMost(effectiveDuration)
    } else {
        effectiveDuration
    }

    val togglePlay: () -> Unit = {
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            if (exoPlayer.currentPosition >= effectiveTrimEnd - 150L) {
                val restartAt = if (project.cleanCutEnabled && project.keepSegments.isNotEmpty()) {
                    project.keepSegments.first().startMs.coerceAtLeast(project.trimStartMs)
                } else {
                    project.trimStartMs.coerceAtLeast(0L)
                }
                exoPlayer.seekTo(restartAt)
            }
            exoPlayer.play()
        }
    }

    // Smooth interpolated ML Kit face focus for live Auto-Reframe preview
    val targetFocusX = remember(project.faceTrackFrames, currentPositionMs, project.reframeTracking) {
        FaceTrackingAnalyzer.computeFocusXAt(
            frames = project.faceTrackFrames,
            timeMs = currentPositionMs,
            trackingMode = project.reframeTracking
        )
    }
    val smoothFocusX by animateFloatAsState(
        targetValue = targetFocusX,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "reframe_focus_x"
    )

    // Interpolated ML Kit faces for live Auto-Blur preview overlay
    val currentFaces = remember(project.faceTrackFrames, currentPositionMs, project.autoBlurEnabled) {
        if (project.autoBlurEnabled && project.faceTrackFrames.isNotEmpty()) {
            FaceTrackingAnalyzer.interpolateFacesAt(project.faceTrackFrames, currentPositionMs)
        } else {
            emptyList()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onBack()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Înapoi"
                        )
                    }
                },
                title = {
                    Text(
                        text = project.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onResetExportStatus()
                            activeTool = StudioTool.EXPORT_MB
                        },
                        shape = CircleShape,
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.IosShare,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = "${project.exportTargetMb} MB",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top: Rounded Media3 ExoPlayer Preview Container
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            togglePlay()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (playerError) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VideocamOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "Clipul nu poate fi redat direct",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Permisiunea fișierului a expirat. Reimportă clipul din galerie.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        val previewRatio = project.reframeRatio.ratio
                        val frameModifier = if (previewRatio != null) {
                            Modifier
                                .padding(12.dp)
                                .aspectRatio(previewRatio)
                                .clip(RoundedCornerShape(22.dp))
                                .border(
                                    width = 1.5.dp,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
                                    shape = RoundedCornerShape(22.dp)
                                )
                                .animateContentSize()
                        } else {
                            Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(28.dp))
                                .animateContentSize()
                        }

                        val density = LocalDensity.current
                        val sourceAspect = (project.width.toFloat() / project.height.toFloat().coerceAtLeast(1f))
                            .coerceAtLeast(0.3f)

                        BoxWithConstraints(
                            modifier = frameModifier,
                            contentAlignment = Alignment.Center
                        ) {
                            val containerWidthPx = with(density) { maxWidth.toPx() }
                            val panTranslationX = if (
                                previewRatio != null &&
                                sourceAspect > previewRatio &&
                                project.reframeTracking != "Centru" &&
                                project.faceTrackFrames.isNotEmpty()
                            ) {
                                val zoomWidthPx = containerWidthPx * (sourceAspect / previewRatio)
                                val maxOffset = ((zoomWidthPx - containerWidthPx) / 2f).coerceAtLeast(0f)
                                ((0.5f - smoothFocusX) * 2f * maxOffset).coerceIn(-maxOffset, maxOffset)
                            } else {
                                0f
                            }

                            AndroidView(
                                factory = { ctx ->
                                    PlayerView(ctx).apply {
                                        useController = false
                                        resizeMode = if (previewRatio != null) {
                                            AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                        } else {
                                            AspectRatioFrameLayout.RESIZE_MODE_FIT
                                        }
                                        player = exoPlayer
                                        layoutParams = FrameLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT
                                        )
                                    }
                                },
                                update = { playerView ->
                                    playerView.player = exoPlayer
                                    playerView.resizeMode = if (previewRatio != null) {
                                        AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                    } else {
                                        AspectRatioFrameLayout.RESIZE_MODE_FIT
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { translationX = panTranslationX }
                            )

                            // Live Auto-Blur face redaction preview overlay (uses Material You tonal colors)
                            if (currentFaces.isNotEmpty()) {
                                val frostedColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                val pixelColorA = MaterialTheme.colorScheme.secondaryContainer
                                val pixelColorB = MaterialTheme.colorScheme.outlineVariant
                                val discreetColor = MaterialTheme.colorScheme.inverseSurface
                                val alphaFactor = (0.72f + project.blurIntensity * 0.26f).coerceIn(0.65f, 0.98f)

                                Canvas(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { translationX = panTranslationX }
                                ) {
                                    currentFaces.forEach { face ->
                                        val left = face.left * size.width
                                        val top = face.top * size.height
                                        val width = face.width * size.width
                                        val height = face.height * size.height

                                        when (project.blurStyle) {
                                            "Pixelat" -> {
                                                val cols = 5
                                                val rows = 6
                                                val cw = (width / cols).coerceAtLeast(2f)
                                                val ch = (height / rows).coerceAtLeast(2f)
                                                for (r in 0 until rows) {
                                                    for (c in 0 until cols) {
                                                        drawRect(
                                                            color = (if ((r + c) % 2 == 0) pixelColorA else pixelColorB)
                                                                .copy(alpha = alphaFactor),
                                                            topLeft = Offset(left + c * cw, top + r * ch),
                                                            size = Size(cw, ch)
                                                        )
                                                    }
                                                }
                                            }
                                            "Discret" -> {
                                                drawOval(
                                                    color = discreetColor.copy(alpha = alphaFactor * 0.85f),
                                                    topLeft = Offset(left, top),
                                                    size = Size(width, height)
                                                )
                                            }
                                            else -> {
                                                drawRoundRect(
                                                    color = frostedColor.copy(alpha = alphaFactor),
                                                    topLeft = Offset(left, top),
                                                    size = Size(width, height),
                                                    cornerRadius = CornerRadius(width * 0.45f, height * 0.45f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Subtle center play pill when paused
                        if (!isPlaying) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.88f),
                                modifier = Modifier.size(64.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Redă",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }
                        }

                        // Top overlay pills showing active non-destructive effects
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (project.reframeRatio != ReframeRatio.ORIGINAL) {
                                OverlayStatusBadge(
                                    icon = Icons.Rounded.Crop,
                                    text = project.reframeRatio.label
                                )
                            }
                            if (project.autoBlurEnabled) {
                                val badgeText = if (project.faceTrackFrames.isNotEmpty()) {
                                    "Blur · ${currentFaces.size}"
                                } else {
                                    "Auto-Blur"
                                }
                                OverlayStatusBadge(
                                    icon = Icons.Rounded.BlurOn,
                                    text = badgeText
                                )
                            }
                            if (project.cleanCutEnabled && project.silenceSegments.isNotEmpty()) {
                                OverlayStatusBadge(
                                    icon = Icons.Rounded.ContentCut,
                                    text = "−${String.format("%.1f", project.totalCutSilenceMs / 1000f)}s"
                                )
                            }
                        }

                        // Bottom-right audio toggle pill
                        FilledTonalIconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isMuted = !isMuted
                                exoPlayer.volume = if (isMuted) 0f else 1f
                            },
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(14.dp)
                                .size(40.dp)
                        ) {
                            Icon(
                                imageVector = if (isMuted) {
                                    Icons.AutoMirrored.Rounded.VolumeOff
                                } else {
                                    Icons.AutoMirrored.Rounded.VolumeUp
                                },
                                contentDescription = if (isMuted) "Activează sunetul" else "Dezactivează sunetul",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Middle: Interactive Visual Timeline with Clean Cut silence markers
            TimelineEditorPanel(
                frames = timelineFrames,
                durationMs = effectiveDuration,
                currentPositionMs = currentPositionMs,
                trimStartMs = project.trimStartMs,
                trimEndMs = effectiveTrimEnd,
                silenceSegments = project.silenceSegments,
                cleanCutEnabled = project.cleanCutEnabled,
                isPlaying = isPlaying,
                loopTrim = loopTrim,
                onSeek = { targetMs ->
                    currentPositionMs = targetMs
                    exoPlayer.seekTo(targetMs)
                },
                onTrimChanged = { startMs, endMs ->
                    onUpdateProject { it.copy(trimStartMs = startMs, trimEndMs = endMs) }
                    if (currentPositionMs < startMs) {
                        exoPlayer.seekTo(startMs)
                    } else if (currentPositionMs > endMs) {
                        exoPlayer.seekTo(endMs)
                    }
                },
                onTogglePlay = togglePlay,
                onSkipBy = { deltaMs ->
                    val next = (exoPlayer.currentPosition + deltaMs)
                        .coerceIn(project.trimStartMs, effectiveTrimEnd)
                    exoPlayer.seekTo(next)
                    currentPositionMs = next
                },
                onResetTrim = {
                    onUpdateProject { it.copy(trimStartMs = 0L, trimEndMs = effectiveDuration) }
                    exoPlayer.seekTo(0L)
                    currentPositionMs = 0L
                },
                onToggleLoop = { loopTrim = !loopTrim }
            )

            // Bottom: Rounded Google Material You Studio Tool Dock
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioToolButton(
                        icon = Icons.Rounded.Compress,
                        label = StudioTool.EXPORT_MB.label,
                        isHighlighted = activeTool == StudioTool.EXPORT_MB,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onResetExportStatus()
                            activeTool = StudioTool.EXPORT_MB
                        },
                        modifier = Modifier.weight(1f)
                    )
                    StudioToolButton(
                        icon = Icons.Rounded.ContentCut,
                        label = StudioTool.CLEAN_CUT.label,
                        isHighlighted = project.cleanCutEnabled || activeTool == StudioTool.CLEAN_CUT,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeTool = StudioTool.CLEAN_CUT
                        },
                        modifier = Modifier.weight(1f)
                    )
                    StudioToolButton(
                        icon = Icons.Rounded.BlurOn,
                        label = StudioTool.AUTO_BLUR.label,
                        isHighlighted = project.autoBlurEnabled || activeTool == StudioTool.AUTO_BLUR,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeTool = StudioTool.AUTO_BLUR
                        },
                        modifier = Modifier.weight(1f)
                    )
                    StudioToolButton(
                        icon = Icons.Rounded.Crop,
                        label = StudioTool.AUTO_REFRAME.label,
                        isHighlighted = project.reframeRatio != ReframeRatio.ORIGINAL ||
                            activeTool == StudioTool.AUTO_REFRAME,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeTool = StudioTool.AUTO_REFRAME
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    val currentTool = activeTool
    if (currentTool != null) {
        StudioToolBottomSheet(
            tool = currentTool,
            project = project,
            exportStatus = exportStatus,
            isAnalyzingAudio = isAnalyzingAudio,
            audioAnalysisProgress = audioAnalysisProgress,
            audioAnalysisMessage = audioAnalysisMessage,
            hasCachedAudio = hasCachedAudio,
            isAnalyzingFaces = isAnalyzingFaces,
            faceAnalysisProgress = faceAnalysisProgress,
            faceAnalysisMessage = faceAnalysisMessage,
            onDismiss = { activeTool = null },
            onUpdateProject = onUpdateProject,
            onStartExport = onStartExport,
            onCancelExport = onCancelExport,
            onAnalyzeAudio = onAnalyzeAudio,
            onUpdateCleanCutThresholds = onUpdateCleanCutThresholds,
            onApplyJumpCuts = onApplyJumpCuts,
            onResetCleanCut = onResetCleanCut,
            onAnalyzeFaces = onAnalyzeFaces,
            onActionFeedback = { message ->
                scope.launch { snackbarHostState.showSnackbar(message) }
            }
        )
    }
}

@Composable
private fun StudioToolButton(
    icon: ImageVector,
    label: String,
    isHighlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = if (isHighlighted) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHighest
            },
            modifier = Modifier
                .height(34.dp)
                .fillMaxWidth(0.76f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (isHighlighted) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isHighlighted) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun OverlayStatusBadge(
    icon: ImageVector,
    text: String
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
