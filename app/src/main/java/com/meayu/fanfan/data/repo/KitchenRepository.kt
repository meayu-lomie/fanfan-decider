package com.meayu.fanfan.data.repo

import com.meayu.fanfan.data.room.AppDatabase
import com.meayu.fanfan.data.room.Food
import com.meayu.fanfan.data.room.KitchenDish
import com.meayu.fanfan.domain.KitchenChef
import kotlinx.coroutines.flow.Flow

/**
 * 小厨房的写入口（0.9.7 起）。
 * 从食物库一键加入时：同名菜已在小厨房就不再重复建，只报一句；
 * 否则以“两个都会”起手、难度简单、耗时未填、食材做法留空建一条，
 * 用户在小厨房编辑页里再补——一键加入不该逼用户当场填完做法。
 */
class KitchenRepository(private val db: AppDatabase) {

    private val dao get() = db.kitchenDishDao()

    fun observeAll(): Flow<List<KitchenDish>> = dao.observeAll()

    suspend fun get(id: Long): KitchenDish? = dao.getById(id)

    suspend fun save(dish: KitchenDish): Long {
        val now = System.currentTimeMillis()
        if (dish.id == 0L) {
            return dao.insert(dish.copy(createdAt = if (dish.createdAt == 0L) now else dish.createdAt))
        }
        val existing = dao.getById(dish.id)
            ?: throw IllegalStateException("要保存的小厨房菜已经不在库里了")
        val merged = dish.copy(
            lastCookedAt = existing.lastCookedAt,
            cookedCount = existing.cookedCount,
            createdAt = existing.createdAt,
            sourceFoodId = existing.sourceFoodId,
        )
        if (dao.update(merged) == 0) {
            throw IllegalStateException("保存没有写进任何一行")
        }
        return dish.id
    }

    suspend fun delete(dish: KitchenDish) = dao.delete(dish)

    suspend fun markCooked(id: Long) = dao.markCooked(id, System.currentTimeMillis())

    suspend fun restoreCookedState(id: Long, lastCookedAt: Long?, cookedCount: Int) =
        dao.restoreCookedState(id, lastCookedAt, cookedCount)

    /** 返回 null 表示已存在（调用方提示“已经有了”），否则返回新 id。 */
    suspend fun addFromFood(food: Food): Long? {
        if (dao.getByName(food.name) != null) return null
        return dao.insert(
            KitchenDish(
                name = food.name,
                chef = KitchenChef.BOTH,
                difficulty = 1,
                minutes = 0,
                ingredients = "",
                steps = "",
                sourceFoodId = food.id,
                createdAt = System.currentTimeMillis(),
            ),
        )
    }
}
