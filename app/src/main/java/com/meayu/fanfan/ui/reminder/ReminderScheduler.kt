package com.meayu.fanfan.ui.reminder

import com.meayu.fanfan.domain.Copy
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.meayu.fanfan.data.prefs.SettingsStore
import com.meayu.fanfan.domain.MealBits
import com.meayu.fanfan.domain.PushTimes
import com.meayu.fanfan.domain.nextPushTrigger
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.flow.first

/**
 * 推送排班（路线 B）：只用系统 AlarmManager，不加 WorkManager 依赖。
 * - 不用 setExact / setExactAndAllowWhileIdle：那需要 SCHEDULE_EXACT_ALARM，
 *   用户只批了通知权限，没批精确闹钟权限，这里用 setAndAllowWhileIdle，
 *   Doze 下也能触发，但时间只能保证“约”，不承诺分秒不差。
 * - 闹钟是一次性的：接收器触发后自己排下一天，开关关闭时全部取消。
 * - 重启后闹钟会清掉：App 启动时（FanApp.onCreate）若推送开着就重新排一次，
 *   所以重启后打开一次 App 即可恢复，不需要 RECEIVE_BOOT_COMPLETED 权限。
 * - 通知渠道只建一次，重复建不影响已有设置。
 */
object ReminderScheduler {

    const val CHANNEL_ID = "fanfan_meal"
    const val ACTION_MEAL = "com.meayu.fanfan.reminder.MEAL"
    const val EXTRA_MEAL_BIT = "mealBit"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                Copy.NOTIFICATION_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = Copy.NOTIFICATION_CHANNEL_DESC
            },
        )
    }

    /** 按当前偏好重新排班：主开关关着就全部取消，开着就只排打开的那几顿。 */
    suspend fun rescheduleAll(context: Context) {
        val settings = SettingsStore(context).flow.first()
        if (!settings.pushEnabled) {
            cancelAll(context)
            return
        }
        ensureChannel(context)
        val enabled = listOf(
            MealBits.BREAKFAST to settings.pushBreakfast,
            MealBits.LUNCH to settings.pushLunch,
            MealBits.DINNER to settings.pushDinner,
            MealBits.LATE_NIGHT to settings.pushLateNight,
        )
        enabled.forEach { (meal, on) ->
            if (on) scheduleMeal(context, meal) else cancelMeal(context, meal)
        }
    }

    /** 只排某一顿的下一次（接收器触发后调用，保证每天都有一次）。 */
    fun scheduleMeal(context: Context, mealBit: Int) {
        // 以前非法位值时静默 return，连日志都没有，排班丢了都不知道为什么。
        val (hour, minute) = PushTimes.forMeal(mealBit) ?: run {
            Log.w("ReminderScheduler", "推送排班遇到非法餐次位值：$mealBit，已跳过")
            return
        }
        val zone = ZoneId.systemDefault()
        val next = nextPushTrigger(hour, minute, LocalDateTime.now(zone))
        val triggerMillis = next.atZone(zone).toInstant().toEpochMilli()
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        manager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerMillis,
            mealPendingIntent(context, mealBit),
        )
    }

    fun cancelMeal(context: Context, mealBit: Int) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        manager.cancel(mealPendingIntent(context, mealBit))
    }

    fun cancelAll(context: Context) {
        MealBits.ALL.forEach { cancelMeal(context, it) }
    }

    fun mealPendingIntent(context: Context, mealBit: Int): PendingIntent {
        val intent = Intent(context, MealReminderReceiver::class.java).apply {
            action = ACTION_MEAL
            putExtra(EXTRA_MEAL_BIT, mealBit)
        }
        return PendingIntent.getBroadcast(
            context,
            mealBit,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
