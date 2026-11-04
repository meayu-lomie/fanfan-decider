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

    suspend fun getByName(name: String): Food? = foodDao.getByName(name)

    /** 返回新 id（更新时返回原 id）。 */
    suspend fun save(food: Food): Long {
        val now = System.currentTimeMillis()
        if (food.id == 0L) {
            return foodDao.insert(food.copy(createdAt = if (food.createdAt == 0L) now else food.createdAt))
        }
        // 编辑页不持有派生字段，更新时必须以库里为准，否则会把手历史清零
        val existing = foodDao.getById(food.id)
            ?: throw IllegalStateException("要保存的食物已经不在库里了")
        val merged = food.copy(
            lastEatenAt = existing.lastEatenAt,
            eatenCount = existing.eatenCount,
            createdAt = existing.createdAt,
            seedKey = existing.seedKey,
            isCustom = existing.isCustom,
        )
        // update 返回 0 行时必须报错，不能让编辑页谎报保存成功。
        if (foodDao.update(merged) == 0) {
            throw IllegalStateException("保存没有写进任何一行")
        }
        return food.id
    }

    suspend fun delete(food: Food) {
        // 删行和记 removedSeedKeys 跨 Room 与 DataStore，做不到同事务：
        // 先记删除意图再删行，删行失败时意图残留只会导致“恢复菜单时少恢复一个”，
        // 比“删了却没记、恢复时复活”更安全；且删除本身失败时调用方会收到异常，不静默。
        food.seedKey?.let { settings.addRemovedSeedKey(it) }
        foodDao.delete(food)
    }

    suspend fun setFavorite(food: Food, favorite: Boolean) = foodDao.setFavorite(food.id, favorite)

    suspend fun setBlocked(food: Food, blocked: Boolean) = foodDao.setBlocked(food.id, blocked)
}
