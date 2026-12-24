package com.meayu.fanfan.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import androidx.room.withTransaction
import com.meayu.fanfan.MainActivity
import com.meayu.fanfan.R
import com.meayu.fanfan.data.prefs.SettingsStore
import com.meayu.fanfan.data.room.AppDatabase
import com.meayu.fanfan.data.room.EatRecord
import com.meayu.fanfan.domain.Copy
import com.meayu.fanfan.domain.FilterSelection
import com.meayu.fanfan.domain.EmptyCause
import com.meayu.fanfan.domain.MealBits
import com.meayu.fanfan.domain.RatingValue
import com.meayu.fanfan.domain.RecommendEngine
import com.meayu.fanfan.domain.computeCategoryLastEaten
import com.meayu.fanfan.domain.computeRatingPosteriors
import com.meayu.fanfan.domain.RecommendOutcome
import com.meayu.fanfan.domain.RecommendPrefs
import com.meayu.fanfan.domain.daysSince
import java.time.LocalTime
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * 桌面小组件：传统 AppWidgetProvider + RemoteViews，不用 Glance（不加新依赖）。
 * 尺寸见 res/xml/widget_info.xml（4 格宽、约 2 格高），updatePeriodMillis=0，
 * 不定时刷新，只在用户点按钮时重新算、重新画。
 * 按钮只有三个：抽一张（新一轮）、再抽一张（本轮内换）、就它了（写历史）。
 * 点小组件其他地方打开 App 首页；评价不在小组件里做，确认后提示“去 App 里评价”。
 * 推荐逻辑复用现成的 RecommendEngine，不另写一套抽取规则；餐次按时间预选，
 * 筛选不用（小组件里没有筛选界面），偏好用设置里的辣度上限、预算上限、防重复天数、忌口。
 * 失败只显示一句提示，不伪成功、不崩：比如菜单空了、这道菜已被删了。
 */
class FanfanWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        // onUpdate 也要异步读 DataStore，不能在主线程阻塞等它。
        val pending = goAsync()
        widgetScope.launch {
            try {
                val state = WidgetStateStore(context).snapshot()
                ids.forEach { id -> manager.updateAppWidget(id, buildViews(context, id, state)) }
            } catch (e: Exception) {
                Log.w(TAG, "小组件刷新失败", e)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == ACTION_DECIDE || action == ACTION_SWAP || action == ACTION_CONFIRM) {
            val pending = goAsync()
            widgetScope.launch {
                try {
                    handleAction(context, action)
                    updateAll(context)
                } catch (e: Exception) {
                    Log.w(TAG, "小组件操作失败", e)
                } finally {
                    pending.finish()
                }
            }
            return
        }
        super.onReceive(context, intent)
    }

    private suspend fun handleAction(context: Context, action: String) {
        val db = AppDatabase.get(context)
        val store = WidgetStateStore(context)
        val state = store.snapshot()
        when (action) {
            ACTION_DECIDE -> draw(context, db, store, mealBit = Copy.mealForHour(LocalTime.now().hour), shown = emptySet())
            ACTION_SWAP -> {
                if (state.foodId == null || state.confirmed) {
                    // 没结果或已确认时，“换一个”当成新一轮处理，不卡住。
                    draw(context, db, store, mealBit = Copy.mealForHour(LocalTime.now().hour), shown = emptySet())
                } else {
                    draw(context, db, store, mealBit = state.mealBit, shown = state.shownIds)
                }
            }
            ACTION_CONFIRM -> {
                val foodId = state.foodId
                if (foodId == null || state.confirmed) return
                val food = db.foodDao().getById(foodId)
                if (food == null || food.isBlocked) {
                    store.savePrompt(Copy.WIDGET_FOOD_GONE)
                    return
                }
                val meal = state.mealBit.takeIf { it != MealBits.NONE }
                    ?: Copy.mealForHour(LocalTime.now().hour)
                val now = System.currentTimeMillis()
                db.withTransaction {
                    db.eatRecordDao().insert(
                        EatRecord(
                            foodId = food.id,
                            mealType = meal,
                            eatenAt = now,
                            rating = RatingValue.NONE,
                            ratedAt = null,
                        ),
                    )
                    db.foodDao().markEaten(food.id, now)
                }
                store.setConfirmed()
            }
        }
    }

    private suspend fun draw(
        context: Context,
        db: AppDatabase,
        store: WidgetStateStore,
        mealBit: Int,
        shown: Set<Long>,
    ) {
        val pool = db.foodDao().allOnce()
        val ratings = db.eatRecordDao().latestRatings()
        val records = db.eatRecordDao().allOnce()
        val settings = SettingsStore(context).flow.first()
        val prefs = RecommendPrefs(
            maxSpicy = settings.maxSpicy,
            maxPrice = settings.maxPrice,
            avoidRepeatDays = settings.avoidRepeatDays,
            tabooWords = settings.dietTaboo.split(',', '，', '、').map { it.trim() }.filter { it.isNotEmpty() },
        )
        val now = System.currentTimeMillis()
        val outcome = RecommendEngine().recommend(
            pool = pool,
            latestRating = ratings.associate { it.foodId to it.rating },
            latestRatingAt = ratings.associate { it.foodId to (it.ratedAt ?: 0L) },
            mealBit = mealBit,
            filters = FilterSelection(),
            prefs = prefs,
            shown = shown,
            now = now,
            categoryLastEaten = computeCategoryLastEaten(records, pool.associateBy { it.id }),
            posteriors = computeRatingPosteriors(records, now),
        )
        when (outcome) {
            is RecommendOutcome.Hit -> {
                val result = outcome.result
                val text = Copy.displayReason(
                    result = result,
                    daysSince = daysSince(result.food.lastEatenAt, now),
                    random = Random(System.currentTimeMillis()),
                )
                store.saveResult(
                    mealBit = mealBit,
                    shownIds = shown + result.food.id,
                    foodId = result.food.id,
                    foodName = result.food.name,
                    reason = text,
                )
            }
            is RecommendOutcome.EmptyPool -> {
                val message = when (outcome.cause) {
                    EmptyCause.NO_FOOD, EmptyCause.ALL_BLOCKED -> Copy.EMPTY_LIBRARY
                    EmptyCause.TABOO_FULL_HIT -> Copy.EMPTY_TABOO_FULL
                    else -> if (pool.none { !it.isBlocked }) Copy.EMPTY_LIBRARY else Copy.EMPTY_MEAL
                }
                store.savePrompt(message)
            }
            RecommendOutcome.AllSoftExcluded -> store.savePrompt(Copy.EMPTY_SOFT)
        }
    }

    private suspend fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, FanfanWidgetProvider::class.java))
        if (ids.isEmpty()) return
        val state = WidgetStateStore(context).snapshot()
        ids.forEach { id -> manager.updateAppWidget(id, buildViews(context, id, state)) }
    }

    private fun buildViews(context: Context, appWidgetId: Int, state: WidgetState): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_fanfan)
        // 小组件以前固定暖白：深色启动器下很突兀。现在跟随系统深浅，
        // 深色时换深底深色描边、文字改浅色；按钮走系统样式，不动它。
        val night = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        if (night) {
            views.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.widget_background_dark)
            views.setTextColor(R.id.widget_meal, 0xFFA8A29E.toInt())
            views.setTextColor(R.id.widget_food, 0xFFFAFAF9.toInt())
            views.setTextColor(R.id.widget_reason, 0xFFA8A29E.toInt())
        }
        val title = when {
            state.confirmed -> Copy.CONFIRMED_TEXT
            state.foodName != null -> Copy.mealLabel(state.mealBit)
            else -> Copy.HOME_GREETING_EMPTY
        }
        views.setTextViewText(R.id.widget_meal, title)
        views.setTextViewText(R.id.widget_food, state.foodName ?: Copy.WIDGET_DECIDE)
        views.setTextViewText(
            R.id.widget_reason,
            when {
                state.confirmed -> Copy.WIDGET_RATED
                state.reason != null -> state.reason
                state.prompt != null -> state.prompt
                else -> Copy.WIDGET_PICK
            },
        )
        val hasResult = state.foodName != null && !state.confirmed
        views.setViewVisibility(R.id.widget_btn_swap, if (hasResult) View.VISIBLE else View.GONE)
        views.setViewVisibility(R.id.widget_btn_confirm, if (hasResult) View.VISIBLE else View.GONE)
        views.setOnClickPendingIntent(R.id.widget_btn_decide, actionPendingIntent(context, ACTION_DECIDE, 1))
        views.setOnClickPendingIntent(R.id.widget_btn_swap, actionPendingIntent(context, ACTION_SWAP, 2))
        views.setOnClickPendingIntent(R.id.widget_btn_confirm, actionPendingIntent(context, ACTION_CONFIRM, 3))
        views.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent(context))
        return views
    }

    private fun actionPendingIntent(context: Context, action: String, code: Int): PendingIntent {
        val intent = Intent(context, FanfanWidgetProvider::class.java).apply { this.action = action }
        return PendingIntent.getBroadcast(
            context,
            code,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun openAppPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra(MainActivity.EXTRA_OPEN_HOME, true)
        }
        return PendingIntent.getActivity(
            context,
            99,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private companion object {
        const val TAG = "FanfanWidget"
        const val ACTION_DECIDE = "com.meayu.fanfan.widget.DECIDE"
        const val ACTION_SWAP = "com.meayu.fanfan.widget.SWAP"
        const val ACTION_CONFIRM = "com.meayu.fanfan.widget.CONFIRM"
        val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
