package com.nelocut.app.data

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.nelocut.app.model.VideoProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object VideoMetadataHelper {

    suspend fun createProjectFromUri(
        context: Context,
        uri: Uri
    ): VideoProject = withContext(Dispatchers.IO) {
        val projectId = UUID.randomUUID().toString()
        var displayName = "Clip nou"
        var sizeBytes = 0L

        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) {
                        val rawName = cursor.getString(nameIdx)
                        if (!rawName.isNullOrBlank()) {
                            displayName = rawName.substringBeforeLast(".")
                        }
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        sizeBytes = cursor.getLong(sizeIdx)
                    }
                }
            }
        }

        var durationMs = 0L
        var width = 1920
        var height = 1080
        var thumbnailPath: String? = null
        var sourceFps = 30f
        var sourceCodec = "—"

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            durationMs = retriever.extractMetadata(
                MediaMetadataRetriever.METADATA_KEY_DURATION
            )?.toLongOrNull() ?: 0L

            val rawWidth = retriever.extractMetadata(
                MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH
            )?.toIntOrNull() ?: 0
            val rawHeight = retriever.extractMetadata(
                MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT
            )?.toIntOrNull() ?: 0
            val rotation = retriever.extractMetadata(
                MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION
            )?.toIntOrNull() ?: 0
            val frameRateMeta = retriever.extractMetadata(
                MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE
            )?.toFloatOrNull()
            if (frameRateMeta != null && frameRateMeta > 1f) {
                sourceFps = frameRateMeta
            }

            if (rawWidth > 0 && rawHeight > 0) {
                if (rotation == 90 || rotation == 270) {
                    width = rawHeight
                    height = rawWidth
                } else {
                    width = rawWidth
                    height = rawHeight
                }
            }

            val frameTimeUs = if (durationMs > 2000L) 1_000_000L else (durationMs * 1000L / 2L)
            val bitmap = retriever.getFrameAtTime(
                frameTimeUs,
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC
            )
            if (bitmap != null) {
                thumbnailPath = saveThumbnail(context, projectId, bitmap)
                bitmap.recycle()
            }
        } catch (_: Throwable) {
            // Gracefully keep fallback metadata if a provider restricts frame extraction
        } finally {
            runCatching { retriever.release() }
        }

        // Extract codec MIME and precise FPS via MediaExtractor
        val extractor = android.media.MediaExtractor()
        try {
            extractor.setDataSource(context, uri, null)
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(android.media.MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("video/")) {
                    sourceCodec = when {
                        mime.contains("hevc", true) -> "HEVC (H.265)"
                        mime.contains("avc", true) -> "H.264 (AVC)"
                        mime.contains("av01", true) -> "AV1"
                        mime.contains("vp9", true) -> "VP9"
                        else -> mime.removePrefix("video/").uppercase()
                    }
                    if (format.containsKey(android.media.MediaFormat.KEY_FRAME_RATE)) {
                        runCatching {
                            sourceFps = format.getInteger(android.media.MediaFormat.KEY_FRAME_RATE).toFloat()
                        }.onFailure {
                            runCatching {
                                sourceFps = format.getFloat(android.media.MediaFormat.KEY_FRAME_RATE)
                            }
                        }
                    }
                    break
                }
            }
        } catch (_: Throwable) {
            // Fallback cleanly if restricted
        } finally {
            runCatching { extractor.release() }
        }

        VideoProject(
            id = projectId,
            title = displayName,
            videoUri = uri.toString(),
            thumbnailPath = thumbnailPath,
            durationMs = durationMs,
            width = width,
            height = height,
            sizeBytes = sizeBytes,
            lastEditedMillis = System.currentTimeMillis(),
            trimStartMs = 0L,
            trimEndMs = durationMs,
            sourceFps = sourceFps.coerceIn(1f, 240f),
            sourceCodec = sourceCodec
        )
    }

    suspend fun extractTimelineFrames(
        context: Context,
        uriString: String,
        durationMs: Long,
        frameCount: Int = 8
    ): List<Bitmap> = withContext(Dispatchers.IO) {
        if (uriString.isBlank() || durationMs <= 0L) return@withContext emptyList()
        val frames = mutableListOf<Bitmap>()
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, Uri.parse(uriString))
            val stepMs = (durationMs / frameCount.coerceAtLeast(1)).coerceAtLeast(250L)
            for (index in 0 until frameCount) {
                val timeUs = (index * stepMs).coerceAtMost(durationMs) * 1000L
                val frame = retriever.getFrameAtTime(
                    timeUs,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                )
                if (frame != null) {
                    val scaled = scaleBitmapForStrip(frame, targetHeight = 112)
                    if (scaled !== frame) frame.recycle()
                    frames.add(scaled)
                }
            }
        } catch (_: Throwable) {
            // Return whatever frames succeeded; timeline gracefully displays tonal cells otherwise
        } finally {
            runCatching { retriever.release() }
        }
        frames
    }

    private fun scaleBitmapForStrip(source: Bitmap, targetHeight: Int): Bitmap {
        if (source.height <= targetHeight) return source
        val aspect = source.width.toFloat() / source.height.toFloat().coerceAtLeast(1f)
        val targetWidth = (targetHeight * aspect).toInt().coerceAtLeast(48)
        return Bitmap.createScaledBitmap(source, targetWidth, targetHeight, true)
    }

    private fun saveThumbnail(context: Context, projectId: String, source: Bitmap): String? {
        return runCatching {
            val dir = File(context.filesDir, "thumbnails").apply { mkdirs() }
            val file = File(dir, "$projectId.jpg")
            val scaled = if (source.width > 480) {
                val ratio = 480f / source.width.toFloat()
                Bitmap.createScaledBitmap(
                    source,
                    480,
                    (source.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                source
            }
            FileOutputStream(file).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            if (scaled !== source) scaled.recycle()
            file.absolutePath
        }.getOrNull()
    }
}
