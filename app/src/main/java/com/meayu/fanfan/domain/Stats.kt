package com.meayu.fanfan.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * 历史统计的纯计算（见 docs/03 §4），不读 DB、不读时钟，日期都由调用方传进来。
 * 口径锁死：
 * - 最近 N 天：今天往前数 N-1 天加今天（滚动窗口，不是周一到周日的自然周，
 *   否则周一早上会显示“本周 0 顿”，看着像出 bug 了）；默认 N=7，历史页可切 30。
 * - 最常吃：窗口内按食物 id 计数，前 3 名；同票按最后一次吃的时间倒序。
 * - 连续记录：连续有记录的天数，算到今天为止；今天还没记，就从昨天往前算，
 *   不算断掉，否则每天早上都会先看到连续天数清零一次。
 * - 没有记录时返回 null，调用方直接不显示统计卡，不做“0 顿、0 天”的空卡。
 *   这里的“没有记录”指窗口内没有记录：只有窗口外旧记录时同样返回 null，
 *   不要在用户超过 7 天没记一顿时还摆一张 0 顿、0 天的空卡。
 */
data class TopFood(
    val foodId: Long,
    val name: String,
    val count: Int,
)

data class TopCategory(val name: String, val count: Int)

data class HistoryStats(
    val windowDays: Int,
    val totalInWindow: Int,
    val topFoods: List<TopFood>,
    val streakDays: Int,
    val topCategories: List<TopCategory> = emptyList(),
)

/**
 * 入口：records 是 (foodId, eatenAt) 对。
 * 之所以不用 EatRecord 类型，是让这个函数保持纯函数、可在 JVM 单测里直接喂数据，
 * 不依赖 Room 实体。
 */
fun computeHistoryStats(
    records: List<Pair<Long, Long>>,
    today: LocalDate,
    zone: ZoneId,
    nameById: Map<Long, String>,
    windowDays: Int = 7,
    categoryById: Map<Long, String> = emptyMap(),
): HistoryStats? {
    if (records.isEmpty()) return null
    val start = today.minusDays((windowDays - 1).toLong())
    val datesByDay = records.map { (_, eatenAt) ->
        Instant.ofEpochMilli(eatenAt).atZone(zone).toLocalDate()
    }
    val inWindow = records.filter { (_, eatenAt) ->
        val day = Instant.ofEpochMilli(eatenAt).atZone(zone).toLocalDate()
        day in start..today
    }
    if (inWindow.isEmpty()) return null
    val counts = inWindow.groupingBy { it.first }.eachCount()
    val lastEaten = inWindow.groupBy { it.first }.mapValues { (_, list) -> list.maxOf { it.second } }
    val top = counts.entries
        .sortedWith(compareByDescending<Map.Entry<Long, Int>> { it.value }.thenByDescending { lastEaten[it.key] })
        .take(3)
        .map { TopFood(it.key, nameById[it.key] ?: "（已删除）", it.value) }

    val daysWithRecord = datesByDay.toSet()
    var streak = 0
    var cursor = if (today in daysWithRecord) today else today.minusDays(1)
    while (cursor in daysWithRecord) {
        streak += 1
        cursor = cursor.minusDays(1)
    }

    val topCategories = inWindow.groupingBy { categoryById[it.first] ?: "" }
        .eachCount()
        .filterKeys { it.isNotEmpty() }
        .entries
        .sortedByDescending { it.value }
        .take(3)
        .map { TopCategory(it.key, it.value) }

    return HistoryStats(
        windowDays = windowDays,
        totalInWindow = inWindow.size,
        topFoods = top,
        streakDays = streak,
        topCategories = topCategories,
    )
}
