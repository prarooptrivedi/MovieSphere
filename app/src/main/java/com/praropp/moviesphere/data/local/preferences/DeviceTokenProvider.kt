package com.praropp.moviesphere.data.local.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Stable per-install device token used as part of the download encryption key.
 * Persisted in EncryptedSharedPreferences so it survives app restarts but is
 * never readable by other apps. A fresh token is generated if the user clears
 * app data or installs on a new device — by design, downloads from the old
 * device cannot be decrypted on the new one.
 */
@Singleton
class DeviceTokenProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) {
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

    @Synchronized
    fun getDeviceToken(): String {
        prefs.getString(KEY_DEVICE_TOKEN, null)?.let { return it }
        val fresh = UUID.randomUUID().toString()
        prefs.edit().putString(KEY_DEVICE_TOKEN, fresh).apply()
        return fresh
    }

    private companion object {
        const val FILE_NAME = "moviesphere_device"
        const val KEY_DEVICE_TOKEN = "device_token"
    }
}
