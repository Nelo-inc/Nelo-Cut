package com.nelocut.app.model

import androidx.compose.runtime.Immutable
import java.util.UUID
import kotlin.math.PI
import kotlin.math.cos

enum class SpeedRampPreset(val label: String, val description: String) {
    NONE("Constant", "Uniform speed across the segment"),
    HERO("Hero", "Dramatic slow-motion in the middle"),
    BULLET("Bullet", "Fast entry, slow focus, fast exit"),
    MONTAGE("Montage", "Rhythmic accelerations for vlogs"),
    JUMP_CUT("Jump Cut", "Dynamic jumps 1× → 2.5× → 1×");

    /**
     * Evaluates instantaneous playback speed at normalized clip progress [t] in 0f..1f.
     */
    fun speedAt(t: Float, baseSpeed: Float = 1f): Float {
        val x = t.coerceIn(0f, 1f)
        val curve = when (this) {
            NONE -> 1f
            HERO -> when {
                x < 0.25f -> 1.8f
                x < 0.70f -> 0.45f
                else -> 1.8f
            }
            BULLET -> {
                val bell = 0.5f * (1f + cos(2f * PI.toFloat() * (x - 0.5f)))
                (2.6f - 2.1f * bell).coerceIn(0.35f, 3.0f)
            }
            MONTAGE -> when {
                x < 0.20f -> 2.2f
                x < 0.40f -> 0.8f
                x < 0.65f -> 2.4f
                x < 0.85f -> 0.75f
                else -> 1.8f
            }
            JUMP_CUT -> if ((x * 4f).toInt() % 2 == 0) 1.0f else 2.5f
        }
        return (curve * baseSpeed).coerceIn(0.25f, 4.0f)
    }
}

enum class TransitionType(val label: String) {
    CUT("Cut"),
    CROSSFADE("Crossfade"),
    SLIDE_LEFT("Slide Left"),
    ZOOM_IN("Zoom In"),
    WHIP("Whip"),
    FLASH("Flash"),
    DIP_COLOR("Dip Color"),
    SLIDE_RIGHT("Slide Right"),
    WIPE("Wipe"),
    ZOOM("Zoom")
}

enum class KeyframeProperty(val label: String, val unit: String, val min: Float, val max: Float, val default: Float) {
    POSITION_X("Position X", "%", -100f, 100f, 0f),
    POSITION_Y("Position Y", "%", -100f, 100f, 0f),
    SCALE("Scale", "×", 0.5f, 3.0f, 1.0f),
    ROTATION("Rotation", "°", -180f, 180f, 0f),
    OPACITY("Opacity", "%", 0f, 100f, 100f),
    VOLUME("Volume", "%", 0f, 200f, 100f),
    EXPOSURE("Exposure", "", -1f, 1f, 0f)
}

enum class KeyframeInterpolation(val label: String) {
    LINEAR("Linear"),
    SMOOTH("Smooth"),
    EASE_IN_OUT("Ease In-Out")
}

enum class ClipAnimationPreset(val label: String) {
    NONE("None"),
    SLIDE("Slide"),
    POP("Pop"),
    FADE("Fade"),
    SHAKE("Shake"),
    GLITCH("Glitch"),
    ZOOM("Zoom")
}

enum class TextStyleType(val label: String) {
    TONAL_PILL("Pill"),
    OUTLINE("Outline"),
    SHADOW("Shadow"),
    SIMPLE("Simple")
}

enum class StickerKind(val label: String) {
    SHAPE_BADGE("Shape / Badge"),
    EMOJI("Emoji"),
    IMAGE_LOGO("Logo / Image")
}

enum class OverlayMediaType(val label: String) {
    IMAGE("Image"),
    VIDEO("Video")
}

enum class AudioTrackKind(val label: String) {
    MUSIC("Music"),
    VOICEOVER("Voiceover"),
    SFX("SFX")
}

enum class NoiseReductionPreset(val label: String, val gateThresholdDb: Float) {
    OFF("Off", -90f),
    LIGHT("Light", -48f),
    MEDIUM("Medium", -38f),
    STRONG("Strong", -30f)
}

enum class EqPreset(val label: String, val bass: Float, val vocal: Float, val treble: Float) {
    FLAT("Flat", 0f, 0f, 0f),
    VOICE_CLARITY("Voice Clarity", -2f, 4f, 2f),
    BASS_BOOST("Bass Boost", 5f, 0f, 1f),
    WARM("Warm", 3f, 2f, -1f),
    PODCAST("Podcast", -1f, 5f, 3f)
}

enum class ColorFilterPreset(
    val label: String,
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val saturation: Float = 0f,
    val temperature: Float = 0f,
    val tint: Float = 0f,
    val vignette: Float = 0f,
    val fade: Float = 0f
) {
    NATURAL("Natural"),
    CINEMA("Cinema", brightness = -0.04f, contrast = 0.22f, saturation = -0.10f, temperature = 0.14f, vignette = 0.28f),
    VIVID("Vivid", brightness = 0.05f, contrast = 0.16f, saturation = 0.38f, temperature = 0.04f),
    BLACK_WHITE("B&W", brightness = 0.02f, contrast = 0.24f, saturation = -1.0f),
    RETRO("Retro", brightness = 0.04f, contrast = -0.05f, saturation = -0.22f, temperature = 0.26f, tint = 0.08f, vignette = 0.32f, fade = 0.22f),
    NOIR("Noir", brightness = -0.08f, contrast = 0.45f, saturation = -1.0f, vignette = 0.55f)
}

enum class VisualEffectType(val label: String) {
    NONE("None"),
    VHS_CRT("VHS / CRT"),
    CHROMATIC_ABERRATION("Chromatic Aberration"),
    FILM_GRAIN("Film Grain"),
    MOTION_BLUR("Motion Blur"),
    GLITCH("Glitch")
}

enum class MaskShape(val label: String) {
    NONE("None"),
    RECTANGLE("Rectangle"),
    CIRCLE("Circle"),
    FEATHER_OVAL("Feather Oval")
}

/**
 * Identifies which element on any track is currently selected in the CapCut-style multi-track timeline.
 */
sealed class TimelineSelection {
    data class MainClip(val id: String) : TimelineSelection()
    data class Overlay(val id: String) : TimelineSelection()
    data class Audio(val id: String) : TimelineSelection()
    data class Text(val id: String) : TimelineSelection()
    data class Sticker(val id: String) : TimelineSelection()
}

@Immutable
data class Keyframe(
    val id: String = UUID.randomUUID().toString(),
    val timeMs: Long,
    val property: KeyframeProperty,
    val value: Float,
    val interpolation: KeyframeInterpolation = KeyframeInterpolation.SMOOTH
)

@Immutable
data class TimelineClip(
    val id: String = UUID.randomUUID().toString(),
    val startMs: Long,
    val endMs: Long,
    val sourceStartMs: Long = startMs,
    val sourceEndMs: Long = endMs,
    val sourceUri: String? = null,
    val speed: Float = 1.0f,
    val speedRampPreset: SpeedRampPreset = SpeedRampPreset.NONE,
    val isReversed: Boolean = false,
    val isFreezeFrame: Boolean = false,
    val freezeDurationMs: Long = 0L,
    val freezeAtSourceMs: Long = 0L,
    val transitionAfter: TransitionType = TransitionType.CUT,
    val transitionDurationMs: Long = 400L,
    val animation: ClipAnimationPreset = ClipAnimationPreset.NONE,
    val volume: Float = 1.0f,
    val opacity: Float = 1.0f,
    val keyframes: List<Keyframe> = emptyList()
) {
    val durationMs: Long get() = (endMs - startMs).coerceAtLeast(0L)
    val sourceDurationMs: Long get() = (sourceEndMs - sourceStartMs).coerceAtLeast(0L)
}

@Immutable
data class TimelineMarker(
    val id: String = UUID.randomUUID().toString(),
    val timeMs: Long,
    val note: String
)

@Immutable
data class OverlayItem(
    val id: String = UUID.randomUUID().toString(),
    val type: OverlayMediaType = OverlayMediaType.IMAGE,
    val title: String = "Overlay",
    val uriString: String,
    val startMs: Long = 0L,
    val endMs: Long = 5000L,
    val x: Float = 0.5f,
    val y: Float = 0.35f,
    val scale: Float = 0.45f,
    val opacity: Float = 1.0f,
    val rotationDeg: Float = 0f,
    val cornerRadiusDp: Float = 16f
) {
    val durationMs: Long get() = (endMs - startMs).coerceAtLeast(0L)
}

@Immutable
data class TextOverlayItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val startMs: Long = 0L,
    val endMs: Long = 5000L,
    val x: Float = 0.5f,
    val y: Float = 0.78f,
    val scale: Float = 1.0f,
    val rotationDeg: Float = 0f,
    val style: TextStyleType = TextStyleType.TONAL_PILL,
    val fontFamily: String = "Sans",
    val fontPath: String? = null,
    val colorHex: Long = 0xFFE2E4EC,
    val align: String = "Center",
    val animation: ClipAnimationPreset = ClipAnimationPreset.FADE
)

@Immutable
data class SubtitleCue(
    val id: String = UUID.randomUUID().toString(),
    val startMs: Long,
    val endMs: Long,
    val text: String
)

@Immutable
data class StickerItem(
    val id: String = UUID.randomUUID().toString(),
    val kind: StickerKind = StickerKind.EMOJI,
    val symbol: String = "✨",
    val imageUri: String? = null,
    val startMs: Long = 0L,
    val endMs: Long = 10_000L,
    val x: Float = 0.82f,
    val y: Float = 0.16f,
    val scale: Float = 1.0f,
    val opacity: Float = 0.9f,
    val isWatermark: Boolean = false
)

@Immutable
data class AudioTrackItem(
    val id: String = UUID.randomUUID().toString(),
    val kind: AudioTrackKind,
    val title: String,
    val uriString: String,
    val startMs: Long = 0L,
    val endMs: Long = 10_000L,
    val volume: Float = 0.8f,
    val fadeInSec: Float = 0f,
    val fadeOutSec: Float = 0f,
    val isMuted: Boolean = false
)

@Immutable
data class AudioMasteringSettings(
    val originalVolume: Float = 1.0f,
    val originalMuted: Boolean = false,
    val originalFadeInSec: Float = 0f,
    val originalFadeOutSec: Float = 0f,
    val noiseReduction: NoiseReductionPreset = NoiseReductionPreset.OFF,
    val voiceBoost: Boolean = false,
    val targetLufs: Float = -14f,
    val eqPreset: EqPreset = EqPreset.FLAT,
    val eqBassDb: Float = 0f,
    val eqVocalDb: Float = 0f,
    val eqTrebleDb: Float = 0f
)

@Immutable
data class ColorAdjustments(
    val preset: ColorFilterPreset = ColorFilterPreset.NATURAL,
    val brightness: Float = 0f,    // -1..1
    val contrast: Float = 0f,      // -1..1
    val saturation: Float = 0f,    // -1..1
    val temperature: Float = 0f,   // -1..1
    val tint: Float = 0f,          // -1..1
    val vignette: Float = 0f,      // 0..1
    val sharpness: Float = 0f,     // 0..1
    val fade: Float = 0f,          // 0..1
    val lutPath: String? = null,
    val lutName: String? = null,
    val lutIntensity: Float = 0.7f,
    val visualEffect: VisualEffectType = VisualEffectType.NONE,
    val effectIntensity: Float = 0.5f,
    val splitBeforeAfter: Boolean = false
) {
    val hasActiveAdjustments: Boolean
        get() = preset != ColorFilterPreset.NATURAL ||
            brightness != 0f || contrast != 0f || saturation != 0f ||
            temperature != 0f || tint != 0f || vignette != 0f ||
            sharpness != 0f || fade != 0f || lutPath != null ||
            visualEffect != VisualEffectType.NONE
}

@Immutable
data class MaskSettings(
    val enabled: Boolean = false,
    val shape: MaskShape = MaskShape.RECTANGLE,
    val centerX: Float = 0.5f,
    val centerY: Float = 0.5f,
    val width: Float = 0.65f,
    val height: Float = 0.55f,
    val feather: Float = 0.15f,
    val invert: Boolean = false
)

@Immutable
data class ManualBlurRegion(
    val id: String = UUID.randomUUID().toString(),
    val label: String = "Zone 1",
    val startMs: Long = 0L,
    val endMs: Long = 60_000L,
    val left: Float = 0.3f,
    val top: Float = 0.35f,
    val right: Float = 0.7f,
    val bottom: Float = 0.55f,
    val intensity: Float = 0.8f
)

@Immutable
data class ExportHistoryEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestampMs: Long = System.currentTimeMillis(),
    val projectTitle: String,
    val estimatedMb: Double,
    val finalSizeBytes: Long,
    val resolutionLabel: String,
    val fps: Int,
    val codec: String,
    val savedUri: String? = null
)

@Immutable
data class TrackVisibility(
    val videoExpanded: Boolean = true,
    val overlayExpanded: Boolean = true,
    val textExpanded: Boolean = true,
    val audioExpanded: Boolean = true
)

object KeyframeEvaluator {
    fun evaluate(
        keyframes: List<Keyframe>,
        property: KeyframeProperty,
        timeMs: Long,
        fallback: Float = property.default
    ): Float {
        val matching = keyframes
            .filter { it.property == property }
            .sortedBy { it.timeMs }
        if (matching.isEmpty()) return fallback
        if (timeMs <= matching.first().timeMs) return matching.first().value
        if (timeMs >= matching.last().timeMs) return matching.last().value

        val nextIdx = matching.indexOfFirst { it.timeMs >= timeMs }
        val a = matching[nextIdx - 1]
        val b = matching[nextIdx]
        val span = (b.timeMs - a.timeMs).coerceAtLeast(1L)
        val rawT = ((timeMs - a.timeMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        val easedT = when (a.interpolation) {
            KeyframeInterpolation.LINEAR -> rawT
            KeyframeInterpolation.SMOOTH -> rawT * rawT * (3f - 2f * rawT)
            KeyframeInterpolation.EASE_IN_OUT -> (0.5f - 0.5f * cos(PI.toFloat() * rawT))
        }
        return a.value + (b.value - a.value) * easedT
    }
}
