package com.praropp.moviesphere.data.local.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private companion object {
        const val FILE_NAME  = "moviesphere_auth"
        const val KEY_UID    = "uid"
        const val KEY_EMAIL  = "email"
        const val KEY_TOKEN  = "token"
        const val KEY_NAME   = "display_name"
        const val KEY_PHONE  = "phone_number"
    }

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

    fun saveAuthData(uid: String, email: String, token: String, displayName: String?, phoneNumber: String?) {
        prefs.edit()
            .putString(KEY_UID, uid)
            .putString(KEY_EMAIL, email)
            .putString(KEY_TOKEN, token)
            .putString(KEY_NAME, displayName)
            .putString(KEY_PHONE, phoneNumber)
            .apply()
    }

    fun getToken(): String?       = prefs.getString(KEY_TOKEN, null)
    fun getUid(): String?         = prefs.getString(KEY_UID, null)
    fun getEmail(): String?       = prefs.getString(KEY_EMAIL, null)
    fun getDisplayName(): String? = prefs.getString(KEY_NAME, null)
    fun getPhoneNumber(): String? = prefs.getString(KEY_PHONE, null)

    fun isLoggedIn(): Boolean = getToken() != null

    fun clear() { prefs.edit().clear().apply() }
}
