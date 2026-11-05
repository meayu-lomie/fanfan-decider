package com.meayu.fanfan.domain

import com.meayu.fanfan.data.room.KitchenDish
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class KitchenRecommendTest {

    private fun dish(id: Long, name: String = "dish$id", chef: String = "both", lastCookedAt: Long? = null) = KitchenDish(
        id = id, name = name, chef = chef, difficulty = 1, minutes = 0,
        ingredients = "", steps = "", sourceFoodId = null, lastCookedAt = lastCookedAt, cookedCount = 0, createdAt = 0L,
    )

    @Test
    fun `忌口硬过滤空池返回 null`() {
        val dishes = listOf(dish(1, "香菜面"))
        val picked = KitchenRecommend.pickCombinedKitchenDish(dishes, emptySet(), 1_000_000L, Random(1), listOf("香菜"))
        assertNull(picked)
    }

    @Test
    fun `空小厨房返回 null`() {
        assertNull(KitchenRecommend.pickCombinedKitchenDish(emptyList(), emptySet(), 1_000_000L, Random(2), emptyList()))
    }

    @Test
    fun `正常时返回一道`() {
        val dishes = listOf(dish(1), dish(2))
        val picked = KitchenRecommend.pickCombinedKitchenDish(dishes, emptySet(), 1_000_000L, Random(3), emptyList())
        assertNotNull(picked)
        assertTrue(picked!!.id in listOf(1L, 2L))
    }
}
