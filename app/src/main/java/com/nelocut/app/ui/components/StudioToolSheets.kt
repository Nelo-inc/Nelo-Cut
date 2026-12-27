package com.nelocut.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nelocut.app.data.ExportStatus
import com.nelocut.app.model.ExportBitrateCalculator
import com.nelocut.app.model.ExportHistoryEntry
import com.nelocut.app.model.ExportPreset
import com.nelocut.app.model.KeyframeInterpolation
import com.nelocut.app.model.KeyframeProperty
import com.nelocut.app.model.ManualBlurRegion
import com.nelocut.app.model.ReframeRatio
import com.nelocut.app.model.StudioTool
import com.nelocut.app.model.VideoProject
import com.nelocut.app.model.formatFileSizeMb
import com.nelocut.app.model.formatPreciseTime
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioToolBottomSheet(
    tool: StudioTool,
    project: VideoProject,
    exportStatus: ExportStatus,
    isAnalyzingAudio: Boolean,
    audioAnalysisProgress: Float,
    audioAnalysisMessage: String?,
    hasCachedAudio: Boolean,
    isAnalyzingFaces: Boolean,
    faceAnalysisProgress: Float,
    faceAnalysisMessage: String?,
    currentPositionMs: Long = 0L,
    exportHistory: List<ExportHistoryEntry> = emptyList(),
    isRecordingVoiceover: Boolean = false,
    voiceoverMicLevel: Float = 0f,
    voiceoverDurationMs: Long = 0L,
    onDismiss: () -> Unit,
    onUpdateProject: ((VideoProject) -> VideoProject) -> Unit,
    onStartExport: () -> Unit,
    onCancelExport: () -> Unit,
    onAnalyzeAudio: () -> Unit,
    onUpdateCleanCutThresholds: (thresholdDb: Float, minPauseSec: Float) -> Unit,
    onApplyJumpCuts: () -> Boolean,
    onResetCleanCut: () -> Unit,
    onAnalyzeFaces: () -> Unit,
    onActionFeedback: (String) -> Unit,
    onInsertFreezeFrame: (Long) -> Unit = {},
    onAddKeyframe: (KeyframeProperty, Float, KeyframeInterpolation) -> Unit = { _, _, _ -> },
    onRemoveKeyframe: (String) -> Unit = {},
    onImportSrt: () -> Unit = {},
    onExportSrt: () -> Unit = {},
    onExportVtt: () -> Unit = {},
    onPickLogoImage: () -> Unit = {},
    onPickBackgroundMusic: () -> Unit = {},
    onPickSfx: () -> Unit = {},
    onStartVoiceover: () -> Unit = {},
    onStopVoiceover: () -> Unit = {},
    onCancelVoiceover: () -> Unit = {},
    onPickCubeLut: () -> Unit = {},
    onPickOverlayMedia: () -> Unit = {},
    onClearExportHistory: () -> Unit = {},
    canUndo: Boolean = false,
    onUndo: () -> Unit = {},
    onPreviewTransitionCut: (Long) -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalHapticFeedback.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (tool) {
                StudioTool.EXPORT_MB -> ExportMbContent(
                    project = project,
                    exportStatus = exportStatus,
                    exportHistory = exportHistory,
                    onUpdateProject = onUpdateProject,
                    onStartExport = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onStartExport()
                    },
                    onCancelExport = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCancelExport()
                    }
                )

                StudioTool.CLEAN_CUT -> CleanCutContent(
                    project = project,
                    isAnalyzingAudio = isAnalyzingAudio,
                    audioAnalysisProgress = audioAnalysisProgress,
                    audioAnalysisMessage = audioAnalysisMessage,
                    hasCachedAudio = hasCachedAudio,
                    onAnalyzeAudio = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onAnalyzeAudio()
                    },
                    onUpdateThresholds = onUpdateCleanCutThresholds,
                    onApplyJumpCuts = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        val applied = onApplyJumpCuts()
                        if (applied) {
                            onActionFeedback(
                                "Clean Cut applied: −${String.format("%.1f", project.totalCutSilenceMs / 1000f)}s removed from timeline"
                            )
                            onDismiss()
                        } else {
                            onActionFeedback("Analyze audio or adjust the threshold to detect pauses.")
                        }
                    },
                    onReset = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onResetCleanCut()
                        onActionFeedback("Clean Cut edits have been reset.")
                    }
                )

                StudioTool.AUTO_BLUR -> AutoBlurContent(
                    project = project,
                    isAnalyzingFaces = isAnalyzingFaces,
                    faceAnalysisProgress = faceAnalysisProgress,
                    faceAnalysisMessage = faceAnalysisMessage,
                    onAnalyzeFaces = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onAnalyzeFaces()
                    },
                    onUpdateProject = onUpdateProject,
                    onConfirm = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onActionFeedback(
                            if (project.autoBlurEnabled) {
                                "Auto-Blur enabled live (${project.blurMode} · ${project.blurStyle} · ${(project.blurIntensity * 100).roundToInt()}%)"
                            } else {
                                "Auto-Blur disabled"
                            }
                        )
                        onDismiss()
                    }
                )

                StudioTool.AUTO_REFRAME -> AutoReframeContent(
                    project = project,
                    isAnalyzingFaces = isAnalyzingFaces,
                    faceAnalysisProgress = faceAnalysisProgress,
                    faceAnalysisMessage = faceAnalysisMessage,
                    onAnalyzeFaces = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onAnalyzeFaces()
                    },
                    onUpdateProject = onUpdateProject,
                    onConfirm = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onActionFeedback(
                            "Reframe applied: ${project.reframeRatio.label} (${project.reframeTracking})"
                        )
                        onDismiss()
                    }
                )

                StudioTool.SPEED -> SpeedRampContent(
                    project = project,
                    onUpdateProject = onUpdateProject,
                    onConfirm = {
                        onActionFeedback("Speed applied: ${String.format("%.2f×", project.playbackSpeed)} (${project.speedRampPreset.label})")
                        onDismiss()
                    }
                )

                StudioTool.TRANSFORM -> TransformContent(
                    project = project,
                    onUpdateProject = onUpdateProject,
                    onConfirm = {
                        onActionFeedback("Transform applied (${project.rotationDeg}° · ${project.reframeRatio.label})")
                        onDismiss()
                    }
                )

                StudioTool.FREEZE -> FreezeFrameContent(
                    currentPositionMs = currentPositionMs,
                    onInsertFreeze = { durMs ->
                        onInsertFreezeFrame(durMs)
                        onDismiss()
                    }
                )

                StudioTool.KEYFRAMES -> KeyframesContent(
                    project = project,
                    currentPositionMs = currentPositionMs,
                    onAddKeyframe = onAddKeyframe,
                    onRemoveKeyframe = onRemoveKeyframe,
                    onUpdateProject = onUpdateProject
                )

                StudioTool.TRANSITIONS -> TransitionsContent(
                    project = project,
                    onUpdateProject = onUpdateProject,
                    onPreviewCut = { posMs ->
                        onPreviewTransitionCut(posMs)
                        onDismiss()
                    },
                    onConfirm = {
                        onActionFeedback("Transition saved.")
                        onDismiss()
                    }
                )

                StudioTool.OVERLAY -> OverlayPipSheetContent(
                    project = project,
                    onPickOverlayMedia = onPickOverlayMedia,
                    onUpdateProject = onUpdateProject,
                    onFeedback = onActionFeedback
                )

                StudioTool.AI_DIRECTOR -> AiDirectorContent(
                    project = project,
                    canUndo = canUndo,
                    onApplyAiEdit = { updatedProject, summary ->
                        onUpdateProject { updatedProject }
                        onActionFeedback("AI Auto-Edit: $summary")
                    },
                    onUndo = {
                        onUndo()
                        onActionFeedback("AI Auto-Edit undone.")
                    },
                    onDismiss = onDismiss
                )

                StudioTool.TEXT -> TextOverlayContent(
                    project = project,
                    currentPositionMs = currentPositionMs,
                    onUpdateProject = onUpdateProject,
                    onActionFeedback = onActionFeedback
                )

                StudioTool.SUBTITLES -> SubtitlesContent(
                    project = project,
                    currentPositionMs = currentPositionMs,
                    onImportSrt = onImportSrt,
                    onExportSrt = onExportSrt,
                    onExportVtt = onExportVtt,
                    onUpdateProject = onUpdateProject
                )

                StudioTool.STICKERS -> StickersWatermarkContent(
                    project = project,
                    currentPositionMs = currentPositionMs,
                    onPickLogoImage = onPickLogoImage,
                    onUpdateProject = onUpdateProject,
                    onActionFeedback = onActionFeedback
                )

                StudioTool.AUDIO -> AudioMixContent(
                    project = project,
                    onPickBackgroundMusic = onPickBackgroundMusic,
                    onPickSfx = onPickSfx,
                    onUpdateProject = onUpdateProject,
                    onActionFeedback = onActionFeedback
                )

                StudioTool.VOICEOVER -> VoiceoverContent(
                    isRecording = isRecordingVoiceover,
                    micLevel = voiceoverMicLevel,
                    recordedDurationMs = voiceoverDurationMs,
                    currentPositionMs = currentPositionMs,
                    onStartRecord = onStartVoiceover,
                    onStopRecord = onStopVoiceover,
                    onCancelRecord = onCancelVoiceover
                )

                StudioTool.AUDIO_CLEAN -> AudioCleanContent(
                    project = project,
                    onUpdateProject = onUpdateProject
                )

                StudioTool.ADJUST -> ColorAdjustContent(
                    project = project,
                    onUpdateProject = onUpdateProject
                )

                StudioTool.LUT_EFFECTS -> LutEffectsContent(
                    project = project,
                    onPickCubeLut = onPickCubeLut,
                    onUpdateProject = onUpdateProject
                )

                StudioTool.MASK -> MaskContent(
                    project = project,
                    onUpdateProject = onUpdateProject
                )

                StudioTool.INFO -> MediaInfoContent(
                    project = project,
                    exportHistory = exportHistory,
                    onClearHistory = onClearExportHistory
                )

                StudioTool.SPLIT, StudioTool.DELETE, StudioTool.REVERSE -> {
                    onDismiss()
                }
            }
        }
    }
}

@Composable
private fun SheetHeader(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(46.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(23.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// =====================================================================
// 1. EXPORT MB (Exact Target Size + Anti-Bloat Presets + Privacy Strip)
// =====================================================================

@Composable
private fun ExportMbContent(
    project: VideoProject,
    exportStatus: ExportStatus,
    exportHistory: List<ExportHistoryEntry> = emptyList(),
    onUpdateProject: ((VideoProject) -> VideoProject) -> Unit,
    onStartExport: () -> Unit,
    onCancelExport: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val audioKbps = when (project.exportPreset) {
        ExportPreset.WHATSAPP_STATUS -> 96
        ExportPreset.INSTAGRAM_REELS -> 160
        else -> if (project.exportTargetMb <= 10) 96 else 128
    }
    val estimate = ExportBitrateCalculator.calculate(
        targetMb = project.exportTargetMb,
        durationMs = project.trimmedDurationMs,
        audioBitrateKbps = audioKbps
    )

    SheetHeader(
        icon = Icons.Rounded.Compress,
        title = "Export MB",
        subtitle = "Local Media3 Transformer · no watermark"
    )

    // Quick target MB FilterChips
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Quick size target", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val quickTargets = listOf(
                10 to "10 MB Discord",
                25 to "25 MB Email",
                50 to "50 MB"
            )
            quickTargets.forEach { (mb, label) ->
                val selected = project.exportTargetMb == mb && project.exportPreset == ExportPreset.CUSTOM_MB
                FilterChip(
                    selected = selected,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onUpdateProject {
                            it.copy(
                                exportPreset = ExportPreset.CUSTOM_MB,
                                exportTargetMb = mb,
                                exportCodec = "H.264",
                                exportMaxHeight = null,
                                exportTargetFps = null
                            )
                        }
                    },
                    label = { Text(label) },
                    leadingIcon = if (selected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        }
    }

    // M3 Slider 2 MB -> 500 MB + Live formula readout card
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "File size limit",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "${project.exportTargetMb} MB",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            Slider(
                value = project.exportTargetMb.toFloat().coerceIn(2f, 500f),
                onValueChange = { raw ->
                    val rounded = raw.roundToInt().coerceIn(2, 500)
                    onUpdateProject {
                        it.copy(
                            exportPreset = ExportPreset.CUSTOM_MB,
                            exportTargetMb = rounded
                        )
                    }
                },
                valueRange = 2f..500f
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Target video: ${estimate.videoBitrateKbps} kbps",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Audio: ${estimate.audioBitrateKbps} kbps · -5% margin",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "Estimated final: ~${String.format("%.1f", estimate.estimatedFinalMb)} MB for ${formatPreciseTime(project.trimmedDurationMs)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    // Anti-Bloat one-tap preset buttons
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Anti-Bloat Presets", style = MaterialTheme.typography.labelLarge)

        PresetActionRow(
            icon = Icons.Rounded.Speed,
            title = "WhatsApp Status",
            subtitle = "720p · 30 fps · H.264 · optimized ≤ 16 MB",
            selected = project.exportPreset == ExportPreset.WHATSAPP_STATUS,
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onUpdateProject {
                    it.copy(
                        exportPreset = ExportPreset.WHATSAPP_STATUS,
                        exportTargetMb = 16,
                        exportCodec = "H.264",
                        exportMaxHeight = 720,
                        exportTargetFps = 30
                    )
                }
            }
        )

        PresetActionRow(
            icon = Icons.Rounded.HighQuality,
            title = "Instagram Reels 1080p 60fps",
            subtitle = "1080×1920 · 60 fps · H.264 · max clarity",
            selected = project.exportPreset == ExportPreset.INSTAGRAM_REELS,
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onUpdateProject {
                    it.copy(
                        exportPreset = ExportPreset.INSTAGRAM_REELS,
                        exportTargetMb = 60,
                        exportCodec = "H.264",
                        exportMaxHeight = 1080,
                        exportTargetFps = 60,
                        reframeRatio = ReframeRatio.VERTICAL_9_16
                    )
                }
            }
        )

        PresetActionRow(
            icon = Icons.Rounded.SaveAlt,
            title = "Archive H.265 (HEVC)",
            subtitle = "Efficient H.265 · original resolution · compact file",
            selected = project.exportPreset == ExportPreset.ARCHIVE_HEVC,
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onUpdateProject {
                    it.copy(
                        exportPreset = ExportPreset.ARCHIVE_HEVC,
                        exportCodec = "H.265",
                        exportMaxHeight = null,
                        exportTargetFps = null
                    )
                }
            }
        )
    }

    // Clean Export (Privacy) M3 Switch — ON by default
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.PrivacyTip,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Strip EXIF / GPS / Device metadata",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Clean Export saves only clean video/audio streams to Gallery",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = project.exportStripMetadata,
                onCheckedChange = { checked ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onUpdateProject { it.copy(exportStripMetadata = checked) }
                },
                thumbContent = if (project.exportStripMetadata) {
                    {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(SwitchDefaults.IconSize)
                        )
                    }
                } else null
            )
        }
    }

    // Live export progress / result / action button
    when (exportStatus) {
        is ExportStatus.Running -> {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = exportStatus.phaseLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${(exportStatus.progress * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    LinearProgressIndicator(
                        progress = { exportStatus.progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        strokeCap = StrokeCap.Round
                    )
                    OutlinedButton(
                        onClick = onCancelExport,
                        shape = CircleShape,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cancel")
                    }
                }
            }
        }

        is ExportStatus.Success -> {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Saved to Gallery (Movies/NeloCut)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        val privacyNote = if (exportStatus.metadataStripped) " · Metadata stripped" else ""
                        Text(
                            text = "${formatFileSizeMb(exportStatus.finalSizeBytes)}$privacyNote",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
            Button(
                onClick = onStartExport,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Export again")
            }
        }

        is ExportStatus.Error -> {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Text(
                        text = exportStatus.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
            Button(
                onClick = onStartExport,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Retry export")
            }
        }

        ExportStatus.Idle -> {
            // v2.0 Pro Export Controls (Resolution, FPS, Audio Bitrate, HDR/SDR)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Export Resolution & FPS", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Auto", "720p", "1080p", "4K").forEach { res ->
                            FilterChip(
                                selected = project.exportResolutionLabel == res,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onUpdateProject { it.copy(exportResolutionLabel = res) }
                                },
                                label = { Text(res) },
                                shape = CircleShape
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(24, 30, 60).forEach { fps ->
                            val selected = (project.exportTargetFps ?: 30) == fps
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onUpdateProject { it.copy(exportTargetFps = fps) }
                                },
                                label = { Text("$fps fps") },
                                shape = CircleShape
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(96, 128, 192).forEach { ab ->
                            FilterChip(
                                selected = project.exportAudioBitrateKbps == ab,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onUpdateProject { it.copy(exportAudioBitrateKbps = ab) }
                                },
                                label = { Text("$ab kbps") },
                                shape = CircleShape
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("HDR (metadata passthrough)", style = MaterialTheme.typography.bodySmall)
                        Switch(
                            checked = project.exportHdr,
                            onCheckedChange = { hdr ->
                                onUpdateProject { it.copy(exportHdr = hdr) }
                            }
                        )
                    }
                    if (exportHistory.isNotEmpty()) {
                        val last = exportHistory.first()
                        val actualMb = last.finalSizeBytes / (1024.0 * 1024.0)
                        Text(
                            text = "Ultimul export: estimat ${String.format("%.1f", last.estimatedMb)} MB vs final ${String.format("%.1f", actualMb)} MB",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            Button(
                onClick = onStartExport,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.IosShare,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Export Video (${project.exportCodec} · ≤ ${project.exportTargetMb} MB)",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun PresetActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// =====================================================================
// 2. CLEAN CUT (Smart Silence Cut — MediaExtractor + MediaCodec 50ms)
// =====================================================================

@Composable
private fun CleanCutContent(
    project: VideoProject,
    isAnalyzingAudio: Boolean,
    audioAnalysisProgress: Float,
    audioAnalysisMessage: String?,
    hasCachedAudio: Boolean,
    onAnalyzeAudio: () -> Unit,
    onUpdateThresholds: (thresholdDb: Float, minPauseSec: Float) -> Unit,
    onApplyJumpCuts: () -> Unit,
    onReset: () -> Unit
) {
    val cutSeconds = project.totalCutSilenceMs / 1000f
    val pauseCount = project.silenceSegments.size

    SheetHeader(
        icon = Icons.Rounded.ContentCut,
        title = "Clean Cut",
        subtitle = "Local RMS silence detection (50 ms)"
    )

    // Analyze button + live progress
    FilledTonalButton(
        onClick = onAnalyzeAudio,
        enabled = !isAnalyzingAudio,
        shape = CircleShape,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.GraphicEq,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            if (isAnalyzingAudio) {
                "Analyzing audio track… ${(audioAnalysisProgress * 100).roundToInt()}%"
            } else if (hasCachedAudio) {
                "Re-analyze audio track"
            } else {
                "Analyze audio"
            }
        )
    }

    AnimatedVisibility(visible = isAnalyzingAudio) {
        LinearProgressIndicator(
            progress = { audioAnalysisProgress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            strokeCap = StrokeCap.Round
        )
    }

    // Live indicator showing how many seconds will be cut
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (pauseCount > 0) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (pauseCount > 0) {
                        "$pauseCount pauses detected"
                    } else {
                        audioAnalysisMessage ?: "Tap Analyze audio to detect silent pauses"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (pauseCount > 0) {
                    val remaining = ((project.effectiveTrimEndMs - project.trimStartMs - project.totalCutSilenceMs)
                        .coerceAtLeast(0L))
                    Text(
                        text = "Duration after cuts: ${formatPreciseTime(remaining)}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (pauseCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = "−${String.format("%.1f", cutSeconds)}s",
                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }

    // Slider 1: Silence threshold (-50 dB .. -20 dB, default -35 dB)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Silence threshold", style = MaterialTheme.typography.labelLarge)
            Text(
                text = "${project.silenceThresholdDb.roundToInt()} dB",
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = project.silenceThresholdDb.coerceIn(-50f, -20f),
            onValueChange = { value ->
                onUpdateThresholds(value, project.minPauseSec)
            },
            valueRange = -50f..-20f
        )
    }

    // Slider 2: Minimum pause duration (0.2s .. 2.0s, default 0.5s)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Minimum pause duration", style = MaterialTheme.typography.labelLarge)
            Text(
                text = "${String.format("%.1f", project.minPauseSec)} s",
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = project.minPauseSec.coerceIn(0.2f, 2.0f),
            onValueChange = { value ->
                onUpdateThresholds(project.silenceThresholdDb, value)
            },
            valueRange = 0.2f..2.0f
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (project.cleanCutEnabled || project.silenceSegments.isNotEmpty()) {
            TextButton(
                onClick = onReset,
                shape = CircleShape
            ) {
                Text("Reset")
            }
        }
        Button(
            onClick = onApplyJumpCuts,
            enabled = hasCachedAudio && pauseCount > 0 && !isAnalyzingAudio,
            shape = CircleShape,
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Cut pauses")
        }
    }
}

// =====================================================================
// 3. AUTO-BLUR (Privacy & Redact — Bundled ML Kit Face Detection)
// =====================================================================

@Composable
private fun AutoBlurContent(
    project: VideoProject,
    isAnalyzingFaces: Boolean,
    faceAnalysisProgress: Float,
    faceAnalysisMessage: String?,
    onAnalyzeFaces: () -> Unit,
    onUpdateProject: ((VideoProject) -> VideoProject) -> Unit,
    onConfirm: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val framesWithFaces = project.faceTrackFrames.count { it.faces.isNotEmpty() }

    SheetHeader(
        icon = Icons.Rounded.BlurOn,
        title = "Auto-Blur",
        subtitle = "ML Kit Face Detection · offline & private"
    )

    // Detect faces CTA
    FilledTonalButton(
        onClick = onAnalyzeFaces,
        enabled = !isAnalyzingFaces,
        shape = CircleShape,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.FaceRetouchingNatural,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            if (isAnalyzingFaces) {
                "Scanning faces offline… ${(faceAnalysisProgress * 100).roundToInt()}%"
            } else if (project.faceTrackFrames.isNotEmpty()) {
                "Re-scan faces ($framesWithFaces frames detected)"
            } else {
                "Detect faces (ML Kit)"
            }
        )
    }

    AnimatedVisibility(visible = isAnalyzingFaces) {
        LinearProgressIndicator(
            progress = { faceAnalysisProgress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            strokeCap = StrokeCap.Round
        )
    }

    if (!faceAnalysisMessage.isNullOrBlank()) {
        Text(
            text = faceAnalysisMessage,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    // v2.0 Extended Auto-Blur modes
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf("Faces", "Plates/Screens", "Manual zones").forEach { mode ->
            FilterChip(
                selected = project.blurMode == mode,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onUpdateProject { it.copy(blurMode = mode, blurTarget = mode, autoBlurEnabled = true) }
                },
                label = { Text(mode) },
                shape = CircleShape
            )
        }
    }

    if (project.blurMode != "Faces") {
        FilledTonalButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                val newRegion = ManualBlurRegion(
                    label = "Zone ${project.manualBlurRegions.size + 1}",
                    startMs = 0L,
                    endMs = project.durationMs.coerceAtLeast(60_000L)
                )
                onUpdateProject {
                    it.copy(
                        autoBlurEnabled = true,
                        manualBlurRegions = it.manualBlurRegions + newRegion
                    )
                }
            },
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("+ Add manual blur zone (${project.manualBlurRegions.size})")
        }
    }

    // M3 Switch: Face Blur
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Blur faces", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "Tracks and blurs faces throughout the clip",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = project.autoBlurEnabled,
                onCheckedChange = { enabled ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onUpdateProject { it.copy(autoBlurEnabled = enabled, blurTarget = "Faces") }
                },
                thumbContent = if (project.autoBlurEnabled) {
                    {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(SwitchDefaults.IconSize)
                        )
                    }
                } else null
            )
        }
    }

    // Blur intensity M3 Slider
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Effect intensity", style = MaterialTheme.typography.labelLarge)
            Text(
                text = "${(project.blurIntensity * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = project.blurIntensity.coerceIn(0.15f, 1.0f),
            onValueChange = { value ->
                onUpdateProject { it.copy(blurIntensity = value) }
            },
            valueRange = 0.15f..1.0f
        )
    }

    ChipSection(
        label = "Blur style",
        options = listOf("Gaussian", "Pixelated", "Discreet"),
        selected = project.blurStyle,
        onSelect = { style ->
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onUpdateProject { it.copy(blurStyle = style) }
        }
    )

    Button(
        onClick = onConfirm,
        shape = CircleShape,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Apply to preview")
    }
}

// =====================================================================
// 4. AUTO-REFRAME (16:9 -> 9:16 Dynamic Subject Tracking)
// =====================================================================

@Composable
private fun AutoReframeContent(
    project: VideoProject,
    isAnalyzingFaces: Boolean,
    faceAnalysisProgress: Float,
    faceAnalysisMessage: String?,
    onAnalyzeFaces: () -> Unit,
    onUpdateProject: ((VideoProject) -> VideoProject) -> Unit,
    onConfirm: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val trackedCount = project.faceTrackFrames.count { it.faces.isNotEmpty() }

    SheetHeader(
        icon = Icons.Rounded.Crop,
        title = "Auto-Reframe",
        subtitle = "16:9 → 9:16 with smooth speaker tracking"
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Aspect ratio", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReframeRatio.entries.forEach { ratio ->
                val isSelected = project.reframeRatio == ratio
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onUpdateProject { it.copy(reframeRatio = ratio) }
                    },
                    label = { Text(ratio.label) },
                    leadingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        }
    }

    ChipSection(
        label = "Subject tracking mode",
        options = listOf("Center", "Subject", "Dynamic"),
        selected = project.reframeTracking,
        onSelect = { value ->
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onUpdateProject { it.copy(reframeTracking = value) }
        }
    )

    FilledTonalButton(
        onClick = onAnalyzeFaces,
        enabled = !isAnalyzingFaces,
        shape = CircleShape,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.FaceRetouchingNatural,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            if (isAnalyzingFaces) {
                "Analyzing subject… ${(faceAnalysisProgress * 100).roundToInt()}%"
            } else if (trackedCount > 0) {
                "Subject tracked ($trackedCount smooth keyframes)"
            } else {
                "Detect subject (ML Kit)"
            }
        )
    }

    AnimatedVisibility(visible = isAnalyzingFaces) {
        LinearProgressIndicator(
            progress = { faceAnalysisProgress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            strokeCap = StrokeCap.Round
        )
    }

    if (!faceAnalysisMessage.isNullOrBlank()) {
        Text(
            text = faceAnalysisMessage,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Button(
        onClick = onConfirm,
        shape = CircleShape,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Apply ${project.reframeRatio.label} framing")
    }
}

@Composable
private fun ChipSection(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelect(option) },
                    label = { Text(option) },
                    leadingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        }
    }
}
