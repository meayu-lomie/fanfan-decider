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
     * 每道菜最近一条**已评价**记录（rating != 0），按评价时刻 COALESCE(ratedAt, eatenAt) 最新、同刻 id 最大。
     * 以前按 MAX(eatenAt) 取最近一顿饭有两处反馈错配：
     * 1) 点「就它了」新写一条 rating=0 的记录会立刻把上次「好吃/不想再吃」顶成未评；
     * 2) 在历史页给较早的一顿补评（ratedAt 已更新为现在）时，因为该行 eatenAt 不是最大而根本不被选中。
     * 改为只看 rating != 0 后两者同时修复，撤销评价（清回 0）后自然回落到上一次仍有效的评价。
     */
    @Query(
        """
        SELECT r.foodId, r.rating, COALESCE(r.ratedAt, r.eatenAt) AS ratedAt FROM eat_records r
        JOIN (
          SELECT foodId, MAX(COALESCE(ratedAt, eatenAt)) AS maxRatedAt
          FROM eat_records WHERE rating != 0 GROUP BY foodId
        ) m ON r.foodId = m.foodId AND COALESCE(r.ratedAt, r.eatenAt) = m.maxRatedAt
        WHERE r.rating != 0
          AND r.id = (
            SELECT MAX(r2.id) FROM eat_records r2
            WHERE r2.foodId = r.foodId AND r2.rating != 0
              AND COALESCE(r2.ratedAt, r2.eatenAt) = m.maxRatedAt
          )
        """,
    )
    fun observeLatestRatings(): Flow<List<FoodRating>>

    @Query(
        """
        SELECT r.foodId, r.rating, COALESCE(r.ratedAt, r.eatenAt) AS ratedAt FROM eat_records r
        JOIN (
          SELECT foodId, MAX(COALESCE(ratedAt, eatenAt)) AS maxRatedAt
          FROM eat_records WHERE rating != 0 GROUP BY foodId
        ) m ON r.foodId = m.foodId AND COALESCE(r.ratedAt, r.eatenAt) = m.maxRatedAt
        WHERE r.rating != 0
          AND r.id = (
            SELECT MAX(r2.id) FROM eat_records r2
            WHERE r2.foodId = r.foodId AND r2.rating != 0
              AND COALESCE(r2.ratedAt, r2.eatenAt) = m.maxRatedAt
          )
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
