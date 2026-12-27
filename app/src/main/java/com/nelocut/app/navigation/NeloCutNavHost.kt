package com.nelocut.app.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nelocut.app.ui.screens.HomeScreen
import com.nelocut.app.ui.screens.StudioScreen
import com.nelocut.app.viewmodel.NeloCutViewModel

object Routes {
    const val HOME = "home"
    const val STUDIO = "studio/{projectId}"

    fun studio(projectId: String): String = "studio/$projectId"
}

@Composable
fun NeloCutNavHost(
    viewModel: NeloCutViewModel = viewModel()
) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsState()

    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        enterTransition = {
            fadeIn(animationSpec = tween(220)) +
                slideInHorizontally(animationSpec = tween(240)) { it / 8 }
        },
        exitTransition = {
            fadeOut(animationSpec = tween(180))
        },
        popEnterTransition = {
            fadeIn(animationSpec = tween(220))
        },
        popExitTransition = {
            fadeOut(animationSpec = tween(180)) +
                slideOutHorizontally(animationSpec = tween(240)) { it / 8 }
        }
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                projects = uiState.projects,
                isImporting = uiState.isImporting,
                recoverableDraftId = uiState.recoverableDraftId,
                onVideoPicked = { uri ->
                    viewModel.importVideo(uri) { projectId ->
                        navController.navigate(Routes.studio(projectId))
                    }
                },
                onOpenProject = { projectId ->
                    navController.navigate(Routes.studio(projectId))
                },
                onDeleteProject = { projectId ->
                    viewModel.deleteProject(projectId)
                },
                onDuplicateProject = { projectId ->
                    viewModel.duplicateProject(projectId)
                },
                onRenameProject = { projectId, title ->
                    viewModel.renameProject(projectId, title)
                },
                onDismissRecoverDraft = {
                    viewModel.dismissRecoverableDraft()
                }
            )
        }

        composable(
            route = Routes.STUDIO,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: return@composable
            DisposableEffect(projectId) {
                viewModel.markActiveDraft(projectId)
                onDispose { viewModel.markActiveDraft(null) }
            }
            val project = uiState.projects.firstOrNull { it.id == projectId }
            if (project != null) {
                StudioScreen(
                    project = project,
                    exportStatus = uiState.exportStatus,
                    isAnalyzingAudio = uiState.isAnalyzingAudio,
                    audioAnalysisProgress = uiState.audioAnalysisProgress,
                    audioAnalysisMessage = uiState.audioAnalysisMessage,
                    hasCachedAudio = viewModel.hasCachedAudio(projectId),
                    isAnalyzingFaces = uiState.isAnalyzingFaces,
                    faceAnalysisProgress = uiState.faceAnalysisProgress,
                    faceAnalysisMessage = uiState.faceAnalysisMessage,
                    onBack = { navController.popBackStack() },
                    onUpdateProject = { transform ->
                        viewModel.updateProject(projectId = projectId, transform = transform)
                    },
                    onStartExport = { viewModel.startExport(projectId) },
                    onCancelExport = { viewModel.cancelExport() },
                    onResetExportStatus = { viewModel.resetExportStatus() },
                    onAnalyzeAudio = { viewModel.analyzeAudioForCleanCut(projectId) },
                    onUpdateCleanCutThresholds = { thresholdDb, minPauseSec ->
                        viewModel.updateCleanCutThresholds(
                            projectId = projectId,
                            thresholdDb = thresholdDb,
                            minPauseSec = minPauseSec
                        )
                    },
                    onApplyJumpCuts = { viewModel.applyCleanCutJumpCuts(projectId) },
                    onResetCleanCut = { viewModel.resetCleanCut(projectId) },
                    onAnalyzeFaces = { viewModel.analyzeFacesOffline(projectId) },
                    exportHistory = uiState.exportHistory,
                    canUndo = uiState.canUndo,
                    canRedo = uiState.canRedo,
                    onUndo = { viewModel.undo(projectId) },
                    onRedo = { viewModel.redo(projectId) },
                    onSplitAt = { pos -> viewModel.splitClipAt(projectId, pos) },
                    onInsertFreezeFrame = { pos, dur -> viewModel.insertFreezeFrame(projectId, pos, dur) },
                    onToggleReverseClip = { clipId -> viewModel.toggleReverseClip(projectId, clipId) },
                    onAddMarker = { pos, note -> viewModel.addMarker(projectId, pos, note) },
                    onAddKeyframe = { clipId, timeMs, prop, value, interp ->
                        viewModel.addOrUpdateKeyframe(projectId, clipId, timeMs, prop, value, interp)
                    },
                    onRemoveKeyframe = { clipId, kfId ->
                        viewModel.removeKeyframe(projectId, clipId, kfId)
                    },
                    onClearExportHistory = { viewModel.clearExportHistory() }
                )
            }
        }
    }
}
