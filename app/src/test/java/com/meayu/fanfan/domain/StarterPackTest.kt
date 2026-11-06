package com.meayu.fanfan.domain

import org.junit.Assert.*
import org.junit.Test

class StarterPackTest {

    @Test
    fun `示例包 10 条且 seedKey 必须为 null`() {
        val pack = StarterPack.starters()
        assertEquals(10, pack.size)
        // 回归：seedKey 非空会被 FoodDao.deleteUntouchedSeeds() 在启动时删光
        assertTrue(pack.all { it.seedKey == null })
        assertTrue(pack.all { it.isCustom })
    }

    @Test
    fun `已存在名字过滤幂等`() {
        val remain = StarterPack.filterNew(setOf("兰州拉面"))
        assertEquals(9, remain.size)
        assertTrue(remain.none { it.name == "兰州拉面" })
    }

    @Test
    fun `名字集合与示例包一致`() {
        assertEquals(StarterPack.starters().map { it.name }.toSet(), StarterPack.names)
    }
}
