@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package com.praropp.moviesphere.presentation.player.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.Tracks
import com.praropp.moviesphere.presentation.player.ActiveSheet
import com.praropp.moviesphere.presentation.player.PlayerSampleSources
import com.praropp.moviesphere.presentation.player.VideoPlayerUiState
import com.praropp.moviesphere.ui.theme.NetflixDarkGray
import com.praropp.moviesphere.ui.theme.NetflixRed
import com.praropp.moviesphere.ui.theme.TextPrimary
import com.praropp.moviesphere.ui.theme.TextSecondary

private data class SheetEntry(
    val label: String,
    val isSelected: Boolean,
    val onClick: () -> Unit,
)

@Composable
private fun BottomSheetScaffold(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Transparent),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NetflixDarkGray, RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = TextPrimary,
                        )
                    }
                }
                content()
            }
        }
    }
}

@Composable
private fun SheetList(entries: List<SheetEntry>) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items(entries) { entry ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { entry.onClick() }
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .background(
                            if (entry.isSelected) NetflixRed else Color.Transparent,
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (entry.isSelected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                Spacer(Modifier.size(12.dp))
                Text(
                    text = entry.label,
                    color = if (entry.isSelected) TextPrimary else TextSecondary,
                    fontSize = 14.sp,
                    fontWeight = if (entry.isSelected) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
fun QualitySelectorSheet(
    tracks: Tracks,
    onSelect: (groupIndex: Int, trackIndex: Int) -> Unit,
    onAuto: () -> Unit,
    onDismiss: () -> Unit,
) {
    val videoGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_VIDEO }
    val entries = buildList<SheetEntry> {
        val anySelected = videoGroups.any { g -> (0 until g.length).any { g.isTrackSelected(it) } }
        add(SheetEntry("Auto", !anySelected, onAuto))
        videoGroups.forEachIndexed { gIdx, group ->
            for (tIdx in 0 until group.length) {
                if (!group.isTrackSupported(tIdx)) continue
                val format: Format = group.getTrackFormat(tIdx)
                val label = when {
                    format.height > 0 -> "${format.height}p" +
                        (if (format.bitrate > 0) "  ·  ${format.bitrate / 1000} kbps" else "")
                    format.bitrate > 0 -> "${format.bitrate / 1000} kbps"
                    else -> "Track ${tIdx + 1}"
                }
                add(SheetEntry(label, group.isTrackSelected(tIdx)) { onSelect(gIdx, tIdx) })
            }
        }
    }
    BottomSheetScaffold(title = "Quality", onDismiss = onDismiss) {
        SheetList(entries)
        if (entries.size == 1) EmptyState("No alternate quality available")
    }
}

@Composable
fun AudioTrackSheet(
    tracks: Tracks,
    onSelect: (groupIndex: Int, trackIndex: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val audioGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
    val entries = buildList<SheetEntry> {
        audioGroups.forEachIndexed { gIdx, group ->
            for (tIdx in 0 until group.length) {
                if (!group.isTrackSupported(tIdx)) continue
                val format: Format = group.getTrackFormat(tIdx)
                val label = labelForAudio(format)
                add(SheetEntry(label, group.isTrackSelected(tIdx)) { onSelect(gIdx, tIdx) })
            }
        }
    }
    BottomSheetScaffold(title = "Audio", onDismiss = onDismiss) {
        if (entries.isEmpty()) EmptyState("No audio tracks reported") else SheetList(entries)
    }
}

@Composable
fun SubtitleSheet(
    tracks: Tracks,
    onSelect: (groupIndex: Int, trackIndex: Int) -> Unit,
    onOff: () -> Unit,
    onDismiss: () -> Unit,
) {
    val textGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
    val anySelected = textGroups.any { g -> (0 until g.length).any { g.isTrackSelected(it) } }
    val entries = buildList<SheetEntry> {
        add(SheetEntry("Off", !anySelected, onOff))
        textGroups.forEachIndexed { gIdx, group ->
            for (tIdx in 0 until group.length) {
                if (!group.isTrackSupported(tIdx)) continue
                val format: Format = group.getTrackFormat(tIdx)
                val label = labelForText(format)
                add(SheetEntry(label, group.isTrackSelected(tIdx)) { onSelect(gIdx, tIdx) })
            }
        }
    }
    BottomSheetScaffold(title = "Subtitles", onDismiss = onDismiss) {
        SheetList(entries)
        if (entries.size == 1) EmptyState("No subtitles available")
    }
}

@Composable
fun SpeedSelectorSheet(
    current: Float,
    onSelect: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val entries = PlayerSampleSources.SPEED_OPTIONS.map { speed ->
        SheetEntry(
            label = if (speed == 1f) "Normal (1x)" else "${trimSpeedLabel(speed)}x",
            isSelected = current == speed,
            onClick = { onSelect(speed) },
        )
    }
    BottomSheetScaffold(title = "Playback speed", onDismiss = onDismiss) {
        SheetList(entries)
    }
}

@Composable
private fun EmptyState(text: String) {
    Spacer(Modifier.height(8.dp))
    Text(text = text, color = TextSecondary, fontSize = 13.sp)
}

private fun labelForAudio(format: Format): String {
    val lang = languageDisplay(format.language)
    val codec = format.codecs?.substringBefore('.')
    val channels = if (format.channelCount > 0) "${format.channelCount}ch" else null
    val parts = listOfNotNull(lang, codec, channels)
    return if (parts.isEmpty()) "Audio track" else parts.joinToString("  ·  ")
}

private fun labelForText(format: Format): String {
    val lang = languageDisplay(format.language) ?: "Subtitle"
    return lang
}

private fun languageDisplay(code: String?): String? {
    if (code.isNullOrBlank()) return null
    return runCatching { java.util.Locale(code).displayLanguage.ifBlank { code } }.getOrDefault(code)
}

private fun trimSpeedLabel(speed: Float): String =
    if (speed % 1f == 0f) speed.toInt().toString() else speed.toString()

@Composable
fun AudioSubtitlesSheet(
    tracks: Tracks,
    onAudioSelect: (groupIndex: Int, trackIndex: Int) -> Unit,
    onSubtitleSelect: (groupIndex: Int, trackIndex: Int) -> Unit,
    onSubtitleOff: () -> Unit,
    onQualitySelect: (groupIndex: Int, trackIndex: Int) -> Unit,
    onQualityAuto: () -> Unit,
    onDismiss: () -> Unit,
) {
    val audioGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
    val textGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
    val videoGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_VIDEO }

    val audioEntries = buildList<SheetEntry> {
        audioGroups.forEachIndexed { gIdx, group ->
            for (tIdx in 0 until group.length) {
                if (!group.isTrackSupported(tIdx)) continue
                val format = group.getTrackFormat(tIdx)
                add(SheetEntry(labelForAudio(format), group.isTrackSelected(tIdx)) {
                    onAudioSelect(gIdx, tIdx)
                })
            }
        }
    }
    val anyTextSelected = textGroups.any { g -> (0 until g.length).any { g.isTrackSelected(it) } }
    val subtitleEntries = buildList<SheetEntry> {
        add(SheetEntry("Off", !anyTextSelected, onSubtitleOff))
        textGroups.forEachIndexed { gIdx, group ->
            for (tIdx in 0 until group.length) {
                if (!group.isTrackSupported(tIdx)) continue
                val format = group.getTrackFormat(tIdx)
                add(SheetEntry(labelForText(format), group.isTrackSelected(tIdx)) {
                    onSubtitleSelect(gIdx, tIdx)
                })
            }
        }
    }
    val anyVideoSelected = videoGroups.any { g -> (0 until g.length).any { g.isTrackSelected(it) } }
    val qualityEntries = buildList<SheetEntry> {
        add(SheetEntry("Auto", !anyVideoSelected, onQualityAuto))
        videoGroups.forEachIndexed { gIdx, group ->
            for (tIdx in 0 until group.length) {
                if (!group.isTrackSupported(tIdx)) continue
                val format = group.getTrackFormat(tIdx)
                val label = when {
                    format.height > 0 -> "${format.height}p"
                    format.bitrate > 0 -> "${format.bitrate / 1000} kbps"
                    else -> "Track ${tIdx + 1}"
                }
                add(SheetEntry(label, group.isTrackSelected(tIdx)) { onQualitySelect(gIdx, tIdx) })
            }
        }
    }

    BottomSheetScaffold(title = "Audio & Subtitles", onDismiss = onDismiss) {
        SheetSection(header = "Audio", entries = audioEntries, emptyText = "No audio tracks reported")
        SheetSection(header = "Subtitles", entries = subtitleEntries, emptyText = null)
        SheetSection(header = "Video quality", entries = qualityEntries, emptyText = null)
    }
}

@Composable
private fun SheetSection(header: String, entries: List<SheetEntry>, emptyText: String?) {
    androidx.compose.foundation.layout.Column(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp),
    ) {
        Text(
            text = header.uppercase(),
            color = TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        if (entries.isEmpty()) {
            if (emptyText != null) {
                Text(text = emptyText, color = TextSecondary, fontSize = 13.sp)
            }
        } else {
            entries.forEach { entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { entry.onClick() }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .background(
                                if (entry.isSelected) NetflixRed else Color.Transparent,
                                CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (entry.isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = TextPrimary,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                    Spacer(Modifier.size(12.dp))
                    Text(
                        text = entry.label,
                        color = if (entry.isSelected) TextPrimary else TextSecondary,
                        fontSize = 14.sp,
                        fontWeight = if (entry.isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }
        Spacer(Modifier.size(8.dp))
    }
}

@Composable
fun ActiveSheetHost(
    state: VideoPlayerUiState,
    onDismiss: () -> Unit,
    onQualitySelect: (groupIndex: Int, trackIndex: Int) -> Unit,
    onQualityAuto: () -> Unit,
    onAudioSelect: (groupIndex: Int, trackIndex: Int) -> Unit,
    onSubtitleSelect: (groupIndex: Int, trackIndex: Int) -> Unit,
    onSubtitleOff: () -> Unit,
    onSpeedSelect: (Float) -> Unit,
) {
    when (state.activeSheet) {
        ActiveSheet.None -> Unit
        ActiveSheet.Quality -> QualitySelectorSheet(
            tracks = state.tracks,
            onSelect = { g, t -> onQualitySelect(g, t); onDismiss() },
            onAuto = { onQualityAuto(); onDismiss() },
            onDismiss = onDismiss,
        )
        ActiveSheet.Audio -> AudioTrackSheet(
            tracks = state.tracks,
            onSelect = { g, t -> onAudioSelect(g, t); onDismiss() },
            onDismiss = onDismiss,
        )
        ActiveSheet.Subtitle -> SubtitleSheet(
            tracks = state.tracks,
            onSelect = { g, t -> onSubtitleSelect(g, t); onDismiss() },
            onOff = { onSubtitleOff(); onDismiss() },
            onDismiss = onDismiss,
        )
        ActiveSheet.Speed -> SpeedSelectorSheet(
            current = state.playbackSpeed,
            onSelect = { onSpeedSelect(it); onDismiss() },
            onDismiss = onDismiss,
        )
        ActiveSheet.AudioSubtitles -> AudioSubtitlesSheet(
            tracks = state.tracks,
            onAudioSelect = { g, t -> onAudioSelect(g, t) },
            onSubtitleSelect = { g, t -> onSubtitleSelect(g, t) },
            onSubtitleOff = onSubtitleOff,
            onQualitySelect = { g, t -> onQualitySelect(g, t) },
            onQualityAuto = onQualityAuto,
            onDismiss = onDismiss,
        )
    }
}
