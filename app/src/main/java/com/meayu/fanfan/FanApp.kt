package com.meayu.fanfan

import android.app.Application
import android.util.Log
import com.meayu.fanfan.data.backup.BackupRepository
import com.meayu.fanfan.data.prefs.SettingsStore
import com.meayu.fanfan.data.room.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class FanApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.get(this) }
    val settings: SettingsStore by lazy { SettingsStore(this) }

    /** 推送点开时要展示的餐次：MainActivity 从通知意图里取出来放这里，首页 ViewModel 消费后清掉。 */
    val pushMeal = MutableStateFlow<Int?>(null)

    /** 外部入口（通知 / 小组件）要求回到首页：FanfanRoot 消费后清掉。 */
    val openHome = MutableStateFlow(false)

    /** 一次性事件通道：替代可变的 pushMeal，避免旋转时重放旧餐次。 */
    val pushMealEvents = kotlinx.coroutines.flow.MutableSharedFlow<Int>(extraBufferCapacity = 1)

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // 启动任务改单协程串行（P0-2）：清种子 → 自动备份 → 推送排班 → R2 补传。
        // 顺序理由：种子未清完就备份会把预置菜备进去；备份与排班/补传抢库与 DataStore，
        // 并发时会互相等待增加冷启动抖动。用 SupervisorJob 保证单步失败不阻断后续。
        appScope.launch {
            // 1 清种子（幂等，0.9.12 起新装空菜单，老用户收尾）
            runCatching { database.foodDao().deleteUntouchedSeeds() }
                .onFailure { Log.e(TAG, "清理预置菜失败", it) }
            // 2 自动备份检查（满 7 天才重做，权限口径不变，不用 WorkManager）
            runCatching {
                val repo = BackupRepository(this@FanApp, database, settings)
                val latest = repo.latestAutoBackup()
                val stale = latest == null ||
                    System.currentTimeMillis() - latest.lastModified() >= AUTO_BACKUP_INTERVAL_MILLIS
                if (stale) {
                    repo.createAutoBackup().onFailure { Log.w(TAG, "自动备份失败", it) }
                }
            }.onFailure { Log.w(TAG, "自动备份检查失败", it) }
            // 3 推送重排（重启清闹钟，打开一次即恢复，无需开机权限）
            runCatching { com.meayu.fanfan.ui.reminder.ReminderScheduler.rescheduleAll(this@FanApp) }
                .onFailure { Log.w(TAG, "饭点推送排班失败", it) }
            // 4 R2 补传（上次未传成，开 App 补一次，失败保留下次）
            runCatching {
                com.meayu.fanfan.data.r2.R2Uploader.retryPendingIfAny(this@FanApp, settings)
            }.onFailure { Log.w(TAG, "拍照同步断点续传失败", it) }
        }
    }

    private companion object {
        const val TAG = "FanApp"
        const val AUTO_BACKUP_INTERVAL_MILLIS = 7L * 24 * 60 * 60 * 1000
    }
}
