package com.meayu.fanfan.ui.settings

import com.meayu.fanfan.domain.Copy
import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import android.util.Log
import com.meayu.fanfan.BuildConfig
import com.meayu.fanfan.FanApp
import com.meayu.fanfan.data.backup.BackupRepository
import com.meayu.fanfan.data.prefs.Settings
import com.meayu.fanfan.data.update.FanfanUpdateManifest
import com.meayu.fanfan.data.update.UpdateChecker
import com.meayu.fanfan.data.update.UpdateCheckResult
import com.meayu.fanfan.data.update.canInstallPackages
import com.meayu.fanfan.data.update.installApk
import com.meayu.fanfan.data.update.openUnknownAppSourcesSettings
import kotlinx.coroutines.CancellationException
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(app: Application) : AndroidViewModel(app) {

    private val fanApp = app as FanApp
    private val store = fanApp.settings
    private val backup = BackupRepository(fanApp, fanApp.database, store)
    private val updateChecker = UpdateChecker()

    sealed interface UpdateUiState {
        data object Idle : UpdateUiState
        data object Checking : UpdateUiState
        data object UpToDate : UpdateUiState
        data class Available(val manifest: FanfanUpdateManifest) : UpdateUiState
        data class Downloading(val downloaded: Long, val total: Long) : UpdateUiState
        data class Ready(val version: String) : UpdateUiState
        data class Failed(val message: String) : UpdateUiState
    }

    private val _updateState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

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

    fun setTheme(value: String) = launch { store.setTheme(value) }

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
            _message.value = Copy.PUSH_SCHEDULE_FAILED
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
                _message.value = Copy.PUSH_MEAL_FAILED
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

    fun export(uri: Uri) = launch {
        backup.exportTo(uri)
            .onSuccess { _message.value = Copy.exportDoneText(it.foods, it.records, it.covers) }
            .onFailure { _message.value = Copy.exportFailedText(it.message ?: Copy.UNKNOWN_ERROR) }
    }

    fun import(uri: Uri) = launch {
        backup.importFrom(uri)
            .onSuccess {
                // 导入成功后清小组件状态：它存的是旧库的 foodId，新库里已不存在，
                // 不清的话小组件会一直显示已不存在的食物名，直到用户下次点击才变成“食物没了”。
                runCatching { com.meayu.fanfan.ui.widget.WidgetStateStore(fanApp).clear() }
                _message.value = Copy.importDoneText(it.foods, it.records, it.covers, it.skipped, it.coversMissing, it.rewritten)
            }
            .onFailure { _message.value = Copy.importFailedText(it.message ?: Copy.UNKNOWN_ERROR) }
    }

    // ---- 检查更新（1.3.2，用户主动触发，默认不联网）----

    fun checkForUpdate() {
        val current = _updateState.value
        if (current is UpdateUiState.Checking || current is UpdateUiState.Downloading) return
        _updateState.value = UpdateUiState.Checking
        viewModelScope.launch {
            try {
                when (val result = updateChecker.checkForUpdate(BuildConfig.VERSION_NAME)) {
                    is UpdateCheckResult.Available -> _updateState.value = UpdateUiState.Available(result.manifest)
                    UpdateCheckResult.UpToDate -> _updateState.value = UpdateUiState.UpToDate
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("SettingsUpdate", "检查更新失败", e)
                _updateState.value = UpdateUiState.Failed(Copy.UPDATE_FAILED)
            }
        }
    }

    /** 下载新版本 APK 并拉起系统安装器；未授权「安装未知应用」时先带用户去授权页。 */
    fun downloadAndInstallUpdate() {
        val manifest = (_updateState.value as? UpdateUiState.Available)?.manifest ?: return
        _updateState.value = UpdateUiState.Downloading(0, manifest.size)
        viewModelScope.launch {
            try {
                val file = updateChecker.downloadApk(manifest, File(fanApp.filesDir, "updates")) { downloaded, total ->
                    _updateState.value = UpdateUiState.Downloading(downloaded, total)
                }
                _updateState.value = UpdateUiState.Ready(manifest.version)
                requestInstall(file)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("SettingsUpdate", "下载更新包失败", e)
                _updateState.value = UpdateUiState.Failed(Copy.UPDATE_DOWNLOAD_FAILED)
            }
        }
    }

    /** Ready 状态（已下载完成）时再次拉起系统安装器。 */
    fun installReadyUpdate() {
        val version = (_updateState.value as? UpdateUiState.Ready)?.version ?: return
        val file = updateChecker.downloadedApk(File(fanApp.filesDir, "updates"), version)
        if (!file.isFile) {
            _updateState.value = UpdateUiState.Failed(Copy.UPDATE_APK_MISSING)
            return
        }
        requestInstall(file)
    }

    private fun requestInstall(file: File) {
        if (canInstallPackages(fanApp)) installApk(fanApp, file)
        else openUnknownAppSourcesSettings(fanApp)
    }

    private fun launch(block: suspend () -> Unit) {
        // 以前这里把所有 setter 的异常一律吞掉：DataStore 写失败时界面无反馈，用户以为改上了。
        viewModelScope.launch {
            runCatching { block() }.onFailure { _message.value = Copy.SAVE_FAILED }
        }
    }
}
