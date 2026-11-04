package com.meayu.fanfan.data.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * 数据库版本与迁移策略见 docs/02-技术设计.md §3.4。
 * 禁止 fallbackToDestructiveMigration：用户数据只有这一份，升级清库等于丢历史。
 * v2 新增 Food.coverUri（食物封面本地路径），见 MIGRATION_1_2。
 * v3 新增 kitchen_dishes 表（小厨房会做菜），见 MIGRATION_2_3。
 */
@Database(
    entities = [Food::class, EatRecord::class, KitchenDish::class],
    version = 3,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun foodDao(): FoodDao

    abstract fun eatRecordDao(): EatRecordDao

    abstract fun kitchenDishDao(): KitchenDishDao

    companion object {
        /** v1 -> v2：只加一列可空文本，老数据不受影响，不丢历史。 */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE foods ADD COLUMN coverUri TEXT")
            }
        }

        /** v2 -> v3：只新建一张小厨房表，老表一列不动，老数据不受影响。 */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `kitchen_dishes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `chef` TEXT NOT NULL, `difficulty` INTEGER NOT NULL, `minutes` INTEGER NOT NULL, `ingredients` TEXT NOT NULL, `steps` TEXT NOT NULL, `sourceFoodId` INTEGER, `lastCookedAt` INTEGER, `cookedCount` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_kitchen_dishes_name` ON `kitchen_dishes` (`name`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_kitchen_dishes_chef` ON `kitchen_dishes` (`chef`)")
            }
        }

        private const val DB_NAME = "fanfan.db"

        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DB_NAME,
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { instance = it }
            }
    }
}
