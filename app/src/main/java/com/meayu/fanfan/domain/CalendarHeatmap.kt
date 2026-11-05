package com.meayu.fanfan.domain

import java.time.LocalDate

/**
 * P2-3: 日历热力（GitHub 式）：纯函数，只吃 (日期→次数)。
 * 最近 84 天（12 周）按周一列排，单元格等级 0-3。
 */
data class HeatCell(
    val date: LocalDate,
    val count: Int,
    val level: Int, // 0 无，1 少，2 中，3 多
)

fun heatLevelsFor(
    counts: Map<LocalDate, Int>,
    today: LocalDate,
    days: Int = 84,
): List<HeatCell> {
    val start = today.minusDays((days - 1).toLong())
    return (0 until days).map { i ->
        val date = start.plusDays(i.toLong())
        val c = counts[date] ?: 0
        val lvl = when {
            c <= 0 -> 0
            c == 1 -> 1
            c <= 2 -> 2
            else -> 3
        }
        HeatCell(date, c, lvl)
    }
}
