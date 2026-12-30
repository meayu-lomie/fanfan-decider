package com.meayu.fanfan.ui.kitchen

import com.meayu.fanfan.data.room.KitchenDish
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
        lastCookedAt: Long? = null,
        ingredients: String = "",
        cookedCount: Int = 0,
    ) = KitchenDish(
        id = id, name = name, difficulty = 1, minutes = 0,
        ingredients = ingredients, steps = "", sourceFoodId = null,
        lastCookedAt = lastCookedAt, cookedCount = cookedCount, createdAt = 0L,
    )

    @Test
    fun `搜索命中菜名或食材`() {
        val dishes = listOf(dish(1, name = "番茄炒蛋", ingredients = "番茄\n鸡蛋"), dish(2, name = "青椒肉丝"))
        assertEquals(listOf(1L), filterKitchenDishes(dishes, "鸡蛋").map { it.id })
        assertEquals(2, filterKitchenDishes(dishes, "").size)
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
    fun `权重只看多久没做`() {
        val never = dish(1)
        val recent = dish(2, lastCookedAt = 1_000L)
        assertEquals(3.0, kitchenWeight(never, 2_000L), 0.001)
        assertEquals(1.0, kitchenWeight(recent, 2_000L), 0.001)
        assertEquals(1.5, kitchenWeight(recent, 8 * 86_400_000L + 1_000L), 0.001)
        assertEquals(2.0, kitchenWeight(recent, 31 * 86_400_000L + 1_000L), 0.001)
    }

    @Test
    fun `统计算菜数次数和拿手菜`() {
        val dishes = listOf(dish(1, cookedCount = 3, lastCookedAt = 100L), dish(2, cookedCount = 5, lastCookedAt = 200L), dish(3))
        val stats = computeKitchenStats(dishes)
        assertEquals(3, stats.totalDishes)
        assertEquals(8, stats.cookedTotal)
        assertEquals(2L, stats.topDish!!.id)
    }
}
