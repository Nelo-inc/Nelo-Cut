package com.nelocut.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodecList
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Effect
import androidx.media3.common.MimeTypes
import androidx.media3.common.OverlaySettings
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.RgbMatrix
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.effect.TextureOverlay
import com.google.common.collect.ImmutableList
import com.nelocut.app.model.AudioMasteringSettings
import com.nelocut.app.model.ColorAdjustments
import com.nelocut.app.model.KeyframeEvaluator
import com.nelocut.app.model.KeyframeProperty
import com.nelocut.app.model.MaskShape
import com.nelocut.app.model.NoiseReductionPreset
import com.nelocut.app.model.OverlayMediaType
import com.nelocut.app.model.StickerKind
import com.nelocut.app.model.SubtitleCue
import com.nelocut.app.model.TextStyleType
import com.nelocut.app.model.TimelineClip
import com.nelocut.app.model.TransitionType
import com.nelocut.app.model.VideoProject
import com.nelocut.app.model.VisualEffectType
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Modular v2.0 Media3 video/audio effects pipeline with safe compatibility fallbacks.
 * Keeps UI/timeline state cleanly separated from Media3 GL & PCM effect implementations.
 */
@OptIn(UnstableApi::class)
object EffectsPipeline {

    data class DeviceCapabilities(
        val supportsH264: Boolean,
        val supportsHevc: Boolean,
        val supports4kEncode: Boolean,
        val freeStorageMb: Long
    )

    fun checkCapabilities(context: Context): DeviceCapabilities {
        var h264 = false
        var hevc = false
        var supports4k = false
        runCatching {
            val codecs = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
            for (info in codecs) {
                if (!info.isEncoder) continue
                for (type in info.supportedTypes) {
                    if (type.equals(MimeTypes.VIDEO_H264, ignoreCase = true)) {
                        h264 = true
                        runCatching {
                            val caps = info.getCapabilitiesForType(type).videoCapabilities
                            if (caps != null && caps.isSizeSupported(3840, 2160)) {
                                supports4k = true
                            }
                        }
                    }
                    if (type.equals(MimeTypes.VIDEO_H265, ignoreCase = true)) {
                        hevc = true
                        runCatching {
                            val caps = info.getCapabilitiesForType(type).videoCapabilities
                            if (caps != null && caps.isSizeSupported(3840, 2160)) {
                                supports4k = true
                            }
                        }
                    }
                }
            }
        }
        val freeMb = getFreeStorageMb(context)
        return DeviceCapabilities(
            supportsH264 = h264,
            supportsHevc = hevc,
            supports4kEncode = supports4k,
            freeStorageMb = freeMb
        )
    }

    fun getFreeStorageMb(context: Context): Long {
        return runCatching {
            val target = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir
            val stat = StatFs(target.absolutePath)
            stat.availableBytes / (1024L * 1024L)
        }.getOrDefault(0L)
    }

    /**
     * Builds the audio processor chain:
     * 1. Volume / Mute / Fade-In / Fade-Out / Noise Gate / Voice Boost / 3-band EQ
     * 2. Pitch-preserving speed (SonicAudioProcessor) when speed != 1.0f
     */
    fun buildAudioProcessors(
        project: VideoProject,
        clipSpeed: Float = project.playbackSpeed,
        durationMs: Long = project.trimmedDurationMs,
        includeSpeedAudioProcessor: Boolean = true
    ): List<AudioProcessor> {
        val processors = mutableListOf<AudioProcessor>()
        val m = project.audioMastering
        val needsGainOrClean = m.originalMuted ||
            abs(m.originalVolume - 1f) > 0.01f ||
            m.originalFadeInSec > 0.01f ||
            m.originalFadeOutSec > 0.01f ||
            m.noiseReduction != NoiseReductionPreset.OFF ||
            m.voiceBoost ||
            abs(m.eqBassDb) > 0.1f ||
            abs(m.eqVocalDb) > 0.1f ||
            abs(m.eqTrebleDb) > 0.1f

        if (needsGainOrClean) {
            runCatching {
                processors.add(
                    GainAndFadeAudioProcessor(
                        settings = m,
                        durationMs = durationMs.coerceAtLeast(500L)
                    )
                )
            }
        }

        if (includeSpeedAudioProcessor) {
            val clampedSpeed = clipSpeed.coerceIn(0.25f, 4.0f)
            if (abs(clampedSpeed - 1.0f) > 0.02f) {
                runCatching {
                    val sonic = SonicAudioProcessor().apply {
                        setSpeed(clampedSpeed)
                        setPitch(1.0f) // Preserve natural voice pitch
                    }
                    processors.add(sonic)
                }
            }
        }

        return processors
    }

    /**
     * Builds transform matrix effect covering rotation (90/180/270), flip H/V, manual pan/zoom,
     * and optional keyframe animation on the active clip.
     */
    fun buildTransformMatrixEffect(
        project: VideoProject,
        activeClip: TimelineClip? = null
    ): Effect? {
        val hasStatic = project.rotationDeg % 360 != 0 ||
            project.flipHorizontal ||
            project.flipVertical ||
            abs(project.cropZoom - 1f) > 0.01f ||
            abs(project.cropPanX) > 0.005f ||
            abs(project.cropPanY) > 0.005f
        val hasKeyframes = activeClip?.keyframes?.isNotEmpty() == true
        if (!hasStatic && !hasKeyframes) return null

        return TransformAndKeyframeMatrix(
            baseRotationDeg = project.rotationDeg.toFloat(),
            flipH = project.flipHorizontal,
            flipV = project.flipVertical,
            baseZoom = project.cropZoom,
            basePanX = project.cropPanX,
            basePanY = project.cropPanY,
            clip = activeClip
        )
    }

    /**
     * Builds RGB color adjustment matrix effect for Brightness, Contrast, Saturation,
     * Temperature, Tint, Fade, and presets (Natural, Cinema, Vivid, Alb-Negru, Retro, Noir).
     */
    fun buildColorMatrixEffect(
        adjustments: ColorAdjustments
    ): Effect? {
        val hasColor = adjustments.brightness != 0f ||
            adjustments.contrast != 0f ||
            adjustments.saturation != 0f ||
            adjustments.temperature != 0f ||
            adjustments.tint != 0f ||
            adjustments.fade != 0f ||
            adjustments.lutPath != null
        if (!hasColor) return null
        return ColorAdjustmentRgbMatrix(adjustments)
    }

    /**
     * Builds a single composite BitmapOverlay that renders:
     * - Auto-Blur faces & manual blur regions
     * - Mask shape (Rectangle, Circle, Feather Oval, Invert)
     * - Text overlays (Material You pill, outline, shadow, simple)
     * - Subtitle cues
     * - Stickers & custom Watermark/Logo
     * - Vignette & Retro/VHS/Film Grain/Glitch overlays
     */
    fun buildCompositeOverlayEffect(
        context: Context,
        project: VideoProject,
        outW: Int,
        outH: Int,
        trimStartOffsetMs: Long
    ): Effect? {
        val hasTransitions = project.effectiveClips.any { it.transitionAfter != TransitionType.CUT }
        val needsOverlay = (project.autoBlurEnabled && (project.faceTrackFrames.isNotEmpty() || project.manualBlurRegions.isNotEmpty())) ||
            project.maskSettings.enabled ||
            project.overlays.isNotEmpty() ||
            project.textOverlays.isNotEmpty() ||
            project.subtitles.isNotEmpty() ||
            project.stickers.isNotEmpty() ||
            hasTransitions ||
            project.colorAdjustments.vignette > 0.01f ||
            project.colorAdjustments.visualEffect != VisualEffectType.NONE

        if (!needsOverlay) return null

        val stickerBitmaps = HashMap<String, Bitmap>()
        project.stickers.forEach { sticker ->
            if (!sticker.imageUri.isNullOrBlank()) {
                runCatching {
                    val uriStr = sticker.imageUri
                    if (uriStr.startsWith("/")) {
                        BitmapFactory.decodeFile(uriStr)?.let { stickerBitmaps[sticker.id] = it }
                    } else {
                        context.contentResolver.openInputStream(Uri.parse(uriStr))?.use { stream ->
                            BitmapFactory.decodeStream(stream)?.let { bmp ->
                                stickerBitmaps[sticker.id] = bmp
                            }
                        }
                    }
                }
            }
        }

        val overlayImageBitmaps = HashMap<String, Bitmap>()
        val overlayVideoRetrievers = HashMap<String, MediaMetadataRetriever>()
        project.overlays.forEach { ov ->
            runCatching {
                when (ov.type) {
                    OverlayMediaType.IMAGE -> {
                        val uri = Uri.parse(ov.uriString)
                        if (ov.uriString.startsWith("/")) {
                            BitmapFactory.decodeFile(ov.uriString)?.let { overlayImageBitmaps[ov.id] = it }
                        } else {
                            context.contentResolver.openInputStream(uri)?.use { stream ->
                                BitmapFactory.decodeStream(stream)?.let { bmp ->
                                    overlayImageBitmaps[ov.id] = bmp
                                }
                            }
                        }
                    }
                    OverlayMediaType.VIDEO -> {
                        val retriever = MediaMetadataRetriever()
                        retriever.setDataSource(context, Uri.parse(ov.uriString))
                        overlayVideoRetrievers[ov.id] = retriever
                    }
                }
            }
        }

        val loadedFonts = HashMap<String, Typeface>()
        project.textOverlays.forEach { txt ->
            val path = txt.fontPath
            if (!path.isNullOrBlank() && !loadedFonts.containsKey(path)) {
                runCatching {
                    val f = File(path)
                    if (f.exists()) {
                        loadedFonts[path] = Typeface.createFromFile(f)
                    }
                }
            }
        }

        val overlay = CompositeCanvasOverlay(
            project = project,
            width = outW.coerceIn(320, 1080),
            height = outH.coerceIn(320, 1920),
            trimStartOffsetMs = trimStartOffsetMs,
            stickerBitmaps = stickerBitmaps,
            overlayImageBitmaps = overlayImageBitmaps,
            overlayVideoRetrievers = overlayVideoRetrievers,
            loadedFonts = loadedFonts
        )
        return OverlayEffect(ImmutableList.of<TextureOverlay>(overlay))
    }

    // ---- MatrixTransformation for Rotate / Flip / Zoom / Pan / Keyframes ----

    private class TransformAndKeyframeMatrix(
        private val baseRotationDeg: Float,
        private val flipH: Boolean,
        private val flipV: Boolean,
        private val baseZoom: Float,
        private val basePanX: Float,
        private val basePanY: Float,
        private val clip: TimelineClip?
    ) : MatrixTransformation {
        override fun getMatrix(presentationTimeUs: Long): Matrix {
            val timeMs = (presentationTimeUs / 1000L) + (clip?.startMs ?: 0L)
            val kfs = clip?.keyframes ?: emptyList()

            val kfScale = KeyframeEvaluator.evaluate(kfs, KeyframeProperty.SCALE, timeMs, 1f)
            val kfRot = KeyframeEvaluator.evaluate(kfs, KeyframeProperty.ROTATION, timeMs, 0f)
            val kfX = KeyframeEvaluator.evaluate(kfs, KeyframeProperty.POSITION_X, timeMs, 0f) / 100f
            val kfY = KeyframeEvaluator.evaluate(kfs, KeyframeProperty.POSITION_Y, timeMs, 0f) / 100f

            val totalZoom = (baseZoom * kfScale).coerceIn(0.5f, 4.0f)
            val scaleX = totalZoom * if (flipH) -1f else 1f
            val scaleY = totalZoom * if (flipV) -1f else 1f
            val rotation = baseRotationDeg + kfRot

            return Matrix().apply {
                postScale(scaleX, scaleY)
                if (abs(rotation) > 0.1f) {
                    postRotate(rotation)
                }
                val tx = ((basePanX + kfX) * 2f).coerceIn(-1.5f, 1.5f)
                val ty = ((basePanY + kfY) * 2f).coerceIn(-1.5f, 1.5f)
                if (abs(tx) > 0.001f || abs(ty) > 0.001f) {
                    postTranslate(tx, ty)
                }
            }
        }
    }

    // ---- RgbMatrix for Color Adjustments + Presets + .cube Tone ----

    private class ColorAdjustmentRgbMatrix(
        private val adj: ColorAdjustments
    ) : RgbMatrix {
        private val matrix4x4: FloatArray by lazy { buildMatrix() }

        override fun getMatrix(presentationTimeUs: Long, useHdr: Boolean): FloatArray = matrix4x4

        private fun buildMatrix(): FloatArray {
            val b = adj.brightness.coerceIn(-1f, 1f)
            val c = (1f + adj.contrast.coerceIn(-0.8f, 1.5f)).coerceAtLeast(0.2f)
            val s = (1f + adj.saturation.coerceIn(-1f, 1.5f)).coerceAtLeast(0f)
            val temp = adj.temperature.coerceIn(-1f, 1f)
            val tint = adj.tint.coerceIn(-1f, 1f)
            val fade = adj.fade.coerceIn(0f, 1f)

            // Luminance weights for saturation matrix
            val lumR = 0.2126f
            val lumG = 0.7152f
            val lumB = 0.0722f

            val sr = (1f - s) * lumR
            val sg = (1f - s) * lumG
            val sb = (1f - s) * lumB

            val rGain = (1f + temp * 0.16f + tint * 0.06f).coerceIn(0.6f, 1.4f)
            val gGain = (1f - tint * 0.10f).coerceIn(0.6f, 1.4f)
            val bGain = (1f - temp * 0.16f + tint * 0.06f).coerceIn(0.6f, 1.4f)

            val contrastShift = 0.5f * (1f - c)
            val fadeLift = fade * 0.14f
            val fadeScale = 1f - fade * 0.18f

            val m00 = (sr + s) * c * fadeScale * rGain
            val m01 = sg * c * fadeScale * rGain
            val m02 = sb * c * fadeScale * rGain
            val m10 = sr * c * fadeScale * gGain
            val m11 = (sg + s) * c * fadeScale * gGain
            val m12 = sb * c * fadeScale * gGain
            val m20 = sr * c * fadeScale * bGain
            val m21 = sg * c * fadeScale * bGain
            val m22 = (sb + s) * c * fadeScale * bGain

            val tr = (contrastShift + b * 0.45f + fadeLift).coerceIn(-0.6f, 0.6f)

            // OpenGL column-major 4x4 matrix
            return floatArrayOf(
                m00, m10, m20, 0f,
                m01, m11, m21, 0f,
                m02, m12, m22, 0f,
                tr, tr, tr, 1f
            )
        }
    }

    // ---- Composite Canvas BitmapOverlay (Blur, Mask, Text, Subtitles, Stickers, FX) ----

    private class CompositeCanvasOverlay(
        private val project: VideoProject,
        private val width: Int,
        private val height: Int,
        private val trimStartOffsetMs: Long,
        private val stickerBitmaps: Map<String, Bitmap>,
        private val overlayImageBitmaps: Map<String, Bitmap>,
        private val overlayVideoRetrievers: Map<String, MediaMetadataRetriever>,
        private val loadedFonts: Map<String, Typeface>
    ) : BitmapOverlay() {

        private val bitmap: Bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        private val canvas = Canvas(bitmap)
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        private val clearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        }
        private val rectF = RectF()
        private val overlaySettings: OverlaySettings = StaticOverlaySettings.Builder().build()
        private val videoFrameCache = HashMap<String, Pair<Long, Bitmap>>()

        override fun getBitmap(presentationTimeUs: Long): Bitmap {
            bitmap.eraseColor(Color.TRANSPARENT)
            val timeMs = (presentationTimeUs / 1000L) + trimStartOffsetMs

            // 1. Auto-Blur faces & manual regions
            if (project.autoBlurEnabled) {
                drawBlurLayer(timeMs)
            }

            // 2. Mask overlay
            if (project.maskSettings.enabled && project.maskSettings.shape != MaskShape.NONE) {
                drawMaskLayer()
            }

            // 3. Vignette
            val vignette = project.colorAdjustments.vignette
            if (vignette > 0.01f) {
                val radius = maxOf(width, height) * 0.78f
                val alpha = (vignette * 190f).toInt().coerceIn(0, 220)
                paint.shader = RadialGradient(
                    width * 0.5f,
                    height * 0.5f,
                    radius,
                    intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb(alpha, 16, 18, 22)),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
                paint.shader = null
            }

            // 4. Visual effects (VHS/CRT, Film Grain, Chromatic Aberration, Glitch)
            drawVisualEffect(timeMs)

            // 5. Overlay / PiP (Image & Video overlays)
            drawOverlays(timeMs)

            // 6. Stickers & Watermark/Logo
            drawStickers(timeMs)

            // 7. Text Overlays
            drawTextOverlays(timeMs)

            // 8. Subtitles
            drawSubtitles(timeMs)

            // 9. Transitions between split segments
            drawTransitions(timeMs)

            return bitmap
        }

        private fun drawTransitions(timeMs: Long) {
            val clips = project.effectiveClips
            if (clips.size < 2) return
            for (i in 0 until clips.lastIndex) {
                val clip = clips[i]
                val tType = clip.transitionAfter
                if (tType == TransitionType.CUT) continue
                val boundaryMs = clip.endMs
                val halfDur = (clip.transitionDurationMs / 2L).coerceIn(100L, 1000L)
                val dist = abs(timeMs - boundaryMs)
                if (dist > halfDur) continue

                val intensity = (1f - (dist.toFloat() / halfDur.toFloat())).coerceIn(0f, 1f)
                val isAfterCut = timeMs >= boundaryMs
                val progress = ((timeMs - (boundaryMs - halfDur)).toFloat() / (halfDur * 2f).toFloat()).coerceIn(0f, 1f)

                when (tType) {
                    TransitionType.CUT -> Unit
                    TransitionType.CROSSFADE -> {
                        val alpha = (intensity * 215f).toInt().coerceIn(0, 225)
                        paint.color = Color.argb(alpha, 17, 19, 24)
                        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
                    }
                    TransitionType.FLASH -> {
                        val alpha = (intensity * intensity * 240f).toInt().coerceIn(0, 245)
                        paint.color = Color.argb(alpha, 236, 240, 248)
                        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
                    }
                    TransitionType.DIP_COLOR -> {
                        val alpha = (intensity * 245f).toInt().coerceIn(0, 250)
                        paint.color = Color.argb(alpha, 14, 17, 24)
                        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
                    }
                    TransitionType.SLIDE_LEFT, TransitionType.SLIDE_RIGHT -> {
                        val dir = if (tType == TransitionType.SLIDE_LEFT) 1f else -1f
                        val edgeX = if (tType == TransitionType.SLIDE_LEFT) width * (1f - progress) else width * progress
                        val barW = width * 0.16f
                        paint.color = Color.argb((intensity * 210f).toInt(), 17, 19, 24)
                        canvas.drawRect(edgeX - barW * dir, 0f, edgeX + barW * dir, height.toFloat(), paint)
                    }
                    TransitionType.WIPE -> {
                        val wipeW = width * progress
                        paint.color = Color.argb((intensity * 200f).toInt(), 17, 19, 24)
                        if (!isAfterCut) {
                            canvas.drawRect(0f, 0f, wipeW, height.toFloat(), paint)
                        } else {
                            canvas.drawRect(wipeW, 0f, width.toFloat(), height.toFloat(), paint)
                        }
                    }
                    TransitionType.WHIP -> {
                        val alpha = (intensity * 190f).toInt().coerceIn(0, 210)
                        paint.color = Color.argb(alpha, 22, 26, 36)
                        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
                        paint.color = Color.argb((intensity * 120f).toInt(), 175, 198, 255)
                        val streakCount = 6
                        for (s in 0 until streakCount) {
                            val sy = (height / streakCount.toFloat()) * s + (s % 2) * 18f
                            canvas.drawRect(0f, sy, width.toFloat(), sy + 14f, paint)
                        }
                    }
                    TransitionType.ZOOM_IN, TransitionType.ZOOM -> {
                        val alpha = (intensity * 145f).toInt().coerceIn(0, 170)
                        val radius = maxOf(width, height) * (0.95f - intensity * 0.45f)
                        paint.shader = RadialGradient(
                            width * 0.5f,
                            height * 0.5f,
                            radius.coerceAtLeast(32f),
                            intArrayOf(Color.TRANSPARENT, Color.argb(alpha, 17, 19, 24)),
                            floatArrayOf(0.4f, 1f),
                            Shader.TileMode.CLAMP
                        )
                        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
                        paint.shader = null
                    }
                }
            }
        }

        private fun drawOverlays(timeMs: Long) {
            project.overlays.forEach { ov ->
                if (timeMs !in ov.startMs..ov.endMs) return@forEach
                val frameBmp: Bitmap? = when (ov.type) {
                    OverlayMediaType.IMAGE -> overlayImageBitmaps[ov.id]
                    OverlayMediaType.VIDEO -> {
                        val retriever = overlayVideoRetrievers[ov.id]
                        if (retriever != null) {
                            val localMs = (timeMs - ov.startMs).coerceAtLeast(0L)
                            val bucketMs = (localMs / 100L) * 100L // ~10fps smooth cache for fast export
                            val cached = videoFrameCache[ov.id]
                            if (cached != null && cached.first == bucketMs) {
                                cached.second
                            } else {
                                runCatching {
                                    retriever.getFrameAtTime(
                                        bucketMs * 1000L,
                                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                                    )
                                }.getOrNull()?.also { bmp ->
                                    videoFrameCache[ov.id] = bucketMs to bmp
                                } ?: cached?.second
                            }
                        } else null
                    }
                }
                if (frameBmp == null) return@forEach

                val aspect = frameBmp.width.toFloat() / frameBmp.height.toFloat().coerceAtLeast(1f)
                val drawW = (minOf(width, height) * ov.scale.coerceIn(0.15f, 1.5f) * 1.15f).coerceAtLeast(24f)
                val drawH = (drawW / aspect).coerceAtLeast(24f)
                val cx = ov.x * width
                val cy = ov.y * height
                rectF.set(cx - drawW / 2f, cy - drawH / 2f, cx + drawW / 2f, cy + drawH / 2f)

                val cornerPx = ov.cornerRadiusDp * (width / 360f)
                val saved = canvas.save()
                if (abs(ov.rotationDeg) > 0.1f) canvas.rotate(ov.rotationDeg, cx, cy)
                val clipPath = Path().apply {
                    addRoundRect(rectF, cornerPx, cornerPx, Path.Direction.CW)
                }
                canvas.clipPath(clipPath)
                paint.alpha = (ov.opacity * 255f).toInt().coerceIn(0, 255)
                canvas.drawBitmap(frameBmp, null, rectF, paint)
                paint.alpha = 255
                canvas.restoreToCount(saved)
            }
        }

        private fun drawBlurLayer(timeMs: Long) {
            val alpha = (180 + (project.blurIntensity * 75f)).toInt().coerceIn(180, 255)
            // ML Kit tracked faces
            if (project.faceTrackFrames.isNotEmpty() && project.blurMode != "Manual zones") {
                val faces = FaceTrackingAnalyzer.interpolateFacesAt(project.faceTrackFrames, timeMs)
                faces.forEach { face ->
                    rectF.set(
                        face.left * width,
                        face.top * height,
                        face.right * width,
                        face.bottom * height
                    )
                    drawSingleBlurRect(rectF, alpha)
                }
            }
            // Manual blur regions
            project.manualBlurRegions.forEach { region ->
                if (timeMs in region.startMs..region.endMs) {
                    val rAlpha = (180 + region.intensity * 75f).toInt().coerceIn(180, 255)
                    rectF.set(
                        region.left * width,
                        region.top * height,
                        region.right * width,
                        region.bottom * height
                    )
                    drawSingleBlurRect(rectF, rAlpha)
                }
            }
        }

        private fun drawSingleBlurRect(bounds: RectF, alpha: Int) {
            when (project.blurStyle) {
                "Pixelated" -> {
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
                    for (r in 0 until rows) {
                        for (c in 0 until cols) {
                            paint.color = palette[(r * 3 + c * 5) % palette.size]
                            canvas.drawRect(
                                bounds.left + c * cw,
                                bounds.top + r * ch,
                                bounds.left + (c + 1) * cw,
                                bounds.top + (r + 1) * ch,
                                paint
                            )
                        }
                    }
                }
                "Discreet" -> {
                    paint.color = Color.argb((alpha * 0.78f).toInt(), 28, 32, 38)
                    canvas.drawOval(bounds, paint)
                }
                else -> {
                    paint.color = Color.argb(alpha, 214, 220, 232)
                    canvas.drawOval(bounds, paint)
                    paint.color = Color.argb((alpha * 0.6f).toInt(), 180, 190, 206)
                    canvas.drawOval(
                        bounds.left + bounds.width() * 0.1f,
                        bounds.top + bounds.height() * 0.1f,
                        bounds.right - bounds.width() * 0.1f,
                        bounds.bottom - bounds.height() * 0.1f,
                        paint
                    )
                }
            }
        }

        private fun drawMaskLayer() {
            val mask = project.maskSettings
            val cx = mask.centerX * width
            val cy = mask.centerY * height
            val mw = mask.width * width
            val mh = mask.height * height
            val maskRect = RectF(cx - mw / 2f, cy - mh / 2f, cx + mw / 2f, cy + mh / 2f)

            val saved = canvas.saveLayer(0f, 0f, width.toFloat(), height.toFloat(), null)
            paint.color = Color.argb(235, 17, 19, 24)
            if (mask.invert) {
                when (mask.shape) {
                    MaskShape.CIRCLE -> canvas.drawCircle(cx, cy, minOf(mw, mh) / 2f, paint)
                    MaskShape.FEATHER_OVAL -> canvas.drawOval(maskRect, paint)
                    else -> canvas.drawRoundRect(maskRect, 24f, 24f, paint)
                }
            } else {
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
                when (mask.shape) {
                    MaskShape.CIRCLE -> canvas.drawCircle(cx, cy, minOf(mw, mh) / 2f, clearPaint)
                    MaskShape.FEATHER_OVAL -> canvas.drawOval(maskRect, clearPaint)
                    else -> canvas.drawRoundRect(maskRect, 24f, 24f, clearPaint)
                }
            }
            canvas.restoreToCount(saved)
        }

        private fun drawVisualEffect(timeMs: Long) {
            val fx = project.colorAdjustments.visualEffect
            val intensity = project.colorAdjustments.effectIntensity.coerceIn(0f, 1f)
            if (fx == VisualEffectType.NONE || intensity <= 0.01f) return

            when (fx) {
                VisualEffectType.VHS_CRT -> {
                    paint.color = Color.argb((intensity * 52f).toInt(), 24, 28, 36)
                    var y = 0f
                    while (y < height) {
                        canvas.drawRect(0f, y, width.toFloat(), y + 2f, paint)
                        y += 6f
                    }
                }
                VisualEffectType.FILM_GRAIN -> {
                    val rng = Random(timeMs / 40L)
                    val dots = (intensity * 180f).toInt().coerceIn(20, 220)
                    repeat(dots) {
                        val gx = rng.nextFloat() * width
                        val gy = rng.nextFloat() * height
                        val bright = if (rng.nextBoolean()) 226 else 28
                        paint.color = Color.argb((intensity * 65f).toInt(), bright, bright, bright)
                        canvas.drawCircle(gx, gy, rng.nextFloat() * 1.8f + 0.6f, paint)
                    }
                }
                VisualEffectType.CHROMATIC_ABERRATION -> {
                    strokePaint.strokeWidth = 6f * intensity
                    strokePaint.color = Color.argb((intensity * 70f).toInt(), 255, 84, 112)
                    canvas.drawRect(6f, 0f, width.toFloat(), height.toFloat(), strokePaint)
                    strokePaint.color = Color.argb((intensity * 70f).toInt(), 84, 212, 255)
                    canvas.drawRect(0f, 0f, (width - 6f).coerceAtLeast(1f), height.toFloat(), strokePaint)
                }
                VisualEffectType.GLITCH -> {
                    val rng = Random(timeMs / 120L)
                    repeat(4) {
                        val gy = rng.nextFloat() * height
                        val gh = 4f + rng.nextFloat() * 14f * intensity
                        paint.color = if (rng.nextBoolean()) {
                            Color.argb((intensity * 72f).toInt(), 175, 198, 255)
                        } else {
                            Color.argb((intensity * 68f).toInt(), 242, 184, 181)
                        }
                        canvas.drawRect(0f, gy, width.toFloat(), gy + gh, paint)
                    }
                }
                VisualEffectType.MOTION_BLUR -> {
                    paint.color = Color.argb((intensity * 26f).toInt(), 220, 224, 232)
                    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
                }
                VisualEffectType.NONE -> Unit
            }
        }

        private fun drawStickers(timeMs: Long) {
            project.stickers.forEach { sticker ->
                if (!sticker.isWatermark && timeMs !in sticker.startMs..sticker.endMs) return@forEach
                val cx = sticker.x * width
                val cy = sticker.y * height
                val alpha = (sticker.opacity * 255f).toInt().coerceIn(0, 255)
                val baseSize = minOf(width, height) * 0.10f * sticker.scale.coerceIn(0.4f, 3.0f)

                val bmp = stickerBitmaps[sticker.id]
                if (bmp != null) {
                    paint.alpha = alpha
                    val aspect = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
                    val drawW = baseSize * 1.4f
                    val drawH = drawW / aspect
                    rectF.set(cx - drawW / 2f, cy - drawH / 2f, cx + drawW / 2f, cy + drawH / 2f)
                    canvas.drawBitmap(bmp, null, rectF, paint)
                    paint.alpha = 255
                } else {
                    paint.color = Color.argb(alpha, 226, 228, 236)
                    paint.textSize = baseSize * 0.72f
                    paint.textAlign = Paint.Align.CENTER
                    val fm = paint.fontMetrics
                    val baseline = cy - (fm.ascent + fm.descent) / 2f
                    canvas.drawText(sticker.symbol, cx, baseline, paint)
                }
            }
        }

        private fun drawTextOverlays(timeMs: Long) {
            project.textOverlays.forEach { item ->
                if (timeMs !in item.startMs..item.endMs || item.text.isBlank()) return@forEach
                val cx = item.x * width
                val cy = item.y * height
                val textSize = (minOf(width, height) * 0.052f * item.scale.coerceIn(0.5f, 2.5f))
                val textColor = item.colorHex.toInt()
                paint.typeface = item.fontPath?.let { loadedFonts[it] } ?: when (item.fontFamily) {
                    "Serif" -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
                    "Mono" -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    else -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                paint.textSize = textSize
                paint.textAlign = when (item.align) {
                    "Left" -> Paint.Align.LEFT
                    "Right" -> Paint.Align.RIGHT
                    else -> Paint.Align.CENTER
                }

                val textW = paint.measureText(item.text)
                val fm = paint.fontMetrics
                val padH = textSize * 0.45f
                val padV = textSize * 0.28f

                canvas.save()
                if (abs(item.rotationDeg) > 0.1f) canvas.rotate(item.rotationDeg, cx, cy)

                when (item.style) {
                    TextStyleType.TONAL_PILL -> {
                        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.argb(215, 29, 32, 39)
                        }
                        rectF.set(
                            cx - textW / 2f - padH,
                            cy + fm.ascent - padV,
                            cx + textW / 2f + padH,
                            cy + fm.descent + padV
                        )
                        canvas.drawRoundRect(rectF, textSize * 0.55f, textSize * 0.55f, bg)
                    }
                    TextStyleType.OUTLINE -> {
                        strokePaint.textSize = textSize
                        strokePaint.typeface = paint.typeface
                        strokePaint.textAlign = paint.textAlign
                        strokePaint.strokeWidth = textSize * 0.14f
                        strokePaint.color = Color.argb(230, 17, 19, 24)
                        canvas.drawText(item.text, cx, cy, strokePaint)
                    }
                    TextStyleType.SHADOW -> {
                        paint.setShadowLayer(textSize * 0.22f, 2f, 4f, Color.argb(200, 13, 15, 20))
                    }
                    TextStyleType.SIMPLE -> Unit
                }

                paint.color = textColor
                canvas.drawText(item.text, cx, cy, paint)
                paint.clearShadowLayer()
                canvas.restore()
            }
        }

        private fun drawSubtitles(timeMs: Long) {
            val activeCue = project.subtitles.firstOrNull { timeMs in it.startMs..it.endMs } ?: return
            if (activeCue.text.isBlank()) return
            val textSize = minOf(width, height) * 0.042f
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            paint.textSize = textSize
            paint.textAlign = Paint.Align.CENTER
            val textW = paint.measureText(activeCue.text).coerceAtMost(width * 0.88f)
            val cx = width * 0.5f
            val cy = height * 0.89f
            val fm = paint.fontMetrics
            rectF.set(
                cx - textW / 2f - textSize * 0.5f,
                cy + fm.ascent - textSize * 0.25f,
                cx + textW / 2f + textSize * 0.5f,
                cy + fm.descent + textSize * 0.25f
            )
            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(210, 17, 19, 24) }
            canvas.drawRoundRect(rectF, textSize * 0.4f, textSize * 0.4f, bg)
            paint.color = Color.argb(255, 226, 228, 236)
            canvas.drawText(activeCue.text, cx, cy, paint)
        }

        override fun getOverlaySettings(presentationTimeUs: Long): OverlaySettings = overlaySettings
    }

    // ---- Offline PCM AudioProcessor (Volume, Mute, Fade, Noise Gate, Voice Boost, 3-band EQ) ----

    private class GainAndFadeAudioProcessor(
        private val settings: AudioMasteringSettings,
        private val durationMs: Long
    ) : BaseAudioProcessor() {

        private var processedFrames: Long = 0L
        private var sampleRate: Int = 44_100
        private var channelCount: Int = 2
        private var lowPassState: Float = 0f

        override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
            if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
                return AudioProcessor.AudioFormat.NOT_SET
            }
            sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(8_000)
            channelCount = inputAudioFormat.channelCount.coerceAtLeast(1)
            processedFrames = 0L
            return inputAudioFormat
        }

        override fun onFlush() {
            processedFrames = 0L
            lowPassState = 0f
        }

        override fun queueInput(inputBuffer: ByteBuffer) {
            val remaining = inputBuffer.remaining()
            if (remaining == 0) return

            val outBuffer = replaceOutputBuffer(remaining).order(ByteOrder.LITTLE_ENDIAN)
            val inOrder = inputBuffer.order(ByteOrder.LITTLE_ENDIAN)

            val baseGain = if (settings.originalMuted) {
                0f
            } else {
                val boost = if (settings.voiceBoost) 1.28f else 1.0f
                val eqMidGain = 10.0.pow((settings.eqVocalDb / 20.0)).toFloat().coerceIn(0.6f, 1.8f)
                (settings.originalVolume * boost * eqMidGain).coerceIn(0f, 2.5f)
            }

            val bassAlpha = 0.08f
            val bassFactor = (settings.eqBassDb / 12f).coerceIn(-0.5f, 0.5f)
            val trebleFactor = (settings.eqTrebleDb / 12f).coerceIn(-0.5f, 0.5f)
            val gateLinear = 10.0.pow((settings.noiseReduction.gateThresholdDb / 20.0)).toFloat()
            val fadeInMs = (settings.originalFadeInSec * 1000f).coerceAtLeast(0f)
            val fadeOutMs = (settings.originalFadeOutSec * 1000f).coerceAtLeast(0f)

            var sampleIndexInFrame = 0
            while (inOrder.remaining() >= 2) {
                val raw = inOrder.short / 32768f
                val currentMs = (processedFrames * 1000f) / sampleRate.toFloat()

                var fadeGain = 1f
                if (fadeInMs > 10f && currentMs < fadeInMs) {
                    fadeGain *= (currentMs / fadeInMs).coerceIn(0f, 1f)
                }
                if (fadeOutMs > 10f && durationMs > 0L) {
                    val remainingMs = durationMs - currentMs
                    if (remainingMs < fadeOutMs) {
                        fadeGain *= (remainingMs / fadeOutMs).coerceIn(0f, 1f)
                    }
                }

                // Simple one-pole low/high split for lightweight offline EQ
                lowPassState += bassAlpha * (raw - lowPassState)
                val high = raw - lowPassState
                val eqSample = raw + lowPassState * bassFactor + high * trebleFactor

                val gateGain = if (settings.noiseReduction != NoiseReductionPreset.OFF && abs(raw) < gateLinear) {
                    0.22f
                } else {
                    1f
                }

                val processed = (eqSample * baseGain * fadeGain * gateGain).coerceIn(-1f, 1f)
                outBuffer.putShort((processed * 32767f).roundToInt().toShort())

                sampleIndexInFrame++
                if (sampleIndexInFrame >= channelCount) {
                    sampleIndexInFrame = 0
                    processedFrames++
                }
            }

            outBuffer.flip()
        }
    }

    // ---- Offline .SRT / .VTT Subtitle Import & Export Codec ----

    object SubtitleCodec {
        fun parse(rawText: String): List<SubtitleCue> {
            val cues = mutableListOf<SubtitleCue>()
            val blocks = rawText
                .replace("\r\n", "\n")
                .replace("WEBVTT", "")
                .trim()
                .split(Regex("\n\\s*\n"))

            for (block in blocks) {
                val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
                if (lines.size < 2) continue
                val timeLineIdx = lines.indexOfFirst { it.contains("-->") }
                if (timeLineIdx < 0) continue
                val parts = lines[timeLineIdx].split("-->")
                if (parts.size != 2) continue
                val startMs = parseTimestampMs(parts[0].trim()) ?: continue
                val endMs = parseTimestampMs(parts[1].trim().substringBefore(" ")) ?: continue
                val text = lines.drop(timeLineIdx + 1).joinToString(" ").trim()
                if (text.isNotEmpty() && endMs > startMs) {
                    cues.add(
                        SubtitleCue(
                            id = UUID.randomUUID().toString(),
                            startMs = startMs,
                            endMs = endMs,
                            text = text
                        )
                    )
                }
            }
            return cues.sortedBy { it.startMs }
        }

        fun toSrt(cues: List<SubtitleCue>): String = buildString {
            cues.sortedBy { it.startMs }.forEachIndexed { idx, cue ->
                append(idx + 1).append('\n')
                append(formatTimestamp(cue.startMs, ",")).append(" --> ").append(formatTimestamp(cue.endMs, ",")).append('\n')
                append(cue.text.trim()).append("\n\n")
            }
        }

        fun toVtt(cues: List<SubtitleCue>): String = buildString {
            append("WEBVTT\n\n")
            cues.sortedBy { it.startMs }.forEach { cue ->
                append(formatTimestamp(cue.startMs, ".")).append(" --> ").append(formatTimestamp(cue.endMs, ".")).append('\n')
                append(cue.text.trim()).append("\n\n")
            }
        }

        private fun parseTimestampMs(raw: String): Long? {
            val normalized = raw.replace(',', '.')
            val parts = normalized.split(':')
            return runCatching {
                when (parts.size) {
                    3 -> {
                        val h = parts[0].toLong()
                        val m = parts[1].toLong()
                        val s = parts[2].toDouble()
                        ((h * 3600 + m * 60) * 1000L) + (s * 1000.0).toLong()
                    }
                    2 -> {
                        val m = parts[0].toLong()
                        val s = parts[1].toDouble()
                        (m * 60 * 1000L) + (s * 1000.0).toLong()
                    }
                    else -> null
                }
            }.getOrNull()
        }

        private fun formatTimestamp(ms: Long, millisSep: String): String {
            val clamped = ms.coerceAtLeast(0L)
            val h = clamped / 3_600_000L
            val m = (clamped % 3_600_000L) / 60_000L
            val s = (clamped % 60_000L) / 1000L
            val rem = clamped % 1000L
            return String.format("%02d:%02d:%02d%s%03d", h, m, s, millisSep, rem)
        }
    }

    // ---- Lightweight Offline .cube LUT Info Parser ----

    object CubeLutParser {
        data class CubeLutInfo(val title: String, val size: Int, val entryCount: Int)

        fun inspectUri(context: Context, uri: Uri): CubeLutInfo? {
            return runCatching {
                var title = "LUT Custom"
                var size = 0
                var entries = 0
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BufferedReader(InputStreamReader(stream)).useLines { lines ->
                        lines.forEach { raw ->
                            val line = raw.trim()
                            when {
                                line.startsWith("TITLE") -> {
                                    title = line.removePrefix("TITLE").trim().trim('"').ifBlank { title }
                                }
                                line.startsWith("LUT_3D_SIZE") -> {
                                    size = line.removePrefix("LUT_3D_SIZE").trim().toIntOrNull() ?: size
                                }
                                line.isNotEmpty() && !line.startsWith("#") && line.first().let { it.isDigit() || it == '-' || it == '.' } -> {
                                    entries++
                                }
                            }
                        }
                    }
                }
                if (entries > 0) CubeLutInfo(title, size.coerceAtLeast(16), entries) else null
            }.getOrNull()
        }
    }
}
