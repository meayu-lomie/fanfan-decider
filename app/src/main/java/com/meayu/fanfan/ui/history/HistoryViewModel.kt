package com.meayu.fanfan.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.meayu.fanfan.FanApp
import com.meayu.fanfan.domain.Copy
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class HistoryRow(
    val recordId: Long,
    val foodName: String,
    val mealLabel: String,
    val rating: Int,
)

data class HistoryGroup(
    val dateLabel: String,
    val rows: List<HistoryRow>,
)

data class HistoryUiState(
    val groups: List<HistoryGroup> = emptyList(),
    val total: Int = 0,
    val topFood: String? = null,
    val topCount: Int = 0,
)

class HistoryViewModel(app: Application) : AndroidViewModel(app) {

    private val db = (app as FanApp).database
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
                                        foodName = nameById[record.foodId] ?: "（已删除）",
                                        mealLabel = Copy.mealLabel(record.mealType),
                                        rating = record.rating,
                                    )
                                },
                            )
                        }

                    val top = records.groupingBy { it.foodId }.eachCount().maxByOrNull { it.value }

                    _state.value = HistoryUiState(
                        groups = groups,
                        total = records.size,
                        topFood = top?.let { nameById[it.key] },
                        topCount = top?.value ?: 0,
                    )
                }
        }
    }

    fun rate(recordId: Long, rating: Int) {
        viewModelScope.launch {
            runCatching { db.eatRecordDao().updateRating(recordId, rating, System.currentTimeMillis()) }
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
