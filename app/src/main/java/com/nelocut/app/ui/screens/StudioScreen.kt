package com.nelocut.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NoiseAware
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Transform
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
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.nelocut.app.data.EffectsPipeline
import com.nelocut.app.data.ExportStatus
import com.nelocut.app.data.FaceTrackingAnalyzer
import com.nelocut.app.data.VideoMetadataHelper
import com.nelocut.app.data.VoiceoverRecorder
import com.nelocut.app.model.AudioTrackItem
import com.nelocut.app.model.AudioTrackKind
import com.nelocut.app.model.ExportHistoryEntry
import com.nelocut.app.model.KeyframeInterpolation
import com.nelocut.app.model.KeyframeProperty
import com.nelocut.app.model.MaskShape
import com.nelocut.app.model.ReframeRatio
import com.nelocut.app.model.StickerItem
import com.nelocut.app.model.StickerKind
import com.nelocut.app.model.StudioTool
import com.nelocut.app.model.TextStyleType
import com.nelocut.app.model.VideoProject
import com.nelocut.app.ui.components.StudioToolBottomSheet
import com.nelocut.app.ui.components.TimelineEditorPanel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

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
    onAnalyzeFaces: () -> Unit,
    // v2.0 callbacks with defaults
    exportHistory: List<ExportHistoryEntry> = emptyList(),
    canUndo: Boolean = false,
    canRedo: Boolean = false,
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    onSplitAt: (Long) -> Boolean = { false },
    onInsertFreezeFrame: (Long, Long) -> Boolean = { _, _ -> false },
    onToggleReverseClip: (String?) -> Boolean = { false },
    onAddMarker: (Long, String) -> Unit = { _, _ -> },
    onAddKeyframe: (String?, Long, KeyframeProperty, Float, KeyframeInterpolation) -> Unit = { _, _, _, _, _ -> },
    onRemoveKeyframe: (String?, String) -> Unit = { _, _ -> },
    onClearExportHistory: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var activeTool by remember { mutableStateOf<StudioTool?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(project.audioMastering.originalMuted) }
    var loopTrim by remember { mutableStateOf(true) }
    var playerError by remember { mutableStateOf(false) }
    var durationMs by remember(project.id) { mutableLongStateOf(project.durationMs.coerceAtLeast(0L)) }
    var currentPositionMs by remember(project.id) { mutableLongStateOf(project.trimStartMs) }
    var timelineFrames by remember(project.id) { mutableStateOf<List<Bitmap>>(emptyList()) }

    // Voiceover recording state
    val recorder = remember(context) { VoiceoverRecorder(context) }
    var isRecordingVoiceover by remember { mutableStateOf(false) }
    var voiceoverMicLevel by remember { mutableFloatStateOf(0f) }
    var voiceoverDurationMs by remember { mutableLongStateOf(0L) }
    var voiceoverStartMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isRecordingVoiceover) {
        if (isRecordingVoiceover) {
            val startedAt = System.currentTimeMillis()
            while (isRecordingVoiceover) {
                voiceoverMicLevel = recorder.maxAmplitudeNormalized()
                voiceoverDurationMs = System.currentTimeMillis() - startedAt
                delay(80L)
            }
        } else {
            voiceoverMicLevel = 0f
        }
    }

    DisposableEffect(recorder) {
        onDispose { recorder.cancel() }
    }

    // ---- ActivityResult Launchers (100% offline local pickers) ----
    val pickMusicLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val track = AudioTrackItem(
                kind = AudioTrackKind.MUSIC,
                title = uri.lastPathSegment?.substringAfterLast("/") ?: "Muzică",
                uriString = uri.toString(),
                startMs = 0L,
                endMs = durationMs.coerceAtLeast(5000L),
                volume = 0.65f
            )
            onUpdateProject { it.copy(audioTracks = it.audioTracks + track) }
            scope.launch { snackbarHostState.showSnackbar("Muzică adăugată pe timeline.") }
        }
    }

    val pickSfxLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val track = AudioTrackItem(
                kind = AudioTrackKind.SFX,
                title = uri.lastPathSegment?.substringAfterLast("/") ?: "SFX",
                uriString = uri.toString(),
                startMs = currentPositionMs,
                endMs = (currentPositionMs + 4000L).coerceAtMost(durationMs.coerceAtLeast(currentPositionMs + 1000L)),
                volume = 0.85f
            )
            onUpdateProject { it.copy(audioTracks = it.audioTracks + track) }
            scope.launch { snackbarHostState.showSnackbar("SFX adăugat la playhead.") }
        }
    }

    val pickLogoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val wm = StickerItem(
                kind = StickerKind.IMAGE_LOGO,
                symbol = "LOGO",
                imageUri = uri.toString(),
                startMs = 0L,
                endMs = durationMs.coerceAtLeast(60_000L),
                x = 0.84f,
                y = 0.14f,
                scale = 1.0f,
                opacity = 0.85f,
                isWatermark = true
            )
            onUpdateProject { it.copy(stickers = it.stickers + wm) }
            scope.launch { snackbarHostState.showSnackbar("Watermark / logo încărcat.") }
        }
    }

    val importSrtLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { text ->
                val cues = EffectsPipeline.SubtitleCodec.parse(text)
                if (cues.isNotEmpty()) {
                    onUpdateProject { it.copy(subtitles = cues) }
                    scope.launch { snackbarHostState.showSnackbar("Importate ${cues.size} subtitrări.") }
                } else {
                    scope.launch { snackbarHostState.showSnackbar("Fișierul nu conține subtitrări valide.") }
                }
            }
        }
    }

    val exportSrtLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/x-subrip")) { uri ->
        if (uri != null) {
            runCatching {
                val content = EffectsPipeline.SubtitleCodec.toSrt(project.subtitles)
                context.contentResolver.openOutputStream(uri)?.use { it.write(content.toByteArray()) }
            }
            scope.launch { snackbarHostState.showSnackbar("Subtitrările .SRT au fost salvate.") }
        }
    }

    val exportVttLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/vtt")) { uri ->
        if (uri != null) {
            runCatching {
                val content = EffectsPipeline.SubtitleCodec.toVtt(project.subtitles)
                context.contentResolver.openOutputStream(uri)?.use { it.write(content.toByteArray()) }
            }
            scope.launch { snackbarHostState.showSnackbar("Subtitrările .VTT au fost salvate.") }
        }
    }

    val pickLutLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val info = EffectsPipeline.CubeLutParser.inspectUri(context, uri)
            val label = info?.title ?: (uri.lastPathSegment?.substringAfterLast("/") ?: "LUT Custom")
            onUpdateProject {
                it.copy(
                    colorAdjustments = it.colorAdjustments.copy(
                        lutPath = uri.toString(),
                        lutName = label
                    )
                )
            }
            scope.launch {
                val msg = if (info != null) "LUT încărcat: ${info.title} (${info.size}³)" else "LUT .cube selectat: $label"
                snackbarHostState.showSnackbar(msg)
            }
        }
    }

    val startRecordingInternal: () -> Unit = {
        val file = recorder.start()
        if (file != null) {
            voiceoverStartMs = currentPositionMs
            voiceoverDurationMs = 0L
            isRecordingVoiceover = true
        } else {
            scope.launch { snackbarHostState.showSnackbar("Nu s-a putut porni microfonul.") }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startRecordingInternal()
        else scope.launch { snackbarHostState.showSnackbar("Permisiunea microfon este necesară pentru Voiceover.") }
    }

    // ---- ExoPlayer Setup ----
    val exoPlayer = remember(project.videoUri) {
        ExoPlayer.Builder(context).build().apply {
            val mediaItem = MediaItem.fromUri(Uri.parse(project.videoUri))
            setMediaItem(mediaItem)
            prepare()
            playWhenReady = false
            seekTo(project.trimStartMs.coerceAtLeast(0L))
        }
    }

    // Sync pitch-preserving speed & volume live
    LaunchedEffect(exoPlayer, project.playbackSpeed, isMuted, project.audioMastering.originalVolume, project.audioMastering.originalMuted) {
        exoPlayer.playbackParameters = PlaybackParameters(project.playbackSpeed.coerceIn(0.25f, 4.0f), 1.0f)
        val vol = if (isMuted || project.audioMastering.originalMuted) 0f else project.audioMastering.originalVolume.coerceIn(0f, 1f)
        exoPlayer.volume = vol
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
            override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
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
            override fun onPlayerError(error: PlaybackException) { playerError = true }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) exoPlayer.pause()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(
        exoPlayer, project.trimStartMs, project.trimEndMs,
        project.cleanCutEnabled, project.keepSegments, loopTrim
    ) {
        while (true) {
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            currentPositionMs = pos
            val effectiveEnd = if (project.trimEndMs > project.trimStartMs) project.trimEndMs else durationMs

            if (exoPlayer.isPlaying) {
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
                    if (loopTrim) exoPlayer.seekTo(project.trimStartMs.coerceAtLeast(0L))
                    else { exoPlayer.pause(); exoPlayer.seekTo(effectiveEnd) }
                }
            }
            delay(40L)
        }
    }

    val effectiveDuration = durationMs.coerceAtLeast(1000L)
    val effectiveTrimEnd = if (project.trimEndMs > project.trimStartMs) {
        project.trimEndMs.coerceAtMost(effectiveDuration)
    } else effectiveDuration

    val togglePlay: () -> Unit = {
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            if (exoPlayer.currentPosition >= effectiveTrimEnd - 150L) {
                val restartAt = if (project.cleanCutEnabled && project.keepSegments.isNotEmpty()) {
                    project.keepSegments.first().startMs.coerceAtLeast(project.trimStartMs)
                } else project.trimStartMs.coerceAtLeast(0L)
                exoPlayer.seekTo(restartAt)
            }
            exoPlayer.play()
        }
    }

    val targetFocusX = remember(project.faceTrackFrames, currentPositionMs, project.reframeTracking) {
        FaceTrackingAnalyzer.computeFocusXAt(project.faceTrackFrames, currentPositionMs, project.reframeTracking)
    }
    val smoothFocusX by animateFloatAsState(
        targetValue = targetFocusX,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "reframe_focus_x"
    )

    val currentFaces = remember(project.faceTrackFrames, currentPositionMs, project.autoBlurEnabled) {
        if (project.autoBlurEnabled && project.faceTrackFrames.isNotEmpty() && project.blurMode != "Zone manuale") {
            FaceTrackingAnalyzer.interpolateFacesAt(project.faceTrackFrames, currentPositionMs)
        } else emptyList()
    }

    val activeSubtitle = remember(project.subtitles, currentPositionMs) {
        project.subtitles.firstOrNull { currentPositionMs in it.startMs..it.endMs }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                navigationIcon = {
                    IconButton(onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Înapoi")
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
                        Icon(Icons.Rounded.IosShare, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("${project.exportTargetMb} MB", style = MaterialTheme.typography.labelMedium)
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
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top: Rounded Media3 ExoPlayer Preview Container
            Surface(
                modifier = Modifier.fillMaxWidth().weight(1f),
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
                            Icon(Icons.Rounded.VideocamOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(40.dp))
                            Text("Clipul nu poate fi redat direct", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text("Permisiunea fișierului a expirat. Reimportă clipul din galerie.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        val previewRatio = project.reframeRatio.ratio
                        val frameModifier = if (previewRatio != null) {
                            Modifier
                                .padding(12.dp)
                                .aspectRatio(previewRatio)
                                .clip(RoundedCornerShape(22.dp))
                                .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.72f), RoundedCornerShape(22.dp))
                                .animateContentSize()
                        } else {
                            Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp)).animateContentSize()
                        }

                        val density = LocalDensity.current
                        val sourceAspect = (project.width.toFloat() / project.height.toFloat().coerceAtLeast(1f)).coerceAtLeast(0.3f)

                        BoxWithConstraints(modifier = frameModifier, contentAlignment = Alignment.Center) {
                            val containerWidthPx = with(density) { maxWidth.toPx() }
                            val containerHeightPx = with(density) { maxHeight.toPx() }
                            val panTranslationX = if (
                                previewRatio != null && sourceAspect > previewRatio &&
                                project.reframeTracking != "Centru" && project.faceTrackFrames.isNotEmpty()
                            ) {
                                val zoomWidthPx = containerWidthPx * (sourceAspect / previewRatio)
                                val maxOffset = ((zoomWidthPx - containerWidthPx) / 2f).coerceAtLeast(0f)
                                ((0.5f - smoothFocusX) * 2f * maxOffset).coerceIn(-maxOffset, maxOffset)
                            } else 0f

                            AndroidView(
                                factory = { ctx ->
                                    PlayerView(ctx).apply {
                                        useController = false
                                        resizeMode = if (previewRatio != null) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT
                                        player = exoPlayer
                                        layoutParams = FrameLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT
                                        )
                                    }
                                },
                                update = { playerView ->
                                    playerView.player = exoPlayer
                                    playerView.resizeMode = if (previewRatio != null) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        translationX = panTranslationX + project.cropPanX * containerWidthPx
                                        translationY = project.cropPanY * containerHeightPx
                                        scaleX = project.cropZoom * (if (project.flipHorizontal) -1f else 1f)
                                        scaleY = project.cropZoom * (if (project.flipVertical) -1f else 1f)
                                        rotationZ = project.rotationDeg.toFloat()
                                    }
                            )

                            // Live Auto-Blur face & manual zones overlay
                            if (currentFaces.isNotEmpty() || (project.autoBlurEnabled && project.manualBlurRegions.isNotEmpty())) {
                                val frostedColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                val pixelColorA = MaterialTheme.colorScheme.secondaryContainer
                                val pixelColorB = MaterialTheme.colorScheme.outlineVariant
                                val discreetColor = MaterialTheme.colorScheme.inverseSurface
                                val alphaFactor = (0.72f + project.blurIntensity * 0.26f).coerceIn(0.65f, 0.98f)

                                Canvas(
                                    modifier = Modifier.fillMaxSize().graphicsLayer { translationX = panTranslationX }
                                ) {
                                    currentFaces.forEach { face ->
                                        val left = face.left * size.width
                                        val top = face.top * size.height
                                        val width = face.width * size.width
                                        val height = face.height * size.height
                                        when (project.blurStyle) {
                                            "Pixelat" -> {
                                                val cols = 5; val rows = 6
                                                val cw = (width / cols).coerceAtLeast(2f)
                                                val ch = (height / rows).coerceAtLeast(2f)
                                                for (r in 0 until rows) for (c in 0 until cols) {
                                                    drawRect(
                                                        color = (if ((r + c) % 2 == 0) pixelColorA else pixelColorB).copy(alpha = alphaFactor),
                                                        topLeft = Offset(left + c * cw, top + r * ch),
                                                        size = Size(cw, ch)
                                                    )
                                                }
                                            }
                                            "Discret" -> drawOval(discreetColor.copy(alpha = alphaFactor * 0.85f), Offset(left, top), Size(width, height))
                                            else -> drawRoundRect(frostedColor.copy(alpha = alphaFactor), Offset(left, top), Size(width, height), CornerRadius(width * 0.45f, height * 0.45f))
                                        }
                                    }
                                    if (project.autoBlurEnabled) {
                                        project.manualBlurRegions.forEach { reg ->
                                            if (currentPositionMs in reg.startMs..reg.endMs) {
                                                drawRoundRect(
                                                    color = frostedColor.copy(alpha = (0.65f + reg.intensity * 0.3f).coerceIn(0.5f, 0.95f)),
                                                    topLeft = Offset(reg.left * size.width, reg.top * size.height),
                                                    size = Size((reg.right - reg.left) * size.width, (reg.bottom - reg.top) * size.height),
                                                    cornerRadius = CornerRadius(12f, 12f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Live Split Before/After divider indicator
                            if (project.colorAdjustments.splitBeforeAfter) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawLine(
                                        color = Color(0xFFE2E4EC),
                                        start = Offset(size.width / 2f, 0f),
                                        end = Offset(size.width / 2f, size.height),
                                        strokeWidth = 3f
                                    )
                                }
                            }

                            // Live Mask preview border
                            if (project.maskSettings.enabled && project.maskSettings.shape != MaskShape.NONE) {
                                val mask = project.maskSettings
                                val primaryTint = MaterialTheme.colorScheme.primary
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val mw = mask.width * size.width
                                    val mh = mask.height * size.height
                                    val ml = mask.centerX * size.width - mw / 2f
                                    val mt = mask.centerY * size.height - mh / 2f
                                    if (mask.shape == MaskShape.CIRCLE) {
                                        drawCircle(primaryTint.copy(alpha = 0.7f), radius = minOf(mw, mh) / 2f, center = Offset(ml + mw / 2f, mt + mh / 2f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f))
                                    } else {
                                        drawRoundRect(primaryTint.copy(alpha = 0.7f), topLeft = Offset(ml, mt), size = Size(mw, mh), cornerRadius = CornerRadius(18f, 18f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f))
                                    }
                                }
                            }

                            // Live Draggable Text Overlays
                            project.textOverlays.filter { currentPositionMs in it.startMs..it.endMs }.forEach { item ->
                                Box(
                                    modifier = Modifier
                                        .offset {
                                            IntOffset(
                                                ((item.x - 0.5f) * containerWidthPx).roundToInt(),
                                                ((item.y - 0.5f) * containerHeightPx).roundToInt()
                                            )
                                        }
                                        .pointerInput(item.id, containerWidthPx, containerHeightPx) {
                                            detectDragGestures { change, dragAmount ->
                                                change.consume()
                                                onUpdateProject { p ->
                                                    p.copy(textOverlays = p.textOverlays.map {
                                                        if (it.id == item.id) {
                                                            it.copy(
                                                                x = (it.x + dragAmount.x / containerWidthPx.coerceAtLeast(1f)).coerceIn(0.1f, 0.9f),
                                                                y = (it.y + dragAmount.y / containerHeightPx.coerceAtLeast(1f)).coerceIn(0.1f, 0.9f)
                                                            )
                                                        } else it
                                                    })
                                                }
                                            }
                                        }
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (item.style == TextStyleType.TONAL_PILL) MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f) else Color.Transparent
                                    ) {
                                        Text(
                                            text = item.text,
                                            fontSize = (16f * item.scale).sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = when (item.fontFamily) {
                                                "Serif" -> FontFamily.Serif
                                                "Mono" -> FontFamily.Monospace
                                                else -> FontFamily.SansSerif
                                            },
                                            color = if (item.style == TextStyleType.TONAL_PILL) MaterialTheme.colorScheme.onSurface else Color(item.colorHex),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            // Live Stickers / Watermark preview
                            project.stickers.filter { it.isWatermark || currentPositionMs in it.startMs..it.endMs }.forEach { st ->
                                Box(
                                    modifier = Modifier.offset {
                                        IntOffset(
                                            ((st.x - 0.5f) * containerWidthPx).roundToInt(),
                                            ((st.y - 0.5f) * containerHeightPx).roundToInt()
                                        )
                                    }
                                ) {
                                    Text(
                                        text = if (st.isWatermark) "LOGO" else st.symbol,
                                        fontSize = (18f * st.scale).sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = st.opacity)
                                    )
                                }
                            }

                            // Live Subtitle cue
                            if (activeSubtitle != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.88f),
                                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp, start = 16.dp, end = 16.dp)
                                ) {
                                    Text(
                                        text = activeSubtitle.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        if (!isPlaying) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.88f),
                                modifier = Modifier.size(64.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Redă", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(36.dp))
                                }
                            }
                        }

                        // Top overlay pills showing active non-destructive effects
                        Row(
                            modifier = Modifier.align(Alignment.TopStart).padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (project.reframeRatio != ReframeRatio.ORIGINAL) {
                                OverlayStatusBadge(Icons.Rounded.Crop, project.reframeRatio.label)
                            }
                            if (project.autoBlurEnabled) {
                                val badgeText = if (project.faceTrackFrames.isNotEmpty()) "Blur · ${currentFaces.size}" else "Auto-Blur"
                                OverlayStatusBadge(Icons.Rounded.BlurOn, badgeText)
                            }
                            if (project.cleanCutEnabled && project.silenceSegments.isNotEmpty()) {
                                OverlayStatusBadge(Icons.Rounded.ContentCut, "−${String.format("%.1f", project.totalCutSilenceMs / 1000f)}s")
                            }
                            if (kotlin.math.abs(project.playbackSpeed - 1f) > 0.04f) {
                                OverlayStatusBadge(Icons.Rounded.Speed, String.format("%.2f×", project.playbackSpeed))
                            }
                        }

                        // Bottom-right audio mute pill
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
                            modifier = Modifier.align(Alignment.BottomEnd).padding(14.dp).size(40.dp)
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = if (isMuted) "Activează sunetul" else "Dezactivează sunetul",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Middle: Interactive Multi-Track Visual Timeline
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
                    if (currentPositionMs < startMs) exoPlayer.seekTo(startMs)
                    else if (currentPositionMs > endMs) exoPlayer.seekTo(endMs)
                },
                onTogglePlay = togglePlay,
                onSkipBy = { deltaMs ->
                    val next = (exoPlayer.currentPosition + deltaMs).coerceIn(project.trimStartMs, effectiveTrimEnd)
                    exoPlayer.seekTo(next)
                    currentPositionMs = next
                },
                onResetTrim = {
                    onUpdateProject { it.copy(trimStartMs = 0L, trimEndMs = effectiveDuration) }
                    exoPlayer.seekTo(0L)
                    currentPositionMs = 0L
                },
                onToggleLoop = { loopTrim = !loopTrim },
                clips = project.effectiveClips,
                selectedClipId = project.selectedClipId,
                markers = project.markers,
                textOverlays = project.textOverlays,
                subtitles = project.subtitles,
                stickers = project.stickers,
                audioTracks = project.audioTracks,
                canUndo = canUndo,
                canRedo = canRedo,
                onSelectClip = { clipId -> onUpdateProject { it.copy(selectedClipId = clipId) } },
                onUndo = onUndo,
                onRedo = onRedo,
                onAddMarker = { pos ->
                    onAddMarker(pos, "Marcaj")
                    scope.launch { snackbarHostState.showSnackbar("Marcaj adăugat la ${com.nelocut.app.model.formatPreciseTime(pos)}.") }
                },
                onOpenTransitions = { clipId ->
                    onUpdateProject { it.copy(selectedClipId = clipId) }
                    activeTool = StudioTool.TRANSITIONS
                }
            )

            // Bottom: Horizontal Scrollable Google Material You Studio Tool Dock (4 original tools first!)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val dockItems = listOf(
                        Triple(StudioTool.EXPORT_MB, Icons.Rounded.Compress, activeTool == StudioTool.EXPORT_MB),
                        Triple(StudioTool.CLEAN_CUT, Icons.Rounded.ContentCut, project.cleanCutEnabled || activeTool == StudioTool.CLEAN_CUT),
                        Triple(StudioTool.AUTO_BLUR, Icons.Rounded.BlurOn, project.autoBlurEnabled || activeTool == StudioTool.AUTO_BLUR),
                        Triple(StudioTool.AUTO_REFRAME, Icons.Rounded.Crop, project.reframeRatio != ReframeRatio.ORIGINAL || activeTool == StudioTool.AUTO_REFRAME),
                        Triple(StudioTool.SPLIT, Icons.Rounded.CallSplit, project.clips.size > 1),
                        Triple(StudioTool.SPEED, Icons.Rounded.Speed, project.playbackSpeed != 1f || activeTool == StudioTool.SPEED),
                        Triple(StudioTool.TRANSFORM, Icons.Rounded.Transform, project.rotationDeg != 0 || project.flipHorizontal || project.flipVertical),
                        Triple(StudioTool.FREEZE, Icons.Rounded.AcUnit, activeTool == StudioTool.FREEZE),
                        Triple(StudioTool.REVERSE, Icons.Rounded.FastRewind, project.effectiveClips.any { it.isReversed }),
                        Triple(StudioTool.KEYFRAMES, Icons.Rounded.Diamond, project.effectiveClips.any { it.keyframes.isNotEmpty() }),
                        Triple(StudioTool.TRANSITIONS, Icons.Rounded.SwapHoriz, activeTool == StudioTool.TRANSITIONS),
                        Triple(StudioTool.TEXT, Icons.Rounded.TextFields, project.textOverlays.isNotEmpty()),
                        Triple(StudioTool.SUBTITLES, Icons.Rounded.ClosedCaption, project.subtitles.isNotEmpty()),
                        Triple(StudioTool.STICKERS, Icons.Rounded.EmojiEmotions, project.stickers.isNotEmpty()),
                        Triple(StudioTool.AUDIO, Icons.Rounded.MusicNote, project.audioTracks.isNotEmpty()),
                        Triple(StudioTool.VOICEOVER, Icons.Rounded.Mic, isRecordingVoiceover || activeTool == StudioTool.VOICEOVER),
                        Triple(StudioTool.AUDIO_CLEAN, Icons.Rounded.NoiseAware, project.audioMastering.voiceBoost),
                        Triple(StudioTool.ADJUST, Icons.Rounded.Palette, project.colorAdjustments.hasActiveAdjustments),
                        Triple(StudioTool.LUT_EFFECTS, Icons.Rounded.FilterVintage, project.colorAdjustments.lutPath != null),
                        Triple(StudioTool.MASK, Icons.Rounded.Layers, project.maskSettings.enabled),
                        Triple(StudioTool.INFO, Icons.Rounded.Info, activeTool == StudioTool.INFO)
                    )

                    dockItems.forEach { (tool, icon, highlighted) ->
                        StudioToolButton(
                            icon = icon,
                            label = tool.label,
                            isHighlighted = highlighted,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                when (tool) {
                                    StudioTool.EXPORT_MB -> {
                                        onResetExportStatus()
                                        activeTool = tool
                                    }
                                    StudioTool.SPLIT -> {
                                        val ok = onSplitAt(currentPositionMs)
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (ok) "Clip împărțit la ${com.nelocut.app.model.formatPreciseTime(currentPositionMs)}."
                                                else "Mută playhead-ul în interiorul clipului pentru a-l împărți."
                                            )
                                        }
                                    }
                                    StudioTool.REVERSE -> {
                                        val rev = onToggleReverseClip(project.selectedClipId)
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (rev) "Segment marcat Reverse (inversat)."
                                                else "Reverse dezactivat pe segment."
                                            )
                                        }
                                    }
                                    else -> activeTool = tool
                                }
                            },
                            modifier = Modifier.width(74.dp)
                        )
                    }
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
            currentPositionMs = currentPositionMs,
            exportHistory = exportHistory,
            isRecordingVoiceover = isRecordingVoiceover,
            voiceoverMicLevel = voiceoverMicLevel,
            voiceoverDurationMs = voiceoverDurationMs,
            onDismiss = { activeTool = null },
            onUpdateProject = onUpdateProject,
            onStartExport = onStartExport,
            onCancelExport = onCancelExport,
            onAnalyzeAudio = onAnalyzeAudio,
            onUpdateCleanCutThresholds = onUpdateCleanCutThresholds,
            onApplyJumpCuts = onApplyJumpCuts,
            onResetCleanCut = onResetCleanCut,
            onAnalyzeFaces = onAnalyzeFaces,
            onActionFeedback = { message -> scope.launch { snackbarHostState.showSnackbar(message) } },
            onInsertFreezeFrame = { durMs ->
                val ok = onInsertFreezeFrame(currentPositionMs, durMs)
                scope.launch { snackbarHostState.showSnackbar(if (ok) "Freeze Frame inserat (${durMs / 1000}s)." else "Nu s-a putut insera Freeze Frame.") }
            },
            onAddKeyframe = { prop, value, interp ->
                onAddKeyframe(project.selectedClipId, currentPositionMs, prop, value, interp)
                scope.launch { snackbarHostState.showSnackbar("Keyframe ${prop.label} adăugat.") }
            },
            onRemoveKeyframe = { kfId -> onRemoveKeyframe(project.selectedClipId, kfId) },
            onImportSrt = { importSrtLauncher.launch(arrayOf("text/*", "application/x-subrip", "*/*")) },
            onExportSrt = { exportSrtLauncher.launch("${project.title}.srt") },
            onExportVtt = { exportVttLauncher.launch("${project.title}.vtt") },
            onPickLogoImage = { pickLogoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            onPickBackgroundMusic = { pickMusicLauncher.launch("audio/*") },
            onPickSfx = { pickSfxLauncher.launch("audio/*") },
            onStartVoiceover = {
                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                if (granted) startRecordingInternal() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            onStopVoiceover = {
                val uri = recorder.stop()
                isRecordingVoiceover = false
                if (uri != null) {
                    val track = AudioTrackItem(
                        kind = AudioTrackKind.VOICEOVER,
                        title = "Voiceover ${project.audioTracks.count { it.kind == AudioTrackKind.VOICEOVER } + 1}",
                        uriString = uri.toString(),
                        startMs = voiceoverStartMs,
                        endMs = voiceoverStartMs + voiceoverDurationMs.coerceAtLeast(500L),
                        volume = 1.0f
                    )
                    onUpdateProject { it.copy(audioTracks = it.audioTracks + track) }
                    scope.launch { snackbarHostState.showSnackbar("Voiceover salvat pe timeline.") }
                }
            },
            onCancelVoiceover = {
                recorder.cancel()
                isRecordingVoiceover = false
            },
            onPickCubeLut = { pickLutLauncher.launch(arrayOf("*/*")) },
            onClearExportHistory = onClearExportHistory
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
            .clip(RoundedCornerShape(18.dp))
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(vertical = 8.dp, horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = if (isHighlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier.height(32.dp).fillMaxWidth(0.78f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (isHighlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isHighlighted) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun OverlayStatusBadge(icon: ImageVector, text: String) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f)) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
            Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
