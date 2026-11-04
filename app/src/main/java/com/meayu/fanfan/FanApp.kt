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

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // 0.9.12 起没有内置食物库：新装就是空菜单，用户自己添加。
        // 老用户升级时，把没动过的预置菜清掉（见 FoodDao.deleteUntouchedSeeds 的保留规则），
        // 跑在后台，不阻塞首屏；以后不再新增预置菜，这一步天然幂等。
        appScope.launch {
            runCatching { database.foodDao().deleteUntouchedSeeds() }
                .onFailure { Log.e(TAG, "清理预置菜失败", it) }
        }
        // 自动备份改为打开 App 时按约 7 天间隔检查触发：不再用 WorkManager，避免它把
        // WAKE_LOCK / ACCESS_NETWORK_STATE / RECEIVE_BOOT_COMPLETED / FOREGROUND_SERVICE
        // 合并进 APK，破坏「除饭点推送通知外不申请其他权限」口径。代价是不再有后台定时，
        // 每次打开 App 都检查一次，满 7 天且最近没有可用的自动备份时才重做一份，只留最近 3 份。
        appScope.launch {
            runCatching {
                val repo = BackupRepository(this@FanApp, database, settings)
                val latest = repo.latestAutoBackup()
                val stale = latest == null ||
                    System.currentTimeMillis() - latest.lastModified() >= AUTO_BACKUP_INTERVAL_MILLIS
                if (stale) {
                    repo.createAutoBackup().onFailure { Log.w(TAG, "自动备份失败", it) }
                }
            }.onFailure { Log.w(TAG, "自动备份检查失败", it) }
        }
        // 推送排班也在启动时重排一次：重启会清掉 AlarmManager 的闹钟，
        // 打开一次 App 即可恢复，不需要另外申请开机启动权限。
        appScope.launch {
            runCatching { com.meayu.fanfan.ui.reminder.ReminderScheduler.rescheduleAll(this@FanApp) }
                .onFailure { Log.w(TAG, "饭点推送排班失败", it) }
        }
        // 拍照同步断点续传（0.9.13）：上次没传成的照片，打开 App 时补传一次；失败保留下次再试。
        // 不用 WorkManager（理由同上，权限口径不能脏），也不弹提示，结果留在设置页看。
        appScope.launch {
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
