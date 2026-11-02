package com.meayu.fanfan.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EatRecordDao {

    @Query("SELECT * FROM eat_records ORDER BY eatenAt DESC")
    fun observeAll(): Flow<List<EatRecord>>

    /**
     * 每道菜最近一条评价（按自增 id 取最新，避免同一时间戳并列）。
     * ratedAt 用 COALESCE 兜底：v1 早期数据没有评价时间时退回吃饭时间。
     */
    @Query(
        """
        SELECT foodId, rating, COALESCE(ratedAt, eatenAt) AS ratedAt FROM eat_records
        WHERE id IN (SELECT MAX(id) FROM eat_records GROUP BY foodId)
        """,
    )
    fun observeLatestRatings(): Flow<List<FoodRating>>

    @Query(
        """
        SELECT foodId, rating, COALESCE(ratedAt, eatenAt) AS ratedAt FROM eat_records
        WHERE id IN (SELECT MAX(id) FROM eat_records GROUP BY foodId)
        """,
    )
    suspend fun latestRatings(): List<FoodRating>

    @Query("SELECT * FROM eat_records ORDER BY id ASC")
    suspend fun allOnce(): List<EatRecord>

    @Query("SELECT * FROM eat_records WHERE id = :id")
    suspend fun getById(id: Long): EatRecord?

    @Insert
    suspend fun insert(record: EatRecord): Long

    /** 改评只动 rating 与 ratedAt，软排除期从评价时刻起算（docs/02 §3.2）。 */
    @Query("UPDATE eat_records SET rating = :rating, ratedAt = :ratedAt WHERE id = :id")
    suspend fun updateRating(id: Long, rating: Int, ratedAt: Long)

    @Query("DELETE FROM eat_records")
    suspend fun clear()
}
