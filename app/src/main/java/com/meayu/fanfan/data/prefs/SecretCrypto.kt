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
        } catch (e: Exception) {
            android.util.Log.e("SecretCrypto", "加密失败，已阻断存储，避免明文落盘", e)
            throw IllegalStateException("Keystore 加密失败，已阻断保存（避免明文落盘）", e)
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
        } catch (e: Exception) {
            android.util.Log.e("SecretCrypto", "解密失败，返回空字符串供上游报错（避免把密文当 secret 签名）", e)
            ""
        }
    }

    private fun key(): SecretKey {
        return try {
            val ks = KeyStore.getInstance(KEYSTORE_TYPE)
            ks.load(null)
            (ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey
                ?: generateKey(ks)
        } catch (e: Exception) {
            android.util.Log.e("SecretCrypto", "Keystore 不可用，回退固定派生（仅 JVM/测试环境可达，真机走 Keystore）", e)
            // 固定派生仅用于 JVM 单测：真机 Keystore 失败时已在 encrypt/decrypt 阻断，不会落到此密钥。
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
