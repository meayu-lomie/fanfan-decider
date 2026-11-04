package com.meayu.fanfan.data.r2

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * R2 上传纯逻辑的单测（JVM，不碰 Android / 网络）。
 * SigV4 断言的是 AWS 官方 S3 文档「Example: GET Object」给出的 Signature 逐字值，
 * 不是自己再算一遍。
 * 契约见 suisui-nian 仓库 R2-UPLOAD-CONTRACT.md。
 */
class R2Test {

    @Test
    fun sigv4_matches_aws_s3_get_object_example() {
        val signed = SigV4.sign(
            method = "GET",
            canonicalUri = "/test.txt",
            canonicalQuery = "",
            host = "examplebucket.s3.amazonaws.com",
            extraHeaders = mapOf("range" to "bytes=0-9"),
            payloadHash = SigV4.EMPTY_BODY_SHA256,
            accessKeyId = "AKIAIOSFODNN7EXAMPLE",
            secretAccessKey = "wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY",
            now = Instant.parse("2013-05-24T00:00:00Z"),
            region = "us-east-1",
            service = "s3",
        )
        assertEquals("20130524T000000Z", signed.amzDate)
        assertTrue(
            "authorization = ${signed.authorization}",
            signed.authorization.contains(
                "Signature=f0e8bdb87c964420e857bd35b5d6ed310bd44f0170aba48dd91039c6036bdb41",
            ),
        )
    }

    @Test
    fun sha256_known_vector() {
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            SigV4.sha256Hex("abc".toByteArray()),
        )
    }

    @Test
    fun percentEncode_follows_rfc3986() {
        assertEquals("a%20b/c", SigV4.percentEncode("a b/c", keepSlash = true))
        assertEquals("a%20b%2Fc", SigV4.percentEncode("a b/c", keepSlash = false))
        assertEquals("%E4%B8%AD%E6%96%87", SigV4.percentEncode("中文", keepSlash = false))
        assertEquals("A-Z_9.~", SigV4.percentEncode("A-Z_9.~", keepSlash = false))
    }

    @Test
    fun canonicalQuery_sorts_by_encoded_key() {
        val query = SigV4.canonicalQuery(
            listOf("Param2" to "value2", "Param1" to "value1"),
        )
        assertEquals("Param1=value1&Param2=value2", query)
    }

    private fun validConfig() = R2UploadConfig(
        accountId = "0123456789abcdef0123456789abcdef",
        accessKeyId = "test-access-key-id",
        secretAccessKey = "test-secret",
        bucket = "suisui-photos",
        prefix = "fanfan/",
    )

    @Test
    fun validateConfig_accepts_full_config() {
        assertNull(R2Upload.validateConfig(validConfig()))
    }

    @Test
    fun validateConfig_rejects_bad_account_id() {
        assertTrue(R2Upload.validateConfig(validConfig().copy(accountId = "abc"))!!.contains("Account ID"))
        assertTrue(
            R2Upload.validateConfig(validConfig().copy(accountId = "z".repeat(32)))!!.contains("Account ID"),
        )
    }

    @Test
    fun validateConfig_requires_prefix() {
        assertTrue(R2Upload.validateConfig(validConfig().copy(prefix = ""))!!.contains("前缀"))
        assertTrue(R2Upload.validateConfig(validConfig().copy(prefix = "   "))!!.contains("前缀"))
    }

    @Test
    fun validateConfig_rejects_bad_bucket_and_missing_keys() {
        assertTrue(R2Upload.validateConfig(validConfig().copy(bucket = "Bad_Bucket"))!!.contains("Bucket"))
        assertTrue(R2Upload.validateConfig(validConfig().copy(bucket = "ab"))!!.contains("Bucket"))
        assertTrue(R2Upload.validateConfig(validConfig().copy(accessKeyId = ""))!!.contains("Access Key ID"))
        assertTrue(R2Upload.validateConfig(validConfig().copy(secretAccessKey = ""))!!.contains("Secret Access Key"))
    }

    @Test
    fun normalizedPrefix_cases() {
        assertEquals("fanfan/", R2Upload.normalizedPrefix("fanfan"))
        assertEquals("fanfan/", R2Upload.normalizedPrefix("/fanfan/"))
        assertEquals("fanfan/", R2Upload.normalizedPrefix("  ///fanfan/  "))
        assertEquals("", R2Upload.normalizedPrefix(""))
        assertEquals("", R2Upload.normalizedPrefix("///"))
    }

    @Test
    fun extensionWhitelist_matches_fetch_side() {
        assertTrue(R2Upload.extensionAllowed("jpg"))
        assertTrue(R2Upload.extensionAllowed("JPG"))
        assertTrue(R2Upload.extensionAllowed("heic"))
        assertTrue(R2Upload.extensionAllowed("mp4"))
        assertFalse(R2Upload.extensionAllowed("exe"))
        assertFalse(R2Upload.extensionAllowed(""))
        assertEquals("jpg", R2Upload.extensionOf("IMG_0001.JPG"))
        assertEquals("", R2Upload.extensionOf("README"))
        assertEquals("png", R2Upload.extensionOf("a.b.c.png"))
        assertEquals("heic", R2Upload.mimeToExtension("image/heic"))
        assertEquals("mov", R2Upload.mimeToExtension("video/quicktime"))
        assertEquals("", R2Upload.mimeToExtension(null))
    }

    @Test
    fun contentTypeFor() {
        assertEquals("image/jpeg", R2Upload.contentTypeFor("jpg"))
        assertEquals("image/jpeg", R2Upload.contentTypeFor("JPEG"))
        assertEquals("image/heic", R2Upload.contentTypeFor("heic"))
        assertEquals("video/mp4", R2Upload.contentTypeFor("mp4"))
        assertEquals("application/octet-stream", R2Upload.contentTypeFor("exe"))
    }

    @Test
    fun buildKeyName_format() {
        val takenAt = LocalDateTime.of(2026, 11, 4, 15, 14, 54)
            .atZone(ZoneId.systemDefault()).toEpochSecond()
        assertEquals(
            "IMG_20261104_151454_ab12.jpg",
            R2Upload.buildKeyName(takenAt, nowMillis = 0L, randomSuffix = "ab12", ext = "jpg"),
        )
        // 没有拍摄时间时退回现在（nowMillis 给一个确定的远古时刻，只断言形态不写死日期，
        // 因为 epoch 0 在不同时区落到不同的本地时间）。
        val fallback = R2Upload.buildKeyName(null, nowMillis = 0L, randomSuffix = "ab12", ext = "png")
        assertTrue(fallback.matches(Regex("IMG_\\d{8}_\\d{6}_ab12\\.png")))
    }

    @Test
    fun formatBytes() {
        assertEquals("0 B", R2Upload.formatBytes(0))
        assertEquals("512 B", R2Upload.formatBytes(512))
        assertEquals("1.0 KB", R2Upload.formatBytes(1024))
        assertEquals("1.5 KB", R2Upload.formatBytes(1536))
        assertEquals("3.0 MB", R2Upload.formatBytes(3L * 1024 * 1024))
    }
}
