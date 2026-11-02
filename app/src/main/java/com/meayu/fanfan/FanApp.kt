package com.meayu.fanfan

import android.app.Application
import android.util.Log
import com.meayu.fanfan.data.prefs.SettingsStore
import com.meayu.fanfan.data.room.AppDatabase
import com.meayu.fanfan.data.seed.SeedLoader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FanApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.get(this) }
    val settings: SettingsStore by lazy { SettingsStore(this) }
    val seedLoader: SeedLoader by lazy { SeedLoader(this, database.foodDao(), settings) }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // 种子导入放后台，不阻塞首屏（docs/02 §4）
        appScope.launch {
            runCatching { seedLoader.ensureSeeded() }
                .onFailure { Log.e(TAG, "种子导入失败", it) }
        }
    }

    private companion object {
        const val TAG = "FanApp"
    }
}
