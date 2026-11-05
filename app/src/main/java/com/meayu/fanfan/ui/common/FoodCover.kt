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
 * 占位配色：只作装饰，不承载正文以外的文字（名字首字除外），浅底配深字，对比度够用。
 * 按分类哈希固定取色：同一分类永远同一色，不同分类尽量不同色，列表一眼能区分。
 */
private val placeholderPaletteDark = listOf(
    Color(0xFF7C2D12) to Color(0xFFFFEDD5),
    Color(0xFF14532D) to Color(0xFFDCFCE7),
    Color(0xFF92400E) to Color(0xFFFEF3C7),
    Color(0xFF3730A3) to Color(0xFFE0E7FF),
    Color(0xFF9D174D) to Color(0xFFFCE7F3),
    Color(0xFF0C4A6E) to Color(0xFFE0F2FE),
)

private val placeholderPalette = listOf(
    Color(0xFFFFE3D6) to Color(0xFF7C2D12),
    Color(0xFFE6F4EA) to Color(0xFF1B5E20),
    Color(0xFFFEF3C7) to Color(0xFF92400E),
    Color(0xFFE0E7FF) to Color(0xFF3730A3),
    Color(0xFFFCE7F3) to Color(0xFF9D174D),
    Color(0xFFE0F2FE) to Color(0xFF0C4A6E),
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
