package com.praropp.moviesphere.domain.repository

import com.praropp.moviesphere.domain.model.User
import com.praropp.moviesphere.domain.util.Result

/**
 * Contract for authentication operations.
 * The domain layer only depends on this interface — it never references Firebase or SharedPreferences directly.
 * The concrete implementation [AuthRepositoryImpl] is injected by Hilt at runtime.
 */
interface AuthRepository {
    /** Sign in with email + password. Returns [Result.Success] with the User or [Result.Error] on failure. */
    suspend fun login(email: String, password: String): Result<User>

    /** Create a new account. Returns [Result.Success] with the new User or [Result.Error] on failure. */
    suspend fun signUp(email: String, password: String): Result<User>

    /** Synchronous check — returns true if a token exists in encrypted storage (user is already logged in). */
    fun isLoggedIn(): Boolean

    /** Sign out from Firebase and wipe local encrypted credentials. */
    suspend fun logout()
}
