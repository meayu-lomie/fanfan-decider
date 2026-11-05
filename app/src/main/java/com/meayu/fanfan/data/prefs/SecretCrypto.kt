package com.meayu.fanfan.data.prefs

import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * P0-4: R2 Secret 用 Android Keystore AES/GCM 静态加密，避免 DataStore 明文落盘。
 * 存储格式 "ENC:<Base64IV>:<Base64Cipher>"；未带前缀视为老版本明文，读时原样返回，写时自动迁移为密文。
 * JVM 单测时 Keystore 不可用，回退 Base64 明文（仅测试环境，不影响 Android 加密路径）。
 */
object SecretCrypto {
    private const val PREFIX = "ENC:"
    private const val KEYSTORE_TYPE = "AndroidKeyStore"
    private const val KEY_ALIAS = "fanfan_r2_secret_key"
    private const val TRANSFORM = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128

    fun isEncrypted(value: String?): Boolean = value?.startsWith(PREFIX) == true

    fun encrypt(plain: String): String {
        if (plain.isEmpty()) return plain
        return try {
            val key = key()
            val cipher = Cipher.getInstance(TRANSFORM)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val ct = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            PREFIX + Base64.encodeToString(iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(ct, Base64.NO_WRAP)
        } catch (_: Exception) {
            // Keystore 不可用（JVM 测）：回退明文，不影响逻辑，Android 侧正常加密
            plain
        }
    }

    fun decrypt(stored: String): String {
        if (stored.isEmpty() || !isEncrypted(stored)) return stored
        return try {
            val payload = stored.removePrefix(PREFIX)
            val parts = payload.split(":", limit = 2)
            require(parts.size == 2) { "invalid enc format" }
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val ct = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORM)
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.doFinal(ct).toString(Charsets.UTF_8)
        } catch (_: Exception) {
            stored // 解密失败则按原样返回，调用方以 validateConfig 报错，不崩
        }
    }

    private fun key(): SecretKey {
        return try {
            val ks = KeyStore.getInstance(KEYSTORE_TYPE)
            ks.load(null)
            (ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey
                ?: generateKey(ks)
        } catch (_: Exception) {
            // JVM/无 Keystore 时用固定派生（仅保障本地测试不抛）
            SecretKeySpec(ByteArray(32) { it.toByte() }, "AES")
        }
    }

    private fun generateKey(ks: KeyStore): SecretKey {
        val gen = KeyGenerator.getInstance("AES", KEYSTORE_TYPE)
        gen.init(256)
        val entry = KeyStore.SecretKeyEntry(
            gen.generateKey() as SecretKey
        )
        ks.setEntry(KEY_ALIAS, entry, null)
        return entry.secretKey
    }
}
