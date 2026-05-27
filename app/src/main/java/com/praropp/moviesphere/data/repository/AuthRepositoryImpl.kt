package com.praropp.moviesphere.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.praropp.moviesphere.data.local.preferences.AuthPreferences
import com.praropp.moviesphere.data.mapper.toDomain
import com.praropp.moviesphere.di.IoDispatcher
import com.praropp.moviesphere.domain.model.User
import com.praropp.moviesphere.domain.repository.AuthRepository
import com.praropp.moviesphere.domain.util.Result
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Concrete implementation of [AuthRepository] backed by Firebase Authentication
 * and encrypted local storage ([AuthPreferences]).
 *
 * All suspend functions run on the [IoDispatcher] so Firebase's blocking .await()
 * calls never touch the main thread.
 */
@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val firebaseAuth: FirebaseAuth,           // Firebase SDK entry-point for auth operations
    private val authPreferences: AuthPreferences,     // Encrypted SharedPreferences for token/user persistence
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,  // Background thread for IO work
) : AuthRepository {

    /**
     * Signs in an existing user with email + password via Firebase.
     *
     * Steps:
     *  1. Call Firebase signInWithEmailAndPassword — suspends until Firebase responds
     *  2. Retrieve the Firebase ID token (used by the API interceptor for authorized calls)
     *  3. Persist uid, email, token, displayName, phoneNumber to encrypted storage
     *  4. Map FirebaseUser → domain [User] and wrap in [Result.Success]
     *
     * Known errors are caught and mapped to friendly messages.
     * Unknown errors fall through to the generic catch block.
     */
    override suspend fun login(email: String, password: String): Result<User> =
        withContext(ioDispatcher) {
            try {
                // Step 1 — authenticate with Firebase
                val result = firebaseAuth.signInWithEmailAndPassword(email, password).await()
                val firebaseUser = result.user ?: return@withContext Result.Error("Login failed: no user returned")

                // Step 2 — fetch the ID token (false = use cached token if still valid)
                val token = firebaseUser.getIdToken(false).await().token.orEmpty()

                // Step 3 — save credentials locally so the user stays logged in after app restart
                authPreferences.saveAuthData(
                    uid         = firebaseUser.uid,
                    email       = firebaseUser.email.orEmpty(),
                    token       = token,
                    displayName = firebaseUser.displayName,
                    phoneNumber = firebaseUser.phoneNumber,
                )

                // Step 4 — convert to domain model and return success
                Result.Success(firebaseUser.toDomain())
            } catch (e: FirebaseAuthInvalidCredentialsException) {
                // Wrong password or malformed email
                Result.Error("Invalid email or password")
            } catch (e: FirebaseAuthInvalidUserException) {
                // Account does not exist or has been disabled
                Result.Error("No account found with this email")
            } catch (e: Exception) {
                // Network error, timeout, or any other unexpected failure
                Result.Error(e.message ?: "Login failed")
            }
        }

    /**
     * Creates a new Firebase account with email + password.
     *
     * Steps mirror [login] — create account, fetch token, persist data, return domain User.
     * Additional error cases: weak password and email already in use.
     */
    override suspend fun signUp(email: String, password: String): Result<User> =
        withContext(ioDispatcher) {
            try {
                // Step 1 — create new Firebase account
                val result = firebaseAuth.createUserWithEmailAndPassword(email, password).await()
                val firebaseUser = result.user ?: return@withContext Result.Error("Sign up failed: no user returned")

                // Step 2 — fetch the ID token for the newly created account
                val token = firebaseUser.getIdToken(false).await().token.orEmpty()

                // Step 3 — persist credentials so the user is immediately logged in after sign-up
                authPreferences.saveAuthData(
                    uid         = firebaseUser.uid,
                    email       = firebaseUser.email.orEmpty(),
                    token       = token,
                    displayName = firebaseUser.displayName,
                    phoneNumber = firebaseUser.phoneNumber,
                )

                Result.Success(firebaseUser.toDomain())
            } catch (e: FirebaseAuthWeakPasswordException) {
                // Firebase requires passwords to be at least 6 characters
                Result.Error("Password must be at least 6 characters")
            } catch (e: FirebaseAuthUserCollisionException) {
                // An account with this email already exists
                Result.Error("An account already exists with this email")
            } catch (e: FirebaseAuthInvalidCredentialsException) {
                // Email address is not a valid format
                Result.Error("Invalid email format")
            } catch (e: Exception) {
                Result.Error(e.message ?: "Sign up failed")
            }
        }

    /**
     * Synchronous check used at app startup (in [MainViewModel]) to decide
     * whether to start on the Login screen or skip straight to Profile.
     * Returns true if a token is present in encrypted storage.
     */
    override fun isLoggedIn(): Boolean = authPreferences.isLoggedIn()

    /**
     * Signs the user out of Firebase and wipes all locally stored credentials.
     * After this call [isLoggedIn] returns false.
     */
    override suspend fun logout(): Unit = withContext(ioDispatcher) {
        firebaseAuth.signOut()        // invalidate the Firebase session
        authPreferences.clear()       // remove token + user data from encrypted storage
    }
}
