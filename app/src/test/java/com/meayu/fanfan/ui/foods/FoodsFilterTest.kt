package com.meayu.fanfan.ui.foods

import com.meayu.fanfan.data.room.Food
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodsFilterTest {

    private fun food(
        id: Long,
        name: String = "食物$id",
        category: String = "米饭",
        tags: String = "",
        favorite: Boolean = false,
        blocked: Boolean = false,
    ) = Food(
        id = id,
        name = name,
        category = category,
        mealTypes = 0,
        tags = tags,
        kind = "dish",
        priceLevel = 2,
        spicy = 0,
        seedKey = null,
        isCustom = true,
        isFavorite = favorite,
        isBlocked = blocked,
        lastEatenAt = null,
        eatenCount = 0,
        createdAt = 0L,
    )

    @Test
    fun `收藏 tab 不含已封印的`() {
        val foods = listOf(
            food(1, favorite = true),
            food(2, favorite = true, blocked = true),
        )
        val result = filterFoods(foods, "", null, FoodsTab.FAVORITE)
        assertEquals(listOf(1L), result.map { it.id })
    }

    @Test
    fun `全部 tab 不含已封印的，封印 tab 只含已封印的`() {
        val foods = listOf(food(1), food(2, blocked = true))
        assertEquals(listOf(1L), filterFoods(foods, "", null, FoodsTab.ALL).map { it.id })
        assertEquals(listOf(2L), filterFoods(foods, "", null, FoodsTab.BLOCKED).map { it.id })
    }

    @Test
    fun `搜索去前后空格且命中分类`() {
        val foods = listOf(food(1, name = "番茄面", category = "面食"), food(2, name = "米饭"))
        assertEquals(listOf(1L), filterFoods(foods, "  面食  ", null, FoodsTab.ALL).map { it.id })
        assertTrue(filterFoods(foods, "不存在的菜", null, FoodsTab.ALL).isEmpty())
    }
}
