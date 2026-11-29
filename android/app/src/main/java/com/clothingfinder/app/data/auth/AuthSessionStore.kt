package com.clothingfinder.app.data.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.ByteBuffer
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class AuthSession(val userId: String, val accessToken: String, val refreshToken: String)

interface AuthSessionStore {
    fun load(): AuthSession?
    fun save(session: AuthSession)
    fun clear()
}

class EncryptedAuthSessionStore(context: Context) : AuthSessionStore {
    private val preferences = context.getSharedPreferences("auth_session", Context.MODE_PRIVATE)

    override fun load(): AuthSession? {
        val encoded = preferences.getString(SESSION, null) ?: return null
        return runCatching {
            val bytes = Base64.decode(encoded, Base64.NO_WRAP)
            val buffer = ByteBuffer.wrap(bytes)
            val iv = ByteArray(buffer.int).also(buffer::get)
            val encrypted = ByteArray(buffer.remaining()).also(buffer::get)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
            val values = cipher.doFinal(encrypted).decodeToString().split('\n', limit = 3)
            AuthSession(values[0], values[1], values[2])
        }.getOrNull()
    }

    override fun save(session: AuthSession) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val encrypted = cipher.doFinal("${session.userId}\n${session.accessToken}\n${session.refreshToken}".encodeToByteArray())
        val bytes = ByteBuffer.allocate(4 + cipher.iv.size + encrypted.size)
            .putInt(cipher.iv.size).put(cipher.iv).put(encrypted).array()
        preferences.edit().putString(SESSION, Base64.encodeToString(bytes, Base64.NO_WRAP)).apply()
    }

    override fun clear() { preferences.edit().clear().apply() }

    fun accountNamespace(): String? = load()?.userId?.let { "account_$it" }

    private fun key(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build())
            generateKey()
        }
    }

    private companion object {
        const val SESSION = "encrypted_session"
        const val KEY_ALIAS = "clothing_finder_auth_v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
