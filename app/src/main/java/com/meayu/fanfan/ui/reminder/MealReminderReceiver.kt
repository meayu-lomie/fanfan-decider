package com.meayu.fanfan.ui.reminder

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.meayu.fanfan.MainActivity
import com.meayu.fanfan.R
import com.meayu.fanfan.data.prefs.SettingsStore
import com.meayu.fanfan.data.room.AppDatabase
import com.meayu.fanfan.domain.Copy
import com.meayu.fanfan.domain.MealBits
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * 饭点推送接收器（路线 B）：
 * 1. 先查推送主开关和这顿的开关：关了就什么都不做，但仍排下一天（用户以后再打开时闹钟还在）。
 * 2. 再查通知权限：Android 13 以上没权限时 notify 会被系统挡掉，这里直接跳过，不伪装成已提醒。
 * 3. 再查今天这顿有没有记录：有了就跳过，不重复提醒；没有才弹通知。
 * 4. 无论弹没弹，都排这一顿的下一次，否则明天就没提醒了。
 * 失败只记日志，不崩、不伪成功；通知点开回到 App 首页，并带上这顿的餐次，首页直接停在那顿上。
 */
class MealReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val mealBit = intent.getIntExtra(ReminderScheduler.EXTRA_MEAL_BIT, 0)
        if (mealBit == 0) return
        val pending = goAsync()
        scope.launch {
            try {
                handle(context, mealBit)
            } catch (e: Exception) {
                Log.w(TAG, "饭点推送处理失败", e)
            } finally {
                // 下一次排班必须做，否则明天就没提醒了；排班本身失败也记日志，不崩。
                runCatching { ReminderScheduler.scheduleMeal(context, mealBit) }
                    .onFailure { Log.w(TAG, "饭点推送重排失败", it) }
                pending.finish()
            }
        }
    }

    private suspend fun handle(context: Context, mealBit: Int) {
        val settings = SettingsStore(context).flow.first()
        val mealOn = when (mealBit) {
            MealBits.BREAKFAST -> settings.pushBreakfast
            MealBits.LUNCH -> settings.pushLunch
            MealBits.DINNER -> settings.pushDinner
            MealBits.LATE_NIGHT -> settings.pushLateNight
            else -> false
        }
        if (!settings.pushEnabled || !mealOn) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val db = AppDatabase.get(context)
        val hasRecordToday = db.eatRecordDao().allOnce().any { record ->
            record.mealType == mealBit &&
                Instant.ofEpochMilli(record.eatenAt).atZone(zone).toLocalDate() == today
        }
        if (hasRecordToday) return

        ReminderScheduler.ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra(ReminderScheduler.EXTRA_MEAL_BIT, mealBit)
        }
        val open = PendingIntent.getActivity(
            context,
            mealBit,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(Copy.reminderText(Copy.mealLabel(mealBit)))
            .setContentText(Copy.NOTIFICATION_TEXT)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(mealBit, notification)
    }

    private companion object {
        const val TAG = "MealReminder"
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
