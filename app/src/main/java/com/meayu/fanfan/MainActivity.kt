package com.meayu.fanfan

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meayu.fanfan.ui.FanfanRoot
import com.meayu.fanfan.ui.reminder.ReminderScheduler
import com.meayu.fanfan.ui.theme.FanfanTheme
import com.meayu.fanfan.ui.theme.ThemeColor
import androidx.compose.runtime.getValue

class MainActivity : ComponentActivity() {

    companion object {
        /** 小组件空白处点击时附带：打开 App 并回到首页。 */
        const val EXTRA_OPEN_HOME = "openHome"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 只在首次创建时消费：旋转、主题切换、进程重建都会拿同一个 Intent 再跑一遍
        // onCreate，再消费一次会把首页从当前结果卡硬拉回通知里的那顿。
        if (savedInstanceState == null) consumeEntryIntent(intent)
        enableEdgeToEdge()
        setContent {
            val settings by (application as FanApp).settings.flow.collectAsStateWithLifecycle(
                initialValue = com.meayu.fanfan.data.prefs.Settings(),
            )
            FanfanTheme(
                theme = ThemeColor.fromId(settings.theme),
            ) {
                FanfanRoot()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // 后续通知点开走这里；同步 getIntent() 是系统契约要求，否则 getIntent 还停在上一次。
        setIntent(intent)
        consumeEntryIntent(intent)
    }

    /**
     * 处理通知（带餐次）与小组件（带 openHome）入口：
     * 1. 餐次交给首页 ViewModel，沿用原来的 pushMeal；
     * 2. 两者都要求界面切到首页——App 正停在历史/设置页时点通知或小组件，不能只改后台状态。
     * 消费后立刻抹掉 extra：同一 Intent 被重放也不会再跳一次。
     */
    private fun consumeEntryIntent(intent: Intent?) {
        if (intent == null) return
        val app = application as FanApp
        // 外部 App 分享文字过来（外卖 App / 小红书 / 浏览器）：猜一个菜名，FanfanRoot 打开带预填的添加页
        if (intent.action == Intent.ACTION_SEND && intent.type?.startsWith("text/") == true) {
            val dish = com.meayu.fanfan.domain.SharedDishName.extract(intent.getStringExtra(Intent.EXTRA_TEXT))
            if (dish != null) app.sharedDishName.value = dish
            intent.removeExtra(Intent.EXTRA_TEXT)
            // 同一条 Intent 被重放（例如配置变更）时不重复触发
            intent.action = null
        }
        val meal = intent.getIntExtra(ReminderScheduler.EXTRA_MEAL_BIT, 0)
        val openHome = intent.getBooleanExtra(EXTRA_OPEN_HOME, false) || meal != 0
        if (meal != 0) {
            app.pushMeal.value = meal
            intent.removeExtra(ReminderScheduler.EXTRA_MEAL_BIT)
        }
        if (openHome) {
            app.openHome.value = true
            intent.removeExtra(EXTRA_OPEN_HOME)
        }
    }
}
