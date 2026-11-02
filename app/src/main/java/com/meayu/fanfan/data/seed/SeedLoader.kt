package com.meayu.fanfan.data.seed

import android.content.Context
import android.util.Log
import com.meayu.fanfan.data.prefs.SettingsStore
import com.meayu.fanfan.data.room.FoodDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * 首启种子导入。规则见 docs/02-技术设计.md §4：
 * 只在 DB 为空且 seedVersion=0 时导入，且必须跑在 IO 线程，不阻塞首屏。
 */
class SeedLoader(
    private val context: Context,
    private val foodDao: FoodDao,
    private val settings: SettingsStore,
) {

    /** 返回本次导入条数，0 表示跳过。 */
    suspend fun ensureSeeded(): Int = withContext(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        val current = settings.flow.first()
        if (current.seedVersion > 0) return@withContext 0
        if (foodDao.count() > 0) {
            // 库里有数据但没记版本：多半是旧数据，补记版本，不重复导入
            settings.setSeedVersion(readSeed().meta.seedVersion)
            return@withContext 0
        }

        val seed = readSeed()
        val now = System.currentTimeMillis()
        val entities = seed.foods.map { it.toEntity(now) }
        foodDao.insertAll(entities)
        settings.setSeedVersion(seed.meta.seedVersion)
        Log.i(TAG, "种子导入完成：${entities.size} 条，耗时 ${System.currentTimeMillis() - started}ms")
        entities.size
    }

    private fun readSeed(): SeedFile {
        val text = context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() }
        return seedJson.decodeFromString(text)
    }

    private companion object {
        const val TAG = "SeedLoader"
        const val ASSET_NAME = "foods_seed.json"
    }
}
