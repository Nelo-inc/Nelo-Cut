package com.nelocut.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nelocut.app.data.AiDirectorEngine
import com.nelocut.app.model.VideoProject
import kotlinx.coroutines.launch

@Composable
fun AiDirectorContent(
    project: VideoProject,
    canUndo: Boolean,
    onApplyAiEdit: (VideoProject, String) -> Unit,
    onUndo: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var packReady by remember { mutableStateOf(AiDirectorEngine.isPackReady(context)) }
    var isInstallingPack by remember { mutableStateOf(false) }
    var isAnalyzing by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var statusMessage by remember { mutableStateOf("") }
    var lastSummary by remember { mutableStateOf<String?>(null) }

    var cutSilences by remember { mutableStateOf(true) }
    var splitOnBeats by remember { mutableStateOf(true) }
    var addTransitions by remember { mutableStateOf(true) }
    var addDynamicZoom by remember { mutableStateOf(true) }

    V2SheetHeader(
        icon = Icons.Rounded.AutoAwesome,
        title = "AI Director (Offline)",
        subtitle = "On-device ML Kit face tracking + audio beat & silence auto-editor"
    )

    // Local pack status card
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (packReady) MaterialTheme.colorScheme.secondaryContainer
        else MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (packReady) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (packReady) Icons.Rounded.OfflineBolt else Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            tint = if (packReady) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (packReady) "Offline AI Pack Ready" else "Local AI Analysis Pack",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (packReady) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (packReady) "ML Kit + RMS beat detector active on device"
                        else "Activate once for 100% offline auto-editing (0 cloud uploads)",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (packReady) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isInstallingPack) {
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                )
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            } else if (!packReady) {
                FilledTonalButton(
                    onClick = {
                        isInstallingPack = true
                        progress = 0.05f
                        scope.launch {
                            val ok = AiDirectorEngine.downloadOrActivatePack(context) { p, msg ->
                                progress = p
                                statusMessage = msg
                            }
                            isInstallingPack = false
                            packReady = ok
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Download & Enable Offline Pack")
                }
            }
        }
    }

    // Auto-edit options card
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            AiOptionRow("Cut silence pauses", "Remove dead air automatically", cutSilences) { cutSilences = it }
            AiOptionRow("Split on audio beats", "Sync segment cuts to energy peaks", splitOnBeats) { splitOnBeats = it }
            AiOptionRow("Smart transitions", "Crossfade, Zoom In, Whip & Flash", addTransitions) { addTransitions = it }
            AiOptionRow("Dynamic face zoom", "Subtle punch-in keyframes via ML Kit", addDynamicZoom) { addDynamicZoom = it }
        }
    }

    if (isAnalyzing) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(statusMessage.ifBlank { "Analyzing clip locally…" }, style = MaterialTheme.typography.labelLarge)
                }
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                )
            }
        }
    }

    if (lastSummary != null) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Auto-Edit Applied",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Text(
                        text = lastSummary!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (canUndo) {
            OutlinedButton(
                enabled = !isAnalyzing,
                onClick = {
                    onUndo()
                    lastSummary = null
                },
                shape = CircleShape,
                modifier = Modifier.height(50.dp)
            ) {
                Icon(Icons.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Undo")
            }
        }
        Button(
            enabled = packReady && !isAnalyzing && !isInstallingPack,
            onClick = {
                isAnalyzing = true
                progress = 0.05f
                statusMessage = "Starting local analysis…"
                scope.launch {
                    val plan = AiDirectorEngine.autoEdit(
                        context = context,
                        project = project,
                        cutSilences = cutSilences,
                        splitOnBeats = splitOnBeats,
                        addTransitions = addTransitions,
                        addDynamicZoom = addDynamicZoom
                    ) { p, msg ->
                        progress = p
                        statusMessage = msg
                    }
                    isAnalyzing = false
                    lastSummary = plan.summary
                    onApplyAiEdit(plan.updatedProject, plan.summary)
                }
            },
            shape = CircleShape,
            modifier = Modifier
                .weight(1f)
                .height(50.dp)
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (isAnalyzing) "Editing…" else "Auto-Edit Video")
        }
    }
}

@Composable
private fun AiOptionRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
