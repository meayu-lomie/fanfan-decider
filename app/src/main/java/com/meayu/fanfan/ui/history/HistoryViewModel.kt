package com.meayu.fanfan.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.meayu.fanfan.FanApp
import com.meayu.fanfan.domain.Copy
import com.meayu.fanfan.domain.HistoryStats
import com.meayu.fanfan.domain.computeHistoryStats
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import androidx.room.withTransaction
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class HistoryRow(
    val recordId: Long,
    val foodId: Long,
    val foodName: String,
    val mealLabel: String,
    val rating: Int,
    val coverUri: String? = null,
    val category: String = "",
)

data class HistoryGroup(
    val dateLabel: String,
    val rows: List<HistoryRow>,
)

data class HistoryUiState(
    val groups: List<HistoryGroup> = emptyList(),
    val total: Int = 0,
    /** 统计窗口天数：7 或 30，界面切换时只重算统计，不重读库。 */
    val statsWindowDays: Int = 7,
    /** 窗口内统计；窗口内没有记录时为 null，界面显示一句“这段时间还没记过”。 */
    val stats: HistoryStats? = null,
    val message: String? = null,
)

class HistoryViewModel(app: Application) : AndroidViewModel(app) {

    private val db = (app as FanApp).database
    private var lastRecords: List<Pair<Long, Long>> = emptyList()
    private var lastNameById: Map<Long, String> = emptyMap()
    private var lastCategoryById: Map<Long, String> = emptyMap()
    private var lastZone: ZoneId = ZoneId.systemDefault()

    fun setStatsWindow(days: Int) {
        if (days == _state.value.statsWindowDays) return
        _state.value = _state.value.copy(
            statsWindowDays = days,
            stats = computeStats(days),
        )
    }

    private fun computeStats(windowDays: Int): HistoryStats? {
        val raw = computeHistoryStats(
            records = lastRecords,
            today = LocalDate.now(lastZone),
            zone = lastZone,
            nameById = lastNameById,
            windowDays = windowDays,
            categoryById = lastCategoryById,
        )
        return raw?.copy(topFoods = raw.topFoods.filter { it.foodId in lastNameById })
    }
    private val _state = MutableStateFlow(HistoryUiState())
    val state: StateFlow<HistoryUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                db.foodDao().observeAll(),
                db.eatRecordDao().observeAll(),
            ) { foods, records -> foods to records }
                .collect { (foods, records) ->
                    val nameById = foods.associate { it.id to it.name }
                    val coverById = foods.associate { it.id to it.coverUri }
                    val categoryById = foods.associate { it.id to it.category }
                    val zone = ZoneId.systemDefault()

                    val groups = records
                        .groupBy { Instant.ofEpochMilli(it.eatenAt).atZone(zone).toLocalDate() }
                        .entries
                        .sortedByDescending { it.key }
                        .map { (date, rows) ->
                            HistoryGroup(
                                dateLabel = formatDate(date),
                                rows = rows.sortedByDescending { it.eatenAt }.map { record ->
                                    HistoryRow(
                                        recordId = record.id,
                                        foodId = record.foodId,
                                        foodName = nameById[record.foodId] ?: "（已删除）",
                                        mealLabel = Copy.mealLabel(record.mealType),
                                        rating = record.rating,
                                        coverUri = coverById[record.foodId],
                                        category = categoryById[record.foodId] ?: "",
                                    )
                                },
                            )
                        }

                    lastRecords = records.map { it.foodId to it.eatenAt }
                    lastNameById = nameById
                    lastCategoryById = categoryById
                    lastZone = zone
                    // 已删除的食物只留总数和连续天数里，不进“最常吃”：点它会打开空白新增页，误导。
                    // （过滤在 computeStats 里做，这里只取当前窗口的统计。）
                    val stats = computeStats(_state.value.statsWindowDays)

                    _state.value = _state.value.copy(
                        groups = groups,
                        total = records.size,
                        stats = stats,
                    )
                }
        }
    }

    fun rate(recordId: Long, rating: Int) {
        viewModelScope.launch {
            runCatching { db.eatRecordDao().updateRating(recordId, rating, System.currentTimeMillis()) }
                .onFailure { _state.value = _state.value.copy(message = "评价没存上，再试一次？") }
        }
    }

    fun consumeMessage() {
        _state.value = _state.value.copy(message = null)
    }

    /**
     * 删单条记录：只删这一顿，不删食物本身。删完重算派生字段，
     * 否则食物的“上次吃过 / 吃过几次”还会停在已删的那顿上。
     */
    fun deleteRecord(recordId: Long) {
        viewModelScope.launch {
            runCatching {
                db.withTransaction {
                    db.eatRecordDao().deleteById(recordId)
                    db.foodDao().recomputeAggregates()
                }
            }.onFailure { _state.value = _state.value.copy(message = "删除失败，再试一次？") }
        }
    }

    private fun formatDate(date: LocalDate): String {
        val week = WEEKDAYS[date.dayOfWeek.value - 1]
        return "${date.year}年${date.monthValue}月${date.dayOfMonth}日 · $week"
    }

    private companion object {
        val WEEKDAYS = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")
    }
}
