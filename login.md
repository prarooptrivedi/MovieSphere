# Login Flow — MovieSphere

This document explains how the entire login/authentication flow works in MovieSphere, from app launch to reaching the Dashboard. All file paths are relative to `app/src/main/java/com/praropp/moviesphere/`.

---

## Architecture Overview

MovieSphere uses **Clean Architecture** split into three layers:

```
Presentation  →  Domain  →  Data
(UI + ViewModel)   (UseCases + Repository Interface)   (Firebase + EncryptedPrefs)
```

The login feature follows a **UDF (Unidirectional Data Flow)** pattern:

```
UI sends Event → ViewModel processes → updates State or emits SideEffect → UI reacts
```

---

## Flow Diagram

```
App Launch
    │
    ▼
MainActivity
    │  creates MainViewModel → checks AuthPreferences.isLoggedIn()
    ▼
AppNavHost
    ├── isLoggedIn = true  → start on Screen.Profile
    └── isLoggedIn = false → start on Screen.Login
                                │
                                ▼
                          LoginScreen (UI)
                                │  user types email + password, taps Continue
                                ▼
                          LoginViewModel.onEvent(LoginClicked)
                                │
                                ▼
                          handleLogin() — validates input
                                │
                                ▼
                          LoginUseCase(email, password)
                                │
                                ▼
                          AuthRepositoryImpl.login()
                                │
                          ┌─────┴──────┐
                          │  Firebase  │ signInWithEmailAndPassword
                          └─────┬──────┘
                          Success ──→ fetch ID token
                                      save to AuthPreferences (encrypted)
                                      return Result.Success(User)
                          Error   ──→ return Result.Error(message)
                                │
                          ┌─────┴──────────────────────────┐
                          │ Success                        │ Error
                          ▼                                ▼
                  emit SideEffect.NavigateToProfile   show error in UI
                          │
                          ▼
                    NavGraph clears back stack → Screen.Profile
                          │
                          ▼
                    ProfileScreen → user selects profile
                          │
                          ▼
                       Screen.Dashboard
```

---

## File-by-File Explanation

### 1. Entry Point — `MainActivity.kt`

**What it does:** The Android entry point. It reads `isLoggedIn` from `MainViewModel` and passes it to `AppNavHost` to decide the start destination.

```kotlin
// MainViewModel checks AuthPreferences.isLoggedIn() synchronously at startup
val isLoggedIn: Boolean = authRepository.isLoggedIn()
```

---

### 2. Navigation Setup — `navigation/AppNavHost.kt`

**What it does:** Sets up the `NavController` and decides the initial screen.

```kotlin
// If token exists in encrypted storage → go directly to Profile (skip login)
// If no token → show Login screen
val startDestination = if (isLoggedIn) Screen.Profile.route else Screen.Login.route
```

After a successful login, the back stack is cleared when navigating to Profile:
```kotlin
navController.navigate(Screen.Profile.route) {
    popUpTo(navController.graph.id) { inclusive = true }
    // This removes Login from back stack — pressing back won't return to it
}
```

---

### 3. Route Wiring — `navigation/NavGraph.kt` → `loginRoute()`

**What it does:** Connects `LoginViewModel` to `LoginScreen` and listens for side effects to trigger navigation.

**Key function: `loginRoute()`**
```kotlin
fun NavGraphBuilder.loginRoute(
    onNavigateToSignUp: () -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToProfile: () -> Unit,
)
```

- Creates `LoginViewModel` via `hiltViewModel()`
- Observes `uiState` with `collectAsStateWithLifecycle()` — auto-pauses when app goes background
- Uses `LaunchedEffect(Unit)` to collect `sideEffect` — a one-shot channel, so navigation is never triggered twice

---

### 4. UI State — `presentation/login/LoginUiState.kt`

**What it does:** A plain data class holding everything the screen needs to render itself.

| Field | Type | Purpose |
|---|---|---|
| `email` | `String` | Current text in the email/phone field |
| `password` | `String` | Current text in the password field |
| `isPasswordVisible` | `Boolean` | Controls eye-icon toggle (show/hide password) |
| `isLoading` | `Boolean` | `true` while Firebase call is running — disables button, shows spinner |
| `error` | `String?` | Non-null = show red error text below the fields |

---

### 5. User Events — `presentation/login/LoginUiEvent.kt`

**What it does:** Sealed class listing every user action the screen can produce.

| Event | When fired |
|---|---|
| `EmailChanged(email)` | Every keystroke in the email field |
| `PasswordChanged(password)` | Every keystroke in the password field |
| `TogglePasswordVisibility` | Eye icon tapped |
| `LoginClicked` | "Continue" button tapped |
| `NavigateToSignUp` | "Sign Up" link tapped |
| `NavigateBack` | Back arrow tapped |

The UI calls `onEvent(event)` for every interaction — it never calls ViewModel functions directly.

---

### 6. Side Effects — `presentation/login/LoginSideEffect.kt`

**What it does:** One-shot signals for actions the UI should perform exactly once (navigation, snackbars).

| Effect | Triggered when |
|---|---|
| `NavigateToProfile` | Login succeeded |
| `NavigateToSignUp` | User tapped "Sign Up" link |
| `NavigateBack` | User tapped back arrow |
| `ShowSnackbar(message)` | Reserved for future use |

Side effects are sent through a `Channel` so they are never lost on recomposition (unlike StateFlow which can deliver the same value multiple times).

---

### 7. ViewModel — `presentation/login/LoginViewModel.kt`

**What it does:** The brain of the login screen. Holds state, processes events, and calls the use case.

**Key functions:**

#### `onEvent(event: LoginUiEvent)`
Single entry-point for all user interactions. Uses a `when` expression to route each event:
- `EmailChanged` / `PasswordChanged` → updates `_uiState` and clears error
- `TogglePasswordVisibility` → flips the boolean in state
- `LoginClicked` → calls `handleLogin()`
- Navigation events → calls `emit()` to send the appropriate side effect

#### `handleLogin()`
```
1. Check if email or password is blank → set error in state, return early (no network call)
2. Set isLoading = true in state (spinner appears, button disabled)
3. Call loginUseCase(email.trim(), password) — suspends on IO thread
4a. Result.Success → emit NavigateToProfile side effect
4b. Result.Error   → set error message in state, isLoading = false
```

#### `emit(effect: LoginSideEffect)`
Helper that sends a side effect to the buffered Channel inside `viewModelScope`.

---

### 8. Use Case — `domain/usecase/login/LoginUseCase.kt`

**What it does:** A thin wrapper around `AuthRepository.login()`. Using a use case here keeps the ViewModel decoupled from the data layer and makes the login operation easy to test or extend independently.

```kotlin
// Called like a function because of operator fun invoke()
suspend operator fun invoke(email: String, password: String): Result<User>
```

---

### 9. Repository Interface — `domain/repository/AuthRepository.kt`

**What it does:** Defines the contract for all auth operations. The domain layer only depends on this interface, never on Firebase directly.

| Function | Description |
|---|---|
| `login(email, password)` | Sign in existing user |
| `signUp(email, password)` | Create new account |
| `isLoggedIn()` | Synchronous check at startup |
| `logout()` | Sign out + clear local storage |

---

### 10. Repository Implementation — `data/repository/AuthRepositoryImpl.kt`

**What it does:** The actual Firebase + SharedPreferences implementation.

#### `login()` — step by step
1. `firebaseAuth.signInWithEmailAndPassword(email, password).await()` — async Firebase call
2. Get FirebaseUser from result (returns error if null)
3. `firebaseUser.getIdToken(false).await()` — fetch ID token (cached if still valid)
4. `authPreferences.saveAuthData(...)` — persist uid, email, token, displayName, phoneNumber
5. `firebaseUser.toDomain()` — convert Firebase type to domain `User`
6. Return `Result.Success(user)`

**Error mapping:**

| Firebase Exception | User-facing message |
|---|---|
| `FirebaseAuthInvalidCredentialsException` | "Invalid email or password" |
| `FirebaseAuthInvalidUserException` | "No account found with this email" |
| `Exception` (catch-all) | Raw exception message or "Login failed" |

---

### 11. Local Storage — `data/local/preferences/AuthPreferences.kt`

**What it does:** Stores auth credentials securely using `EncryptedSharedPreferences` (Jetpack Security).

- Keys encrypted with **AES-256-SIV**
- Values encrypted with **AES-256-GCM**
- Backed by the **Android Keystore** (hardware-backed on supported devices)

| Function | Description |
|---|---|
| `saveAuthData(...)` | Save all credentials after login/signup |
| `getToken()` | Read the Firebase ID token |
| `getEmail()` | Read the stored email (used on Profile screen) |
| `isLoggedIn()` | Returns `true` if a token is present |
| `clear()` | Wipe all data on logout |

**Why token = logged in check?**
The token is only saved after a successful Firebase authentication. If it exists, the user has logged in before. If it doesn't exist (first launch or after logout), they must log in again.

---

### 12. Login Screen — `presentation/login/LoginScreen.kt`

**What it does:** Pure Composable UI. It receives `uiState` and `onEvent` — no ViewModel dependency.

**Key composables and their purpose:**

| Element | Function |
|---|---|
| `OutlinedTextField` (email) | Fires `EmailChanged` on every keystroke |
| `OutlinedTextField` (password) | Fires `PasswordChanged`; uses `PasswordVisualTransformation` when `isPasswordVisible = false` |
| Eye `IconButton` | Fires `TogglePasswordVisibility` |
| Error `Text` | Shown only when `uiState.error != null` |
| `Button` ("Continue") | Disabled when `uiState.isLoading = true`; fires `LoginClicked` |
| `CircularProgressIndicator` | Shown inside the button when `isLoading = true` |
| "Sign Up" `Text` | Fires `NavigateToSignUp` |
| Back `IconButton` | Fires `NavigateBack` |
| "Get Help" accordion | Local `isGetHelpExpanded` state — expands to show "Forgot password?" |
| `fieldColors()` | Private helper composable — returns consistent dark-themed field colors |

---

## Sign-Up Flow (parallel to Login)

The sign-up flow mirrors login exactly:

```
SignUpScreen → SignUpViewModel.onEvent(SignUpClicked)
    → SignUpUseCase → AuthRepositoryImpl.signUp()
    → Firebase createUserWithEmailAndPassword
    → save credentials → emit NavigateToProfile
```

Additional validation: `SignUpViewModel` checks password length before calling Firebase (minimum 6 characters).

---

## After Login: Profile → Dashboard

Once `NavigateToProfile` is emitted:

1. `AppNavHost` navigates to `Screen.Profile` with the full back stack cleared
2. `ProfileViewModel` fetches the current user email from `AuthPreferences.getEmail()`
3. User selects a profile → `ProfileSideEffect.NavigateToDashboard` is emitted
4. `AppNavHost` navigates to `Screen.Dashboard` (Profile is removed from back stack)

---

## Token Usage in API Calls

The saved token is automatically attached to every TMDB API request via `AuthInterceptor`:

```
data/remote/interceptor/AuthInterceptor.kt
```

It reads `AuthPreferences.getToken()` and adds it as a `Bearer` token in the `Authorization` header.

---

## Dependency Injection

Hilt wires everything together:

| Module | What it provides |
|---|---|
| `RepositoryModule` | Binds `AuthRepositoryImpl` to `AuthRepository` interface |
| `DataStoreModule` | Provides `AuthPreferences` singleton |
| `NetworkModule` | Provides `FirebaseAuth`, `AuthInterceptor`, Retrofit |

---

## Summary: Which Function Does What

| Function | File | Purpose |
|---|---|---|
| `MainViewModel.isLoggedIn` | `MainViewModel.kt` | Decides start screen at app launch |
| `AppNavHost()` | `navigation/AppNavHost.kt` | Sets up nav graph, passes isLoggedIn as start destination |
| `loginRoute()` | `navigation/NavGraph.kt` | Wires ViewModel to screen, collects side effects for navigation |
| `LoginScreen()` | `presentation/login/LoginScreen.kt` | Renders the UI; sends events to ViewModel |
| `fieldColors()` | `presentation/login/LoginScreen.kt` | Helper that returns dark-themed text field colors |
| `LoginViewModel.onEvent()` | `presentation/login/LoginViewModel.kt` | Routes all user interactions to the correct handler |
| `LoginViewModel.handleLogin()` | `presentation/login/LoginViewModel.kt` | Validates input, calls use case, updates state on result |
| `LoginViewModel.emit()` | `presentation/login/LoginViewModel.kt` | Sends a side effect through the Channel |
| `LoginUseCase.invoke()` | `domain/usecase/login/LoginUseCase.kt` | Delegates login to AuthRepository |
| `AuthRepository.login()` | `domain/repository/AuthRepository.kt` | Interface contract for login operation |
| `AuthRepositoryImpl.login()` | `data/repository/AuthRepositoryImpl.kt` | Firebase sign-in + token fetch + local persistence |
| `AuthRepositoryImpl.isLoggedIn()` | `data/repository/AuthRepositoryImpl.kt` | Delegates to AuthPreferences.isLoggedIn() |
| `AuthPreferences.saveAuthData()` | `data/local/preferences/AuthPreferences.kt` | Encrypts and stores uid, email, token after login |
| `AuthPreferences.isLoggedIn()` | `data/local/preferences/AuthPreferences.kt` | Returns true if a token is stored |
| `AuthPreferences.clear()` | `data/local/preferences/AuthPreferences.kt` | Wipes all credentials on logout |
