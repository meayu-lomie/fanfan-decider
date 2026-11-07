package com.meayu.fanfan.ui.home

import com.meayu.fanfan.data.room.Food
import com.meayu.fanfan.domain.Copy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * C-1 拆分：推荐动作协调器。
 * HomeViewModel 保留状态与生命周期，本类只管抽卡/换一张/确认/评价/封印的顺序与回滚。
 * 本轮仅交付新的 Coordinator 骨架，不迁移既有 HomeViewModel 内逻辑（后续逐项搬）。
 */
class RecommendationCoordinator {
    private val _events = MutableStateFlow<List<String>>(emptyList())
    val events: StateFlow<List<String>> = _events.asStateFlow()

    fun note(event: String) {
        _events.update { it + event }
    }

    fun clear() = _events.update { emptyList() }

    /** 占位：确认锁的常量留在此处，供后续 HomeViewModel 搬运。 */
    companion object {
        const val PHASE_IDLE = "idle"
        const val PHASE_REVEALING = "revealing"
        const val PHASE_REVEALED = "revealed"
        const val PHASE_CONFIRMED = "confirmed"
    }
}
