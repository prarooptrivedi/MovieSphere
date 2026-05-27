package com.praropp.moviesphere.data.local.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Encrypted local storage for authentication credentials.
 *
 * Uses [EncryptedSharedPreferences] (Jetpack Security library) so the token and user data
 * are stored with AES-256-GCM encryption at rest — not readable in plain text even on rooted devices.
 *
 * The underlying [SharedPreferences] instance is created lazily on first access
 * to avoid slowing down app startup.
 */
@Singleton
class AuthPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private companion object {
        const val FILE_NAME  = "moviesphere_auth"  // encrypted file name on disk
        const val KEY_UID    = "uid"               // Firebase user ID
        const val KEY_EMAIL  = "email"             // user email address
        const val KEY_TOKEN  = "token"             // Firebase ID token (used to authorize API calls)
        const val KEY_NAME   = "display_name"      // optional display name from Firebase profile
        const val KEY_PHONE  = "phone_number"      // optional phone number from Firebase profile
    }

    /**
     * Lazily initialised encrypted preferences.
     * MasterKey uses AES-256-GCM backed by the Android Keystore.
     * Keys are encrypted with AES-256-SIV, values with AES-256-GCM.
     */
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

    /**
     * Persists all user credentials after a successful login or sign-up.
     * Called by [AuthRepositoryImpl] once Firebase returns a valid user.
     */
    fun saveAuthData(uid: String, email: String, token: String, displayName: String?, phoneNumber: String?) {
        prefs.edit()
            .putString(KEY_UID, uid)
            .putString(KEY_EMAIL, email)
            .putString(KEY_TOKEN, token)
            .putString(KEY_NAME, displayName)
            .putString(KEY_PHONE, phoneNumber)
            .apply()  // async write — does not block the calling thread
    }

    /** Returns the Firebase ID token, or null if not logged in */
    fun getToken(): String?       = prefs.getString(KEY_TOKEN, null)

    /** Returns the Firebase UID, or null if not logged in */
    fun getUid(): String?         = prefs.getString(KEY_UID, null)

    /** Returns the stored email address, or null if not logged in */
    fun getEmail(): String?       = prefs.getString(KEY_EMAIL, null)

    /** Returns the user's display name from Firebase, or null if not set */
    fun getDisplayName(): String? = prefs.getString(KEY_NAME, null)

    /** Returns the user's phone number from Firebase, or null if not set */
    fun getPhoneNumber(): String? = prefs.getString(KEY_PHONE, null)

    /**
     * The token is used as the login check — if a token exists the user is logged in.
     * Used by [AuthRepository.isLoggedIn] which is called at app startup.
     */
    fun isLoggedIn(): Boolean = getToken() != null

    /**
     * Removes all stored credentials. Called during logout.
     * After this call [isLoggedIn] returns false and all getters return null.
     */
    fun clear() { prefs.edit().clear().apply() }
}
