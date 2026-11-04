package com.meayu.fanfan.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SelectionMemoryTest {

    @Test
    fun `没存过就不用记住的`() {
        assertNull(resolveInitialSelection(-1, "", "2026-11-03", false, false, false, false, false))
        assertNull(resolveInitialSelection(8, "", "2026-11-03", true, false, false, false, false))
    }

    @Test
    fun `开关关着时昨天的不用今天的用`() {
        assertNull(
            resolveInitialSelection(8, "2026-11-02", "2026-11-03", false, false, false, false, false),
        )
        val remembered = resolveInitialSelection(8, "2026-11-03", "2026-11-03", false, true, false, false, false)
        assertEquals(8, remembered?.mealBit)
        assertEquals(true, remembered?.filters?.light)
    }

    @Test
    fun `开关开着时昨天也用`() {
        val remembered = resolveInitialSelection(8, "2026-11-02", "2026-11-03", true, false, true, false, false)
        assertEquals(8, remembered?.mealBit)
        assertEquals(true, remembered?.filters?.spicy)
    }

    @Test
    fun `矛盾的筛选组合被归一化`() {
        val remembered = resolveInitialSelection(1, "2026-11-03", "2026-11-03", true, true, true, false, false)
        // 清淡优先：清淡与能吃辣同时存进来时，能吃辣被归一化掉。
        assertEquals(true, remembered?.filters?.light)
        assertEquals(false, remembered?.filters?.spicy)
    }
}

class ReviewFixSelectionMemoryTest {

    @Test
    fun `非法与组合餐次位不采用`() {
        val args = { bit: Int -> resolveInitialSelection(bit, "2026-11-03", "2026-11-03", true, false, false, false, true) }
        assertNull(args(3))
        assertNull(args(999))
        assertNull(args(16))
    }
}
