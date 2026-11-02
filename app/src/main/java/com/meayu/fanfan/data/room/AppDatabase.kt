package com.meayu.fanfan.data.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * 数据库版本与迁移策略见 docs/02-技术设计.md §3.4。
 * 禁止 fallbackToDestructiveMigration：用户数据只有这一份，升级清库等于丢历史。
 */
@Database(
    entities = [Food::class, EatRecord::class],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun foodDao(): FoodDao

    abstract fun eatRecordDao(): EatRecordDao

    companion object {
        private const val DB_NAME = "fanfan.db"

        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DB_NAME,
                ).build().also { instance = it }
            }
    }
}
