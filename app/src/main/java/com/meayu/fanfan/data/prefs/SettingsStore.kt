package com.meayu.fanfan.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "fanfan_settings")

/** 偏好快照。键定义见 docs/02-技术设计.md §3.3。 */
data class Settings(
    val nickname: String = "",
    val dietTaboo: String = "",
    val maxSpicy: Int = 3,
    val maxPrice: Int = 3,
    val avoidRepeatDays: Int = 3,
    val seedVersion: Int = 0,
    val removedSeedKeys: Set<String> = emptySet(),
    // 1.3.0 主题：奶油手账（cream）/ 可可夜（cream_dark）+ 跟随系统（auto），主题即明暗。
    // 存量 zhaolu/tianqing 运行时映射为奶油、wanxia/xingye 映射为可可夜（fromId 读取时映射，不改写存储）；
    // themeColor / themeMode 旧字段保留只为读旧备份与兼容，运行时不再使用。
    val theme: String = "auto",
    val themeColor: String = "pink",
    val themeMode: String = "system",
    // 0.3 餐次记忆：跨天开关默认关；上次选择默认 -1/空日期表示没存过。
    val rememberCrossDay: Boolean = false,
    val lastMealBit: Int = -1,
    val lastMealDate: String = "",
    val lastFilterLight: Boolean = false,
    val lastFilterSpicy: Boolean = false,
    val lastFilterCheap: Boolean = false,
    val lastFilterAny: Boolean = false,
    // 0.5 饭点提醒关闭记录：只关当天这顿，-1/空日期表示没关过。
    val dismissedMealBit: Int = -1,
    val dismissedMealDate: String = "",
    // 0.6 推送提醒：主开关默认关；午/晚默认开、早/夜宵默认关（推送本身已够打扰，不默认全开）。
    // 推送开关不进备份：通知权限是按设备给的，换设备恢复时不该默认开着。
    val pushEnabled: Boolean = false,
    val pushBreakfast: Boolean = false,
    val pushLunch: Boolean = true,
    val pushDinner: Boolean = true,
    val pushLateNight: Boolean = false,
    // 0.8 备份：上次成功备份的时间（手动或自动都算），0=从未备份；不进备份文件本身，
    // 导入时由导入方按备份文件的 exportedAt 另外设置，避免新设备沿用旧设备的时间。
    val lastBackupAt: Long = 0L,
    // 0.8 备份横幅当天已关闭的日期，空=没关过；只关当天，第二天还会再提醒。
    val backupBannerDismissedDate: String = "",
    // 示例包只放一次：点过「放示例菜」或「跳过」后不再出现，兑现「删了不会回来」。
    // 本机临时标记，不进备份（applyAll 不覆盖它）。
    val starterPackOffered: Boolean = false,
    // 最近一次「导入模板菜」的批次时间（= 那批菜的 createdAt），0 = 没导过。
    // 撤销/清理模板菜只认这个批次里没动过的行；本机标记，不进备份。
    val templateImportAt: Long = 0L,
    // 食物库展现形式：list（索引卡列表）/ grid（两列网格）。本机偏好，不进备份（applyAll 不覆盖）。
    val foodsViewMode: String = "list",
)

class SettingsStore(private val context: Context) {

    private object Keys {
        val NICKNAME = stringPreferencesKey("nickname")
        val DIET_TABOO = stringPreferencesKey("dietTaboo")
        val MAX_SPICY = intPreferencesKey("maxSpicy")
        val MAX_PRICE = intPreferencesKey("maxPrice")
        val AVOID_REPEAT_DAYS = intPreferencesKey("avoidRepeatDays")
        val SEED_VERSION = intPreferencesKey("seedVersion")
        val REMOVED_SEED_KEYS = stringSetPreferencesKey("removedSeedKeys")
        val THEME = stringPreferencesKey("theme")
        val THEME_COLOR = stringPreferencesKey("themeColor")
        val THEME_MODE = stringPreferencesKey("themeMode")
        val REMEMBER_CROSS_DAY = booleanPreferencesKey("rememberCrossDay")
        val LAST_MEAL_BIT = intPreferencesKey("lastMealBit")
        val LAST_MEAL_DATE = stringPreferencesKey("lastMealDate")
        val LAST_FILTER_LIGHT = booleanPreferencesKey("lastFilterLight")
        val LAST_FILTER_SPICY = booleanPreferencesKey("lastFilterSpicy")
        val LAST_FILTER_CHEAP = booleanPreferencesKey("lastFilterCheap")
        val LAST_FILTER_ANY = booleanPreferencesKey("lastFilterAny")
        val DISMISSED_MEAL_BIT = intPreferencesKey("dismissedMealBit")
        val DISMISSED_MEAL_DATE = stringPreferencesKey("dismissedMealDate")
        val PUSH_ENABLED = booleanPreferencesKey("pushEnabled")
        val PUSH_BREAKFAST = booleanPreferencesKey("pushBreakfast")
        val PUSH_LUNCH = booleanPreferencesKey("pushLunch")
        val PUSH_DINNER = booleanPreferencesKey("pushDinner")
        val PUSH_LATE_NIGHT = booleanPreferencesKey("pushLateNight")
        val LAST_BACKUP_AT = longPreferencesKey("lastBackupAt")
        val BACKUP_BANNER_DISMISSED_DATE = stringPreferencesKey("backupBannerDismissedDate")
        val STARTER_PACK_OFFERED = booleanPreferencesKey("starterPackOffered")
        val TEMPLATE_IMPORT_AT = longPreferencesKey("templateImportAt")
        val FOODS_VIEW_MODE = stringPreferencesKey("foodsViewMode")
    }

    val flow: Flow<Settings> = context.settingsDataStore.data.map { p ->
        Settings(
            nickname = p[Keys.NICKNAME] ?: "",
            dietTaboo = p[Keys.DIET_TABOO] ?: "",
            maxSpicy = p[Keys.MAX_SPICY] ?: 3,
            maxPrice = p[Keys.MAX_PRICE] ?: 3,
            avoidRepeatDays = p[Keys.AVOID_REPEAT_DAYS] ?: 3,
            seedVersion = p[Keys.SEED_VERSION] ?: 0,
            removedSeedKeys = p[Keys.REMOVED_SEED_KEYS] ?: emptySet(),
            theme = p[Keys.THEME] ?: "auto",
            themeColor = p[Keys.THEME_COLOR] ?: "pink",
            themeMode = p[Keys.THEME_MODE] ?: "system",
            rememberCrossDay = p[Keys.REMEMBER_CROSS_DAY] ?: false,
            lastMealBit = p[Keys.LAST_MEAL_BIT] ?: -1,
            lastMealDate = p[Keys.LAST_MEAL_DATE] ?: "",
            lastFilterLight = p[Keys.LAST_FILTER_LIGHT] ?: false,
            lastFilterSpicy = p[Keys.LAST_FILTER_SPICY] ?: false,
            lastFilterCheap = p[Keys.LAST_FILTER_CHEAP] ?: false,
            lastFilterAny = p[Keys.LAST_FILTER_ANY] ?: false,
            dismissedMealBit = p[Keys.DISMISSED_MEAL_BIT] ?: -1,
            dismissedMealDate = p[Keys.DISMISSED_MEAL_DATE] ?: "",
            pushEnabled = p[Keys.PUSH_ENABLED] ?: false,
            pushBreakfast = p[Keys.PUSH_BREAKFAST] ?: false,
            pushLunch = p[Keys.PUSH_LUNCH] ?: true,
            pushDinner = p[Keys.PUSH_DINNER] ?: true,
            pushLateNight = p[Keys.PUSH_LATE_NIGHT] ?: false,
            lastBackupAt = p[Keys.LAST_BACKUP_AT] ?: 0L,
            backupBannerDismissedDate = p[Keys.BACKUP_BANNER_DISMISSED_DATE] ?: "",
            starterPackOffered = p[Keys.STARTER_PACK_OFFERED] ?: false,
            templateImportAt = p[Keys.TEMPLATE_IMPORT_AT] ?: 0L,
            foodsViewMode = p[Keys.FOODS_VIEW_MODE] ?: "list",
        )
    }

    suspend fun setStarterPackOffered(value: Boolean) {
        context.settingsDataStore.edit { it[Keys.STARTER_PACK_OFFERED] = value }
    }

    suspend fun setTemplateImportAt(value: Long) {
        context.settingsDataStore.edit { it[Keys.TEMPLATE_IMPORT_AT] = value }
    }

    suspend fun setFoodsViewMode(value: String) {
        context.settingsDataStore.edit { it[Keys.FOODS_VIEW_MODE] = value }
    }

    suspend fun setSeedVersion(version: Int) {
        context.settingsDataStore.edit { it[Keys.SEED_VERSION] = version }
    }

    suspend fun setNickname(value: String) {
        context.settingsDataStore.edit { it[Keys.NICKNAME] = value }
    }

    suspend fun setDietTaboo(value: String) {
        context.settingsDataStore.edit { it[Keys.DIET_TABOO] = value }
    }

    suspend fun setMaxSpicy(value: Int) {
        context.settingsDataStore.edit { it[Keys.MAX_SPICY] = value }
    }

    suspend fun setMaxPrice(value: Int) {
        context.settingsDataStore.edit { it[Keys.MAX_PRICE] = value }
    }

    suspend fun setAvoidRepeatDays(value: Int) {
        context.settingsDataStore.edit { it[Keys.AVOID_REPEAT_DAYS] = value }
    }

    suspend fun setTheme(value: String) {
        context.settingsDataStore.edit { it[Keys.THEME] = value }
    }

    suspend fun saveDismissedReminder(mealBit: Int, date: String) {
        context.settingsDataStore.edit {
            it[Keys.DISMISSED_MEAL_BIT] = mealBit
            it[Keys.DISMISSED_MEAL_DATE] = date
        }
    }

    suspend fun setPushEnabled(value: Boolean) {
        context.settingsDataStore.edit { it[Keys.PUSH_ENABLED] = value }
    }

    suspend fun setPushMeal(breakfast: Boolean, lunch: Boolean, dinner: Boolean, lateNight: Boolean) {
        context.settingsDataStore.edit {
            it[Keys.PUSH_BREAKFAST] = breakfast
            it[Keys.PUSH_LUNCH] = lunch
            it[Keys.PUSH_DINNER] = dinner
            it[Keys.PUSH_LATE_NIGHT] = lateNight
        }
    }

    suspend fun setLastBackupAt(value: Long) {
        context.settingsDataStore.edit { it[Keys.LAST_BACKUP_AT] = value }
    }

    suspend fun setBackupBannerDismissedDate(value: String) {
        context.settingsDataStore.edit { it[Keys.BACKUP_BANNER_DISMISSED_DATE] = value }
    }

    suspend fun setRememberCrossDay(value: Boolean) {
        context.settingsDataStore.edit { it[Keys.REMEMBER_CROSS_DAY] = value }
    }

    /**
     * 手动改餐次或筛选时一起记下来：餐次、四个筛选开关、当天日期。
     * 恢复时用 SelectionMemory.resolveInitialSelection 判断是否还用得上，
     * 这里只存、不判断，避免 ViewModel 里散落日期比较逻辑。
     */
    suspend fun saveLastSelection(
        mealBit: Int,
        light: Boolean,
        spicy: Boolean,
        cheap: Boolean,
        any: Boolean,
        date: String,
    ) {
        context.settingsDataStore.edit {
            it[Keys.LAST_MEAL_BIT] = mealBit
            it[Keys.LAST_FILTER_LIGHT] = light
            it[Keys.LAST_FILTER_SPICY] = spicy
            it[Keys.LAST_FILTER_CHEAP] = cheap
            it[Keys.LAST_FILTER_ANY] = any
            it[Keys.LAST_MEAL_DATE] = date
        }
    }

    /** 用户删掉的种子条目记下来，恢复菜单时跳过，避免复活（docs/02 §4）。 */
    suspend fun addRemovedSeedKey(key: String) {
        context.settingsDataStore.edit { it[Keys.REMOVED_SEED_KEYS] = (it[Keys.REMOVED_SEED_KEYS] ?: emptySet()) + key }
    }

    suspend fun clearRemovedSeedKeys() {
        context.settingsDataStore.edit { it.remove(Keys.REMOVED_SEED_KEYS) }
    }

    /**
     * 备份导入后整批覆盖偏好（含 seedVersion 与 removedSeedKeys、主题配色与明暗）。
     * 餐次记忆不覆盖：那是本机的临时习惯，换设备恢复不该把旧设备上次的选择带过去。
     */
    suspend fun applyAll(settings: Settings) {
        context.settingsDataStore.edit { p ->
            p[Keys.NICKNAME] = settings.nickname
            p[Keys.DIET_TABOO] = settings.dietTaboo
            p[Keys.MAX_SPICY] = settings.maxSpicy
            p[Keys.MAX_PRICE] = settings.maxPrice
            p[Keys.AVOID_REPEAT_DAYS] = settings.avoidRepeatDays
            p[Keys.SEED_VERSION] = settings.seedVersion
            p[Keys.REMOVED_SEED_KEYS] = settings.removedSeedKeys
            p[Keys.THEME] = settings.theme
            p[Keys.THEME_COLOR] = settings.themeColor
            p[Keys.THEME_MODE] = settings.themeMode
            // 跨天记住开关是偏好项，不是“记忆内容”，恢复时要一起带过去，不能悄悄归零。
            p[Keys.REMEMBER_CROSS_DAY] = settings.rememberCrossDay
            // 推送开关故意不覆盖：通知权限是按设备给的，换设备恢复时不该默认开着。
            // starterPackOffered 也故意不覆盖：示例包是本机的一次性引导，别把旧设备的
            // 「已放过」带过来。导入非空菜单备份时 hasFoods=true，引导本来就不显示；
            // 只有导入「空菜单备份」时才会再给一次，属预期行为。
        }
    }
}
