package com.meayu.fanfan

import android.app.Application
import android.util.Log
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
        // 自动备份排班：KEEP 策略，重复启动不会重复排班；约 7 天一次，只留最近 3 份。
        appScope.launch {
            runCatching { com.meayu.fanfan.data.backup.BackupWorker.schedule(this@FanApp) }
                .onFailure { Log.w(TAG, "自动备份排班失败", it) }
        }
        // 推送排班也在启动时重排一次：重启会清掉 AlarmManager 的闹钟，
        // 打开一次 App 即可恢复，不需要另外申请开机启动权限。
        appScope.launch {
            runCatching { com.meayu.fanfan.ui.reminder.ReminderScheduler.rescheduleAll(this@FanApp) }
                .onFailure { Log.w(TAG, "饭点推送排班失败", it) }
        }
    }

    private companion object {
        const val TAG = "FanApp"
    }
}
