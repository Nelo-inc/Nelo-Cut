package com.nelocut.app.data

import android.content.Context
import com.nelocut.app.model.AudioMasteringSettings
import com.nelocut.app.model.AudioTrackItem
import com.nelocut.app.model.AudioTrackKind
import com.nelocut.app.model.ClipAnimationPreset
import com.nelocut.app.model.ColorAdjustments
import com.nelocut.app.model.ColorFilterPreset
import com.nelocut.app.model.EqPreset
import com.nelocut.app.model.ExportHistoryEntry
import com.nelocut.app.model.ExportPreset
import com.nelocut.app.model.FaceTrackFrame
import com.nelocut.app.model.Keyframe
import com.nelocut.app.model.KeyframeInterpolation
import com.nelocut.app.model.KeyframeProperty
import com.nelocut.app.model.ManualBlurRegion
import com.nelocut.app.model.MaskSettings
import com.nelocut.app.model.MaskShape
import com.nelocut.app.model.NoiseReductionPreset
import com.nelocut.app.model.NormalizedFaceRect
import com.nelocut.app.model.OverlayItem
import com.nelocut.app.model.OverlayMediaType
import com.nelocut.app.model.ReframeRatio
import com.nelocut.app.model.SpeedRampPreset
import com.nelocut.app.model.StickerItem
import com.nelocut.app.model.StickerKind
import com.nelocut.app.model.SubtitleCue
import com.nelocut.app.model.TextOverlayItem
import com.nelocut.app.model.TextStyleType
import com.nelocut.app.model.TimeRangeMs
import com.nelocut.app.model.TimelineClip
import com.nelocut.app.model.TimelineMarker
import com.nelocut.app.model.TransitionType
import com.nelocut.app.model.VideoProject
import com.nelocut.app.model.VisualEffectType
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class ProjectRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isOnboardingCompleted(): Boolean = prefs.getBoolean(KEY_ONBOARDING_DONE, false)

    fun setOnboardingCompleted(completed: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, completed).apply()
    }

    fun getPreferredAspectRatio(): ReframeRatio {
        val name = prefs.getString(KEY_PREFERRED_RATIO, ReframeRatio.ORIGINAL.name)
        return ReframeRatio.entries.firstOrNull { it.name == name } ?: ReframeRatio.ORIGINAL
    }

    fun setPreferredAspectRatio(ratio: ReframeRatio) {
        prefs.edit().putString(KEY_PREFERRED_RATIO, ratio.name).apply()
    }

    fun setActiveDraftId(projectId: String?) {
        prefs.edit().putString(KEY_ACTIVE_DRAFT, projectId).apply()
    }

    fun getLastActiveDraftId(): String? = prefs.getString(KEY_ACTIVE_DRAFT, null)

    fun getDefaultExportResolution(): String =
        prefs.getString(KEY_DEFAULT_RESOLUTION, "1080p") ?: "1080p"

    fun setDefaultExportResolution(resolution: String) {
        prefs.edit().putString(KEY_DEFAULT_RESOLUTION, resolution).apply()
    }

    fun getDefaultExportFps(): Int =
        prefs.getInt(KEY_DEFAULT_FPS, 30)

    fun setDefaultExportFps(fps: Int) {
        prefs.edit().putInt(KEY_DEFAULT_FPS, fps).apply()
    }

    fun getDefaultExportTargetMb(): Int =
        prefs.getInt(KEY_DEFAULT_TARGET_MB, 25)

    fun setDefaultExportTargetMb(mb: Int) {
        prefs.edit().putInt(KEY_DEFAULT_TARGET_MB, mb).apply()
    }

    fun isAutoCleanMetadataEnabled(): Boolean =
        prefs.getBoolean(KEY_AUTO_CLEAN_METADATA, true)

    fun setAutoCleanMetadataEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_CLEAN_METADATA, enabled).apply()
    }

    fun isHapticFeedbackEnabled(): Boolean =
        prefs.getBoolean(KEY_HAPTIC_FEEDBACK, true)

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTIC_FEEDBACK, enabled).apply()
    }

    fun loadExportHistory(): List<ExportHistoryEntry> {
        val raw = prefs.getString(KEY_EXPORT_HISTORY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val o = array.optJSONObject(i) ?: continue
                    add(
                        ExportHistoryEntry(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            timestampMs = o.optLong("timestampMs", 0L),
                            projectTitle = o.optString("projectTitle", "Clip"),
                            estimatedMb = o.optDouble("estimatedMb", 0.0),
                            finalSizeBytes = o.optLong("finalSizeBytes", 0L),
                            resolutionLabel = o.optString("resolutionLabel", "Auto"),
                            fps = o.optInt("fps", 30),
                            codec = o.optString("codec", "H.264"),
                            savedUri = o.optString("savedUri").ifBlank { null }
                        )
                    )
                }
            }.sortedByDescending { it.timestampMs }
        }.getOrDefault(emptyList())
    }

    fun saveExportHistory(entries: List<ExportHistoryEntry>) {
        val array = JSONArray()
        entries.take(30).forEach { e ->
            array.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("timestampMs", e.timestampMs)
                    put("projectTitle", e.projectTitle)
                    put("estimatedMb", e.estimatedMb)
                    put("finalSizeBytes", e.finalSizeBytes)
                    put("resolutionLabel", e.resolutionLabel)
                    put("fps", e.fps)
                    put("codec", e.codec)
                    put("savedUri", e.savedUri ?: "")
                }
            )
        }
        prefs.edit().putString(KEY_EXPORT_HISTORY, array.toString()).apply()
    }

    fun loadProjects(): List<VideoProject> {
        val raw = prefs.getString(KEY_PROJECTS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val duration = obj.optLong("durationMs", 0L)
                    val ratioName = obj.optString("reframeRatio", ReframeRatio.ORIGINAL.name)
                    val ratio = ReframeRatio.entries.firstOrNull { it.name == ratioName }
                        ?: ReframeRatio.ORIGINAL
                    val presetName = obj.optString("exportPreset", ExportPreset.CUSTOM_MB.name)
                    val preset = ExportPreset.entries.firstOrNull { it.name == presetName }
                        ?: ExportPreset.CUSTOM_MB
                    val speedRampName = obj.optString("speedRampPreset", SpeedRampPreset.NONE.name)
                    val speedRamp = SpeedRampPreset.entries.firstOrNull { it.name == speedRampName }
                        ?: SpeedRampPreset.NONE

                    add(
                        VideoProject(
                            id = obj.getString("id"),
                            title = obj.optString("title", "Untitled Clip"),
                            videoUri = obj.getString("videoUri"),
                            thumbnailPath = obj.optString("thumbnailPath").ifBlank { null },
                            durationMs = duration,
                            width = obj.optInt("width", 1920),
                            height = obj.optInt("height", 1080),
                            sizeBytes = obj.optLong("sizeBytes", 0L),
                            lastEditedMillis = obj.optLong("lastEditedMillis", System.currentTimeMillis()),
                            trimStartMs = obj.optLong("trimStartMs", 0L),
                            trimEndMs = obj.optLong("trimEndMs", duration),
                            exportPreset = preset,
                            exportTargetMb = obj.optInt("exportTargetMb", 25).coerceIn(2, 500),
                            exportCodec = obj.optString("exportCodec", "H.264"),
                            exportQuality = obj.optString("exportQuality", "Balanced"),
                            exportMaxHeight = obj.optInt("exportMaxHeight", 0).takeIf { it > 0 },
                            exportTargetFps = obj.optInt("exportTargetFps", 0).takeIf { it > 0 },
                            exportStripMetadata = obj.optBoolean("exportStripMetadata", true),
                            cleanCutEnabled = obj.optBoolean("cleanCutEnabled", false),
                            silenceThresholdDb = obj.optDouble("silenceThresholdDb", -35.0).toFloat(),
                            minPauseSec = obj.optDouble("minPauseSec", 0.5).toFloat(),
                            silenceSegments = obj.optJSONArray("silenceSegments").toTimeRanges(),
                            keepSegments = obj.optJSONArray("keepSegments").toTimeRanges(),
                            autoBlurEnabled = obj.optBoolean("autoBlurEnabled", false),
                            blurTarget = obj.optString("blurTarget", "Faces"),
                            blurIntensity = obj.optDouble("blurIntensity", 0.65).toFloat(),
                            blurStyle = obj.optString("blurStyle", "Gaussian"),
                            reframeRatio = ratio,
                            reframeTracking = obj.optString("reframeTracking", "Subject"),
                            faceTrackFrames = obj.optJSONArray("faceTrackFrames").toFaceFrames(),
                            clips = obj.optJSONArray("clips").toClips(),
                            selectedClipId = obj.optString("selectedClipId").ifBlank { null },
                            markers = obj.optJSONArray("markers").toMarkers(),
                            overlays = obj.optJSONArray("overlays").toOverlays(),
                            textOverlays = obj.optJSONArray("textOverlays").toTextOverlays(),
                            subtitles = obj.optJSONArray("subtitles").toSubtitles(),
                            stickers = obj.optJSONArray("stickers").toStickers(),
                            audioTracks = obj.optJSONArray("audioTracks").toAudioTracks(),
                            audioMastering = obj.optJSONObject("audioMastering").toAudioMastering(),
                            rotationDeg = obj.optInt("rotationDeg", 0),
                            flipHorizontal = obj.optBoolean("flipHorizontal", false),
                            flipVertical = obj.optBoolean("flipVertical", false),
                            cropZoom = obj.optDouble("cropZoom", 1.0).toFloat(),
                            cropPanX = obj.optDouble("cropPanX", 0.0).toFloat(),
                            cropPanY = obj.optDouble("cropPanY", 0.0).toFloat(),
                            playbackSpeed = obj.optDouble("playbackSpeed", 1.0).toFloat().coerceIn(0.25f, 4f),
                            speedRampPreset = speedRamp,
                            colorAdjustments = obj.optJSONObject("colorAdjustments").toColorAdjustments(),
                            blurMode = obj.optString("blurMode", "Faces"),
                            manualBlurRegions = obj.optJSONArray("manualBlurRegions").toManualBlurRegions(),
                            maskSettings = obj.optJSONObject("maskSettings").toMaskSettings(),
                            exportHdr = obj.optBoolean("exportHdr", false),
                            exportAudioBitrateKbps = obj.optInt("exportAudioBitrateKbps", 128).coerceIn(64, 256),
                            exportResolutionLabel = obj.optString("exportResolutionLabel", "Auto"),
                            sourceFps = obj.optDouble("sourceFps", 30.0).toFloat(),
                            sourceCodec = obj.optString("sourceCodec", "—"),
                            isDraft = obj.optBoolean("isDraft", true)
                        )
                    )
                }
            }.sortedByDescending { it.lastEditedMillis }
        }.getOrDefault(emptyList())
    }

    fun saveProjects(projects: List<VideoProject>) {
        val array = JSONArray()
        projects.forEach { p ->
            val obj = JSONObject().apply {
                put("id", p.id)
                put("title", p.title)
                put("videoUri", p.videoUri)
                put("thumbnailPath", p.thumbnailPath ?: "")
                put("durationMs", p.durationMs)
                put("width", p.width)
                put("height", p.height)
                put("sizeBytes", p.sizeBytes)
                put("lastEditedMillis", p.lastEditedMillis)
                put("trimStartMs", p.trimStartMs)
                put("trimEndMs", p.trimEndMs)
                put("exportPreset", p.exportPreset.name)
                put("exportTargetMb", p.exportTargetMb)
                put("exportCodec", p.exportCodec)
                put("exportQuality", p.exportQuality)
                put("exportMaxHeight", p.exportMaxHeight ?: 0)
                put("exportTargetFps", p.exportTargetFps ?: 0)
                put("exportStripMetadata", p.exportStripMetadata)
                put("cleanCutEnabled", p.cleanCutEnabled)
                put("silenceThresholdDb", p.silenceThresholdDb.toDouble())
                put("minPauseSec", p.minPauseSec.toDouble())
                put("silenceSegments", p.silenceSegments.toJsonArray())
                put("keepSegments", p.keepSegments.toJsonArray())
                put("autoBlurEnabled", p.autoBlurEnabled)
                put("blurTarget", p.blurTarget)
                put("blurIntensity", p.blurIntensity.toDouble())
                put("blurStyle", p.blurStyle)
                put("reframeRatio", p.reframeRatio.name)
                put("reframeTracking", p.reframeTracking)
                put("faceTrackFrames", p.faceTrackFrames.toFaceJsonArray())
                put("clips", p.clips.toClipsJson())
                put("selectedClipId", p.selectedClipId ?: "")
                put("markers", p.markers.toMarkersJson())
                put("overlays", p.overlays.toOverlaysJson())
                put("textOverlays", p.textOverlays.toTextJson())
                put("subtitles", p.subtitles.toSubtitlesJson())
                put("stickers", p.stickers.toStickersJson())
                put("audioTracks", p.audioTracks.toAudioTracksJson())
                put("audioMastering", p.audioMastering.toJson())
                put("rotationDeg", p.rotationDeg)
                put("flipHorizontal", p.flipHorizontal)
                put("flipVertical", p.flipVertical)
                put("cropZoom", p.cropZoom.toDouble())
                put("cropPanX", p.cropPanX.toDouble())
                put("cropPanY", p.cropPanY.toDouble())
                put("playbackSpeed", p.playbackSpeed.toDouble())
                put("speedRampPreset", p.speedRampPreset.name)
                put("colorAdjustments", p.colorAdjustments.toJson())
                put("blurMode", p.blurMode)
                put("manualBlurRegions", p.manualBlurRegions.toManualBlurJson())
                put("maskSettings", p.maskSettings.toJson())
                put("exportHdr", p.exportHdr)
                put("exportAudioBitrateKbps", p.exportAudioBitrateKbps)
                put("exportResolutionLabel", p.exportResolutionLabel)
                put("sourceFps", p.sourceFps.toDouble())
                put("sourceCodec", p.sourceCodec)
                put("isDraft", p.isDraft)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_PROJECTS, array.toString()).apply()
    }

    fun deleteThumbnail(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching { File(path).delete() }
    }

    private fun List<TimeRangeMs>.toJsonArray(): JSONArray = JSONArray().also { array ->
        forEach { range ->
            array.put(JSONObject().apply { put("s", range.startMs); put("e", range.endMs) })
        }
    }

    private fun JSONArray?.toTimeRanges(): List<TimeRangeMs> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val obj = optJSONObject(i) ?: continue
                val start = obj.optLong("s", 0L)
                val end = obj.optLong("e", start)
                if (end > start) add(TimeRangeMs(start, end))
            }
        }
    }

    private fun List<FaceTrackFrame>.toFaceJsonArray(): JSONArray = JSONArray().also { array ->
        forEach { frame ->
            val facesArr = JSONArray()
            frame.faces.forEach { f ->
                facesArr.put(
                    JSONObject().apply {
                        put("l", f.left.toDouble()); put("t", f.top.toDouble())
                        put("r", f.right.toDouble()); put("b", f.bottom.toDouble())
                    }
                )
            }
            array.put(JSONObject().apply { put("ms", frame.timeMs); put("f", facesArr) })
        }
    }

    private fun JSONArray?.toFaceFrames(): List<FaceTrackFrame> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val obj = optJSONObject(i) ?: continue
                val timeMs = obj.optLong("ms", 0L)
                val facesArr = obj.optJSONArray("f") ?: JSONArray()
                val faces = buildList {
                    for (j in 0 until facesArr.length()) {
                        val f = facesArr.optJSONObject(j) ?: continue
                        add(
                            NormalizedFaceRect(
                                left = f.optDouble("l", 0.0).toFloat(),
                                top = f.optDouble("t", 0.0).toFloat(),
                                right = f.optDouble("r", 0.0).toFloat(),
                                bottom = f.optDouble("b", 0.0).toFloat()
                            )
                        )
                    }
                }
                add(FaceTrackFrame(timeMs = timeMs, faces = faces))
            }
        }
    }

    private fun List<TimelineClip>.toClipsJson(): JSONArray = JSONArray().also { arr ->
        forEach { c ->
            val kfs = JSONArray().also { ka ->
                c.keyframes.forEach { k ->
                    ka.put(
                        JSONObject().apply {
                            put("id", k.id); put("ms", k.timeMs)
                            put("p", k.property.name); put("v", k.value.toDouble())
                            put("i", k.interpolation.name)
                        }
                    )
                }
            }
            arr.put(
                JSONObject().apply {
                    put("id", c.id); put("s", c.startMs); put("e", c.endMs)
                    put("ss", c.sourceStartMs); put("se", c.sourceEndMs)
                    put("su", c.sourceUri ?: "")
                    put("spd", c.speed.toDouble()); put("sr", c.speedRampPreset.name)
                    put("rev", c.isReversed); put("frz", c.isFreezeFrame)
                    put("fms", c.freezeDurationMs); put("fat", c.freezeAtSourceMs)
                    put("tr", c.transitionAfter.name); put("trd", c.transitionDurationMs)
                    put("an", c.animation.name); put("vol", c.volume.toDouble())
                    put("op", c.opacity.toDouble()); put("kfs", kfs)
                }
            )
        }
    }

    private fun JSONArray?.toClips(): List<TimelineClip> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val o = optJSONObject(i) ?: continue
                val kfsArr = o.optJSONArray("kfs")
                val kfs = buildList {
                    if (kfsArr != null) {
                        for (j in 0 until kfsArr.length()) {
                            val ko = kfsArr.optJSONObject(j) ?: continue
                            val prop = KeyframeProperty.entries.firstOrNull { it.name == ko.optString("p") }
                                ?: KeyframeProperty.SCALE
                            val interp = KeyframeInterpolation.entries.firstOrNull { it.name == ko.optString("i") }
                                ?: KeyframeInterpolation.SMOOTH
                            add(Keyframe(ko.optString("id", UUID.randomUUID().toString()), ko.optLong("ms", 0L), prop, ko.optDouble("v", prop.default.toDouble()).toFloat(), interp))
                        }
                    }
                }
                add(
                    TimelineClip(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        startMs = o.optLong("s", 0L),
                        endMs = o.optLong("e", 1000L),
                        sourceStartMs = o.optLong("ss", o.optLong("s", 0L)),
                        sourceEndMs = o.optLong("se", o.optLong("e", 1000L)),
                        sourceUri = o.optString("su").ifBlank { null },
                        speed = o.optDouble("spd", 1.0).toFloat().coerceIn(0.25f, 4f),
                        speedRampPreset = SpeedRampPreset.entries.firstOrNull { it.name == o.optString("sr") } ?: SpeedRampPreset.NONE,
                        isReversed = o.optBoolean("rev", false),
                        isFreezeFrame = o.optBoolean("frz", false),
                        freezeDurationMs = o.optLong("fms", 0L),
                        freezeAtSourceMs = o.optLong("fat", 0L),
                        transitionAfter = TransitionType.entries.firstOrNull { it.name == o.optString("tr") } ?: TransitionType.CUT,
                        transitionDurationMs = o.optLong("trd", 400L),
                        animation = ClipAnimationPreset.entries.firstOrNull { it.name == o.optString("an") } ?: ClipAnimationPreset.NONE,
                        volume = o.optDouble("vol", 1.0).toFloat(),
                        opacity = o.optDouble("op", 1.0).toFloat(),
                        keyframes = kfs
                    )
                )
            }
        }
    }

    private fun List<TimelineMarker>.toMarkersJson(): JSONArray = JSONArray().also { arr ->
        forEach { m -> arr.put(JSONObject().apply { put("id", m.id); put("ms", m.timeMs); put("n", m.note) }) }
    }

    private fun JSONArray?.toMarkers(): List<TimelineMarker> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val o = optJSONObject(i) ?: continue
                add(TimelineMarker(o.optString("id", UUID.randomUUID().toString()), o.optLong("ms", 0L), o.optString("n", "")))
            }
        }
    }

    private fun List<OverlayItem>.toOverlaysJson(): JSONArray = JSONArray().also { arr ->
        forEach { ov ->
            arr.put(
                JSONObject().apply {
                    put("id", ov.id)
                    put("t", ov.type.name)
                    put("ttl", ov.title)
                    put("u", ov.uriString)
                    put("s", ov.startMs)
                    put("e", ov.endMs)
                    put("x", ov.x.toDouble())
                    put("y", ov.y.toDouble())
                    put("sc", ov.scale.toDouble())
                    put("op", ov.opacity.toDouble())
                    put("rot", ov.rotationDeg.toDouble())
                    put("cr", ov.cornerRadiusDp.toDouble())
                }
            )
        }
    }

    private fun JSONArray?.toOverlays(): List<OverlayItem> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val o = optJSONObject(i) ?: continue
                val type = OverlayMediaType.entries.firstOrNull { it.name == o.optString("t") }
                    ?: OverlayMediaType.IMAGE
                val uri = o.optString("u", "")
                if (uri.isBlank()) continue
                add(
                    OverlayItem(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        type = type,
                        title = o.optString("ttl", "Overlay"),
                        uriString = uri,
                        startMs = o.optLong("s", 0L),
                        endMs = o.optLong("e", 5000L),
                        x = o.optDouble("x", 0.5).toFloat(),
                        y = o.optDouble("y", 0.35).toFloat(),
                        scale = o.optDouble("sc", 0.45).toFloat(),
                        opacity = o.optDouble("op", 1.0).toFloat(),
                        rotationDeg = o.optDouble("rot", 0.0).toFloat(),
                        cornerRadiusDp = o.optDouble("cr", 16.0).toFloat()
                    )
                )
            }
        }
    }

    private fun List<TextOverlayItem>.toTextJson(): JSONArray = JSONArray().also { arr ->
        forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("id", t.id); put("txt", t.text); put("s", t.startMs); put("e", t.endMs)
                    put("x", t.x.toDouble()); put("y", t.y.toDouble()); put("sc", t.scale.toDouble())
                    put("rot", t.rotationDeg.toDouble()); put("st", t.style.name)
                    put("fn", t.fontFamily); put("fp", t.fontPath ?: ""); put("col", t.colorHex); put("al", t.align); put("an", t.animation.name)
                }
            )
        }
    }

    private fun JSONArray?.toTextOverlays(): List<TextOverlayItem> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val o = optJSONObject(i) ?: continue
                add(
                    TextOverlayItem(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        text = o.optString("txt", ""),
                        startMs = o.optLong("s", 0L),
                        endMs = o.optLong("e", 5000L),
                        x = o.optDouble("x", 0.5).toFloat(),
                        y = o.optDouble("y", 0.78).toFloat(),
                        scale = o.optDouble("sc", 1.0).toFloat(),
                        rotationDeg = o.optDouble("rot", 0.0).toFloat(),
                        style = TextStyleType.entries.firstOrNull { it.name == o.optString("st") } ?: TextStyleType.TONAL_PILL,
                        fontFamily = o.optString("fn", "Sans"),
                        fontPath = o.optString("fp").ifBlank { null },
                        colorHex = o.optLong("col", 0xFFE2E4EC),
                        align = o.optString("al", "Center"),
                        animation = ClipAnimationPreset.entries.firstOrNull { it.name == o.optString("an") } ?: ClipAnimationPreset.FADE
                    )
                )
            }
        }
    }

    private fun List<SubtitleCue>.toSubtitlesJson(): JSONArray = JSONArray().also { arr ->
        forEach { c -> arr.put(JSONObject().apply { put("id", c.id); put("s", c.startMs); put("e", c.endMs); put("t", c.text) }) }
    }

    private fun JSONArray?.toSubtitles(): List<SubtitleCue> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val o = optJSONObject(i) ?: continue
                add(SubtitleCue(o.optString("id", UUID.randomUUID().toString()), o.optLong("s", 0L), o.optLong("e", 2000L), o.optString("t", "")))
            }
        }
    }

    private fun List<StickerItem>.toStickersJson(): JSONArray = JSONArray().also { arr ->
        forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id); put("k", s.kind.name); put("sym", s.symbol)
                    put("uri", s.imageUri ?: ""); put("s", s.startMs); put("e", s.endMs)
                    put("x", s.x.toDouble()); put("y", s.y.toDouble()); put("sc", s.scale.toDouble())
                    put("op", s.opacity.toDouble()); put("wm", s.isWatermark)
                }
            )
        }
    }

    private fun JSONArray?.toStickers(): List<StickerItem> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val o = optJSONObject(i) ?: continue
                add(
                    StickerItem(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        kind = StickerKind.entries.firstOrNull { it.name == o.optString("k") } ?: StickerKind.EMOJI,
                        symbol = o.optString("sym", "✨"),
                        imageUri = o.optString("uri").ifBlank { null },
                        startMs = o.optLong("s", 0L),
                        endMs = o.optLong("e", 10_000L),
                        x = o.optDouble("x", 0.82).toFloat(),
                        y = o.optDouble("y", 0.16).toFloat(),
                        scale = o.optDouble("sc", 1.0).toFloat(),
                        opacity = o.optDouble("op", 0.9).toFloat(),
                        isWatermark = o.optBoolean("wm", false)
                    )
                )
            }
        }
    }

    private fun List<AudioTrackItem>.toAudioTracksJson(): JSONArray = JSONArray().also { arr ->
        forEach { a ->
            arr.put(
                JSONObject().apply {
                    put("id", a.id); put("k", a.kind.name); put("t", a.title); put("u", a.uriString)
                    put("s", a.startMs); put("e", a.endMs); put("v", a.volume.toDouble())
                    put("fi", a.fadeInSec.toDouble()); put("fo", a.fadeOutSec.toDouble()); put("m", a.isMuted)
                }
            )
        }
    }

    private fun JSONArray?.toAudioTracks(): List<AudioTrackItem> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val o = optJSONObject(i) ?: continue
                add(
                    AudioTrackItem(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        kind = AudioTrackKind.entries.firstOrNull { it.name == o.optString("k") } ?: AudioTrackKind.MUSIC,
                        title = o.optString("t", "Audio"),
                        uriString = o.optString("u", ""),
                        startMs = o.optLong("s", 0L),
                        endMs = o.optLong("e", 10_000L),
                        volume = o.optDouble("v", 0.8).toFloat(),
                        fadeInSec = o.optDouble("fi", 0.0).toFloat(),
                        fadeOutSec = o.optDouble("fo", 0.0).toFloat(),
                        isMuted = o.optBoolean("m", false)
                    )
                )
            }
        }
    }

    private fun AudioMasteringSettings.toJson(): JSONObject = JSONObject().apply {
        put("vol", originalVolume.toDouble()); put("m", originalMuted)
        put("fi", originalFadeInSec.toDouble()); put("fo", originalFadeOutSec.toDouble())
        put("nr", noiseReduction.name); put("vb", voiceBoost); put("lufs", targetLufs.toDouble())
        put("eq", eqPreset.name); put("b", eqBassDb.toDouble()); put("vc", eqVocalDb.toDouble()); put("tr", eqTrebleDb.toDouble())
    }

    private fun JSONObject?.toAudioMastering(): AudioMasteringSettings {
        if (this == null) return AudioMasteringSettings()
        return AudioMasteringSettings(
            originalVolume = optDouble("vol", 1.0).toFloat(),
            originalMuted = optBoolean("m", false),
            originalFadeInSec = optDouble("fi", 0.0).toFloat(),
            originalFadeOutSec = optDouble("fo", 0.0).toFloat(),
            noiseReduction = NoiseReductionPreset.entries.firstOrNull { it.name == optString("nr") } ?: NoiseReductionPreset.OFF,
            voiceBoost = optBoolean("vb", false),
            targetLufs = optDouble("lufs", -14.0).toFloat(),
            eqPreset = EqPreset.entries.firstOrNull { it.name == optString("eq") } ?: EqPreset.FLAT,
            eqBassDb = optDouble("b", 0.0).toFloat(),
            eqVocalDb = optDouble("vc", 0.0).toFloat(),
            eqTrebleDb = optDouble("tr", 0.0).toFloat()
        )
    }

    private fun ColorAdjustments.toJson(): JSONObject = JSONObject().apply {
        put("p", preset.name); put("b", brightness.toDouble()); put("c", contrast.toDouble())
        put("s", saturation.toDouble()); put("tmp", temperature.toDouble()); put("tnt", tint.toDouble())
        put("vig", vignette.toDouble()); put("sh", sharpness.toDouble()); put("fd", fade.toDouble())
        put("lp", lutPath ?: ""); put("ln", lutName ?: ""); put("li", lutIntensity.toDouble())
        put("fx", visualEffect.name); put("fxi", effectIntensity.toDouble()); put("sp", splitBeforeAfter)
    }

    private fun JSONObject?.toColorAdjustments(): ColorAdjustments {
        if (this == null) return ColorAdjustments()
        return ColorAdjustments(
            preset = ColorFilterPreset.entries.firstOrNull { it.name == optString("p") } ?: ColorFilterPreset.NATURAL,
            brightness = optDouble("b", 0.0).toFloat(),
            contrast = optDouble("c", 0.0).toFloat(),
            saturation = optDouble("s", 0.0).toFloat(),
            temperature = optDouble("tmp", 0.0).toFloat(),
            tint = optDouble("tnt", 0.0).toFloat(),
            vignette = optDouble("vig", 0.0).toFloat(),
            sharpness = optDouble("sh", 0.0).toFloat(),
            fade = optDouble("fd", 0.0).toFloat(),
            lutPath = optString("lp").ifBlank { null },
            lutName = optString("ln").ifBlank { null },
            lutIntensity = optDouble("li", 0.7).toFloat(),
            visualEffect = VisualEffectType.entries.firstOrNull { it.name == optString("fx") } ?: VisualEffectType.NONE,
            effectIntensity = optDouble("fxi", 0.5).toFloat(),
            splitBeforeAfter = optBoolean("sp", false)
        )
    }

    private fun MaskSettings.toJson(): JSONObject = JSONObject().apply {
        put("en", enabled); put("sh", shape.name); put("cx", centerX.toDouble()); put("cy", centerY.toDouble())
        put("w", width.toDouble()); put("h", height.toDouble()); put("f", feather.toDouble()); put("inv", invert)
    }

    private fun JSONObject?.toMaskSettings(): MaskSettings {
        if (this == null) return MaskSettings()
        return MaskSettings(
            enabled = optBoolean("en", false),
            shape = MaskShape.entries.firstOrNull { it.name == optString("sh") } ?: MaskShape.RECTANGLE,
            centerX = optDouble("cx", 0.5).toFloat(),
            centerY = optDouble("cy", 0.5).toFloat(),
            width = optDouble("w", 0.65).toFloat(),
            height = optDouble("h", 0.55).toFloat(),
            feather = optDouble("f", 0.15).toFloat(),
            invert = optBoolean("inv", false)
        )
    }

    private fun List<ManualBlurRegion>.toManualBlurJson(): JSONArray = JSONArray().also { arr ->
        forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id); put("lbl", r.label); put("s", r.startMs); put("e", r.endMs)
                    put("l", r.left.toDouble()); put("t", r.top.toDouble()); put("r", r.right.toDouble())
                    put("b", r.bottom.toDouble()); put("i", r.intensity.toDouble())
                }
            )
        }
    }

    private fun JSONArray?.toManualBlurRegions(): List<ManualBlurRegion> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val o = optJSONObject(i) ?: continue
                add(
                    ManualBlurRegion(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        label = o.optString("lbl", "Zone"),
                        startMs = o.optLong("s", 0L),
                        endMs = o.optLong("e", 60_000L),
                        left = o.optDouble("l", 0.3).toFloat(),
                        top = o.optDouble("t", 0.35).toFloat(),
                        right = o.optDouble("r", 0.7).toFloat(),
                        bottom = o.optDouble("b", 0.55).toFloat(),
                        intensity = o.optDouble("i", 0.8).toFloat()
                    )
                )
            }
        }
    }

    companion object {
        private const val PREFS_NAME = "nelo_cut_projects_store"
        private const val KEY_PROJECTS = "projects_json_v2"
        private const val KEY_EXPORT_HISTORY = "export_history_v2"
        private const val KEY_ACTIVE_DRAFT = "active_draft_id_v2"
        private const val KEY_ONBOARDING_DONE = "onboarding_v3_done"
        private const val KEY_PREFERRED_RATIO = "preferred_aspect_ratio_v3"
        private const val KEY_DEFAULT_RESOLUTION = "default_export_resolution_v4"
        private const val KEY_DEFAULT_FPS = "default_export_fps_v4"
        private const val KEY_DEFAULT_TARGET_MB = "default_export_target_mb_v4"
        private const val KEY_AUTO_CLEAN_METADATA = "auto_clean_metadata_v4"
        private const val KEY_HAPTIC_FEEDBACK = "haptic_feedback_enabled_v4"
    }
}
