@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package com.praropp.moviesphere.presentation.player

import android.content.Context
import android.net.Uri
import android.view.ViewGroup
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.AdViewProvider
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.ima.ImaAdsLoader
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.praropp.moviesphere.domain.repository.DownloadRepository
import com.praropp.moviesphere.domain.util.Result
import com.praropp.moviesphere.presentation.util.CurrentMovieStore
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class VideoPlayerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val currentMovieStore: CurrentMovieStore,
    private val downloadRepository: DownloadRepository,
) : ViewModel() {

    private var adViewGroup: ViewGroup? = null
    private val adViewProvider = AdViewProvider { adViewGroup }

    private val adsLoader: ImaAdsLoader = ImaAdsLoader.Builder(context).build()

    val trackSelector: DefaultTrackSelector = DefaultTrackSelector(context)

    val player: ExoPlayer = ExoPlayer.Builder(context)
        .setTrackSelector(trackSelector)
        .setSeekBackIncrementMs(SEEK_INCREMENT_MS)
        .setSeekForwardIncrementMs(SEEK_INCREMENT_MS)
        .setMediaSourceFactory(
            DefaultMediaSourceFactory(context)
                .setLocalAdInsertionComponents({ _ -> adsLoader }, adViewProvider)
        )
        .build()

    private val _uiState = MutableStateFlow(
        VideoPlayerUiState(title = currentMovieStore.selectedMovie?.title.orEmpty())
    )
    val uiState: StateFlow<VideoPlayerUiState> = _uiState.asStateFlow()

    private var progressJob: Job? = null

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _uiState.update { it.copy(isPlaying = isPlaying) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _uiState.update { it.copy(isBuffering = playbackState == Player.STATE_BUFFERING) }
        }

        override fun onTracksChanged(tracks: Tracks) {
            _uiState.update { it.copy(tracks = tracks) }
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            _uiState.update { it.copy(playbackSpeed = playbackParameters.speed) }
        }

        override fun onEvents(player: Player, events: Player.Events) {
            _uiState.update {
                it.copy(
                    isAd = player.isPlayingAd,
                    durationMs = player.duration.coerceAtLeast(0L),
                )
            }
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            val cues = collectAdCuePointsMs(timeline, player.duration)
            _uiState.update { it.copy(adCuePointsMs = cues) }
        }
    }

    private fun collectAdCuePointsMs(timeline: Timeline, durationMs: Long): List<Long> {
        if (timeline.isEmpty) return emptyList()
        val period = Timeline.Period()
        val window = Timeline.Window()
        timeline.getWindow(0, window)
        val cues = mutableListOf<Long>()
        for (i in window.firstPeriodIndex..window.lastPeriodIndex) {
            timeline.getPeriod(i, period)
            for (groupIdx in 0 until period.adGroupCount) {
                val timeUs = period.getAdGroupTimeUs(groupIdx)
                if (timeUs == C.TIME_END_OF_SOURCE) continue
                val ms = timeUs / 1000L
                if (ms in 1L..(durationMs.takeIf { it > 0 } ?: Long.MAX_VALUE)) {
                    cues.add(ms)
                }
            }
        }
        return cues.distinct().sorted()
    }

    init {
        adsLoader.setPlayer(player)
        player.addListener(listener)

        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .setPreferredTextLanguages()
            .setSelectUndeterminedTextLanguage(false)
            .setIgnoredTextSelectionFlags(
                C.SELECTION_FLAG_DEFAULT or
                    C.SELECTION_FLAG_AUTOSELECT or
                    C.SELECTION_FLAG_FORCED
            )
            .build()

        // Read-and-clear: a single playback request from the Downloads screen
        // should not affect subsequent Play clicks from movie detail.
        val downloadMovieId = currentMovieStore.playFromDownloadMovieId
            ?.also { currentMovieStore.playFromDownloadMovieId = null }

        if (downloadMovieId != null) {
            preparePlaybackFromDownload(downloadMovieId)
        } else {
            preparePlaybackFromStream()
        }

        startProgressUpdates()
    }

    private fun preparePlaybackFromStream() {
        val mediaItem = MediaItem.Builder()
            .setUri(PlayerSampleSources.HLS_URL)
            .setAdsConfiguration(
                MediaItem.AdsConfiguration.Builder(Uri.parse(PlayerSampleSources.VMAP_AD_TAG)).build()
            )
            .build()
        player.setMediaItem(mediaItem)
        player.prepare()
        player.playWhenReady = true
    }

    private fun preparePlaybackFromDownload(movieId: Int) {
        viewModelScope.launch {
            when (val result = downloadRepository.prepareDecryptedFile(movieId)) {
                is Result.Success -> {
                    val mediaItem = MediaItem.fromUri(Uri.fromFile(java.io.File(result.data)))
                    player.setMediaItem(mediaItem)
                    player.prepare()
                    player.playWhenReady = true
                }
                is Result.Error -> {
                    // Fall back to streaming so the screen isn't blank.
                    preparePlaybackFromStream()
                }
                Result.Loading -> Unit
            }
        }
    }

    fun bindAdViewGroup(viewGroup: ViewGroup?) {
        adViewGroup = viewGroup
    }

    fun togglePlayPause() {
        if (player.isPlaying) player.pause() else player.play()
    }

    fun seekTo(positionMs: Long) {
        player.seekTo(positionMs.coerceIn(0L, player.duration.coerceAtLeast(0L)))
    }

    fun seekBack() {
        player.seekBack()
    }

    fun seekForward() {
        player.seekForward()
    }

    fun setSpeed(speed: Float) {
        player.setPlaybackSpeed(speed)
    }

    fun selectTrack(trackType: @C.TrackType Int, groupIndex: Int, trackIndex: Int) {
        val groups = player.currentTracks.groups.filter { it.type == trackType }
        if (groupIndex !in groups.indices) return
        val group = groups[groupIndex].mediaTrackGroup
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .clearOverridesOfType(trackType)
            .addOverride(TrackSelectionOverride(group, trackIndex))
            .setTrackTypeDisabled(trackType, false)
            .apply {
                if (trackType == C.TRACK_TYPE_TEXT) {
                    val language = group.getFormat(trackIndex).language
                    if (!language.isNullOrBlank()) {
                        setPreferredTextLanguage(language)
                    }
                    setSelectUndeterminedTextLanguage(true)
                }
            }
            .build()
        if (trackType == C.TRACK_TYPE_TEXT) {
            _uiState.update { it.copy(subtitlesActive = true) }
        }
    }

    fun disableTrackType(trackType: @C.TrackType Int) {
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .clearOverridesOfType(trackType)
            .setTrackTypeDisabled(trackType, true)
            .apply {
                if (trackType == C.TRACK_TYPE_TEXT) {
                    setPreferredTextLanguages()
                    setSelectUndeterminedTextLanguage(false)
                    setIgnoredTextSelectionFlags(
                        C.SELECTION_FLAG_DEFAULT or
                            C.SELECTION_FLAG_AUTOSELECT or
                            C.SELECTION_FLAG_FORCED
                    )
                }
            }
            .build()
        if (trackType == C.TRACK_TYPE_TEXT) {
            _uiState.update { it.copy(subtitlesActive = false) }
        }
    }

    fun resetTrackTypeToAuto(trackType: @C.TrackType Int) {
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .clearOverridesOfType(trackType)
            .setTrackTypeDisabled(trackType, false)
            .build()
    }

    fun showSheet(sheet: ActiveSheet) {
        _uiState.update { it.copy(activeSheet = sheet) }
    }

    fun hideSheet() {
        _uiState.update { it.copy(activeSheet = ActiveSheet.None) }
    }

    private fun startProgressUpdates() {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            while (true) {
                _uiState.update {
                    it.copy(
                        positionMs = player.currentPosition.coerceAtLeast(0L),
                        durationMs = player.duration.coerceAtLeast(0L),
                        bufferedMs = player.bufferedPosition.coerceAtLeast(0L),
                    )
                }
                delay(500L)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        progressJob?.cancel()
        player.removeListener(listener)
        adsLoader.setPlayer(null)
        adsLoader.release()
        player.release()
    }

    companion object {
        private const val SEEK_INCREMENT_MS = 10_000L
    }
}
