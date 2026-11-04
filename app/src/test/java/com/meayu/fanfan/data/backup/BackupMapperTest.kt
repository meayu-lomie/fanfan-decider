package com.meayu.fanfan.data.backup

import com.meayu.fanfan.data.prefs.Settings
import com.meayu.fanfan.data.room.EatRecord
import com.meayu.fanfan.data.room.Food
import com.meayu.fanfan.data.room.KitchenDish
import com.meayu.fanfan.domain.KitchenChef
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupMapperTest {

    private fun food(id: Long, name: String = "食物$id", seedKey: String? = "seed_$id") = Food(
        id = id,
        name = name,
        category = "米饭",
        mealTypes = 6,
        tags = "清淡,食堂",
        kind = "dish",
        priceLevel = 2,
        spicy = 1,
        seedKey = seedKey,
        isCustom = false,
        isFavorite = id % 2L == 0L,
        isBlocked = false,
        lastEatenAt = 1_700_000_000_000L,
        eatenCount = 3,
        createdAt = 1_600_000_000_000L,
    )

    private fun record(id: Long, foodId: Long, rating: Int = 1) = EatRecord(
        id = id,
        foodId = foodId,
        mealType = 2,
        eatenAt = 1_700_000_000_000L + id,
        rating = rating,
        ratedAt = 1_700_000_000_500L + id,
    )

    @Test
    fun `导出再导入 数量与字段保持`() {
        val foods = listOf(food(1), food(2), food(3))
        val records = listOf(record(10, 1), record(11, 2))
        val settings = Settings(nickname = "小宝", avoidRepeatDays = 5, seedVersion = 1)

        val backup = BackupMapper.toBackup(foods, records, settings, exportedAt = 123L)
        val text = backupJson.encodeToString(backup)
        val decoded = backupJson.decodeFromString<BackupFile>(text)
        val plan = BackupMapper.planImport(decoded, importedAt = 999L)

        assertEquals(3, plan.foods.size)
        assertEquals(2, plan.records.size)
        assertEquals(0, plan.skippedRecords)
        assertTrue("导入的食物必须重新自增 id", plan.foods.all { it.id == 0L })
        assertEquals("小宝", plan.settings.nickname)
        assertEquals(5, plan.settings.avoidRepeatDays)
        assertEquals(1, plan.settings.seedVersion)
        assertEquals("食物2", plan.foods[1].name)
        assertTrue("收藏标记要保留", plan.foods[1].isFavorite)
    }

    @Test
    fun `封面路径能往返`() {
        val backup = BackupMapper.toBackup(listOf(food(1).copy(coverUri = "covers/abc.jpg")), emptyList(), Settings(), 0L)
        val plan = BackupMapper.planImport(backup, importedAt = 0L)
        assertEquals("covers/abc.jpg", plan.foods[0].coverUri)
    }

    @Test
    fun `派生字段不进备份 导入后置空由 DAO 重算`() {
        val backup = BackupMapper.toBackup(listOf(food(1)), emptyList(), Settings(), 0L)
        val plan = BackupMapper.planImport(backup, importedAt = 999L)
        assertEquals(null, plan.foods[0].lastEatenAt)
        assertEquals(0, plan.foods[0].eatenCount)
    }

    @Test
    fun `版本过高拒绝导入`() {
        val backup = BackupMapper.toBackup(emptyList(), emptyList(), Settings(), 0L)
            .copy(version = 3)
        assertThrows(IllegalArgumentException::class.java) {
            BackupMapper.planImport(backup, importedAt = 0L)
        }
    }

    @Test
    fun `旧 JSON v1 仍能导入`() {
        val backup = BackupMapper.toBackup(listOf(food(1)), emptyList(), Settings(), 0L)
            .copy(version = 1)
        val plan = BackupMapper.planImport(backup, importedAt = 0L)
        assertEquals(1, plan.foods.size)
    }

    @Test
    fun `zip 格式 v2 能导入`() {
        val backup = BackupMapper.toBackup(listOf(food(1)), emptyList(), Settings(), 0L)
            .copy(version = 2)
        val plan = BackupMapper.planImport(backup, importedAt = 0L)
        assertEquals(1, plan.foods.size)
    }

    @Test
    fun `指向不存在食物的记录被跳过并计数`() {
        val backup = BackupMapper.toBackup(listOf(food(1)), listOf(record(10, 1), record(11, 99)), Settings(), 0L)
        val plan = BackupMapper.planImport(backup, importedAt = 0L)
        assertEquals(1, plan.records.size)
        assertEquals(1, plan.skippedRecords)
        assertEquals(1L, plan.records[0].oldFoodId)
    }

    @Test
    fun `removedSeedKeys 能往返`() {
        val settings = Settings(removedSeedKeys = setOf("a", "b"))
        val backup = BackupMapper.toBackup(emptyList(), emptyList(), settings, 0L)
        val plan = BackupMapper.planImport(backup, importedAt = 0L)
        assertEquals(setOf("a", "b"), plan.settings.removedSeedKeys)
    }
}


class ReviewFixBackupMapperTest {

    private fun food(id: Long, seedKey: String? = "seed_$id", spicy: Int = 1, kind: String = "dish") = Food(
        id = id, name = "食物$id", category = "米饭", mealTypes = 6, tags = "",
        kind = kind, priceLevel = 2, spicy = spicy, seedKey = seedKey,
        isCustom = false, isFavorite = false, isBlocked = false,
        lastEatenAt = null, eatenCount = 0, createdAt = 0L,
    )

    @Test
    fun `非法辣度拒绝导入`() {
        val backup = BackupMapper.toBackup(listOf(food(1, spicy = 9)), emptyList(), Settings(), 0L)
        assertThrows(IllegalArgumentException::class.java) { BackupMapper.planImport(backup, importedAt = 0L) }
    }

    @Test
    fun `重复食物 id 拒绝导入`() {
        val backup = BackupMapper.toBackup(listOf(food(1), food(1)), emptyList(), Settings(), 0L)
        assertThrows(IllegalArgumentException::class.java) { BackupMapper.planImport(backup, importedAt = 0L) }
    }

    @Test
    fun `重复 seedKey 拒绝导入`() {
        val backup = BackupMapper.toBackup(listOf(food(1), food(2, seedKey = "seed_1")), emptyList(), Settings(), 0L)
        assertThrows(IllegalArgumentException::class.java) { BackupMapper.planImport(backup, importedAt = 0L) }
    }

    @Test
    fun `非法 kind 归一化为 dish 而不是拒绝`() {
        val backup = BackupMapper.toBackup(listOf(food(1, kind = "套餐")), emptyList(), Settings(), 0L)
        val plan = BackupMapper.planImport(backup, importedAt = 0L)
        assertEquals("dish", plan.foods[0].kind)
    }

    @Test
    fun `跨天记忆开关能往返`() {
        val settings = Settings(rememberCrossDay = true)
        val backup = BackupMapper.toBackup(emptyList(), emptyList(), settings, 0L)
        val plan = BackupMapper.planImport(backup, importedAt = 0L)
        assertTrue(plan.settings.rememberCrossDay)
    }
}
