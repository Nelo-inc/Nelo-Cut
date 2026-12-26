package com.nelocut.app.data

import android.content.Context
import com.nelocut.app.model.ExportPreset
import com.nelocut.app.model.FaceTrackFrame
import com.nelocut.app.model.NormalizedFaceRect
import com.nelocut.app.model.ReframeRatio
import com.nelocut.app.model.TimeRangeMs
import com.nelocut.app.model.VideoProject
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class ProjectRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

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

                    add(
                        VideoProject(
                            id = obj.getString("id"),
                            title = obj.optString("title", "Clip fără nume"),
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
                            exportQuality = obj.optString("exportQuality", "Echilibrat"),
                            exportMaxHeight = obj.optInt("exportMaxHeight", 0).takeIf { it > 0 },
                            exportTargetFps = obj.optInt("exportTargetFps", 0).takeIf { it > 0 },
                            exportStripMetadata = obj.optBoolean("exportStripMetadata", true),
                            cleanCutEnabled = obj.optBoolean("cleanCutEnabled", false),
                            silenceThresholdDb = obj.optDouble("silenceThresholdDb", -35.0).toFloat(),
                            minPauseSec = obj.optDouble("minPauseSec", 0.5).toFloat(),
                            silenceSegments = obj.optJSONArray("silenceSegments").toTimeRanges(),
                            keepSegments = obj.optJSONArray("keepSegments").toTimeRanges(),
                            autoBlurEnabled = obj.optBoolean("autoBlurEnabled", false),
                            blurTarget = obj.optString("blurTarget", "Fețe"),
                            blurIntensity = obj.optDouble("blurIntensity", 0.65).toFloat(),
                            blurStyle = obj.optString("blurStyle", "Gaussian"),
                            reframeRatio = ratio,
                            reframeTracking = obj.optString("reframeTracking", "Subiect"),
                            faceTrackFrames = obj.optJSONArray("faceTrackFrames").toFaceFrames()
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
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_PROJECTS, array.toString()).apply()
    }

    fun deleteThumbnail(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching { File(path).delete() }
    }

    private fun List<TimeRangeMs>.toJsonArray(): JSONArray {
        val array = JSONArray()
        forEach { range ->
            array.put(
                JSONObject().apply {
                    put("s", range.startMs)
                    put("e", range.endMs)
                }
            )
        }
        return array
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

    private fun List<FaceTrackFrame>.toFaceJsonArray(): JSONArray {
        val array = JSONArray()
        forEach { frame ->
            val facesArr = JSONArray()
            frame.faces.forEach { face ->
                facesArr.put(
                    JSONObject().apply {
                        put("l", face.left.toDouble())
                        put("t", face.top.toDouble())
                        put("r", face.right.toDouble())
                        put("b", face.bottom.toDouble())
                    }
                )
            }
            array.put(
                JSONObject().apply {
                    put("ms", frame.timeMs)
                    put("f", facesArr)
                }
            )
        }
        return array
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

    companion object {
        private const val PREFS_NAME = "nelo_cut_projects_store"
        private const val KEY_PROJECTS = "projects_json_v2"
    }
}
