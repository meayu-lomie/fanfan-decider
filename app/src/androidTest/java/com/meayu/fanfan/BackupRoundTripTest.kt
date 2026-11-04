package com.meayu.fanfan

import android.net.Uri
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.meayu.fanfan.data.backup.BackupRepository
import com.meayu.fanfan.data.prefs.SettingsStore
import com.meayu.fanfan.data.room.AppDatabase
import com.meayu.fanfan.data.room.EatRecord
import com.meayu.fanfan.data.room.Food
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * 备份导出的真实链路验证：Room(内存库) → 写 zip 文件 → 清空 → 读回 → 重算派生字段。
 * 0.8 起导出一律是 zip，导入按 PK 魔数识别，所以这里用 .zip 文件名。
 * 这是全项目最容易出错的一段逻辑，必须在设备上跑一次（docs/02 §7）。
 */
@RunWith(AndroidJUnit4::class)
class BackupRoundTripTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: BackupRepository
    private lateinit var file: File

    @Before
    fun setUp() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).build()
        repo = BackupRepository(ctx, db, SettingsStore(ctx))
        file = File(ctx.cacheDir, "backup-roundtrip.zip").apply { if (exists()) delete() }
    }

    @After
    fun tearDown() {
        db.close()
        file.delete()
    }

    @Test
    fun 导出再导入后数据与派生字段都正确() = runBlocking {
        val id = db.foodDao().insert(
            Food(
                name = "番茄鸡蛋面",
                category = "面食",
                mealTypes = 6,
                tags = "清淡,汤",
                priceLevel = 1,
                spicy = 0,
                seedKey = "noodle_tomato_egg",
                createdAt = 1_700_000_000_000L,
            ),
        )
        val eatenAt = 1_760_000_000_000L
        db.eatRecordDao().insert(
            EatRecord(foodId = id, mealType = 2, eatenAt = eatenAt, rating = 1, ratedAt = eatenAt + 10),
        )
        db.foodDao().markEaten(id, eatenAt)

        val exported = repo.exportTo(Uri.fromFile(file)).getOrThrow()
        assertEquals(1, exported.foods)
        assertEquals(1, exported.records)
        assertTrue("备份文件应该真的写出来了", file.length() > 0)

        // 清库，模拟换手机/重装
        db.eatRecordDao().clear()
        db.foodDao().clear()
        assertEquals(0, db.foodDao().allOnce().size)

        val imported = repo.importFrom(Uri.fromFile(file)).getOrThrow()
        assertEquals(1, imported.foods)
        assertEquals(1, imported.records)
        assertEquals(0, imported.skipped)

        val foods = db.foodDao().allOnce()
        assertEquals(1, foods.size)
        val restored = foods.first()
        assertEquals("番茄鸡蛋面", restored.name)
        assertEquals("noodle_tomato_egg", restored.seedKey)
        assertEquals("派生字段 eatenCount 应被重算", 1, restored.eatenCount)
        assertNotNull("派生字段 lastEatenAt 应被重算", restored.lastEatenAt)

        val records = db.eatRecordDao().allOnce()
        assertEquals(1, records.size)
        assertEquals("记录要重新指向新的 foodId", restored.id, records.first().foodId)
        assertEquals(1, records.first().rating)
    }
}
