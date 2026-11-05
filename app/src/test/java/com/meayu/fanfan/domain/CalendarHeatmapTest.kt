package com.meayu.fanfan.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class CalendarHeatmapTest {

    @Test
    fun `84 天热力单元格数量`() {
        val today = LocalDate.of(2026, 11, 5)
        val cells = heatLevelsFor(mapOf(today to 2), today, 84)
        assertEquals(84, cells.size)
        assertEquals(2, cells.last().count)
        assertEquals(2, cells.last().level)
    }

    @Test
    fun `无记录 level 为 0`() {
        val today = LocalDate.of(2026, 11, 5)
        val cells = heatLevelsFor(emptyMap(), today, 7)
        assertEquals(7, cells.size)
        assertEquals(0, cells.first().level)
    }

    @Test
    fun `多餐 level 3`() {
        val today = LocalDate.of(2026, 11, 5)
        val cells = heatLevelsFor(mapOf(today to 5), today, 1)
        assertEquals(3, cells.single().level)
    }
}
