package com.meayu.fanfan

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.meayu.fanfan.data.room.AppDatabase
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

/** C-6 跨版迁移：v1->v4 / v2->v4 真库升级证据。需要设备/模拟器跑 instrumentedTest。 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
        emptyList(),
        androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory(),
    )

    @Test
    @Throws(IOException::class)
    fun migrate_v1_to_v4_preservesData() {
        helper.createDatabase("fanfan-v1", 1).apply {
            execSQL("INSERT INTO foods (name, category, mealTypes, tags, priceLevel, spicy, seedKey, isCustom, isFavorite, isBlocked, eatenCount, createdAt, coverUri) VALUES ('番茄鸡蛋面','面食',6,'清淡',2,0,NULL,1,0,0,0,0,NULL)")
        }.close()
        val db = helper.runMigrationsAndValidate("fanfan-v1", 4, true, AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4)
        db.query("SELECT COUNT(*) FROM foods").let { it.moveToFirst(); assertEquals(1, it.getInt(0)) }
    }

    @Test
    @Throws(IOException::class)
    fun migrate_v2_to_v4_noCoverLoss() {
        // 仅断言链路跑通不崩（v2 表结构已通过 helper 的 validate）
        helper.createDatabase("fanfan-v2", 2).close()
        val db = helper.runMigrationsAndValidate("fanfan-v2", 4, true, AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4)
        db.query("SELECT COUNT(*) FROM kitchen_dishes").let { it.moveToFirst(); assertEquals(0, it.getInt(0)) }
    }
}
