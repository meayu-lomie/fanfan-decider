package com.meayu.fanfan.domain

import com.meayu.fanfan.domain.BatchFoodInput.toFood
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BatchFoodInputTest {

    @Test
    fun `一行一个菜名 默认分类其他 不辣`() {
        val drafts = BatchFoodInput.parse("番茄炒蛋\n红烧肉\n\n  \n")
        assertEquals(listOf("番茄炒蛋", "红烧肉"), drafts.map { it.name })
        assertTrue(drafts.all { it.category == "其他" && it.spicy == 0 })
    }

    @Test
    fun `支持三列与半角全角逗号和制表符`() {
        val drafts = BatchFoodInput.parse(
            "黄焖鸡米饭,米饭,微辣\n麻辣烫，火锅烧烤，3\n兰州拉面\t面食\t2\n凉皮,粉类",
        )
        assertEquals(4, drafts.size)
        assertEquals(BatchFoodDraft("黄焖鸡米饭", "米饭", 1), drafts[0])
        assertEquals(BatchFoodDraft("麻辣烫", "火锅烧烤", 3), drafts[1])
        assertEquals(BatchFoodDraft("兰州拉面", "面食", 2), drafts[2])
        assertEquals(BatchFoodDraft("凉皮", "粉类", 0), drafts[3])
    }

    @Test
    fun `辣度中文与数字都认 非法值回落默认`() {
        val drafts = BatchFoodInput.parse(
            "菜一,米饭,不辣\n菜二,米饭,中辣\n菜三,米饭,特辣\n菜四,米饭,超级辣\n菜五,不存在的分类,1",
        )
        assertEquals(listOf(0, 2, 3, 0, 1), drafts.map { it.spicy })
        assertEquals("其他", drafts.last().category)
    }

    @Test
    fun `重复行只留第一条 过长名字截断`() {
        val long = "菜".repeat(40)
        val drafts = BatchFoodInput.parse("番茄炒蛋\n番茄炒蛋,米饭\n$long")
        assertEquals(2, drafts.size)
        assertEquals("番茄炒蛋", drafts[0].name)
        assertEquals(BatchFoodInput.MAX_NAME_LENGTH, drafts[1].name.length)
    }

    @Test
    fun `解析结果转 Food 是普通自定义菜`() {
        val food = BatchFoodInput.parse("螺蛳粉,粉类,特辣").single().toFood(now = 888L)
        assertEquals("螺蛳粉", food.name)
        assertEquals("粉类", food.category)
        assertEquals(3, food.spicy)
        assertEquals(MealBits.NONE, food.mealTypes)
        assertEquals(PriceLevel.MEDIUM, food.priceLevel)
        assertEquals(FoodKind.DISH, food.kind)
        assertNull(food.seedKey)
        assertTrue(food.isCustom)
        assertEquals(888L, food.createdAt)
    }
}
