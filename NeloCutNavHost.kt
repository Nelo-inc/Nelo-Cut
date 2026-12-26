package com.nelocut.app.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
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
                }
            )
        }

        composable(
            route = Routes.STUDIO,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: return@composable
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
                        viewModel.updateProject(transform = transform, projectId = projectId)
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
                    onAnalyzeFaces = { viewModel.analyzeFacesOffline(projectId) }
                )
            }
        }
    }
}
