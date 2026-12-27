package com.nelocut.app.data

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.nelocut.app.model.FaceTrackFrame
import com.nelocut.app.model.NormalizedFaceRect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Offline bundled Google ML Kit Face Detection analyzer.
 * Samples video frames via MediaMetadataRetriever and produces normalized face keyframes
 * for both Auto-Blur (privacy redaction) and smooth Auto-Reframe (16:9 -> 9:16 tracking).
 */
object FaceTrackingAnalyzer {

    private const val MAX_ANALYSIS_FRAMES = 72
    private const val MIN_STEP_MS = 250L
    private const val TARGET_FRAME_WIDTH = 640
    private const val MAX_GAP_FOR_HOLD_MS = 900L

    suspend fun analyzeFaces(
        context: Context,
        uriString: String,
        durationMs: Long,
        onProgress: (Float) -> Unit = {}
    ): List<FaceTrackFrame> = withContext(Dispatchers.IO) {
        if (uriString.isBlank() || durationMs <= 0L) return@withContext emptyList()

        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_NONE)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_NONE)
            .setMinFaceSize(0.08f)
            .enableTracking()
            .build()

        val detector = FaceDetection.getClient(options)
        val retriever = MediaMetadataRetriever()
        val results = mutableListOf<FaceTrackFrame>()

        try {
            retriever.setDataSource(context, Uri.parse(uriString))

            val estimatedFrames = (durationMs / MIN_STEP_MS).toInt().coerceIn(1, MAX_ANALYSIS_FRAMES)
            val stepMs = (durationMs / estimatedFrames.toLong()).coerceAtLeast(MIN_STEP_MS)
            val timestamps = buildList {
                var t = 0L
                while (t < durationMs && size < MAX_ANALYSIS_FRAMES) {
                    add(t)
                    t += stepMs
                }
                if (isEmpty() || last() < durationMs - 150L) {
                    add((durationMs - 100L).coerceAtLeast(0L))
                }
            }

            timestamps.forEachIndexed { index, timeMs ->
                coroutineContext.ensureActive()

                val rawBitmap = retriever.getFrameAtTime(
                    timeMs * 1000L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                )
                if (rawBitmap != null) {
                    val bitmap = scaleForDetection(rawBitmap)
                    if (bitmap !== rawBitmap) rawBitmap.recycle()

                    try {
                        val inputImage = InputImage.fromBitmap(bitmap, 0)
                        val detectedFaces = detector.process(inputImage).awaitResult()
                        val w = bitmap.width.toFloat().coerceAtLeast(1f)
                        val h = bitmap.height.toFloat().coerceAtLeast(1f)

                        val normalized = detectedFaces.mapNotNull { face ->
                            face.toNormalizedRect(w, h)
                        }
                        results.add(FaceTrackFrame(timeMs = timeMs, faces = normalized))
                    } catch (_: Throwable) {
                        results.add(FaceTrackFrame(timeMs = timeMs, faces = emptyList()))
                    } finally {
                        bitmap.recycle()
                    }
                }

                onProgress(((index + 1).toFloat() / timestamps.size.toFloat()).coerceIn(0f, 1f))
            }

            // Smooth primary face boxes gently to reduce frame-to-frame jitter
            smoothFaceKeyframes(results)
        } finally {
            runCatching { retriever.release() }
            runCatching { detector.close() }
        }
    }

    /**
     * Interpolates face bounding boxes at [timeMs] for live ExoPlayer overlay
     * and frame-by-frame Transformer export overlay.
     */
    fun interpolateFacesAt(
        frames: List<FaceTrackFrame>,
        timeMs: Long
    ): List<NormalizedFaceRect> {
        if (frames.isEmpty()) return emptyList()

        val afterIndex = frames.indexOfFirst { it.timeMs >= timeMs }
        if (afterIndex == -1) {
            val last = frames.last()
            return if (timeMs - last.timeMs <= MAX_GAP_FOR_HOLD_MS) last.faces else emptyList()
        }
        if (afterIndex == 0) {
            return frames.first().faces
        }

        val prev = frames[afterIndex - 1]
        val next = frames[afterIndex]
        val span = (next.timeMs - prev.timeMs).coerceAtLeast(1L)
        val t = ((timeMs - prev.timeMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)

        if (prev.faces.isEmpty() && next.faces.isEmpty()) return emptyList()
        if (prev.faces.isEmpty()) return if (t > 0.5f) next.faces else emptyList()
        if (next.faces.isEmpty()) return if (t < 0.5f) prev.faces else emptyList()

        val count = minOf(prev.faces.size, next.faces.size)
        val interpolated = ArrayList<NormalizedFaceRect>(next.faces.size.coerceAtLeast(count))
        for (i in 0 until count) {
            val a = prev.faces[i]
            val b = next.faces[i]
            interpolated.add(
                NormalizedFaceRect(
                    left = lerp(a.left, b.left, t),
                    top = lerp(a.top, b.top, t),
                    right = lerp(a.right, b.right, t),
                    bottom = lerp(a.bottom, b.bottom, t)
                )
            )
        }
        if (next.faces.size > count && t > 0.5f) {
            for (i in count until next.faces.size) {
                interpolated.add(next.faces[i])
            }
        }
        return interpolated
    }

    /**
     * Computes a smooth normalized horizontal focus point [0f..1f] for Auto-Reframe
     * (16:9 -> 9:16) so the active speaker remains centered without camera shake.
     */
    fun computeFocusXAt(
        frames: List<FaceTrackFrame>,
        timeMs: Long,
        trackingMode: String = "Subject"
    ): Float {
        if (trackingMode == "Center" || frames.isEmpty()) return 0.5f

        val faces = interpolateFacesAt(frames, timeMs)
        if (faces.isNotEmpty()) {
            // Focus on largest (most prominent / speaking) face
            val primary = faces.maxByOrNull { it.width * it.height }
            if (primary != null) {
                return primary.centerX.coerceIn(0.1f, 0.9f)
            }
        }

        // Hold nearest known face center to prevent snapping abruptly back to center
        val nearestWithFace = frames
            .filter { it.faces.isNotEmpty() }
            .minByOrNull { kotlin.math.abs(it.timeMs - timeMs) }
        return nearestWithFace?.faces
            ?.maxByOrNull { it.width * it.height }
            ?.centerX
            ?.coerceIn(0.1f, 0.9f)
            ?: 0.5f
    }

    private fun smoothFaceKeyframes(raw: List<FaceTrackFrame>): List<FaceTrackFrame> {
        if (raw.size <= 2) return raw
        val alpha = 0.42f // Exponential smoothing factor (lower = smoother panning)
        var prevPrimaryCenterX: Float? = null

        return raw.map { frame ->
            if (frame.faces.isEmpty()) return@map frame
            val sorted = frame.faces.sortedByDescending { it.width * it.height }
            val primary = sorted.first()
            val smoothedCenterX = prevPrimaryCenterX?.let { prevX ->
                prevX + (primary.centerX - prevX) * alpha
            } ?: primary.centerX
            prevPrimaryCenterX = smoothedCenterX

            val halfW = primary.width / 2f
            val smoothedPrimary = primary.copy(
                left = (smoothedCenterX - halfW).coerceIn(0f, 1f),
                right = (smoothedCenterX + halfW).coerceIn(0f, 1f)
            )
            frame.copy(faces = listOf(smoothedPrimary) + sorted.drop(1))
        }
    }

    private fun Face.toNormalizedRect(imageWidth: Float, imageHeight: Float): NormalizedFaceRect? {
        val box = boundingBox
        // Slight generous padding so chin/forehead stay fully covered for privacy blur
        val padX = box.width() * 0.14f
        val padY = box.height() * 0.18f
        val left = ((box.left - padX) / imageWidth).coerceIn(0f, 1f)
        val top = ((box.top - padY) / imageHeight).coerceIn(0f, 1f)
        val right = ((box.right + padX) / imageWidth).coerceIn(0f, 1f)
        val bottom = ((box.bottom + padY) / imageHeight).coerceIn(0f, 1f)
        return if (right - left > 0.01f && bottom - top > 0.01f) {
            NormalizedFaceRect(left, top, right, bottom)
        } else {
            null
        }
    }

    private fun scaleForDetection(source: Bitmap): Bitmap {
        if (source.width <= TARGET_FRAME_WIDTH) return source
        val scale = TARGET_FRAME_WIDTH.toFloat() / source.width.toFloat()
        val targetHeight = (source.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, TARGET_FRAME_WIDTH, targetHeight, true)
    }

    private fun lerp(start: Float, end: Float, fraction: Float): Float {
        return start + (end - start) * fraction
    }

    private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { error ->
            if (cont.isActive) cont.resumeWithException(error)
        }
        addOnCanceledListener {
            cont.cancel()
        }
    }
}
