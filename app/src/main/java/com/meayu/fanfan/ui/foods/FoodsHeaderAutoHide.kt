package com.meayu.fanfan.ui.foods

/**
 * 食物库顶部区（页头 + 搜索 + 分类 + 页签）滚动收起的纯状态机（1.3.4）。
 *
 * 滚动约定沿用 Compose NestedScroll 的 available.y：
 * - deltaY < 0 = 手指上推、内容往前翻（往下看菜）→ 累计到阈值收起顶部区；
 * - deltaY > 0 = 往回翻（往上滑）→ 累计到阈值展开顶部区。
 * 方向反转时先把累计值重置为本次位移再计，轻微来回抖不会误触发；累计值夹在 ±threshold，
 * 长 fling 之后往回滑也不需要重新攒一整屏。
 * canCollapse = false（例如搜索框正聚焦）时直接强制展开。
 */
object FoodsHeaderAutoHide {

    data class State(val collapsed: Boolean = false, val accum: Float = 0f)

    fun onScroll(state: State, deltaY: Float, threshold: Float, canCollapse: Boolean): State {
        if (threshold <= 0f) return State(collapsed = false, accum = 0f)
        if (!canCollapse) return State(collapsed = false, accum = 0f)
        if (deltaY == 0f) return state
        // 往下翻记正、往回翻记负
        val delta = -deltaY
        val prevSign = sign(state.accum)
        val newSign = sign(delta)
        var accum = if (prevSign != 0 && prevSign != newSign) delta else state.accum + delta
        accum = accum.coerceIn(-threshold, threshold)
        val collapsed = when {
            !state.collapsed && accum >= threshold -> true
            state.collapsed && accum <= -threshold -> false
            else -> state.collapsed
        }
        return State(collapsed = collapsed, accum = accum)
    }

    /** 回顶、切页签/分类、切视图、空列表：强制展开并清零累计。 */
    fun expanded(): State = State(collapsed = false, accum = 0f)

    private fun sign(v: Float): Int = when {
        v > 0f -> 1
        v < 0f -> -1
        else -> 0
    }
}
