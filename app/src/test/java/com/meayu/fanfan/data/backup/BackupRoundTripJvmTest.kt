package com.meayu.fanfan.data.backup

import com.meayu.fanfan.data.prefs.Settings
import com.meayu.fanfan.data.room.Food
import com.meayu.fanfan.data.room.KitchenDish
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Backup JVM 往返：不依赖 Android/Room，只验 Mapper 契约本身。
 * 导出→JSON 文本→导入 数量与字段守恒。
 */
class BackupRoundTripJvmTest {

    private fun food(id: Long) = Food(
        id = id, name = "饭$id", category = "米饭", mealTypes = 6, tags = "清淡",
        kind = "dish", priceLevel = 2, spicy = 1, seedKey = null, isCustom = true,
        isFavorite = false, isBlocked = false, lastEatenAt = null, eatenCount = 0, createdAt = 1L,
    )

    private fun dish(id: Long, name: String) = KitchenDish(
        id = id, name = name, chef = "both", difficulty = 1, minutes = 0,
        ingredients = "", steps = "", sourceFoodId = null, lastCookedAt = null, cookedCount = 0, createdAt = 1L,
    )

    @Test
    fun `备份 JSON 往返食物与小厨房数量守恒`() {
        val settings = Settings(nickname = "小宝", avoidRepeatDays = 4, themeColor = "pink")
        val foods = listOf(food(1), food(2))
        val dishes = listOf(dish(1, "番茄蛋"), dish(2, "土豆丝"))
        val backup = BackupMapper.toBackup(foods, emptyList(), settings, exportedAt = 123L, kitchenDishes = dishes)
        val text = backupJson.encodeToString(backup)
        val decoded = backupJson.decodeFromString<BackupFile>(text)
        val plan = BackupMapper.planImport(decoded, importedAt = 456L)
        assertEquals(2, plan.foods.size)
        assertEquals(2, plan.kitchenDishes.size)
        assertEquals("小宝", plan.settings.nickname)
        assertEquals(4, plan.settings.avoidRepeatDays)
        assertEquals("pink", plan.settings.themeColor)
    }

    @Test
    fun `备份 version 超限拒绝`() {
        val backup = BackupFile(version = 99, exportedAt = 0L)
        try {
            BackupMapper.planImport(backup, importedAt = 0L)
            assert(false) { "应拒绝" }
        } catch (_: IllegalArgumentException) {
            // 预期
        }
    }
}
