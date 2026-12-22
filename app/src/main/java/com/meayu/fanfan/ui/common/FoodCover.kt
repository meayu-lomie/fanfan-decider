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
import androidx.compose.runtime.DisposableEffect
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
    var bitmap by remember(coverUri, sampleTargetDp) { mutableStateOf<Bitmap?>(null) }
    // 当前 Bitmap 的引用：离开组合或换图时回收旧图，避免列表快速滑动时 native 内存越攒越多。
    // 不能只靠 GC：Bitmap 的 native 内存回收不及时，旧图换下来不 recycle 会先涨一波。
    val currentBitmap = remember { object { var value: Bitmap? = null } }
    // targetPx 必须先算出来再给 DisposableEffect 当 key：写在后面时编译器在它之前
    // 找不到这个名字，报 Unresolved reference 'targetPx'。
    val density = LocalDensity.current
    val targetPx = sampleTargetDp?.let { with(density) { it.toPx().toInt() } }
    DisposableEffect(coverUri, targetPx) {
        onDispose {
            currentBitmap.value?.let { if (!it.isRecycled) it.recycle() }
            currentBitmap.value = null
        }
    }

    LaunchedEffect(coverUri, targetPx) {
        // P1-5 LRU：先查缓存命中直接用
        val cache = FoodCoverCache.get()
        val cacheKey = if (coverUri != null) FoodCoverCache.keyFor(File(coverUri), targetPx) else null
        cacheKey?.let { key -> cache.get(key)?.let { cached -> bitmap = cached; return@LaunchedEffect } }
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
        val old = currentBitmap.value
        // 命中缓存时不 recycle 共享位图（缓存仍持有）
        if (old != null && old !== decoded && !old.isRecycled && cache.get(cacheKey ?: "") !== old) old.recycle()
        currentBitmap.value = decoded
        bitmap = decoded
    }

    val loaded = bitmap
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
