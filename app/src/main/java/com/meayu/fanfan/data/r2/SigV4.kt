package com.meayu.fanfan.data.r2

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * AWS Signature Version 4（S3 / R2 都是这一套）。纯函数，可 JVM 单测。
 *
 * 与 岁岁念 Rust 侧 r2_fetch.rs 的实现同构：region `auto`、service `s3`、
 * 无正文请求的 payload hash 用空串的 SHA-256。权威向量来源：
 * AWS 官方 S3 文档「Example: GET Object」的 Signature 逐字断言（见单测）。
 */
object SigV4 {

    const val REGION = "auto"
    const val SERVICE = "s3"

    /** 空 body 的 SHA-256。 */
    const val EMPTY_BODY_SHA256 = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"

    data class Signed(
        val authorization: String,
        val amzDate: String,
        val contentSha256: String,
    )

    /**
     * @param canonicalUri 以 `/` 开头、已 percent-encode（`/` 保留）。
     * @param extraHeaders key 必须是小写（如 `if-match`），值原样参与签名。
     * @param region/service 参数化是为了能用 AWS 官方向量（us-east-1/s3）做单测；
     *   R2 固定传 `auto` / `s3`。
     */
    fun sign(
        method: String,
        canonicalUri: String,
        canonicalQuery: String,
        host: String,
        extraHeaders: Map<String, String>,
        payloadHash: String,
        accessKeyId: String,
        secretAccessKey: String,
        now: Instant,
        region: String = REGION,
        service: String = SERVICE,
    ): Signed {
        val amzDate = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")
            .withZone(ZoneOffset.UTC).format(now)
        val dateStamp = DateTimeFormatter.ofPattern("yyyyMMdd")
            .withZone(ZoneOffset.UTC).format(now)

        val headers = sortedMapOf<String, String>()
        headers["host"] = host
        headers["x-amz-content-sha256"] = payloadHash
        headers["x-amz-date"] = amzDate
        for ((k, v) in extraHeaders) {
            headers[k.lowercase()] = v.trim()
        }
        val canonicalHeaders = headers.entries.joinToString("") { "${it.key}:${it.value}\n" }
        val signedHeaders = headers.keys.joinToString(";")

        val canonicalRequest = listOf(
            method, canonicalUri, canonicalQuery,
            canonicalHeaders, signedHeaders, payloadHash,
        ).joinToString("\n")
        val scope = "$dateStamp/$region/$service/aws4_request"
        val stringToSign = listOf(
            "AWS4-HMAC-SHA256",
            amzDate,
            scope,
            sha256Hex(canonicalRequest.toByteArray(StandardCharsets.UTF_8)),
        ).joinToString("\n")

        val kDate = hmacSha256(("AWS4$secretAccessKey").toByteArray(StandardCharsets.UTF_8), dateStamp.toByteArray(StandardCharsets.UTF_8))
        val kRegion = hmacSha256(kDate, region.toByteArray(StandardCharsets.UTF_8))
        val kService = hmacSha256(kRegion, service.toByteArray(StandardCharsets.UTF_8))
        val kSigning = hmacSha256(kService, "aws4_request".toByteArray(StandardCharsets.UTF_8))
        val signature = hexLower(hmacSha256(kSigning, stringToSign.toByteArray(StandardCharsets.UTF_8)))

        return Signed(
            authorization = "AWS4-HMAC-SHA256 Credential=$accessKeyId/$scope, " +
                "SignedHeaders=$signedHeaders, Signature=$signature",
            amzDate = amzDate,
            contentSha256 = payloadHash,
        )
    }

    /**
     * RFC 3986：只保留 unreserved（A-Z a-z 0-9 - . _ ~），`/` 可选保留。
     * 其余按 UTF-8 字节编成大写十六进制 `%XX`；空格是 `%20`，不是 `+`。
     */
    fun percentEncode(input: String, keepSlash: Boolean): String {
        val out = StringBuilder(input.length)
        for (b in input.toByteArray(StandardCharsets.UTF_8)) {
            // Byte.toInt() 会符号扩展（>127 的字节是负数），必须 & 0xFF 才能拿到无符号字节值，
            // 否则中文等多字节字符会被编成 %FFFFFFE4 这种 8 位十六进制。
            val c = b.toInt() and 0xFF
            when {
                c in 'A'.code..'Z'.code || c in 'a'.code..'z'.code || c in '0'.code..'9'.code ||
                    c == '-'.code || c == '_'.code || c == '.'.code || c == '~'.code ->
                    out.append(c.toChar())
                c == '/'.code && keepSlash -> out.append('/')
                else -> out.append('%').append("%02X".format(c))
            }
        }
        return out.toString()
    }

    /** query 参数按编码后的 key（再按 value）字典序排序——SigV4 的硬要求。 */
    fun canonicalQuery(pairs: List<Pair<String, String>>): String =
        pairs
            .map { percentEncode(it.first, false) to percentEncode(it.second, false) }
            .sortedWith(compareBy({ it.first }, { it.second }))
            .joinToString("&") { "${it.first}=${it.second}" }

    fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(data)
    }

    fun sha256Hex(bytes: ByteArray): String =
        hexLower(MessageDigest.getInstance("SHA-256").digest(bytes))

    fun hexLower(bytes: ByteArray): String =
        bytes.joinToString("") { "%02x".format(it) }
}
