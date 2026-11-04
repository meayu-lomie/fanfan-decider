package com.meayu.fanfan.domain

import java.time.LocalDateTime

/**
 * 推送排班的纯计算（路线 B），不碰 AlarmManager、不读时钟，方便单测。
 * 推送时间固定在提醒窗口内：早餐 08:00、午餐 11:30、晚餐 17:30、夜宵 21:30。
 * 下一次触发 = 今天这个时间还没过就今天，否则明天；不做精确闹钟，
 * 实际触发靠 AlarmManager.setAndAllowWhileIdle，系统可能在 Doze 下稍有延迟，
 * 文案和文档里都写“约”，不承诺分秒不差。
 */
object PushTimes {
    val BREAKFAST = 8 to 0
    val LUNCH = 11 to 30
    val DINNER = 17 to 30
    val LATE_NIGHT = 21 to 30

    fun forMeal(mealBit: Int): Pair<Int, Int>? = when (mealBit) {
        MealBits.BREAKFAST -> BREAKFAST
        MealBits.LUNCH -> LUNCH
        MealBits.DINNER -> DINNER
        MealBits.LATE_NIGHT -> LATE_NIGHT
        else -> null
    }
}

fun nextPushTrigger(hour: Int, minute: Int, now: LocalDateTime): LocalDateTime {
    val todayAt = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
    return if (todayAt.isAfter(now)) todayAt else todayAt.plusDays(1)
}
