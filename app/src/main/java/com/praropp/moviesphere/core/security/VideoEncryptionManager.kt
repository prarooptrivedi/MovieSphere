package com.praropp.moviesphere.core.security

import android.util.Base64
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VideoEncryptionManager @Inject constructor() {

    fun newIv(): ByteArray = ByteArray(GCM_IV_LENGTH).also { SecureRandom().nextBytes(it) }

    fun encodeIv(iv: ByteArray): String = Base64.encodeToString(iv, Base64.NO_WRAP)
    fun decodeIv(ivBase64: String): ByteArray = Base64.decode(ivBase64, Base64.NO_WRAP)

    fun encryptingStream(output: OutputStream, userId: String, deviceToken: String, iv: ByteArray): CipherOutputStream {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.ENCRYPT_MODE, deriveKey(userId, deviceToken), GCMParameterSpec(GCM_TAG_BITS, iv))
        }
        return CipherOutputStream(output, cipher)
    }

    fun decryptingStream(input: InputStream, userId: String, deviceToken: String, iv: ByteArray): CipherInputStream {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.DECRYPT_MODE, deriveKey(userId, deviceToken), GCMParameterSpec(GCM_TAG_BITS, iv))
        }
        return CipherInputStream(input, cipher)
    }

    // Key = SHA-256(userId || 0x1f || deviceToken || 0x1f || APP_SALT). 256-bit AES key.
    // Why: keeps the key bound to the (user, device) pair so files copied off-device or
    // restored under a different account cannot be decrypted.
    private fun deriveKey(userId: String, deviceToken: String): SecretKeySpec {
        val md = MessageDigest.getInstance("SHA-256")
        md.update(userId.toByteArray(Charsets.UTF_8))
        md.update(SEPARATOR)
        md.update(deviceToken.toByteArray(Charsets.UTF_8))
        md.update(SEPARATOR)
        md.update(APP_SALT)
        return SecretKeySpec(md.digest(), "AES")
    }

    private companion object {
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_IV_LENGTH = 12
        const val GCM_TAG_BITS = 128
        val SEPARATOR = byteArrayOf(0x1f)
        val APP_SALT = "moviesphere.v1.download".toByteArray(Charsets.UTF_8)
    }
}
