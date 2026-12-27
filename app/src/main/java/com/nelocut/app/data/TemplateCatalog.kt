package com.nelocut.app.data

import androidx.compose.runtime.Immutable
import com.nelocut.app.model.ReframeRatio
import com.nelocut.app.model.TransitionType

enum class TemplateCategory(val label: String) {
    ALL("All"),
    TIKTOK_VIRAL("TikTok Viral"),
    BEAT_SYNC("Beat Sync"),
    PHOTO_DUMP("Photo Dump"),
    TRAVEL("Travel"),
    TECH_REVIEW("Tech Review")
}

@Immutable
data class TemplateSlotSpec(
    val durationMs: Long,
    val speed: Float,
    val transitionAfter: TransitionType
)

@Immutable
data class VideoTemplate(
    val id: String,
    val title: String,
    val category: TemplateCategory,
    val clipCount: Int,
    val aspectRatio: ReframeRatio,
    val previewHeightDp: Int,
    val accentHexStart: Long,
    val accentHexEnd: Long,
    val slots: List<TemplateSlotSpec>
) {
    val totalDurationMs: Long get() = slots.sumOf { (it.durationMs / it.speed.coerceIn(0.25f, 4f)).toLong() }
    val totalDurationSec: Int get() = (totalDurationMs / 1000L).toInt().coerceAtLeast(1)
}

/**
 * Infinite paginated catalog of free, offline-ready video templates.
 * Generates fresh template combinations seamlessly as the user scrolls.
 */
object TemplateCatalog {

    private data class Seed(
        val title: String,
        val category: TemplateCategory,
        val ratio: ReframeRatio,
        val clipCount: Int,
        val heightDp: Int,
        val colorA: Long,
        val colorB: Long,
        val durations: List<Long>,
        val speeds: List<Float>,
        val transitions: List<TransitionType>
    )

    private val seeds = listOf(
        Seed(
            title = "Viral Hook Flash",
            category = TemplateCategory.TIKTOK_VIRAL,
            ratio = ReframeRatio.VERTICAL_9_16,
            clipCount = 4,
            heightDp = 240,
            colorA = 0xFF1C418A,
            colorB = 0xFF3E68C8,
            durations = listOf(1800L, 2200L, 1600L, 3400L),
            speeds = listOf(1.25f, 1.0f, 1.5f, 0.85f),
            transitions = listOf(TransitionType.FLASH, TransitionType.WHIP, TransitionType.ZOOM_IN, TransitionType.CUT)
        ),
        Seed(
            title = "Beat Drop Sync",
            category = TemplateCategory.BEAT_SYNC,
            ratio = ReframeRatio.VERTICAL_9_16,
            clipCount = 6,
            heightDp = 210,
            colorA = 0xFF1E4C5C,
            colorB = 0xFF35819A,
            durations = listOf(1200L, 1200L, 1400L, 1000L, 1600L, 2600L),
            speeds = listOf(1.0f, 1.5f, 1.0f, 2.0f, 0.75f, 1.0f),
            transitions = listOf(TransitionType.ZOOM_IN, TransitionType.WHIP, TransitionType.FLASH, TransitionType.SLIDE_LEFT, TransitionType.CROSSFADE, TransitionType.CUT)
        ),
        Seed(
            title = "Weekend Photo Dump",
            category = TemplateCategory.PHOTO_DUMP,
            ratio = ReframeRatio.PORTRAIT_4_5,
            clipCount = 5,
            heightDp = 195,
            colorA = 0xFF3A455A,
            colorB = 0xFF637696,
            durations = listOf(2200L, 2200L, 2200L, 2200L, 3000L),
            speeds = listOf(1.0f, 1.0f, 1.0f, 1.0f, 1.0f),
            transitions = listOf(TransitionType.CROSSFADE, TransitionType.SLIDE_LEFT, TransitionType.CROSSFADE, TransitionType.SLIDE_LEFT, TransitionType.CUT)
        ),
        Seed(
            title = "City Escape Reel",
            category = TemplateCategory.TRAVEL,
            ratio = ReframeRatio.VERTICAL_9_16,
            clipCount = 5,
            heightDp = 260,
            colorA = 0xFF285549,
            colorB = 0xFF478A78,
            durations = listOf(2500L, 2000L, 2500L, 2000L, 3500L),
            speeds = listOf(0.8f, 1.25f, 1.0f, 1.5f, 0.7f),
            transitions = listOf(TransitionType.CROSSFADE, TransitionType.ZOOM_IN, TransitionType.WHIP, TransitionType.CROSSFADE, TransitionType.CUT)
        ),
        Seed(
            title = "60s Gadget Review",
            category = TemplateCategory.TECH_REVIEW,
            ratio = ReframeRatio.LANDSCAPE_16_9,
            clipCount = 4,
            heightDp = 180,
            colorA = 0xFF3E355E,
            colorB = 0xFF6A5C9E,
            durations = listOf(3000L, 4000L, 3500L, 4500L),
            speeds = listOf(1.0f, 1.0f, 1.25f, 1.0f),
            transitions = listOf(TransitionType.SLIDE_LEFT, TransitionType.CROSSFADE, TransitionType.ZOOM_IN, TransitionType.CUT)
        ),
        Seed(
            title = "Fast Whip Transition",
            category = TemplateCategory.TIKTOK_VIRAL,
            ratio = ReframeRatio.VERTICAL_9_16,
            clipCount = 5,
            heightDp = 225,
            colorA = 0xFF5C2C35,
            colorB = 0xFF9C4D5C,
            durations = listOf(1600L, 1400L, 1800L, 1400L, 2800L),
            speeds = listOf(1.5f, 1.0f, 1.75f, 1.0f, 0.8f),
            transitions = listOf(TransitionType.WHIP, TransitionType.WHIP, TransitionType.FLASH, TransitionType.WHIP, TransitionType.CUT)
        ),
        Seed(
            title = "Minimal Unboxing",
            category = TemplateCategory.TECH_REVIEW,
            ratio = ReframeRatio.SQUARE_1_1,
            clipCount = 4,
            heightDp = 200,
            colorA = 0xFF2B3F52,
            colorB = 0xFF4D6F8F,
            durations = listOf(2800L, 2400L, 3200L, 3000L),
            speeds = listOf(1.0f, 1.5f, 1.0f, 0.85f),
            transitions = listOf(TransitionType.CROSSFADE, TransitionType.SLIDE_LEFT, TransitionType.CROSSFADE, TransitionType.CUT)
        ),
        Seed(
            title = "Strobe Pulse Edit",
            category = TemplateCategory.BEAT_SYNC,
            ratio = ReframeRatio.VERTICAL_9_16,
            clipCount = 7,
            heightDp = 250,
            colorA = 0xFF47335E,
            colorB = 0xFF7B5EA3,
            durations = listOf(1000L, 1000L, 1200L, 1000L, 1200L, 1400L, 2400L),
            speeds = listOf(1.25f, 1.5f, 1.0f, 1.75f, 1.0f, 1.25f, 0.65f),
            transitions = listOf(TransitionType.FLASH, TransitionType.ZOOM_IN, TransitionType.FLASH, TransitionType.WHIP, TransitionType.FLASH, TransitionType.CROSSFADE, TransitionType.CUT)
        )
    )

    private val editionTags = listOf("Pro", "Smooth", "Dynamic", "Clean", "Trend", "Remix", "Turbo", "Cinema")

    fun loadPage(page: Int, pageSize: Int = 8): List<VideoTemplate> {
        val result = ArrayList<VideoTemplate>(pageSize)
        val startIndex = page * pageSize
        for (i in 0 until pageSize) {
            val globalIdx = startIndex + i
            val seed = seeds[globalIdx % seeds.size]
            val cycle = globalIdx / seeds.size
            val suffix = if (cycle == 0) "" else " · ${editionTags[(cycle + i) % editionTags.size]} #${cycle + 1}"
            val slots = (0 until seed.clipCount).map { slotIdx ->
                val baseDur = seed.durations[slotIdx % seed.durations.size]
                val speedAdjust = if (cycle % 2 == 1) 1.15f else 1.0f
                val spd = (seed.speeds[slotIdx % seed.speeds.size] * speedAdjust).coerceIn(0.5f, 2.5f)
                val tr = seed.transitions[slotIdx % seed.transitions.size]
                TemplateSlotSpec(durationMs = baseDur, speed = spd, transitionAfter = tr)
            }
            val heightJitter = if ((globalIdx % 3) == 0) 24 else if ((globalIdx % 3) == 1) -14 else 0
            result.add(
                VideoTemplate(
                    id = "tpl_p${page}_$globalIdx",
                    title = "${seed.title}$suffix",
                    category = seed.category,
                    clipCount = seed.clipCount,
                    aspectRatio = seed.ratio,
                    previewHeightDp = (seed.heightDp + heightJitter).coerceIn(170, 275),
                    accentHexStart = seed.colorA,
                    accentHexEnd = seed.colorB,
                    slots = slots
                )
            )
        }
        return result
    }
}
