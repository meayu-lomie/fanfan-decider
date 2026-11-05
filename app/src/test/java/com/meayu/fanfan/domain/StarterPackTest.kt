package com.meayu.fanfan.domain

import org.junit.Assert.*
import org.junit.Test

class StarterPackTest {

    @Test
    fun `示例包 10 条且 seedKey 有前缀`() {
        val pack = StarterPack.starters()
        assertEquals(10, pack.size)
        assertTrue(pack.all { it.seedKey?.startsWith(StarterPack.STARTER_KEY_PREFIX) == true })
    }

    @Test
    fun `已存在过滤幂等`() {
        val existing = setOf(StarterPack.STARTER_KEY_PREFIX + "lanzhou")
        val remain = StarterPack.filterNew(existing)
        assertEquals(9, remain.size)
        assertTrue(remain.all { it.seedKey != StarterPack.STARTER_KEY_PREFIX + "lanzhou" })
    }
}
