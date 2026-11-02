package com.meayu.fanfan.domain

import java.time.LocalDate
import kotlin.random.Random

/**
 * 文案库。ID 与句子见 docs/04 §5，改文案只改这里，不动逻辑。
 */
object Copy {

    // ---- 每日彩蛋 D1–D4 ----
    private val dailyCopy = listOf(
        "今天也要好好吃饭呀",
        "吃饱了才有力气想我",
        "不许吃泡面，听到没",
        "好好吃饭，剩下的交给我",
    )

    /** 同一天固定同一条，跨天自动换（docs/04 §5.4）。 */
    fun daily(date: LocalDate): String {
        val index = ((date.dayOfYear - 1) % dailyCopy.size + dailyCopy.size) % dailyCopy.size
        return dailyCopy[index]
    }

    // ---- 推荐理由 R1–R8 ----
    fun reason(id: ReasonId, daysSince: Int?, random: Random): String = when (id) {
        ReasonId.FAVORITE -> pick(random, "这是你封的爱吃的", "你说过这个好吃")
        ReasonId.LAST_GOOD -> "上次你说好吃，再来一次？"
        ReasonId.NEVER_EATEN -> "这个还没试过，赌一把"
        ReasonId.LONG_UNSEEN -> {
            val days = daysSince ?: EngineConstants.LONG_UNSEEN_DAYS
            if (days >= EngineConstants.LONG_UNSEEN_DAYS) {
                pick(random, "已经 ${EngineConstants.LONG_UNSEEN_DAYS} 天没吃它了", "$days 天没见了，想它吗")
            } else {
                "$days 天没见了，想它吗"
            }
        }
        ReasonId.FILTER_HIT -> pick(random, "今天清淡一点", "预算友好，稳", "这个够辣，放心吃")
        ReasonId.FALLBACK_REPEAT -> "最近吃的都在这了，轮换一下"
        ReasonId.EXHAUSTED_ROUND -> "这一轮都看过了，重新洗一遍"
        ReasonId.RANDOM -> pick(random, "随机命中，不许纠结", "就是它了，别想了")
    }

    // ---- 吐槽条 T1–T3 ----
    private val teazeCopy = listOf(
        "别换啦，再换我就替你选了",
        "第 6 次了，你其实有答案了吧",
        "再换就轮到我不高兴了",
    )

    fun teaze(random: Random): String = teazeCopy[random.nextInt(teazeCopy.size)]

    // ---- 空状态 E1–E6 ----
    const val EMPTY_LIBRARY = "还没存爱吃的呢，先去食物库加几个吧"
    const val EMPTY_MEAL = "这个餐次还没存吃的，要不要放宽到不限餐次？"
    const val EMPTY_FILTER = "条件太苛刻啦，放宽一点？"
    const val EMPTY_SOFT = "能推的都被你排除得差不多了，去食物库添几个？"
    const val EMPTY_ALL_SHOWN = "这一轮都看过了，重新洗一遍？"

    // ---- 提示 ----
    const val FALLBACK_REPEAT_PREFIX = "最近吃的都在这了，轮换一下："
    const val SEAL_CONFIRM_TITLE = "永久封印"
    const val SEAL_CONFIRM_TEXT = "以后都不推荐它了，确定吗？"
    const val SEAL_CONFIRM_OK = "封印"
    const val SEAL_AFTER_NEVER_TITLE = "要顺便永久封印吗？"
    const val SEAL_AFTER_NEVER_TEXT = "不封印也没关系，它 30 天内不会再出现。"
    const val CANCEL = "算了"
    const val LATER = "稍后再说"

    fun mealLabel(bit: Int): String = when (bit) {
        MealBits.BREAKFAST -> "早餐"
        MealBits.LUNCH -> "午餐"
        MealBits.DINNER -> "晚餐"
        MealBits.LATE_NIGHT -> "夜宵"
        else -> "不限"
    }

    /** 按系统时间预选餐次，区间互斥（docs/03 §2）。 */
    fun mealForHour(hour: Int): Int = when (hour) {
        in 5..9 -> MealBits.BREAKFAST
        in 10..13 -> MealBits.LUNCH
        in 14..20 -> MealBits.DINNER
        else -> MealBits.LATE_NIGHT
    }

    private fun pick(random: Random, vararg options: String): String = options[random.nextInt(options.size)]
}
