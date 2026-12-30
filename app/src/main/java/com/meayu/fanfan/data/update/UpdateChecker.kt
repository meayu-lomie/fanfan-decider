package com.meayu.fanfan.data.update

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * 更新清单地址：用本仓 Release 的 weiqian-latest.json。
 * 默认全程离线：只有用户在设置里主动点「检查更新」才发起请求。
 */
const val WEIQIAN_UPDATE_MANIFEST_URL =
    "https://github.com/meayu-lomie/fanfan-decider/releases/latest/download/weiqian-latest.json"

@Serializable
data class FanfanUpdateManifest(
    val version: String = "",
    val notes: String = "",
    val pubDate: String = "",
    val apkUrl: String = "",
    val sha256: String = "",
    val size: Long = 0,
)

sealed interface UpdateCheckResult {
    data class Available(val manifest: FanfanUpdateManifest) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
}

internal fun parseVersionParts(raw: String): List<Int> =
    raw.trim().removePrefix("v").split('.').map { part -> part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }

/** 远端版本比当前版本新时返回 true（按 x.y.z 数字逐段比较，缺位按 0）。 */
fun isNewerVersion(remote: String, current: String): Boolean {
    val r = parseVersionParts(remote)
    val c = parseVersionParts(current)
    for (i in 0 until maxOf(r.size, c.size)) {
        val a = r.getOrElse(i) { 0 }
        val b = c.getOrElse(i) { 0 }
        if (a != b) return a > b
    }
    return false
}

class UpdateChecker(
    private val manifestUrl: String = WEIQIAN_UPDATE_MANIFEST_URL,
    private val openConnection: (String) -> HttpURLConnection = { url -> URL(url).openConnection() as HttpURLConnection },
) {
    companion object {
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 20_000
        const val APK_FILE_PREFIX = "weiqian-"
    }

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun checkForUpdate(currentVersion: String): UpdateCheckResult = withContext(Dispatchers.IO) {
        val manifest = fetchManifest()
        if (manifest.apkUrl.isBlank()) {
            throw IOException("更新清单还没发布安装包，请稍后重试")
        }
        if (isNewerVersion(manifest.version, currentVersion)) UpdateCheckResult.Available(manifest)
        else UpdateCheckResult.UpToDate
    }

    private fun fetchManifest(): FanfanUpdateManifest {
        val conn = openConnection(manifestUrl)
        conn.connectTimeout = CONNECT_TIMEOUT_MS
        conn.readTimeout = READ_TIMEOUT_MS
        conn.instanceFollowRedirects = true
        conn.setRequestProperty("Accept", "application/json")
        try {
            val code = conn.responseCode
            if (code != HttpURLConnection.HTTP_OK) throw IOException("检查更新失败（HTTP $code）")
            val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            return try {
                json.decodeFromString(FanfanUpdateManifest.serializer(), text)
            } catch (_: Exception) {
                throw IOException("更新清单格式不正确")
            }
        } finally {
            conn.disconnect()
        }
    }

    /** 已下载好的安装包路径（供「重新安装」复用，不凭版本号猜文件名）。 */
    fun downloadedApk(updatesDir: File, version: String): File =
        File(updatesDir, "$APK_FILE_PREFIX$version.apk")

    /**
     * 下载 APK 到 updatesDir 并校验 sha256（清单提供时）。
     * 先写 .part 临时文件，校验通过后才替换正式文件；已存在且校验通过的正式文件直接复用。
     */
    suspend fun downloadApk(
        manifest: FanfanUpdateManifest,
        updatesDir: File,
        onProgress: (downloaded: Long, total: Long) -> Unit = { _, _ -> },
    ): File = withContext(Dispatchers.IO) {
        updatesDir.mkdirs()
        val target = downloadedApk(updatesDir, manifest.version)
        val expected = manifest.sha256.trim()
        if (target.isFile && target.length() > 0) {
            if (expected.isEmpty() || sha256File(target).equals(expected, ignoreCase = true)) {
                return@withContext target
            }
        }
        val tmp = File(updatesDir, "$APK_FILE_PREFIX${manifest.version}.apk.part")
        val conn = openConnection(manifest.apkUrl)
        conn.connectTimeout = CONNECT_TIMEOUT_MS
        conn.readTimeout = READ_TIMEOUT_MS
        conn.instanceFollowRedirects = true
        try {
            val code = conn.responseCode
            if (code != HttpURLConnection.HTTP_OK) throw IOException("下载安装包失败（HTTP $code）")
            val total = manifest.size.takeIf { it > 0 } ?: conn.contentLengthLong
            var downloaded = 0L
            conn.inputStream.use { input ->
                tmp.outputStream().use { output ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        output.write(buf, 0, n)
                        downloaded += n
                        onProgress(downloaded, total)
                    }
                }
            }
            if (expected.isNotEmpty() && !sha256File(tmp).equals(expected, ignoreCase = true)) {
                tmp.delete()
                throw IOException("安装包校验失败（sha256 不匹配）")
            }
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            target
        } catch (e: IOException) {
            tmp.delete()
            throw e
        } finally {
            conn.disconnect()
        }
    }
}

/** 流式 SHA-256（大安装包不爆内存）。 */
internal fun sha256File(file: File): String {
    val digest = java.security.MessageDigest.getInstance("SHA-256")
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

/** 用 FileProvider 把下载好的 APK 交给系统安装器。 */
fun installApk(context: Context, apkFile: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}

/** 是否已允许「安装未知应用」（Android 8+ 需要用户授权）。 */
fun canInstallPackages(context: Context): Boolean =
    context.packageManager.canRequestPackageInstalls()

/** 打开系统的「安装未知应用」授权页。 */
fun openUnknownAppSourcesSettings(context: Context) {
    val intent = Intent(
        android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        android.net.Uri.parse("package:${context.packageName}"),
    ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    context.startActivity(intent)
}
