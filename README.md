# MovieSphere — ExoPlayer Integration Walkthrough

A Netflix-style Android app built with **Jetpack Compose**, **Hilt**, and **Media3 ExoPlayer 1.5.1**. This README walks through how the video player is wired up end-to-end — what each file does, what each block of code is responsible for, and which line you'd touch if you wanted to change behaviour.

If you're auditing this repo to learn ExoPlayer-in-Compose, start at [Step 1](#step-1--gradle-dependencies) and read in order. The line numbers are linkable — click any of them to jump straight to the source.

---

## Screenshots

> Drop your screenshots into `docs/screenshots/` with the filenames below and they'll render here. Suggested resolution: 1080 × 2400 portrait, 2400 × 1080 landscape.

| Movie detail | Player (landscape) | Track selector |
|---|---|---|
| ![Detail](docs/screenshots/detail.png) | ![Player](docs/screenshots/player_landscape.png) | ![Tracks](docs/screenshots/track_sheet.png) |

| Gestures (brightness / volume) | Picture-in-Picture | Ad cue points |
|---|---|---|
| ![Gestures](docs/screenshots/gestures.png) | ![PiP](docs/screenshots/pip.png) | ![Ads](docs/screenshots/ad_cues.png) |

---

## Architecture at a glance

```
presentation/player/
├── PlayerSampleSources.kt            # HLS URL + VMAP ad tag (the "what to play")
├── VideoPlayerUiState.kt             # immutable UI snapshot the screen renders
├── VideoPlayerViewModel.kt           # owns the ExoPlayer instance + state
├── VideoPlayerScreen.kt              # Compose host: lifecycle, orientation, system bars
└── components/
    ├── PlayerSurface.kt              # PlayerView wrapped in AndroidView
    ├── PlayerGestureLayer.kt         # tap / double-tap / vertical-drag gestures
    ├── PlayerControlsOverlay.kt      # play/pause, seek, top bar, bottom bar
    ├── NetflixProgressBar.kt         # seekbar with buffered region + ad cue dots
    ├── BrightnessSlider.kt           # left-edge brightness slider
    ├── SwipeIndicator.kt             # floating "brightness 60%" / "volume 40%" pill
    ├── SkipRippleIndicator.kt        # ±10s skip ripple on double-tap
    └── TrackSelectorSheets.kt        # quality / audio / subtitle / speed bottom sheets
```

The `ExoPlayer` instance is **owned by the ViewModel** so configuration changes don't destroy it, and it's released in `onCleared()`.

---

## Step 1 — Gradle dependencies

[`gradle/libs.versions.toml`](gradle/libs.versions.toml)

```toml
media3 = "1.5.1"

# libraries
media3-exoplayer          = { module = "androidx.media3:media3-exoplayer",          version.ref = "media3" }
media3-exoplayer-hls      = { module = "androidx.media3:media3-exoplayer-hls",      version.ref = "media3" }
media3-exoplayer-ima      = { module = "androidx.media3:media3-exoplayer-ima",      version.ref = "media3" }
media3-datasource-okhttp  = { module = "androidx.media3:media3-datasource-okhttp",  version.ref = "media3" }
media3-ui                 = { module = "androidx.media3:media3-ui",                 version.ref = "media3" }
media3-common             = { module = "androidx.media3:media3-common",             version.ref = "media3" }

# bundle
media3 = [
  "media3-exoplayer", "media3-exoplayer-hls", "media3-exoplayer-ima",
  "media3-datasource-okhttp", "media3-ui", "media3-common",
]
```

[`app/build.gradle.kts:100`](app/build.gradle.kts#L100)

```kotlin
// Media3 ExoPlayer
implementation(libs.bundles.media3)
```

**What each artifact buys you:**

| Artifact | Why it's here |
|---|---|
| `media3-exoplayer` | The `ExoPlayer` class itself + core playback engine |
| `media3-exoplayer-hls` | HLS (`.m3u8`) parsing + segment downloading |
| `media3-exoplayer-ima` | IMA SDK integration (Google's ad framework — VMAP / VAST) |
| `media3-datasource-okhttp` | Use OkHttp under the hood (if you want shared interceptors) |
| `media3-ui` | `PlayerView`, `SubtitleView`, `CaptionStyleCompat` |
| `media3-common` | `MediaItem`, `Tracks`, `Player.Listener` |

---

## Step 2 — Declare the source

[`presentation/player/PlayerSampleSources.kt`](app/src/main/java/com/praropp/moviesphere/presentation/player/PlayerSampleSources.kt)

```kotlin
object PlayerSampleSources {
    // Apple BipBop reference HLS — multi-bitrate + multi-audio + multi-subtitle.
    // Lets the Quality / Audio / Subtitle sheets render real selectable tracks.
    const val HLS_URL =
        "https://devstreaming-cdn.apple.com/videos/streaming/examples/" +
        "img_bipbop_adv_example_fmp4/master.m3u8"

    // Google IMA sample VMAP — pre-roll, multiple mid-rolls, post-roll.
    // Drives the yellow cue dots on the seekbar.
    const val VMAP_AD_TAG =
        "https://pubads.g.doubleclick.net/gampad/ads?iu=/21775744923/external/" +
        "vmap_ad_samples&sz=640x480&cust_params=sample_ar%3Dpremidpostpod&..."

    val SPEED_OPTIONS = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
}
```

**Why these specific URLs:**
- The Apple BipBop manifest exposes multiple video renditions *and* separate audio + subtitle renditions via `EXT-X-MEDIA`. That makes the Audio / Subtitles bottom-sheet behave like a real catalogue title rather than a toy.
- The VMAP `cust_params=sample_ar%3Dpremidpostpod` returns ad breaks spread across the timeline, so cue dots appear at multiple positions on the seekbar instead of just one mid-roll.

---

## Step 3 — Build the ExoPlayer

[`VideoPlayerViewModel.kt:47-55`](app/src/main/java/com/praropp/moviesphere/presentation/player/VideoPlayerViewModel.kt#L47)

```kotlin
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
```

| Line | What it does |
|---|---|
| `ExoPlayer.Builder(context)` | Starts assembling a player bound to an Application context — survives Activity recreation. |
| `.setTrackSelector(trackSelector)` | Keeps a reference to `DefaultTrackSelector` so we can mutate `trackSelectionParameters` later (quality/audio/subtitle overrides). |
| `.setSeekBackIncrementMs(10_000L)` / `setSeekForwardIncrementMs` | The double-tap skip distance. Calls to `player.seekBack()` / `seekForward()` honour this. |
| `.setMediaSourceFactory(...)` | Tells ExoPlayer **how** to turn a `MediaItem` into a playable source. We override the default so it knows to consult `adsLoader` for ad insertion. |

[`VideoPlayerViewModel.kt:43-45`](app/src/main/java/com/praropp/moviesphere/presentation/player/VideoPlayerViewModel.kt#L43)

```kotlin
private val adsLoader: ImaAdsLoader = ImaAdsLoader.Builder(context).build()
```

`ImaAdsLoader` is the bridge to Google's IMA SDK. It parses VAST/VMAP responses, downloads ad creatives, and tells ExoPlayer when to splice them in.

---

## Step 4 — Hook a listener for state changes

[`VideoPlayerViewModel.kt:64-94`](app/src/main/java/com/praropp/moviesphere/presentation/player/VideoPlayerViewModel.kt#L64)

```kotlin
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

    override fun onPlaybackParametersChanged(p: PlaybackParameters) {
        _uiState.update { it.copy(playbackSpeed = p.speed) }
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
        _uiState.update { it.copy(adCuePointsMs = collectAdCuePointsMs(timeline, player.duration)) }
    }
}
```

ExoPlayer pushes everything through this listener — buffering, play/pause, track discovery, ad transitions. The ViewModel translates those callbacks into immutable `VideoPlayerUiState` updates that Compose re-collects.

Worth highlighting:
- `onEvents` is called once at the end of each event burst, so `player.isPlayingAd` and `player.duration` are coherent (you won't get stale values).
- `onTimelineChanged` runs when the ad SDK reports cue points; that's how we get the yellow dots on the seekbar.

---

## Step 5 — Prepare and play

[`VideoPlayerViewModel.kt:131-141`](app/src/main/java/com/praropp/moviesphere/presentation/player/VideoPlayerViewModel.kt#L131)

```kotlin
val mediaItem = MediaItem.Builder()
    .setUri(PlayerSampleSources.HLS_URL)
    .setAdsConfiguration(
        MediaItem.AdsConfiguration.Builder(Uri.parse(PlayerSampleSources.VMAP_AD_TAG)).build()
    )
    .build()

player.setMediaItem(mediaItem)
player.prepare()
player.playWhenReady = true
```

| Line | What it does |
|---|---|
| `MediaItem.Builder().setUri(...)` | Declares **what** to play. ExoPlayer infers the format from the URL extension and content type. |
| `.setAdsConfiguration(...)` | Attaches a VMAP/VAST tag URL. Combined with `setLocalAdInsertionComponents` in the player builder, IMA will fetch, parse, and splice ads. |
| `player.setMediaItem(mediaItem)` | Queues the item but doesn't load yet. |
| `player.prepare()` | Triggers manifest fetch, ad request, track discovery. |
| `player.playWhenReady = true` | Auto-play once the first frame is decoded. |

---

## Step 6 — Subtitle defaults

[`VideoPlayerViewModel.kt:120-129`](app/src/main/java/com/praropp/moviesphere/presentation/player/VideoPlayerViewModel.kt#L120)

```kotlin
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
```

By default, HLS streams with forced/auto-selected subtitle tracks light up captions even when the user hasn't asked for them. This block tells the selector: "Text is off, do not auto-pick anything, ignore forced flags." When the user picks a subtitle track from the bottom sheet, we re-enable text type for that specific selection.

---

## Step 7 — Render with `PlayerView` inside Compose

[`components/PlayerSurface.kt:36-74`](app/src/main/java/com/praropp/moviesphere/presentation/player/components/PlayerSurface.kt#L36)

```kotlin
AndroidView(
    factory = { ctx ->
        PlayerView(ctx).apply {
            useController = false                                  // we draw our own controls
            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
            this.player = player
            subtitleView?.apply {
                setApplyEmbeddedStyles(false)
                setStyle(CaptionStyleCompat(/* white text, semi-black bg, outline */))
                setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * 1.1f)
                setBottomPaddingFraction(0.12f)
            }
            onAdViewGroupReady(adViewGroup)                        // hand IMA its view container
        }
    },
    update  = { view -> view.player = player },
    onRelease = { view -> view.player = null; onAdViewGroupReady(null) },
)
```

**Why each line matters:**

- `useController = false` — we hide ExoPlayer's bundled UI because we render every overlay ourselves in Compose. If you skip this you get two stacked control bars.
- `RESIZE_MODE_FIT` — letterbox/pillarbox instead of cropping. Switch to `RESIZE_MODE_ZOOM` for "fill screen and crop".
- `this.player = player` — binds the surface to the ExoPlayer instance.
- `subtitleView?.setStyle(...)` — Netflix-style captions (white text on dark scrim). `CaptionStyleCompat` ignores embedded styles when `setApplyEmbeddedStyles(false)` so titles can't override your look.
- `onAdViewGroupReady(adViewGroup)` — IMA needs a `ViewGroup` to draw "Skip Ad" / "Learn More" buttons on top of the video. `PlayerView.adViewGroup` is the supplied slot.
- `onRelease { view.player = null }` — critical. Detach before the AndroidView is removed so ExoPlayer can stop the surface cleanly.

---

## Step 8 — Custom gestures

[`components/PlayerGestureLayer.kt`](app/src/main/java/com/praropp/moviesphere/presentation/player/components/PlayerGestureLayer.kt)

```kotlin
@Composable
fun PlayerGestureLayer(
    enabled: Boolean,
    onSingleTap: () -> Unit,
    onDoubleTap: (isLeft: Boolean) -> Unit,
    onVerticalDrag: (side: SwipeSide, deltaFraction: Float) -> Unit,
    onVerticalDragEnd: () -> Unit,
) {
    Box(modifier = Modifier
        .fillMaxSize()
        .pointerInput(enabled) {
            detectTapGestures(
                onTap = { onSingleTap() },
                onDoubleTap = { offset -> onDoubleTap(offset.x < size.width / 2f) },
            )
        }
        .pointerInput(enabled) {
            detectVerticalDragGestures(...) { change, dragAmount ->
                val side = if (change.position.x < size.width / 2f) Left else Right
                val deltaFraction = -dragAmount / size.height.toFloat()
                onVerticalDrag(side, deltaFraction)
            }
        }
    )
}
```

The screen wires the callbacks to real behaviour at [`VideoPlayerScreen.kt:142-170`](app/src/main/java/com/praropp/moviesphere/presentation/player/VideoPlayerScreen.kt#L142):

| Gesture | Effect |
|---|---|
| Single tap | Toggle the controls overlay visibility |
| Double-tap left | `viewModel.seekBack()` (−10 s) + ripple animation |
| Double-tap right | `viewModel.seekForward()` (+10 s) + ripple animation |
| Vertical swipe on left half | Adjusts window brightness via `WindowManager.LayoutParams.screenBrightness` |
| Vertical swipe on right half | Adjusts `STREAM_MUSIC` volume via `AudioManager.setStreamVolume(...)` |

The "delta as fraction of height" trick (`-dragAmount / size.height`) gives the same swipe distance the same effect regardless of screen DPI.

---

## Step 9 — Track selection (quality / audio / subtitles / speed)

[`VideoPlayerViewModel.kt:169-190`](app/src/main/java/com/praropp/moviesphere/presentation/player/VideoPlayerViewModel.kt#L169)

```kotlin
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
                if (!language.isNullOrBlank()) setPreferredTextLanguage(language)
                setSelectUndeterminedTextLanguage(true)
            }
        }
        .build()
}
```

How it works:
1. Filter `player.currentTracks.groups` by the requested track type (video / audio / text).
2. Build a `TrackSelectionOverride` pinning that specific (group, index) pair.
3. Apply it via `trackSelectionParameters` — this is the public, future-proof way to override; don't reach into `DefaultTrackSelector.Parameters` builders directly.

The bottom sheet that displays these options lives in [`components/TrackSelectorSheets.kt`](app/src/main/java/com/praropp/moviesphere/presentation/player/components/TrackSelectorSheets.kt). It reads `uiState.tracks` (populated by `onTracksChanged`) and emits `viewModel.selectTrack(C.TRACK_TYPE_VIDEO/AUDIO/TEXT, gIdx, tIdx)` calls.

Playback speed uses `player.setPlaybackSpeed(speed)` — see [`VideoPlayerViewModel.kt:165-167`](app/src/main/java/com/praropp/moviesphere/presentation/player/VideoPlayerViewModel.kt#L165).

---

## Step 10 — Lifecycle and platform integration

[`VideoPlayerScreen.kt:79-104`](app/src/main/java/com/praropp/moviesphere/presentation/player/VideoPlayerScreen.kt#L79)

Each `DisposableEffect` owns one concern, and *every one* restores the previous state on dispose. This matters because the player is full-screen and aggressively changes global app state.

| Effect | What it does | Why |
|---|---|---|
| `pipState.setPlayerActive(true)` | Marks the player as "owns the surface" for Picture-in-Picture purposes | The Activity's `onPictureInPictureModeChanged` consults this flag |
| `activity.requestedOrientation = SENSOR_LANDSCAPE` | Forces landscape | Auto-rotate, but stays landscape regardless of user lock |
| `window.addFlags(FLAG_SECURE)` | Blocks screen capture / screenshots | Standard DRM-style protection for premium content |
| `WindowInsetsControllerCompat.hide(systemBars)` | Immersive full-screen | Hides status + nav bars; swipe brings them back temporarily |

Every effect restores `previous` / clears the flag in `onDispose`, so backing out of the player snaps the rest of the app back to portrait + visible system bars.

---

## Step 11 — Picture-in-Picture

[`VideoPlayerScreen.kt:273-283`](app/src/main/java/com/praropp/moviesphere/presentation/player/VideoPlayerScreen.kt#L273)

```kotlin
private fun enterPip(context: Context) {
    val activity = (context as? Activity) ?: return
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    runCatching {
        activity.enterPictureInPictureMode(
            PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
        )
    }
}
```

The PiP icon on the top bar calls this. `PipState` (a `@Singleton` Hilt-injected `MutableStateFlow` holder, see [`util/PipState.kt`](app/src/main/java/com/praropp/moviesphere/presentation/util/PipState.kt)) is updated by the Activity in its `onPictureInPictureModeChanged` callback — the ViewModel reads `isInPip` to hide overlays when shrunk.

The manifest enables PiP for the Activity:
[`AndroidManifest.xml:23`](app/src/main/AndroidManifest.xml#L23)

```xml
<activity android:supportsPictureInPicture="true" ... />
```

---

## Step 12 — Release everything

[`VideoPlayerViewModel.kt:244-251`](app/src/main/java/com/praropp/moviesphere/presentation/player/VideoPlayerViewModel.kt#L244)

```kotlin
override fun onCleared() {
    super.onCleared()
    progressJob?.cancel()
    player.removeListener(listener)
    adsLoader.setPlayer(null)
    adsLoader.release()
    player.release()
}
```

| Call | Why |
|---|---|
| `progressJob?.cancel()` | Stop the 500 ms position-polling coroutine |
| `player.removeListener(listener)` | Avoid callbacks into a stale `_uiState` after the VM is gone |
| `adsLoader.setPlayer(null)` then `.release()` | IMA holds native resources — must release explicitly |
| `player.release()` | Frees the codec, decoder threads, network resources |

Missing `player.release()` is the **single most common ExoPlayer memory leak**.

---

## Navigation flow (how you get to the player)

```
DashboardScreen → MovieCard click
   → CurrentMovieStore.selectedMovie = movie     // util/CurrentMovieStore.kt
   → NavController.navigate("movie_detail")

MovieDetailScreen → Play button
   → NavController.navigate("video_player")      // navigation/AppNavHost.kt:40-42

VideoPlayerScreen
   → hiltViewModel<VideoPlayerViewModel>()
   → reads CurrentMovieStore.selectedMovie?.title for the top bar
```

`CurrentMovieStore` is a `@Singleton` that carries the selected `Movie` between view models without nav-arg serialisation — fine for in-process state, deliberately not persisted.

---

## Future work / things to read next

- **Encrypted offline downloads** (work-in-progress): see [`data/work/DownloadVideoWorker.kt`](app/src/main/java/com/praropp/moviesphere/data/work/DownloadVideoWorker.kt) — AES-256-GCM key derived from `userId + deviceToken`, 30-day expiry. Local playback decrypts to a cache file at [`data/repository/DownloadRepositoryImpl.kt`](app/src/main/java/com/praropp/moviesphere/data/repository/DownloadRepositoryImpl.kt) → `prepareDecryptedFile(...)`.
- **Shared-element transition** from `MovieCard` to `DetailBackdrop` using `sharedBounds("movie_${id}")` — see [`presentation/util/SharedTransitionLocals.kt`](app/src/main/java/com/praropp/moviesphere/presentation/util/SharedTransitionLocals.kt).
- **Ad cue dot rendering** on the seekbar — [`components/NetflixProgressBar.kt`](app/src/main/java/com/praropp/moviesphere/presentation/player/components/NetflixProgressBar.kt) reads `uiState.adCuePointsMs` and draws a yellow dot per cue.

---

## Build & run

```bash
git clone <this-repo>
cd MovieSphere
./gradlew :app:installDebug
```

Add a `local.properties` entry for `TMDB_API_KEY` and `TMDB_READ_TOKEN` if you want the movie list to populate — the player itself works without them.

Min SDK 26, target SDK 35, Kotlin 2.1.0, AGP 8.7.3.
