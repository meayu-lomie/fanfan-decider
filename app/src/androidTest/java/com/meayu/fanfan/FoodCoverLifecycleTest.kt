package com.meayu.fanfan

import android.graphics.Bitmap
import android.graphics.Color
import android.util.TypedValue
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.meayu.fanfan.ui.common.FoodCoverCache
import com.meayu.fanfan.ui.common.FoodCoverImage
import java.io.File
import java.io.FileOutputStream
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 封面 Bitmap 生命周期回归测试（针对 vivo Android 16 上 dropbox 抓到的
 * `java.lang.RuntimeException: Canvas: trying to use a recycled bitmap` in BitmapPainter.onDraw）。
 *
 * 根因场景：解码出的 Bitmap 同时放进全局 FoodCoverCache 和组件本地引用，
 * 组件离开组合（DisposableEffect.onDispose）或换封面时把本地引用 recycle 掉，
 * 导致缓存和别的正在显示它的组件拿到已回收位图，下一帧绘制直接崩。
 */
@RunWith(AndroidJUnit4::class)
class FoodCoverLifecycleTest {

    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private var activity: CoverTestActivity? = null
    private val createdFiles = mutableListOf<File>()

    private fun makeCoverFile(name: String, color: Int): File {
        val ctx = instrumentation.targetContext
        val dir = File(ctx.filesDir, "covers_test").apply { if (!exists()) mkdirs() }
        val file = File(dir, name)
        FileOutputStream(file).use { out ->
            val bmp = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(color)
            bmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
            bmp.recycle()
        }
        createdFiles.add(file)
        return file
    }

    private fun targetPx(dp: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, dp.toFloat(), instrumentation.targetContext.resources.displayMetrics,
    ).toInt()

    private fun pumpUi(ms: Long = 450) {
        Thread.sleep(ms)
        instrumentation.waitForIdleSync()
        Thread.sleep(80)
        instrumentation.waitForIdleSync()
    }

    private fun launchCoverContent(content: @Composable (stepState: MutableState<Int>) -> Unit): Pair<CoverTestActivity, MutableState<Int>> {
        lateinit var stateRef: MutableState<Int>
        CoverTestActivity.content = {
            val s = remember { mutableStateOf(0) }
            stateRef = s
            content(s)
        }
        val intent = android.content.Intent(instrumentation.targetContext, CoverTestActivity::class.java).apply {
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val act = instrumentation.startActivitySync(intent) as CoverTestActivity
        activity = act
        instrumentation.waitForIdleSync()
        Thread.sleep(200)
        instrumentation.waitForIdleSync()
        pumpUi()
        return act to stateRef
    }

    @After
    fun tearDown() {
        CoverTestActivity.content = null
        activity?.let { act ->
            runCatching { instrumentation.runOnMainSync { act.finish() } }
        }
        instrumentation.waitForIdleSync()
        createdFiles.forEach { runCatching { it.delete() } }
        createdFiles.clear()
    }

    @Test
    fun 缓存绝不把已回收的Bitmap交给调用方() {
        val cache = FoodCoverCache(maxBytes = 1024 * 1024)
        val bmp = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
        cache.put("k", bmp)
        assertSame(bmp, cache.getUsable("k"))
        // 模拟外部或历史残留把位图回收了
        bmp.recycle()
        assertNull("已回收的位图不能再从缓存返回", cache.getUsable("k"))
        assertNull("第二次读取仍应为 null", cache.getUsable("k"))
        cache.evictAll()
    }

    @Test
    fun 离开组合后缓存里的封面不能被回收且再次命中可正常绘制() {
        val cache = FoodCoverCache.get()
        cache.evictAll()
        val f1 = makeCoverFile("c1.jpg", Color.rgb(200, 70, 100))
        val dp = 44
        val key1 = FoodCoverCache.keyFor(f1, targetPx(dp))

        val (_, state) = launchCoverContent { s ->
            when (s.value) {
                0 -> FoodCoverImage(coverUri = f1.absolutePath, name = "红烧肉", sampleTargetDp = 44.dp)
                2 -> FoodCoverImage(coverUri = f1.absolutePath, name = "红烧肉", sampleTargetDp = 44.dp)
                else -> Box {}
            }
        }

        // step 0：首次解码进缓存并显示
        pumpUi(700)
        val cachedAfterLoad = cache.get(key1)
        assertNotNull("封面解码后应进入缓存", cachedAfterLoad)
        assertFalse("正在显示/缓存的位图不应被回收", cachedAfterLoad!!.isRecycled)

        // step 1：切走（触发 DisposableEffect.onDispose）——旧实现这里会把缓存里的位图回收掉！
        instrumentation.runOnMainSync { state.value = 1 }
        pumpUi(500)
        val cachedAfterDispose = cache.get(key1)
        assertNotNull("离开组合不应把共享缓存清空", cachedAfterDispose)
        assertFalse("离开组合后缓存位图不能被 recycle（根因回归断言）", cachedAfterDispose!!.isRecycled)

        // step 2：再次进入命中缓存并绘制，不能出现 Canvas: trying to use a recycled bitmap
        instrumentation.runOnMainSync { state.value = 2 }
        pumpUi(700)
        val cachedAfterHit = cache.get(key1)
        assertNotNull(cachedAfterHit)
        assertFalse(cachedAfterHit!!.isRecycled)
        assertTrue(activity!!.isFinishing.not())
    }

    @Test
    fun 同一位置切换封面路径不能回收上一张仍共享在缓存里的位图() {
        val cache = FoodCoverCache.get()
        cache.evictAll()
        val f1 = makeCoverFile("a.jpg", Color.rgb(180, 90, 60))
        val f2 = makeCoverFile("b.jpg", Color.rgb(60, 120, 180))
        val dp = 44
        val key1 = FoodCoverCache.keyFor(f1, targetPx(dp))
        val key2 = FoodCoverCache.keyFor(f2, targetPx(dp))

        val (_, state) = launchCoverContent { s ->
            FoodCoverImage(
                coverUri = if (s.value == 0) f1.absolutePath else f2.absolutePath,
                name = "封面",
                sampleTargetDp = 44.dp,
            )
        }
        pumpUi(700)
        assertNotNull(cache.get(key1))

        // step 1：同一个组合槽位换 coverUri（不走缓存命中新图也要覆盖旧图路径）
        instrumentation.runOnMainSync { state.value = 1 }
        pumpUi(800)
        val oldCached = cache.get(key1)
        assertNotNull("旧封面的缓存条目不应被替换清空", oldCached)
        assertFalse("切换封面时不能把仍被缓存持有的旧位图 recycle", oldCached!!.isRecycled)
        val newCached = cache.get(key2)
        assertNotNull(newCached)
        assertFalse(newCached!!.isRecycled)
    }
}
