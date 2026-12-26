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
import com.nelocut.app.model.VideoProject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NeloCutUiState(
    val projects: List<VideoProject> = emptyList(),
    val isImporting: Boolean = false,
    val isAnalyzingAudio: Boolean = false,
    val audioAnalysisProgress: Float = 0f,
    val audioAnalysisMessage: String? = null,
    val isAnalyzingFaces: Boolean = false,
    val faceAnalysisProgress: Float = 0f,
    val faceAnalysisMessage: String? = null,
    val exportStatus: ExportStatus = ExportStatus.Idle
)

class NeloCutViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ProjectRepository(application)
    private val audioCache = HashMap<String, AudioAnalysisResult>()
    private var exportJob: Job? = null
    private var audioJob: Job? = null
    private var faceJob: Job? = null

    private val _uiState = MutableStateFlow(
        NeloCutUiState(projects = repository.loadProjects())
    )
    val uiState: StateFlow<NeloCutUiState> = _uiState.asStateFlow()

    fun hasCachedAudio(projectId: String): Boolean = audioCache.containsKey(projectId)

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

    fun updateProject(projectId: String, transform: (VideoProject) -> VideoProject) {
        val updated = _uiState.value.projects.map { project ->
            if (project.id == projectId) {
                transform(project).copy(lastEditedMillis = System.currentTimeMillis())
            } else {
                project
            }
        }.sortedByDescending { it.lastEditedMillis }
        repository.saveProjects(updated)
        _uiState.update { it.copy(projects = updated) }
    }

    fun deleteProject(projectId: String) {
        val target = _uiState.value.projects.firstOrNull { it.id == projectId }
        repository.deleteThumbnail(target?.thumbnailPath)
        audioCache.remove(projectId)
        val updated = _uiState.value.projects.filterNot { it.id == projectId }
        repository.saveProjects(updated)
        _uiState.update { it.copy(projects = updated) }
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

                updateProject(
                    projectId = projectId,
                    transform = {
                        it.copy(
                            silenceSegments = detection.silenceSegments,
                            keepSegments = if (it.cleanCutEnabled) detection.keepSegments else it.keepSegments
                        )
                    }
                )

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

    // ---- Export MB (Offline Media3 Transformer + Clean Metadata + MediaStore) ----

    fun startExport(projectId: String) {
        val project = _uiState.value.projects.firstOrNull { it.id == projectId } ?: return
        exportJob?.cancel()
        exportJob = viewModelScope.launch {
            _uiState.update {
                it.copy(exportStatus = ExportStatus.Running(0.02f, "Inițializare export offline…"))
            }
            try {
                val result = ExportEngine.exportProject(
                    context = getApplication(),
                    project = project,
                    onProgress = { progress, phase ->
                        _uiState.update {
                            it.copy(exportStatus = ExportStatus.Running(progress, phase))
                        }
                    }
                )
                _uiState.update { it.copy(exportStatus = result) }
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
