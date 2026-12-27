package com.nelocut.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.media.MediaMetadataRetriever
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
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Delete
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
import androidx.compose.material.icons.rounded.PictureInPictureAlt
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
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
import com.nelocut.app.model.OverlayItem
import com.nelocut.app.model.OverlayMediaType
import com.nelocut.app.model.ReframeRatio
import com.nelocut.app.model.StickerItem
import com.nelocut.app.model.StickerKind
import com.nelocut.app.model.StudioTool
import com.nelocut.app.model.TextStyleType
import com.nelocut.app.model.TimelineClip
import com.nelocut.app.model.TimelineSelection
import com.nelocut.app.model.TransitionType
import com.nelocut.app.model.VideoProject
import com.nelocut.app.model.formatPreciseTime
import com.nelocut.app.ui.components.StudioToolBottomSheet
import com.nelocut.app.ui.components.TimelineEditorPanel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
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
    // v3.0 callbacks with safe defaults
    exportHistory: List<ExportHistoryEntry> = emptyList(),
    canUndo: Boolean = false,
    canRedo: Boolean = false,
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    onSplitAt: (Long) -> Boolean = { false },
    onDeleteClip: (String?) -> Boolean = { false },
    onAppendClip: (Uri, (Boolean) -> Unit) -> Unit = { _, done -> done(false) },
    onTrimClip: (String, Long, Long) -> Unit = { _, _, _ -> },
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
    var currentPositionMs by remember(project.id) { mutableLongStateOf(0L) }
    var timelineFrames by remember(project.id) { mutableStateOf<List<Bitmap>>(emptyList()) }
    var timelineSelection by remember(project.id) { mutableStateOf<TimelineSelection?>(null) }

    val effectiveClips = project.effectiveClips
    val totalTimelineDuration = remember(effectiveClips, durationMs, project.durationMs) {
        if (effectiveClips.isNotEmpty()) {
            effectiveClips.last().endMs.coerceAtLeast(1000L)
        } else {
            maxOf(durationMs, project.durationMs, 1000L)
        }
    }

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

    // ---- ActivityResult Launchers ----
    val pickOverlayLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri) ?: ""
            val isVideo = mime.startsWith("video/")
            val ov = OverlayItem(
                type = if (isVideo) OverlayMediaType.VIDEO else OverlayMediaType.IMAGE,
                title = if (isVideo) "Video PiP" else "Image Overlay",
                uriString = uri.toString(),
                startMs = currentPositionMs,
                endMs = (currentPositionMs + 5000L).coerceAtMost(totalTimelineDuration.coerceAtLeast(currentPositionMs + 1000L)),
                x = 0.5f,
                y = 0.35f,
                scale = 0.45f,
                opacity = 1.0f,
                cornerRadiusDp = 16f
            )
            onUpdateProject { it.copy(overlays = it.overlays + ov) }
            timelineSelection = TimelineSelection.Overlay(ov.id)
            scope.launch {
                snackbarHostState.showSnackbar("${ov.type.label} overlay added. Drag to move, pinch to resize.")
            }
        }
    }

    val appendClipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onAppendClip(uri) { ok ->
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (ok) "Clip added to the main timeline."
                        else "Could not add clip."
                    )
                }
            }
        }
    }

    val pickMusicLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val track = AudioTrackItem(
                kind = AudioTrackKind.MUSIC,
                title = uri.lastPathSegment?.substringAfterLast("/") ?: "Music",
                uriString = uri.toString(),
                startMs = 0L,
                endMs = totalTimelineDuration.coerceAtLeast(5000L),
                volume = 0.65f
            )
            onUpdateProject { it.copy(audioTracks = it.audioTracks + track) }
            scope.launch { snackbarHostState.showSnackbar("Music added to timeline.") }
        }
    }

    val pickSfxLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val track = AudioTrackItem(
                kind = AudioTrackKind.SFX,
                title = uri.lastPathSegment?.substringAfterLast("/") ?: "SFX",
                uriString = uri.toString(),
                startMs = currentPositionMs,
                endMs = (currentPositionMs + 4000L).coerceAtMost(totalTimelineDuration.coerceAtLeast(currentPositionMs + 1000L)),
                volume = 0.85f
            )
            onUpdateProject { it.copy(audioTracks = it.audioTracks + track) }
            scope.launch { snackbarHostState.showSnackbar("SFX added at playhead.") }
        }
    }

    val pickLogoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val wm = StickerItem(
                kind = StickerKind.IMAGE_LOGO,
                symbol = "LOGO",
                imageUri = uri.toString(),
                startMs = 0L,
                endMs = totalTimelineDuration.coerceAtLeast(60_000L),
                x = 0.84f,
                y = 0.14f,
                scale = 1.0f,
                opacity = 0.85f,
                isWatermark = true
            )
            onUpdateProject { it.copy(stickers = it.stickers + wm) }
            scope.launch { snackbarHostState.showSnackbar("Watermark / logo loaded.") }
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
                    scope.launch { snackbarHostState.showSnackbar("Imported ${cues.size} subtitle cues.") }
                } else {
                    scope.launch { snackbarHostState.showSnackbar("File does not contain valid subtitles.") }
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
            scope.launch { snackbarHostState.showSnackbar("Subtitles exported as .SRT.") }
        }
    }

    val exportVttLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/vtt")) { uri ->
        if (uri != null) {
            runCatching {
                val content = EffectsPipeline.SubtitleCodec.toVtt(project.subtitles)
                context.contentResolver.openOutputStream(uri)?.use { it.write(content.toByteArray()) }
            }
            scope.launch { snackbarHostState.showSnackbar("Subtitles exported as .VTT.") }
        }
    }

    val pickLutLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val info = EffectsPipeline.CubeLutParser.inspectUri(context, uri)
            val label = info?.title ?: (uri.lastPathSegment?.substringAfterLast("/") ?: "Custom LUT")
            onUpdateProject {
                it.copy(
                    colorAdjustments = it.colorAdjustments.copy(
                        lutPath = uri.toString(),
                        lutName = label
                    )
                )
            }
            scope.launch {
                val msg = if (info != null) "LUT loaded: ${info.title} (${info.size}³)" else "Selected .cube LUT: $label"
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
            scope.launch { snackbarHostState.showSnackbar("Could not start microphone recording.") }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startRecordingInternal()
        else scope.launch { snackbarHostState.showSnackbar("Microphone permission is required for Voiceover.") }
    }

    // ---- ExoPlayer Playlist Setup (Reflects Real Split, Delete & Appended Clips Live!) ----
    val exoPlayer = remember(project.id) {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = false
        }
    }

    val clipsSignature = remember(project.clips, project.videoUri) {
        project.effectiveClips.joinToString("|") {
            "${it.id}:${it.sourceUri ?: project.videoUri}:${it.sourceStartMs}-${it.sourceEndMs}:${it.isFreezeFrame}"
        }
    }

    LaunchedEffect(exoPlayer, clipsSignature) {
        val items = project.effectiveClips.map { clip ->
            val srcUri = Uri.parse(clip.sourceUri ?: project.videoUri)
            val startPos = clip.sourceStartMs.coerceAtLeast(0L)
            val endPos = if (clip.isFreezeFrame) {
                (clip.freezeAtSourceMs + 250L).coerceAtLeast(startPos + 200L)
            } else {
                clip.sourceEndMs.coerceAtLeast(startPos + 200L)
            }
            MediaItem.Builder()
                .setMediaId(clip.id)
                .setUri(srcUri)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(startPos)
                        .setEndPositionMs(endPos)
                        .build()
                )
                .build()
        }
        val wasPlaying = exoPlayer.isPlaying
        exoPlayer.setMediaItems(items, /* resetPosition = */ true)
        exoPlayer.prepare()
        if (wasPlaying) exoPlayer.play()
    }

    // Helper: seek ExoPlayer across multi-clip playlist using timelineMs
    val seekToTimelineMs: (Long) -> Unit = { targetMs ->
        val clamped = targetMs.coerceIn(0L, totalTimelineDuration)
        currentPositionMs = clamped
        val clips = project.effectiveClips
        val idx = clips.indexOfFirst { clamped in it.startMs..it.endMs }.takeIf { it >= 0 }
            ?: clips.lastIndex.coerceAtLeast(0)
        val clip = clips.getOrNull(idx)
        val localOffset = if (clip != null) {
            (clamped - clip.startMs).coerceIn(0L, clip.durationMs)
        } else 0L
        if (idx < exoPlayer.mediaItemCount) {
            exoPlayer.seekTo(idx, localOffset)
        }
    }

    // Helper to resolve instantaneous playback speed for any clip at playhead position
    val resolveSpeedAt: (Long) -> Float = { posMs ->
        val clips = project.effectiveClips
        val clip = clips.firstOrNull { posMs in it.startMs..it.endMs } ?: clips.firstOrNull()
        if (clip != null) {
            val dur = clip.durationMs.coerceAtLeast(1L)
            val t = ((posMs - clip.startMs).toFloat() / dur.toFloat()).coerceIn(0f, 1f)
            clip.speedRampPreset.speedAt(t, clip.speed).coerceIn(0.25f, 4.0f)
        } else {
            project.playbackSpeed.coerceIn(0.25f, 4.0f)
        }
    }

    // Sync pitch-preserving per-clip speed & volume live
    LaunchedEffect(
        exoPlayer,
        project.clips,
        project.playbackSpeed,
        project.selectedClipId,
        currentPositionMs,
        isMuted,
        project.audioMastering.originalVolume,
        project.audioMastering.originalMuted
    ) {
        val targetSpeed = resolveSpeedAt(currentPositionMs)
        if (kotlin.math.abs(exoPlayer.playbackParameters.speed - targetSpeed) > 0.01f) {
            exoPlayer.playbackParameters = PlaybackParameters(targetSpeed, 1.0f)
        }
        val vol = if (isMuted || project.audioMastering.originalMuted) 0f else project.audioMastering.originalVolume.coerceIn(0f, 1f)
        exoPlayer.volume = vol
    }

    LaunchedEffect(project.videoUri, durationMs) {
        if (durationMs > 0L && timelineFrames.isEmpty()) {
            timelineFrames = VideoMetadataHelper.extractTimelineFrames(
                context = context,
                uriString = project.videoUri,
                durationMs = durationMs,
                frameCount = 10
            )
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY && exoPlayer.duration > 0L && project.clips.isEmpty()) {
                    durationMs = exoPlayer.duration
                }
                if (playbackState == Player.STATE_ENDED && loopTrim) {
                    seekToTimelineMs(0L)
                    exoPlayer.play()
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

    // Track playhead timeline position from ExoPlayer playlist index + item position
    LaunchedEffect(exoPlayer, project.clips, project.cleanCutEnabled, project.keepSegments, loopTrim) {
        while (true) {
            if (exoPlayer.isPlaying) {
                val clips = project.effectiveClips
                val itemIdx = exoPlayer.currentMediaItemIndex.coerceIn(0, (clips.size - 1).coerceAtLeast(0))
                val activeClip = clips.getOrNull(itemIdx)
                val pos = if (activeClip != null) {
                    (activeClip.startMs + exoPlayer.currentPosition.coerceAtLeast(0L))
                        .coerceIn(0L, totalTimelineDuration)
                } else {
                    exoPlayer.currentPosition.coerceAtLeast(0L)
                }
                currentPositionMs = pos

                // Dynamically update ExoPlayer speed when crossing between segments
                if (activeClip != null) {
                    val clipDur = activeClip.durationMs.coerceAtLeast(1L)
                    val normT = ((pos - activeClip.startMs).toFloat() / clipDur.toFloat()).coerceIn(0f, 1f)
                    val targetSpd = activeClip.speedRampPreset.speedAt(normT, activeClip.speed).coerceIn(0.25f, 4.0f)
                    if (kotlin.math.abs(exoPlayer.playbackParameters.speed - targetSpd) > 0.01f) {
                        exoPlayer.playbackParameters = PlaybackParameters(targetSpd, 1.0f)
                    }
                }

                if (project.cleanCutEnabled && project.keepSegments.isNotEmpty()) {
                    val inKeep = project.keepSegments.any { pos in it.startMs..it.endMs }
                    if (!inKeep) {
                        val nextKeep = project.keepSegments.firstOrNull { it.startMs > pos }
                        if (nextKeep != null) {
                            seekToTimelineMs(nextKeep.startMs)
                        } else if (loopTrim) {
                            seekToTimelineMs(project.keepSegments.first().startMs)
                        } else {
                            exoPlayer.pause()
                        }
                    }
                }
            }
            delay(40L)
        }
    }

    val togglePlay: () -> Unit = {
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            if (currentPositionMs >= totalTimelineDuration - 150L) {
                seekToTimelineMs(0L)
            }
            exoPlayer.play()
        }
    }

    val performDeleteSelected: () -> Unit = {
        val sel = timelineSelection ?: project.selectedClipId?.let { TimelineSelection.MainClip(it) }
        when (sel) {
            is TimelineSelection.MainClip -> {
                val ok = onDeleteClip(sel.id)
                if (ok) {
                    timelineSelection = null
                    seekToTimelineMs(0L)
                    scope.launch { snackbarHostState.showSnackbar("Clip segment deleted.") }
                } else {
                    scope.launch { snackbarHostState.showSnackbar("Split the clip first — at least one segment must remain.") }
                }
            }
            is TimelineSelection.Overlay -> {
                onUpdateProject { p -> p.copy(overlays = p.overlays.filterNot { it.id == sel.id }) }
                timelineSelection = null
                scope.launch { snackbarHostState.showSnackbar("Overlay removed.") }
            }
            is TimelineSelection.Audio -> {
                onUpdateProject { p -> p.copy(audioTracks = p.audioTracks.filterNot { it.id == sel.id }) }
                timelineSelection = null
                scope.launch { snackbarHostState.showSnackbar("Audio track removed.") }
            }
            is TimelineSelection.Text -> {
                onUpdateProject { p -> p.copy(textOverlays = p.textOverlays.filterNot { it.id == sel.id }) }
                timelineSelection = null
                scope.launch { snackbarHostState.showSnackbar("Text removed.") }
            }
            is TimelineSelection.Sticker -> {
                onUpdateProject { p -> p.copy(stickers = p.stickers.filterNot { it.id == sel.id }) }
                timelineSelection = null
                scope.launch { snackbarHostState.showSnackbar("Sticker removed.") }
            }
            null -> {
                scope.launch { snackbarHostState.showSnackbar("Tap an item on the timeline to select and delete it.") }
            }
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
        if (project.autoBlurEnabled && project.faceTrackFrames.isNotEmpty() &&
            project.blurMode != "Manual zones"
        ) {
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
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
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
        },
        bottomBar = {
            // Persistent Bottom: Horizontal Scrollable Google Material You Studio Tool Dock
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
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
                        Triple(StudioTool.AI_DIRECTOR, Icons.Rounded.AutoAwesome, activeTool == StudioTool.AI_DIRECTOR),
                        Triple(StudioTool.SPLIT, Icons.Rounded.CallSplit, project.clips.size > 1),
                        Triple(StudioTool.DELETE, Icons.Rounded.Delete, false),
                        Triple(StudioTool.OVERLAY, Icons.Rounded.PictureInPictureAlt, project.overlays.isNotEmpty() || activeTool == StudioTool.OVERLAY),
                        Triple(StudioTool.SPEED, Icons.Rounded.Speed, effectiveClips.any { kotlin.math.abs(it.speed - 1f) > 0.02f } || activeTool == StudioTool.SPEED),
                        Triple(StudioTool.AUDIO, Icons.Rounded.MusicNote, project.audioTracks.isNotEmpty()),
                        Triple(StudioTool.TEXT, Icons.Rounded.TextFields, project.textOverlays.isNotEmpty()),
                        Triple(StudioTool.STICKERS, Icons.Rounded.EmojiEmotions, project.stickers.isNotEmpty()),
                        Triple(StudioTool.CLEAN_CUT, Icons.Rounded.ContentCut, project.cleanCutEnabled || activeTool == StudioTool.CLEAN_CUT),
                        Triple(StudioTool.AUTO_BLUR, Icons.Rounded.BlurOn, project.autoBlurEnabled || activeTool == StudioTool.AUTO_BLUR),
                        Triple(StudioTool.AUTO_REFRAME, Icons.Rounded.Crop, project.reframeRatio != ReframeRatio.ORIGINAL || activeTool == StudioTool.AUTO_REFRAME),
                        Triple(StudioTool.ADJUST, Icons.Rounded.Palette, project.colorAdjustments.hasActiveAdjustments),
                        Triple(StudioTool.EXPORT_MB, Icons.Rounded.Compress, activeTool == StudioTool.EXPORT_MB),
                        Triple(StudioTool.TRANSFORM, Icons.Rounded.Transform, project.rotationDeg != 0 || project.flipHorizontal || project.flipVertical),
                        Triple(StudioTool.FREEZE, Icons.Rounded.AcUnit, activeTool == StudioTool.FREEZE),
                        Triple(StudioTool.REVERSE, Icons.Rounded.FastRewind, effectiveClips.any { it.isReversed }),
                        Triple(StudioTool.KEYFRAMES, Icons.Rounded.Diamond, effectiveClips.any { it.keyframes.isNotEmpty() }),
                        Triple(StudioTool.TRANSITIONS, Icons.Rounded.SwapHoriz, activeTool == StudioTool.TRANSITIONS),
                        Triple(StudioTool.SUBTITLES, Icons.Rounded.ClosedCaption, project.subtitles.isNotEmpty()),
                        Triple(StudioTool.VOICEOVER, Icons.Rounded.Mic, isRecordingVoiceover || activeTool == StudioTool.VOICEOVER),
                        Triple(StudioTool.AUDIO_CLEAN, Icons.Rounded.NoiseAware, project.audioMastering.voiceBoost),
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
                                                if (ok) "Clip split at ${formatPreciseTime(currentPositionMs)}."
                                                else "Move the playhead inside a clip to split it."
                                            )
                                        }
                                    }
                                    StudioTool.DELETE -> performDeleteSelected()
                                    StudioTool.REVERSE -> {
                                        val rev = onToggleReverseClip(project.selectedClipId)
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (rev) "Segment marked Reverse."
                                                else "Reverse disabled for segment."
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
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 12.dp)
        ) {
            val minPlayerHeight = maxHeight * 0.4f
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Top: Rounded Media3 ExoPlayer Preview Container (min 40% height)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .heightIn(min = minPlayerHeight),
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
                            Text("Video cannot be played", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text("File permission may have expired. Re-import the clip from your gallery.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        val previewRatio = project.reframeRatio.ratio
                        val frameModifier = if (previewRatio != null) {
                            Modifier
                                .padding(10.dp)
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
                                project.reframeTracking != "Center" &&
                                project.faceTrackFrames.isNotEmpty()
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
                                            "Pixelated" -> {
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
                                            "Discreet" -> drawOval(discreetColor.copy(alpha = alphaFactor * 0.85f), Offset(left, top), Size(width, height))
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

                            // Live Interactive Overlay / PiP Layer (Drag to move + Pinch to zoom!)
                            project.overlays.filter { currentPositionMs in it.startMs..it.endMs }.forEach { ov ->
                                var previewBmp by remember(ov.uriString, ov.type) { mutableStateOf<Bitmap?>(null) }
                                LaunchedEffect(ov.uriString, ov.type, if (ov.type == OverlayMediaType.VIDEO) currentPositionMs / 250L else 0L) {
                                    previewBmp = withContext(Dispatchers.IO) {
                                        runCatching {
                                            when (ov.type) {
                                                OverlayMediaType.IMAGE -> {
                                                    if (ov.uriString.startsWith("/")) {
                                                        BitmapFactory.decodeFile(ov.uriString)
                                                    } else {
                                                        context.contentResolver.openInputStream(Uri.parse(ov.uriString))?.use {
                                                            BitmapFactory.decodeStream(it)
                                                        }
                                                    }
                                                }
                                                OverlayMediaType.VIDEO -> {
                                                    val retriever = MediaMetadataRetriever()
                                                    try {
                                                        retriever.setDataSource(context, Uri.parse(ov.uriString))
                                                        val localMs = (currentPositionMs - ov.startMs).coerceAtLeast(0L)
                                                        retriever.getFrameAtTime(localMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                                                    } finally {
                                                        runCatching { retriever.release() }
                                                    }
                                                }
                                            }
                                        }.getOrNull()
                                    }
                                }

                                val isOvSelected = timelineSelection is TimelineSelection.Overlay &&
                                    (timelineSelection as TimelineSelection.Overlay).id == ov.id
                                val boxSizeDp = with(density) { (minOf(containerWidthPx, containerHeightPx) * ov.scale.coerceIn(0.18f, 1.2f)).toDp() }

                                Box(
                                    modifier = Modifier
                                        .offset {
                                            IntOffset(
                                                ((ov.x - 0.5f) * containerWidthPx).roundToInt(),
                                                ((ov.y - 0.5f) * containerHeightPx).roundToInt()
                                            )
                                        }
                                        .size(boxSizeDp)
                                        .graphicsLayer {
                                            alpha = ov.opacity.coerceIn(0.1f, 1f)
                                            rotationZ = ov.rotationDeg
                                        }
                                        .clip(RoundedCornerShape(ov.cornerRadiusDp.dp))
                                        .then(
                                            if (isOvSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(ov.cornerRadiusDp.dp))
                                            else Modifier
                                        )
                                        .clickable { timelineSelection = TimelineSelection.Overlay(ov.id) }
                                        .pointerInput(ov.id, containerWidthPx, containerHeightPx) {
                                            detectTransformGestures { _, pan, zoom, rotation ->
                                                onUpdateProject { p ->
                                                    p.copy(
                                                        overlays = p.overlays.map { item ->
                                                            if (item.id == ov.id) {
                                                                item.copy(
                                                                    x = (item.x + pan.x / containerWidthPx.coerceAtLeast(1f)).coerceIn(0.08f, 0.92f),
                                                                    y = (item.y + pan.y / containerHeightPx.coerceAtLeast(1f)).coerceIn(0.08f, 0.92f),
                                                                    scale = (item.scale * zoom).coerceIn(0.18f, 1.2f),
                                                                    rotationDeg = item.rotationDeg + rotation
                                                                )
                                                            } else item
                                                        }
                                                    )
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    val bmp = previewBmp
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = ov.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Surface(
                                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                                            }
                                        }
                                    }
                                    if (isOvSelected) {
                                        Surface(
                                            onClick = {
                                                onUpdateProject { p -> p.copy(overlays = p.overlays.filterNot { it.id == ov.id }) }
                                                timelineSelection = null
                                            },
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.errorContainer,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(26.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Remove overlay",
                                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Live animated transition preview between split segments
                            if (effectiveClips.size > 1) {
                                val activeTransition = remember(effectiveClips, currentPositionMs) {
                                    var found: Triple<TransitionType, Float, Float>? = null
                                    for (i in 0 until effectiveClips.lastIndex) {
                                        val c = effectiveClips[i]
                                        if (c.transitionAfter == TransitionType.CUT) continue
                                        val half = (c.transitionDurationMs / 2L).coerceIn(100L, 900L)
                                        val dist = kotlin.math.abs(currentPositionMs - c.endMs)
                                        if (dist <= half) {
                                            val intensity = (1f - dist.toFloat() / half.toFloat()).coerceIn(0f, 1f)
                                            val progress = ((currentPositionMs - (c.endMs - half)).toFloat() / (half * 2f).toFloat()).coerceIn(0f, 1f)
                                            found = Triple(c.transitionAfter, intensity, progress)
                                            break
                                        }
                                    }
                                    found
                                }
                                if (activeTransition != null) {
                                    val (tType, intensity, progress) = activeTransition
                                    val scrimColor = when (tType) {
                                        TransitionType.FLASH -> MaterialTheme.colorScheme.surfaceContainerLowest
                                        TransitionType.WHIP -> MaterialTheme.colorScheme.primaryContainer
                                        TransitionType.CROSSFADE,
                                        TransitionType.DIP_COLOR,
                                        TransitionType.SLIDE_LEFT,
                                        TransitionType.SLIDE_RIGHT,
                                        TransitionType.WIPE,
                                        TransitionType.ZOOM_IN,
                                        TransitionType.ZOOM,
                                        TransitionType.CUT -> MaterialTheme.colorScheme.surfaceContainerLowest
                                    }
                                    val effectiveAlpha = when (tType) {
                                        TransitionType.FLASH -> (intensity * intensity * 0.92f).coerceIn(0f, 0.95f)
                                        TransitionType.CROSSFADE -> (intensity * 0.85f).coerceIn(0f, 0.9f)
                                        TransitionType.DIP_COLOR -> (intensity * 0.92f).coerceIn(0f, 0.95f)
                                        TransitionType.WHIP -> (intensity * 0.72f).coerceIn(0f, 0.8f)
                                        TransitionType.SLIDE_LEFT,
                                        TransitionType.SLIDE_RIGHT,
                                        TransitionType.WIPE -> (intensity * 0.65f).coerceIn(0f, 0.75f)
                                        TransitionType.ZOOM_IN,
                                        TransitionType.ZOOM -> (intensity * 0.45f).coerceIn(0f, 0.55f)
                                        TransitionType.CUT -> 0f
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                alpha = effectiveAlpha
                                                when (tType) {
                                                    TransitionType.SLIDE_LEFT -> translationX = (0.5f - progress) * containerWidthPx * 0.65f
                                                    TransitionType.SLIDE_RIGHT -> translationX = (progress - 0.5f) * containerWidthPx * 0.65f
                                                    TransitionType.WHIP -> translationX = (0.5f - progress) * containerWidthPx
                                                    TransitionType.ZOOM_IN, TransitionType.ZOOM -> {
                                                        val s = 1f + intensity * 0.25f
                                                        scaleX = s
                                                        scaleY = s
                                                    }
                                                    else -> Unit
                                                }
                                            }
                                            .background(scrimColor)
                                    )
                                }
                            }

                            // Live Draggable Text Overlays (with cached online font support!)
                            project.textOverlays.filter { currentPositionMs in it.startMs..it.endMs }.forEach { item ->
                                val customFontFamily = remember(item.fontPath) {
                                    item.fontPath?.let { path ->
                                        runCatching {
                                            val f = File(path)
                                            if (f.exists()) FontFamily(Typeface.createFromFile(f)) else null
                                        }.getOrNull()
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .offset {
                                            IntOffset(
                                                ((item.x - 0.5f) * containerWidthPx).roundToInt(),
                                                ((item.y - 0.5f) * containerHeightPx).roundToInt()
                                            )
                                        }
                                        .clickable { timelineSelection = TimelineSelection.Text(item.id) }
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
                                            fontFamily = customFontFamily ?: when (item.fontFamily) {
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

                            // Live Stickers / Watermark preview (supports cached online PNG stickers!)
                            project.stickers.filter { it.isWatermark || currentPositionMs in it.startMs..it.endMs }.forEach { st ->
                                var stBmp by remember(st.imageUri) { mutableStateOf<Bitmap?>(null) }
                                LaunchedEffect(st.imageUri) {
                                    val uriStr = st.imageUri
                                    if (!uriStr.isNullOrBlank()) {
                                        stBmp = withContext(Dispatchers.IO) {
                                            runCatching {
                                                if (uriStr.startsWith("/")) BitmapFactory.decodeFile(uriStr)
                                                else context.contentResolver.openInputStream(Uri.parse(uriStr))?.use {
                                                    BitmapFactory.decodeStream(it)
                                                }
                                            }.getOrNull()
                                        }
                                    }
                                }

                                val isStickerSelected = timelineSelection is TimelineSelection.Sticker &&
                                    (timelineSelection as TimelineSelection.Sticker).id == st.id
                                Box(
                                    modifier = Modifier
                                        .offset {
                                            IntOffset(
                                                ((st.x - 0.5f) * containerWidthPx).roundToInt(),
                                                ((st.y - 0.5f) * containerHeightPx).roundToInt()
                                            )
                                        }
                                        .then(
                                            if (isStickerSelected) Modifier.border(
                                                1.5.dp,
                                                MaterialTheme.colorScheme.primary,
                                                RoundedCornerShape(10.dp)
                                            ) else Modifier
                                        )
                                        .clickable { timelineSelection = TimelineSelection.Sticker(st.id) }
                                        .pointerInput(st.id, containerWidthPx, containerHeightPx) {
                                            detectTransformGestures { _, pan, zoom, _ ->
                                                onUpdateProject { p ->
                                                    p.copy(
                                                        stickers = p.stickers.map { item ->
                                                            if (item.id == st.id) {
                                                                item.copy(
                                                                    x = (item.x + pan.x / containerWidthPx.coerceAtLeast(1f)).coerceIn(0.06f, 0.94f),
                                                                    y = (item.y + pan.y / containerHeightPx.coerceAtLeast(1f)).coerceIn(0.06f, 0.94f),
                                                                    scale = (item.scale * zoom).coerceIn(0.4f, 4.0f)
                                                                )
                                                            } else item
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                ) {
                                    val bmp = stBmp
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = st.symbol,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .size((42f * st.scale).dp)
                                                .graphicsLayer { alpha = st.opacity }
                                        )
                                    } else {
                                        Text(
                                            text = if (st.isWatermark) "LOGO" else st.symbol,
                                            fontSize = (18f * st.scale).sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = st.opacity)
                                        )
                                    }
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
                                modifier = Modifier.size(60.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(34.dp))
                                }
                            }
                        }

                        // Top overlay pills showing active non-destructive effects
                        Row(
                            modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                            if (project.overlays.isNotEmpty()) {
                                OverlayStatusBadge(Icons.Rounded.PictureInPictureAlt, "${project.overlays.size} PiP")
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
                            modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp).size(38.dp)
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = if (isMuted) "Unmute" else "Mute",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Bottom of central content: CapCut-style Multi-Track Visual Timeline (fixed compact height)
            TimelineEditorPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp),
                frames = timelineFrames,
                durationMs = totalTimelineDuration,
                currentPositionMs = currentPositionMs,
                trimStartMs = project.trimStartMs,
                trimEndMs = totalTimelineDuration,
                silenceSegments = project.silenceSegments,
                cleanCutEnabled = project.cleanCutEnabled,
                isPlaying = isPlaying,
                loopTrim = loopTrim,
                onSeek = seekToTimelineMs,
                onTrimChanged = { startMs, endMs ->
                    onUpdateProject { it.copy(trimStartMs = startMs, trimEndMs = endMs) }
                },
                onTogglePlay = togglePlay,
                onSkipBy = { deltaMs -> seekToTimelineMs(currentPositionMs + deltaMs) },
                onResetTrim = {
                    onUpdateProject { it.copy(trimStartMs = 0L, trimEndMs = totalTimelineDuration) }
                    seekToTimelineMs(0L)
                },
                onToggleLoop = { loopTrim = !loopTrim },
                clips = effectiveClips,
                selectedClipId = project.selectedClipId,
                markers = project.markers,
                overlays = project.overlays,
                textOverlays = project.textOverlays,
                subtitles = project.subtitles,
                stickers = project.stickers,
                audioTracks = project.audioTracks,
                selection = timelineSelection,
                canUndo = canUndo,
                canRedo = canRedo,
                onSelectItem = { timelineSelection = it },
                onSelectClip = { clipId ->
                    onUpdateProject { it.copy(selectedClipId = clipId) }
                    timelineSelection = TimelineSelection.MainClip(clipId)
                },
                onUndo = onUndo,
                onRedo = onRedo,
                onAddMarker = { pos ->
                    onAddMarker(pos, "Marker")
                    scope.launch { snackbarHostState.showSnackbar("Marker added at ${formatPreciseTime(pos)}.") }
                },
                onSplitAtPlayhead = {
                    val ok = onSplitAt(currentPositionMs)
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (ok) "Clip split at ${formatPreciseTime(currentPositionMs)}."
                            else "Move the playhead inside a clip to split it."
                        )
                    }
                },
                onDeleteSelected = performDeleteSelected,
                onAppendClipClick = {
                    appendClipLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                    )
                },
                onOpenTransitions = { clipId ->
                    onUpdateProject { it.copy(selectedClipId = clipId) }
                    activeTool = StudioTool.TRANSITIONS
                },
                onTrimClip = onTrimClip,
                onTrimOverlay = { id, newStart, newEnd ->
                    onUpdateProject { p ->
                        p.copy(overlays = p.overlays.map { if (it.id == id) it.copy(startMs = newStart, endMs = newEnd) else it })
                    }
                },
                onTrimAudio = { id, newStart, newEnd ->
                    onUpdateProject { p ->
                        p.copy(audioTracks = p.audioTracks.map { if (it.id == id) it.copy(startMs = newStart, endMs = newEnd) else it })
                    }
                },
                onTrimText = { id, newStart, newEnd ->
                    onUpdateProject { p ->
                        p.copy(textOverlays = p.textOverlays.map { if (it.id == id) it.copy(startMs = newStart, endMs = newEnd) else it })
                    }
                },
                onTrimSticker = { id, newStart, newEnd ->
                    onUpdateProject { p ->
                        p.copy(stickers = p.stickers.map { if (it.id == id) it.copy(startMs = newStart, endMs = newEnd) else it })
                    }
                }
            )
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
                scope.launch { snackbarHostState.showSnackbar(if (ok) "Freeze frame inserted (${durMs / 1000}s)." else "Could not insert freeze frame.") }
            },
            onAddKeyframe = { prop, value, interp ->
                onAddKeyframe(project.selectedClipId, currentPositionMs, prop, value, interp)
                scope.launch { snackbarHostState.showSnackbar("${prop.label} keyframe added.") }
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
                    scope.launch { snackbarHostState.showSnackbar("Voiceover saved to Audio track.") }
                }
            },
            onCancelVoiceover = {
                recorder.cancel()
                isRecordingVoiceover = false
            },
            onPickCubeLut = { pickLutLauncher.launch(arrayOf("*/*")) },
            onPickOverlayMedia = {
                pickOverlayLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                )
            },
            onClearExportHistory = onClearExportHistory,
            canUndo = canUndo,
            onUndo = onUndo,
            onPreviewTransitionCut = { posMs ->
                seekToTimelineMs(posMs)
                exoPlayer.play()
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
