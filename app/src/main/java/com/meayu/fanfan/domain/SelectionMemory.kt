package com.meayu.fanfan.domain

/**
 * 餐次与筛选记忆的纯判断（见 docs/03 §2）：
 * - 没存过（lastMealBit < 0 或日期为空）→ 不用记住的，按时间预选。
 * - 跨天开关关着：只有上次日期就是今天，才用记住的；昨天夜里选的夜宵，
 *   今天早上打开不能还停在夜宵。
 * - 跨天开关开着：不管哪天存的，都用记住的。
 * 返回 null 表示“不用记住的”，调用方用按时间算的餐次和空筛选。
 * 这里不读 DataStore、不读时钟，日期与开关都由调用方传进来，方便单测。
 */
data class RememberedSelection(
    val mealBit: Int,
    val filters: FilterSelection,
)

fun resolveInitialSelection(
    lastMealBit: Int,
    lastDate: String,
    today: String,
    rememberCrossDay: Boolean,
    lastLight: Boolean,
    lastSpicy: Boolean,
    lastCheap: Boolean,
    lastAny: Boolean,
): RememberedSelection? {
    if (lastMealBit < 0 || lastDate.isEmpty()) return null
    // 餐次位值必须合法：不限（0）或单个餐次位。组合值、越界值一律不采用，
    // 否则引擎按位或过滤、mealLabel 却显示“不限”，标签和实际过滤会打架。
    if (lastMealBit != MealBits.NONE && lastMealBit !in MealBits.ALL) return null
    if (!rememberCrossDay && lastDate != today) return null
    return RememberedSelection(
        mealBit = lastMealBit,
        filters = FilterSelection(
            light = lastLight,
            spicy = lastSpicy,
            cheap = lastCheap,
            any = lastAny,
        ).normalized(),
    )
}
