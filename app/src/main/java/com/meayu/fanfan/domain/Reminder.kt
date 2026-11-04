package com.meayu.fanfan.domain

import java.time.LocalTime

/**
 * 饭点提醒，路线 A：只在 App 内出横幅（见 docs/03 §2）。
 * 路线 B 的系统推送（0.6.0 已交付）是另一套独立提醒：横幅上点“稍后再说”
 * 只关当天的横幅，不会取消同顿的推送；推送点开会带餐次回到首页。
 * 两套提醒的关闭状态不互通，这是有意分开的设计，文档里写明，不假装已统一。
 *
 * 窗口比餐次预选区间窄，特意收窄：
 * - 餐次预选是 05:00–10:00 早餐、10:00–14:00 午餐、14:00–21:00 晚餐、21:00–05:00 夜宵，
 *   按那个区间，14:00 就会提醒晚饭，太早；02:00 还会提醒夜宵，半夜不该提醒。
 * - 提醒窗口定为：早餐 07:30–09:30、午餐 11:00–13:30、晚餐 17:00–20:00、夜宵 21:00–23:30。
 *   窗口外一律不提醒，窗口内才判断“今天这顿有没有记录、有没有被关闭过”。
 * 纯函数：不读 DB、不读时钟，时间与记录状态都由调用方传进来，方便单测。
 */
object ReminderWindows {
    val BREAKFAST_START = LocalTime.of(7, 30)
    val BREAKFAST_END = LocalTime.of(9, 30)
    val LUNCH_START = LocalTime.of(11, 0)
    val LUNCH_END = LocalTime.of(13, 30)
    val DINNER_START = LocalTime.of(17, 0)
    val DINNER_END = LocalTime.of(20, 0)
    val LATE_NIGHT_START = LocalTime.of(21, 0)
    val LATE_NIGHT_END = LocalTime.of(23, 30)
}

/** 当前时间落在哪个提醒窗口里，窗口外返回 null（不提醒）。 */
fun reminderMealAt(time: LocalTime): Int? = when {
    time >= ReminderWindows.BREAKFAST_START && time <= ReminderWindows.BREAKFAST_END -> MealBits.BREAKFAST
    time >= ReminderWindows.LUNCH_START && time <= ReminderWindows.LUNCH_END -> MealBits.LUNCH
    time >= ReminderWindows.DINNER_START && time <= ReminderWindows.DINNER_END -> MealBits.DINNER
    time >= ReminderWindows.LATE_NIGHT_START && time <= ReminderWindows.LATE_NIGHT_END -> MealBits.LATE_NIGHT
    else -> null
}

/**
 * 该不该显示横幅：窗口内 + 今天这顿没记录 + 今天这顿没被关闭过，三条全满足才显示。
 * “关闭过”是按餐次+日期记的：午饭点了稍后再说，只关掉今天的午饭，晚饭窗口到了还会再提醒。
 */
fun shouldShowReminder(
    mealBit: Int?,
    hasRecordToday: Boolean,
    dismissed: Boolean,
): Boolean = mealBit != null && !hasRecordToday && !dismissed
