package com.reduto.pmerj.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object SessionManager {

    private const val ALIAS = "PMERJ_SESSION_KEY"
    private const val PREFS = "pmerj_secure_session"

    private fun getKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore")
        store.load(null)

        val existing = store.getKey(ALIAS, null)

        if (existing is SecretKey) {
            return existing
        }

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        )

        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or
                    KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(
                    KeyProperties.BLOCK_MODE_GCM
                )
                .setEncryptionPaddings(
                    KeyProperties.ENCRYPTION_PADDING_NONE
                )
                .setKeySize(256)
                .build()
        )

        return generator.generateKey()
    }

    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")

        cipher.init(Cipher.ENCRYPT_MODE, getKey())

        val encrypted = cipher.doFinal(
            value.toByteArray(Charsets.UTF_8)
        )

        val iv = Base64.encodeToString(
            cipher.iv,
            Base64.NO_WRAP
        )

        val data = Base64.encodeToString(
            encrypted,
            Base64.NO_WRAP
        )

        return "$iv:$data"
    }

    private fun decrypt(value: String): String {
        val parts = value.split(":", limit = 2)

        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val data = Base64.decode(parts[1], Base64.NO_WRAP)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")

        cipher.init(
            Cipher.DECRYPT_MODE,
            getKey(),
            GCMParameterSpec(128, iv)
        )

        return String(
            cipher.doFinal(data),
            Charsets.UTF_8
        )
    }

    fun save(
        context: Context,
        accessToken: String,
        refreshToken: String
    ) {
        context.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        ).edit()
            .putString("access", encrypt(accessToken))
            .putString("refresh", encrypt(refreshToken))
            .apply()
    }

    fun getAccessToken(context: Context): String? {
        return read(context, "access")
    }

    fun getRefreshToken(context: Context): String? {
        return read(context, "refresh")
    }

    private fun read(
        context: Context,
        name: String
    ): String? {
        return try {
            context.getSharedPreferences(
                PREFS,
                Context.MODE_PRIVATE
            ).getString(name, null)?.let {
                decrypt(it)
            }
        } catch (e: Exception) {
            null
        }
    }

    fun clear(context: Context) {
        context.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        ).edit().clear().apply()
    }

    fun saveCivil(
        context: Context,
        accessToken: String,
        refreshToken: String
    ) {
        context.getSharedPreferences(
            "pmerj_civil_session",
            Context.MODE_PRIVATE
        ).edit()
            .putString("access", encrypt(accessToken))
            .putString("refresh", encrypt(refreshToken))
            .apply()
    }

    fun getCivilRefreshToken(context: Context): String? {
        return try {
            context.getSharedPreferences(
                "pmerj_civil_session",
                Context.MODE_PRIVATE
            ).getString("refresh", null)?.let {
                decrypt(it)
            }
        } catch (e: Exception) {
            null
        }
    }

    fun getCivilAccessToken(context: Context): String? {
        return try {
            context.getSharedPreferences(
                "pmerj_civil_session",
                Context.MODE_PRIVATE
            ).getString("access", null)?.let {
                decrypt(it)
            }
        } catch (e: Exception) {
            null
        }
    }

    fun clearCivil(context: Context) {
        context.getSharedPreferences(
            "pmerj_civil_session",
            Context.MODE_PRIVATE
        ).edit().clear().apply()
    }

}
