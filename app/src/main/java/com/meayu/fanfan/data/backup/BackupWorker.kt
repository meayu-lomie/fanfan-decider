package com.meayu.fanfan.data.backup

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.meayu.fanfan.FanApp
import java.util.concurrent.TimeUnit

/**
 * 自动备份 Worker（0.8）：每 7 天写一份 zip 到应用内部 backups/，只留最近 3 份。
 * - 不设网络/充电约束：备份是纯本地写文件，没必要等充电；WorkManager 在省电模式下
 *   仍可能推迟执行，所以文档里写“约 7 天”，不承诺第 7 天准时。
 * - 失败返回 failure，不无限重试：下个周期还会再试一次，失败不该把手机拖垮。
 * - 调度在 FanApp.onCreate 里用 KEEP 策略入队，重复启动不会重复排班。
 */
class BackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? FanApp ?: return Result.failure()
        return try {
            val repo = BackupRepository(app, app.database, app.settings)
            repo.createAutoBackup()
                .onSuccess { Log.i(TAG, "自动备份完成") }
                .onFailure { Log.w(TAG, "自动备份失败", it) }
                .fold(
                    onSuccess = { Result.success() },
                    onFailure = { Result.failure() },
                )
        } catch (e: Exception) {
            Log.w(TAG, "自动备份异常", e)
            Result.failure()
        }
    }

    companion object {
        const val UNIQUE_NAME = "fanfan-auto-backup"
        private const val TAG = "BackupWorker"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<BackupWorker>(7, TimeUnit.DAYS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
