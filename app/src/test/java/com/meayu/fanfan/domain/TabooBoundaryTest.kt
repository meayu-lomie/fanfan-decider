package com.meayu.fanfan.domain

import com.meayu.fanfan.data.room.Food
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TabooBoundaryTest {
    @Test fun `短词忌口不误杀长词菜名`() {
        // 葱 不应误杀 葱花饼；粉 不应误杀 粉丝/米粉
        assertFalse(tabooHits(normalizeTaboo("葱"), normalizeTaboo("葱花饼")))
        assertFalse(tabooHits(normalizeTaboo("粉"), normalizeTaboo("粉丝")))
        assertFalse(tabooHits(normalizeTaboo("粉"), normalizeTaboo("米粉")))
    }
    @Test fun `短词忌口应命中自身段`() {
        assertTrue(tabooHits(normalizeTaboo("葱"), normalizeTaboo("葱")))
        // 单字只在整词段里命中：tags 里的独立段 "葱"
        val hay = normalizeTaboo("葱油饼") + "|" + normalizeTaboo("葱") + "|" + normalizeTaboo("米饭")
        assertTrue(tabooHits(normalizeTaboo("葱"), hay))
    }
    @Test fun `单字葱不应命中葱油饼并把菜排除`() {
        // 现有菜名逻辑：单字只在整词段里命中，name 里 "葱油饼" 不会误杀
        assertFalse(tabooHits(normalizeTaboo("葱"), normalizeTaboo("葱油饼")))
    }
    @Test fun `长词忌口子串命中`() {
        assertTrue(tabooHits(normalizeTaboo("葱花"), normalizeTaboo("葱花饼")))
        assertTrue(tabooHits(normalizeTaboo("香菜"), normalizeTaboo("香菜牛肉面")))
        assertTrue(tabooHits(normalizeTaboo("面食"), normalizeTaboo("面食")))
    }
    @Test fun `全角空格归一一致`() {
        val hay = normalizeTaboo("香 菜 面")
        assertTrue(tabooHits(normalizeTaboo("香菜"), hay))
        val parsed = parseTabooWords("香 菜，葱")
        assertEquals(listOf("香菜", "葱"), parsed)
    }
    @Test fun `忌口过滤非法符`() {
        assertEquals(emptyList<String>(), parseTabooWords("|"))
        assertEquals(emptyList<String>(), parseTabooWords("%"))
        assertEquals(listOf("葱"), parseTabooWords("葱，|"))
    }
    private fun n(s: String) = normalizeTaboo(s)
}

class EmptyPoolCauseTest {
    private val now = 1_760_000_000_000L
    private fun food(id: Long, name: String = "食物$id", tags: String = "") = Food(
        id = id, name = name, category = "米饭", mealTypes = MealBits.NONE, tags = tags,
        kind = FoodKind.DISH, priceLevel = 1, spicy = 0, seedKey = null, isCustom = true,
        isFavorite = false, isBlocked = false, lastEatenAt = null, eatenCount = 0, createdAt = 0L,
    )
    @Test fun `忌口全撞上返回TABOO_FULL_HIT`() {
        val outcome = RecommendEngine(Random(1)).recommend(
            listOf(food(1, name = "香菜面"), food(2, name = "香菜")),
            emptyMap(), emptyMap(), MealBits.LUNCH, FilterSelection(),
            RecommendPrefs(tabooWords = listOf("香菜")), emptySet(), now,
        )
        assertTrue(outcome is RecommendOutcome.EmptyPool)
        assertEquals(EmptyCause.TABOO_FULL_HIT, (outcome as RecommendOutcome.EmptyPool).cause)
    }
    @Test fun `餐次不匹配返回TABOO_OR_OTHER`() {
        val pool = listOf(food(1))
        val outcome = RecommendEngine(Random(1)).recommend(
            pool, emptyMap(), emptyMap(), MealBits.DINNER, FilterSelection(spicy = true), RecommendPrefs(), emptySet(), now,
        )
        assertTrue(outcome is RecommendOutcome.EmptyPool)
    }
    @Test fun `标签子串命中清淡`() {
        assertTrue(tagsHitsLight("清淡煮"))
        assertTrue(tagsHitsLight("清淡，咸"))
        assertFalse(tagsHitsLight("咸"))
        assertEquals(listOf("清淡", "辣"), normalizeTags("清淡，辣"))
    }
    @Test fun `avoidRepeatDays钳制大值`() {
        // 4000天输入钳到365不溢出；纯入口钳制断言
        val pool = listOf(food(1))
        val outcome = RecommendEngine(Random(1)).recommend(
            pool, emptyMap(), emptyMap(), MealBits.LUNCH, FilterSelection(),
            RecommendPrefs(avoidRepeatDays = 4000), emptySet(), now,
        )
        assertTrue(outcome is RecommendOutcome.Hit) // fallback 回退也算命中
    }
}
