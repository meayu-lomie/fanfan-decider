package com.meayu.fanfan.data.repo

import com.meayu.fanfan.data.room.AppDatabase
import com.meayu.fanfan.data.room.EatRecord
import kotlinx.coroutines.flow.Flow

/** 吃饭记录仓：补 C-2 缺失的仓，让 Home/History/Widget/提醒统一走此入口而非直连 DAO。 */
class EatRecordRepository(private val db: AppDatabase) {
    private val dao get() = db.eatRecordDao()
    fun observeAll(): Flow<List<EatRecord>> = dao.observeAll()
    suspend fun allOnce(): List<EatRecord> = dao.allOnce()
    suspend fun insert(record: EatRecord): Long = dao.insert(record)
    suspend fun updateRating(recordId: Long, rating: Int, ratedAt: Long) = dao.updateRating(recordId, rating, ratedAt)
    suspend fun deleteById(recordId: Long) = dao.deleteById(recordId)
    suspend fun latestRatings() = dao.latestRatings()
    suspend fun clear() = dao.clear()
}
