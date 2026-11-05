package com.meayu.fanfan.ui.common

import android.graphics.Bitmap
import android.util.LruCache
import java.io.File

/**
 * 封面 Bitmap 内存 LRU（P1-5）：避免列表滚动每次重解码。
 * 容量按字节动态：可用内存 1/8，防 OOM。键 Uri+targetPx。
 */
class FoodCoverCache(maxBytes: Int = 8 * 1024 * 1024) : LruCache<String, Bitmap>(maxBytes) {

    override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount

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
