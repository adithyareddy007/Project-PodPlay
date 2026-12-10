package com.podplay.app.data.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import android.webkit.CookieManager
import com.podplay.app.data.model.AuthState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Persists YouTube Music session cookies encrypted via Android Keystore AES-GCM
 * and computes SAPISIDHASH authorization headers for InnerTube API calls.
 */
class YtAuthManager(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _authState = MutableStateFlow(loadStoredAuthState())
    val authState: StateFlow<AuthState> = _authState.asStateFlow()
    private val _clearingWebCookies = MutableStateFlow(false)
    val clearingWebCookies: StateFlow<Boolean> = _clearingWebCookies.asStateFlow()

    fun saveSessionCookies(rawCookieHeader: String, accountHint: String? = null): Boolean {
        if (_clearingWebCookies.value) return false
        val sapisid = sessionCookie(rawCookieHeader) ?: return false
        val encryptedCookie = runCatching { encryptString(rawCookieHeader) }.getOrNull() ?: return false
        prefs.edit()
            .putString(KEY_COOKIE_ENC, encryptedCookie)
            .putString(KEY_ACCOUNT_HINT, accountHint ?: "YouTube Music Account")
            .apply()

        _authState.value = AuthState(
            isSignedIn = true,
            accountHint = accountHint ?: "YouTube Music Account",
            cookieHeader = rawCookieHeader,
            sapisid = sapisid
        )
        return true
    }

    fun signOut() {
        if (_clearingWebCookies.value) return
        _clearingWebCookies.value = true
        prefs.edit()
            .remove(KEY_COOKIE_ENC)
            .remove(KEY_ACCOUNT_HINT)
            .apply()
        _authState.value = AuthState()
        try {
            val cookies = CookieManager.getInstance()
            cookies.removeAllCookies {
                try {
                    cookies.flush()
                } catch (_: RuntimeException) {
                    Log.w("YtAuthManager", "WebView cookie removal could not be flushed")
                } finally {
                    _clearingWebCookies.value = false
                }
            }
        } catch (_: RuntimeException) {
            Log.w("YtAuthManager", "WebView cookie removal could not start")
            _clearingWebCookies.value = false
        }
    }

    fun buildAuthorizationHeader(origin: String = YT_MUSIC_ORIGIN): String? {
        val sapisid = _authState.value.sapisid
        if (sapisid.isBlank()) return null

        val timestamp = System.currentTimeMillis() / 1000L
        val payload = "$timestamp $sapisid $origin"
        val digest = MessageDigest.getInstance("SHA-1")
            .digest(payload.toByteArray(StandardCharsets.UTF_8))
        val hashHex = digest.joinToString("") { "%02x".format(it) }
        return "SAPISIDHASH ${timestamp}_$hashHex"
    }

    private fun loadStoredAuthState(): AuthState {
        val encrypted = prefs.getString(KEY_COOKIE_ENC, null) ?: return AuthState()
        val cookieHeader = decryptString(encrypted).orEmpty()
        val sapisid = sessionCookie(cookieHeader) ?: return AuthState()

        return AuthState(
            isSignedIn = true,
            accountHint = prefs.getString(KEY_ACCOUNT_HINT, "YouTube Music Account"),
            cookieHeader = cookieHeader,
            sapisid = sapisid
        )
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encryptString(plainText: String): String {
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
        val combined = ByteArray(1 + iv.size + cipherBytes.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(cipherBytes, 0, combined, 1 + iv.size, cipherBytes.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decryptString(encoded: String): String? {
        return runCatching {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            val ivLength = combined[0].toInt() and 0xFF
            val iv = combined.copyOfRange(1, 1 + ivLength)
            val cipherBytes = combined.copyOfRange(1 + ivLength, combined.size)
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
        }.getOrNull()
    }

    companion object {
        const val YT_MUSIC_ORIGIN = "https://music.youtube.com"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "podplay_yt_cookie_key"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val PREFS_NAME = "podplay_auth_prefs"
        private const val KEY_COOKIE_ENC = "yt_cookies_enc"
        private const val KEY_ACCOUNT_HINT = "yt_account_hint"

        internal fun sessionCookie(cookieHeader: String): String? {
            val cookies = cookieHeader.split(';').map { it.trim() }
            return listOf("SAPISID", "__Secure-3PAPISID").firstNotNullOfOrNull { name ->
                cookies.firstOrNull { it.startsWith("$name=") }
                    ?.substringAfter('=')
                    ?.takeIf(String::isNotBlank)
            }
        }
    }
}
