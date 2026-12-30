package com.meayu.fanfan.ui.foods

import org.junit.Assert.assertEquals
import org.junit.Test

class FoodsViewModeTest {

    @Test
    fun `id 往返 未知值与空值回落列表`() {
        FoodsViewMode.entries.forEach { assertEquals(it, FoodsViewMode.fromId(it.id)) }
        assertEquals(FoodsViewMode.LIST, FoodsViewMode.fromId("gallery"))
        assertEquals(FoodsViewMode.LIST, FoodsViewMode.fromId(""))
        assertEquals(FoodsViewMode.LIST, FoodsViewMode.fromId(null))
    }

    @Test
    fun `toggled 在列表与网格之间来回切`() {
        assertEquals(FoodsViewMode.GRID, FoodsViewMode.LIST.toggled())
        assertEquals(FoodsViewMode.LIST, FoodsViewMode.GRID.toggled())
    }
}
