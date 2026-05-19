package com.praropp.moviesphere.presentation.player

import androidx.media3.common.Tracks

data class TrackOption(
    val id: String,
    val label: String,
    val isSelected: Boolean,
)

enum class ActiveSheet { None, Quality, Audio, Subtitle, Speed, AudioSubtitles }

data class VideoPlayerUiState(
    val title: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedMs: Long = 0L,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isAd: Boolean = false,
    val playbackSpeed: Float = 1f,
    val tracks: Tracks = Tracks.EMPTY,
    val activeSheet: ActiveSheet = ActiveSheet.None,
    val adCuePointsMs: List<Long> = emptyList(),
    val subtitlesActive: Boolean = false,
)
