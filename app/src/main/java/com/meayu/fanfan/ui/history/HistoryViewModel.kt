package com.meayu.fanfan.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.meayu.fanfan.FanApp
import com.meayu.fanfan.domain.Copy
import com.meayu.fanfan.domain.HistoryStats
import com.meayu.fanfan.domain.RatingValue
import com.meayu.fanfan.domain.computeHistoryStats
import com.meayu.fanfan.domain.heatLevelsFor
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
    /** 热力 84 天：点格子只过滤当天 */
    val heatCells: List<com.meayu.fanfan.domain.HeatCell> = emptyList(),
    val heatDay: java.time.LocalDate? = null,
    val message: String? = null,
    /** 刚删过一条记录：Snackbar 带「撤销」，5 秒后清掉。 */
    val canUndoDelete: Boolean = false,
    /** 刚改过评价：Snackbar 带「撤销」，5 秒后清掉。 */
    val canUndoRating: Boolean = false,
)

class HistoryViewModel(app: Application) : AndroidViewModel(app) {

    private val db = (app as FanApp).database
    private var lastRecords: List<Pair<Long, Long>> = emptyList()
    private var lastNameById: Map<Long, String> = emptyMap()
    private var lastCategoryById: Map<Long, String> = emptyMap()
    private var lastZone: ZoneId = ZoneId.systemDefault()
    /** 未过滤的全部分组快照：点热力格子时只改展示，不重读库。 */
    private var allGroups: List<HistoryGroup> = emptyList()

    private fun filterGroups(day: LocalDate?): List<HistoryGroup> =
        if (day == null) allGroups
        else allGroups.filter { it.dateLabel == formatDate(day) }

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
                                        foodName = nameById[record.foodId] ?: Copy.DELETED_FOOD_NAME,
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
                    val counts = records.groupingBy { Instant.ofEpochMilli(it.eatenAt).atZone(zone).toLocalDate() }.eachCount()
                    val heat = heatLevelsFor(counts, LocalDate.now(zone), 84)
                    allGroups = groups

                    _state.value = _state.value.copy(
                        groups = filterGroups(_state.value.heatDay),
                        total = records.size,
                        stats = stats,
                        heatCells = heat,
                    )
                }
        }
    }

    private data class RatingSnapshot(val recordId: Long, val rating: Int, val ratedAt: Long?)
    private var lastRated: RatingSnapshot? = null

    /** 改评：成功给「已记下」提示并保留 5 秒撤销快照；失败不静默。 */
    fun rate(recordId: Long, rating: Int) {
        viewModelScope.launch {
            runCatching {
                db.withTransaction {
                    val before = db.eatRecordDao().getById(recordId)
                        ?: throw IllegalStateException("记录不存在")
                    db.eatRecordDao().updateRating(recordId, rating, System.currentTimeMillis())
                    before
                }
            }.onSuccess { before ->
                lastRated = RatingSnapshot(recordId, before.rating, before.ratedAt)
                _state.value = _state.value.copy(
                    message = when (rating) {
                        RatingValue.GOOD -> Copy.RATED_GOOD
                        RatingValue.SOSO -> Copy.RATED_SOSO
                        else -> Copy.RATED_NEVER
                    },
                    canUndoDelete = false,
                    canUndoRating = true,
                )
            }.onFailure {
                _state.value = _state.value.copy(
                    message = Copy.RATE_SAVE_FAILED,
                    canUndoDelete = false,
                    canUndoRating = false,
                )
            }
        }
    }

    /** 撤销刚才的历史改评：恢复原 rating 与 ratedAt；不改吃饭记录本身。 */
    fun undoRating() {
        val snapshot = lastRated ?: return
        lastRated = null
        _state.value = _state.value.copy(canUndoRating = false)
        viewModelScope.launch {
            runCatching {
                db.eatRecordDao().restoreRating(snapshot.recordId, snapshot.rating, snapshot.ratedAt)
            }.onSuccess {
                _state.value = _state.value.copy(message = null, canUndoDelete = false, canUndoRating = false)
            }.onFailure {
                _state.value = _state.value.copy(
                    message = Copy.RATE_SAVE_FAILED,
                    canUndoDelete = false,
                    canUndoRating = false,
                )
            }
        }
    }

    fun consumeMessage() {
        _state.value = _state.value.copy(message = null, canUndoDelete = false, canUndoRating = false)
    }

    /**
     * 点热力格子：立即按该天过滤分组，不等数据库 Flow 下次发射（collect 只在库变化时触发，
     * 以前只改 heatDay 不重算 groups，点了等于没点）。再点同一天取消筛选。
     */
    fun toggleHeatDay(date: LocalDate?) {
        val current = _state.value.heatDay
        val next = if (date != null && date == current) null else date
        _state.value = _state.value.copy(heatDay = next, groups = filterGroups(next))
    }

    /**
     * 删单条记录：只删这一顿，不删食物本身。删完重算派生字段，
     * 否则食物的“上次吃过 / 吃过几次”还会停在已删的那顿上。
     */
    /** 最近一条被删的记录，供 5 秒内撤销恢复（保留原 id / 时间 / 评价）。 */
    private var lastDeleted: com.meayu.fanfan.data.room.EatRecord? = null

    fun deleteRecord(recordId: Long) {
        viewModelScope.launch {
            runCatching {
                val snapshot = db.eatRecordDao().getById(recordId)
                db.withTransaction {
                    db.eatRecordDao().deleteById(recordId)
                    db.foodDao().recomputeAggregates()
                }
                lastDeleted = snapshot
                _state.value = _state.value.copy(
                    message = Copy.RECORD_DELETED,
                    canUndoDelete = snapshot != null,
                    canUndoRating = false,
                )
            }.onFailure {
                _state.value = _state.value.copy(message = Copy.DELETE_FAILED, canUndoDelete = false, canUndoRating = false)
            }
        }
    }

    /** 撤销刚才的删除：把快照按原 id 写回并重算聚合。 */
    fun undoDeleteRecord() {
        val snapshot = lastDeleted ?: return
        lastDeleted = null
        _state.value = _state.value.copy(canUndoDelete = false, canUndoRating = false)
        viewModelScope.launch {
            runCatching {
                db.withTransaction {
                    db.eatRecordDao().insert(snapshot)
                    db.foodDao().recomputeAggregates()
                }
            }.onFailure { _state.value = _state.value.copy(message = Copy.DELETE_FAILED) }
        }
    }

    private fun formatDate(date: LocalDate): String {
        val week = Copy.WEEKDAY_LABELS[date.dayOfWeek.value - 1]
        return Copy.dateLabelText(date.year, date.monthValue, date.dayOfMonth, week)
    }
}
