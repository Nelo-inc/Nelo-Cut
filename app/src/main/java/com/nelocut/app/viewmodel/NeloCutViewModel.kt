package com.nelocut.app.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nelocut.app.data.AudioAnalysisResult
import com.nelocut.app.data.AudioSilenceAnalyzer
import com.nelocut.app.data.ExportEngine
import com.nelocut.app.data.ExportStatus
import com.nelocut.app.data.FaceTrackingAnalyzer
import com.nelocut.app.data.OnlineAssetManager
import com.nelocut.app.data.ProjectRepository
import com.nelocut.app.data.VideoMetadataHelper
import com.nelocut.app.data.VideoTemplate
import com.nelocut.app.model.ExportBitrateCalculator
import com.nelocut.app.model.ExportHistoryEntry
import com.nelocut.app.model.Keyframe
import com.nelocut.app.model.KeyframeInterpolation
import com.nelocut.app.model.KeyframeProperty
import com.nelocut.app.model.ReframeRatio
import com.nelocut.app.model.TimelineClip
import com.nelocut.app.model.TimelineMarker
import com.nelocut.app.model.VideoProject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class NeloCutUiState(
    val projects: List<VideoProject> = emptyList(),
    val exportHistory: List<ExportHistoryEntry> = emptyList(),
    val recoverableDraftId: String? = null,
    val onboardingCompleted: Boolean = false,
    val preferredAspectRatio: ReframeRatio = ReframeRatio.ORIGINAL,
    val defaultExportResolution: String = "1080p",
    val defaultExportFps: Int = 30,
    val defaultExportTargetMb: Int = 25,
    val autoCleanMetadata: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val onlineCacheSizeBytes: Long = 0L,
    val isImporting: Boolean = false,
    val isAnalyzingAudio: Boolean = false,
    val audioAnalysisProgress: Float = 0f,
    val audioAnalysisMessage: String? = null,
    val isAnalyzingFaces: Boolean = false,
    val faceAnalysisProgress: Float = 0f,
    val faceAnalysisMessage: String? = null,
    val exportStatus: ExportStatus = ExportStatus.Idle,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false
)

class NeloCutViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ProjectRepository(application)
    private val audioCache = HashMap<String, AudioAnalysisResult>()
    private val undoStacks = HashMap<String, ArrayDeque<VideoProject>>()
    private val redoStacks = HashMap<String, ArrayDeque<VideoProject>>()
    private val maxHistory = 30

    private var exportJob: Job? = null
    private var audioJob: Job? = null
    private var faceJob: Job? = null

    private val _uiState = MutableStateFlow(
        run {
            val loaded = repository.loadProjects()
            val lastDraft = repository.getLastActiveDraftId()?.takeIf { id -> loaded.any { it.id == id } }
            NeloCutUiState(
                projects = loaded,
                exportHistory = repository.loadExportHistory(),
                recoverableDraftId = lastDraft,
                onboardingCompleted = repository.isOnboardingCompleted(),
                preferredAspectRatio = repository.getPreferredAspectRatio(),
                defaultExportResolution = repository.getDefaultExportResolution(),
                defaultExportFps = repository.getDefaultExportFps(),
                defaultExportTargetMb = repository.getDefaultExportTargetMb(),
                autoCleanMetadata = repository.isAutoCleanMetadataEnabled(),
                hapticFeedbackEnabled = repository.isHapticFeedbackEnabled(),
                onlineCacheSizeBytes = OnlineAssetManager.getOnlineCacheSizeBytes(application)
            )
        }
    )
    val uiState: StateFlow<NeloCutUiState> = _uiState.asStateFlow()

    fun completeOnboarding(preferredRatio: ReframeRatio) {
        repository.setPreferredAspectRatio(preferredRatio)
        repository.setOnboardingCompleted(true)
        _uiState.update {
            it.copy(
                onboardingCompleted = true,
                preferredAspectRatio = preferredRatio
            )
        }
    }

    fun setDefaultExportResolution(resolution: String) {
        repository.setDefaultExportResolution(resolution)
        _uiState.update { it.copy(defaultExportResolution = resolution) }
    }

    fun setDefaultExportFps(fps: Int) {
        repository.setDefaultExportFps(fps)
        _uiState.update { it.copy(defaultExportFps = fps) }
    }

    fun setDefaultExportTargetMb(mb: Int) {
        repository.setDefaultExportTargetMb(mb)
        _uiState.update { it.copy(defaultExportTargetMb = mb) }
    }

    fun setAutoCleanMetadata(enabled: Boolean) {
        repository.setAutoCleanMetadataEnabled(enabled)
        _uiState.update { it.copy(autoCleanMetadata = enabled) }
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        repository.setHapticFeedbackEnabled(enabled)
        _uiState.update { it.copy(hapticFeedbackEnabled = enabled) }
    }

    fun refreshOnlineCacheSize() {
        val bytes = OnlineAssetManager.getOnlineCacheSizeBytes(getApplication())
        _uiState.update { it.copy(onlineCacheSizeBytes = bytes) }
    }

    fun clearOnlineCache(): Boolean {
        val ok = OnlineAssetManager.clearOnlineCache(getApplication())
        refreshOnlineCacheSize()
        return ok
    }

    fun hasCachedAudio(projectId: String): Boolean = audioCache.containsKey(projectId)

    fun markActiveDraft(projectId: String?) {
        repository.setActiveDraftId(projectId)
        if (projectId == null) {
            _uiState.update { it.copy(recoverableDraftId = null) }
        } else {
            refreshUndoRedoFlags(projectId)
        }
    }

    fun dismissRecoverableDraft() {
        repository.setActiveDraftId(null)
        _uiState.update { it.copy(recoverableDraftId = null) }
    }

    fun importVideo(uri: Uri, onImported: (String) -> Unit) {
        val context = getApplication<Application>()
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true) }
            val rawProject = VideoMetadataHelper.createProjectFromUri(context, uri)
            val state = _uiState.value
            val initialClip = TimelineClip(
                id = "${rawProject.id}_c0",
                startMs = 0L,
                endMs = rawProject.durationMs.coerceAtLeast(1000L),
                sourceStartMs = 0L,
                sourceEndMs = rawProject.durationMs.coerceAtLeast(1000L),
                sourceUri = rawProject.videoUri
            )
            val newProject = rawProject.copy(
                reframeRatio = state.preferredAspectRatio,
                exportResolutionLabel = state.defaultExportResolution,
                exportMaxHeight = if (state.defaultExportResolution == "4K") 2160 else 1080,
                exportTargetFps = state.defaultExportFps,
                exportTargetMb = state.defaultExportTargetMb,
                exportStripMetadata = state.autoCleanMetadata,
                clips = listOf(initialClip),
                selectedClipId = initialClip.id
            )
            val updated = listOf(newProject) + _uiState.value.projects
            repository.saveProjects(updated)
            _uiState.update { it.copy(projects = updated, isImporting = false) }
            onImported(newProject.id)
        }
    }

    fun createProjectFromTemplate(
        template: VideoTemplate,
        uris: List<Uri>,
        onCreated: (String) -> Unit
    ) {
        if (uris.isEmpty()) return
        val context = getApplication<Application>()
        uris.forEach { uri ->
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true) }
            val state = _uiState.value
            val primaryUri = uris.first()
            val primaryMeta = runCatching {
                VideoMetadataHelper.createProjectFromUri(context, primaryUri)
            }.getOrNull()

            val projectId = UUID.randomUUID().toString()
            var cursor = 0L
            val clips = template.slots.mapIndexed { idx, slot ->
                val pickedUri = uris[idx % uris.size]
                val dur = slot.durationMs.coerceAtLeast(800L)
                val start = cursor
                val end = start + dur
                cursor = end
                TimelineClip(
                    id = "${projectId}_t$idx",
                    startMs = start,
                    endMs = end,
                    sourceStartMs = 0L,
                    sourceEndMs = dur,
                    sourceUri = pickedUri.toString(),
                    speed = slot.speed.coerceIn(0.25f, 4.0f),
                    transitionAfter = if (idx < template.slots.lastIndex) slot.transitionAfter else com.nelocut.app.model.TransitionType.CUT,
                    transitionDurationMs = 360L
                )
            }

            val newProject = VideoProject(
                id = projectId,
                title = template.title,
                videoUri = primaryUri.toString(),
                thumbnailPath = primaryMeta?.thumbnailPath,
                durationMs = cursor.coerceAtLeast(1000L),
                width = primaryMeta?.width ?: 1080,
                height = primaryMeta?.height ?: 1920,
                sizeBytes = primaryMeta?.sizeBytes ?: 0L,
                trimStartMs = 0L,
                trimEndMs = cursor.coerceAtLeast(1000L),
                reframeRatio = template.aspectRatio,
                exportResolutionLabel = state.defaultExportResolution,
                exportMaxHeight = if (state.defaultExportResolution == "4K") 2160 else 1080,
                exportTargetFps = state.defaultExportFps,
                exportTargetMb = state.defaultExportTargetMb,
                exportStripMetadata = state.autoCleanMetadata,
                clips = clips,
                selectedClipId = clips.firstOrNull()?.id
            )
            val updated = listOf(newProject) + _uiState.value.projects
            repository.saveProjects(updated)
            _uiState.update { it.copy(projects = updated, isImporting = false) }
            onCreated(newProject.id)
        }
    }

    fun appendVideoClip(projectId: String, uri: Uri, onComplete: (Boolean) -> Unit = {}) {
        val context = getApplication<Application>()
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        viewModelScope.launch {
            val extra = VideoMetadataHelper.createProjectFromUri(context, uri)
            val extraDur = extra.durationMs.coerceAtLeast(1000L)
            val project = _uiState.value.projects.firstOrNull { it.id == projectId }
            if (project == null) {
                onComplete(false)
                return@launch
            }
            val baseClips = recompactClips(project.effectiveClips, project.videoUri)
            val newStart = baseClips.lastOrNull()?.endMs ?: 0L
            val newClip = TimelineClip(
                id = UUID.randomUUID().toString(),
                startMs = newStart,
                endMs = newStart + extraDur,
                sourceStartMs = 0L,
                sourceEndMs = extraDur,
                sourceUri = extra.videoUri
            )
            val combined = recompactClips(baseClips + newClip, project.videoUri)
            val totalDur = combined.lastOrNull()?.endMs ?: project.durationMs
            updateProject(projectId) {
                it.copy(
                    clips = combined,
                    selectedClipId = newClip.id,
                    durationMs = maxOf(it.durationMs, totalDur),
                    trimEndMs = maxOf(it.trimEndMs, totalDur)
                )
            }
            onComplete(true)
        }
    }

    fun updateProject(projectId: String, recordUndo: Boolean = true, transform: (VideoProject) -> VideoProject) {
        val current = _uiState.value.projects.firstOrNull { it.id == projectId } ?: return
        if (recordUndo) {
            val undo = undoStacks.getOrPut(projectId) { ArrayDeque() }
            if (undo.size >= maxHistory) undo.removeFirst()
            undo.addLast(current)
            redoStacks[projectId]?.clear()
        }
        val updated = _uiState.value.projects.map { project ->
            if (project.id == projectId) {
                transform(project).copy(lastEditedMillis = System.currentTimeMillis())
            } else {
                project
            }
        }.sortedByDescending { it.lastEditedMillis }
        repository.saveProjects(updated)
        _uiState.update {
            it.copy(
                projects = updated,
                canUndo = undoStacks[projectId]?.isNotEmpty() == true,
                canRedo = redoStacks[projectId]?.isNotEmpty() == true
            )
        }
    }

    fun undo(projectId: String): Boolean {
        val undo = undoStacks[projectId] ?: return false
        if (undo.isEmpty()) return false
        val current = _uiState.value.projects.firstOrNull { it.id == projectId } ?: return false
        val previous = undo.removeLast()
        val redo = redoStacks.getOrPut(projectId) { ArrayDeque() }
        redo.addLast(current)
        val updated = _uiState.value.projects.map {
            if (it.id == projectId) previous.copy(lastEditedMillis = System.currentTimeMillis()) else it
        }.sortedByDescending { it.lastEditedMillis }
        repository.saveProjects(updated)
        _uiState.update {
            it.copy(
                projects = updated,
                canUndo = undo.isNotEmpty(),
                canRedo = redo.isNotEmpty()
            )
        }
        return true
    }

    fun redo(projectId: String): Boolean {
        val redo = redoStacks[projectId] ?: return false
        if (redo.isEmpty()) return false
        val current = _uiState.value.projects.firstOrNull { it.id == projectId } ?: return false
        val next = redo.removeLast()
        val undo = undoStacks.getOrPut(projectId) { ArrayDeque() }
        undo.addLast(current)
        val updated = _uiState.value.projects.map {
            if (it.id == projectId) next.copy(lastEditedMillis = System.currentTimeMillis()) else it
        }.sortedByDescending { it.lastEditedMillis }
        repository.saveProjects(updated)
        _uiState.update {
            it.copy(
                projects = updated,
                canUndo = undo.isNotEmpty(),
                canRedo = redo.isNotEmpty()
            )
        }
        return true
    }

    private fun refreshUndoRedoFlags(projectId: String) {
        _uiState.update {
            it.copy(
                canUndo = undoStacks[projectId]?.isNotEmpty() == true,
                canRedo = redoStacks[projectId]?.isNotEmpty() == true
            )
        }
    }

    // ---- Draft Manager (Rename, Duplicate, Delete) ----

    fun renameProject(projectId: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        updateProject(projectId, recordUndo = false) { it.copy(title = clean) }
    }

    fun duplicateProject(projectId: String) {
        val target = _uiState.value.projects.firstOrNull { it.id == projectId } ?: return
        val copy = target.copy(
            id = UUID.randomUUID().toString(),
            title = "${target.title} (Copy)",
            lastEditedMillis = System.currentTimeMillis(),
            isDraft = true
        )
        val updated = listOf(copy) + _uiState.value.projects
        repository.saveProjects(updated)
        _uiState.update { it.copy(projects = updated) }
    }

    fun deleteProject(projectId: String) {
        val target = _uiState.value.projects.firstOrNull { it.id == projectId }
        repository.deleteThumbnail(target?.thumbnailPath)
        audioCache.remove(projectId)
        undoStacks.remove(projectId)
        redoStacks.remove(projectId)
        val updated = _uiState.value.projects.filterNot { it.id == projectId }
        repository.saveProjects(updated)
        _uiState.update { it.copy(projects = updated) }
    }

    // ---- v3.0 Real Multi-Track Timeline Actions (Split, Delete, Append, Trim, Freeze, Reverse, Markers, Keyframes) ----

    private fun recompactClips(clips: List<TimelineClip>, fallbackUri: String): List<TimelineClip> {
        var cursor = 0L
        return clips.map { clip ->
            val dur = if (clip.isFreezeFrame) {
                clip.freezeDurationMs.coerceAtLeast(500L)
            } else {
                clip.sourceDurationMs.coerceAtLeast(clip.durationMs).coerceAtLeast(250L)
            }
            val updated = clip.copy(
                startMs = cursor,
                endMs = cursor + dur,
                sourceUri = clip.sourceUri ?: fallbackUri
            )
            cursor += dur
            updated
        }
    }

    fun splitClipAt(projectId: String, positionMs: Long): Boolean {
        val project = _uiState.value.projects.firstOrNull { it.id == projectId } ?: return false
        val clips = recompactClips(project.effectiveClips, project.videoUri)
        val idx = clips.indexOfFirst {
            !it.isFreezeFrame && positionMs > it.startMs + 200L && positionMs < it.endMs - 200L
        }
        if (idx < 0) return false
        val target = clips[idx]
        val offsetInClip = positionMs - target.startMs
        val sourceSplit = (target.sourceStartMs + offsetInClip)
            .coerceIn(target.sourceStartMs + 150L, target.sourceEndMs - 150L)

        val firstHalf = target.copy(
            endMs = positionMs,
            sourceEndMs = sourceSplit
        )
        val secondHalf = target.copy(
            id = UUID.randomUUID().toString(),
            startMs = positionMs,
            sourceStartMs = sourceSplit,
            keyframes = emptyList()
        )
        val newClips = recompactClips(
            clips.toMutableList().apply {
                removeAt(idx)
                add(idx, firstHalf)
                add(idx + 1, secondHalf)
            },
            project.videoUri
        )
        val newEnd = newClips.lastOrNull()?.endMs ?: project.trimEndMs
        updateProject(projectId) {
            it.copy(
                clips = newClips,
                selectedClipId = secondHalf.id,
                trimStartMs = 0L,
                trimEndMs = newEnd
            )
        }
        return true
    }

    fun duplicateSelectedClip(projectId: String, clipId: String?): Boolean {
        val project = _uiState.value.projects.firstOrNull { it.id == projectId } ?: return false
        val clips = recompactClips(project.effectiveClips, project.videoUri)
        val idx = clips.indexOfFirst { it.id == clipId }.takeIf { it >= 0 } ?: clips.lastIndex
        if (idx < 0) return false
        val target = clips[idx]
        val dup = target.copy(
            id = UUID.randomUUID().toString()
        )
        val newClips = recompactClips(
            clips.toMutableList().apply { add(idx + 1, dup) },
            project.videoUri
        )
        val newEnd = newClips.lastOrNull()?.endMs ?: project.trimEndMs
        updateProject(projectId) {
            it.copy(
                clips = newClips,
                selectedClipId = dup.id,
                trimStartMs = 0L,
                trimEndMs = newEnd
            )
        }
        return true
    }

    fun deleteClip(projectId: String, clipId: String?): Boolean {
        val project = _uiState.value.projects.firstOrNull { it.id == projectId } ?: return false
        val clips = recompactClips(project.effectiveClips, project.videoUri)
        if (clips.size <= 1) return false
        val targetId = clipId ?: project.selectedClipId ?: clips.last().id
        val remaining = clips.filterNot { it.id == targetId }
        if (remaining.isEmpty() || remaining.size == clips.size) return false
        val compacted = recompactClips(remaining, project.videoUri)
        val newTotal = compacted.lastOrNull()?.endMs ?: 1000L
        updateProject(projectId) {
            it.copy(
                clips = compacted,
                selectedClipId = compacted.first().id,
                trimStartMs = 0L,
                trimEndMs = newTotal
            )
        }
        return true
    }

    fun trimClip(projectId: String, clipId: String, newStartDeltaMs: Long, newEndDeltaMs: Long) {
        val project = _uiState.value.projects.firstOrNull { it.id == projectId } ?: return
        val clips = recompactClips(project.effectiveClips, project.videoUri)
        val modified = clips.map { clip ->
            if (clip.id == clipId && !clip.isFreezeFrame) {
                val maxSourceEnd = maxOf(clip.sourceEndMs, project.durationMs)
                val nextSrcStart = (clip.sourceStartMs + newStartDeltaMs)
                    .coerceIn(0L, (clip.sourceEndMs - 400L).coerceAtLeast(0L))
                val nextSrcEnd = (clip.sourceEndMs + newEndDeltaMs)
                    .coerceIn(nextSrcStart + 400L, maxSourceEnd.coerceAtLeast(nextSrcStart + 400L))
                clip.copy(
                    sourceStartMs = nextSrcStart,
                    sourceEndMs = nextSrcEnd
                )
            } else {
                clip
            }
        }
        val compacted = recompactClips(modified, project.videoUri)
        val newTotal = compacted.lastOrNull()?.endMs ?: project.trimEndMs
        updateProject(projectId, recordUndo = false) {
            it.copy(
                clips = compacted,
                trimStartMs = 0L,
                trimEndMs = newTotal
            )
        }
    }

    fun insertFreezeFrame(projectId: String, positionMs: Long, durationMs: Long = 2000L): Boolean {
        val project = _uiState.value.projects.firstOrNull { it.id == projectId } ?: return false
        val clips = recompactClips(project.effectiveClips, project.videoUri)
        val idx = clips.indexOfFirst { positionMs in it.startMs..it.endMs }.takeIf { it >= 0 } ?: 0
        val clampedDur = durationMs.coerceIn(1000L, 5000L)
        val refClip = clips[idx]
        val freezeAt = (refClip.sourceStartMs + (positionMs - refClip.startMs)).coerceAtLeast(0L)
        val freezeClip = TimelineClip(
            id = UUID.randomUUID().toString(),
            startMs = positionMs,
            endMs = positionMs + clampedDur,
            sourceStartMs = freezeAt,
            sourceEndMs = freezeAt + 250L,
            sourceUri = refClip.sourceUri ?: project.videoUri,
            isFreezeFrame = true,
            freezeDurationMs = clampedDur,
            freezeAtSourceMs = freezeAt
        )
        val newClips = recompactClips(
            clips.toMutableList().apply {
                add((idx + 1).coerceAtMost(size), freezeClip)
            },
            project.videoUri
        )
        val newTotal = newClips.lastOrNull()?.endMs ?: project.trimEndMs
        updateProject(projectId) {
            it.copy(clips = newClips, selectedClipId = freezeClip.id, trimEndMs = newTotal)
        }
        return true
    }

    fun toggleReverseClip(projectId: String, clipId: String?): Boolean {
        val project = _uiState.value.projects.firstOrNull { it.id == projectId } ?: return false
        val clips = project.effectiveClips
        val targetId = clipId ?: clips.firstOrNull()?.id ?: return false
        var nowReversed = false
        val newClips = clips.map { c ->
            if (c.id == targetId) {
                nowReversed = !c.isReversed
                c.copy(isReversed = nowReversed)
            } else {
                c
            }
        }
        updateProject(projectId) { it.copy(clips = newClips, selectedClipId = targetId) }
        return nowReversed
    }

    fun addMarker(projectId: String, timeMs: Long, note: String) {
        val marker = TimelineMarker(
            timeMs = timeMs.coerceAtLeast(0L),
            note = note.trim().ifBlank { "Marker" }
        )
        updateProject(projectId) { it.copy(markers = (it.markers + marker).sortedBy { m -> m.timeMs }) }
    }

    fun removeMarker(projectId: String, markerId: String) {
        updateProject(projectId) { it.copy(markers = it.markers.filterNot { m -> m.id == markerId }) }
    }

    fun addOrUpdateKeyframe(
        projectId: String,
        clipId: String?,
        timeMs: Long,
        property: KeyframeProperty,
        value: Float,
        interpolation: KeyframeInterpolation = KeyframeInterpolation.SMOOTH
    ) {
        val project = _uiState.value.projects.firstOrNull { it.id == projectId } ?: return
        val clips = project.effectiveClips
        val targetId = clipId ?: clips.firstOrNull()?.id ?: return
        val newClips = clips.map { clip ->
            if (clip.id == targetId) {
                val filtered = clip.keyframes.filterNot {
                    it.property == property && kotlin.math.abs(it.timeMs - timeMs) < 120L
                }
                val kf = Keyframe(
                    timeMs = timeMs,
                    property = property,
                    value = value,
                    interpolation = interpolation
                )
                clip.copy(keyframes = (filtered + kf).sortedBy { it.timeMs })
            } else clip
        }
        updateProject(projectId) { it.copy(clips = newClips, selectedClipId = targetId) }
    }

    fun removeKeyframe(projectId: String, clipId: String?, keyframeId: String) {
        val project = _uiState.value.projects.firstOrNull { it.id == projectId } ?: return
        val clips = project.effectiveClips
        val targetId = clipId ?: clips.firstOrNull()?.id ?: return
        val newClips = clips.map { clip ->
            if (clip.id == targetId) clip.copy(keyframes = clip.keyframes.filterNot { it.id == keyframeId }) else clip
        }
        updateProject(projectId) { it.copy(clips = newClips) }
    }

    // ---- Clean Cut (Native MediaExtractor + MediaCodec PCM 50ms RMS) ----

    fun analyzeAudioForCleanCut(projectId: String) {
        val project = _uiState.value.projects.firstOrNull { it.id == projectId } ?: return
        audioJob?.cancel()
        audioJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAnalyzingAudio = true,
                    audioAnalysisProgress = 0f,
                    audioAnalysisMessage = "Decoding PCM and running RMS analysis (50 ms)…"
                )
            }
            try {
                val analysis = AudioSilenceAnalyzer.analyzeAudioEnergy(
                    context = getApplication(),
                    uriString = project.videoUri,
                    onProgress = { progress ->
                        _uiState.update { it.copy(audioAnalysisProgress = progress) }
                    }
                )
                audioCache[projectId] = analysis

                if (!analysis.hasAudioTrack || analysis.windows.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            isAnalyzingAudio = false,
                            audioAnalysisProgress = 0f,
                            audioAnalysisMessage = "This clip does not contain an analyzable audio track."
                        )
                    }
                    return@launch
                }

                val detection = AudioSilenceAnalyzer.detectSilences(
                    windows = analysis.windows,
                    durationMs = maxOf(project.durationMs, analysis.durationMs),
                    thresholdDb = project.silenceThresholdDb,
                    minPauseSec = project.minPauseSec,
                    trimStartMs = project.trimStartMs,
                    trimEndMs = project.effectiveTrimEndMs.takeIf { it > project.trimStartMs }
                        ?: maxOf(project.durationMs, analysis.durationMs)
                )

                val autoMarkers = detection.silenceSegments.take(15).mapIndexed { idx, s ->
                    TimelineMarker(timeMs = s.startMs, note = "Pause ${idx + 1}")
                }

                updateProject(projectId = projectId) {
                    it.copy(
                        silenceSegments = detection.silenceSegments,
                        keepSegments = if (it.cleanCutEnabled) detection.keepSegments else it.keepSegments,
                        markers = (it.markers.filterNot { m -> m.note.startsWith("Pause ") } + autoMarkers)
                            .sortedBy { m -> m.timeMs }
                    )
                }

                val message = if (detection.silenceSegments.isEmpty()) {
                    "No pauses longer than ${String.format("%.1f", project.minPauseSec)}s detected."
                } else {
                    "${detection.silenceSegments.size} pauses detected (−${String.format("%.1f", detection.removedDurationMs / 1000f)}s)"
                }

                _uiState.update {
                    it.copy(
                        isAnalyzingAudio = false,
                        audioAnalysisProgress = 1f,
                        audioAnalysisMessage = message
                    )
                }
            } catch (_: CancellationException) {
                _uiState.update { it.copy(isAnalyzingAudio = false) }
            } catch (e: Throwable) {
                _uiState.update {
                    it.copy(
                        isAnalyzingAudio = false,
                        audioAnalysisMessage = "Audio analysis error: ${e.localizedMessage ?: "unsupported format"}"
                    )
                }
            }
        }
    }

    fun updateCleanCutThresholds(
        projectId: String,
        thresholdDb: Float,
        minPauseSec: Float
    ) {
        val cached = audioCache[projectId]
        val currentProject = _uiState.value.projects.firstOrNull { it.id == projectId } ?: return

        if (cached != null && cached.windows.isNotEmpty()) {
            val detection = AudioSilenceAnalyzer.detectSilences(
                windows = cached.windows,
                durationMs = maxOf(currentProject.durationMs, cached.durationMs),
                thresholdDb = thresholdDb,
                minPauseSec = minPauseSec,
                trimStartMs = currentProject.trimStartMs,
                trimEndMs = currentProject.effectiveTrimEndMs.takeIf { it > currentProject.trimStartMs }
                    ?: maxOf(currentProject.durationMs, cached.durationMs)
            )
            updateProject(projectId = projectId) {
                it.copy(
                    silenceThresholdDb = thresholdDb,
                    minPauseSec = minPauseSec,
                    silenceSegments = detection.silenceSegments,
                    keepSegments = if (it.cleanCutEnabled) detection.keepSegments else it.keepSegments
                )
            }
        } else {
            updateProject(projectId = projectId) {
                it.copy(
                    silenceThresholdDb = thresholdDb,
                    minPauseSec = minPauseSec
                )
            }
        }
    }

    fun applyCleanCutJumpCuts(projectId: String): Boolean {
        val current = _uiState.value.projects.firstOrNull { it.id == projectId } ?: return false
        val cached = audioCache[projectId]
        val detection = if (cached != null && cached.windows.isNotEmpty()) {
            AudioSilenceAnalyzer.detectSilences(
                windows = cached.windows,
                durationMs = maxOf(current.durationMs, cached.durationMs),
                thresholdDb = current.silenceThresholdDb,
                minPauseSec = current.minPauseSec,
                trimStartMs = current.trimStartMs,
                trimEndMs = current.effectiveTrimEndMs.takeIf { it > current.trimStartMs }
                    ?: maxOf(current.durationMs, cached.durationMs)
            )
        } else {
            return false
        }

        if (detection.silenceSegments.isEmpty()) return false

        updateProject(projectId = projectId) {
            it.copy(
                cleanCutEnabled = true,
                silenceSegments = detection.silenceSegments,
                keepSegments = detection.keepSegments
            )
        }
        return true
    }

    fun resetCleanCut(projectId: String) {
        updateProject(projectId = projectId) {
            it.copy(
                cleanCutEnabled = false,
                silenceSegments = emptyList(),
                keepSegments = emptyList()
            )
        }
        _uiState.update { it.copy(audioAnalysisMessage = null) }
    }

    // ---- Bundled Offline ML Kit Face Detection (Auto-Blur + Auto-Reframe) ----

    fun analyzeFacesOffline(projectId: String, onComplete: (Int) -> Unit = {}) {
        val project = _uiState.value.projects.firstOrNull { it.id == projectId } ?: return
        faceJob?.cancel()
        faceJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAnalyzingFaces = true,
                    faceAnalysisProgress = 0f,
                    faceAnalysisMessage = "Scanning faces offline (ML Kit)…"
                )
            }
            try {
                val keyframes = FaceTrackingAnalyzer.analyzeFaces(
                    context = getApplication(),
                    uriString = project.videoUri,
                    durationMs = project.durationMs,
                    onProgress = { p ->
                        _uiState.update { it.copy(faceAnalysisProgress = p) }
                    }
                )
                val framesWithFaces = keyframes.count { it.faces.isNotEmpty() }
                val totalFacesMax = keyframes.maxOfOrNull { it.faces.size } ?: 0

                updateProject(projectId = projectId) {
                    it.copy(faceTrackFrames = keyframes)
                }

                val msg = if (totalFacesMax > 0) {
                    "Detected up to $totalFacesMax faces ($framesWithFaces/${keyframes.size} frames)."
                } else {
                    "No faces detected in this clip."
                }
                _uiState.update {
                    it.copy(
                        isAnalyzingFaces = false,
                        faceAnalysisProgress = 1f,
                        faceAnalysisMessage = msg
                    )
                }
                onComplete(totalFacesMax)
            } catch (_: CancellationException) {
                _uiState.update { it.copy(isAnalyzingFaces = false) }
            } catch (e: Throwable) {
                _uiState.update {
                    it.copy(
                        isAnalyzingFaces = false,
                        faceAnalysisMessage = "ML Kit error: ${e.localizedMessage ?: "unknown"}"
                    )
                }
            }
        }
    }

    // ---- Export MB (Local Media3 Transformer + Clean Metadata + MediaStore + History) ----

    fun startExport(projectId: String) {
        val project = _uiState.value.projects.firstOrNull { it.id == projectId } ?: return
        exportJob?.cancel()
        exportJob = viewModelScope.launch {
            _uiState.update {
                it.copy(exportStatus = ExportStatus.Running(0.02f, "Initializing export…"))
            }
            try {
                val est = ExportBitrateCalculator.calculate(
                    targetMb = project.exportTargetMb,
                    durationMs = project.trimmedDurationMs.coerceAtLeast(1000L),
                    audioBitrateKbps = project.exportAudioBitrateKbps
                )
                val result = ExportEngine.exportProject(
                    context = getApplication(),
                    project = project,
                    onProgress = { progress, phase ->
                        _uiState.update {
                            it.copy(exportStatus = ExportStatus.Running(progress, phase))
                        }
                    }
                )
                val entry = ExportHistoryEntry(
                    projectTitle = project.title,
                    estimatedMb = est.estimatedFinalMb,
                    finalSizeBytes = result.finalSizeBytes,
                    resolutionLabel = project.exportResolutionLabel,
                    fps = project.exportTargetFps ?: project.sourceFps.toInt().coerceIn(24, 60),
                    codec = project.exportCodec,
                    savedUri = result.savedUri?.toString()
                )
                val newHistory = listOf(entry) + _uiState.value.exportHistory
                repository.saveExportHistory(newHistory)
                _uiState.update {
                    it.copy(
                        exportStatus = result,
                        exportHistory = newHistory
                    )
                }
            } catch (_: CancellationException) {
                _uiState.update { it.copy(exportStatus = ExportStatus.Idle) }
            } catch (e: Throwable) {
                _uiState.update {
                    it.copy(
                        exportStatus = ExportStatus.Error(
                            e.localizedMessage ?: "Video export failed."
                        )
                    )
                }
            }
        }
    }

    fun clearExportHistory() {
        repository.saveExportHistory(emptyList())
        _uiState.update { it.copy(exportHistory = emptyList()) }
    }

    fun cancelExport() {
        exportJob?.cancel()
        _uiState.update { it.copy(exportStatus = ExportStatus.Idle) }
    }

    fun resetExportStatus() {
        if (_uiState.value.exportStatus !is ExportStatus.Running) {
            _uiState.update { it.copy(exportStatus = ExportStatus.Idle) }
        }
    }
}
