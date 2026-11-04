package com.meayu.fanfan.ui.settings

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.meayu.fanfan.FanApp
import com.meayu.fanfan.data.backup.BackupRepository
import com.meayu.fanfan.data.prefs.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(app: Application) : AndroidViewModel(app) {

    private val fanApp = app as FanApp
    private val store = fanApp.settings
    private val backup = BackupRepository(fanApp, fanApp.database, store)

    val settings: StateFlow<Settings> = store.flow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = Settings(),
    )

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun consumeMessage() {
        _message.value = null
    }

    fun setNickname(value: String) = launch { store.setNickname(value) }

    fun setThemeColor(value: String) = launch { store.setThemeColor(value) }

    fun setThemeMode(value: String) = launch { store.setThemeMode(value) }

    fun setRememberCrossDay(value: Boolean) = launch { store.setRememberCrossDay(value) }

    /**
     * 推送主开关：开就排班、关就取消全部闹钟。排班失败不伪成功，
     * 开关本身已落库，失败时给一条提示，用户可再开关一次重试。
     */
    fun setPushEnabled(value: Boolean) = launch {
        // 先落库再排班是不得已：排班要读库里的开关值。但排班失败时必须回滚开关，
        // 否则界面显示“开”、闹钟却没排上，开关状态会撒谎。
        val old = store.flow.first().pushEnabled
        store.setPushEnabled(value)
        runCatching {
            if (value) {
                com.meayu.fanfan.ui.reminder.ReminderScheduler.ensureChannel(fanApp)
                com.meayu.fanfan.ui.reminder.ReminderScheduler.rescheduleAll(fanApp)
            } else {
                com.meayu.fanfan.ui.reminder.ReminderScheduler.cancelAll(fanApp)
            }
        }.onFailure {
            runCatching { store.setPushEnabled(old) }
            _message.value = "推送排班失败，开关已恢复原状态"
        }
    }

    fun setPushMeals(breakfast: Boolean, lunch: Boolean, dinner: Boolean, lateNight: Boolean) = launch {
        val old = store.flow.first()
        store.setPushMeal(breakfast, lunch, dinner, lateNight)
        runCatching { com.meayu.fanfan.ui.reminder.ReminderScheduler.rescheduleAll(fanApp) }
            .onFailure {
                runCatching {
                    store.setPushMeal(old.pushBreakfast, old.pushLunch, old.pushDinner, old.pushLateNight)
                }
                _message.value = "推送排班失败，餐次选择已恢复原状态"
            }
    }


    fun setMaxSpicy(value: Int) = launch { store.setMaxSpicy(value) }

    fun setMaxPrice(value: Int) = launch { store.setMaxPrice(value) }

    fun setAvoidRepeatDays(value: Int) = launch { store.setAvoidRepeatDays(value) }

    fun addTaboo(word: String) = launch {
        val clean = word.trim().replace("，", ",").replace("、", ",").replace(" ", "")
        if (clean.isEmpty()) return@launch
        val current = store.flow.first().dietTaboo
        val parts = current.split(',', '，', '、')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableSet()
        parts.add(clean)
        store.setDietTaboo(parts.joinToString(","))
    }

    fun removeTaboo(word: String) = launch {
        val current = store.flow.first().dietTaboo
        val parts = current.split(',', '，', '、')
            .map { it.trim() }
            .filter { it.isNotEmpty() && it != word }
        store.setDietTaboo(parts.joinToString(","))
    }

    fun addPartnerTaboo(word: String) = launch {
        val clean = word.trim().replace("，", ",").replace("、", ",").replace(" ", "")
        if (clean.isEmpty()) return@launch
        val current = store.flow.first().partnerDietTaboo
        val parts = current.split(',', '，', '、')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableSet()
        parts.add(clean)
        store.setPartnerDietTaboo(parts.joinToString(","))
    }

    fun removePartnerTaboo(word: String) = launch {
        val current = store.flow.first().partnerDietTaboo
        val parts = current.split(',', '，', '、')
            .map { it.trim() }
            .filter { it.isNotEmpty() && it != word }
        store.setPartnerDietTaboo(parts.joinToString(","))
    }

    fun export(uri: Uri) = launch {
        backup.exportTo(uri)
            .onSuccess { _message.value = "已导出 ${it.foods} 条食物、${it.records} 条记录、${it.covers} 张封面" }
            .onFailure { _message.value = "导出失败：${it.message ?: "未知错误"}" }
    }

    fun import(uri: Uri) = launch {
        backup.importFrom(uri)
            .onSuccess {
                // 导入成功后清小组件状态：它存的是旧库的 foodId，新库里已不存在，
                // 不清的话小组件会一直显示已不存在的食物名，直到用户下次点击才变成“食物没了”。
                runCatching { com.meayu.fanfan.ui.widget.WidgetStateStore(fanApp).clear() }
                val skipped = if (it.skipped > 0) "，跳过 ${it.skipped} 条" else ""
                val covers = if (it.covers > 0) "、${it.covers} 张封面" else ""
                val missing = if (it.coversMissing > 0) "，${it.coversMissing} 张封面缺图变占位" else ""
                _message.value = "导入 ${it.foods} 条食物、${it.records} 条记录$covers$skipped$missing"
            }
            .onFailure { _message.value = "导入失败，原数据没动：${it.message ?: "未知错误"}" }
    }

    private fun launch(block: suspend () -> Unit) {
        // 以前这里把所有 setter 的异常一律吞掉：DataStore 写失败时界面无反馈，用户以为改上了。
        viewModelScope.launch {
            runCatching { block() }.onFailure { _message.value = "保存失败，再试一次？" }
        }
    }
}
