package com.meayu.fanfan.domain

import com.meayu.fanfan.data.prefs.Settings
import com.meayu.fanfan.data.room.EatRecord
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * P1：从 HomeViewModel 拆出的提醒/备份横幅纯计算，可独立单测。
 * 不读 DB/时钟，全部由调用方传入。
 */
object ReminderBannerHolder {

    fun computeReminderMeal(s: Settings, records: List<EatRecord>, hasFoods: Boolean): Int? {
        if (!hasFoods) return null
        val now = LocalTime.now()
        val meal = reminderMealAt(now) ?: return null
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val hasRecordToday = records.any { record ->
            record.mealType == meal &&
                Instant.ofEpochMilli(record.eatenAt).atZone(zone).toLocalDate() == today
        }
        val dismissed = s.dismissedMealBit == meal && s.dismissedMealDate == today.toString()
        return if (shouldShowReminder(meal, hasRecordToday, dismissed)) meal else null
    }

    fun computeBackupBanner(s: Settings, records: List<EatRecord>): Pair<Boolean, Long> {
        val nowMillis = System.currentTimeMillis()
        val sevenDays = 7L * 24 * 60 * 60 * 1000
        val todayStr = LocalDate.now().toString()
        val show = s.backupBannerDismissedDate != todayStr &&
            ((s.lastBackupAt == 0L && records.isNotEmpty()) ||
                (s.lastBackupAt != 0L && nowMillis - s.lastBackupAt > sevenDays))
        val overdue = if (s.lastBackupAt == 0L) 0L
            else (nowMillis - s.lastBackupAt) / (24 * 60 * 60 * 1000)
        return show to overdue
    }
}
