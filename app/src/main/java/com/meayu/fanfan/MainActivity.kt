package com.meayu.fanfan

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meayu.fanfan.ui.FanfanRoot
import com.meayu.fanfan.ui.theme.FanfanTheme
import com.meayu.fanfan.ui.theme.ThemeColor
import com.meayu.fanfan.ui.theme.ThemeMode

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 推送点开带餐次：不要只回首页靠记忆猜是哪顿，意图里带的餐次就是那顿。
        (application as FanApp).pushMeal.value =
            intent?.getIntExtra(com.meayu.fanfan.ui.reminder.ReminderScheduler.EXTRA_MEAL_BIT, 0)
                ?.takeIf { it != 0 }
        enableEdgeToEdge()
        setContent {
            val settings by (application as FanApp).settings.flow.collectAsStateWithLifecycle(
                initialValue = com.meayu.fanfan.data.prefs.Settings(),
            )
            FanfanTheme(
                themeColor = ThemeColor.fromId(settings.themeColor),
                themeMode = ThemeMode.fromId(settings.themeMode),
            ) {
                FanfanRoot()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        (application as FanApp).pushMeal.value =
            intent.getIntExtra(com.meayu.fanfan.ui.reminder.ReminderScheduler.EXTRA_MEAL_BIT, 0)
                .takeIf { it != 0 }
    }
}
