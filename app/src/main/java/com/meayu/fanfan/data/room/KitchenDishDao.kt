package com.meayu.fanfan.data.room

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface KitchenDishDao {

    @Query("SELECT * FROM kitchen_dishes ORDER BY name ASC")
    fun observeAll(): Flow<List<KitchenDish>>

    @Query("SELECT * FROM kitchen_dishes WHERE id = :id")
    suspend fun getById(id: Long): KitchenDish?

    @Query("SELECT * FROM kitchen_dishes WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): KitchenDish?

    @Query("SELECT * FROM kitchen_dishes ORDER BY id ASC")
    suspend fun allOnce(): List<KitchenDish>

    @Insert
    suspend fun insert(dish: KitchenDish): Long

    @Update
    suspend fun update(dish: KitchenDish): Int

    @Delete
    suspend fun delete(dish: KitchenDish)

    @Query("UPDATE kitchen_dishes SET lastCookedAt = :at, cookedCount = cookedCount + 1 WHERE id = :id")
    suspend fun markCooked(id: Long, at: Long)

    @Query("DELETE FROM kitchen_dishes")
    suspend fun clear()
}
