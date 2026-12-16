<div align="center">

# 🎬 MovieSphere

### A Netflix-inspired streaming app for Android

Built with **Jetpack Compose**, **Clean Architecture** and **Media3 ExoPlayer** — featuring HLS streaming, ad insertion, a vertical short-video feed, offline-first content and secure authentication.

![Kotlin](https://img.shields.io/badge/Kotlin-2.1.0-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-UI-4285F4?logo=jetpackcompose&logoColor=white)
![Media3](https://img.shields.io/badge/Media3%20ExoPlayer-1.5.1-E50914)
![Hilt](https://img.shields.io/badge/DI-Hilt-34A853)
![Firebase](https://img.shields.io/badge/Firebase-Auth%20%7C%20Firestore-FFCA28?logo=firebase&logoColor=black)
![Min SDK](https://img.shields.io/badge/Min%20SDK-26-3DDC84?logo=android&logoColor=white)
![Status](https://img.shields.io/badge/Status-Active%20Development-orange)

</div>

---

## 📌 Overview

MovieSphere recreates the full experience of a modern OTT streaming app — sign-in, profile selection, a content-rich home screen, movie details and a full-featured video player. It also includes a vertical short-clips feed similar to Reels or Shorts.

The project is built the way a production app is built: layered Clean Architecture, unidirectional data flow, offline-first caching, background sync, and security measures such as encrypted token storage and screen-capture protection during playback.

> **Project status:** about 70% of the planned flow is complete. Authentication, profiles, home, details, the video player and the clips feed work end to end. Search, offline downloads and personalisation are in progress — see the [Roadmap](#-roadmap).

---

## 📱 Screenshots

| Profile Picker | Home | Content Rails | Movie Detail |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/profile.jpg" width="200" alt="Who's watching profile picker"/> | <img src="docs/screenshots/dashboard.jpg" width="200" alt="Home screen with hero banner"/> | <img src="docs/screenshots/dashboard_rails.jpg" width="200" alt="Popular, Upcoming and Top Rated rails"/> | <img src="docs/screenshots/detail.jpg" width="200" alt="Movie detail screen"/> |
| "Who's watching?" with a cycling movie backdrop | Hero banner with Play and More Info | Popular, Upcoming and Top Rated rails | Cast, audio/subtitle languages and "More Like This" |

> 📸 Screenshots of the player, track selector, gestures, Picture-in-Picture, ad markers, login/sign-up and Clips feed are coming soon.

<!-- Tip: add a short demo GIF here, e.g. <img src="docs/screenshots/demo.gif" width="260"/> -->

---

## ✨ Key Features

### 🔐 Authentication & Session
- Email and password sign-up and login with **Firebase Authentication**
- Session token stored in **EncryptedSharedPreferences** (AES-256-GCM, key kept in the Android Keystore)
- Automatic sign-in on relaunch — returning users go straight to profile selection

### 👤 Profiles
- Netflix-style **"Who's watching?"** avatar picker
- Animated backdrop that crossfades through popular movies every 10 seconds
- Profile name created from the signed-in account

### 🏠 Home
- Hero banner with **Play** and **More Info** actions
- **Popular, Upcoming and Top Rated** horizontal rails
- **Offline-first** — content appears instantly from the Room cache, then refreshes from the network
- Background sync every 6 hours with **WorkManager** (only when online and battery is not low)
- Infinite scroll with **duplicate-safe pagination**
- Bottom navigation: Home · Clips · Search · Profile

### 🎞️ Movie Detail
- Backdrop, synopsis, genres and rating
- Cast row, audio and subtitle language chips, and "More Like This" recommendations
- **Shared-element transition** from the movie card to the detail backdrop

### ▶️ Video Player (Media3 ExoPlayer)
- **Adaptive HLS streaming** with multiple video qualities, audio tracks and subtitles
- **Ad insertion** with Google IMA (VMAP) — pre-roll, mid-roll and post-roll
- Custom seek bar showing buffered progress and **ad break markers**
- Bottom sheets to change **quality, audio, subtitles and playback speed** (0.5x – 2x)
- Gestures: tap to show or hide controls, **double-tap to skip ±10 s**, swipe up/down for **brightness** (left side) and **volume** (right side)
- **Picture-in-Picture**, immersive full-screen and landscape lock
- **Screen-capture protection** using `FLAG_SECURE`

### 📲 Clips (Short-Video Feed)
- Full-screen vertical feed with snap scrolling, powered by the **Pexels API**
- Only the visible clip plays, and clips loop automatically
- Thumbnail placeholder until the first video frame is ready — **no black flash**
- Global mute, likes, and automatic loading of more clips near the end of the feed

---

## 🛠 Tech Stack

| Category | Technologies |
|---|---|
| **Language** | Kotlin 2.1.0 |
| **UI** | Jetpack Compose (BOM 2024.12.01), Navigation Compose, Compose animations, shared-element transitions |
| **Architecture** | Clean Architecture (Presentation · Domain · Data), MVVM, Unidirectional Data Flow |
| **Dependency Injection** | Hilt |
| **Async** | Kotlin Coroutines, Flow, StateFlow, Channels |
| **Video** | Media3 ExoPlayer 1.5.1 — HLS, IMA ads, OkHttp data source, PlayerView |
| **Networking** | Retrofit 2.11, OkHttp 4.12, Moshi |
| **Local Storage** | Room 2.6.1, DataStore, EncryptedSharedPreferences |
| **Background Work** | WorkManager 2.10 |
| **Backend** | Firebase Authentication, Cloud Firestore |
| **Image Loading** | Coil 2.7 |
| **APIs** | TMDB (movies), Pexels (short videos) |
| **Build** | Gradle Kotlin DSL, Version Catalog, KSP · AGP 8.7.3 · Min SDK 26 · Target SDK 35 |

---

## 🏗 Architecture

MovieSphere follows **Clean Architecture** with three layers. Dependencies point inward: the UI depends on the domain layer, and the domain layer has no dependency on Android, Firebase or any network library.

```mermaid
flowchart TB
    subgraph P["Presentation"]
        UI["Compose Screens"] -->|UiEvent| VM["ViewModels"]
        VM -->|UiState via StateFlow| UI
        VM -->|One-shot SideEffect| NAV["Navigation"]
    end

    subgraph D["Domain - pure Kotlin"]
        UC["Use Cases"] --> RI["Repository Interfaces"]
        M["Domain Models"]
    end

    subgraph DA["Data"]
        REPO["Repository Implementations"]
        ROOM[("Room Cache")]
        API["Retrofit: TMDB / Pexels"]
        FB["Firebase Auth / Firestore"]
        SEC["Encrypted Preferences"]
        WM["WorkManager Sync"]
    end

    VM --> UC
    RI -. implemented by .-> REPO
    REPO --> ROOM
    REPO --> API
    REPO --> FB
    REPO --> SEC
    WM --> REPO
```

**How data moves through the app**

1. A screen sends a `UiEvent` to its ViewModel.
2. The ViewModel calls a single-purpose **use case**.
3. The repository reads from **Room (single source of truth)** and refreshes from the network in parallel.
4. Room emits the updated data through a `Flow`.
5. The ViewModel publishes a new immutable `UiState`, and Compose re-renders.
6. Navigation and other one-time actions go through a `Channel`, so they never repeat after a screen rotation.

---

## 💡 Engineering Highlights

| Area | Implementation | Why it matters |
|---|---|---|
| **Player lifecycle** | ExoPlayer is owned by the ViewModel; the player, listener and IMA ads loader are released in `onCleared()` | Playback survives rotation with no codec or memory leaks |
| **Custom player UI** | Default controller disabled; all controls built in Compose on top of `PlayerView` | Full control over design, gestures and ad markers |
| **Track selection** | Quality, audio and subtitle switching with `TrackSelectionOverride`; subtitles off by default, ignoring forced flags | Uses the public, future-proof Media3 API and avoids unwanted captions |
| **Offline-first home** | Room as the single source of truth; UI observes `Flow`; WorkManager refreshes every 6 hours with network and battery constraints | Instant content, works offline, battery-friendly |
| **Pagination** | New pages merged with `HashSet`-based de-duplication | TMDB lists shift between requests — no duplicate cards |
| **Short-video feed** | One player per card, only the visible card plays, small buffer window (5 – 30 s), player released on dispose | Smooth scrolling with low memory usage |
| **No black flash** | Thumbnail stays visible until `onRenderedFirstFrame()` fires | Polished, production-quality feel |
| **Security** | Keystore-backed encrypted token storage, `FLAG_SECURE` on the player, AES-256-GCM encrypted downloads with 30-day expiry *(in progress)* | Protects the user session and premium content |
| **Clean boundaries** | Firebase and API types mapped to domain models; separate OkHttp clients per API using `@Named` qualifiers | Layers stay testable, and auth headers never leak between services |

📖 For a detailed, step-by-step code walkthrough of the player, authentication, home and clips modules, see **[TECHNICAL_WALKTHROUGH.md](TECHNICAL_WALKTHROUGH.md)**.

---

## 📂 Project Structure

```
com.praropp.moviesphere
├── core/               # Theme, extensions, security, notifications, utilities
├── data/
│   ├── local/          # Room database, DAOs, entities, DataStore, encrypted preferences
│   ├── remote/         # Retrofit services (TMDB, Pexels), DTOs, interceptors
│   ├── mapper/         # DTO / entity → domain model mappers
│   ├── repository/     # Repository implementations
│   └── work/           # WorkManager workers (home sync, downloads, expiry cleanup)
├── domain/
│   ├── model/          # Pure Kotlin domain models
│   ├── repository/     # Repository contracts
│   └── usecase/        # Single-purpose use cases
├── di/                 # Hilt modules (network, database, Firebase, dispatchers, ...)
├── navigation/         # Routes, nav host and navigation graph
└── presentation/       # Compose screens + ViewModels, one package per feature
    ├── login · signup · profile · dashboard · detail
    ├── player · clips · search · downloads
    └── components      # Shared UI components
```

---

## 🚀 Getting Started

### Prerequisites
- Android Studio Ladybug or newer
- JDK 17
- An Android device or emulator running Android 8.0 (API 26) or higher

### Setup

**1. Clone the repository**
```bash
git clone https://github.com/prarooptrivedi/MovieSphere.git
cd MovieSphere
```

**2. Add your TMDB credentials** to `local.properties` (free key from [themoviedb.org](https://www.themoviedb.org/settings/api)):
```properties
TMDB_API_KEY=your_tmdb_api_key
TMDB_READ_TOKEN=your_tmdb_read_access_token
```

**3. Build and install**
```bash
./gradlew :app:installDebug
```

> **Notes**
> - The video player uses public sample streams (Apple's HLS reference stream and Google's IMA sample ads), so it works even without API keys.
> - A `google-services.json` for the demo Firebase project is included. To use your own Firebase project, enable **Email/Password** sign-in and replace `app/google-services.json` (package name: `com.praropp.moviesphere`).

---

## 🗺 Roadmap

**In progress**
- [ ] Search — query and results screen
- [ ] Encrypted offline downloads — playback from local files
- [ ] Profile and settings tab
- [ ] Multi-profile state synced with Firestore

**Planned**
- [ ] Continue Watching with saved playback position
- [ ] My List saved to Firestore
- [ ] Watch history
- [ ] Search filters and categories
- [ ] Push notifications for new releases
- [ ] Kids profile with parental controls
- [ ] Chromecast support
- [ ] Remember audio and subtitle preferences across sessions
- [ ] Unit tests for ViewModels and repositories (JUnit, MockK, Turbine)
- [ ] CI pipeline with GitHub Actions

---

## 🙏 Credits

- Movie data provided by [TMDB](https://www.themoviedb.org/). *This product uses the TMDB API but is not endorsed or certified by TMDB.*
- Short videos provided by [Pexels](https://www.pexels.com/).
- Sample streams: Apple HLS examples and Google IMA sample ad tags.
- MovieSphere is a personal portfolio project and is not affiliated with or endorsed by Netflix.

---

## 👨‍💻 Author

Built by **[@prarooptrivedi](https://github.com/prarooptrivedi)**
<!-- Add your LinkedIn / portfolio / email links here -->

If you like this project, please consider giving it a ⭐
