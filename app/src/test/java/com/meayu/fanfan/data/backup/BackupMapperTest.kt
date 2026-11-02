package com.meayu.fanfan.data.backup

import com.meayu.fanfan.data.prefs.Settings
import com.meayu.fanfan.data.room.EatRecord
import com.meayu.fanfan.data.room.Food
import com.meayu.fanfan.domain.SeedMerge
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
    fun `派生字段不进备份 导入后置空由 DAO 重算`() {
        val backup = BackupMapper.toBackup(listOf(food(1)), emptyList(), Settings(), 0L)
        val plan = BackupMapper.planImport(backup, importedAt = 999L)
        assertEquals(null, plan.foods[0].lastEatenAt)
        assertEquals(0, plan.foods[0].eatenCount)
    }

    @Test
    fun `版本过高拒绝导入`() {
        val backup = BackupMapper.toBackup(emptyList(), emptyList(), Settings(), 0L)
            .copy(version = 2)
        assertThrows(IllegalArgumentException::class.java) {
            BackupMapper.planImport(backup, importedAt = 0L)
        }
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

class SeedMergeTest {

    @Test
    fun `只补缺失且未被删除的条目`() {
        val missing = SeedMerge.missingSeedKeys(
            existingSeedKeys = listOf("a", "b"),
            removedSeedKeys = listOf("c"),
            seedKeys = listOf("a", "b", "c", "d"),
        )
        assertEquals(listOf("d"), missing)
    }

    @Test
    fun `全部存在时返回空`() {
        val missing = SeedMerge.missingSeedKeys(listOf("a", "b"), emptyList(), listOf("a", "b"))
        assertTrue(missing.isEmpty())
    }

    @Test
    fun `重置时忽略删除记录 全部补回`() {
        val missing = SeedMerge.missingSeedKeys(listOf("a"), emptyList(), listOf("a", "b", "c"))
        assertEquals(listOf("b", "c"), missing)
    }
}
