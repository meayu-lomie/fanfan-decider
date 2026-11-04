package com.meayu.fanfan.domain

import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderTest {

    @Test
    fun `窗口内映射到对应餐次窗口外不提醒`() {
        assertEquals(MealBits.BREAKFAST, reminderMealAt(LocalTime.of(8, 0)))
        assertEquals(MealBits.LUNCH, reminderMealAt(LocalTime.of(11, 30)))
        assertEquals(MealBits.DINNER, reminderMealAt(LocalTime.of(18, 0)))
        assertEquals(MealBits.LATE_NIGHT, reminderMealAt(LocalTime.of(22, 0)))
        // 14:00 按餐次预选是晚餐，但提醒窗口还没到晚饭，不能提醒。
        assertNull(reminderMealAt(LocalTime.of(14, 0)))
        // 半夜 02:00 按餐次预选是夜宵，但提醒窗口已过，不能提醒。
        assertNull(reminderMealAt(LocalTime.of(2, 0)))
    }

    @Test
    fun `窗口边界包含端点`() {
        assertEquals(MealBits.LUNCH, reminderMealAt(LocalTime.of(11, 0)))
        assertEquals(MealBits.LUNCH, reminderMealAt(LocalTime.of(13, 30)))
        assertNull(reminderMealAt(LocalTime.of(13, 31)))
    }

    @Test
    fun `今天这顿已记或已关闭就不显示`() {
        assertTrue(shouldShowReminder(MealBits.LUNCH, hasRecordToday = false, dismissed = false))
        assertFalse(shouldShowReminder(MealBits.LUNCH, hasRecordToday = true, dismissed = false))
        assertFalse(shouldShowReminder(MealBits.LUNCH, hasRecordToday = false, dismissed = true))
        assertFalse(shouldShowReminder(null, hasRecordToday = false, dismissed = false))
    }
}
