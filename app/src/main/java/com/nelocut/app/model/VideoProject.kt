package com.nelocut.app.model

import androidx.compose.runtime.Immutable
import kotlin.math.roundToInt

enum class StudioTool(val label: String) {
    // Original v1.0 tools (preserved first & intact)
    EXPORT_MB("Export MB"),
    CLEAN_CUT("Clean Cut"),
    AUTO_BLUR("Auto-Blur"),
    AUTO_REFRAME("Auto-Reframe"),
    // v3.0 Core Editing & Overlay
    SPLIT("Split"),
    DELETE("Delete"),
    OVERLAY("Overlay"),
    // v2.0 Advanced Timeline
    SPEED("Speed"),
    TRANSFORM("Transform"),
    FREEZE("Freeze"),
    REVERSE("Reverse"),
    // v2.0 Keyframes & Transitions
    KEYFRAMES("Keyframes"),
    TRANSITIONS("Transitions"),
    // v2.0 Text, Subtitles & Stickers
    TEXT("Text"),
    SUBTITLES("Subtitles"),
    STICKERS("Stickers"),
    // v2.0 Audio, Voiceover & Mastering
    AUDIO("Audio"),
    VOICEOVER("Voiceover"),
    AUDIO_CLEAN("Audio Clean"),
    // v2.0 Color, LUT & Effects
    ADJUST("Adjust"),
    LUT_EFFECTS("LUT/Effects"),
    // v2.0 Mask & Media Diagnostics
    MASK("Mask"),
    INFO("Media Info"),
    // v5.0 Offline AI Director
    AI_DIRECTOR("AI Auto-Edit")
}

enum class ReframeRatio(val label: String, val ratio: Float?) {
    ORIGINAL("Original", null),
    VERTICAL_9_16("9:16", 9f / 16f),
    PORTRAIT_4_5("4:5", 4f / 5f),
    SQUARE_1_1("1:1", 1f),
    LANDSCAPE_16_9("16:9", 16f / 9f),
    CINEMA_21_9("21:9", 21f / 9f)
}

enum class ExportPreset(val label: String) {
    CUSTOM_MB("Target MB"),
    WHATSAPP_STATUS("WhatsApp Status"),
    INSTAGRAM_REELS("Instagram Reels 1080p 60fps"),
    ARCHIVE_HEVC("Archive H.265 (HEVC)")
}

@Immutable
data class TimeRangeMs(
    val startMs: Long,
    val endMs: Long
) {
    val durationMs: Long get() = (endMs - startMs).coerceAtLeast(0L)
}

@Immutable
data class NormalizedFaceRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val centerX: Float get() = ((left + right) / 2f).coerceIn(0f, 1f)
    val centerY: Float get() = ((top + bottom) / 2f).coerceIn(0f, 1f)
    val width: Float get() = (right - left).coerceAtLeast(0f)
    val height: Float get() = (bottom - top).coerceAtLeast(0f)
}

@Immutable
data class FaceTrackFrame(
    val timeMs: Long,
    val faces: List<NormalizedFaceRect>
)

@Immutable
data class ExportBitrateEstimate(
    val targetSizeMb: Int,
    val safeTargetKb: Double,
    val totalBitrateKbps: Int,
    val audioBitrateKbps: Int,
    val videoBitrateKbps: Int,
    val videoBitrateBps: Int,
    val estimatedFinalMb: Double
)

object ExportBitrateCalculator {
    private const val SAFETY_MARGIN_FACTOR = 0.95 // 5% safety margin so output never exceeds limit

    /**
     * Formula:
     *   video_bitrate_kbps = ((target_size_KB * 8) / duration_seconds) - audio_bitrate_kbps
     * with a 5% container/muxer safety margin.
     */
    fun calculate(
        targetMb: Int,
        durationMs: Long,
        audioBitrateKbps: Int = 128
    ): ExportBitrateEstimate {
        val clampedTargetMb = targetMb.coerceIn(2, 500)
        val durationSec = (durationMs / 1000.0).coerceAtLeast(1.0)
        val targetKb = clampedTargetMb * 1024.0
        val safeTargetKb = targetKb * SAFETY_MARGIN_FACTOR
        val totalBitrateKbps = (safeTargetKb * 8.0) / durationSec
        val effectiveAudioKbps = audioBitrateKbps.coerceIn(48, 256)
            .coerceAtMost((totalBitrateKbps * 0.35).toInt().coerceAtLeast(48))
        val videoBitrateKbps = (totalBitrateKbps - effectiveAudioKbps)
            .roundToInt()
            .coerceIn(120, 40_000)
        val estimatedFinalMb = ((videoBitrateKbps + effectiveAudioKbps) * durationSec) / (8.0 * 1024.0)

        return ExportBitrateEstimate(
            targetSizeMb = clampedTargetMb,
            safeTargetKb = safeTargetKb,
            totalBitrateKbps = totalBitrateKbps.roundToInt(),
            audioBitrateKbps = effectiveAudioKbps,
            videoBitrateKbps = videoBitrateKbps,
            videoBitrateBps = videoBitrateKbps * 1000,
            estimatedFinalMb = estimatedFinalMb
        )
    }
}

@Immutable
data class VideoProject(
    val id: String,
    val title: String,
    val videoUri: String,
    val thumbnailPath: String? = null,
    val durationMs: Long = 0L,
    val width: Int = 1920,
    val height: Int = 1080,
    val sizeBytes: Long = 0L,
    val lastEditedMillis: Long = System.currentTimeMillis(),
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = durationMs,
    val exportPreset: ExportPreset = ExportPreset.CUSTOM_MB,
    val exportTargetMb: Int = 25,
    val exportCodec: String = "H.264",
    val exportQuality: String = "Balanced",
    val exportMaxHeight: Int? = null,
    val exportTargetFps: Int? = null,
    val exportStripMetadata: Boolean = true,
    val cleanCutEnabled: Boolean = false,
    val silenceThresholdDb: Float = -35f,
    val minPauseSec: Float = 0.5f,
    val silenceSegments: List<TimeRangeMs> = emptyList(),
    val keepSegments: List<TimeRangeMs> = emptyList(),
    val autoBlurEnabled: Boolean = false,
    val blurTarget: String = "Faces",
    val blurIntensity: Float = 0.65f,
    val blurStyle: String = "Gaussian",
    val reframeRatio: ReframeRatio = ReframeRatio.ORIGINAL,
    val reframeTracking: String = "Subject",
    val faceTrackFrames: List<FaceTrackFrame> = emptyList(),
    // v2.0 Multi-track timeline, keyframes & transitions
    val clips: List<TimelineClip> = emptyList(),
    val selectedClipId: String? = null,
    val markers: List<TimelineMarker> = emptyList(),
    // v3.0 Overlay / PiP tracks
    val overlays: List<OverlayItem> = emptyList(),
    // v2.0 Text, subtitles & stickers/watermark
    val textOverlays: List<TextOverlayItem> = emptyList(),
    val subtitles: List<SubtitleCue> = emptyList(),
    val stickers: List<StickerItem> = emptyList(),
    // v2.0 Audio tracks & mastering
    val audioTracks: List<AudioTrackItem> = emptyList(),
    val audioMastering: AudioMasteringSettings = AudioMasteringSettings(),
    // v2.0 Transform, speed & color/LUT/effects
    val rotationDeg: Int = 0,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val cropZoom: Float = 1f,
    val cropPanX: Float = 0f,
    val cropPanY: Float = 0f,
    val playbackSpeed: Float = 1f,
    val speedRampPreset: SpeedRampPreset = SpeedRampPreset.NONE,
    val colorAdjustments: ColorAdjustments = ColorAdjustments(),
    // v2.0 Extended AI blur & mask
    val blurMode: String = "Faces",
    val manualBlurRegions: List<ManualBlurRegion> = emptyList(),
    val maskSettings: MaskSettings = MaskSettings(),
    // v2.0 Extended export & diagnostics
    val exportHdr: Boolean = false,
    val exportAudioBitrateKbps: Int = 128,
    val exportResolutionLabel: String = "Auto",
    val sourceFps: Float = 30f,
    val sourceCodec: String = "—",
    val isDraft: Boolean = true
) {
    val resolutionLabel: String
        get() = when {
            width >= 3840 || height >= 2160 -> "4K"
            width >= 1920 || height >= 1080 -> "1080p"
            width >= 1280 || height >= 720 -> "720p"
            width > 0 && height > 0 -> "${width}×${height}"
            else -> "HD"
        }

    val effectiveTrimEndMs: Long
        get() = if (trimEndMs > trimStartMs) trimEndMs.coerceAtMost(durationMs.coerceAtLeast(trimStartMs)) else durationMs

    val effectiveClips: List<TimelineClip>
        get() = if (clips.isNotEmpty()) {
            clips
        } else {
            val end = effectiveTrimEndMs.coerceAtLeast(trimStartMs + 100L)
            listOf(
                TimelineClip(
                    id = "${id}_main",
                    startMs = 0L,
                    endMs = (end - trimStartMs).coerceAtLeast(100L),
                    sourceStartMs = trimStartMs,
                    sourceEndMs = end,
                    sourceUri = videoUri,
                    speed = playbackSpeed,
                    speedRampPreset = speedRampPreset
                )
            )
        }

    val trimmedDurationMs: Long
        get() = if (clips.isNotEmpty()) {
            clips.sumOf { clip ->
                if (clip.isFreezeFrame) clip.freezeDurationMs.coerceAtLeast(500L)
                else (clip.sourceDurationMs.coerceAtLeast(clip.durationMs) / clip.speed.coerceIn(0.25f, 4f)).toLong()
            }.coerceAtLeast(0L)
        } else if (cleanCutEnabled && keepSegments.isNotEmpty()) {
            (keepSegments.sumOf { it.durationMs } / playbackSpeed.coerceIn(0.25f, 4f)).toLong().coerceAtLeast(0L)
        } else {
            ((effectiveTrimEndMs - trimStartMs) / playbackSpeed.coerceIn(0.25f, 4f)).toLong().coerceAtLeast(0L)
        }

    val totalCutSilenceMs: Long
        get() = silenceSegments.sumOf { it.durationMs }

    val hasAnyActiveTool: Boolean
        get() = cleanCutEnabled || autoBlurEnabled || reframeRatio != ReframeRatio.ORIGINAL ||
            overlays.isNotEmpty() ||
            textOverlays.isNotEmpty() || subtitles.isNotEmpty() || stickers.isNotEmpty() ||
            audioTracks.isNotEmpty() || colorAdjustments.hasActiveAdjustments ||
            maskSettings.enabled || rotationDeg != 0 || flipHorizontal || flipVertical ||
            playbackSpeed != 1f || speedRampPreset != SpeedRampPreset.NONE ||
            clips.size > 1 || manualBlurRegions.isNotEmpty()

    val activeExportSegments: List<TimeRangeMs>
        get() {
            val baseEnd = effectiveTrimEndMs.coerceAtLeast(trimStartMs)
            return if (cleanCutEnabled && keepSegments.isNotEmpty()) {
                keepSegments.mapNotNull { seg ->
                    val start = seg.startMs.coerceAtLeast(trimStartMs)
                    val end = seg.endMs.coerceAtMost(baseEnd)
                    if (end - start >= 120L) TimeRangeMs(start, end) else null
                }.ifEmpty { listOf(TimeRangeMs(trimStartMs, baseEnd)) }
            } else {
                listOf(TimeRangeMs(trimStartMs, baseEnd))
            }
        }
}

fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs.coerceAtLeast(0L)) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}

fun formatPreciseTime(durationMs: Long): String {
    val clamped = durationMs.coerceAtLeast(0L)
    val totalSeconds = clamped / 1000L
    val tenths = (clamped % 1000L) / 100L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format("%02d:%02d.%d", minutes, seconds, tenths)
}

fun formatFileSizeMb(sizeBytes: Long): String {
    if (sizeBytes <= 0L) return "—"
    val mb = sizeBytes.toDouble() / (1024.0 * 1024.0)
    return if (mb >= 100.0) {
        String.format("%.0f MB", mb)
    } else {
        String.format("%.1f MB", mb)
    }
}
