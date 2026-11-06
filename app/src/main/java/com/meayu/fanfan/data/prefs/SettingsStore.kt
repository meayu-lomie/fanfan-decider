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
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "fanfan_settings")

/** 偏好快照。键定义见 docs/02-技术设计.md §3.3。 */
data class Settings(
    val nickname: String = "",
    val dietTaboo: String = "",
    // 0.9.8 小厨房第二批：对象的忌口，与我的忌口分开存；小厨房做出来是两个人一起吃的，两边都要避。
    val partnerDietTaboo: String = "",
    val maxSpicy: Int = 3,
    val maxPrice: Int = 3,
    val avoidRepeatDays: Int = 3,
    val seedVersion: Int = 0,
    val removedSeedKeys: Set<String> = emptySet(),
    // 0.3 主题：配色 id（mist/daiqing/dusk/turquoise/amber/graphite/wallpaper/pink）、明暗 id（system/light/dark）。
    val themeColor: String = "pink",
    val themeMode: String = "system",
    // 1.0.0 字体：system / kuaile / huangyou。字体文件打包在 res/font，不联网下载。
    val fontFamily: String = "kuaile",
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
    // 0.9.13 拍照同步（R2 上传）：五件套 + 待重传/去重记录。
    // 这组字段**故意不进备份**（见下方 applyAll 的注释），导入导出都不碰它们。
    val r2AccountId: String = "",
    val r2AccessKeyId: String = "",
    val r2SecretAccessKey: String = "",
    val r2Bucket: String = "",
    val r2Prefix: String = "fanfan/",
    // 示例包只放一次：点过「放示例菜」或「跳过」后不再出现，兑现「删了不会回来」。
    // 本机临时标记，不进备份（applyAll 不覆盖它）。
    val starterPackOffered: Boolean = false,
)

class SettingsStore(private val context: Context) {

    private object Keys {
        val NICKNAME = stringPreferencesKey("nickname")
        val DIET_TABOO = stringPreferencesKey("dietTaboo")
        val PARTNER_DIET_TABOO = stringPreferencesKey("partnerDietTaboo")
        val MAX_SPICY = intPreferencesKey("maxSpicy")
        val MAX_PRICE = intPreferencesKey("maxPrice")
        val AVOID_REPEAT_DAYS = intPreferencesKey("avoidRepeatDays")
        val SEED_VERSION = intPreferencesKey("seedVersion")
        val REMOVED_SEED_KEYS = stringSetPreferencesKey("removedSeedKeys")
        val THEME_COLOR = stringPreferencesKey("themeColor")
        val THEME_MODE = stringPreferencesKey("themeMode")
        val FONT_FAMILY = stringPreferencesKey("fontFamily")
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
        // R2 拍照同步（0.9.13）：五件套 + 断点续传记录 + 已传指纹。都不进备份。
        val R2_ACCOUNT_ID = stringPreferencesKey("r2AccountId")
        val R2_ACCESS_KEY_ID = stringPreferencesKey("r2AccessKeyId")
        val R2_SECRET_ACCESS_KEY = stringPreferencesKey("r2SecretAccessKey")
        val R2_BUCKET = stringPreferencesKey("r2Bucket")
        val R2_PREFIX = stringPreferencesKey("r2Prefix")
        val R2_PENDING_PATH = stringPreferencesKey("r2PendingPath")
        val R2_PENDING_KEY = stringPreferencesKey("r2PendingKey")
        val R2_PENDING_SIZE = longPreferencesKey("r2PendingSize")
        val R2_PENDING_TAKEN_AT = longPreferencesKey("r2PendingTakenAt")
        val R2_PENDING_CONTENT_TYPE = stringPreferencesKey("r2PendingContentType")
        val R2_UPLOADED_FINGERPRINTS = stringSetPreferencesKey("r2UploadedFingerprints")
        // P0-3 队列：JSON 数组，兼容老单槽（见 r2PendingQueue 迁移逻辑）
        val R2_PENDING_QUEUE_JSON = stringPreferencesKey("r2PendingQueueJson")
        val STARTER_PACK_OFFERED = booleanPreferencesKey("starterPackOffered")
    }

    val flow: Flow<Settings> = context.settingsDataStore.data.map { p ->
        Settings(
            nickname = p[Keys.NICKNAME] ?: "",
            dietTaboo = p[Keys.DIET_TABOO] ?: "",
            partnerDietTaboo = p[Keys.PARTNER_DIET_TABOO] ?: "",
            maxSpicy = p[Keys.MAX_SPICY] ?: 3,
            maxPrice = p[Keys.MAX_PRICE] ?: 3,
            avoidRepeatDays = p[Keys.AVOID_REPEAT_DAYS] ?: 3,
            seedVersion = p[Keys.SEED_VERSION] ?: 0,
            removedSeedKeys = p[Keys.REMOVED_SEED_KEYS] ?: emptySet(),
            themeColor = p[Keys.THEME_COLOR] ?: "pink",
            themeMode = p[Keys.THEME_MODE] ?: "system",
            fontFamily = p[Keys.FONT_FAMILY] ?: "kuaile",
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
            r2AccountId = p[Keys.R2_ACCOUNT_ID] ?: "",
            r2AccessKeyId = p[Keys.R2_ACCESS_KEY_ID] ?: "",
            r2SecretAccessKey = SecretCrypto.decrypt(p[Keys.R2_SECRET_ACCESS_KEY] ?: ""),
            r2Bucket = p[Keys.R2_BUCKET] ?: "",
            r2Prefix = p[Keys.R2_PREFIX] ?: "fanfan/",
            starterPackOffered = p[Keys.STARTER_PACK_OFFERED] ?: false,
        )
    }

    suspend fun setStarterPackOffered(value: Boolean) {
        context.settingsDataStore.edit { it[Keys.STARTER_PACK_OFFERED] = value }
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

    suspend fun setPartnerDietTaboo(value: String) {
        context.settingsDataStore.edit { it[Keys.PARTNER_DIET_TABOO] = value }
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

    suspend fun setThemeColor(value: String) {
        context.settingsDataStore.edit { it[Keys.THEME_COLOR] = value }
    }

    suspend fun setThemeMode(value: String) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = value }
    }

    suspend fun setFontFamily(value: String) {
        context.settingsDataStore.edit { it[Keys.FONT_FAMILY] = value }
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

    suspend fun setR2AccountId(value: String) {
        context.settingsDataStore.edit { it[Keys.R2_ACCOUNT_ID] = value }
    }

    suspend fun setR2AccessKeyId(value: String) {
        context.settingsDataStore.edit { it[Keys.R2_ACCESS_KEY_ID] = value }
    }

    suspend fun setR2SecretAccessKey(value: String) {
        context.settingsDataStore.edit { it[Keys.R2_SECRET_ACCESS_KEY] = SecretCrypto.encrypt(value) }
    }

    suspend fun setR2Bucket(value: String) {
        context.settingsDataStore.edit { it[Keys.R2_BUCKET] = value }
    }

    suspend fun setR2Prefix(value: String) {
        context.settingsDataStore.edit { it[Keys.R2_PREFIX] = value }
    }

    /** 断点续传记录（P0-3 队列，兼容老单槽） */
    val r2PendingQueue: Flow<List<com.meayu.fanfan.data.r2.PendingPhoto>> =
        context.settingsDataStore.data.map { p ->
            val queueJson = p[Keys.R2_PENDING_QUEUE_JSON]
            if (!queueJson.isNullOrBlank()) {
                runCatching {
                    Json.decodeFromString(ListSerializer(com.meayu.fanfan.data.r2.PendingPhoto.serializer()), queueJson)
                }.getOrDefault(emptyList())
            } else {
                // 迁移：老单槽当队首
                val path = p[Keys.R2_PENDING_PATH]?.takeIf { it.isNotBlank() }
                if (path != null) {
                    listOf(
                        com.meayu.fanfan.data.r2.PendingPhoto(
                            filePath = path,
                            key = p[Keys.R2_PENDING_KEY] ?: "",
                            size = p[Keys.R2_PENDING_SIZE] ?: 0L,
                            takenAtUnix = p[Keys.R2_PENDING_TAKEN_AT]?.takeIf { it > 0L },
                            contentType = p[Keys.R2_PENDING_CONTENT_TYPE] ?: "",
                        )
                    )
                } else emptyList()
            }
        }

    /** 兼容老调用：队首 */
    val r2Pending: Flow<com.meayu.fanfan.data.r2.PendingPhoto?> =
        r2PendingQueue.map { it.firstOrNull() }

    suspend fun setR2PendingQueue(list: List<com.meayu.fanfan.data.r2.PendingPhoto>) {
        context.settingsDataStore.edit { p ->
            p[Keys.R2_PENDING_QUEUE_JSON] = Json.encodeToString(ListSerializer(com.meayu.fanfan.data.r2.PendingPhoto.serializer()), list)
            // 清老单槽，避免双事实源
            p.remove(Keys.R2_PENDING_PATH)
            p.remove(Keys.R2_PENDING_KEY)
            p.remove(Keys.R2_PENDING_SIZE)
            p.remove(Keys.R2_PENDING_TAKEN_AT)
            p.remove(Keys.R2_PENDING_CONTENT_TYPE)
        }
    }

    /**
     * 入队。幂等：同一张照片重复入队不产生副本——手动重试失败时 doUpload 会再次入队，
     * 不判重的话队列会越攒越多，上限 20 顶掉的是别的照片。
     */
    suspend fun enqueueR2Pending(photo: com.meayu.fanfan.data.r2.PendingPhoto) {
        val cur = r2PendingQueue.firstOrNull() ?: emptyList()
        val next = com.meayu.fanfan.data.r2.PendingQueue.enqueue(cur, photo)
        // 没变化就不写 DataStore：重试失败会反复入队同一张，空写白搭一次磁盘与流发射。
        if (next != cur) setR2PendingQueue(next)
    }

    /**
     * 按对象出队，只影响这一条。
     * 不能用「弹队首」代替：手动上传成功时新照片根本没进过队列，
     * 弹队首会静默丢掉一张无关的待重传照片，那张就永远不补传了。
     */
    suspend fun dequeueR2Pending(photo: com.meayu.fanfan.data.r2.PendingPhoto) {
        val cur = r2PendingQueue.firstOrNull() ?: emptyList()
        val next = com.meayu.fanfan.data.r2.PendingQueue.dequeue(cur, photo)
        if (next != cur) setR2PendingQueue(next)
    }

    /** 已传指纹（内容 SHA-256），防同一张照片重复上传。 */
    val r2Fingerprints: Flow<Set<String>> =
        context.settingsDataStore.data.map { it[Keys.R2_UPLOADED_FINGERPRINTS] ?: emptySet() }

    suspend fun addR2Fingerprint(fingerprint: String) {
        context.settingsDataStore.edit { p ->
            val next = (p[Keys.R2_UPLOADED_FINGERPRINTS] ?: emptySet()) + fingerprint
            // Set 无序，超过上限就整体裁掉一半：这是“近似去重”的登记，不可一条条删。
            p[Keys.R2_UPLOADED_FINGERPRINTS] =
                if (next.size > 500) next.take(250).toSet() else next
        }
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
            p[Keys.PARTNER_DIET_TABOO] = settings.partnerDietTaboo
            p[Keys.MAX_SPICY] = settings.maxSpicy
            p[Keys.MAX_PRICE] = settings.maxPrice
            p[Keys.AVOID_REPEAT_DAYS] = settings.avoidRepeatDays
            p[Keys.SEED_VERSION] = settings.seedVersion
            p[Keys.REMOVED_SEED_KEYS] = settings.removedSeedKeys
            p[Keys.THEME_COLOR] = settings.themeColor
            p[Keys.THEME_MODE] = settings.themeMode
            p[Keys.FONT_FAMILY] = settings.fontFamily
            // 跨天记住开关是偏好项，不是“记忆内容”，恢复时要一起带过去，不能悄悄归零。
            p[Keys.REMEMBER_CROSS_DAY] = settings.rememberCrossDay
            // 推送开关故意不覆盖：通知权限是按设备给的，换设备恢复时不该默认开着。
            // starterPackOffered 也故意不覆盖：示例包是本机的一次性引导，别把旧设备的
            // 「已放过」带过来。导入非空菜单备份时 hasFoods=true，引导本来就不显示；
            // 只有导入「空菜单备份」时才会再给一次，属预期行为。
        }
    }
}
