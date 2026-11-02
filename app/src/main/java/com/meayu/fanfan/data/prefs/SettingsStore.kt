package com.meayu.fanfan.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "fanfan_settings")

/** 偏好快照。键定义见 docs/02-技术设计.md §3.3。 */
data class Settings(
    val nickname: String = "宝",
    val loveWord: String = "",
    val dietTaboo: String = "",
    val maxSpicy: Int = 3,
    val maxPrice: Int = 3,
    val avoidRepeatDays: Int = 3,
    val seedVersion: Int = 0,
    val removedSeedKeys: Set<String> = emptySet(),
)

class SettingsStore(private val context: Context) {

    private object Keys {
        val NICKNAME = stringPreferencesKey("nickname")
        val LOVE_WORD = stringPreferencesKey("loveWord")
        val DIET_TABOO = stringPreferencesKey("dietTaboo")
        val MAX_SPICY = intPreferencesKey("maxSpicy")
        val MAX_PRICE = intPreferencesKey("maxPrice")
        val AVOID_REPEAT_DAYS = intPreferencesKey("avoidRepeatDays")
        val SEED_VERSION = intPreferencesKey("seedVersion")
        val REMOVED_SEED_KEYS = stringSetPreferencesKey("removedSeedKeys")
    }

    val flow: Flow<Settings> = context.settingsDataStore.data.map { p ->
        Settings(
            nickname = p[Keys.NICKNAME] ?: "宝",
            loveWord = p[Keys.LOVE_WORD] ?: "",
            dietTaboo = p[Keys.DIET_TABOO] ?: "",
            maxSpicy = p[Keys.MAX_SPICY] ?: 3,
            maxPrice = p[Keys.MAX_PRICE] ?: 3,
            avoidRepeatDays = p[Keys.AVOID_REPEAT_DAYS] ?: 3,
            seedVersion = p[Keys.SEED_VERSION] ?: 0,
            removedSeedKeys = p[Keys.REMOVED_SEED_KEYS] ?: emptySet(),
        )
    }

    suspend fun setSeedVersion(version: Int) {
        context.settingsDataStore.edit { it[Keys.SEED_VERSION] = version }
    }

    suspend fun setNickname(value: String) {
        context.settingsDataStore.edit { it[Keys.NICKNAME] = value }
    }

    suspend fun setLoveWord(value: String) {
        context.settingsDataStore.edit { it[Keys.LOVE_WORD] = value }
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

    /** 用户删掉的种子条目记下来，恢复菜单时跳过，避免复活（docs/02 §4）。 */
    suspend fun addRemovedSeedKey(key: String) {
        context.settingsDataStore.edit { it[Keys.REMOVED_SEED_KEYS] = (it[Keys.REMOVED_SEED_KEYS] ?: emptySet()) + key }
    }

    suspend fun clearRemovedSeedKeys() {
        context.settingsDataStore.edit { it.remove(Keys.REMOVED_SEED_KEYS) }
    }

    /** 备份导入后整批覆盖偏好（含 seedVersion 与 removedSeedKeys）。 */
    suspend fun applyAll(settings: Settings) {
        context.settingsDataStore.edit { p ->
            p[Keys.NICKNAME] = settings.nickname
            p[Keys.LOVE_WORD] = settings.loveWord
            p[Keys.DIET_TABOO] = settings.dietTaboo
            p[Keys.MAX_SPICY] = settings.maxSpicy
            p[Keys.MAX_PRICE] = settings.maxPrice
            p[Keys.AVOID_REPEAT_DAYS] = settings.avoidRepeatDays
            p[Keys.SEED_VERSION] = settings.seedVersion
            p[Keys.REMOVED_SEED_KEYS] = settings.removedSeedKeys
        }
    }
}
