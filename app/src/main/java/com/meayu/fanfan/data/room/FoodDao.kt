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

    @Query("SELECT * FROM foods WHERE id = :id")
    suspend fun getById(id: Long): Food?

    @Query("SELECT * FROM foods WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): Food?

    @Query("SELECT * FROM foods ORDER BY id ASC")
    suspend fun allOnce(): List<Food>

    @Query("SELECT COUNT(*) FROM foods")
    suspend fun count(): Int

    /**
     * 0.9.12 起不再有内置食物库：清掉没被用户动过的预置菜。
     * 只删同时满足的：是预置（seedKey 非空）、没收藏、没封印、没加封面、从没被记过一顿。
     * 吃过、收藏、封印、加过封面的预置菜已经是用户自己的数据，留着不动；
     * 以后不再新增预置菜，这条语句每次启动跑都是幂等的，删完就删无可删。
     */
    @Query("DELETE FROM foods WHERE seedKey IS NOT NULL AND isFavorite = 0 AND isBlocked = 0 AND coverUri IS NULL AND id NOT IN (SELECT foodId FROM eat_records)")
    suspend fun deleteUntouchedSeeds(): Int

    @Query("SELECT seedKey FROM foods WHERE seedKey IS NOT NULL")
    suspend fun allSeedKeys(): List<String>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(food: Food): Long

    @Insert
    suspend fun insertAll(foods: List<Food>): List<Long>

    /** 返回受影响行数：0 行时调用方不得谎报保存成功。 */
    @Update
    suspend fun update(food: Food): Int

    @Delete
    suspend fun delete(food: Food)

    @Query("UPDATE foods SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE foods SET isBlocked = :blocked WHERE id = :id")
    suspend fun setBlocked(id: Long, blocked: Boolean)

    /** 只改封面路径，不碰 lastEatenAt / eatenCount（导入封面时用，避免 @Update 覆盖重算值）。 */
    @Query("UPDATE foods SET coverUri = :coverUri WHERE id = :id")
    suspend fun setCover(id: Long, coverUri: String?)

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
