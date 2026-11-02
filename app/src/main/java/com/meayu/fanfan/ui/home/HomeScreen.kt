package com.meayu.fanfan.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meayu.fanfan.FanApp
import com.meayu.fanfan.data.prefs.Settings

/**
 * M1 阶段首页：只证明"读得到库、读得到偏好"，M2 再上状态机。
 */
@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as FanApp
    val foodsFlow = remember { app.database.foodDao().observeAll() }
    val foods by foodsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val settings by app.settings.flow.collectAsStateWithLifecycle(initialValue = Settings())

    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "今天吃什么呀，${settings.nickname}",
            style = MaterialTheme.typography.titleLarge,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "菜单里已经有 ${foods.size} 个吃的",
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "M1 骨架：推荐还没接上，先确认数据和导航是通的",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
