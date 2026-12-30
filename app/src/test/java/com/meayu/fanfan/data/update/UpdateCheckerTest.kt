package com.meayu.fanfan.data.update

import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.URL
import java.security.MessageDigest

/** 用本地 HttpServer 验证清单解析、版本比较、下载与 sha256 校验（真网络不进单测）。 */
class UpdateCheckerTest {
    private lateinit var server: HttpServer
    private lateinit var baseUrl: String
    private lateinit var tmpDir: File
    private var apkBytes: ByteArray = byteArrayOf()
    private var manifestJson: String = ""
    private var apkStatus: Int = 200
    private var manifestStatus: Int = 200

    @Before
    fun setUp() {
        tmpDir = File(System.getProperty("java.io.tmpdir"), "fanfan-update-test-${System.nanoTime()}")
        tmpDir.mkdirs()
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/fanfan-latest.json") { exchange ->
            val body = manifestJson.toByteArray(Charsets.UTF_8)
            exchange.sendResponseHeaders(manifestStatus, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.createContext("/app.apk") { exchange ->
            exchange.sendResponseHeaders(apkStatus, apkBytes.size.toLong())
            exchange.responseBody.use { it.write(apkBytes) }
        }
        server.start()
        baseUrl = "http://127.0.0.1:${server.address.port}"
    }

    @After
    fun tearDown() {
        server.stop(0)
        tmpDir.deleteRecursively()
    }

    private fun checker(): UpdateChecker = UpdateChecker(
        manifestUrl = "$baseUrl/fanfan-latest.json",
        openConnection = { URL(it).openConnection() as HttpURLConnection },
    )

    private fun fakeManifest(version: String, sha: String = sha256(apkBytes), apkUrl: String = "$baseUrl/app.apk"): String =
        """{"version":"$version","notes":"测试说明","pubDate":"","apkUrl":"$apkUrl","sha256":"$sha","size":${apkBytes.size}}"""

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    @Test
    fun version_comparison_is_numeric_by_segment() {
        assertTrue(isNewerVersion("1.3.2", "1.3.1"))
        assertTrue(isNewerVersion("1.10.0", "1.9.9"))
        assertTrue(isNewerVersion("2.0", "1.9.9"))
        assertTrue(isNewerVersion("v1.3.2", "1.3.1"))
        assertFalse(isNewerVersion("1.3.1", "1.3.1"))
        assertFalse(isNewerVersion("1.3.0", "1.3.1"))
        assertFalse(isNewerVersion("", "1.3.1"))
    }

    @Test
    fun check_returns_available_when_remote_is_newer() = runBlocking {
        apkBytes = "fake-apk-content".toByteArray()
        manifestJson = fakeManifest("1.3.2")
        val result = checker().checkForUpdate("1.3.1")
        assertTrue(result is UpdateCheckResult.Available)
        val m = (result as UpdateCheckResult.Available).manifest
        assertEquals("1.3.2", m.version)
        assertEquals("测试说明", m.notes)
    }

    @Test
    fun check_returns_up_to_date_and_rejects_placeholder_without_apk() = runBlocking {
        apkBytes = "fake-apk-content".toByteArray()
        manifestJson = fakeManifest("1.3.1")
        assertEquals(UpdateCheckResult.UpToDate, checker().checkForUpdate("1.3.1"))

        manifestJson = """{"version":"1.3.2","apkUrl":"","sha256":"","size":0}"""
        try {
            checker().checkForUpdate("1.3.1")
            fail("占位清单应当失败，不能当作可更新")
        } catch (e: IOException) {
            assertTrue(e.message!!.contains("还没发布安装包"))
        }
    }

    @Test
    fun download_verifies_sha256_and_reuses_valid_file() = runBlocking {
        apkBytes = "fake-apk-content-for-hash-check".toByteArray()
        val c = checker()
        val m = com.meayu.fanfan.data.update.FanfanUpdateManifest(
            version = "1.3.2", apkUrl = "$baseUrl/app.apk", sha256 = sha256(apkBytes), size = apkBytes.size.toLong(),
        )
        val updatesDir = File(tmpDir, "updates")
        val file = c.downloadApk(m, updatesDir)
        assertEquals("weiqian-1.3.2.apk", file.name)
        assertEquals(apkBytes.toList(), file.readBytes().toList())
        assertEquals(file, c.downloadedApk(updatesDir, "1.3.2"))

        // 复用已下载的合法文件：即使服务器已关掉也不再请求
        assertEquals(file, c.downloadApk(m, updatesDir))

        // sha256 不匹配必须删掉临时文件、不能留下伪成功产物
        val bad = m.copy(sha256 = "0".repeat(64))
        try {
            c.downloadApk(bad, File(tmpDir, "bad-updates"))
            fail("sha256 不匹配应当失败")
        } catch (e: IOException) {
            assertTrue(e.message!!.contains("sha256"))
        }
        assertEquals(0, File(tmpDir, "bad-updates").listFiles()?.size ?: 0)
    }

    @Test
    fun http_errors_are_not_swallowed() = runBlocking {
        apkBytes = "x".toByteArray()
        manifestJson = fakeManifest("1.3.2")
        manifestStatus = 404
        try {
            checker().checkForUpdate("1.3.1")
            fail("HTTP 404 应当抛错")
        } catch (e: IOException) {
            assertTrue(e.message!!.contains("HTTP 404"))
        }
    }
}
