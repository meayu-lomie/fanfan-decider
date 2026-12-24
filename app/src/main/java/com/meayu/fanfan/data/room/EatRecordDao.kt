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
     * 每道菜最近一条评价：“最近”按吃饭时间 eatenAt 算，时间并列再按自增 id 取最大。以前按 MAX(id) 取，和 recomputeAggregates 按 MAX(eatenAt) 的口径不一致。
     * ratedAt 用 COALESCE 兜底：v1 早期数据没有评价时间时退回吃饭时间。
     */
    @Query(
        """
        SELECT r.foodId, r.rating, COALESCE(r.ratedAt, r.eatenAt) AS ratedAt FROM eat_records r
        JOIN (SELECT foodId, MAX(eatenAt) AS maxAt FROM eat_records GROUP BY foodId) m
          ON r.foodId = m.foodId AND r.eatenAt = m.maxAt
        WHERE r.id = (SELECT MAX(id) FROM eat_records WHERE foodId = r.foodId AND eatenAt = m.maxAt)
        """,
    )
    fun observeLatestRatings(): Flow<List<FoodRating>>

    @Query(
        """
        SELECT r.foodId, r.rating, COALESCE(r.ratedAt, r.eatenAt) AS ratedAt FROM eat_records r
        JOIN (SELECT foodId, MAX(eatenAt) AS maxAt FROM eat_records GROUP BY foodId) m
          ON r.foodId = m.foodId AND r.eatenAt = m.maxAt
        WHERE r.id = (SELECT MAX(id) FROM eat_records WHERE foodId = r.foodId AND eatenAt = m.maxAt)
        """,
    )
    suspend fun latestRatings(): List<FoodRating>

    @Query("SELECT * FROM eat_records ORDER BY id ASC")
    suspend fun allOnce(): List<EatRecord>

    @Insert
    suspend fun insert(record: EatRecord): Long

    /** 改评只动 rating 与 ratedAt，软排除期从评价时刻起算（docs/02 §3.2）。 */
    @Query("UPDATE eat_records SET rating = :rating, ratedAt = :ratedAt WHERE id = :id")
    suspend fun updateRating(id: Long, rating: Int, ratedAt: Long)

    /** 撤销评价：回到未评，ratedAt 一并清空，不影响吃饭记录本身。 */
    @Query("UPDATE eat_records SET rating = 0, ratedAt = NULL WHERE id = :id")
    suspend fun clearRating(id: Long)

    /** 历史页撤销改评：把 rating / ratedAt 恢复为改评前的值（rating 可为 0，ratedAt 可空）。 */
    @Query("UPDATE eat_records SET rating = :rating, ratedAt = :ratedAt WHERE id = :id")
    suspend fun restoreRating(id: Long, rating: Int, ratedAt: Long?)

    @Query("SELECT * FROM eat_records WHERE id = :id")
    suspend fun getById(id: Long): EatRecord?

    @Query("DELETE FROM eat_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM eat_records")
    suspend fun clear()
}
