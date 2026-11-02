package com.meayu.fanfan.data.room

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodDao {

    @Query("SELECT * FROM foods ORDER BY isFavorite DESC, name ASC")
    fun observeAll(): Flow<List<Food>>

    @Query("SELECT * FROM foods WHERE isBlocked = 0 ORDER BY name ASC")
    fun observeActive(): Flow<List<Food>>

    @Query("SELECT * FROM foods WHERE id = :id")
    suspend fun getById(id: Long): Food?

    @Query("SELECT * FROM foods WHERE seedKey = :seedKey LIMIT 1")
    suspend fun getBySeedKey(seedKey: String): Food?

    @Query("SELECT * FROM foods ORDER BY id ASC")
    suspend fun allOnce(): List<Food>

    @Query("SELECT COUNT(*) FROM foods")
    suspend fun count(): Int

    @Query("SELECT seedKey FROM foods WHERE seedKey IS NOT NULL")
    suspend fun allSeedKeys(): List<String>

    /**
     * 推荐候选池：只做 SQL 能干净表达的硬过滤。
     * 忌口与软排除在内存层处理（docs/02 §3.2）。
     */
    @Query(
        """
        SELECT * FROM foods
        WHERE isBlocked = 0
          AND (mealTypes = 0 OR (mealTypes & :mealBit) != 0)
          AND spicy <= :maxSpicy
          AND priceLevel <= :maxPrice
          AND (lastEatenAt IS NULL OR lastEatenAt < :repeatSince)
        """,
    )
    suspend fun recommendPool(
        mealBit: Int,
        maxSpicy: Int,
        maxPrice: Int,
        repeatSince: Long,
    ): List<Food>

    /** 不做防重复过滤的池子，用于"池子枯竭"回退。 */
    @Query(
        """
        SELECT * FROM foods
        WHERE isBlocked = 0
          AND (mealTypes = 0 OR (mealTypes & :mealBit) != 0)
          AND spicy <= :maxSpicy
          AND priceLevel <= :maxPrice
        """,
    )
    suspend fun basePool(mealBit: Int, maxSpicy: Int, maxPrice: Int): List<Food>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(food: Food): Long

    @Insert
    suspend fun insertAll(foods: List<Food>): List<Long>

    @Update
    suspend fun update(food: Food)

    @Delete
    suspend fun delete(food: Food)

    @Query("UPDATE foods SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE foods SET isBlocked = :blocked WHERE id = :id")
    suspend fun setBlocked(id: Long, blocked: Boolean)

    @Query("UPDATE foods SET lastEatenAt = :at, eatenCount = eatenCount + 1 WHERE id = :id")
    suspend fun markEaten(id: Long, at: Long)

    /** 冗余字段的唯一重算入口：导入、删记录后调用（docs/02 §3.2）。 */
    @Query(
        """
        UPDATE foods SET
          lastEatenAt = (SELECT MAX(eatenAt) FROM eat_records WHERE foodId = foods.id),
          eatenCount = (SELECT COUNT(*) FROM eat_records WHERE foodId = foods.id)
        """,
    )
    suspend fun recomputeAggregates()

    @Query("DELETE FROM foods")
    suspend fun clear()
}
