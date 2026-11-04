package com.meayu.fanfan.ui.kitchen

import com.meayu.fanfan.data.room.KitchenDish
import com.meayu.fanfan.domain.KitchenChef
import com.meayu.fanfan.domain.computeKitchenStats
import com.meayu.fanfan.domain.kitchenWeight
import com.meayu.fanfan.domain.pickKitchenDish
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class KitchenTest {

    private fun dish(
        id: Long,
        name: String = "菜$id",
        chef: String = KitchenChef.BOTH,
        lastCookedAt: Long? = null,
        ingredients: String = "",
    ) = KitchenDish(
        id = id, name = name, chef = chef, difficulty = 1, minutes = 0,
        ingredients = ingredients, steps = "", sourceFoodId = null,
        lastCookedAt = lastCookedAt, cookedCount = 0, createdAt = 0L,
    )

    @Test
    fun `主厨筛选是精确档位`() {
        val dishes = listOf(dish(1, chef = KitchenChef.ME), dish(2, chef = KitchenChef.PARTNER), dish(3, chef = KitchenChef.BOTH))
        assertEquals(listOf(1L), filterKitchenDishes(dishes, "", KitchenChefFilter.ME).map { it.id })
        assertEquals(listOf(3L), filterKitchenDishes(dishes, "", KitchenChefFilter.BOTH).map { it.id })
        assertEquals(3, filterKitchenDishes(dishes, "", KitchenChefFilter.ALL).size)
    }

    @Test
    fun `搜索命中菜名或食材`() {
        val dishes = listOf(dish(1, name = "番茄炒蛋", ingredients = "番茄\n鸡蛋"), dish(2, name = "青椒肉丝"))
        assertEquals(listOf(1L), filterKitchenDishes(dishes, "鸡蛋", KitchenChefFilter.ALL).map { it.id })
    }

    @Test
    fun `今晚自己做换一个不重复轮完才重来`() {
        val dishes = listOf(dish(1), dish(2))
        val first = pickKitchenDish(dishes, emptySet(), 1_000L, Random(42))
        assertTrue(first != null)
        val second = pickKitchenDish(dishes, setOf(first!!.id), 1_000L, Random(42))
        assertEquals(dishes.first { it.id != first.id }.id, second!!.id)
    }

    @Test
    fun `空小厨房推不出东西`() {
        assertEquals(null, pickKitchenDish(emptyList(), emptySet(), 1_000L, Random(1)))
    }
}

class KitchenBatch2Test {

    private fun dish(
        id: Long,
        chef: String = KitchenChef.BOTH,
        lastCookedAt: Long? = null,
        cookedCount: Int = 0,
        ingredients: String = "",
    ) = KitchenDish(
        id = id, name = "菜$id", chef = chef, difficulty = 1, minutes = 0,
        ingredients = ingredients, steps = "", sourceFoodId = null,
        lastCookedAt = lastCookedAt, cookedCount = cookedCount, createdAt = 0L,
    )

    @Test
    fun `忌口是硬过滤撞上的菜不出`() {
        val dishes = listOf(dish(1, ingredients = "香菜"), dish(2, ingredients = "番茄"))
        val picked = pickKitchenDish(dishes, emptySet(), 1_000L, Random(1), tabooWords = listOf("香菜"))
        assertEquals(2L, picked!!.id)
    }

    @Test
    fun `忌口滤空时返回空而不是推撞忌口的菜`() {
        val dishes = listOf(dish(1, ingredients = "香菜"))
        assertEquals(null, pickKitchenDish(dishes, emptySet(), 1_000L, Random(1), tabooWords = listOf("香菜")))
    }

    @Test
    fun `轮换时上次主厨的菜权重减半对面加权`() {
        // 两道菜都刚做过（基础权重都是 1.0），只看轮换乘子：上次是我做的，我的菜 0.5，对面的菜 1.5，两个都会的菜 1.0。
        val me = dish(1, chef = KitchenChef.ME, lastCookedAt = 1_000L)
        val partner = dish(2, chef = KitchenChef.PARTNER, lastCookedAt = 1_000L)
        val both = dish(3, chef = KitchenChef.BOTH, lastCookedAt = 1_000L)
        assertEquals(0.5, kitchenWeight(me, 2_000L, KitchenChef.ME), 0.001)
        assertEquals(1.5, kitchenWeight(partner, 2_000L, KitchenChef.ME), 0.001)
        assertEquals(1.0, kitchenWeight(both, 2_000L, KitchenChef.ME), 0.001)
        assertEquals(1.0, kitchenWeight(me, 2_000L, null), 0.001)
    }

    @Test
    fun `统计算菜数次数和拿手菜`() {
        val dishes = listOf(
            dish(1, chef = KitchenChef.ME, cookedCount = 3, lastCookedAt = 100L),
            dish(2, chef = KitchenChef.PARTNER, cookedCount = 5, lastCookedAt = 200L),
            dish(3, chef = KitchenChef.BOTH, cookedCount = 0),
        )
        val stats = computeKitchenStats(dishes)
        assertEquals(3, stats.totalDishes)
        assertEquals(8, stats.cookedTotal)
        assertEquals(2L, stats.topDish!!.id)
        assertEquals(1, stats.dishesByChef[KitchenChef.ME])
    }
}
