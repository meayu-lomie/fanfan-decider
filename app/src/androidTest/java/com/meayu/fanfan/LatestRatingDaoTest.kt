package com.meayu.fanfan

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.meayu.fanfan.data.room.AppDatabase
import com.meayu.fanfan.data.room.EatRecord
import com.meayu.fanfan.data.room.Food
import com.meayu.fanfan.domain.MealBits
import com.meayu.fanfan.domain.RatingValue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A② DAO 反馈口径验证：latestRatings / observeLatestRatings 只取「最近一条已评价（rating != 0）」记录，
 * 按 COALESCE(ratedAt, eatenAt) 最新、同刻 id 最大。必须在真实 SQLite/Room 上跑（内存库）。
 */
@RunWith(AndroidJUnit4::class)
class LatestRatingDaoTest {

    private lateinit var db: AppDatabase
    private val baseTime = 1_760_000_000_000L

    @Before
    fun setUp() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun insertFood(name: String): Long = db.foodDao().insert(
        Food(
            id = 0, name = name, category = "米饭", mealTypes = MealBits.NONE, tags = "",
            kind = "dish", priceLevel = 1, spicy = 0, seedKey = null, isCustom = true,
            isFavorite = false, isBlocked = false, lastEatenAt = null, eatenCount = 0, createdAt = baseTime,
        ),
    )

    private suspend fun insertRecord(foodId: Long, rating: Int, eatenAt: Long, ratedAt: Long? = eatenAt): Long =
        db.eatRecordDao().insert(
            EatRecord(foodId = foodId, mealType = MealBits.LUNCH, eatenAt = eatenAt, rating = rating, ratedAt = ratedAt),
        )

    @Test
    fun 确认新餐写入未评记录不会顶掉上一次好评() = runBlocking {
        val foodId = insertFood("番茄鸡蛋面")
        val t1 = baseTime - 5 * 86_400_000L
        val t2 = baseTime
        insertRecord(foodId, RatingValue.GOOD, t1, t1)

        val before = db.eatRecordDao().latestRatings().associateBy { it.foodId }
        assertEquals(RatingValue.GOOD, before.getValue(foodId).rating)
        assertEquals(t1, before.getValue(foodId).ratedAt)

        // 再确认吃了一顿但还没评价：写入 rating=0, ratedAt=null
        insertRecord(foodId, RatingValue.NONE, t2, null)

        val after = db.eatRecordDao().latestRatings().associateBy { it.foodId }
        assertEquals("新插入未评记录不能顶掉上一顿的好评", RatingValue.GOOD, after.getValue(foodId).rating)
        assertEquals(t1, after.getValue(foodId).ratedAt)
        val observed = db.eatRecordDao().observeLatestRatings().first().associateBy { it.foodId }
        assertEquals(RatingValue.GOOD, observed.getValue(foodId).rating)
    }

    @Test
    fun 历史页补评较早记录后按评价时刻立即成为最新评价() = runBlocking {
        val foodId = insertFood("沙县小吃")
        val t1 = baseTime - 10 * 86_400_000L
        val t2 = baseTime - 3 * 86_400_000L
        val olderId = insertRecord(foodId, RatingValue.NONE, t1, null)
        insertRecord(foodId, RatingValue.SOSO, t2, t2)

        // 给 10 天前那顿补评「不想再吃」，ratedAt 是现在
        val nowRatingAt = baseTime
        db.eatRecordDao().updateRating(olderId, RatingValue.NEVER, nowRatingAt)
        val afterNever = db.eatRecordDao().latestRatings().associateBy { it.foodId }
        assertEquals("给较早记录补评应立即成为最新评价（旧 SQL 会错取 3 天前那顿）", RatingValue.NEVER, afterNever.getValue(foodId).rating)
        assertEquals(nowRatingAt, afterNever.getValue(foodId).ratedAt)

        // 改成「好吃」（ratedAt 再往后推）：最新非零评价变为好吃
        val laterRatedAt = baseTime + 86_400_000L
        db.eatRecordDao().updateRating(olderId, RatingValue.GOOD, laterRatedAt)
        val afterGood = db.eatRecordDao().latestRatings().associateBy { it.foodId }
        assertEquals(RatingValue.GOOD, afterGood.getValue(foodId).rating)
        assertEquals(laterRatedAt, afterGood.getValue(foodId).ratedAt)
    }

    @Test
    fun 撤销最新评价后回落到上一次有效评价且全撤销后消失() = runBlocking {
        val foodId = insertFood("饺子")
        val r1 = insertRecord(foodId, RatingValue.GOOD, baseTime - 5 * 86_400_000L, baseTime - 5 * 86_400_000L)
        val r2 = insertRecord(foodId, RatingValue.SOSO, baseTime - 2 * 86_400_000L, baseTime - 2 * 86_400_000L)

        assertEquals(RatingValue.SOSO, db.eatRecordDao().latestRatings().associateBy { it.foodId }.getValue(foodId).rating)
        db.eatRecordDao().clearRating(r2)
        assertEquals("撤销第二条评价后应回落到第一条好评", RatingValue.GOOD, db.eatRecordDao().latestRatings().associateBy { it.foodId }.getValue(foodId).rating)
        db.eatRecordDao().clearRating(r1)
        assertNull("全部评价撤销后该菜不应再返回 latestRating", db.eatRecordDao().latestRatings().firstOrNull { it.foodId == foodId })
    }

    @Test
    fun 评价时刻相同时取id最大的一条且不同菜互不影响() = runBlocking {
        val f1 = insertFood("牛肉面")
        val f2 = insertFood("轻食沙拉")
        insertRecord(f1, RatingValue.GOOD, baseTime - 86_400_000L, baseTime)
        insertRecord(f1, RatingValue.NEVER, baseTime - 86_400_000L, baseTime)
        insertRecord(f2, RatingValue.SOSO, baseTime - 5 * 86_400_000L, null)

        val map = db.eatRecordDao().latestRatings().associateBy { it.foodId }
        assertEquals(2, map.size)
        assertEquals(RatingValue.NEVER, map.getValue(f1).rating)
        assertEquals(RatingValue.SOSO, map.getValue(f2).rating)
        assertEquals("ratedAt 为 null 时按 COALESCE 回退 eatenAt", baseTime - 5 * 86_400_000L, map.getValue(f2).ratedAt)
    }
}
