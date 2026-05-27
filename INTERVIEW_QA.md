# MovieSphere — Interview Q & A

A consolidated set of interview questions you should be able to answer cold after working on this codebase. Every answer is grounded in real code in this repo — file references are linkable so you can jump to the proof.

The categories follow the layers of the app:

1. [Architecture & Patterns](#1-architecture--patterns)
2. [Jetpack Compose](#2-jetpack-compose)
3. [Hilt / Dependency Injection](#3-hilt--dependency-injection)
4. [Kotlin Coroutines & Flow](#4-kotlin-coroutines--flow)
5. [Media3 ExoPlayer](#5-media3-exoplayer)
6. [Picture-in-Picture, Gestures & Player UX](#6-picture-in-picture-gestures--player-ux)
7. [Networking — Retrofit, OkHttp, Interceptors](#7-networking--retrofit-okhttp-interceptors)
8. [Room & Offline-first Caching](#8-room--offline-first-caching)
9. [WorkManager](#9-workmanager)
10. [Firebase Authentication & Encrypted Storage](#10-firebase-authentication--encrypted-storage)
11. [Navigation Compose & Shared-Element Transitions](#11-navigation-compose--shared-element-transitions)
12. [Performance, Memory & Lifecycle](#12-performance-memory--lifecycle)
13. [Testing & Quality](#13-testing--quality)
14. [Build, Gradle & Security](#14-build-gradle--security)
15. [System-design / open-ended](#15-system-design--open-ended)

---

## 1. Architecture & Patterns

### Q1.1 — Walk me through the architecture of MovieSphere.
Clean Architecture + MVVM + unidirectional data flow.

- **`domain/`** — pure Kotlin. `Movie`, `User`, `ClipVideo` models; `MovieRepository`, `AuthRepository` interfaces; `UseCase`s (e.g. `ObservePopularMoviesUseCase`). Zero Android dependencies, fully testable.
- **`data/`** — implements domain interfaces. Talks to TMDB / Pexels via Retrofit, Firebase via SDK, Room for cache, EncryptedSharedPreferences for tokens. Maps DTOs / entities → domain models with dedicated `mapper/` files.
- **`presentation/`** — Compose screens + `ViewModel`s. Each feature folder owns a `UiState`, a `ViewModel`, a `Screen`, and screen-scoped `composables/` or `components/`.
- **`di/`** — Hilt modules wiring Retrofit, OkHttp, Room, Firebase, repositories.

Data flow:
```
Compose Screen → collectAsStateWithLifecycle(uiState)
              → onEvent(...)              ┐
ViewModel ←   ────────────────────────────┘
   └─ launches coroutine
   └─ calls UseCase
        └─ Repository (interface)
            └─ RepositoryImpl  (Retrofit + Room + WorkManager)
```

### Q1.2 — Why a UseCase if it's just a one-line wrapper?
Three reasons:
1. **Keeps presentation free of repository types.** ViewModel imports `LoginUseCase`, not `AuthRepository`. Swapping implementations or adding logic (rate limiting, analytics) doesn't change the ViewModel surface.
2. **Operator `invoke()` reads like a function call** — `loginUseCase(email, password)` — which keeps testing simple (mock one lambda).
3. **Composable units of behaviour.** A future "LoginAndSyncProfileUseCase" can chain two repository calls without polluting the ViewModel.

### Q1.3 — What's `Result<T>` and why not use Kotlin's `kotlin.Result`?
[`domain/util/Result.kt`](app/src/main/java/com/praropp/moviesphere/domain/util/Result.kt) defines a sealed `Result<T>` with `Success<T>`, `Error(message)`, `Loading`. Kotlin's stdlib `Result<T>` is great for synchronous failure-as-value, but:
- It can't carry domain-specific error strings cleanly.
- It collapses all errors to `Throwable`, which is hostile across module boundaries.
- A sealed class with `Loading` lets the UI render spinners without a separate `isLoading` flag.

### Q1.4 — How is one-shot navigation handled vs persistent state?
- **State** (errors, form fields, loading): kept in `StateFlow<UiState>` and rendered every recomposition.
- **Side-effects** (navigate, show toast): emitted through a `Channel<SideEffect>` and collected in the screen with `LaunchedEffect`. A `Channel` ensures the event is consumed exactly once, so a config change doesn't accidentally re-navigate.

See [`presentation/login/LoginViewModel.kt`](app/src/main/java/com/praropp/moviesphere/presentation/login/LoginViewModel.kt) → `LoginSideEffect`.

### Q1.5 — Why is `CurrentMovieStore` a singleton rather than nav-args?
[`presentation/util/CurrentMovieStore.kt`](app/src/main/java/com/praropp/moviesphere/presentation/util/CurrentMovieStore.kt) is a `@Singleton` in-memory holder. Movies have backdrops, genres, cast snippets — serialising them as nav-args is ugly. Process death doesn't matter here because the user has to re-enter the app and pick a movie again anyway. Trade-off: it does **not** survive process death.

---

## 2. Jetpack Compose

### Q2.1 — What's the difference between `remember`, `rememberSaveable`, and `mutableStateOf`?
- `mutableStateOf` → produces an observable `MutableState<T>`. Composition reads it; writes trigger recomposition.
- `remember { ... }` → caches a value across recompositions of the same composition. Lost on config change.
- `rememberSaveable { ... }` → like `remember`, but additionally persists to the Saved-State bundle, so it survives config change and (limited) process death.

### Q2.2 — How do you collect state from a ViewModel into Compose?
```kotlin
val uiState by viewModel.uiState.collectAsStateWithLifecycle()
```
`collectAsStateWithLifecycle` (Compose-runtime-lifecycle artifact) pauses collection when the screen is stopped. Avoid `collectAsState` for hot upstream flows — it keeps collecting in the background and wastes resources.

### Q2.3 — Why is `derivedStateOf` used in the Clips screen?
[`presentation/clips/ClipsScreen.kt`](app/src/main/java/com/praropp/moviesphere/presentation/clips/ClipsScreen.kt) wraps `listState.firstVisibleItemIndex` in `derivedStateOf` so recomposition only fires when the **value changes**, not on every scroll pixel. Without it, every frame of the snap-scroll re-evaluates the `LazyColumn` content lambdas → jank.

### Q2.4 — What is `AndroidView` and when must you use it?
A bridge between Compose and the legacy View system. We use it in three places:
1. [`PlayerSurface.kt`](app/src/main/java/com/praropp/moviesphere/presentation/player/components/PlayerSurface.kt) — wrap `PlayerView`.
2. [`ClipPlayer.kt`](app/src/main/java/com/praropp/moviesphere/presentation/clips/components/ClipPlayer.kt) — wrap per-card `PlayerView`.
3. Subtitle layout positioning.

Key rules:
- `factory` runs **once**. Initial config goes here.
- `update` runs on every recomposition. Reflect state changes here.
- `onRelease` runs when the AndroidView is removed. Detach players, null out references — otherwise the surface leaks.

### Q2.5 — What's the difference between `LaunchedEffect`, `DisposableEffect`, and `SideEffect`?
- `LaunchedEffect(keys)` — runs a suspend block keyed on `keys`. Cancels and restarts when keys change. Ideal for navigation collectors, animations, one-shot fetches.
- `DisposableEffect(keys)` — like `LaunchedEffect` but for non-suspend setup/teardown pairs (window flags, system bar visibility, broadcast receivers). Must call `onDispose`.
- `SideEffect { ... }` — runs after every successful composition. Use for syncing Compose state into non-Compose objects (rare in this codebase).

### Q2.6 — How do you avoid recomposing the whole screen when one slider moves?
- Lift state as **low** as possible — only the slider composable reads it.
- Pass **lambdas, not values** to children that don't read the state (`onValueChange: (Float) -> Unit`).
- Mark stable data classes with `@Immutable` / `@Stable` when the compiler can't infer.
- Use `key(id)` inside `LazyColumn` to keep item identity across data swaps.

### Q2.7 — What is recomposition skipping and what breaks it?
Compose skips a composable's recomposition if all its inputs are **equal** to the previous values *and* the types are **stable**. Things that break it:
- Passing a `List<T>` constructed inline (`listOf(...)`) — new identity every call.
- Lambdas that capture mutable state without `remember`.
- Unstable types (any non-final class without `@Stable`).

We define `UiState` data classes with `val` + primitive / immutable fields specifically so Compose can skip them.

### Q2.8 — How does the Netflix progress bar work?
[`components/NetflixProgressBar.kt`](app/src/main/java/com/praropp/moviesphere/presentation/player/components/NetflixProgressBar.kt) is a `Canvas` that draws three layers: the full track, the buffered region (from `player.bufferedPosition`), the progress region. Yellow ad cue dots are drawn from `uiState.adCuePointsMs`, projected to x-coordinates via `(cueMs / durationMs) * width`. Touch input uses `pointerInput { detectHorizontalDragGestures }` to compute a fractional seek position.

---

## 3. Hilt / Dependency Injection

### Q3.1 — Why Hilt over manual DI / pure Dagger / Koin?
- **Compile-time safety** (vs Koin) — missing bindings fail the build, not at runtime.
- **Boilerplate-free** vs raw Dagger (no manual `@Component`, `@Subcomponent`, `@Module includes` graph).
- First-party from Google → predictable Jetpack integration (`@HiltViewModel`, `@HiltAndroidApp`, Hilt + Compose, Hilt + WorkManager via `HiltWorker`).

### Q3.2 — What's the lifetime of `@Singleton`, `@ViewModelScoped`, `@ActivityRetainedScoped`?
- `@Singleton` → tied to `SingletonComponent`, lives for the app process. Used for `OkHttpClient`, `Retrofit`, `Database`, `AuthPreferences`.
- `@ActivityRetainedScoped` → survives configuration changes but dies with the Activity. Backing scope for ViewModels.
- `@ViewModelScoped` → one instance per ViewModel.

### Q3.3 — How is `FirebaseAuth` provided?
[`di/FirebaseModule.kt`](app/src/main/java/com/praropp/moviesphere/di/FirebaseModule.kt):
```kotlin
@Module @InstallIn(SingletonComponent::class)
object FirebaseModule {
  @Provides @Singleton fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()
}
```
Any `@Inject constructor(private val firebaseAuth: FirebaseAuth)` gets the singleton.

### Q3.4 — Why two named OkHttp clients?
TMDB and Pexels need different auth headers. Mixing them in one client would leak headers across hosts. [`di/NetworkModule.kt`](app/src/main/java/com/praropp/moviesphere/di/NetworkModule.kt) declares two `@Named("tmdb")` and `@Named("pexels")` clients, each with its own interceptor.

### Q3.5 — How does Hilt inject a `WorkManager` worker?
With `@HiltWorker` + `@AssistedInject`, the worker constructor takes `@Assisted Context` and `@Assisted WorkerParameters` plus any normal `@Inject` deps. Hilt generates a factory; the Application's `Configuration.Provider` returns a `HiltWorkerFactory`. See [`data/work/HomeListsSyncWorker.kt`](app/src/main/java/com/praropp/moviesphere/data/work/HomeListsSyncWorker.kt).

### Q3.6 — Difference between `@Provides` and `@Binds`?
- `@Provides` — you write the factory body. Good for third-party types you can't annotate.
- `@Binds` — abstract method, Hilt generates the factory. Use for *interface → implementation* bindings (cheaper bytecode). Example: `@Binds abstract fun bindMovieRepository(impl: MovieRepositoryImpl): MovieRepository`.

---

## 4. Kotlin Coroutines & Flow

### Q4.1 — Where do coroutines live in a ViewModel and why?
`viewModelScope` — cancelled automatically when the ViewModel is cleared. Never launch from `GlobalScope` in a ViewModel: it leaks and survives screen closure.

### Q4.2 — `Flow` vs `StateFlow` vs `SharedFlow`?
- **`Flow<T>`** — cold. Each collector triggers a new producer run.
- **`StateFlow<T>`** — hot, conflated, always has a value. UI state holder.
- **`SharedFlow<T>`** — hot, configurable replay/buffer. Good for events with multiple subscribers.

We use `StateFlow` for UiState, `Channel` for one-shot side effects, and `Flow` for Room queries.

### Q4.3 — How does Room expose live data via `Flow`?
A DAO method that returns `Flow<List<MovieEntity>>` (no suspend) re-emits whenever the underlying tables change. Room's invalidation tracker hooks into SQLite update triggers and republishes. The Repository maps `MovieEntity → Movie` and the ViewModel collects.

### Q4.4 — What dispatcher should DB / network calls use?
`Dispatchers.IO` — backed by a 64-thread (or `max(64, cores)`) pool tuned for blocking I/O. We inject it as `@IoDispatcher` so tests can substitute `UnconfinedTestDispatcher`.

### Q4.5 — `withContext(ioDispatcher)` vs `flowOn(ioDispatcher)`?
- `withContext` switches dispatchers for a single suspend block.
- `flowOn` changes the upstream dispatcher of a Flow. **It does not change the downstream collector's context.**

A Flow that calls Retrofit inside `flow { ... }` needs `.flowOn(Dispatchers.IO)` to avoid blocking the main thread.

### Q4.6 — How do you collect a Flow safely from Compose?
```kotlin
val state by viewModel.uiState.collectAsStateWithLifecycle()
```
Or imperatively:
```kotlin
LaunchedEffect(Unit) {
  viewModel.events.flowWithLifecycle(lifecycleOwner.lifecycle).collect { ... }
}
```
Why `flowWithLifecycle`: stops collection in `STOPPED` state, avoids work while the user isn't looking at the screen.

### Q4.7 — What's structured concurrency?
A coroutine's lifetime is bounded by its `CoroutineScope`. Cancelling the scope cancels children. Exceptions in any child cancel siblings (with `SupervisorJob`, only the failing child dies). This is what makes `viewModelScope` safe.

### Q4.8 — Show me where structured concurrency matters in this app.
[`data/work/HomeListsSyncWorker.kt`](app/src/main/java/com/praropp/moviesphere/data/work/HomeListsSyncWorker.kt):
```kotlin
val results = listOf(
  async { movieRepository.refreshPopularMovies() },
  async { movieRepository.refreshUpcomingMovies() },
  async { movieRepository.refreshTopRatedMovies() },
).awaitAll()
```
All three run in parallel under the worker's `coroutineScope`. If one fails, by default the others stop (cancellation propagates upward). The worker reports failure for retry.

---

## 5. Media3 ExoPlayer

### Q5.1 — Why Media3 ExoPlayer over MediaPlayer?
- HLS / DASH / SmoothStreaming support out of the box.
- Adaptive bitrate switching.
- DRM (Widevine).
- Custom track selection.
- Open-source, debuggable.
- `MediaPlayer` doesn't support HLS reliably and has no track selection API.

### Q5.2 — Walk me through how a movie URL becomes a video on screen.
1. **`MediaItem.Builder().setUri(HLS_URL).build()`** — the "what".
2. **`player.setMediaItem(mediaItem)`** — queue it.
3. **`player.prepare()`** — manifest fetch (HLS `.m3u8`), track discovery, ad request.
4. **`DefaultMediaSourceFactory`** decides the right `MediaSource` based on the content type. Combined with `setLocalAdInsertionComponents`, it consults `ImaAdsLoader` to splice ads.
5. **`PlayerView`** attaches to the surface; ExoPlayer pushes decoded frames to it.
6. **`Player.Listener`** fires `onPlaybackStateChanged`, `onTracksChanged`, `onRenderedFirstFrame`, etc. — the ViewModel translates them into immutable `VideoPlayerUiState`.

### Q5.3 — Why is `ExoPlayer` owned by the ViewModel, not the screen?
Configuration change → screen recreates. If the screen owned the player, every rotation would tear down playback and re-prepare from scratch. The ViewModel survives config change, so the player keeps decoding through rotations.

### Q5.4 — What does `useController = false` do and why?
`PlayerView` ships with its own legacy View-based controls. Setting `false` disables them. We draw all controls in Compose for consistent styling. Without it you'd get two stacked seek bars.

### Q5.5 — What are `RESIZE_MODE_FIT` / `_ZOOM` / `_FILL`?
- `FIT` — preserve aspect ratio, letterbox/pillarbox to fill.
- `ZOOM` — fill the view, crop the video. Used in Clips for the TikTok look.
- `FILL` — stretch to fill, ignoring aspect ratio (almost always wrong).

### Q5.6 — How does track selection work?
[`VideoPlayerViewModel.kt`](app/src/main/java/com/praropp/moviesphere/presentation/player/VideoPlayerViewModel.kt) keeps a reference to a `DefaultTrackSelector`. To pick a quality / audio / subtitle:
```kotlin
player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
  .clearOverridesOfType(trackType)
  .addOverride(TrackSelectionOverride(group, trackIndex))
  .setTrackTypeDisabled(trackType, false)
  .build()
```
`TrackSelectionOverride` is the **public, future-proof** way to override; don't reach into `DefaultTrackSelector.Parameters` builders directly because those are implementation details.

### Q5.7 — Why are subtitles disabled by default in this app?
HLS streams often ship with `SELECTION_FLAG_DEFAULT` / `FORCED` text tracks that auto-enable. Most users don't want forced captions. We set:
```kotlin
.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
.setSelectUndeterminedTextLanguage(false)
.setIgnoredTextSelectionFlags(SELECTION_FLAG_DEFAULT or AUTOSELECT or FORCED)
```
When the user picks a subtitle from the sheet, we re-enable text and pin that group/index.

### Q5.8 — How does VMAP ad insertion work?
1. Pull `media3-exoplayer-ima`.
2. Build `ImaAdsLoader`.
3. `MediaSourceFactory.setLocalAdInsertionComponents({ _ -> adsLoader }, adViewProvider)`.
4. `MediaItem.AdsConfiguration.Builder(vmapUri)` on the `MediaItem`.
5. `PlayerView.adViewGroup` is handed to `adViewProvider` so IMA can draw "Skip Ad" / "Learn More".

ExoPlayer calls IMA for the VMAP; IMA parses VAST creatives and tells the player when to splice. `onTimelineChanged` exposes cue points → we render yellow dots on the seekbar.

### Q5.9 — How do you implement double-tap to skip ±10 s?
- `Player.Builder.setSeekBackIncrementMs(10_000L)` / `setSeekForwardIncrementMs(10_000L)` so `player.seekBack()` / `seekForward()` use 10 s.
- Compose gesture layer uses `detectTapGestures(onDoubleTap = { offset -> ... })`. If `offset.x < size.width / 2` it's a left double-tap → `seekBack`, else `seekForward`.
- A `SkipRippleIndicator` runs a 600 ms animation overlay for visual feedback.

### Q5.10 — The single most common ExoPlayer memory leak?
Forgetting `player.release()` in `onCleared()` / `onDispose`. Codec, decoder threads, network sockets, and the BufferPool all leak. Always:
```kotlin
override fun onCleared() {
  player.removeListener(listener)
  adsLoader.setPlayer(null)
  adsLoader.release()
  player.release()
}
```

### Q5.11 — In the Clips feed, every card has its own ExoPlayer. Doesn't that explode memory?
Mitigations:
- A short `LoadControl` buffer (`setBufferDurationsMs(5_000, 30_000, 2_000, 5_000)`) appropriate for 5-30 s clips, not hour-long playback.
- `DisposableEffect(onDispose = { exoPlayer.release() })` ties player lifetime to the card's composition, so off-screen items release their player when LazyColumn recycles them.
- Only the active index calls `play()`; others stay paused.

A future optimisation is a 3-player pool (`prev`, `current`, `next`) with media items swapped on scroll, but for typical clip-list lengths the per-card approach is fine.

---

## 6. Picture-in-Picture, Gestures & Player UX

### Q6.1 — How is PiP enabled?
1. Manifest: `<activity ... android:supportsPictureInPicture="true" />`.
2. Call `activity.enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build())`.
3. Override `onPictureInPictureModeChanged(isInPip, newConfig)` in the Activity to update global `PipState`.
4. The ViewModel observes `pipState.isInPip` and hides overlays when shrunk.

### Q6.2 — How are brightness and volume swipes implemented?
[`components/PlayerGestureLayer.kt`](app/src/main/java/com/praropp/moviesphere/presentation/player/components/PlayerGestureLayer.kt) uses `detectVerticalDragGestures`. The delta is normalised: `-dragAmount / size.height.toFloat()`. That fraction is applied to either:
- `WindowManager.LayoutParams.screenBrightness` (left half) — clamped 0..1.
- `AudioManager.setStreamVolume(STREAM_MUSIC, ...)` (right half) — clamped 0..max.

Normalising to a fraction of screen height keeps the swipe-distance-to-effect ratio consistent across phones.

### Q6.3 — Why `FLAG_SECURE`?
Blocks screenshots / screen recording / mirroring of the player. Standard DRM hygiene — users on free trials can't trivially capture content.

### Q6.4 — How are immersive system bars achieved?
```kotlin
WindowInsetsControllerCompat(window, decorView).apply {
  hide(WindowInsetsCompat.Type.systemBars())
  systemBarsBehavior = BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
}
```
On dispose, we restore `show(systemBars())` so backing out of the player returns the app to normal.

### Q6.5 — How does landscape lock survive a user rotating their phone?
`activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE`. `SENSOR_LANDSCAPE` lets the device flip between left and right landscape but never goes portrait. On dispose we restore the previous value.

---

## 7. Networking — Retrofit, OkHttp, Interceptors

### Q7.1 — Why Retrofit + OkHttp instead of Ktor or raw HttpURLConnection?
- Retrofit's typed interfaces (`@GET("popular") suspend fun ...`) eliminate boilerplate.
- OkHttp has best-in-class connection pooling, HTTP/2, cache, interceptors.
- Coroutine support is built in (suspend functions).
- Largest ecosystem of interceptor / adapter libraries.

### Q7.2 — How do you add an auth header?
A custom `Interceptor`:
```kotlin
override fun intercept(chain: Interceptor.Chain): Response =
  chain.proceed(
    chain.request().newBuilder()
      .addHeader("Authorization", PEXELS_API_KEY)
      .build()
  )
```
See [`data/remote/interceptor/PexelsAuthInterceptor.kt`](app/src/main/java/com/praropp/moviesphere/data/remote/interceptor/PexelsAuthInterceptor.kt).

### Q7.3 — Application interceptor vs Network interceptor?
- **Application** (`addInterceptor`) — runs once per request, sees the original request, doesn't see redirects/retries.
- **Network** (`addNetworkInterceptor`) — runs for every network hop, sees redirects, doesn't run for cache hits.

Auth → Application. Compression / cache observation → Network.

### Q7.4 — How do you handle JSON parsing?
Retrofit + Moshi (or Kotlin Serialisation). DTOs are annotated:
```kotlin
@Serializable
data class MovieDto(@SerialName("poster_path") val posterPath: String?, ...)
```
We map DTO → domain in a dedicated `mapper/` file to keep `data` types out of `domain`.

### Q7.5 — What happens on network failure?
Retrofit throws `IOException` or `HttpException`. The Repository catches and returns `Result.Error(message)`. The ViewModel surfaces `state.error`. Room-cached data continues to display (offline-first).

---

## 8. Room & Offline-first Caching

### Q8.1 — What's the offline-first pattern in MovieSphere?
The ViewModel observes a **`Flow<List<Movie>>` from Room**. The Repository kicks off a network refresh in parallel; when the refresh writes new rows into Room, the Flow re-emits and the UI repaints. The user sees cached data instantly and the fresh data the moment it lands.

### Q8.2 — Show me a DAO method that demonstrates this.
```kotlin
@Query("SELECT * FROM movies WHERE listType = :listType ORDER BY rank ASC")
fun observeMovies(listType: String): Flow<List<MovieEntity>>
```
Note the **`fun`** (not `suspend`) — Room treats it as a hot observation.

### Q8.3 — Why a `listType` column?
Same row could appear in Popular, Top Rated, and Upcoming. Rather than three tables, we tag rows by list-type so a single SQLite table holds them all and queries are simple.

### Q8.4 — How do you avoid stale data after a refresh?
The refresh runs inside a transaction:
```kotlin
@Transaction
suspend fun replacePopular(rows: List<MovieEntity>) {
  deleteByListType("popular")
  insertAll(rows)
}
```
Single transaction → no half-state visible to the observing Flow.

### Q8.5 — Why TypeConverters?
SQLite types are limited (TEXT, INTEGER, REAL, BLOB). For `List<String>` (genres) we register a converter that serialises with a delimiter or JSON. Without a converter Room refuses to compile.

### Q8.6 — Migrations — how would you ship a new column?
Bump `version`, write a `Migration(oldVersion, newVersion)`:
```kotlin
val MIGRATION_1_2 = object : Migration(1, 2) {
  override fun migrate(db: SupportSQLiteDatabase) {
    db.execSQL("ALTER TABLE movies ADD COLUMN runtime INTEGER NOT NULL DEFAULT 0")
  }
}
```
Pass it to `Room.databaseBuilder(...).addMigrations(MIGRATION_1_2)`. Never use `fallbackToDestructiveMigration` in production.

---

## 9. WorkManager

### Q9.1 — What is WorkManager and why use it for sync?
A Jetpack scheduling library that handles deferred, guaranteed background work — survives process death, reboot, network changes. Backed by JobScheduler / AlarmManager depending on API level. Use it for **deferrable** work like content sync, log uploads, large downloads.

### Q9.2 — Periodic vs OneTime work?
- **`PeriodicWorkRequest`** — minimum 15 min interval, no exact timing guarantee. Used for `HomeListsSyncWorker` (every 6 h).
- **`OneTimeWorkRequest`** — fires once. Used for `DownloadVideoWorker`.

### Q9.3 — `ExistingPeriodicWorkPolicy.KEEP` vs `REPLACE` vs `UPDATE`?
- **KEEP** — if work with the same unique name exists, leave it alone. Used at app start so re-launches don't reset the schedule.
- **REPLACE** — cancel and replace.
- **UPDATE** — keep the work item's identity but apply new constraints.

### Q9.4 — Constraints?
```kotlin
Constraints.Builder()
  .setRequiredNetworkType(NetworkType.CONNECTED)
  .setRequiresBatteryNotLow(true)
  .build()
```
Don't sync on low battery; don't sync without network. WorkManager defers until constraints are met.

### Q9.5 — How does WorkManager handle failure?
Worker returns `Result.success()`, `failure()`, or `retry()`. On `retry()` it's re-queued with exponential backoff (`setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)`).

### Q9.6 — Why `HiltWorker` + `WorkerFactory`?
Vanilla workers can't have constructor injection. `@HiltWorker` + `@AssistedInject` lets Hilt generate a factory, and the Application supplies a `HiltWorkerFactory` via `Configuration.Provider`. Workers get their dependencies cleanly.

---

## 10. Firebase Authentication & Encrypted Storage

### Q10.1 — Walk through the login flow.
1. User taps Sign In → `LoginViewModel.handleLogin()`.
2. ViewModel validates fields, sets `isLoading = true`.
3. Calls `loginUseCase(email, password)`.
4. UseCase calls `authRepository.login(email, password)`.
5. Repository calls `firebaseAuth.signInWithEmailAndPassword(...).await()`.
6. On success: fetch JWT (`getIdToken(false).await()`), save uid/email/token via `AuthPreferences` (EncryptedSharedPreferences), return `Result.Success(user)`.
7. ViewModel sends `LoginSideEffect.NavigateToProfile` over a `Channel`.
8. Screen's `LaunchedEffect` collects the channel and calls `navController.navigate(Screen.Profile.route)`.

### Q10.2 — Why `.await()` and where does it come from?
`kotlinx-coroutines-play-services` extension turns `Task<T>` into a suspend function. Replaces callback hell. Errors thrown by Firebase are caught with normal `try / catch`.

### Q10.3 — How is the auth token kept secure?
`EncryptedSharedPreferences` with `AES256_SIV` for keys and `AES256_GCM` for values. Master key is stored in the Android Keystore — hardware-backed on most modern devices. If the phone is rooted and `/data/data/.../moviesphere_auth.xml` is pulled, the attacker gets only ciphertext.

### Q10.4 — Auto-login on next launch — how?
`MainViewModel` reads `authPreferences.isLoggedIn()` (token present?). The `AppNavHost` picks `Screen.Profile.route` vs `Screen.Login.route` as the start destination.

### Q10.5 — How would you sign out?
`firebaseAuth.signOut()` plus `authPreferences.clear()` (delete uid/email/token). Navigate back to login with `popUpTo(...) { inclusive = true }` so back doesn't return to logged-in screens.

### Q10.6 — What's a `FirebaseAuthInvalidCredentialsException`?
Thrown for wrong password / malformed email. We catch it specifically to surface a clear user-facing message rather than the raw exception string.

---

## 11. Navigation Compose & Shared-Element Transitions

### Q11.1 — Why Compose Navigation over Fragment-based nav?
- All-Compose: no FragmentManager.
- Type-safe routes (since Nav 2.8 with `KotlinSerialization`).
- Single source of truth: `NavController` holds the back stack.
- Easier deep-linking (`navDeepLink`).

### Q11.2 — How is `MovieDetailScreen` reached?
[`navigation/AppNavHost.kt`](app/src/main/java/com/praropp/moviesphere/navigation/AppNavHost.kt):
```kotlin
val navigateToDetail: (Movie) -> Unit = { movie ->
  currentMovieStore.selectedMovie = movie
  navController.navigate(Screen.MovieDetail.route)
}
```
The route has no movie-id param because the store holds the selection. Cheaper than serialising a Movie to args.

### Q11.3 — How do shared-element transitions work in Compose?
With `SharedTransitionLayout` + `Modifier.sharedBounds("key_$id", animatedVisibilityScope = ...)`:
1. Wrap the nav graph in `SharedTransitionLayout`.
2. `MovieCard` declares `sharedBounds("movie_$id")`.
3. `DetailBackdrop` declares the same key.
4. Compose interpolates bounds + alpha between the two.

See [`presentation/util/SharedTransitionLocals.kt`](app/src/main/java/com/praropp/moviesphere/presentation/util/SharedTransitionLocals.kt).

### Q11.4 — How do you handle deep links?
Add a `navDeepLink { uriPattern = "https://moviesphere.app/movie/{id}" }` to the `composable(...)` builder. Android intent filters in the manifest route matching URLs into the app.

---

## 12. Performance, Memory & Lifecycle

### Q12.1 — How do you profile a slow Compose screen?
- Android Studio Profiler → CPU recording, look at recompositions.
- Compose Layout Inspector → recomposition counts per composable.
- `androidx.compose.runtime.tracing` annotations.
- Add `Modifier.composed { ... }` carefully (it's not free).

### Q12.2 — Common memory leaks in Android?
- `Context` held in singletons (use `applicationContext`).
- Static / companion-object references to Views.
- Unregistered listeners (sensor, location, BroadcastReceiver, Player.Listener).
- Inner non-static classes holding outer references (`Handler`, `AsyncTask` of yore).
- ExoPlayer not released.

We mitigate with: ViewModel ownership of the player, `DisposableEffect(onDispose = release)`, `onCleared()` cleanup.

### Q12.3 — `weakReference` — when?
Rarely. Better to fix lifecycle. Acceptable for caches where the GC reclaiming is OK (`WeakHashMap`-style).

### Q12.4 — What's `viewModelScope`'s underlying `Job`?
A `SupervisorJob` with `Dispatchers.Main.immediate`. Cancelled in `onCleared()`. Children that fail don't cancel siblings.

### Q12.5 — How would you debug a janky scroll in the Dashboard?
1. Confirm `key()` is set in `LazyRow / LazyColumn`.
2. Profile recompositions on `MovieCard`.
3. Check image loading — Coil's `placeholder` should not cause layout shift.
4. Make sure `Movie` is a `@Stable` / `@Immutable` data class.
5. Look at allocation rate in Profiler. Excessive lambdas often indicate missing `remember`.

---

## 13. Testing & Quality

### Q13.1 — How would you unit-test `LoginViewModel`?
- Mock `LoginUseCase` (returns predetermined `Result`).
- `runTest { }` with `StandardTestDispatcher`.
- Set `Dispatchers.Main` to a test dispatcher in `@Before`.
- Drive the VM via `onEvent(LoginUiEvent.Submit)`, advance the dispatcher, assert `uiState.value`.

### Q13.2 — How would you test a Flow?
Turbine:
```kotlin
viewModel.uiState.test {
  awaitItem() // initial
  viewModel.onEvent(LoginUiEvent.Submit)
  awaitItem().isLoading shouldBe true
  awaitItem().error shouldBe "..."
}
```

### Q13.3 — How would you test the player?
- Robolectric for Activity / orientation logic.
- Fake `ExoPlayer` (interface-extract). Verify `prepare()`, `setMediaItem(...)`, listener registration.
- Espresso for end-to-end PiP.

### Q13.4 — How would you test repositories that mix Room + Retrofit?
- Room: in-memory DB (`Room.inMemoryDatabaseBuilder`).
- Retrofit: `MockWebServer` enqueuing canned JSON.
- Run `runTest`, assert that the Flow first emits the cache, then the refreshed value.

### Q13.5 — UI tests for Compose?
`androidx.compose.ui.test.junit4.createAndroidComposeRule<MainActivity>()`. Use `onNodeWithText`, `assertIsDisplayed`, `performClick`. Hilt's `@HiltAndroidTest` swaps in test modules.

---

## 14. Build, Gradle & Security

### Q14.1 — Where are API keys stored?
`local.properties` (gitignored). Surfaced via `BuildConfig`:
```kotlin
buildConfigField("String", "TMDB_API_KEY", "\"${localProperties["TMDB_API_KEY"]}\"")
```
See [`app/build.gradle.kts`](app/build.gradle.kts) around line 37. Pexels key is currently hard-coded for the demo — flagged in the README as a "move to BuildConfig" todo.

### Q14.2 — Version catalogs?
`gradle/libs.versions.toml` centralises versions and dependencies. Bundles (e.g. `bundles.media3`) group related artifacts so a single `implementation(libs.bundles.media3)` pulls everything in.

### Q14.3 — Min SDK / Target SDK?
Min 26 (Android 8.0) — covers PiP API, modern WorkManager, `AdaptiveIconDrawable`. Target 35 (Android 15) — required by Play Store policy and unlocks predictive back, edge-to-edge defaults.

### Q14.4 — Why Kotlin 2.1.0 and what changed?
Stable K2 compiler (faster builds, better inference, smoother Compose plugin), preview of context parameters, KMP improvements. The Compose plugin must match.

### Q14.5 — R8 vs ProGuard?
R8 is Google's replacement: shrinker + obfuscator + optimiser. Default since AGP 3.4. Enable in release builds with `isMinifyEnabled = true`. Keep rules go in `proguard-rules.pro`.

### Q14.6 — What needs ProGuard keep rules in this project?
- Moshi / Kotlin Serialisation adapters that use reflection on data classes.
- Reflection-based reflection: Retrofit's `KotlinSerializationConverterFactory` requires generic-type retention.
- Hilt is already handled by its plugin.

---

## 15. System-design / open-ended

### Q15.1 — How would you scale the dashboard to support millions of users?
- CDN-edge cache the `/popular`, `/top_rated`, `/upcoming` JSON so most reads never hit origin.
- Personalise on the client: fetch a base list + a per-user re-rank vector.
- Server-side pagination + cursor IDs instead of page numbers (avoids dupes when the list shifts).
- Image CDN with content-aware variants (`?w=400&q=80` for posters).
- Stale-while-revalidate on the client.

### Q15.2 — How would you implement "Continue Watching"?
- Persist `(userId, movieId, positionMs, lastUpdated)` in Firestore.
- On `Player.Listener.onPlaybackStateChanged(ENDED | IDLE)` plus every 30 s, write the current position. Debounce.
- A "Continue Watching" rail at the top of the dashboard reads the user's history, ordered by `lastUpdated`.
- On Play, `player.seekTo(savedPositionMs)`.

### Q15.3 — How would you add Chromecast?
- `media3-cast` artifact.
- `CastPlayer` wraps a Cast `RemoteMediaClient`.
- A `MediaController` abstraction lets the screen swap between `ExoPlayer` (local) and `CastPlayer` (remote) without UI rewrites.
- Cast button via `MediaRouteButton`.

### Q15.4 — How would you support DRM (Widevine)?
- `MediaItem.Builder().setDrmConfiguration(MediaItem.DrmConfiguration.Builder(C.WIDEVINE_UUID).setLicenseUri(licenseUrl).build())`.
- License URL must be HTTPS.
- For offline playback: download Widevine keys via `OfflineLicenseHelper` and store them; `MediaItem.DrmConfiguration` includes the key set ID at playback time.
- Server-side: Widevine license server (Axinom, BuyDRM, EZDRM).

### Q15.5 — How would you handle 4K HDR playback?
- Check device capability: `Display.HdrCapabilities`, `HEVCProfile.HEVCProfileMain10`.
- HLS playlists with HDR-flagged renditions.
- `Player.Builder.setVideoChangeFrameRateStrategy(...)` for matched frame rate switching on TVs.
- Surface configuration: SurfaceView preferred over TextureView (HDR + secure pipelines).

### Q15.6 — How would you handle background audio playback?
- Convert the player to a `MediaSessionService` (`media3-session`).
- The Service owns the `ExoPlayer` and a `MediaSession`.
- Activity binds to the service; the player keeps running when the activity finishes.
- Notification controls via `MediaStyleNotification`.

### Q15.7 — How would you A/B test a new player UI?
- Feature flag served from Remote Config.
- Branch in `VideoPlayerScreen` — two UI versions.
- Emit telemetry events (`session_started`, `seek`, `bitrate_changed`, `error`).
- Compare engagement metrics in the analytics dashboard.

### Q15.8 — What would you measure to know the player is "good"?
- **Startup time** — `prepare()` → `onRenderedFirstFrame`. Target P95 < 1.5 s.
- **Rebuffer rate** — buffer events per minute of playback.
- **Bitrate** — average and stability.
- **Error rate** by error code.
- **Completion rate** — % of sessions that reach end-of-content.
- **Ad fill rate** + ad start error rate.

### Q15.9 — Multi-module — would you split this app?
Yes for scale. Suggested split:
- `:core:network` — Retrofit, OkHttp, interceptors.
- `:core:database` — Room.
- `:core:ui` — design tokens, common Compose components.
- `:core:player` — ExoPlayer wrapper, gestures, controls.
- `:feature:auth`, `:feature:dashboard`, `:feature:detail`, `:feature:player`, `:feature:clips`, `:feature:downloads`.
- `:app` — wiring.

Benefits: build parallelism, enforced dependency boundaries, faster incremental builds.

### Q15.10 — How would you make this Compose-Multiplatform?
- Move `domain/` and `data/` (minus Android-only bits) to a `:shared` KMP module.
- Replace Hilt with Koin (KMP-friendly).
- Compose Multiplatform UI for the screens that don't depend on platform APIs.
- Player layer stays platform-specific (`expect`/`actual`): ExoPlayer on Android, AVPlayer on iOS, the HTML5 video element on web.

---

## Cheatsheet — Things to memorise

| Concept | One-line answer |
|---|---|
| `remember` vs `rememberSaveable` | Recomposition vs config change |
| `StateFlow` vs `SharedFlow` | Conflated state holder vs configurable event bus |
| `collectAsStateWithLifecycle` | Lifecycle-aware Flow collection in Compose |
| `viewModelScope` | `SupervisorJob` + `Dispatchers.Main.immediate`, cancelled in `onCleared` |
| `TrackSelectionOverride` | Public way to override Media3 track choice |
| `MediaItem.AdsConfiguration` | Hooks a VMAP tag into a media item |
| `ImaAdsLoader` | Bridge to Google IMA SDK |
| `EncryptedSharedPreferences` | AES-256-GCM values, master key in Keystore |
| `@HiltWorker` + `@AssistedInject` | Hilt-injected WorkManager workers |
| `Room` `Flow` | Hot, re-emits on table change |
| `ExistingPeriodicWorkPolicy.KEEP` | Don't replace existing scheduled work |
| `RESIZE_MODE_FIT/ZOOM/FILL` | Letterbox / crop-fill / stretch |
| `FLAG_SECURE` | Block screenshots & recording |
| PiP entry | `enterPictureInPictureMode(PictureInPictureParams)` |
| `await()` on `Task<T>` | From `kotlinx-coroutines-play-services` |
| Offline-first | Observe Room, refresh in parallel, Flow re-emits |

---

If a question here doesn't have a clear answer in the codebase, treat it as a TODO and either:
1. Add the missing implementation, then update this doc.
2. Or write the answer as "how I'd build it", clearly flagged as design intent.
