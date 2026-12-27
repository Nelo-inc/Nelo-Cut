package com.nelocut.app.ui.components

import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nelocut.app.data.OnlineAssetManager
import com.nelocut.app.data.OnlineFontItem
import com.nelocut.app.data.OnlineMusicItem
import com.nelocut.app.data.OnlineStickerItem
import com.nelocut.app.model.AudioTrackItem
import com.nelocut.app.model.AudioTrackKind
import com.nelocut.app.model.OverlayItem
import com.nelocut.app.model.OverlayMediaType
import com.nelocut.app.model.StickerItem
import com.nelocut.app.model.StickerKind
import com.nelocut.app.model.VideoProject
import com.nelocut.app.model.formatDuration
import com.nelocut.app.model.formatPreciseTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun OfflineStatusBanner(isOnline: Boolean) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isOnline) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
        else MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (isOnline) Icons.Rounded.CloudDownload else Icons.Rounded.CloudOff,
                contentDescription = null,
                tint = if (isOnline) MaterialTheme.colorScheme.onSecondaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (isOnline) "Downloads are cached locally for offline editing."
                else "Offline mode — showing cached & local assets only.",
                style = MaterialTheme.typography.bodySmall,
                color = if (isOnline) MaterialTheme.colorScheme.onSecondaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ---- Overlay / Picture-in-Picture (PiP) Sheet ----

@Composable
fun OverlayPipSheetContent(
    project: VideoProject,
    onPickOverlayMedia: () -> Unit,
    onUpdateProject: ((VideoProject) -> VideoProject) -> Unit,
    onFeedback: (String) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var selectedOverlayId by remember(project.overlays.size) {
        mutableStateOf(project.overlays.lastOrNull()?.id)
    }
    val selected = project.overlays.firstOrNull { it.id == selectedOverlayId }
        ?: project.overlays.firstOrNull()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Layer images or videos over the main clip. Drag to move and pinch to zoom directly on the preview.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onPickOverlayMedia()
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Add Image or Video Overlay")
            }
        }

        if (project.overlays.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.PictureInPictureAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    )
                    Text(
                        "No overlays yet",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "Pick a photo, logo, or B-roll video to place on the Overlay / PiP track.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            // Overlay items selector list
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                project.overlays.forEach { ov ->
                    val isSel = ov.id == selected?.id
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSel) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .then(
                                if (isSel) Modifier.border(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary,
                                    RoundedCornerShape(16.dp)
                                ) else Modifier
                            )
                            .clickable { selectedOverlayId = ov.id }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (ov.type == OverlayMediaType.VIDEO) Icons.Rounded.Videocam
                                else Icons.Rounded.Image,
                                contentDescription = null,
                                tint = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ov.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${ov.type.label} · ${formatPreciseTime(ov.startMs)} – ${formatPreciseTime(ov.endMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    onUpdateProject { p -> p.copy(overlays = p.overlays.filterNot { it.id == ov.id }) }
                                    onFeedback("Overlay removed.")
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Delete overlay",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (selected != null) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Adjust \"${selected.title}\"",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Opacity", style = MaterialTheme.typography.labelMedium)
                            Text("${(selected.opacity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                        }
                        Slider(
                            value = selected.opacity,
                            onValueChange = { v ->
                                onUpdateProject { p ->
                                    p.copy(overlays = p.overlays.map { if (it.id == selected.id) it.copy(opacity = v) else it })
                                }
                            },
                            valueRange = 0.1f..1f
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Scale", style = MaterialTheme.typography.labelMedium)
                            Text("${String.format("%.2f", selected.scale)}×", style = MaterialTheme.typography.labelMedium)
                        }
                        Slider(
                            value = selected.scale,
                            onValueChange = { v ->
                                onUpdateProject { p ->
                                    p.copy(overlays = p.overlays.map { if (it.id == selected.id) it.copy(scale = v) else it })
                                }
                            },
                            valueRange = 0.2f..1.2f
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Corner Radius", style = MaterialTheme.typography.labelMedium)
                            Text("${selected.cornerRadiusDp.toInt()} dp", style = MaterialTheme.typography.labelMedium)
                        }
                        Slider(
                            value = selected.cornerRadiusDp,
                            onValueChange = { v ->
                                onUpdateProject { p ->
                                    p.copy(overlays = p.overlays.map { if (it.id == selected.id) it.copy(cornerRadiusDp = v) else it })
                                }
                            },
                            valueRange = 0f..40f
                        )
                    }
                }
            }
        }
    }
}

// ---- Online Fonts Section (inside Text Sheet) ----

@Composable
fun OnlineFontsSection(
    selectedFontName: String,
    onFontSelected: (fontName: String, fontPath: String) -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isOnline = remember { OnlineAssetManager.isNetworkAvailable(context) }
    val downloadingIds = remember { mutableStateMapOf<String, Boolean>() }
    val cachedPaths = remember {
        mutableStateMapOf<String, String>().apply {
            OnlineAssetManager.curatedFonts.forEach { font ->
                OnlineAssetManager.getCachedFontFile(context, font)?.absolutePath?.let {
                    put(font.id, it)
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OfflineStatusBanner(isOnline = isOnline)

        OnlineAssetManager.curatedFonts.forEach { font ->
            val cachedPath = cachedPaths[font.id]
            val isDownloading = downloadingIds[font.id] == true
            val isSelected = selectedFontName == font.name

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(enabled = !isDownloading) {
                        if (cachedPath != null) {
                            onFontSelected(font.name, cachedPath)
                            onFeedback("Applied font: ${font.name}")
                        } else if (isOnline) {
                            downloadingIds[font.id] = true
                            scope.launch {
                                val res = OnlineAssetManager.downloadFont(context, font)
                                downloadingIds[font.id] = false
                                res.onSuccess { file ->
                                    cachedPaths[font.id] = file.absolutePath
                                    onFontSelected(font.name, file.absolutePath)
                                    onFeedback("Downloaded & applied ${font.name}")
                                }.onFailure { err ->
                                    onFeedback("Could not download ${font.name}: ${err.localizedMessage ?: "offline"}")
                                }
                            }
                        } else {
                            onFeedback("Offline mode: connect to download ${font.name}.")
                        }
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.FontDownload,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = font.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${font.category} · ${if (cachedPath != null) "Cached offline" else "Google Fonts TTF"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    when {
                        isDownloading -> CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        isSelected -> Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        cachedPath != null -> Icon(Icons.Rounded.DownloadDone, contentDescription = "Cached", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                        else -> Icon(Icons.Rounded.CloudDownload, contentDescription = "Download", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

// ---- Online Royalty-Free Music Section (inside Audio Sheet) ----

@Composable
fun OnlineMusicSection(
    projectDurationMs: Long,
    onAddAudioTrack: (AudioTrackItem) -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isOnline = remember { OnlineAssetManager.isNetworkAvailable(context) }
    val downloadingIds = remember { mutableStateMapOf<String, Boolean>() }
    val cachedPaths = remember {
        mutableStateMapOf<String, String>().apply {
            OnlineAssetManager.curatedMusic.forEach { track ->
                OnlineAssetManager.getCachedMusicFile(context, track)?.absolutePath?.let {
                    put(track.id, it)
                }
            }
        }
    }

    var previewingId by remember { mutableStateOf<String?>(null) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    fun stopPreview() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        previewingId = null
    }

    DisposableEffect(Unit) {
        onDispose { stopPreview() }
    }

    fun togglePreview(track: OnlineMusicItem) {
        if (previewingId == track.id) {
            stopPreview()
            return
        }
        stopPreview()
        val source = cachedPaths[track.id] ?: if (isOnline) track.url else null
        if (source == null) {
            onFeedback("Offline: download this track first when online.")
            return
        }
        previewingId = track.id
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(source)
                setOnPreparedListener { it.start() }
                setOnCompletionListener { stopPreview() }
                setOnErrorListener { _, _, _ ->
                    stopPreview()
                    onFeedback("Could not preview ${track.title}.")
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        }.onFailure {
            stopPreview()
            onFeedback("Preview unavailable for ${track.title}.")
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OfflineStatusBanner(isOnline = isOnline)

        OnlineAssetManager.curatedMusic.forEach { track ->
            val cachedPath = cachedPaths[track.id]
            val isDownloading = downloadingIds[track.id] == true
            val isPreviewing = previewingId == track.id

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = { togglePreview(track) },
                        shape = CircleShape,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = if (isPreviewing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPreviewing) "Stop preview" else "Preview track",
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${track.genre} · ${formatDuration(track.durationSec * 1000L)} · ${if (cachedPath != null) "Cached" else "Royalty-free"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (isDownloading) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    } else {
                        FilledTonalButton(
                            onClick = {
                                if (cachedPath != null) {
                                    stopPreview()
                                    val audioItem = AudioTrackItem(
                                        kind = AudioTrackKind.MUSIC,
                                        title = track.title,
                                        uriString = cachedPath,
                                        startMs = 0L,
                                        endMs = projectDurationMs.coerceAtLeast(5000L),
                                        volume = 0.65f
                                    )
                                    onAddAudioTrack(audioItem)
                                    onFeedback("Added \"${track.title}\" to Audio track.")
                                } else if (isOnline) {
                                    downloadingIds[track.id] = true
                                    scope.launch {
                                        val res = OnlineAssetManager.downloadMusic(context, track)
                                        downloadingIds[track.id] = false
                                        res.onSuccess { file ->
                                            cachedPaths[track.id] = file.absolutePath
                                            stopPreview()
                                            val audioItem = AudioTrackItem(
                                                kind = AudioTrackKind.MUSIC,
                                                title = track.title,
                                                uriString = file.absolutePath,
                                                startMs = 0L,
                                                endMs = projectDurationMs.coerceAtLeast(5000L),
                                                volume = 0.65f
                                            )
                                            onAddAudioTrack(audioItem)
                                            onFeedback("Downloaded & added \"${track.title}\"!")
                                        }.onFailure { err ->
                                            onFeedback("Download failed: ${err.localizedMessage ?: "offline"}")
                                        }
                                    }
                                } else {
                                    onFeedback("Offline mode: connect to download music.")
                                }
                            },
                            shape = CircleShape
                        ) {
                            Icon(
                                imageVector = if (cachedPath != null) Icons.Rounded.MusicNote else Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (cachedPath != null) "Add" else "Get", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

// ---- Online Stickers Section (Twemoji PNG CDN + Local Cache + Search) ----

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnlineStickersSection(
    currentPositionMs: Long,
    projectDurationMs: Long,
    onAddSticker: (StickerItem) -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isOnline = remember { OnlineAssetManager.isNetworkAvailable(context) }
    var searchQuery by remember { mutableStateOf("") }
    val downloadingIds = remember { mutableStateMapOf<String, Boolean>() }
    val cachedPaths = remember {
        mutableStateMapOf<String, String>().apply {
            OnlineAssetManager.curatedStickers.forEach { st ->
                OnlineAssetManager.getCachedStickerFile(context, st)?.absolutePath?.let {
                    put(st.id, it)
                }
            }
        }
    }

    val filtered = remember(searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) OnlineAssetManager.curatedStickers
        else OnlineAssetManager.curatedStickers.filter {
            it.name.lowercase().contains(q) ||
                it.category.lowercase().contains(q) ||
                it.tags.lowercase().contains(q)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OfflineStatusBanner(isOnline = isOnline)

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search online stickers (fire, star, mic…)") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filtered.forEach { st ->
                val cachedPath = cachedPaths[st.id]
                val isDownloading = downloadingIds[st.id] == true
                var previewBmp by remember(cachedPath) { mutableStateOf<android.graphics.Bitmap?>(null) }

                LaunchedEffect(cachedPath) {
                    if (cachedPath != null) {
                        previewBmp = withContext(Dispatchers.IO) {
                            runCatching { BitmapFactory.decodeFile(cachedPath) }.getOrNull()
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .width(102.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = !isDownloading) {
                            if (cachedPath != null) {
                                onAddSticker(
                                    StickerItem(
                                        kind = StickerKind.IMAGE_LOGO,
                                        symbol = st.name,
                                        imageUri = cachedPath,
                                        startMs = currentPositionMs,
                                        endMs = (currentPositionMs + 5000L).coerceAtMost(projectDurationMs.coerceAtLeast(currentPositionMs + 1000L)),
                                        x = 0.5f,
                                        y = 0.45f,
                                        scale = 1.0f,
                                        opacity = 1.0f,
                                        isWatermark = false
                                    )
                                )
                                onFeedback("Added sticker: ${st.name}")
                            } else if (isOnline) {
                                downloadingIds[st.id] = true
                                scope.launch {
                                    val res = OnlineAssetManager.downloadSticker(context, st)
                                    downloadingIds[st.id] = false
                                    res.onSuccess { file ->
                                        cachedPaths[st.id] = file.absolutePath
                                        onAddSticker(
                                            StickerItem(
                                                kind = StickerKind.IMAGE_LOGO,
                                                symbol = st.name,
                                                imageUri = file.absolutePath,
                                                startMs = currentPositionMs,
                                                endMs = (currentPositionMs + 5000L).coerceAtMost(projectDurationMs.coerceAtLeast(currentPositionMs + 1000L)),
                                                x = 0.5f,
                                                y = 0.45f,
                                                scale = 1.0f,
                                                opacity = 1.0f,
                                                isWatermark = false
                                            )
                                        )
                                        onFeedback("Downloaded & added ${st.name}")
                                    }.onFailure { err ->
                                        onFeedback("Could not download ${st.name}: ${err.localizedMessage ?: "offline"}")
                                    }
                                }
                            } else {
                                onFeedback("Offline: connect to download ${st.name}.")
                            }
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                            when {
                                isDownloading -> CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                previewBmp != null -> Image(
                                    bitmap = previewBmp!!.asImageBitmap(),
                                    contentDescription = st.name,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(32.dp)
                                )
                                else -> Icon(
                                    Icons.Rounded.CloudDownload,
                                    contentDescription = "Download",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Text(
                            text = st.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
