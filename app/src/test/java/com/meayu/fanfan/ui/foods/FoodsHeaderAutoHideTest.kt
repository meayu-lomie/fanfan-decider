package com.meayu.fanfan.ui.foods

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodsHeaderAutoHideTest {

    private val threshold = 48f

    private fun scroll(
        state: FoodsHeaderAutoHide.State,
        vararg deltas: Float,
        canCollapse: Boolean = true,
    ): FoodsHeaderAutoHide.State =
        deltas.fold(state) { acc, d -> FoodsHeaderAutoHide.onScroll(acc, d, threshold, canCollapse) }

    @Test
    fun `往下翻累计到阈值才收起 轻微抖动不触发`() {
        var s = scroll(FoodsHeaderAutoHide.State(), -20f)
        assertFalse(s.collapsed)
        s = scroll(s, -20f)
        assertFalse(s.collapsed)
        s = scroll(s, -20f) // 累计 60 超过阈值 48
        assertTrue(s.collapsed)
    }

    @Test
    fun `收起后继续往下翻保持收起 往回翻够阈值才展开`() {
        var s = scroll(FoodsHeaderAutoHide.State(), -200f)
        assertTrue(s.collapsed)
        // 长 fling 后累计被夹在阈值：往回滑两小段还不展开
        s = scroll(s, 20f)
        assertTrue(s.collapsed)
        s = scroll(s, 20f)
        assertTrue(s.collapsed)
        s = scroll(s, 20f) // 累计 -60
        assertFalse(s.collapsed)
    }

    @Test
    fun `方向反转时累计清零 来回抖不误收起`() {
        val s = scroll(FoodsHeaderAutoHide.State(), -30f, 30f, -30f, 30f, -30f)
        assertFalse(s.collapsed)
    }

    @Test
    fun `不能收起时强制展开 比如搜索框聚焦`() {
        val collapsed = scroll(FoodsHeaderAutoHide.State(), -200f)
        assertTrue(collapsed.collapsed)
        val forced = scroll(collapsed, -10f, canCollapse = false)
        assertFalse(forced.collapsed)
        assertEquals(0f, forced.accum)
    }

    @Test
    fun `expanded 清零并展开`() {
        val collapsed = scroll(FoodsHeaderAutoHide.State(), -200f)
        assertTrue(collapsed.collapsed)
        val e = FoodsHeaderAutoHide.expanded()
        assertFalse(e.collapsed)
        assertEquals(0f, e.accum)
    }

    @Test
    fun `阈值为零或零位移时不动`() {
        val zeroThreshold = FoodsHeaderAutoHide.onScroll(FoodsHeaderAutoHide.State(), -200f, 0f, true)
        assertFalse(zeroThreshold.collapsed)
        val unchanged = FoodsHeaderAutoHide.onScroll(FoodsHeaderAutoHide.State(accum = 10f), 0f, threshold, true)
        assertEquals(FoodsHeaderAutoHide.State(accum = 10f), unchanged)
    }
}
