# MovieSphere — Project Structure

## Architecture

Clean Architecture with strict dependency rule:

```
presentation → domain ← data
di/ and navigation/ wire everything together
core/ has no dependency on any other layer
```

---

## Package: `com.praropp.moviesphere`

```
com.praropp.moviesphere/
│
├── MainActivity.kt
│
├── presentation/
│   ├── login/
│   │   ├── LoginScreen.kt          → @Composable only, zero logic
│   │   ├── LoginViewModel.kt       → @HiltViewModel, exposes StateFlow
│   │   ├── LoginUiState.kt         → immutable data class
│   │   ├── LoginUiEvent.kt         → sealed class (user actions)
│   │   └── LoginSideEffect.kt      → sealed class (Navigate, ShowSnackbar)
│   └── signup/
│       ├── SignUpScreen.kt
│       ├── SignUpViewModel.kt
│       ├── SignUpUiState.kt
│       ├── SignUpUiEvent.kt
│       └── SignUpSideEffect.kt
│
├── domain/                         → pure Kotlin, ZERO Android SDK imports
│   ├── model/
│   │   └── User.kt
│   ├── repository/
│   │   └── AuthRepository.kt       → interface only
│   ├── usecase/
│   │   ├── login/
│   │   │   └── LoginUseCase.kt     → operator fun invoke()
│   │   └── signup/
│   │       └── SignUpUseCase.kt
│   └── util/
│       └── Result.kt               → sealed class Success / Error / Loading
│
├── data/
│   ├── repository/
│   │   └── AuthRepositoryImpl.kt   → implements AuthRepository (Firebase Auth)
│   ├── remote/
│   │   ├── api/
│   │   │   └── AuthApiService.kt   → Retrofit @GET/@POST interface
│   │   ├── dto/                    → JSON classes, never leave data/ layer
│   │   │   ├── LoginRequestDto.kt
│   │   │   ├── LoginResponseDto.kt
│   │   │   ├── SignUpRequestDto.kt
│   │   │   └── SignUpResponseDto.kt
│   │   └── interceptor/
│   │       ├── AuthInterceptor.kt           → attaches token header
│   │       └── NetworkMonitorInterceptor.kt → checks connectivity
│   ├── local/
│   │   ├── db/
│   │   │   ├── AppDatabase.kt      → Room @Database
│   │   │   └── UserDao.kt          → Room DAO
│   │   ├── entity/                 → Room @Entity, never leave data/ layer
│   │   │   └── UserEntity.kt
│   │   └── preferences/
│   │       └── AuthPreferences.kt  → DataStore typed prefs (session token)
│   └── mapper/
│       └── UserMapper.kt           → dto ↔ domain model ↔ entity converters
│
├── di/
│   ├── NetworkModule.kt            → @Provides OkHttpClient, Retrofit
│   ├── DatabaseModule.kt           → @Provides Room DB + DAOs
│   ├── RepositoryModule.kt         → @Binds interfaces → implementations
│   ├── DataStoreModule.kt          → @Provides DataStore
│   └── DispatcherModule.kt         → @IoDispatcher, @MainDispatcher qualifiers
│
├── navigation/
│   ├── AppNavHost.kt               → single NavHost for whole app
│   ├── Screen.kt                   → sealed class with route constants
│   └── NavGraph.kt                 → composable() blocks per screen
│
└── core/                           → no dependency on any other layer
    ├── theme/
    │   ├── AppTheme.kt
    │   ├── Color.kt
    │   ├── Typography.kt
    │   └── Shape.kt
    ├── extension/
    │   ├── FlowExt.kt
    │   ├── ContextExt.kt
    │   └── StringExt.kt
    └── util/
        ├── NetworkResultHandler.kt → safeApiCall wrapper
        ├── DateUtils.kt
        └── ValidationUtils.kt     → email/password validators
```

---

## Layer Rules

| Rule | Detail |
|---|---|
| `domain/` has zero Android imports | Pure Kotlin only |
| DTOs and Entities stay in `data/` | Never referenced outside data layer |
| ViewModels → UseCases only | Never call repositories directly |
| Screens are pure `@Composable` | No business logic, no direct UseCase calls |
| `@Binds` over `@Provides` | Used in RepositoryModule wherever possible |
| Routes are compile-time constants | `Screen.kt` uses sealed class |
| NavController not passed to screens | Callbacks / lambdas only |
| Side effects use `Channel` | Consumed exactly once |
| `UiState` is immutable | `data class` with `val` fields only |
| Dispatchers injected via `@Qualifier` | Never hardcode `Dispatchers.IO` |

---

## Feature Roadmap

| Status | Feature |
|---|---|
| ✅ Structure created | Login |
| ✅ Structure created | Sign Up |
| 🔜 Planned | Splash (existing `ui/splash/` to be migrated) |
| 🔜 Planned | Home |
| 🔜 Planned | Movie Detail |
| 🔜 Planned | Search |
| 🔜 Planned | Profile |

---

## Existing Files (pre-architecture)

| File | Status |
|---|---|
| `ui/splash/SplashScreen.kt` | Keep as-is until splash feature migration |
| `ui/theme/Color.kt` | Will migrate to `core/theme/Color.kt` |
| `ui/theme/Theme.kt` | Will migrate to `core/theme/AppTheme.kt` |
| `ui/theme/Type.kt` | Will migrate to `core/theme/Typography.kt` |

---

## Tech Stack

| Category | Library |
|---|---|
| UI | Jetpack Compose + Material 3 |
| DI | Hilt |
| Navigation | Navigation Compose |
| Networking | Retrofit + OkHttp + Moshi |
| Image Loading | Coil |
| Local DB | Room |
| Preferences | DataStore |
| Auth / Backend | Firebase Auth + Firestore |
| Analytics | Firebase Analytics |
| Async | Kotlin Coroutines + Flow |
| Logging | Timber |
