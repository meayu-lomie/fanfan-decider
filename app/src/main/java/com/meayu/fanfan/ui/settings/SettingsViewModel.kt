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
    private val seedLoader = fanApp.seedLoader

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

    fun setLoveWord(value: String) = launch { store.setLoveWord(value) }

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

    fun restoreMenu(reset: Boolean) = launch {
        runCatching { seedLoader.restoreMissing(reset) }
            .onSuccess { count ->
                _message.value = when {
                    count > 0 -> "补回了 $count 条"
                    reset -> "菜单已经是最全的了"
                    else -> "没有要补的，你删掉的不会自动回来"
                }
            }
            .onFailure { _message.value = "恢复失败：${it.message ?: "未知错误"}" }
    }

    fun export(uri: Uri) = launch {
        backup.exportTo(uri)
            .onSuccess { _message.value = "已导出 ${it.foods} 条食物、${it.records} 条记录" }
            .onFailure { _message.value = "导出失败：${it.message ?: "未知错误"}" }
    }

    fun import(uri: Uri) = launch {
        backup.importFrom(uri)
            .onSuccess {
                val skipped = if (it.skipped > 0) "，跳过 ${it.skipped} 条" else ""
                _message.value = "导入 ${it.foods} 条食物、${it.records} 条记录$skipped"
            }
            .onFailure { _message.value = "导入失败，原数据没动：${it.message ?: "未知错误"}" }
    }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { runCatching { block() } }
    }
}
