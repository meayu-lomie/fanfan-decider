package com.meayu.fanfan.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.meayu.fanfan.data.prefs.SettingsStore
import com.meayu.fanfan.data.room.AppDatabase
import com.meayu.fanfan.data.room.EatRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

data class BackupSummary(
    val foods: Int,
    val records: Int,
    val skipped: Int,
)

/**
 * 备份的 IO 部分。映射与校验在 BackupMapper（可单测），这里只负责读写和事务。
 */
class BackupRepository(
    private val context: Context,
    private val db: AppDatabase,
    private val settingsStore: SettingsStore,
) {

    suspend fun exportTo(uri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val foods = db.foodDao().allOnce()
            val records = db.eatRecordDao().allOnce()
            val settings = settingsStore.flow.first()
            val file = BackupMapper.toBackup(foods, records, settings, System.currentTimeMillis())
            val text = backupJson.encodeToString(file)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(text.toByteArray(Charsets.UTF_8))
            } ?: error("打不开目标文件")
            BackupSummary(file.foods.size, file.records.size, 0)
        }
    }

    suspend fun importFrom(uri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.use { input ->
                input.readBytes().toString(Charsets.UTF_8)
            } ?: error("打不开备份文件")

            val file = backupJson.decodeFromString<BackupFile>(text)
            val plan = BackupMapper.planImport(file, System.currentTimeMillis())

            var insertedRecords = 0
            db.withTransaction {
                db.eatRecordDao().clear()
                db.foodDao().clear()

                val idMap = mutableMapOf<Long, Long>()
                file.foods.forEachIndexed { index, old ->
                    val newId = db.foodDao().insert(plan.foods[index])
                    idMap[old.id] = newId
                }

                plan.records.forEach { pending ->
                    val newFoodId = idMap[pending.oldFoodId] ?: return@forEach
                    db.eatRecordDao().insert(
                        EatRecord(
                            foodId = newFoodId,
                            mealType = pending.mealType,
                            eatenAt = pending.eatenAt,
                            rating = pending.rating,
                            ratedAt = pending.ratedAt,
                        ),
                    )
                    insertedRecords += 1
                }

                // 派生字段重算（docs/02 §3.2）
                db.foodDao().recomputeAggregates()
            }

            settingsStore.applyAll(plan.settings)

            BackupSummary(
                foods = plan.foods.size,
                records = insertedRecords,
                skipped = plan.skippedRecords,
            )
        }
    }
}
