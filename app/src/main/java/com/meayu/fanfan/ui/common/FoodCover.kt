package com.meayu.fanfan.ui.common

import com.meayu.fanfan.domain.Copy
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 占位配色（1.1.0）：只用樱粉同族——玫瑰/樱粉/奶油/梅子深浅，不再出现蓝绿黄彩虹色块；
 * 浅底配深字、深底配浅字，对比度 ≥ 4.5。按分类哈希固定取色，同分类永远同色。
 */
private val placeholderPaletteDark = listOf(
    Color(0xFF3A1E2A) to Color(0xFFF7D6E0),
    Color(0xFF33202C) to Color(0xFFF1C6D7),
    Color(0xFF3A2521) to Color(0xFFF5D3C5),
    Color(0xFF2B1F2E) to Color(0xFFE3C4EA),
    Color(0xFF3D2130) to Color(0xFFF8D3E1),
    Color(0xFF35231F) to Color(0xFFF0D3C8),
)

private val placeholderPalette = listOf(
    Color(0xFFFBE0E8) to Color(0xFF8A2D4D),
    Color(0xFFF6D6E2) to Color(0xFF7A2C49),
    Color(0xFFFCEAE4) to Color(0xFF7C3B2C),
    Color(0xFFF1D9EC) to Color(0xFF6A2A58),
    Color(0xFFFDE8F1) to Color(0xFF93405B),
    Color(0xFFF7E3DC) to Color(0xFF7E3A2E),
)

/**
 * 食物封面：只读应用内部 covers/ 目录里的本地图片，不联网、不加图片库依赖。
 * 路径为空、文件不存在或解码失败时，退回分类占位（名字首字），不崩、不留空白。
 * 尺寸与圆角由调用方通过 modifier 传入；sampleTargetDp 给出显示尺寸后，
 * 按该尺寸采样解码，列表 56dp 的小图不再按 1024px 原图解码，省内存、少卡顿。
 */
@Composable
fun FoodCoverImage(
    coverUri: String?,
    name: String,
    modifier: Modifier = Modifier,
    category: String? = null,
    sampleTargetDp: Dp? = null,
) {
    // state 与 LaunchedEffect 用同一组 key（coverUri, targetPx），避免状态已重置而加载协程没重跑的错位。
    val density = LocalDensity.current
    val targetPx = sampleTargetDp?.let { with(density) { it.toPx().toInt() } }
    var bitmap by remember(coverUri, targetPx) { mutableStateOf<Bitmap?>(null) }

    // Bitmap 生命周期约定（修复「Canvas: trying to use a recycled bitmap」闪退）：
    // Android 8.0（minSdk 26）起 Bitmap 像素内存位于 native 堆并由 ART GC 托管，没有 Java 引用后由 GC 自动回收。
    // 封面位图同时被全局 FoodCoverCache 共享、并被 Compose GraphicsLayer/BitmapPainter 的绘制列表引用：
    // 在 onDispose 或换图时手动 recycle() 会把仍在缓存/正在显示的位图直接失效，下一帧绘制必崩（也会让 LruCache 的
    // byteCount 归 0 导致 sizeOf 记账不一致）。因此这里只把解码结果交给有界 LRU（8MB）与 GC 管理，绝不手动 recycle。
    LaunchedEffect(coverUri, targetPx) {
        val cache = FoodCoverCache.get()
        val cacheKey = if (coverUri != null) FoodCoverCache.keyFor(File(coverUri), targetPx) else null
        if (cacheKey != null) {
            val cached = cache.getUsable(cacheKey)
            if (cached != null) {
                bitmap = cached
                return@LaunchedEffect
            }
        }
        val decoded = withContext(Dispatchers.IO) {
            // 解码失败就当作无封面：占位是刻意设计的兜底，不是伪成功。
            runCatching {
                if (coverUri.isNullOrBlank()) {
                    null
                } else {
                    val file = File(coverUri)
                    if (!file.exists()) {
                        null
                    } else if (targetPx == null || targetPx <= 0) {
                        BitmapFactory.decodeFile(file.absolutePath)
                    } else {
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeFile(file.absolutePath, bounds)
                        val longest = maxOf(bounds.outWidth, bounds.outHeight)
                        // 解码结果保留约 2 倍于显示尺寸，清晰够用，又不按原图全解。
                        var sample = 1
                        while (longest / sample > targetPx * 2 && sample < 16) sample *= 2
                        val options = BitmapFactory.Options().apply { inSampleSize = sample }
                        BitmapFactory.decodeFile(file.absolutePath, options)
                    }
                }
            }.getOrNull()
        }
        if (cacheKey != null && decoded != null) cache.put(cacheKey, decoded)
        bitmap = decoded
    }

    // 绘制兜底：即使有外部原因把位图回收了，也只退回占位，绝不把 recycled Bitmap 交给 Image/BitmapPainter。
    val loaded = bitmap?.takeIf { !it.isRecycled }
    if (loaded != null) {
        Image(
            bitmap = loaded.asImageBitmap(),
            contentDescription = Copy.coverDescText(name),
            modifier = modifier.semantics { contentDescription = Copy.coverDescText(name) },
            contentScale = ContentScale.Crop,
        )
    } else {
        // 深色与否看当前主题的 surface 亮度，不看系统：用户锁定浅色时系统是深色也不能用深色占位。
        val palette = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) {
            placeholderPaletteDark
        } else {
            placeholderPalette
        }
        val (background, foreground) = palette[
            ((category ?: name).hashCode() and Int.MAX_VALUE) % palette.size
        ]
        Box(
            modifier = modifier.background(background),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = name.firstOrNull()?.toString() ?: Copy.PLACEHOLDER_FIRST_CHAR,
                style = MaterialTheme.typography.titleLarge,
                color = foreground,
            )
        }
    }
}
