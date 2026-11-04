package com.meayu.fanfan.ui.widget

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.widgetDataStore: DataStore<Preferences> by preferencesDataStore(name = "fanfan_widget")

/**
 * 小组件状态：单独一个 DataStore 文件，不进主偏好、不进备份。
 * 原因：这是小组件本轮的临时状态（已展示过哪些、本轮结果、是否已确认），
 * 备份恢复不该把旧设备上小组件的一轮带过去；主偏好里也不该混进 widget 专用的键。
 * updatePeriodMillis=0，小组件不定时刷新，只在用户点按钮时更新，
 * 所以这里存的是“上次点完之后的样子”，下次打开小组件直接显示它，点一下才重新算。
 */
data class WidgetState(
    val mealBit: Int = 0,
    val shownIds: Set<Long> = emptySet(),
    val foodId: Long? = null,
    val foodName: String? = null,
    val reason: String? = null,
    val confirmed: Boolean = false,
    val prompt: String? = null,
)

class WidgetStateStore(private val context: Context) {

    private object Keys {
        val MEAL_BIT = intPreferencesKey("mealBit")
        val SHOWN_IDS = stringSetPreferencesKey("shownIds")
        val FOOD_ID = longPreferencesKey("foodId")
        val FOOD_NAME = stringPreferencesKey("foodName")
        val REASON = stringPreferencesKey("reason")
        val CONFIRMED = booleanPreferencesKey("confirmed")
        val PROMPT = stringPreferencesKey("prompt")
    }

    suspend fun snapshot(): WidgetState {
        val p = context.widgetDataStore.data.map { it }.first()
        val foodId = p[Keys.FOOD_ID]
        return WidgetState(
            mealBit = p[Keys.MEAL_BIT] ?: 0,
            shownIds = (p[Keys.SHOWN_IDS] ?: emptySet()).mapNotNull { it.toLongOrNull() }.toSet(),
            foodId = if (foodId == null || foodId <= 0L) null else foodId,
            foodName = p[Keys.FOOD_NAME],
            reason = p[Keys.REASON],
            confirmed = p[Keys.CONFIRMED] ?: false,
            prompt = p[Keys.PROMPT],
        )
    }

    suspend fun saveResult(mealBit: Int, shownIds: Set<Long>, foodId: Long, foodName: String, reason: String) {
        context.widgetDataStore.edit {
            it[Keys.MEAL_BIT] = mealBit
            it[Keys.SHOWN_IDS] = shownIds.map { id -> id.toString() }.toSet()
            it[Keys.FOOD_ID] = foodId
            it[Keys.FOOD_NAME] = foodName
            it[Keys.REASON] = reason
            it[Keys.CONFIRMED] = false
            it.remove(Keys.PROMPT)
        }
    }

    suspend fun savePrompt(prompt: String) {
        context.widgetDataStore.edit {
            it.remove(Keys.FOOD_ID)
            it.remove(Keys.FOOD_NAME)
            it.remove(Keys.REASON)
            // 以前这里不重置 MEAL_BIT：提示态里留着上一轮的餐次，标题在无 foodName 时不用它，
            // 但任何直接读 snapshot().mealBit 的代码都会拿到脏值，状态本身是混合体。
            it.remove(Keys.MEAL_BIT)
            it[Keys.SHOWN_IDS] = emptySet()
            it[Keys.CONFIRMED] = false
            it[Keys.PROMPT] = prompt
        }
    }

    /** 备份导入后调用：旧 id 在新库里已不存在，小组件不能继续显示旧食物名到下次点击。 */
    suspend fun clear() {
        context.widgetDataStore.edit { it.clear() }
    }

    suspend fun setConfirmed() {
        context.widgetDataStore.edit { it[Keys.CONFIRMED] = true }
    }
}
