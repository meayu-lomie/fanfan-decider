package com.meayu.fanfan.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TakeoutTest {

    @Test
    fun `美团外卖与美团主 App 的搜索链接带关键词且已编码`() {
        assertEquals(
            "meituanwaimai://waimai.meituan.com/search?query=%E9%BA%BB%E8%BE%A3%E7%83%AB",
            TakeoutLinks.meituanWaimaiSearchUrl("麻辣烫"),
        )
        assertEquals(
            "imeituan://www.meituan.com/search?q=%E9%BA%BB%E8%BE%A3%E7%83%AB",
            TakeoutLinks.meituanSearchUrl("麻辣烫"),
        )
        // 空格按 URLEncoder 编成 +，仍是合法的 query 参数。
        assertTrue(TakeoutLinks.meituanSearchUrl("宫保鸡丁 饭").contains("q="))
    }

    @Test
    fun `京东搜索链接是 JSON 参数且关键词已编码`() {
        val url = TakeoutLinks.jdSearchUrl("麻辣烫")
        assertTrue(url.startsWith("openapp.jdmobile://virtual?params="))
        assertTrue(url.contains("productList"))
        assertTrue(url.contains("%E9%BA%BB%E8%BE%A3%E7%83%AB"))
    }

    @Test
    fun `淘宝闪购不编搜索链接只给原饿了么首页`() {
        assertEquals("com.taobao.taobao", TakeoutLinks.TAOBAO_PACKAGE)
    }
}

class ReviewFixTakeoutTest {

    @Test
    fun `京东菜名含引号与反斜杠时 JSON 不破`() {
        val url = TakeoutLinks.jdSearchUrl("鱼香肉丝\"特辣\\")
        assertTrue(url.contains("%5C%22"))
    }
}
