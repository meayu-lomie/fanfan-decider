package com.meayu.fanfan.data.backup

import com.meayu.fanfan.data.prefs.Settings
import com.meayu.fanfan.data.room.EatRecord
import com.meayu.fanfan.data.room.Food
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * 备份文件契约，见 docs/02 §7。
 * version 是"格式版本"，与 App 版本无关；>1 一律拒绝导入。
 */
@Serializable
data class BackupFile(
    val version: Int = BackupMapper.VERSION,
    val exportedAt: Long,
    val seedVersion: Int = 0,
    val settings: BackupSettings = BackupSettings(),
    val foods: List<BackupFood> = emptyList(),
    val records: List<BackupRecord> = emptyList(),
)

@Serializable
data class BackupSettings(
    val nickname: String = "宝",
    val loveWord: String = "",
    val dietTaboo: String = "",
    val maxSpicy: Int = 3,
    val maxPrice: Int = 3,
    val avoidRepeatDays: Int = 3,
    val removedSeedKeys: List<String> = emptyList(),
)

@Serializable
data class BackupFood(
    val id: Long,
    val name: String,
    val category: String,
    val mealTypes: Int,
    val tags: String,
    val kind: String = "dish",
    val priceLevel: Int,
    val spicy: Int,
    val seedKey: String? = null,
    val isCustom: Boolean = false,
    val isFavorite: Boolean = false,
    val isBlocked: Boolean = false,
    val createdAt: Long = 0L,
)

@Serializable
data class BackupRecord(
    val id: Long,
    val foodId: Long,
    val mealType: Int,
    val eatenAt: Long,
    val rating: Int,
    val ratedAt: Long? = null,
)

/** 导入计划：食物丢弃旧 id，记录保留旧 foodId 供重映射。 */
data class RemapPlan(
    val foods: List<Food>,
    val records: List<PendingRecord>,
    val settings: Settings,
    val skippedRecords: Int,
)

data class PendingRecord(
    val oldFoodId: Long,
    val mealType: Int,
    val eatenAt: Long,
    val rating: Int,
    val ratedAt: Long?,
)

val backupJson: Json = Json {
    ignoreUnknownKeys = true
    prettyPrint = true
    encodeDefaults = true
}

/**
 * 备份 ↔ 实体的纯映射。真正的 IO 在 BackupRepository，这里保证可单测。
 */
object BackupMapper {

    const val VERSION = 1

    fun toBackup(
        foods: List<Food>,
        records: List<EatRecord>,
        settings: Settings,
        exportedAt: Long,
    ): BackupFile = BackupFile(
        version = VERSION,
        exportedAt = exportedAt,
        seedVersion = settings.seedVersion,
        settings = BackupSettings(
            nickname = settings.nickname,
            loveWord = settings.loveWord,
            dietTaboo = settings.dietTaboo,
            maxSpicy = settings.maxSpicy,
            maxPrice = settings.maxPrice,
            avoidRepeatDays = settings.avoidRepeatDays,
            removedSeedKeys = settings.removedSeedKeys.toList(),
        ),
        foods = foods.map {
            BackupFood(
                id = it.id,
                name = it.name,
                category = it.category,
                mealTypes = it.mealTypes,
                tags = it.tags,
                kind = it.kind,
                priceLevel = it.priceLevel,
                spicy = it.spicy,
                seedKey = it.seedKey,
                isCustom = it.isCustom,
                isFavorite = it.isFavorite,
                isBlocked = it.isBlocked,
                createdAt = it.createdAt,
            )
        },
        records = records.map {
            BackupRecord(
                id = it.id,
                foodId = it.foodId,
                mealType = it.mealType,
                eatenAt = it.eatenAt,
                rating = it.rating,
                ratedAt = it.ratedAt,
            )
        },
    )

    /**
     * 校验并生成导入计划：
     * - version 过高 → 抛异常（调用方提示"备份来自更新版本"）
     * - 食物 id 丢弃，按顺序重建（调用方负责 oldId→newId 映射）
     * - 记录指向不存在的食物 → 跳过并计数
     * - 派生字段（lastEatenAt / eatenCount）不入备份，导入后由 DAO 重算
     */
    fun planImport(file: BackupFile, importedAt: Long): RemapPlan {
        require(file.version <= VERSION) { "备份版本 ${file.version} 高于当前支持的 $VERSION" }

        val foods = file.foods.map { it.toEntity(importedAt) }
        val validIds = file.foods.map { it.id }.toSet()
        var skipped = 0

        val records = file.records.mapNotNull { record ->
            if (record.foodId !in validIds) {
                skipped += 1
                null
            } else {
                PendingRecord(
                    oldFoodId = record.foodId,
                    mealType = record.mealType,
                    eatenAt = record.eatenAt,
                    rating = record.rating,
                    ratedAt = record.ratedAt,
                )
            }
        }

        val settings = Settings(
            nickname = file.settings.nickname,
            loveWord = file.settings.loveWord,
            dietTaboo = file.settings.dietTaboo,
            maxSpicy = file.settings.maxSpicy,
            maxPrice = file.settings.maxPrice,
            avoidRepeatDays = file.settings.avoidRepeatDays,
            seedVersion = file.seedVersion,
            removedSeedKeys = file.settings.removedSeedKeys.toSet(),
        )

        return RemapPlan(foods = foods, records = records, settings = settings, skippedRecords = skipped)
    }

    private fun BackupFood.toEntity(createdAtFallback: Long): Food = Food(
        id = 0,
        name = name,
        category = category,
        mealTypes = mealTypes,
        tags = tags,
        kind = kind,
        priceLevel = priceLevel,
        spicy = spicy,
        seedKey = seedKey,
        isCustom = isCustom,
        isFavorite = isFavorite,
        isBlocked = isBlocked,
        lastEatenAt = null,
        eatenCount = 0,
        createdAt = if (createdAt > 0) createdAt else createdAtFallback,
    )
}
