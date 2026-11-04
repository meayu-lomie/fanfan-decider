package com.meayu.fanfan.domain

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderScheduleTest {

    @Test
    fun `今天这个时间还没过就今天否则明天`() {
        val now = LocalDateTime.of(2026, 11, 3, 10, 0)
        assertEquals(
            LocalDateTime.of(2026, 11, 3, 11, 30),
            nextPushTrigger(11, 30, now),
        )
        assertEquals(
            LocalDateTime.of(2026, 11, 4, 8, 0),
            nextPushTrigger(8, 0, now),
        )
    }

    @Test
    fun `刚好等于现在算明天不算今天`() {
        val now = LocalDateTime.of(2026, 11, 3, 11, 30)
        assertEquals(
            LocalDateTime.of(2026, 11, 4, 11, 30),
            nextPushTrigger(11, 30, now),
        )
    }

    @Test
    fun `推送时间在提醒窗口内`() {
        assertEquals(8 to 0, PushTimes.forMeal(MealBits.BREAKFAST))
        assertEquals(11 to 30, PushTimes.forMeal(MealBits.LUNCH))
        assertEquals(17 to 30, PushTimes.forMeal(MealBits.DINNER))
        assertEquals(21 to 30, PushTimes.forMeal(MealBits.LATE_NIGHT))
        assertEquals(null, PushTimes.forMeal(MealBits.NONE))
    }
}
