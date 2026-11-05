package com.meayu.fanfan.data.r2

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * R2 上传的纯逻辑：配置校验、key 命名、白名单、内容类型、体积展示。
 * 与 岁岁念 Rust 侧 r2_fetch.rs 同构；两端契约见 suisui-nian 仓库的 R2-UPLOAD-CONTRACT.md。
 * 这里不碰 Android / 网络，只依赖 java.time 与标准库，可 JVM 单测。
 *
 * ⚠️ 扩展名白名单必须与 岁岁念下载侧（Rust IMAGE_EXTS + VIDEO_EXTS）保持一致：
 * 改一边就要改另一边，否则传上去的东西取回端会判 unsupported。
 */
data class R2UploadConfig(
    val accountId: String = "",
    val accessKeyId: String = "",
    val secretAccessKey: String = "",
    val bucket: String = "",
    val prefix: String = "fanfan/",
)

/**
 * 待重传的照片记录：文件已拷到内部目录，重启后还能续传。
 * [key] 是完整 key（含前缀），重试时沿用同一个，保证覆盖语义。
 */
@Serializable
data class PendingPhoto(
    val filePath: String,
    val key: String,
    val size: Long,
    val takenAtUnix: Long?,
    val contentType: String,
)

object R2Upload {

    /** 与取回端一致的单对象硬上限，超过直接拒。 */
    const val MAX_BYTES = 256L * 1024 * 1024

    /** 超过这个大小先弹一次确认（手机流量上传较慢）。 */
    const val LARGE_CONFIRM_BYTES = 20L * 1024 * 1024

    /** 与取回端 Rust IMAGE_EXTS + VIDEO_EXTS 完全一致的那套扩展名。 */
    val ALLOWED_EXTS = setOf(
        "jpg", "jpeg", "png", "webp", "gif", "heic",
        "mp4", "mov", "m4v", "webm", "mkv",
    )

    /**
     * 与 Rust normalize_config 同构的前置校验；返回 null 表示可用。
     * 空 prefix 必须挡住：空前缀会把整个桶都当成待取回对象。
     */
    fun validateConfig(config: R2UploadConfig): String? {
        val account = config.accountId.trim().lowercase()
        if (account.length != 32 || !account.all { it.isDigit() || it in 'a'..'f' }) {
            return "Account ID 应为 32 位十六进制字符串"
        }
        val bucket = config.bucket.trim()
        if (bucket.length < 3 || bucket.length > 63 ||
            !bucket.all { it.isLowerCase() || it.isDigit() || it == '-' || it == '.' }
        ) {
            return "Bucket 名称不合法（小写字母 / 数字 / - / .，3~63 位）"
        }
        if (normalizedPrefix(config.prefix).isEmpty()) {
            return "请先填前缀，不要把整个桶都当成待取回对象"
        }
        if (config.accessKeyId.trim().isEmpty() || config.secretAccessKey.isEmpty()) {
            return "请填写 Access Key ID 与 Secret Access Key"
        }
        return null
    }

    /** 去掉首尾空白与首尾斜杠后补恰好一个尾斜杠，规范成可直接拼文件名的值。 */
    fun normalizedPrefix(raw: String): String {
        val trimmed = raw.trim().trimStart('/').trimEnd('/')
        return if (trimmed.isEmpty()) "" else "$trimmed/"
    }

    /** 完整 key = 规范化前缀 + 文件名。 */
    fun fullKey(config: R2UploadConfig, fileName: String): String =
        normalizedPrefix(config.prefix) + fileName

    /** 从相册返回的显示名里取扩展名（小写，无点）。取不到返回空串。 */
    fun extensionOf(displayName: String?): String {
        val name = displayName?.trim().orEmpty()
        val dot = name.lastIndexOf('.')
        if (dot < 0 || dot == name.length - 1) return ""
        return name.substring(dot + 1).lowercase()
    }

    /** 显示名没有扩展名时，用 ContentResolver 的 MIME 类型补（极少数系统相册才需要）。 */
    fun mimeToExtension(mime: String?): String = when (mime?.lowercase()) {
        "image/jpeg" -> "jpg"
        "image/png" -> "png"
        "image/webp" -> "webp"
        "image/gif" -> "gif"
        "image/heic" -> "heic"
        "video/mp4" -> "mp4"
        "video/quicktime" -> "mov"
        "video/webm" -> "webm"
        else -> ""
    }

    fun extensionAllowed(ext: String): Boolean = ext.lowercase() in ALLOWED_EXTS

    fun contentTypeFor(ext: String): String = when (ext.lowercase()) {
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        "heic" -> "image/heic"
        "mp4" -> "video/mp4"
        "mov" -> "video/quicktime"
        "m4v" -> "video/x-m4v"
        "webm" -> "video/webm"
        "mkv" -> "video/x-matroska"
        else -> "application/octet-stream"
    }

    /**
     * 文件名：`IMG_yyyyMMdd_HHmmss_<4 位随机>.ext`。
     * 随机后缀挡掉「同一秒内两张照片」互相覆盖（S3 PutObject 是覆盖语义）。
     * 时间优先用拍摄时间，没有就用现在。
     */
    fun buildKeyName(takenAtUnix: Long?, nowMillis: Long, randomSuffix: String, ext: String): String {
        val millis = if (takenAtUnix != null && takenAtUnix > 0L) {
            takenAtUnix * 1000L
        } else {
            nowMillis
        }
        val stamp = DateTimeFormatter.ofPattern("yyyyMMdd'_'HHmmss")
            .format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))
        return "IMG_${stamp}_${randomSuffix}.$ext"
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = listOf("B", "KB", "MB", "GB")
        var value = bytes.toDouble()
        var index = 0
        while (value >= 1024 && index < units.size - 1) {
            value /= 1024
            index++
        }
        val text = if (index == 0) value.toLong().toString() else "%.1f".format(value)
        return "$text ${units[index]}"
    }
}
