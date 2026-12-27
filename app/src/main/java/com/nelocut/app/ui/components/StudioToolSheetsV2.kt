package com.nelocut.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NoiseAware
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nelocut.app.data.EffectsPipeline
import com.nelocut.app.model.AudioTrackKind
import com.nelocut.app.model.ClipAnimationPreset
import com.nelocut.app.model.ColorFilterPreset
import com.nelocut.app.model.EqPreset
import com.nelocut.app.model.ExportHistoryEntry
import com.nelocut.app.model.KeyframeInterpolation
import com.nelocut.app.model.KeyframeProperty
import com.nelocut.app.model.MaskShape
import com.nelocut.app.model.NoiseReductionPreset
import com.nelocut.app.model.ReframeRatio
import com.nelocut.app.model.SpeedRampPreset
import com.nelocut.app.model.StickerItem
import com.nelocut.app.model.StickerKind
import com.nelocut.app.model.SubtitleCue
import com.nelocut.app.model.TextOverlayItem
import com.nelocut.app.model.TextStyleType
import com.nelocut.app.model.TransitionType
import com.nelocut.app.model.VideoProject
import com.nelocut.app.model.VisualEffectType
import com.nelocut.app.model.formatDuration
import com.nelocut.app.model.formatFileSizeMb
import com.nelocut.app.model.formatPreciseTime
import java.util.UUID
import kotlin.math.roundToInt

// =====================================================================
// Shared Material You Helpers for v2.0 Sheets
// =====================================================================

@Composable
internal fun V2SheetHeader(icon: ImageVector, title: String, subtitle: String) {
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
            Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun V2LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(
                valueText,
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps
        )
    }
}

@Composable
internal fun V2InfoCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            content()
        }
    }
}

// =====================================================================
// 1. SPEED & SPEED RAMP
// =====================================================================

@Composable
fun SpeedRampContent(
    project: VideoProject,
    onUpdateProject: ((VideoProject) -> VideoProject) -> Unit,
    onConfirm: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val presets = listOf(0.25f, 0.5f, 1.0f, 1.5f, 2.0f, 3.0f, 4.0f)
    val clips = project.effectiveClips
    val activeIdx = clips.indexOfFirst { it.id == project.selectedClipId }.takeIf { it >= 0 } ?: 0
    val activeClip = clips.getOrNull(activeIdx)
    val currentSpeed = activeClip?.speed ?: project.playbackSpeed
    val currentRamp = activeClip?.speedRampPreset ?: project.speedRampPreset

    fun applySpeedToSelected(spd: Float) {
        val targetId = activeClip?.id
        onUpdateProject { p ->
            val baseClips = p.effectiveClips
            val updatedClips = baseClips.map { c ->
                if (c.id == targetId) c.copy(speed = spd) else c
            }
            p.copy(
                clips = updatedClips,
                selectedClipId = targetId,
                playbackSpeed = if (baseClips.size <= 1) spd else p.playbackSpeed
            )
        }
    }

    fun applyRampToSelected(ramp: SpeedRampPreset) {
        val targetId = activeClip?.id
        onUpdateProject { p ->
            val baseClips = p.effectiveClips
            val updatedClips = baseClips.map { c ->
                if (c.id == targetId) c.copy(speedRampPreset = ramp) else c
            }
            p.copy(
                clips = updatedClips,
                selectedClipId = targetId,
                speedRampPreset = if (baseClips.size <= 1) ramp else p.speedRampPreset
            )
        }
    }

    V2SheetHeader(
        icon = Icons.Rounded.Speed,
        title = "Segment Speed",
        subtitle = if (clips.size > 1) {
            "Segment ${activeIdx + 1} of ${clips.size} (${formatPreciseTime(activeClip?.startMs ?: 0L)}–${formatPreciseTime(activeClip?.endMs ?: 0L)}) · independent"
        } else {
            "0.25× – 4.0× · preserves natural voice pitch"
        }
    )

    if (clips.size > 1) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            clips.forEachIndexed { idx, clip ->
                FilterChip(
                    selected = idx == activeIdx,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onUpdateProject { it.copy(selectedClipId = clip.id) }
                    },
                    label = { Text("Clip ${idx + 1} (${String.format("%.2f×", clip.speed)})") },
                    shape = CircleShape
                )
            }
        }
    }

    Text("Speed presets", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        presets.forEach { spd ->
            val selected = kotlin.math.abs(currentSpeed - spd) < 0.03f
            FilterChip(
                selected = selected,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    applySpeedToSelected(spd)
                },
                label = { Text("${if (spd % 1f == 0f) spd.toInt() else spd}×") },
                shape = CircleShape
            )
        }
    }

    V2LabeledSlider(
        label = "Fine speed (this segment)",
        valueText = String.format("%.2f×", currentSpeed),
        value = currentSpeed,
        valueRange = 0.25f..4.0f,
        onValueChange = { spd -> applySpeedToSelected(spd) }
    )

    Text("Speed Ramp curve", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SpeedRampPreset.entries.forEach { ramp ->
            FilterChip(
                selected = currentRamp == ramp,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    applyRampToSelected(ramp)
                },
                label = { Text(ramp.label) },
                shape = CircleShape
            )
        }
    }

    V2InfoCard {
        Text(currentRamp.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            "Total project duration: ${formatPreciseTime(project.trimmedDurationMs)}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (clips.size > 1) {
            OutlinedButton(
                onClick = {
                    onUpdateProject { p ->
                        p.copy(
                            playbackSpeed = currentSpeed,
                            speedRampPreset = currentRamp,
                            clips = p.effectiveClips.map { it.copy(speed = currentSpeed, speedRampPreset = currentRamp) }
                        )
                    }
                },
                shape = CircleShape,
                modifier = Modifier.weight(1f).height(50.dp)
            ) {
                Text("Apply to All", maxLines = 1)
            }
        }
        Button(
            onClick = onConfirm,
            shape = CircleShape,
            modifier = Modifier.weight(1.2f).height(50.dp)
        ) {
            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Done")
        }
    }
}

// =====================================================================
// 2. TRANSFORM (Rotate, Flip, Aspect/Crop, Manual Pan & Zoom)
// =====================================================================

@Composable
fun TransformContent(
    project: VideoProject,
    onUpdateProject: ((VideoProject) -> VideoProject) -> Unit,
    onConfirm: () -> Unit
) {
    val haptics = LocalHapticFeedback.current

    V2SheetHeader(
        icon = Icons.Rounded.Transform,
        title = "Transform",
        subtitle = "Rotate, flip, aspect ratio & manual zoom"
    )

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        FilledTonalButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onUpdateProject { it.copy(rotationDeg = (it.rotationDeg + 90) % 360) }
            },
            shape = CircleShape,
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("${project.rotationDeg}°")
        }
        FilledTonalButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onUpdateProject { it.copy(flipHorizontal = !it.flipHorizontal) }
            },
            shape = CircleShape,
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (project.flipHorizontal) "Flip H ✓" else "Flip H")
        }
        FilledTonalButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onUpdateProject { it.copy(flipVertical = !it.flipVertical) }
            },
            shape = CircleShape,
            modifier = Modifier.weight(1f)
        ) {
            Text(if (project.flipVertical) "Flip V ✓" else "Flip V")
        }
    }

    Text("Aspect Ratio", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ReframeRatio.entries.forEach { ratio ->
            FilterChip(
                selected = project.reframeRatio == ratio,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onUpdateProject { it.copy(reframeRatio = ratio) }
                },
                label = { Text(ratio.label) },
                shape = CircleShape
            )
        }
    }

    V2LabeledSlider("Manual Zoom", String.format("%.2f×", project.cropZoom), project.cropZoom, 1f..3.0f) { z ->
        onUpdateProject { it.copy(cropZoom = z) }
    }
    V2LabeledSlider("Horizontal Pan", "${(project.cropPanX * 100).roundToInt()}%", project.cropPanX, -0.5f..0.5f) { x ->
        onUpdateProject { it.copy(cropPanX = x) }
    }
    V2LabeledSlider("Vertical Pan", "${(project.cropPanY * 100).roundToInt()}%", project.cropPanY, -0.5f..0.5f) { y ->
        onUpdateProject { it.copy(cropPanY = y) }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
            onClick = {
                onUpdateProject { it.copy(rotationDeg = 0, flipHorizontal = false, flipVertical = false, cropZoom = 1f, cropPanX = 0f, cropPanY = 0f) }
            },
            shape = CircleShape,
            modifier = Modifier.weight(1f)
        ) {
            Text("Reset")
        }
        Button(onClick = onConfirm, shape = CircleShape, modifier = Modifier.weight(1.4f)) {
            Text("Apply")
        }
    }
}

// =====================================================================
// 3. FREEZE FRAME
// =====================================================================

@Composable
fun FreezeFrameContent(
    currentPositionMs: Long,
    onInsertFreeze: (Long) -> Unit
) {
    var durSec by remember { mutableFloatStateOf(2.0f) }
    val haptics = LocalHapticFeedback.current

    V2SheetHeader(
        icon = Icons.Rounded.AcUnit,
        title = "Freeze Frame",
        subtitle = "Freeze frame at ${formatPreciseTime(currentPositionMs)}"
    )

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(1f, 2f, 3f, 5f).forEach { s ->
            FilterChip(
                selected = kotlin.math.abs(durSec - s) < 0.1f,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    durSec = s
                },
                label = { Text("${s.toInt()}s") },
                shape = CircleShape
            )
        }
    }

    V2LabeledSlider("Freeze duration", String.format("%.1fs", durSec), durSec, 1f..5f) { durSec = it }

    Button(
        onClick = { onInsertFreeze((durSec * 1000f).toLong()) },
        shape = CircleShape,
        modifier = Modifier.fillMaxWidth().height(50.dp)
    ) {
        Icon(Icons.Rounded.AcUnit, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Insert Freeze Frame")
    }
}

// =====================================================================
// 4. KEYFRAMES & ANIMATIONS
// =====================================================================

@Composable
fun KeyframesContent(
    project: VideoProject,
    currentPositionMs: Long,
    onAddKeyframe: (KeyframeProperty, Float, KeyframeInterpolation) -> Unit,
    onRemoveKeyframe: (String) -> Unit,
    onUpdateProject: ((VideoProject) -> VideoProject) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var selectedProp by remember { mutableStateOf(KeyframeProperty.SCALE) }
    var selectedInterp by remember { mutableStateOf(KeyframeInterpolation.SMOOTH) }
    var kfValue by remember(selectedProp) { mutableFloatStateOf(selectedProp.default) }
    val activeClip = project.effectiveClips.firstOrNull { it.id == project.selectedClipId } ?: project.effectiveClips.firstOrNull()

    V2SheetHeader(
        icon = Icons.Rounded.Diamond,
        title = "Keyframes & Animations",
        subtitle = "La playhead: ${formatPreciseTime(currentPositionMs)}"
    )

    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        KeyframeProperty.entries.forEach { prop ->
            FilterChip(
                selected = selectedProp == prop,
                onClick = { selectedProp = prop },
                label = { Text(prop.label) },
                shape = CircleShape
            )
        }
    }

    V2LabeledSlider(
        label = selectedProp.label,
        valueText = String.format("%.2f%s", kfValue, selectedProp.unit),
        value = kfValue,
        valueRange = selectedProp.min..selectedProp.max,
        onValueChange = { kfValue = it }
    )

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        KeyframeInterpolation.entries.forEach { interp ->
            FilterChip(
                selected = selectedInterp == interp,
                onClick = { selectedInterp = interp },
                label = { Text(interp.label) },
                shape = CircleShape
            )
        }
    }

    Button(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onAddKeyframe(selectedProp, kfValue, selectedInterp)
        },
        shape = CircleShape,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Add keyframe here")
    }

    Text("Quick clip animations", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ClipAnimationPreset.entries.forEach { anim ->
            FilterChip(
                selected = activeClip?.animation == anim,
                onClick = {
                    val targetId = activeClip?.id
                    onUpdateProject { p ->
                        p.copy(clips = p.effectiveClips.map { if (it.id == targetId) it.copy(animation = anim) else it })
                    }
                },
                label = { Text(anim.label) },
                shape = CircleShape
            )
        }
    }

    val kfs = activeClip?.keyframes ?: emptyList()
    if (kfs.isNotEmpty()) {
        V2InfoCard {
            Text("Keyframes pe clip (${kfs.size})", style = MaterialTheme.typography.labelLarge)
            kfs.take(8).forEach { kf ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${formatPreciseTime(kf.timeMs)} · ${kf.property.label}: ${String.format("%.2f", kf.value)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    IconButton(onClick = { onRemoveKeyframe(kf.id) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

// =====================================================================
// 5. TRANSITIONS
// =====================================================================

@Composable
fun TransitionsContent(
    project: VideoProject,
    onUpdateProject: ((VideoProject) -> VideoProject) -> Unit,
    onPreviewCut: (Long) -> Unit = {},
    onConfirm: () -> Unit
) {
    val clips = project.effectiveClips
    val activeIdx = clips.indexOfFirst { it.id == project.selectedClipId }.takeIf { it >= 0 } ?: 0
    val activeClip = clips.getOrNull(activeIdx)
    val currentType = activeClip?.transitionAfter ?: TransitionType.CUT
    val currentDurSec = (activeClip?.transitionDurationMs ?: 400L) / 1000f
    val featuredTransitions = listOf(
        TransitionType.CUT,
        TransitionType.CROSSFADE,
        TransitionType.SLIDE_LEFT,
        TransitionType.ZOOM_IN,
        TransitionType.WHIP,
        TransitionType.FLASH,
        TransitionType.DIP_COLOR,
        TransitionType.WIPE
    )

    V2SheetHeader(
        icon = Icons.Rounded.SwapHoriz,
        title = "Clip Transitions",
        subtitle = if (clips.size > 1) {
            "Cut after Clip ${activeIdx + 1} (${formatPreciseTime(activeClip?.endMs ?: 0L)}) · ${clips.size} segments"
        } else {
            "Use Split to divide the video into 2+ segments first"
        }
    )

    if (clips.size > 1) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (idx in 0 until clips.lastIndex) {
                val c = clips[idx]
                FilterChip(
                    selected = idx == activeIdx,
                    onClick = { onUpdateProject { it.copy(selectedClipId = c.id) } },
                    label = { Text("Cut ${idx + 1}→${idx + 2} (${c.transitionAfter.label})") },
                    shape = CircleShape
                )
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        featuredTransitions.forEach { t ->
            FilterChip(
                selected = currentType == t,
                onClick = {
                    val targetId = activeClip?.id
                    onUpdateProject { p ->
                        p.copy(clips = p.effectiveClips.map { if (it.id == targetId) it.copy(transitionAfter = t) else it })
                    }
                },
                label = { Text(t.label) },
                shape = CircleShape
            )
        }
    }

    V2LabeledSlider("Transition duration", String.format("%.1fs", currentDurSec), currentDurSec, 0.2f..1.5f) { sec ->
        val targetId = activeClip?.id
        onUpdateProject { p ->
            p.copy(clips = p.effectiveClips.map { if (it.id == targetId) it.copy(transitionDurationMs = (sec * 1000f).toLong()) else it })
        }
    }

    if (clips.size > 1 && activeClip != null) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    val seekTarget = (activeClip.endMs - 650L).coerceAtLeast(0L)
                    onPreviewCut(seekTarget)
                },
                shape = CircleShape,
                modifier = Modifier.weight(1f)
            ) {
                Text("Preview Cut", maxLines = 1)
            }
            FilledTonalButton(
                onClick = {
                    val durMs = (currentDurSec * 1000f).toLong()
                    onUpdateProject { p ->
                        p.copy(clips = p.effectiveClips.mapIndexed { idx, c ->
                            if (idx < p.effectiveClips.lastIndex) c.copy(transitionAfter = currentType, transitionDurationMs = durMs) else c
                        })
                    }
                },
                shape = CircleShape,
                modifier = Modifier.weight(1f)
            ) {
                Text("Apply All Cuts", maxLines = 1)
            }
        }
    }

    Button(onClick = onConfirm, shape = CircleShape, modifier = Modifier.fillMaxWidth().height(50.dp)) {
        Text("Save transition")
    }
}

// =====================================================================
// 6. TEXT OVERLAYS
// =====================================================================

@Composable
fun TextOverlayContent(
    project: VideoProject,
    currentPositionMs: Long,
    onUpdateProject: ((VideoProject) -> VideoProject) -> Unit,
    onActionFeedback: (String) -> Unit = {}
) {
    var activeTab by remember { mutableStateOf(0) } // 0 = Editor, 1 = Online Fonts
    var draftText by remember { mutableStateOf("") }
    var style by remember { mutableStateOf(TextStyleType.TONAL_PILL) }
    var font by remember { mutableStateOf("Sans") }
    var customFontPath by remember { mutableStateOf<String?>(null) }
    var anim by remember { mutableStateOf(ClipAnimationPreset.FADE) }
    var scale by remember { mutableFloatStateOf(1.0f) }

    V2SheetHeader(
        icon = Icons.Rounded.TextFields,
        title = "Text & Labels",
        subtitle = "Drag text directly over the video preview"
    )

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = activeTab == 0,
            onClick = { activeTab = 0 },
            label = { Text("Text Editor") },
            shape = CircleShape
        )
        FilterChip(
            selected = activeTab == 1,
            onClick = { activeTab = 1 },
            label = { Text("Online Fonts") },
            shape = CircleShape
        )
    }

    if (activeTab == 1) {
        OnlineFontsSection(
            selectedFontName = font,
            onFontSelected = { fontName, fontPath ->
                font = fontName
                customFontPath = fontPath
                activeTab = 0
            },
            onFeedback = onActionFeedback
        )
    } else {
        OutlinedTextField(
            value = draftText,
            onValueChange = { draftText = it },
            label = { Text("Enter text…") },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextStyleType.entries.forEach { st ->
                FilterChip(selected = style == st, onClick = { style = st }, label = { Text(st.label) }, shape = CircleShape)
            }
        }

        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Sans", "Serif", "Mono").forEach { fn ->
                FilterChip(
                    selected = font == fn && customFontPath == null,
                    onClick = { font = fn; customFontPath = null },
                    label = { Text(fn) },
                    shape = CircleShape
                )
            }
            if (customFontPath != null) {
                FilterChip(
                    selected = true,
                    onClick = { activeTab = 1 },
                    label = { Text(font) },
                    shape = CircleShape
                )
            }
        }

        V2LabeledSlider("Size", "${(scale * 100).roundToInt()}%", scale, 0.6f..2.0f) { scale = it }

        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ClipAnimationPreset.entries.forEach { a ->
                FilterChip(selected = anim == a, onClick = { anim = a }, label = { Text(a.label) }, shape = CircleShape)
            }
        }

        Button(
            onClick = {
                if (draftText.isNotBlank()) {
                    val endMs = (currentPositionMs + 4000L).coerceAtMost(project.durationMs.coerceAtLeast(currentPositionMs + 1000L))
                    val item = TextOverlayItem(
                        text = draftText.trim(),
                        startMs = currentPositionMs,
                        endMs = endMs,
                        style = style,
                        fontFamily = font,
                        fontPath = customFontPath,
                        scale = scale,
                        animation = anim
                    )
                    onUpdateProject { it.copy(textOverlays = it.textOverlays + item) }
                    draftText = ""
                }
            },
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add at ${formatPreciseTime(currentPositionMs)}")
        }

        if (project.textOverlays.isNotEmpty()) {
            V2InfoCard {
                Text("Text layers (${project.textOverlays.size})", style = MaterialTheme.typography.labelLarge)
                project.textOverlays.forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.text, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${formatPreciseTime(item.startMs)} – ${formatPreciseTime(item.endMs)} · ${item.fontFamily}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = {
                            onUpdateProject { p -> p.copy(textOverlays = p.textOverlays.filterNot { it.id == item.id }) }
                        }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete")
                        }
                    }
                }
            }
        }
    }
}

// =====================================================================
// 7. SUBTITLES (.SRT / .VTT offline import/export + quick editor)
// =====================================================================

@Composable
fun SubtitlesContent(
    project: VideoProject,
    currentPositionMs: Long,
    onImportSrt: () -> Unit,
    onExportSrt: () -> Unit,
    onExportVtt: () -> Unit,
    onUpdateProject: ((VideoProject) -> VideoProject) -> Unit
) {
    var cueText by remember { mutableStateOf("") }

    V2SheetHeader(
        icon = Icons.Rounded.ClosedCaption,
        title = "Subtitles (.SRT / .VTT)",
        subtitle = "Import/export .srt & .vtt, fast line editor"
    )

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilledTonalButton(onClick = onImportSrt, shape = CircleShape, modifier = Modifier.weight(1f)) {
            Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Import")
        }
        OutlinedButton(onClick = onExportSrt, shape = CircleShape, modifier = Modifier.weight(1f), enabled = project.subtitles.isNotEmpty()) {
            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(".SRT")
        }
        OutlinedButton(onClick = onExportVtt, shape = CircleShape, modifier = Modifier.weight(1f), enabled = project.subtitles.isNotEmpty()) {
            Text(".VTT")
        }
    }

    OutlinedTextField(
        value = cueText,
        onValueChange = { cueText = it },
        label = { Text("Add cue at ${formatPreciseTime(currentPositionMs)}") },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    )

    Button(
        onClick = {
            if (cueText.isNotBlank()) {
                val cue = SubtitleCue(
                    startMs = currentPositionMs,
                    endMs = (currentPositionMs + 2500L).coerceAtMost(project.durationMs.coerceAtLeast(currentPositionMs + 500L)),
                    text = cueText.trim()
                )
                onUpdateProject { p -> p.copy(subtitles = (p.subtitles + cue).sortedBy { it.startMs }) }
                cueText = ""
            }
        },
        shape = CircleShape,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Add subtitle")
    }

    V2InfoCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Text(
                "Offline auto-transcription ready when a local Whisper/Vosk model is added.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (project.subtitles.isNotEmpty()) {
        V2InfoCard {
            Text("Lines (${project.subtitles.size})", style = MaterialTheme.typography.labelLarge)
            project.subtitles.take(12).forEach { cue ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${formatPreciseTime(cue.startMs)} → ${formatPreciseTime(cue.endMs)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(cue.text, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                    }
                    IconButton(onClick = { onUpdateProject { p -> p.copy(subtitles = p.subtitles.filterNot { it.id == cue.id }) } }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

// =====================================================================
// 8. STICKERS & WATERMARK / LOGO
// =====================================================================

@Composable
fun StickersWatermarkContent(
    project: VideoProject,
    currentPositionMs: Long,
    onPickLogoImage: () -> Unit,
    onUpdateProject: ((VideoProject) -> VideoProject) -> Unit,
    onActionFeedback: (String) -> Unit = {}
) {
    var activeTab by remember { mutableStateOf(0) } // 0 = Trending & Memes, 1 = GIPHY & GIFs, 2 = Custom Image
    val quickBadges = listOf("✨", "🔥", "🎬", "❤️", "😂", "⭐", "🚀", "👀", "⚡", "🎯", "NEW", "LIVE", "HD")
    var opacity by remember { mutableFloatStateOf(0.95f) }

    V2SheetHeader(
        icon = Icons.Rounded.EmojiEmotions,
        title = "Stickers & GIFs",
        subtitle = "Trending memes, arrows, GIPHY GIFs & custom PNG/WEBP"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = activeTab == 0,
            onClick = { activeTab = 0 },
            label = { Text("Trending & Memes") },
            shape = CircleShape
        )
        FilterChip(
            selected = activeTab == 1,
            onClick = { activeTab = 1 },
            label = { Text("GIPHY & GIFs") },
            shape = CircleShape
        )
        FilterChip(
            selected = activeTab == 2,
            onClick = { activeTab = 2 },
            label = { Text("Custom Image") },
            shape = CircleShape
        )
    }

    when (activeTab) {
        0 -> {
            OnlineStickersSection(
                currentPositionMs = currentPositionMs,
                projectDurationMs = project.durationMs,
                onAddSticker = { st -> onUpdateProject { it.copy(stickers = it.stickers + st) } },
                onFeedback = onActionFeedback
            )
        }
        1 -> {
            GiphyStickersSection(
                currentPositionMs = currentPositionMs,
                projectDurationMs = project.durationMs,
                onAddSticker = { st -> onUpdateProject { it.copy(stickers = it.stickers + st) } },
                onFeedback = onActionFeedback
            )
        }
        else -> {
            V2InfoCard {
                Text(
                    text = "Custom Image Sticker",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Import any transparent PNG or WEBP from your gallery to use as a draggable sticker or watermark logo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                FilledTonalButton(
                    onClick = onPickLogoImage,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Import PNG / WEBP from Gallery")
                }
            }
            V2LabeledSlider("Default opacity", "${(opacity * 100).roundToInt()}%", opacity, 0.2f..1.0f) { opacity = it }
        }
    }

    if (project.stickers.isNotEmpty()) {
        V2InfoCard {
            Text("Active (${project.stickers.size})", style = MaterialTheme.typography.labelLarge)
            project.stickers.forEach { st ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (st.isWatermark) "Watermark logo" else "${st.symbol} · ${formatPreciseTime(st.startMs)}–${formatPreciseTime(st.endMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onUpdateProject { p -> p.copy(stickers = p.stickers.filterNot { it.id == st.id }) } }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

// =====================================================================
// 9. AUDIO MIX
// =====================================================================

@Composable
fun AudioMixContent(
    project: VideoProject,
    onPickBackgroundMusic: () -> Unit,
    onPickSfx: () -> Unit,
    onUpdateProject: ((VideoProject) -> VideoProject) -> Unit,
    onActionFeedback: (String) -> Unit = {}
) {
    var activeTab by remember { mutableStateOf(0) } // 0 = Mixer, 1 = Online Music
    val m = project.audioMastering

    V2SheetHeader(
        icon = Icons.Rounded.MusicNote,
        title = "Audio & Music",
        subtitle = "Separate volume, royalty-free online music, SFX & fades"
    )

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = activeTab == 0,
            onClick = { activeTab = 0 },
            label = { Text("Mixer") },
            shape = CircleShape
        )
        FilterChip(
            selected = activeTab == 1,
            onClick = { activeTab = 1 },
            label = { Text("Trending Music") },
            shape = CircleShape
        )
    }

    if (activeTab == 1) {
        OnlineMusicSection(
            projectDurationMs = project.durationMs,
            onAddAudioTrack = { track -> onUpdateProject { it.copy(audioTracks = it.audioTracks + track) } },
            onFeedback = onActionFeedback
        )
    } else {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Mute original clip audio", style = MaterialTheme.typography.bodyMedium)
            Switch(
                checked = m.originalMuted,
                onCheckedChange = { muted ->
                    onUpdateProject { it.copy(audioMastering = it.audioMastering.copy(originalMuted = muted)) }
                }
            )
        }

        V2LabeledSlider(
            "Original clip volume",
            if (m.originalMuted) "Muted" else "${(m.originalVolume * 100).roundToInt()}%",
            m.originalVolume,
            0f..2f
        ) { v -> onUpdateProject { it.copy(audioMastering = it.audioMastering.copy(originalVolume = v, originalMuted = v <= 0.01f)) } }

        V2LabeledSlider("Fade-In", String.format("%.1fs", m.originalFadeInSec), m.originalFadeInSec, 0f..3f) { v ->
            onUpdateProject { it.copy(audioMastering = it.audioMastering.copy(originalFadeInSec = v)) }
        }
        V2LabeledSlider("Fade-Out", String.format("%.1fs", m.originalFadeOutSec), m.originalFadeOutSec, 0f..3f) { v ->
            onUpdateProject { it.copy(audioMastering = it.audioMastering.copy(originalFadeOutSec = v)) }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = onPickBackgroundMusic, shape = CircleShape, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Local Music")
            }
            OutlinedButton(onClick = onPickSfx, shape = CircleShape, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("SFX")
            }
        }
    }

    if (project.audioTracks.isNotEmpty()) {
        V2InfoCard {
            Text("Audio tracks (${project.audioTracks.size})", style = MaterialTheme.typography.labelLarge)
            project.audioTracks.forEach { tr ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("${tr.kind.label}: ${tr.title}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        IconButton(onClick = {
                            onUpdateProject { p ->
                                p.copy(audioTracks = p.audioTracks.map { if (it.id == tr.id) it.copy(isMuted = !it.isMuted) else it })
                            }
                        }) {
                            Icon(if (tr.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onUpdateProject { p -> p.copy(audioTracks = p.audioTracks.filterNot { it.id == tr.id }) } }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", modifier = Modifier.size(18.dp))
                        }
                    }
                    Slider(
                        value = tr.volume,
                        onValueChange = { v ->
                            onUpdateProject { p ->
                                p.copy(audioTracks = p.audioTracks.map { if (it.id == tr.id) it.copy(volume = v) else it })
                            }
                        },
                        valueRange = 0f..2f
                    )
                }
            }
        }
    }
}

// =====================================================================
// 10. VOICEOVER
// =====================================================================

@Composable
fun VoiceoverContent(
    isRecording: Boolean,
    micLevel: Float,
    recordedDurationMs: Long,
    currentPositionMs: Long,
    onStartRecord: () -> Unit,
    onStopRecord: () -> Unit,
    onCancelRecord: () -> Unit
) {
    V2SheetHeader(
        icon = Icons.Rounded.Mic,
        title = "Voiceover",
        subtitle = "Mic recording synced at ${formatPreciseTime(currentPositionMs)}"
    )

    V2InfoCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(if (isRecording) "Recording…" else "Ready to record", style = MaterialTheme.typography.titleSmall)
            Text(formatPreciseTime(recordedDurationMs), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        LinearProgressIndicator(
            progress = { micLevel.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
            strokeCap = StrokeCap.Round
        )
    }

    if (isRecording) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onCancelRecord, shape = CircleShape, modifier = Modifier.weight(1f)) {
                Text("Cancel")
            }
            Button(onClick = onStopRecord, shape = CircleShape, modifier = Modifier.weight(1.4f)) {
                Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Stop & save")
            }
        }
    } else {
        Button(onClick = onStartRecord, shape = CircleShape, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Start recording")
        }
    }
}

// =====================================================================
// 11. AUDIO CLEAN (Noise Reduction, Voice Boost, LUFS, 3-band EQ)
// =====================================================================

@Composable
fun AudioCleanContent(
    project: VideoProject,
    onUpdateProject: ((VideoProject) -> VideoProject) -> Unit
) {
    val m = project.audioMastering

    V2SheetHeader(
        icon = Icons.Rounded.NoiseAware,
        title = "Audio Clean & EQ",
        subtitle = "Noise reduction, voice boost, LUFS normalization & EQ"
    )

    Text("Noise Reduction (Noise Gate)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NoiseReductionPreset.entries.forEach { nr ->
            FilterChip(
                selected = m.noiseReduction == nr,
                onClick = { onUpdateProject { it.copy(audioMastering = it.audioMastering.copy(noiseReduction = nr)) } },
                label = { Text(nr.label) },
                shape = CircleShape
            )
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column {
            Text("Voice Boost / Normalizare", style = MaterialTheme.typography.bodyMedium)
            Text("Target: ${m.targetLufs.roundToInt()} LUFS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = m.voiceBoost,
            onCheckedChange = { onUpdateProject { p -> p.copy(audioMastering = p.audioMastering.copy(voiceBoost = it)) } }
        )
    }

    Text("Preset EQ", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        EqPreset.entries.forEach { eq ->
            FilterChip(
                selected = m.eqPreset == eq,
                onClick = {
                    onUpdateProject {
                        it.copy(
                            audioMastering = it.audioMastering.copy(
                                eqPreset = eq,
                                eqBassDb = eq.bass,
                                eqVocalDb = eq.vocal,
                                eqTrebleDb = eq.treble
                            )
                        )
                    }
                },
                label = { Text(eq.label) },
                shape = CircleShape
            )
        }
    }

    V2LabeledSlider("Bass", "${m.eqBassDb.roundToInt()} dB", m.eqBassDb, -6f..6f) { v ->
        onUpdateProject { it.copy(audioMastering = it.audioMastering.copy(eqBassDb = v)) }
    }
    V2LabeledSlider("Vocal", "${m.eqVocalDb.roundToInt()} dB", m.eqVocalDb, -6f..6f) { v ->
        onUpdateProject { it.copy(audioMastering = it.audioMastering.copy(eqVocalDb = v)) }
    }
    V2LabeledSlider("Treble", "${m.eqTrebleDb.roundToInt()} dB", m.eqTrebleDb, -6f..6f) { v ->
        onUpdateProject { it.copy(audioMastering = it.audioMastering.copy(eqTrebleDb = v)) }
    }
}

// =====================================================================
// 12. COLOR ADJUSTMENTS
// =====================================================================

@Composable
fun ColorAdjustContent(
    project: VideoProject,
    onUpdateProject: ((VideoProject) -> VideoProject) -> Unit
) {
    val c = project.colorAdjustments

    V2SheetHeader(
        icon = Icons.Rounded.Palette,
        title = "Color Adjustments",
        subtitle = "Presets and fine controls via Media3 RGB Matrix"
    )

    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ColorFilterPreset.entries.forEach { preset ->
            FilterChip(
                selected = c.preset == preset,
                onClick = {
                    onUpdateProject {
                        it.copy(
                            colorAdjustments = it.colorAdjustments.copy(
                                preset = preset,
                                brightness = preset.brightness,
                                contrast = preset.contrast,
                                saturation = preset.saturation,
                                temperature = preset.temperature,
                                tint = preset.tint,
                                vignette = preset.vignette,
                                fade = preset.fade
                            )
                        )
                    }
                },
                label = { Text(preset.label) },
                shape = CircleShape
            )
        }
    }

    V2LabeledSlider("Brightness", "${(c.brightness * 100).roundToInt()}", c.brightness, -0.5f..0.5f) { v ->
        onUpdateProject { it.copy(colorAdjustments = it.colorAdjustments.copy(brightness = v)) }
    }
    V2LabeledSlider("Contrast", "${(c.contrast * 100).roundToInt()}", c.contrast, -0.5f..0.8f) { v ->
        onUpdateProject { it.copy(colorAdjustments = it.colorAdjustments.copy(contrast = v)) }
    }
    V2LabeledSlider("Saturation", "${(c.saturation * 100).roundToInt()}", c.saturation, -1f..1f) { v ->
        onUpdateProject { it.copy(colorAdjustments = it.colorAdjustments.copy(saturation = v)) }
    }
    V2LabeledSlider("Temperature", "${(c.temperature * 100).roundToInt()}", c.temperature, -1f..1f) { v ->
        onUpdateProject { it.copy(colorAdjustments = it.colorAdjustments.copy(temperature = v)) }
    }
    V2LabeledSlider("Tint", "${(c.tint * 100).roundToInt()}", c.tint, -1f..1f) { v ->
        onUpdateProject { it.copy(colorAdjustments = it.colorAdjustments.copy(tint = v)) }
    }
    V2LabeledSlider("Vignette", "${(c.vignette * 100).roundToInt()}%", c.vignette, 0f..1f) { v ->
        onUpdateProject { it.copy(colorAdjustments = it.colorAdjustments.copy(vignette = v)) }
    }
    V2LabeledSlider("Sharpness", "${(c.sharpness * 100).roundToInt()}%", c.sharpness, 0f..1f) { v ->
        onUpdateProject { it.copy(colorAdjustments = it.colorAdjustments.copy(sharpness = v)) }
    }
    V2LabeledSlider("Fade", "${(c.fade * 100).roundToInt()}%", c.fade, 0f..1f) { v ->
        onUpdateProject { it.copy(colorAdjustments = it.colorAdjustments.copy(fade = v)) }
    }

    OutlinedButton(
        onClick = { onUpdateProject { it.copy(colorAdjustments = it.colorAdjustments.copy(preset = ColorFilterPreset.NATURAL, brightness = 0f, contrast = 0f, saturation = 0f, temperature = 0f, tint = 0f, vignette = 0f, sharpness = 0f, fade = 0f)) } },
        shape = CircleShape,
        modifier = Modifier.fillMaxWidth()
    ) { Text("Reset color") }
}

// =====================================================================
// 13. LUT & VISUAL EFFECTS
// =====================================================================

@Composable
fun LutEffectsContent(
    project: VideoProject,
    onPickCubeLut: () -> Unit,
    onUpdateProject: ((VideoProject) -> VideoProject) -> Unit
) {
    val c = project.colorAdjustments

    V2SheetHeader(
        icon = Icons.Rounded.FilterVintage,
        title = "LUT & Visual Effects",
        subtitle = "Local .cube LUTs, visual effects & Split Before/After"
    )

    FilledTonalButton(onClick = onPickCubeLut, shape = CircleShape, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(if (c.lutName != null) "LUT: ${c.lutName}" else "Import .cube LUT file")
    }

    if (c.lutPath != null) {
        V2LabeledSlider("LUT Intensity", "${(c.lutIntensity * 100).roundToInt()}%", c.lutIntensity, 0f..1f) { v ->
            onUpdateProject { it.copy(colorAdjustments = it.colorAdjustments.copy(lutIntensity = v)) }
        }
    }

    Text("Visual effects", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        VisualEffectType.entries.forEach { fx ->
            FilterChip(
                selected = c.visualEffect == fx,
                onClick = { onUpdateProject { it.copy(colorAdjustments = it.colorAdjustments.copy(visualEffect = fx)) } },
                label = { Text(fx.label) },
                shape = CircleShape
            )
        }
    }

    if (c.visualEffect != VisualEffectType.NONE) {
        V2LabeledSlider("Effect intensity", "${(c.effectIntensity * 100).roundToInt()}%", c.effectIntensity, 0f..1f) { v ->
            onUpdateProject { it.copy(colorAdjustments = it.colorAdjustments.copy(effectIntensity = v)) }
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Compare, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("Split Before / After", style = MaterialTheme.typography.bodyMedium)
        }
        Switch(
            checked = c.splitBeforeAfter,
            onCheckedChange = { onUpdateProject { p -> p.copy(colorAdjustments = p.colorAdjustments.copy(splitBeforeAfter = it)) } }
        )
    }
}

// =====================================================================
// 14. MASK / DECUPAJ
// =====================================================================

@Composable
fun MaskContent(
    project: VideoProject,
    onUpdateProject: ((VideoProject) -> VideoProject) -> Unit
) {
    val mask = project.maskSettings

    V2SheetHeader(
        icon = Icons.Rounded.Layers,
        title = "Decupaj / Mask",
        subtitle = "Rectangle, circle, or feather oval mask with invert"
    )

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Enable mask", style = MaterialTheme.typography.bodyMedium)
        Switch(
            checked = mask.enabled,
            onCheckedChange = { onUpdateProject { p -> p.copy(maskSettings = p.maskSettings.copy(enabled = it)) } }
        )
    }

    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MaskShape.entries.forEach { shape ->
            FilterChip(
                selected = mask.shape == shape,
                onClick = { onUpdateProject { it.copy(maskSettings = it.maskSettings.copy(shape = shape, enabled = shape != MaskShape.NONE)) } },
                label = { Text(shape.label) },
                shape = CircleShape
            )
        }
    }

    V2LabeledSlider("Width", "${(mask.width * 100).roundToInt()}%", mask.width, 0.2f..1.0f) { v ->
        onUpdateProject { it.copy(maskSettings = it.maskSettings.copy(width = v)) }
    }
    V2LabeledSlider("Height", "${(mask.height * 100).roundToInt()}%", mask.height, 0.2f..1.0f) { v ->
        onUpdateProject { it.copy(maskSettings = it.maskSettings.copy(height = v)) }
    }
    V2LabeledSlider("Feather (margini)", "${(mask.feather * 100).roundToInt()}%", mask.feather, 0f..0.6f) { v ->
        onUpdateProject { it.copy(maskSettings = it.maskSettings.copy(feather = v)) }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Invert mask", style = MaterialTheme.typography.bodyMedium)
        Switch(
            checked = mask.invert,
            onCheckedChange = { onUpdateProject { p -> p.copy(maskSettings = p.maskSettings.copy(invert = it)) } }
        )
    }
}

// =====================================================================
// 15. MEDIA INFO / DEBUG DIAGNOSTICS
// =====================================================================

@Composable
fun MediaInfoContent(
    project: VideoProject,
    exportHistory: List<ExportHistoryEntry>,
    onClearHistory: () -> Unit
) {
    val context = LocalContext.current
    val caps = remember { EffectsPipeline.checkCapabilities(context) }

    V2SheetHeader(
        icon = Icons.Rounded.Info,
        title = "Info / Debug Media",
        subtitle = "Source diagnostics, encoder support & storage space"
    )

    V2InfoCard {
        InfoRow("Source resolution", "${project.width} × ${project.height} (${project.resolutionLabel})")
        InfoRow("Source FPS", String.format("%.1f fps", project.sourceFps))
        InfoRow("Source codec", project.sourceCodec)
        InfoRow("Total duration", formatDuration(project.durationMs))
        InfoRow("File size", formatFileSizeMb(project.sizeBytes))
        InfoRow("Free storage", "${caps.freeStorageMb} MB")
        InfoRow("Encodere hardware", buildString {
            if (caps.supportsH264) append("H.264 ")
            if (caps.supportsHevc) append("HEVC ")
            if (caps.supports4kEncode) append("4K")
        }.ifBlank { "Fallback software" })
    }

    if (caps.freeStorageMb in 1..500) {
        V2InfoCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Text("Low free storage (< 500 MB). Free up space before 4K export.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (exportHistory.isNotEmpty()) {
        V2InfoCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Export history (${exportHistory.size})", style = MaterialTheme.typography.labelLarge)
                }
                TextButton(onClick = onClearHistory) { Text("Clear") }
            }
            exportHistory.take(5).forEach { entry ->
                val actualMb = entry.finalSizeBytes / (1024.0 * 1024.0)
                Text(
                    "${entry.projectTitle} · ${entry.resolutionLabel} ${entry.fps}fps ${entry.codec} · Estim: ${String.format("%.1f", entry.estimatedMb)} MB vs Final: ${String.format("%.1f", actualMb)} MB",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}
