package com.nuvioyt.app.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.webkit.CookieManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Stores optional YouTube session cookies encrypted on-device with Android Keystore AES-256-GCM.
 * Used strictly for READ-ONLY feed curation (InnerTube browse). NEVER passed to googlevideo.com playback.
 */
object YouTubeCookieStore {
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "vision_yt_cookie_key_v1"
    private const val FILE_NAME = "yt_session.bin"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val GCM_IV_LEN = 12

    private var file: File? = null

    @Volatile
    private var rawCookies: String = ""

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _lastStatus = MutableStateFlow<String?>(null)
    val lastStatus: StateFlow<String?> = _lastStatus.asStateFlow()

    fun init(context: Context) {
        val f = File(context.applicationContext.filesDir, FILE_NAME)
        file = f
        val restored = runCatching {
            if (!f.exists()) "" else decrypt(f.readBytes())
        }.getOrDefault("")
        if (hasRequiredAuthCookies(restored)) {
            rawCookies = restored
            _isConnected.value = true
        } else {
            rawCookies = ""
            _isConnected.value = false
        }
    }

    fun cookieHeader(): String = rawCookies

    fun cookieMap(): Map<String, String> = parseCookies(rawCookies)

    fun hasRequiredAuthCookies(cookieString: String?): Boolean {
        if (cookieString.isNullOrBlank()) return false
        val map = parseCookies(cookieString)
        val hasSapisid = !map["SAPISID"].isNullOrBlank() || !map["__Secure-3PAPISID"].isNullOrBlank()
        val hasSid = !map["SID"].isNullOrBlank() ||
            !map["__Secure-1PSID"].isNullOrBlank() ||
            !map["__Secure-3PSID"].isNullOrBlank()
        return hasSapisid && hasSid
    }

    fun saveCookies(cookieString: String): Boolean {
        val cleaned = cookieString.trim()
        if (!hasRequiredAuthCookies(cleaned)) return false
        val f = file ?: return false
        val ok = runCatching {
            f.writeBytes(encrypt(cleaned))
            true
        }.getOrDefault(false)
        if (ok) {
            rawCookies = cleaned
            _isConnected.value = true
            _lastStatus.value = "Connected"
        }
        return ok
    }

    fun setStatus(message: String?) {
        _lastStatus.value = message
    }

    fun clearSession() {
        rawCookies = ""
        _isConnected.value = false
        _lastStatus.value = null
        InnerTubeFeedClient.clearHomeChips()
        runCatching { file?.delete() }
        runCatching {
            val cm = CookieManager.getInstance()
            cm.removeAllCookies(null)
            cm.flush()
        }
    }

    /**
     * Generates YouTube's required `Authorization: SAPISIDHASH <timestamp>_<sha1>` header
     * for read-only authenticated InnerTube browse requests.
     */
    fun buildSapisidAuthHeader(origin: String = "https://www.youtube.com"): String? {
        val map = parseCookies(rawCookies)
        val sapisid = map["SAPISID"]
            ?: map["__Secure-3PAPISID"]
            ?: map["__Secure-1PAPISID"]
            ?: return null
        val ts = System.currentTimeMillis() / 1000L
        val payload = "$ts $sapisid $origin"
        val digest = MessageDigest.getInstance("SHA-1").digest(payload.toByteArray(Charsets.UTF_8))
        val hex = buildString(digest.size * 2) {
            for (b in digest) append("%02x".format(b))
        }
        return "SAPISIDHASH ${ts}_$hex"
    }

    private fun parseCookies(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        val out = LinkedHashMap<String, String>()
        raw.split(';').forEach { part ->
            val idx = part.indexOf('=')
            if (idx > 0) {
                val k = part.substring(0, idx).trim()
                val v = part.substring(idx + 1).trim()
                if (k.isNotEmpty()) out[k] = v
            }
        }
        return out
    }

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        gen.init(spec)
        return gen.generateKey()
    }

    private fun encrypt(plainText: String): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val enc = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        return ByteArray(iv.size + enc.size).also { out ->
            System.arraycopy(iv, 0, out, 0, iv.size)
            System.arraycopy(enc, 0, out, iv.size, enc.size)
        }
    }

    private fun decrypt(blob: ByteArray): String {
        if (blob.size <= GCM_IV_LEN) return ""
        val iv = blob.copyOfRange(0, GCM_IV_LEN)
        val enc = blob.copyOfRange(GCM_IV_LEN, blob.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        return String(cipher.doFinal(enc), Charsets.UTF_8)
    }
}
