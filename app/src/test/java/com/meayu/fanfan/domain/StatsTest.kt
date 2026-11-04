package com.meayu.fanfan.domain

import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StatsTest {

    private val zone = ZoneId.systemDefault()
    private val today = LocalDate.of(2026, 11, 3)

    private fun at(day: Int, hour: Int = 12): Long =
        ZonedDateTime.of(2026, 11, day, hour, 0, 0, 0, zone).toInstant().toEpochMilli()

    private fun atOct(day: Int, hour: Int = 12): Long =
        ZonedDateTime.of(2026, 10, day, hour, 0, 0, 0, zone).toInstant().toEpochMilli()

    @Test
    fun `没有记录就没有统计卡`() {
        assertNull(computeHistoryStats(emptyList(), today, zone, emptyMap()))
    }

    @Test
    fun `最近7天是滚动窗口不是自然周`() {
        // 10 月 27 日在窗口外（今天 11 月 3 日往前 6 天是 10 月 28 日），11 月 2 日在窗口内。
        val records = listOf(1L to atOct(27, 12), 2L to at(2, 12), 2L to at(3, 12))
        val stats = computeHistoryStats(records, today, zone, mapOf(1L to "旧菜", 2L to "新菜"))!!
        assertEquals(2, stats.totalInWindow)
        assertEquals("新菜", stats.topFoods.first().name)
        assertEquals(2, stats.topFoods.first().count)
    }

    @Test
    fun `同票按最后一次吃倒序`() {
        val records = listOf(1L to at(2, 12), 2L to at(3, 12))
        val stats = computeHistoryStats(records, today, zone, mapOf(1L to "甲", 2L to "乙"))!!
        assertEquals("乙", stats.topFoods.first().name)
    }

    @Test
    fun `今天没记时连续天数从昨天算不断掉`() {
        // 11 月 1、2 日有记录，3 日没有：连续 2 天，不是 0 天。
        val records = listOf(1L to at(1, 12), 1L to at(2, 12))
        val stats = computeHistoryStats(records, today, zone, mapOf(1L to "甲"))!!
        assertEquals(2, stats.streakDays)
    }

    @Test
    fun `30天窗口能捞回7天窗口外的记录`() {
        // 10 月 27 日在 7 天窗口外、在 30 天窗口内：7 天算 0 顿会返回 null，
        // 30 天要算出 1 顿，且窗口天数记成 30。
        val records = listOf(1L to atOct(27, 12))
        assertNull(computeHistoryStats(records, today, zone, mapOf(1L to "旧菜")))
        val stats30 = computeHistoryStats(records, today, zone, mapOf(1L to "旧菜"), windowDays = 30)!!
        assertEquals(30, stats30.windowDays)
        assertEquals(1, stats30.totalInWindow)
    }

    @Test
    fun `断了一天就断掉`() {
        // 11 月 1 日有，2 日没有，3 日有：连续 1 天。
        val records = listOf(1L to at(1, 12), 1L to at(3, 12))
        val stats = computeHistoryStats(records, today, zone, mapOf(1L to "甲"))!!
        assertEquals(1, stats.streakDays)
    }
}

class ReviewFixStatsTest {

    private val zone = ZoneId.systemDefault()
    private val today = LocalDate.of(2026, 11, 3)

    private fun atOct(day: Int, hour: Int = 12): Long =
        ZonedDateTime.of(2026, 10, day, hour, 0, 0, 0, zone).toInstant().toEpochMilli()

    @Test
    fun `只有窗口外旧记录时也没有统计卡`() {
        assertNull(computeHistoryStats(listOf(1L to atOct(1, 12)), today, zone, mapOf(1L to "旧菜")))
    }
}

class HistoryStatsCategoryTest {

    private fun atOct(day: Int, hour: Int) =
        java.time.LocalDateTime.of(2026, 10, day, hour, 0)
            .atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Test
    fun `最常吃分类按次数排序只取前三`() {
        val today = java.time.LocalDate.of(2026, 10, 5)
        val zone = java.time.ZoneId.systemDefault()
        val records = listOf(
            1L to atOct(5, 12), 1L to atOct(4, 12),
            2L to atOct(5, 18),
            3L to atOct(3, 12),
        )
        val stats = computeHistoryStats(
            records, today, zone,
            mapOf(1L to "甲", 2L to "乙", 3L to "丙"),
            categoryById = mapOf(1L to "米饭", 2L to "面食", 3L to "米饭"),
        )!!
        assertEquals("米饭", stats.topCategories[0].name)
        assertEquals(3, stats.topCategories[0].count)
        assertEquals("面食", stats.topCategories[1].name)
    }
}
