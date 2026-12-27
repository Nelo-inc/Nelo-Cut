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
import com.nelocut.app.data.ProjectRepository
import com.nelocut.app.data.VideoMetadataHelper
import com.nelocut.app.model.ExportBitrateCalculator
import com.nelocut.app.model.ExportHistoryEntry
import com.nelocut.app.model.Keyframe
import com.nelocut.app.model.KeyframeInterpolation
import com.nelocut.app.model.KeyframeProperty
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
                recoverableDraftId = lastDraft
            )
        }
    )
    val uiState: StateFlow<NeloCutUiState> = _uiState.asStateFlow()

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
            val newProject = VideoMetadataHelper.createProjectFromUri(context, uri)
            val updated = listOf(newProject) + _uiState.value.projects
            repository.saveProjects(updated)
            _uiState.update { it.copy(projects = updated, isImporting = false) }
            onImported(newProject.id)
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
            title = "${target.title} (Copie)",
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

    // ---- v2.0 Advanced Timeline Actions (Split, Duplicate, Delete, Freeze, Reverse, Markers, Keyframes) ----

    fun splitClipAt(projectId: String, positionMs: Long): Boolean {
        val project = _uiState.value.projects.firstOrNull { it.id == projectId } ?: return false
        val clips = project.effectiveClips
        val idx = clips.indexOfFirst { positionMs > it.startMs + 200L && positionMs < it.endMs - 200L }
        if (idx < 0) return false
        val target = clips[idx]
        val offsetInClip = positionMs - target.startMs
        val sourceSplit = (target.sourceStartMs + offsetInClip).coerceIn(target.sourceStartMs + 100L, target.sourceEndMs - 100L)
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
        val newClips = clips.toMutableList().apply {
            removeAt(idx)
            add(idx, firstHalf)
            add(idx + 1, secondHalf)
        }
        updateProject(projectId) {
            it.copy(clips = newClips, selectedClipId = secondHalf.id)
        }
        return true
    }

    fun duplicateSelectedClip(projectId: String, clipId: String?): Boolean {
        val project = _uiState.value.projects.firstOrNull { it.id == projectId } ?: return false
        val clips = project.effectiveClips
        val idx = clips.indexOfFirst { it.id == clipId }.takeIf { it >= 0 } ?: clips.lastIndex
        if (idx < 0) return false
        val target = clips[idx]
        val dup = target.copy(
            id = UUID.randomUUID().toString(),
            startMs = target.endMs,
            endMs = target.endMs + target.durationMs
        )
        val newClips = clips.toMutableList().apply { add(idx + 1, dup) }
        updateProject(projectId) { it.copy(clips = newClips, selectedClipId = dup.id) }
        return true
    }

    fun deleteClip(projectId: String, clipId: String?): Boolean {
        val project = _uiState.value.projects.firstOrNull { it.id == projectId } ?: return false
        val clips = project.effectiveClips
        if (clips.size <= 1) return false
        val targetId = clipId ?: clips.last().id
        val newClips = clips.filterNot { it.id == targetId }
        if (newClips.isEmpty()) return false
        updateProject(projectId) {
            it.copy(clips = newClips, selectedClipId = newClips.first().id)
        }
        return true
    }

    fun insertFreezeFrame(projectId: String, positionMs: Long, durationMs: Long = 2000L): Boolean {
        val project = _uiState.value.projects.firstOrNull { it.id == projectId } ?: return false
        val clips = project.effectiveClips
        val idx = clips.indexOfFirst { positionMs in it.startMs..it.endMs }.takeIf { it >= 0 } ?: 0
        val clampedDur = durationMs.coerceIn(1000L, 5000L)
        val freezeClip = TimelineClip(
            id = UUID.randomUUID().toString(),
            startMs = positionMs,
            endMs = positionMs + clampedDur,
            sourceStartMs = positionMs,
            sourceEndMs = positionMs + 250L,
            isFreezeFrame = true,
            freezeDurationMs = clampedDur,
            freezeAtSourceMs = positionMs
        )
        val newClips = clips.toMutableList().apply {
            add((idx + 1).coerceAtMost(size), freezeClip)
        }
        updateProject(projectId) { it.copy(clips = newClips, selectedClipId = freezeClip.id) }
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
            note = note.trim().ifBlank { "Marcaj" }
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
                    audioAnalysisMessage = "Decodare PCM și analiză RMS (50 ms)…"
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
                            audioAnalysisMessage = "Clipul nu conține o pistă audio analizabilă."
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

                // Also add smart auto-markers for detected silences
                val autoMarkers = detection.silenceSegments.take(15).mapIndexed { idx, s ->
                    TimelineMarker(timeMs = s.startMs, note = "Pauză ${idx + 1}")
                }

                updateProject(projectId = projectId) {
                    it.copy(
                        silenceSegments = detection.silenceSegments,
                        keepSegments = if (it.cleanCutEnabled) detection.keepSegments else it.keepSegments,
                        markers = (it.markers.filterNot { m -> m.note.startsWith("Pauză ") } + autoMarkers).sortedBy { m -> m.timeMs }
                    )
                }

                val message = if (detection.silenceSegments.isEmpty()) {
                    "Nu s-au detectat pauze mai lungi de ${String.format("%.1f", project.minPauseSec)}s."
                } else {
                    "${detection.silenceSegments.size} pauze detectate (−${String.format("%.1f", detection.removedDurationMs / 1000f)}s)"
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
                        audioAnalysisMessage = "Eroare analiză audio: ${e.localizedMessage ?: "format nesuportat"}"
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
                    faceAnalysisMessage = "Scanare fețe offline (ML Kit)…"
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
                    "Detectate până la $totalFacesMax fețe ($framesWithFaces/${keyframes.size} cadre)."
                } else {
                    "Nu au fost detectate fețe în clip."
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
                        faceAnalysisMessage = "Eroare ML Kit: ${e.localizedMessage ?: "necunoscută"}"
                    )
                }
            }
        }
    }

    // ---- Export MB (Offline Media3 Transformer + Clean Metadata + MediaStore + History) ----

    fun startExport(projectId: String) {
        val project = _uiState.value.projects.firstOrNull { it.id == projectId } ?: return
        exportJob?.cancel()
        exportJob = viewModelScope.launch {
            _uiState.update {
                it.copy(exportStatus = ExportStatus.Running(0.02f, "Inițializare export offline…"))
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
                            e.localizedMessage ?: "Exportul video a eșuat."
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
