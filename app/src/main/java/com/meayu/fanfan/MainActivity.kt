package com.meayu.fanfan

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meayu.fanfan.ui.FanfanRoot
import com.meayu.fanfan.ui.reminder.ReminderScheduler
import com.meayu.fanfan.ui.theme.FanfanTheme
import com.meayu.fanfan.ui.theme.ThemeColor
import com.meayu.fanfan.ui.theme.ThemeMode

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 只在首次创建时消费：旋转、主题切换、进程重建都会拿同一个 Intent 再跑一遍
        // onCreate，再消费一次会把首页从当前结果卡硬拉回通知里的那顿。
        if (savedInstanceState == null) consumePushMeal(intent)
        enableEdgeToEdge()
        setContent {
            val settings by (application as FanApp).settings.flow.collectAsStateWithLifecycle(
                initialValue = com.meayu.fanfan.data.prefs.Settings(),
            )
            FanfanTheme(
                themeColor = ThemeColor.fromId(settings.themeColor),
                themeMode = ThemeMode.fromId(settings.themeMode),
                font = com.meayu.fanfan.ui.theme.AppFont.fromId(settings.fontFamily),
            ) {
                FanfanRoot()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // 后续通知点开走这里；同步 getIntent() 是系统契约要求，否则 getIntent 还停在上一次。
        setIntent(intent)
        consumePushMeal(intent)
    }

    /** 把意图里的餐次交给首页，并立刻抹掉 extra：同一 Intent 被重放也不会再跳一次。 */
    private fun consumePushMeal(intent: Intent?) {
        val meal = intent?.getIntExtra(ReminderScheduler.EXTRA_MEAL_BIT, 0) ?: 0
        if (meal == 0) return
        (application as FanApp).pushMeal.value = meal
        intent?.removeExtra(ReminderScheduler.EXTRA_MEAL_BIT)
    }
}
