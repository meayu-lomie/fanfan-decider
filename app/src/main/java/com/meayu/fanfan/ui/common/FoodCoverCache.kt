package com.meayu.fanfan.ui.common

import android.graphics.Bitmap
import android.util.LruCache
import java.io.File

/**
 * 封面 Bitmap 内存 LRU（P1-5）：避免列表滚动每次重解码。
 * 固定上限 8MB；位图不手动 recycle，由 LruCache 逐出 + GC 回收（键 Uri+targetPx+fileLength）。
 */
class FoodCoverCache(maxBytes: Int = 8 * 1024 * 1024) : LruCache<String, Bitmap>(maxBytes) {

    // 用 Java 字段 width×height×4（ARGB_8888）估算大小：getByteCount() 是位图被回收后才归零的 native 值，
    // 一旦外部有回收会让 sizeOf 前后不一致、trimToSize 抛 IllegalStateException；width/height 不随 recycle 改变。
    override fun sizeOf(key: String, value: Bitmap): Int = value.width * value.height * 4

    /** LruCache.get 是 final 不能覆写：业务取图统一走这里，保证绝不返回已回收的位图。 */
    fun getUsable(key: String): Bitmap? {
        val value = super.get(key) ?: return null
        if (value.isRecycled) {
            // 防御：已回收位图绝不发给绘制层；sizeOf 用 width/height 计算，这里 remove 不会破坏 LruCache 记账。
            remove(key)
            return null
        }
        return value
    }

    companion object {
        @Volatile private var INSTANCE: FoodCoverCache? = null

        fun get(): FoodCoverCache {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: FoodCoverCache().also { INSTANCE = it }
            }
        }

        fun keyFor(file: File, targetPx: Int?): String = "${file.absolutePath}__${targetPx ?: 0}__${file.length()}"
    }
}
