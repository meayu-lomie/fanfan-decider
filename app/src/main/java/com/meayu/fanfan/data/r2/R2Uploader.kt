package com.meayu.fanfan.data.r2

import android.content.Context
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import com.meayu.fanfan.data.prefs.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** 带中文提示的上传失败；绝不含密钥、签名或文件名。 */
class R2UploadException(message: String) : Exception(message)

/**
 * R2 单次 PUT 上传：流式算哈希 + 流式写 body（大文件不整块进内存），
 * 只依赖标准库 HttpURLConnection，不引 OkHttp / aws-sdk。
 *
 * 只发 PutObject：列举与删除都在 岁岁念（Rust 侧），这里不做接收。
 * 调用方需在 IO 线程调用 putObject / retryPendingIfAny。
 */
object R2Uploader {

    private const val TAG = "R2Uploader"
    private const val R2_HOST_SUFFIX = ".r2.cloudflarestorage.com"
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 60_000
    private val EXIF_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss")

    /** 流式 SHA-256（大文件不爆内存）。 */
    fun sha256File(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                digest.update(buffer, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    /**
     * @param fullKey 完整 key（含前缀），由 R2Upload.fullKey 拼好后传入。
     * @throws R2UploadException
     */
    fun putObject(
        config: R2UploadConfig,
        file: File,
        fullKey: String,
        takenAtUnix: Long?,
        contentType: String,
    ) {
        if (!file.isFile || file.length() <= 0L) throw R2UploadException("文件不存在或为空")
        val account = config.accountId.trim().lowercase()
        val bucket = config.bucket.trim()
        val payloadHash = sha256File(file)
        val host = account + R2_HOST_SUFFIX
        val canonicalUri = "/" + SigV4.percentEncode(bucket, false) + "/" +
            SigV4.percentEncode(fullKey, keepSlash = true)
        val signed = SigV4.sign(
            method = "PUT",
            canonicalUri = canonicalUri,
            canonicalQuery = "",
            host = host,
            extraHeaders = emptyMap(),
            payloadHash = payloadHash,
            accessKeyId = config.accessKeyId.trim(),
            secretAccessKey = config.secretAccessKey,
            now = java.time.Instant.now(),
        )
        val conn = (URL("https://$host$canonicalUri").openConnection() as HttpURLConnection).apply {
            requestMethod = "PUT"
            instanceFollowRedirects = false
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doOutput = true
            // 注意：Android 的 HttpURLConnection 方法名带 Mode（桌面 JDK 才是 setFixedLengthStreaming），
            // 用错名字会被编译期报 unresolved reference。
            setFixedLengthStreamingMode(file.length())
            setRequestProperty("Content-Type", contentType)
            setRequestProperty("x-amz-content-sha256", signed.contentSha256)
            setRequestProperty("x-amz-date", signed.amzDate)
            setRequestProperty("Authorization", signed.authorization)
            if (takenAtUnix != null && takenAtUnix > 0L) {
                setRequestProperty("x-amz-meta-taken-at", takenAtUnix.toString())
            }
        }
        try {
            file.inputStream().use { input ->
                conn.outputStream.use { out -> input.copyTo(out) }
            }
            val code = conn.responseCode
            if (code in 200..299) return
            val body = runCatching {
                (conn.errorStream ?: conn.inputStream).use {
                    it.readBytes().toString(Charsets.UTF_8)
                }
            }.getOrDefault("")
            throw R2UploadException(describeError(code, body))
        } catch (e: R2UploadException) {
            throw e
        } catch (e: Exception) {
            throw R2UploadException("上传中断：${e.message ?: "网络异常"}")
        } finally {
            conn.disconnect()
        }
    }

    /**
     * 从**原始** URI 的字节流里读拍摄时间（EXIF DateTimeOriginal → DateTime 兜底）。
     * 必须在任何压缩之前读：封面那种 Bitmap 重编码会把 EXIF 剥掉。
     * 读不到返回 null（调用方不写 metadata，取回端退回 Last-Modified）。
     */
    fun readTakenAtUnix(input: InputStream): Long? {
        val exif = try {
            ExifInterface(input)
        } catch (e: Exception) {
            return null
        }
        val raw = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
            ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
            ?: return null
        return try {
            LocalDateTime.parse(raw, EXIF_DATE_FORMAT)
                .atZone(ZoneId.systemDefault())
                .toEpochSecond()
        } catch (e: Exception) {
            null
        }
    }

    /**
     * 打开 App 时补传一次上次没传成的照片（0.9.13）。
     * 项目已移除 WorkManager，不做后台定时上传：冷启动时跑一次，失败保留下次再试。
     * 调用方需在 IO 线程调用。
     */
    suspend fun retryPendingIfAny(context: Context, store: SettingsStore): Boolean {
        var anyOk = false
        // 遍历队列，成功删，失败留（上限 20）；死队列停在队尾继续下一张，避免队头毒丸堵住。
        var safety = 0
        while (true) {
            safety++
            if (safety > 25) break
            val queue = store.r2PendingQueue.first()
            if (queue.isEmpty()) break
            val pending = queue.first()
            val file = File(pending.filePath)
            if (!file.isFile) {
                store.dequeueR2Pending(pending)
                continue
            }
            val s = store.flow.first()
            val config = R2UploadConfig(
                s.r2AccountId, s.r2AccessKeyId, s.r2SecretAccessKey, s.r2Bucket, s.r2Prefix,
            )
            if (R2Upload.validateConfig(config) != null) {
                Log.w(TAG, "断点续传跳过：R2 配置无效")
                return anyOk
            }
            try {
                withContext(Dispatchers.IO) {
                    putObject(config, file, pending.key, pending.takenAtUnix, pending.contentType)
                }
                store.addR2Fingerprint(sha256File(file))
                runCatching { file.delete() }
                store.dequeueR2Pending(pending)
                Log.i(TAG, "断点续传成功")
                anyOk = true
            } catch (e: Exception) {
                Log.w(TAG, "断点续传失败，队头停在队尾继续下一张", e)
                // 把毒丸挪到队尾（旋转队列），继续尝试后续，而不是 break 死等。
                val rotated = queue.drop(1) + pending
                if (rotated != queue) {
                    runCatching { store.setR2PendingQueue(rotated) }
                    continue
                }
                break
            }
        }
        return anyOk
    }

    private fun describeError(code: Int, body: String): String {
        val errCode = xmlTag(body, "Code")
        val message = xmlTag(body, "Message")
        val hint = when (code) {
            401, 403 -> "（检查密钥权限、Account ID 与 bucket 名）"
            404 -> "（bucket 不存在或前缀写错）"
            412 -> "（对象在上传期间被改动）"
            else -> ""
        }
        val detail = when {
            !errCode.isNullOrBlank() && !message.isNullOrBlank() -> "$errCode: $message"
            !errCode.isNullOrBlank() -> errCode
            !message.isNullOrBlank() -> message
            else -> ""
        }
        return if (detail.isBlank()) {
            "上传失败（HTTP $code）$hint"
        } else {
            "上传失败（HTTP $code）$detail$hint"
        }
    }

    private fun xmlTag(body: String, name: String): String? {
        val open = "<$name>"
        val close = "</$name>"
        val start = body.indexOf(open)
        if (start < 0) return null
        val s = start + open.length
        val end = body.indexOf(close, s)
        if (end < 0) return null
        return decodeEntities(body.substring(s, end))
    }

    private fun decodeEntities(s: String): String = s
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
        .replace("&amp;", "&")
}
