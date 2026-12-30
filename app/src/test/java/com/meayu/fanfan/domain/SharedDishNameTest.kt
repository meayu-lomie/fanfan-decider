package com.meayu.fanfan.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SharedDishNameTest {

    @Test
    fun `去掉方括号标签和链接 取第一段`() {
        assertEquals("黄焖鸡米饭", SharedDishName.extract("【美团】黄焖鸡米饭 超值双人餐 https://i.meituan.com/abc"))
        assertEquals("麻辣香锅", SharedDishName.extract("【淘宝】麻辣香锅-超值套餐"))
    }

    @Test
    fun `纯菜名原样返回 去掉首尾标点`() {
        assertEquals("番茄炒蛋", SharedDishName.extract("  番茄炒蛋  "))
        assertEquals("红烧肉", SharedDishName.extract("红烧肉！！"))
    }

    @Test
    fun `多行取第一行非空`() {
        assertEquals("酸菜鱼", SharedDishName.extract("\n\n酸菜鱼\n第二行"))
    }

    @Test
    fun `空值与纯链接返回 null`() {
        assertNull(SharedDishName.extract(null))
        assertNull(SharedDishName.extract(""))
        assertNull(SharedDishName.extract("   \n  "))
        assertNull(SharedDishName.extract("https://i.meituan.com/abc"))
        assertNull(SharedDishName.extract("【美团】"))
    }

    @Test
    fun `过长截断到 24 字`() {
        val name = SharedDishName.extract("菜".repeat(40))
        assertEquals(24, name?.length)
    }
}
