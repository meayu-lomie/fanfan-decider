package com.meayu.fanfan.data.repo

import com.meayu.fanfan.data.prefs.SettingsStore
import com.meayu.fanfan.data.room.AppDatabase
import com.meayu.fanfan.data.room.Food
import kotlinx.coroutines.flow.Flow

/**
 * 食物库的写入口。删除的三态规则见 docs/03 §3：
 * - 自定义食物：物理删除（级联删历史）
 * - 种子食物：物理删除 + 记录 removedSeedKeys（恢复菜单时不复活）
 * - 永久封印：只置 isBlocked，保留行与历史
 */
class FoodRepository(
    private val db: AppDatabase,
    private val settings: SettingsStore,
) {

    private val foodDao get() = db.foodDao()

    fun observeAll(): Flow<List<Food>> = foodDao.observeAll()

    suspend fun get(id: Long): Food? = foodDao.getById(id)

    /** 返回新 id（更新时返回原 id）。 */
    suspend fun save(food: Food): Long {
        val now = System.currentTimeMillis()
        if (food.id == 0L) {
            return foodDao.insert(food.copy(createdAt = if (food.createdAt == 0L) now else food.createdAt))
        }
        // 编辑页不持有派生字段，更新时必须以库里为准，否则会把手历史清零
        val existing = foodDao.getById(food.id)
        val merged = food.copy(
            lastEatenAt = existing?.lastEatenAt ?: food.lastEatenAt,
            eatenCount = existing?.eatenCount ?: food.eatenCount,
            createdAt = existing?.createdAt ?: food.createdAt,
            seedKey = existing?.seedKey ?: food.seedKey,
            isCustom = existing?.isCustom ?: food.isCustom,
        )
        foodDao.update(merged)
        return food.id
    }

    suspend fun delete(food: Food) {
        foodDao.delete(food)
        food.seedKey?.let { settings.addRemovedSeedKey(it) }
    }

    suspend fun setFavorite(food: Food, favorite: Boolean) = foodDao.setFavorite(food.id, favorite)

    suspend fun setBlocked(food: Food, blocked: Boolean) = foodDao.setBlocked(food.id, blocked)
}
