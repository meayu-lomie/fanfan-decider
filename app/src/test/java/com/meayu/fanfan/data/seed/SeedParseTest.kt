package com.meayu.fanfan.data.seed

import com.meayu.fanfan.domain.FoodKind
import com.meayu.fanfan.domain.MealBits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 用真实的 docs/foods_seed.json 校验数据契约（docs/04 §6），
 * 不依赖设备，`./gradlew test` 就能跑。
 */
class SeedParseTest {

    private val seedFile = File("../docs/foods_seed.json")

    private fun load(): SeedFile {
        assertTrue("找不到种子文件：${seedFile.absolutePath}", seedFile.exists())
        return seedJson.decodeFromString(seedFile.readText())
    }

    @Test
    fun `种子文件能解析且条数正确`() {
        val seed = load()
        assertEquals(1, seed.meta.seedVersion)
        assertEquals(50, seed.foods.size)
    }

    @Test
    fun `seedKey 唯一且格式合规`() {
        val keys = load().foods.map { it.seedKey }
        assertEquals("seedKey 有重复", keys.size, keys.toSet().size)
        keys.forEach { key ->
            assertTrue("seedKey 格式不对：$key", Regex("[a-z0-9_]+").matches(key))
        }
    }

    @Test
    fun `名称不重复且必填字段非空`() {
        val foods = load().foods
        val names = foods.map { it.name }
        assertEquals("名称有重复", names.size, names.toSet().size)
        foods.forEach {
            assertTrue("名称为空：${it.seedKey}", it.name.isNotBlank())
            assertTrue("分类为空：${it.seedKey}", it.category.isNotBlank())
            assertTrue("价格档越界：${it.seedKey}", it.priceLevel in 1..3)
            assertTrue("辣度越界：${it.seedKey}", it.spicy in 0..3)
            assertTrue("kind 非法：${it.seedKey}", it.kind == FoodKind.DISH || it.kind == FoodKind.BRAND)
        }
    }

    @Test
    fun `餐次中文能映射成位标志`() {
        assertEquals(MealBits.NONE, MealBits.ofLabels(emptyList()))
        assertEquals(MealBits.BREAKFAST, MealBits.ofLabels(listOf("早")))
        assertEquals(MealBits.LUNCH or MealBits.DINNER, MealBits.ofLabels(listOf("午", "晚")))
        assertEquals(15, MealBits.ofLabels(listOf("早", "午", "晚", "夜")))
    }

    @Test
    fun `分类只出现在固定 8 类里`() {
        val allowed = setOf("米饭", "面食", "粉类", "火锅烧烤", "快餐便当", "轻食沙拉", "甜品饮品", "其他")
        load().foods.forEach {
            assertTrue("分类越界：${it.seedKey} -> ${it.category}", it.category in allowed)
        }
    }

    @Test
    fun `每类至少 4 条且标签受控`() {
        val foods = load().foods
        val byCategory = foods.groupBy { it.category }
        byCategory.forEach { (category, items) ->
            assertTrue("分类 $category 只有 ${items.size} 条", items.size >= 4)
        }

        val vocabulary = setOf(
            "清淡", "辣", "重口", "便宜", "外卖", "食堂", "早餐",
            "减脂", "汤", "面食", "粉", "快餐", "下饭", "甜品", "约会", "一人食",
        )
        foods.flatMap { it.tags }.forEach { tag ->
            assertTrue("标签不在受控词表里：$tag", tag in vocabulary)
        }
        assertFalse(foods.all { it.tags.isEmpty() })
    }

    @Test
    fun `早餐池与夜宵池都不为空`() {
        val foods = load().foods
        assertTrue(foods.any { "早" in it.mealTypes })
        assertTrue(foods.any { "夜" in it.mealTypes })
    }
}
