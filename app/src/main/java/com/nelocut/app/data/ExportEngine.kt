package com.nelocut.app.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.OverlaySettings
import androidx.media3.common.audio.SpeedProvider
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.FrameDropEffect
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.effect.TextureOverlay
import androidx.media3.transformer.AudioEncoderSettings
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.google.common.collect.ImmutableList
import com.nelocut.app.model.ExportBitrateCalculator
import com.nelocut.app.model.ExportPreset
import com.nelocut.app.model.FaceTrackFrame
import com.nelocut.app.model.VideoProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

sealed class ExportStatus {
    data object Idle : ExportStatus()
    data class Running(val progress: Float, val phaseLabel: String) : ExportStatus()
    data class Success(val savedUri: Uri?, val finalSizeBytes: Long, val metadataStripped: Boolean) : ExportStatus()
    data class Error(val message: String) : ExportStatus()
}

/**
 * Offline Media3 Transformer export pipeline with:
 * - Exact target MB bitrate calculation (with 5% safety margin)
 * - H.264 / H.265 (HEVC) encoding & Anti-Bloat presets
 * - Clean Cut jump-cut segment concatenation
 * - ML Kit Face Auto-Blur overlay redaction
 * - ML Kit Auto-Reframe dynamic horizontal subject tracking
 * - Clean Export metadata stripping via lossless MediaExtractor/MediaMuxer remux
 * - Gallery saving via MediaStore (Movies/NeloCut)
 */
@OptIn(UnstableApi::class)
object ExportEngine {

    private const val PROGRESS_POLL_MS = 180L
    private const val REMUX_BUFFER_SIZE = 1024 * 1024

    suspend fun exportProject(
        context: Context,
        project: VideoProject,
        onProgress: (Float, String) -> Unit
    ): ExportStatus.Success {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeTitle = project.title
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
            .take(36)
            .ifBlank { "nelo_clip" }
        val rawOutputFile = File(exportDir, "${safeTitle}_${System.currentTimeMillis()}_raw.mp4")
        val cleanOutputFile = File(exportDir, "${safeTitle}_${System.currentTimeMillis()}_clean.mp4")

        try {
            val exportDurationMs = project.trimmedDurationMs.coerceAtLeast(1000L)
            val audioBitrateKbps = when (project.exportPreset) {
                ExportPreset.WHATSAPP_STATUS -> 96
                ExportPreset.ARCHIVE_HEVC -> project.exportAudioBitrateKbps.coerceIn(96, 192)
                ExportPreset.INSTAGRAM_REELS -> maxOf(160, project.exportAudioBitrateKbps)
                ExportPreset.CUSTOM_MB -> if (project.exportTargetMb <= 10) 96 else project.exportAudioBitrateKbps.coerceIn(64, 256)
            }

            val bitrateEstimate = ExportBitrateCalculator.calculate(
                targetMb = project.exportTargetMb,
                durationMs = exportDurationMs,
                audioBitrateKbps = audioBitrateKbps
            )

            val videoMimeType = if (project.exportCodec == "H.265" || project.exportPreset == ExportPreset.ARCHIVE_HEVC) {
                MimeTypes.VIDEO_H265
            } else {
                MimeTypes.VIDEO_H264
            }

            onProgress(0.02f, "Preparing video export…")

            // Run Media3 Transformer on Main Looper as required by Media3 API contract
            runTransformerOnMain(
                context = context,
                project = project,
                outputFile = rawOutputFile,
                videoMimeType = videoMimeType,
                videoBitrateBps = bitrateEstimate.videoBitrateBps,
                audioBitrateBps = bitrateEstimate.audioBitrateKbps * 1000,
                onTransformProgress = { fraction ->
                    val scaled = if (project.exportStripMetadata) fraction * 0.85f else fraction * 0.94f
                    onProgress(scaled.coerceIn(0.02f, 0.94f), "Rendering video…")
                }
            )

            val finalFile = if (project.exportStripMetadata) {
                onProgress(0.88f, "Stripping EXIF / GPS / device metadata…")
                val stripped = stripMp4Metadata(rawOutputFile, cleanOutputFile)
                if (stripped) cleanOutputFile else rawOutputFile
            } else {
                rawOutputFile
            }

            onProgress(0.95f, "Saving to gallery…")
            val displayName = "${safeTitle}_nelocut_${System.currentTimeMillis()}.mp4"
            val savedUri = saveToGallery(context, finalFile, displayName)
            val finalSize = finalFile.length().coerceAtLeast(0L)

            onProgress(1f, "Complete")
            return ExportStatus.Success(
                savedUri = savedUri,
                finalSizeBytes = finalSize,
                metadataStripped = project.exportStripMetadata && finalFile == cleanOutputFile
            )
        } finally {
            runCatching { rawOutputFile.delete() }
            runCatching { cleanOutputFile.delete() }
        }
    }

    private suspend fun runTransformerOnMain(
        context: Context,
        project: VideoProject,
        outputFile: File,
        videoMimeType: String,
        videoBitrateBps: Int,
        audioBitrateBps: Int,
        onTransformProgress: (Float) -> Unit
    ) = withContext(Dispatchers.Main) {
        val videoEffects = buildVideoEffects(context, project)
        val audioProcessors = EffectsPipeline.buildAudioProcessors(project)
        val effects = Effects(audioProcessors, videoEffects)

        val sequenceBuilder = EditedMediaItemSequence.Builder()
        val sourceUri = Uri.parse(project.videoUri)

        if (project.clips.isNotEmpty() && !project.cleanCutEnabled) {
            project.clips.forEach { clip ->
                val clipUri = Uri.parse(clip.sourceUri ?: project.videoUri)
                if (clip.isFreezeFrame) {
                    val freezeAt = clip.freezeAtSourceMs.coerceAtLeast(0L)
                    val freezeClipConfig = MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(freezeAt)
                        .setEndPositionMs((freezeAt + 250L).coerceAtMost(project.durationMs.coerceAtLeast(freezeAt + 250L)))
                        .build()
                    val freezeMediaItem = MediaItem.Builder()
                        .setUri(clipUri)
                        .setClippingConfiguration(freezeClipConfig)
                        .build()
                    sequenceBuilder.addItem(
                        EditedMediaItem.Builder(freezeMediaItem)
                            .setEffects(Effects(emptyList(), videoEffects))
                            .setRemoveAudio(true)
                            .build()
                    )
                } else {
                    val clipStart = clip.sourceStartMs.coerceAtLeast(0L)
                    val clipEnd = clip.sourceEndMs.coerceAtLeast(clipStart + 100L)
                    val clippingConfig = MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clipStart)
                        .setEndPositionMs(clipEnd)
                        .build()
                    val mediaItem = MediaItem.Builder()
                        .setUri(clipUri)
                        .setClippingConfiguration(clippingConfig)
                        .build()
                    val clipSpeed = clip.speed.coerceIn(0.25f, 4.0f)
                    val speedPair = if (kotlin.math.abs(clipSpeed - 1.0f) > 0.02f) {
                        runCatching {
                            val provider = object : SpeedProvider {
                                override fun getSpeed(timeUs: Long): Float = clipSpeed
                                override fun getNextSpeedChangeTimeUs(timeUs: Long): Long = C.TIME_UNSET
                            }
                            Effects.createExperimentalSpeedChangingEffect(provider)
                        }.getOrNull()
                    } else null

                    val clipVideoFx = buildList {
                        EffectsPipeline.buildTransformMatrixEffect(project, clip)?.let { add(it) }
                        speedPair?.second?.let { add(it) }
                        addAll(videoEffects)
                    }
                    val clipAudioFx = buildList {
                        addAll(
                            EffectsPipeline.buildAudioProcessors(
                                project = project,
                                clipSpeed = clipSpeed,
                                durationMs = clip.durationMs,
                                includeSpeedAudioProcessor = speedPair == null
                            )
                        )
                        speedPair?.first?.let { add(it) }
                    }
                    sequenceBuilder.addItem(
                        EditedMediaItem.Builder(mediaItem)
                            .setEffects(Effects(clipAudioFx, clipVideoFx))
                            .setRemoveAudio(project.audioMastering.originalMuted)
                            .build()
                    )
                }
            }
        } else {
            val segments = project.activeExportSegments
            segments.forEach { seg ->
                val clippingConfig = MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(seg.startMs.coerceAtLeast(0L))
                    .setEndPositionMs(seg.endMs.coerceAtLeast(seg.startMs + 100L))
                    .build()
                val mediaItem = MediaItem.Builder()
                    .setUri(sourceUri)
                    .setClippingConfiguration(clippingConfig)
                    .build()
                val editedItem = EditedMediaItem.Builder(mediaItem)
                    .setEffects(effects)
                    .setRemoveAudio(project.audioMastering.originalMuted)
                    .build()
                sequenceBuilder.addItem(editedItem)
            }
        }

        val allSequences = mutableListOf(sequenceBuilder.build())

        // Mix additional offline audio tracks (Music, Voiceover, SFX) when accessible
        project.audioTracks.filter { !it.isMuted && it.uriString.isNotBlank() }.forEach { track ->
            runCatching {
                val trackUri = Uri.parse(track.uriString)
                val trackItem = MediaItem.Builder().setUri(trackUri).build()
                val trackAudioFx = EffectsPipeline.buildAudioProcessors(
                    project = project.copy(
                        audioMastering = project.audioMastering.copy(
                            originalVolume = track.volume,
                            originalMuted = track.isMuted,
                            originalFadeInSec = track.fadeInSec,
                            originalFadeOutSec = track.fadeOutSec
                        )
                    ),
                    clipSpeed = 1f,
                    durationMs = (track.endMs - track.startMs).coerceAtLeast(500L)
                )
                val trackEdited = EditedMediaItem.Builder(trackItem)
                    .setRemoveVideo(true)
                    .setEffects(Effects(trackAudioFx, emptyList()))
                    .build()
                allSequences.add(EditedMediaItemSequence.Builder().addItem(trackEdited).build())
            }
        }

        val composition = Composition.Builder(ImmutableList.copyOf(allSequences)).build()

        val encoderFactory = DefaultEncoderFactory.Builder(context)
            .setRequestedVideoEncoderSettings(
                VideoEncoderSettings.Builder()
                    .setBitrate(videoBitrateBps)
                    .setBitrateMode(MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_VBR)
                    .build()
            )
            .setRequestedAudioEncoderSettings(
                AudioEncoderSettings.Builder()
                    .setBitrate(audioBitrateBps)
                    .build()
            )
            .build()

        val transformer = Transformer.Builder(context)
            .setVideoMimeType(videoMimeType)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .setEncoderFactory(encoderFactory)
            .build()

        var isRunning = true
        val progressHolder = ProgressHolder()

        kotlinx.coroutines.coroutineScope {
            val pollJob = launch {
                while (isRunning) {
                    val state = transformer.getProgress(progressHolder)
                    if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                        onTransformProgress((progressHolder.progress / 100f).coerceIn(0f, 1f))
                    }
                    delay(PROGRESS_POLL_MS)
                }
            }

            try {
                suspendCancellableCoroutine<Unit> { continuation ->
                    val listener = object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            isRunning = false
                            if (continuation.isActive) continuation.resume(Unit)
                        }

                        override fun onError(
                            composition: Composition,
                            exportResult: ExportResult,
                            exportException: ExportException
                        ) {
                            isRunning = false
                            if (continuation.isActive) continuation.resumeWithException(exportException)
                        }
                    }

                    transformer.addListener(listener)
                    transformer.start(composition, outputFile.absolutePath)

                    continuation.invokeOnCancellation {
                        isRunning = false
                        runCatching { transformer.cancel() }
                    }
                }
            } finally {
                isRunning = false
                pollJob.cancel()
            }
        }
    }

    private fun buildVideoEffects(context: Context, project: VideoProject): List<Effect> {
        val effects = mutableListOf<Effect>()
        val sourceW = project.width.coerceAtLeast(320)
        val sourceH = project.height.coerceAtLeast(240)

        // Optional FPS cap for Anti-Bloat presets (e.g., WhatsApp Status 24/30fps)
        val targetFps = project.exportTargetFps
        if (targetFps != null && targetFps in 24..30) {
            runCatching {
                effects.add(FrameDropEffect.createDefaultFrameDropEffect(targetFps.toFloat()))
            }
        }

        // Dynamic Auto-Reframe horizontal subject pan (16:9 -> 9:16 using ML Kit face keyframes)
        val targetRatio = project.reframeRatio.ratio
        if (targetRatio != null && project.faceTrackFrames.isNotEmpty() && project.reframeTracking != "Center") {
            val sourceAspect = sourceW.toFloat() / sourceH.toFloat().coerceAtLeast(1f)
            if (sourceAspect > targetRatio) {
                val maxShiftFraction = ((1f - (targetRatio / sourceAspect)) * 0.5f).coerceIn(0f, 0.45f)
                effects.add(
                    DynamicReframeMatrix(
                        frames = project.faceTrackFrames,
                        trackingMode = project.reframeTracking,
                        maxShiftFraction = maxShiftFraction,
                        trimStartOffsetMs = project.trimStartMs
                    )
                )
            }
        }

        // Transform matrix (rotate 90/180/270, flip H/V, manual pan/zoom)
        EffectsPipeline.buildTransformMatrixEffect(project)?.let { effects.add(it) }

        // Output aspect / resolution scaling
        val (outW, outH) = computeOutputDimensions(project)
        effects.add(
            Presentation.createForWidthAndHeight(
                outW,
                outH,
                Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
            )
        )

        // Color adjustments & presets (RGB matrix)
        runCatching {
            EffectsPipeline.buildColorMatrixEffect(project.colorAdjustments)?.let { effects.add(it) }
        }

        // Composite overlay (Auto-Blur faces + manual zones, Mask, Text, Subtitles, Stickers/Watermark, Vignette, FX)
        runCatching {
            EffectsPipeline.buildCompositeOverlayEffect(
                context = context,
                project = project,
                outW = outW,
                outH = outH,
                trimStartOffsetMs = project.trimStartMs
            )?.let { effects.add(it) }
        }

        return effects
    }

    private fun computeOutputDimensions(project: VideoProject): Pair<Int, Int> {
        val ratio = project.reframeRatio.ratio
        val explicitMaxH = when (project.exportResolutionLabel) {
            "720p" -> 720
            "1080p" -> 1080
            "4K" -> 2160
            else -> project.exportMaxHeight
        }
        return when (project.exportPreset) {
            ExportPreset.INSTAGRAM_REELS -> 1080 to 1920
            ExportPreset.WHATSAPP_STATUS -> {
                if (ratio == null && project.width > project.height) {
                    1280 to 720
                } else if (ratio != null && ratio >= 1f) {
                    1280 to 720
                } else {
                    720 to 1280
                }
            }
            else -> {
                val maxH = explicitMaxH ?: project.height.coerceAtLeast(720)
                if (ratio != null) {
                    if (ratio >= 1f) {
                        val h = maxH.coerceAtMost(2160).makeEven()
                        val w = (h * ratio).toInt().makeEven()
                        w to h
                    } else {
                        val w = maxH.coerceAtMost(2160).makeEven()
                        val h = (w / ratio).toInt().makeEven()
                        w to h
                    }
                } else {
                    val srcW = project.width.coerceAtLeast(320)
                    val srcH = project.height.coerceAtLeast(240)
                    if (srcH > maxH) {
                        val scale = maxH.toFloat() / srcH.toFloat()
                        (srcW * scale).toInt().makeEven() to maxH.makeEven()
                    } else {
                        srcW.makeEven() to srcH.makeEven()
                    }
                }
            }
        }
    }

    /**
     * Lossless remux pass that copies ONLY elementary video & audio streams
     * into a brand-new MP4 container, stripping EXIF, GPS location, camera model,
     * software tags, and creation timestamps.
     */
    private suspend fun stripMp4Metadata(
        inputFile: File,
        outputFile: File
    ): Boolean = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        try {
            extractor.setDataSource(inputFile.absolutePath)
            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            val trackMap = HashMap<Int, Int>()
            var maxBufferSize = REMUX_BUFFER_SIZE

            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                    extractor.selectTrack(i)
                    val newTrackIndex = muxer.addTrack(format)
                    trackMap[i] = newTrackIndex
                    if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                        maxBufferSize = maxOf(maxBufferSize, format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE))
                    }
                }
            }

            if (trackMap.isEmpty()) return@withContext false

            muxer.start()
            val buffer = ByteBuffer.allocate(maxBufferSize)
            val bufferInfo = MediaCodec.BufferInfo()

            while (true) {
                val trackIndex = extractor.sampleTrackIndex
                if (trackIndex < 0) break

                val destTrack = trackMap[trackIndex]
                if (destTrack != null) {
                    bufferInfo.offset = 0
                    bufferInfo.size = extractor.readSampleData(buffer, 0)
                    if (bufferInfo.size < 0) break
                    bufferInfo.presentationTimeUs = extractor.sampleTime.coerceAtLeast(0L)
                    bufferInfo.flags = extractor.sampleFlags
                    muxer.writeSampleData(destTrack, buffer, bufferInfo)
                }
                extractor.advance()
            }

            true
        } catch (_: Throwable) {
            false
        } finally {
            runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
        }
    }

    private suspend fun saveToGallery(
        context: Context,
        sourceFile: File,
        displayName: String
    ): Uri? = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/NeloCut")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext null

            runCatching {
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(sourceFile).use { input ->
                        input.copyTo(out)
                    }
                }
                val doneValues = ContentValues().apply {
                    put(MediaStore.Video.Media.IS_PENDING, 0)
                }
                resolver.update(uri, doneValues, null, null)
            }.onFailure {
                resolver.delete(uri, null, null)
                throw it
            }
            uri
        } else {
            val moviesDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
                "NeloCut"
            ).apply { mkdirs() }
            val destination = File(moviesDir, displayName)
            FileInputStream(sourceFile).use { input ->
                FileOutputStream(destination).use { out ->
                    input.copyTo(out)
                }
            }
            MediaScannerConnection.scanFile(
                context,
                arrayOf(destination.absolutePath),
                arrayOf("video/mp4"),
                null
            )
            Uri.fromFile(destination)
        }
    }

    private fun Int.makeEven(): Int = if (this % 2 == 0) this else (this - 1).coerceAtLeast(2)

    private class DynamicReframeMatrix(
        private val frames: List<FaceTrackFrame>,
        private val trackingMode: String,
        private val maxShiftFraction: Float,
        private val trimStartOffsetMs: Long
    ) : MatrixTransformation {
        override fun getMatrix(presentationTimeUs: Long): Matrix {
            val timeMs = (presentationTimeUs / 1000L) + trimStartOffsetMs
            val focusX = FaceTrackingAnalyzer.computeFocusXAt(frames, timeMs, trackingMode)
            // Map focusX [0..1] to OpenGL NDC horizontal translation
            val offsetFromCenter = (0.5f - focusX) * 2f
            val clampedShift = offsetFromCenter.coerceIn(-maxShiftFraction * 2f, maxShiftFraction * 2f)
            return Matrix().apply {
                postTranslate(clampedShift, 0f)
            }
        }
    }

    private class FaceBlurBitmapOverlay(
        private val frames: List<FaceTrackFrame>,
        private val width: Int,
        private val height: Int,
        private val intensity: Float,
        private val blurStyle: String,
        private val trimStartOffsetMs: Long
    ) : BitmapOverlay() {

        private val bitmap: Bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        private val canvas = Canvas(bitmap)
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val cellPaint = Paint()
        private val rectF = RectF()
        private val overlaySettings: OverlaySettings = StaticOverlaySettings.Builder().build()

        override fun getBitmap(presentationTimeUs: Long): Bitmap {
            bitmap.eraseColor(Color.TRANSPARENT)
            val timeMs = (presentationTimeUs / 1000L) + trimStartOffsetMs
            val faces = FaceTrackingAnalyzer.interpolateFacesAt(frames, timeMs)
            val alpha = (180 + (intensity * 75f)).toInt().coerceIn(180, 255)

            faces.forEach { face ->
                val l = face.left * width
                val t = face.top * height
                val r = face.right * width
                val b = face.bottom * height
                rectF.set(l, t, r, b)

                when (blurStyle) {
                    "Pixelated" -> drawPixelatedMask(rectF, alpha)
                    "Discreet" -> {
                        fillPaint.color = Color.argb((alpha * 0.72f).toInt(), 28, 32, 38)
                        canvas.drawOval(rectF, fillPaint)
                    }
                    else -> {
                        fillPaint.color = Color.argb(alpha, 214, 220, 232)
                        canvas.drawOval(rectF, fillPaint)
                        fillPaint.color = Color.argb((alpha * 0.6f).toInt(), 180, 190, 206)
                        canvas.drawOval(
                            l + rectF.width() * 0.1f,
                            t + rectF.height() * 0.1f,
                            r - rectF.width() * 0.1f,
                            b - rectF.height() * 0.1f,
                            fillPaint
                        )
                    }
                }
            }
            return bitmap
        }

        private fun drawPixelatedMask(bounds: RectF, alpha: Int) {
            val cols = 6
            val rows = 7
            val cw = (bounds.width() / cols).coerceAtLeast(4f)
            val ch = (bounds.height() / rows).coerceAtLeast(4f)
            val palette = intArrayOf(
                Color.argb(alpha, 166, 174, 188),
                Color.argb(alpha, 140, 149, 164),
                Color.argb(alpha, 190, 196, 208),
                Color.argb(alpha, 118, 126, 140)
            )
            for (row in 0 until rows) {
                for (col in 0 until cols) {
                    cellPaint.color = palette[(row * 3 + col * 5) % palette.size]
                    canvas.drawRect(
                        bounds.left + col * cw,
                        bounds.top + row * ch,
                        bounds.left + (col + 1) * cw,
                        bounds.top + (row + 1) * ch,
                        cellPaint
                    )
                }
            }
        }

        override fun getOverlaySettings(presentationTimeUs: Long): OverlaySettings = overlaySettings
    }
}
