# MovieSphere — ExoPlayer Integration Walkthrough

A Netflix-style Android app built with **Jetpack Compose**, **Hilt**, and **Media3 ExoPlayer 1.5.1**. This README walks through how the video player is wired up end-to-end — what each file does, what each block of code is responsible for, and which line you'd touch if you wanted to change behaviour.

If you're auditing this repo to learn ExoPlayer-in-Compose, start at [Step 1](#step-1--gradle-dependencies) and read in order. The line numbers are linkable — click any of them to jump straight to the source.

---

## 🚧 Project status

> **This is not the full code yet — MovieSphere is a work in progress.**
>
> I'm still actively developing and evolving it day by day. New screens, features, and polish land on a rolling basis. The end goal is the same UX flow as **Netflix** — profile picker → dashboard with rails → detail → player (with track selector, gestures, PiP, ad cues), plus Clips, Search, and downloads. The architecture is in place; the surface area is filling in over time.
>
> If something referenced in this README isn't in the code yet, it's on the roadmap. Expect frequent updates.

---

## 📊 Progress & features

**Overall completion: ~70%** of the planned Netflix-style flow. Core navigation, auth, playback, and content surfaces are all wired end-to-end. What's left is mostly polish, advanced features (continue-watching, real My-List, search results page), and content depth.

### ✅ Shipped (29 features)

**Auth & session**
1. Firebase Email/Password sign-up
2. Firebase Email/Password login
3. Encrypted token storage via `EncryptedSharedPreferences` (AES-256-GCM)
4. Auto-skip auth on next launch when token is present
5. Hilt-injected `FirebaseAuth` singleton

**Profile**
6. "Who's watching?" avatar picker (Netflix-style grid)
7. Cycling movie backdrop (10 s crossfade, AnimatedContent + id-keyed `contentKey`)
8. Display name derived from signed-in email

**Dashboard (Home)**
9. Hero banner with Play / More Info
10. Popular / Upcoming / Top Rated rails
11. Offline-first Room cache (Flow re-emits on update)
12. Periodic background refresh (WorkManager, every 6 h, battery-aware)
13. On-demand pagination with de-dupe across pages
14. Bottom navigation (Home / Clips / Search / My Netflix)

**Detail**
15. Movie detail screen — backdrop, synopsis, genres, rating
16. Cast row
17. Audio + Subtitles preview (language chips)
18. "More Like This" rail
19. Shared-element transition from `MovieCard` → detail backdrop

**Player (Media3 ExoPlayer 1.5.1)**
20. HLS playback via the Apple BipBop reference stream
21. VMAP / IMA ad insertion (pre / mid / post-roll)
22. Yellow ad cue dots on a custom Netflix-style seekbar
23. Track selector bottom sheet — Quality / Audio / Subtitles / Speed
24. Subtitle styling (white text on dark scrim, 12 % bottom inset)
25. Player gestures — single-tap toggle, double-tap ±10 s skip with ripple, left-half brightness drag, right-half volume drag
26. Picture-in-Picture (16:9, API 26+)
27. Immersive full-screen, landscape lock, `FLAG_SECURE`

**Clips (vertical short-form feed)**
28. Pexels-backed snap-scroll vertical pager
29. Per-card ExoPlayer with thumbnail bridge (no black flash), repeat-mode-one, global mute, in-memory likes, auto-pagination

### 🟡 In progress

- **Search** — screen scaffold exists ([`presentation/search/SearchScreen.kt`](app/src/main/java/com/praropp/moviesphere/presentation/search/SearchScreen.kt)), query → results pipeline still being wired
- **Encrypted offline downloads** — `DownloadVideoWorker` + `ExpiredDownloadsWorker` exist with AES-256-GCM and 30-day expiry; local-file ExoPlayer hand-off is the final stretch
- **My Netflix tab** — profile/settings area beyond the avatar picker
- **Hardening of multi-profile state** (Firestore-backed, per-profile prefs)

### ⬜ Planned

- Continue Watching rail (resume position persistence)
- My List that actually persists (Firestore)
- Watch history
- Search filters + categories
- Push notifications for new releases
- Per-profile parental controls (Kids profile gating)
- Cast / Chromecast support
- Subtitle / audio preference memory across sessions

---

## Screenshots

| Home — hero banner | Home — scrolled rails |
|---|---|
| ![Dashboard](docs/screenshots/dashboard.jpg) | ![Rails](docs/screenshots/dashboard_rails.jpg) |

| Movie detail | Profile picker |
|---|---|
| ![Detail](docs/screenshots/detail.jpg) | ![Profile](docs/screenshots/profile.jpg) |

> Player / track-selector / gestures / PiP / ad-cue / login / signup / clips screenshots aren't captured yet — drop them into `docs/screenshots/` using the names listed in [`docs/screenshots/README.md`](docs/screenshots/README.md) and they'll render in the sections below.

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

---

# Firebase Authentication (Sign-up & Login)

Email + password auth via **Firebase Authentication**, with tokens cached locally in `EncryptedSharedPreferences` so the next launch can skip the auth screens.

> **Screenshot slots:** `docs/screenshots/login.png`, `docs/screenshots/signup.png`

| Login | Sign-up |
|---|---|
| ![Login](docs/screenshots/login.png) | ![Signup](docs/screenshots/signup.png) |

## Step A1 — Firebase project setup

1. Create a project in the [Firebase console](https://console.firebase.google.com) → **Authentication** → enable **Email/Password** sign-in method.
2. Add an Android app with package `com.praropp.moviesphere`, download `google-services.json`, and drop it into `app/`.
3. Apply the Google Services plugin — already done in [`app/build.gradle.kts:13`](app/build.gradle.kts#L13):
   ```kotlin
   alias(libs.plugins.google.services)
   ```
4. Add the Firebase BOM + Auth deps — [`app/build.gradle.kts:125-130`](app/build.gradle.kts#L125):
   ```kotlin
   implementation(platform("com.google.firebase:firebase-bom:34.12.0"))
   implementation("com.google.firebase:firebase-analytics")
   implementation(libs.firebase.auth)
   implementation(libs.firebase.firestore)
   implementation(libs.kotlinx.coroutines.play.services)   // gives us .await() on Task<T>
   ```

## Step A2 — Hilt-provide `FirebaseAuth`

[`di/FirebaseModule.kt`](app/src/main/java/com/praropp/moviesphere/di/FirebaseModule.kt)

```kotlin
@Module
@InstallIn(SingletonComponent::class)
object FirebaseModule {
    @Provides @Singleton
    fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()
}
```

One singleton, available to any constructor that asks for `FirebaseAuth`. This is what unlocks `@Inject` in the repository.

## Step A3 — Repository: bridge Firebase ↔ domain

[`data/repository/AuthRepositoryImpl.kt:27-48`](app/src/main/java/com/praropp/moviesphere/data/repository/AuthRepositoryImpl.kt#L27)

```kotlin
override suspend fun login(email: String, password: String): Result<User> =
    withContext(ioDispatcher) {
        try {
            val result = firebaseAuth.signInWithEmailAndPassword(email, password).await()  // (1)
            val firebaseUser = result.user ?: return@withContext Result.Error("Login failed: no user returned")
            val token = firebaseUser.getIdToken(false).await().token.orEmpty()             // (2)
            authPreferences.saveAuthData(                                                   // (3)
                uid         = firebaseUser.uid,
                email       = firebaseUser.email.orEmpty(),
                token       = token,
                displayName = firebaseUser.displayName,
                phoneNumber = firebaseUser.phoneNumber,
            )
            Result.Success(firebaseUser.toDomain())                                         // (4)
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Result.Error("Invalid email or password")
        } catch (e: FirebaseAuthInvalidUserException) {
            Result.Error("No account found with this email")
        } catch (e: Exception) {
            Result.Error(e.message ?: "Login failed")
        }
    }
```

| Step | What's happening |
|---|---|
| (1) `signInWithEmailAndPassword(...).await()` | `.await()` comes from `kotlinx-coroutines-play-services` and turns Firebase's `Task<AuthResult>` into a suspend call. No callback hell. |
| (2) `getIdToken(false).await()` | Fetches a JWT for the user (`false` = use the cached one if still valid). |
| (3) `authPreferences.saveAuthData(...)` | Persists uid/email/token to encrypted prefs so we can skip the login screen on next launch. |
| (4) `firebaseUser.toDomain()` | Maps the Firebase type to our own `User` domain model — the presentation layer never imports Firebase. |

`signUp(...)` mirrors this with `createUserWithEmailAndPassword(...)` and catches `FirebaseAuthWeakPasswordException` + `FirebaseAuthUserCollisionException` to translate them into clean error strings.

The Firebase → domain mapper:

[`data/mapper/UserMapper.kt`](app/src/main/java/com/praropp/moviesphere/data/mapper/UserMapper.kt)

```kotlin
fun FirebaseUser.toDomain(): User = User(
    uid         = uid,
    email       = email ?: "",
    displayName = displayName,
    phoneNumber = phoneNumber,
)
```

## Step A4 — Persisting the token with `EncryptedSharedPreferences`

[`data/local/preferences/AuthPreferences.kt:24-35`](app/src/main/java/com/praropp/moviesphere/data/local/preferences/AuthPreferences.kt#L24)

```kotlin
private val prefs: SharedPreferences by lazy {
    val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()
    EncryptedSharedPreferences.create(
        context,
        FILE_NAME,
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )
}
```

The master key lives in the Android Keystore (hardware-backed on most devices); the on-disk prefs file holds only ciphertext. If someone roots the phone and pulls `/data/data/.../moviesphere_auth.xml`, all they get is encrypted blobs.

## Step A5 — ViewModel: validate → call → side-effect

[`presentation/login/LoginViewModel.kt:39-53`](app/src/main/java/com/praropp/moviesphere/presentation/login/LoginViewModel.kt#L39)

```kotlin
private fun handleLogin() {
    val state = _uiState.value
    if (state.email.isBlank() || state.password.isBlank()) {
        _uiState.update { it.copy(error = "Please fill in all fields") }
        return
    }
    viewModelScope.launch {
        _uiState.update { it.copy(isLoading = true, error = null) }
        when (val result = loginUseCase(state.email.trim(), state.password)) {
            is Result.Success -> emit(LoginSideEffect.NavigateToProfile)        // one-shot navigation
            is Result.Error   -> _uiState.update { it.copy(isLoading = false, error = result.message) }
            Result.Loading    -> Unit
        }
    }
}
```

**Design notes:**

- **UI events → state, navigation → side-effects.** Errors stay in `LoginUiState.error` (rendered on the screen). Navigation is a one-shot `Channel<LoginSideEffect>` so a config change doesn't accidentally re-navigate.
- **UseCase is single-method.** `LoginUseCase` is a 3-line wrapper around `repository.login(...)`. Keeps the presentation layer free of repository types and lets you swap implementations in tests.
- **`.trim()` on email** trips up fewer real users than you'd expect.

## Step A6 — Auto-skip auth on next launch

[`MainViewModel.kt`](app/src/main/java/com/praropp/moviesphere/MainViewModel.kt) reads `AuthPreferences.isLoggedIn()` on startup and the host composable picks the start destination accordingly:

[`navigation/AppNavHost.kt:33`](app/src/main/java/com/praropp/moviesphere/navigation/AppNavHost.kt#L33)

```kotlin
val startDestination = if (isLoggedIn) Screen.Profile.route else Screen.Login.route
```

`isLoggedIn()` just checks "is there a token in encrypted prefs?" — see [`AuthPreferences.kt:53`](app/src/main/java/com/praropp/moviesphere/data/local/preferences/AuthPreferences.kt#L53).

---

# Profile Screen

The post-login screen — Netflix-style avatar picker with a slowly-cycling movie backdrop.

> **Screenshot slot:** `docs/screenshots/profile.jpg`

![Profile](docs/screenshots/profile.jpg)

## Step P1 — Read the signed-in email

[`presentation/profile/ProfileViewModel.kt:32-35`](app/src/main/java/com/praropp/moviesphere/presentation/profile/ProfileViewModel.kt#L32)

```kotlin
init {
    _uiState.update { it.copy(currentUserEmail = authPreferences.getEmail().orEmpty()) }
    observeMovies()
}
```

Then in the screen we derive a friendly display name from the email:

[`presentation/profile/ProfileScreen.kt:61-65`](app/src/main/java/com/praropp/moviesphere/presentation/profile/ProfileScreen.kt#L61)

```kotlin
val profiles = listOf(
    ProfileData(1, uiState.currentUserEmail.substringBefore("@").ifBlank { "User" }, Color(0xFF1565C0)),
    ProfileData(2, "Vishal", Color(0xFFCC0000)),
    ProfileData(3, "Lalit",  Color(0xFF00616A)),
)
```

So `praroop.trivedi@gmail.com` becomes a "Praroop.trivedi" avatar.

## Step P2 — Cycling movie backdrop

[`presentation/profile/ProfileViewModel.kt:37-72`](app/src/main/java/com/praropp/moviesphere/presentation/profile/ProfileViewModel.kt#L37)

```kotlin
private fun observeMovies() {
    viewModelScope.launch {
        observePopularMoviesUseCase().collect { movies ->                      // (1)
            _uiState.update { state ->
                state.copy(
                    movies = movies,
                    currentMovieIndex = if (movies.isEmpty()) 0
                    else state.currentMovieIndex.coerceAtMost(movies.size - 1),
                    isLoading = false,
                )
            }
            if (movies.isNotEmpty() && !cyclingStarted) {
                cyclingStarted = true
                startCycling()                                                  // (2)
            }
        }
    }
}

private fun startCycling() {
    viewModelScope.launch {
        while (true) {
            delay(10_000L)                                                      // (3)
            _uiState.update { state ->
                if (state.movies.isEmpty()) return@update state
                state.copy(currentMovieIndex = (state.currentMovieIndex + 1) % state.movies.size)
            }
        }
    }
}
```

| Step | Why it's here |
|---|---|
| (1) | `ObservePopularMoviesUseCase()` returns a `Flow<List<Movie>>` backed by the Room cache. The screen shows results instantly even when offline. |
| (2) | We only start the auto-cycle once — guarded by `cyclingStarted` — so it survives silent background refreshes from WorkManager without restarting. |
| (3) | Every 10 s, advance the index modulo the list size. |

The screen renders the backdrop with `AnimatedContent` + a 1400 ms fade:

[`presentation/profile/ProfileScreen.kt:76-80`](app/src/main/java/com/praropp/moviesphere/presentation/profile/ProfileScreen.kt#L76)

```kotlin
AnimatedContent(
    targetState = uiState.currentMovie,
    transitionSpec = { fadeIn(tween(1400)) togetherWith fadeOut(tween(1400)) },
    contentKey = { it?.id ?: -1 },
    label = "backdrop",
) { ... }
```

`contentKey = { it?.id }` makes the crossfade fire on movie id change, not list identity — so a background refresh that swaps lists *under* the same index still crossfades smoothly.

## Step P3 — Avatar tap → side-effect → navigation

[`presentation/profile/ProfileViewModel.kt:74-82`](app/src/main/java/com/praropp/moviesphere/presentation/profile/ProfileViewModel.kt#L74)

```kotlin
fun onEvent(event: ProfileUiEvent) {
    when (event) {
        is ProfileUiEvent.ProfileSelected -> viewModelScope.launch {
            _sideEffect.send(ProfileSideEffect.NavigateToDashboard)
        }
        ProfileUiEvent.AddProfile   -> Unit
        ProfileUiEvent.EditProfiles -> Unit
    }
}
```

The route picker in [`navigation/NavGraph.kt:72-89`](app/src/main/java/com/praropp/moviesphere/navigation/NavGraph.kt#L72) collects the side-effect and runs:
```kotlin
navController.navigate(Screen.Dashboard.route) {
    popUpTo(Screen.Profile.route) { inclusive = true }
}
```
So back from the dashboard doesn't return to profile; it exits.

---

# Dashboard (Home)

Netflix-style home screen with hero banner + horizontally scrolling "Popular / Upcoming / Top Rated" rails. Built around **offline-first Room cache + WorkManager periodic refresh + on-demand pagination**.

> **Screenshot slots:** `docs/screenshots/dashboard.jpg`, `docs/screenshots/dashboard_rails.jpg`

| Hero + rails | Scrolled rails |
|---|---|
| ![Dashboard](docs/screenshots/dashboard.jpg) | ![Rails](docs/screenshots/dashboard_rails.jpg) |

## Step D1 — Three-source data model

Each rail has two parts:
1. **`page1`** — cached in Room, observed as a `Flow<List<Movie>>` (always shows instantly).
2. **`extras`** — page 2/3/... fetched on demand and kept in memory.

[`presentation/dashboard/DashboardViewModel.kt:34-38`](app/src/main/java/com/praropp/moviesphere/presentation/dashboard/DashboardViewModel.kt#L34)

```kotlin
init {
    observePopularPageOne()
    observeUpcomingPageOne()
    observeTopRatedPageOne()
}
```

[`presentation/dashboard/DashboardViewModel.kt:42-48`](app/src/main/java/com/praropp/moviesphere/presentation/dashboard/DashboardViewModel.kt#L42)

```kotlin
private fun observePopularPageOne() {
    viewModelScope.launch {
        observePopularMoviesUseCase().collect { page1 ->
            _uiState.update { it.copy(popularPage1 = page1, isLoading = false) }
        }
    }
}
```

The use case is one line — [`domain/usecase/movie/ObservePopularMoviesUseCase.kt:11`](app/src/main/java/com/praropp/moviesphere/domain/usecase/movie/ObservePopularMoviesUseCase.kt#L11):
```kotlin
operator fun invoke(): Flow<List<Movie>> = repository.observePopularMovies()
```

The repository is what makes this offline-first — it watches Room with `MovieDao.observeMovies(LIST_TYPE_POPULAR)` and kicks off a network refresh in parallel. The Flow re-emits when the cache is updated.

## Step D2 — WorkManager keeps the cache warm

[`MovieSphereApp.kt:36-55`](app/src/main/java/com/praropp/moviesphere/MovieSphereApp.kt#L36)

```kotlin
private fun scheduleHomeListsSync() {
    val request = PeriodicWorkRequest.Builder(
        HomeListsSyncWorker::class.java,
        6, TimeUnit.HOURS,
    )
        .setConstraints(
            Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .build()
        )
        .addTag(HomeListsSyncWorker.TAG)
        .build()

    WorkManager.getInstance(this).enqueueUniquePeriodicWork(
        HomeListsSyncWorker.UNIQUE_WORK_NAME,
        ExistingPeriodicWorkPolicy.KEEP,
        request,
    )
}
```

The worker refreshes all three lists in parallel — [`data/work/HomeListsSyncWorker.kt:23-30`](app/src/main/java/com/praropp/moviesphere/data/work/HomeListsSyncWorker.kt#L23):

```kotlin
val results = listOf(
    async { movieRepository.refreshPopularMovies() },
    async { movieRepository.refreshUpcomingMovies() },
    async { movieRepository.refreshTopRatedMovies() },
).awaitAll()
```

Because the Flow in step D1 is reading the same Room table the worker writes to, the dashboard repaints automatically once new data lands. The user never sees a spinner unless the cache was empty.

## Step D3 — Pagination (`loadMore` + de-dupe)

[`presentation/dashboard/DashboardViewModel.kt:68-87`](app/src/main/java/com/praropp/moviesphere/presentation/dashboard/DashboardViewModel.kt#L68)

```kotlin
fun loadMorePopular() {
    val state = _uiState.value
    if (state.isLoadingMorePopular) return                              // already in flight?
    if (state.popularPage >= state.popularTotalPages) return            // hit the end?
    fetchPopularPage(state.popularPage + 1)
}
```

The horizontal `MovieSection` lazy-row calls this when the user scrolls near the right edge.

When the API returns the next page, we merge it but skip anything already shown:

[`presentation/dashboard/DashboardViewModel.kt:151-159`](app/src/main/java/com/praropp/moviesphere/presentation/dashboard/DashboardViewModel.kt#L151)

```kotlin
private fun appendUnique(
    currentExtras: List<Movie>,
    newPage: List<Movie>,
    page1: List<Movie>,
): List<Movie> {
    val seen = (page1.asSequence() + currentExtras.asSequence()).map { it.id }.toHashSet()
    val deduped = newPage.filter { seen.add(it.id) }
    return currentExtras + deduped
}
```

Why: TMDB's "popular" list can shift between requests. A movie that was on page 2 yesterday might be on page 1 today, and naively concatenating would render it twice. `seen.add(id)` does the contains-check and the insertion in one go.

## Step D4 — Hero banner

The big top card on the dashboard is just the first popular movie:

[`presentation/dashboard/DashboardScreen.kt:60-67`](app/src/main/java/com/praropp/moviesphere/presentation/dashboard/DashboardScreen.kt#L60)

```kotlin
when {
    uiState.isLoading            -> MovieBannerLoading(...)
    uiState.bannerMovie != null  -> MovieBanner(
        movie = uiState.bannerMovie!!,
        onMoreInfoClick = { onMovieClick(uiState.bannerMovie!!) },
        modifier = bannerModifier,
    )
    uiState.errorMessage != null -> MovieBannerError(...)
}
```

`bannerMovie` is computed in the UiState as `popularPage1.firstOrNull()`, so it's the same source the rail uses below.

## Step D5 — Movie card → detail navigation

Tapping any `MovieCard` runs the lambda passed down from `AppNavHost`:

[`navigation/AppNavHost.kt:35-38`](app/src/main/java/com/praropp/moviesphere/navigation/AppNavHost.kt#L35)

```kotlin
val navigateToDetail: (Movie) -> Unit = { movie ->
    currentMovieStore.selectedMovie = movie
    navController.navigate(Screen.MovieDetail.route)
}
```

`CurrentMovieStore` (a `@Singleton` in-memory holder) avoids needing a `Parcelable` movie or a nav-arg URL. The detail screen reads it via `hiltViewModel<MovieDetailViewModel>()` → `currentMovieStore.selectedMovie`.

---

# Clips (Netflix Fast-Laughs–style vertical feed)

A swipe-up TikTok-style player. Each clip is a short MP4 from the **Pexels Videos API**. As you snap to a new card, that card's `ExoPlayer` plays; the others pause.

> **Screenshot slots:** `docs/screenshots/clips.png`, `docs/screenshots/clip_overlay.png`

| Vertical feed | Like / mute overlay |
|---|---|
| ![Clips](docs/screenshots/clips.png) | ![Overlay](docs/screenshots/clip_overlay.png) |

## Step C1 — Pexels Retrofit service

[`data/remote/api/PexelsApiService.kt`](app/src/main/java/com/praropp/moviesphere/data/remote/api/PexelsApiService.kt)

```kotlin
interface PexelsApiService {
    @GET("popular")
    suspend fun getPopularVideos(
        @Query("per_page") perPage: Int = 15,
        @Query("page")     page: Int    = 1,
    ): PexelsVideoListResponseDto
}
```

Auth is via header, injected by a tiny interceptor — [`data/remote/interceptor/PexelsAuthInterceptor.kt:10-15`](app/src/main/java/com/praropp/moviesphere/data/remote/interceptor/PexelsAuthInterceptor.kt#L10):

```kotlin
override fun intercept(chain: Interceptor.Chain): Response =
    chain.proceed(
        chain.request().newBuilder()
            .addHeader("Authorization", PEXELS_API_KEY)
            .build()
    )
```

> ⚠️ The Pexels key is hard-coded for the demo. In production move it to `local.properties` + `BuildConfig` like TMDB's key. See [`app/build.gradle.kts:37-38`](app/build.gradle.kts#L37) for the pattern.

A dedicated OkHttp client for Pexels lives in [`di/NetworkModule.kt:78-91`](app/src/main/java/com/praropp/moviesphere/di/NetworkModule.kt#L78) using `@Named("pexels")` so its auth header never leaks into TMDB calls (and vice versa).

## Step C2 — Repository: filter to playable videos

[`data/repository/ClipsRepositoryImpl.kt:20-32`](app/src/main/java/com/praropp/moviesphere/data/repository/ClipsRepositoryImpl.kt#L20)

```kotlin
override suspend fun getPopularClips(page: Int, perPage: Int): Result<List<ClipVideo>> =
    withContext(ioDispatcher) {
        try {
            val response = pexelsApiService.getPopularVideos(perPage = perPage, page = page)
            val clips = response.videos
                .filter { it.videoFiles.isNotEmpty() }     // skip videos with no playable file
                .map { it.toDomain() }
            Result.Success(clips)
        } catch (e: Exception) {
            Result.Error(e.message ?: "Failed to load clips")
        }
    }
```

`it.toDomain()` (mapper file) picks the smallest "hd" file URL it can find so we don't waste bandwidth playing 4K on a phone. Domain model is intentionally tiny — [`domain/model/ClipVideo.kt`](app/src/main/java/com/praropp/moviesphere/domain/model/ClipVideo.kt):

```kotlin
data class ClipVideo(
    val id: Int,
    val thumbnailUrl: String,
    val videoUrl: String,
    val authorName: String,
    val durationSeconds: Int,
)
```

## Step C3 — Snap-scroll vertical pager

[`presentation/clips/ClipsScreen.kt:55-79`](app/src/main/java/com/praropp/moviesphere/presentation/clips/ClipsScreen.kt#L55)

```kotlin
LazyColumn(
    state         = listState,
    flingBehavior = rememberSnapFlingBehavior(listState),       // one card per swipe
    modifier      = Modifier.fillMaxSize(),
) {
    itemsIndexed(
        items = uiState.clips,
        key   = { _, clip -> clip.id },
    ) { index, clip ->
        Box(modifier = Modifier.fillParentMaxSize()) {           // each card = full screen
            ClipPlayer(
                clip     = clip,
                isActive = index == activeIndex,                 // only one plays
                isMuted  = uiState.isMuted,
            )
            ClipItemOverlay(
                clip    = clip,
                isLiked = clip.id in uiState.likedIds,
                ...
            )
        }
    }
}
```

| Mechanism | Effect |
|---|---|
| `fillParentMaxSize()` | Each item is exactly one viewport tall — that's what makes it feel like a pager rather than a list. |
| `rememberSnapFlingBehavior(listState)` | The list snaps to whole items, so a half-fling settles on the next or previous clip — not somewhere in between. |
| `activeIndex = listState.firstVisibleItemIndex` (via `derivedStateOf`) | The single "currently visible" card. Passed into `ClipPlayer.isActive`. |
| `LaunchedEffect(activeIndex) { vm.onVisibleIndexChanged(activeIndex) }` | Triggers `loadMore()` when you scroll near the end (the ViewModel guards against double-fires). |

## Step C4 — Per-card ExoPlayer

[`presentation/clips/components/ClipPlayer.kt:40-66`](app/src/main/java/com/praropp/moviesphere/presentation/clips/components/ClipPlayer.kt#L40)

```kotlin
val exoPlayer = remember {
    val loadControl = DefaultLoadControl.Builder()
        .setBufferDurationsMs(5_000, 30_000, 2_000, 5_000)             // (1)
        .build()
    ExoPlayer.Builder(context)
        .setLoadControl(loadControl)
        .build()
        .apply {
            repeatMode    = Player.REPEAT_MODE_ONE                      // (2)
            playWhenReady = false
            volume        = 0f
            setMediaItem(MediaItem.fromUri(clip.videoUrl))
            prepare()
        }
}

LaunchedEffect(isMuted)  { exoPlayer.volume = if (isMuted) 0f else 1f }
LaunchedEffect(isActive) { if (isActive) exoPlayer.play() else exoPlayer.pause() }

DisposableEffect(Unit) {
    onDispose { exoPlayer.release() }                                   // (3)
}
```

| Numbered line | Why |
|---|---|
| (1) `setBufferDurationsMs(5_000, 30_000, 2_000, 5_000)` | Custom `LoadControl` — buffers a short window because clips are 5–30 s. Defaults are tuned for hour-long playback and waste memory in a feed. |
| (2) `Player.REPEAT_MODE_ONE` | The clip loops while the user lingers, mimicking TikTok/Reels behaviour. |
| (3) `onDispose { exoPlayer.release() }` | **Critical.** Without this you'd leak a codec per scroll. The combination of `remember` + `DisposableEffect` ties the player lifecycle to the composable. |

The other half — the listener — keeps a thumbnail painted over the surface until the decoder produces the first frame, so the user never sees a black flash:

[`presentation/clips/components/ClipPlayer.kt:68-105`](app/src/main/java/com/praropp/moviesphere/presentation/clips/components/ClipPlayer.kt#L68)

```kotlin
var videoReady by remember { mutableStateOf(false) }
DisposableEffect(exoPlayer) {
    val listener = object : Player.Listener {
        override fun onRenderedFirstFrame() { videoReady = true }       // (a)
    }
    exoPlayer.addListener(listener)
    onDispose { exoPlayer.removeListener(listener) }
}

Box(modifier = modifier.fillMaxSize()) {
    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                player        = exoPlayer
                useController = false
                resizeMode    = AspectRatioFrameLayout.RESIZE_MODE_ZOOM // (b)
                ...
            }
        },
        update = { it.player = exoPlayer },
        modifier = Modifier.fillMaxSize(),
    )

    AnimatedVisibility(visible = !videoReady, exit = fadeOut()) {       // (c)
        AsyncImage(model = clip.thumbnailUrl, contentScale = ContentScale.Crop, ...)
    }
}
```

| | What |
|---|---|
| (a) | `onRenderedFirstFrame` flips the gate. Cheaper to listen for than tracking `onPlaybackStateChanged == READY`, and more accurate (READY doesn't mean a frame has actually been drawn). |
| (b) | `RESIZE_MODE_ZOOM` crops to fill the viewport, like a TikTok video. Use `FIT` if you want letterboxing. |
| (c) | Thumbnail fades out the moment the first frame appears. No black flash, no jarring pop-in. |

## Step C5 — Like / mute (UI-only state)

[`presentation/clips/ClipsViewModel.kt:76-88`](app/src/main/java/com/praropp/moviesphere/presentation/clips/ClipsViewModel.kt#L76)

```kotlin
fun toggleMute() {
    _uiState.update { it.copy(isMuted = !it.isMuted) }
}

fun toggleLike(clipId: Int) {
    _uiState.update { state ->
        val newLiked = if (clipId in state.likedIds)
            state.likedIds - clipId
        else
            state.likedIds + clipId
        state.copy(likedIds = newLiked)
    }
}
```

Mute is global (one tap silences the whole feed — every `ClipPlayer` reads `uiState.isMuted`). Likes are kept in a `Set<Int>` for O(1) lookups by `clipId in uiState.likedIds`. This is in-memory only; wiring it to Firestore is left as an exercise.

## Step C6 — Auto-paginate near the end

[`presentation/clips/ClipsViewModel.kt:69-74`](app/src/main/java/com/praropp/moviesphere/presentation/clips/ClipsViewModel.kt#L69)

```kotlin
fun onVisibleIndexChanged(index: Int) {
    val state = _uiState.value
    if (index >= state.clips.size - LOAD_MORE_THRESHOLD && !state.isLoadingMore) {
        loadMore()
    }
}
```

Fires when the user is `LOAD_MORE_THRESHOLD` (= 4) items from the end. `loadMore()` is guarded by `state.isLoadingMore` so concurrent scrolls don't flood the API.

---

## Build & run

```bash
git clone <this-repo>
cd MovieSphere
./gradlew :app:installDebug
```

Add a `local.properties` entry for `TMDB_API_KEY` and `TMDB_READ_TOKEN` if you want the movie list to populate — the player itself works without them.

Min SDK 26, target SDK 35, Kotlin 2.1.0, AGP 8.7.3.
