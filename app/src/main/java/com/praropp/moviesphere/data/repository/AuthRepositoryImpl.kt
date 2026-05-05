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

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val authPreferences: AuthPreferences,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : AuthRepository {

    override suspend fun login(email: String, password: String): Result<User> =
        withContext(ioDispatcher) {
            try {
                val result = firebaseAuth.signInWithEmailAndPassword(email, password).await()
                val firebaseUser = result.user ?: return@withContext Result.Error("Login failed: no user returned")
                val token = firebaseUser.getIdToken(false).await().token.orEmpty()
                authPreferences.saveAuthData(
                    uid         = firebaseUser.uid,
                    email       = firebaseUser.email.orEmpty(),
                    token       = token,
                    displayName = firebaseUser.displayName,
                    phoneNumber = firebaseUser.phoneNumber,
                )
                Result.Success(firebaseUser.toDomain())
            } catch (e: FirebaseAuthInvalidCredentialsException) {
                Result.Error("Invalid email or password")
            } catch (e: FirebaseAuthInvalidUserException) {
                Result.Error("No account found with this email")
            } catch (e: Exception) {
                Result.Error(e.message ?: "Login failed")
            }
        }

    override suspend fun signUp(email: String, password: String): Result<User> =
        withContext(ioDispatcher) {
            try {
                val result = firebaseAuth.createUserWithEmailAndPassword(email, password).await()
                val firebaseUser = result.user ?: return@withContext Result.Error("Sign up failed: no user returned")
                val token = firebaseUser.getIdToken(false).await().token.orEmpty()
                authPreferences.saveAuthData(
                    uid         = firebaseUser.uid,
                    email       = firebaseUser.email.orEmpty(),
                    token       = token,
                    displayName = firebaseUser.displayName,
                    phoneNumber = firebaseUser.phoneNumber,
                )
                Result.Success(firebaseUser.toDomain())
            } catch (e: FirebaseAuthWeakPasswordException) {
                Result.Error("Password must be at least 6 characters")
            } catch (e: FirebaseAuthUserCollisionException) {
                Result.Error("An account already exists with this email")
            } catch (e: FirebaseAuthInvalidCredentialsException) {
                Result.Error("Invalid email format")
            } catch (e: Exception) {
                Result.Error(e.message ?: "Sign up failed")
            }
        }

    override fun isLoggedIn(): Boolean = authPreferences.isLoggedIn()

    override suspend fun logout(): Unit = withContext(ioDispatcher) {
        firebaseAuth.signOut()
        authPreferences.clear()
    }
}
