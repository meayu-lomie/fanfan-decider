package com.meayu.fanfan.data.backup

import com.meayu.fanfan.data.prefs.Settings
import com.meayu.fanfan.data.room.EatRecord
import com.meayu.fanfan.data.room.Food
import com.meayu.fanfan.data.room.KitchenDish
import com.meayu.fanfan.domain.KitchenChef
import com.meayu.fanfan.domain.CATEGORIES
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * 备份文件契约，见 docs/02 §7。
 * version 是"格式版本"，与 App 版本无关；>2 一律拒绝导入。
 * v1：纯 JSON，coverUri 只存原设备绝对路径，换设备后封面变占位。
 * v2：zip，backup.json 里 coverUri 置空，封面由 covers.json 映射到 covers/ 下的图片，
 *     导入时以新随机文件名拷回内部 covers/，不复用 zip 里的文件名、不复用原路径。
 */
@Serializable
data class BackupFile(
    val version: Int = BackupMapper.VERSION,
    val exportedAt: Long,
    val seedVersion: Int = 0,
    val settings: BackupSettings = BackupSettings(),
    val foods: List<BackupFood> = emptyList(),
    val records: List<BackupRecord> = emptyList(),
    // 0.9.7 起小厨房也进备份：默认空，老备份（没有这一列）照样能导入，不破坏 v1/v2 兼容。
    val kitchenDishes: List<BackupKitchenDish> = emptyList(),
)

@Serializable
data class BackupSettings(
    val nickname: String = "",
    val dietTaboo: String = "",
    val partnerDietTaboo: String = "",
    val maxSpicy: Int = 3,
    val maxPrice: Int = 3,
    val avoidRepeatDays: Int = 3,
    val removedSeedKeys: List<String> = emptyList(),
    val themeColor: String = "pink",
    val themeMode: String = "system",
    // 主题键：1.3.0 起写入 cream / cream_dark / auto；旧备份可能带 zhaolu/tianqing/wanxia/xingye，读取时按映射解析、原值保留不报错
    // 旧备份没有此字段 → auto
    val theme: String = "auto",
    val rememberCrossDay: Boolean = false,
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
    /**
     * v1 旧格式：原设备封面绝对路径。0.9 起导入时只接受内部 covers/ 下的路径，
     * 其余一律置空变占位，不再把任意路径原样入库（否则导出会把内部其他文件打进 zip）。
     * v2 的 backup.json 里这一列恒为空，封面走 covers.json 映射。
     */
    val coverUri: String? = null,
)

@Serializable
data class BackupKitchenDish(
    val name: String,
    val chef: String = KitchenChef.BOTH,
    val difficulty: Int = 1,
    val minutes: Int = 0,
    val ingredients: String = "",
    val steps: String = "",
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
    val kitchenDishes: List<KitchenDish> = emptyList(),
    val rewrittenCount: Int = 0,
)

data class PendingRecord(
    val oldFoodId: Long,
    val mealType: Int,
    val eatenAt: Long,
    val rating: Int,
    val ratedAt: Long?,
)

@Serializable
data class CoverMapping(
    val foodId: Long,
    val file: String,
)

@Serializable
data class CoversFile(
    val covers: List<CoverMapping> = emptyList(),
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

    const val VERSION = 2

    fun toBackup(
        foods: List<Food>,
        records: List<EatRecord>,
        settings: Settings,
        exportedAt: Long,
        kitchenDishes: List<KitchenDish> = emptyList(),
    ): BackupFile = BackupFile(
        version = VERSION,
        exportedAt = exportedAt,
        seedVersion = settings.seedVersion,
        settings = BackupSettings(
            nickname = settings.nickname,
            dietTaboo = settings.dietTaboo,
            partnerDietTaboo = settings.partnerDietTaboo,
            maxSpicy = settings.maxSpicy,
            maxPrice = settings.maxPrice,
            avoidRepeatDays = settings.avoidRepeatDays,
            removedSeedKeys = settings.removedSeedKeys.toList(),
            themeColor = settings.themeColor,
            themeMode = settings.themeMode,
            theme = settings.theme,
            rememberCrossDay = settings.rememberCrossDay,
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
                coverUri = it.coverUri,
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
        kitchenDishes = kitchenDishes.map {
            BackupKitchenDish(
                name = it.name,
                chef = it.chef,
                difficulty = it.difficulty,
                minutes = it.minutes,
                ingredients = it.ingredients,
                steps = it.steps,
                createdAt = it.createdAt,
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
        require(file.version in 1..VERSION) { "备份版本 ${file.version} 不在支持范围 1..$VERSION" }
        require(file.exportedAt >= 0) { "备份导出时间不合法" }
        // 导入前把内容校验做完再清库：planImport 抛异常时调用方还没动原数据，
        // 不能等清库之后才发现某条记录写不进去了。
        require(file.foods.map { it.id }.toSet().size == file.foods.size) { "备份里有重复的食物 id" }
        require(file.foods.mapNotNull { it.seedKey }.toSet().size == file.foods.mapNotNull { it.seedKey }.size) {
            "备份里有重复的 seedKey"
        }
        file.foods.forEach { food ->
            require(food.name.isNotBlank()) { "备份里有名字为空的食物" }
            require(food.mealTypes in 0..15) { "食物 ${food.name} 的餐次位值不合法" }
            require(food.spicy in 0..3) { "食物 ${food.name} 的辣度不合法" }
            require(food.priceLevel in 1..3) { "食物 ${food.name} 的价格档不合法" }
        }
        file.records.forEach { record ->
            require(record.mealType in listOf(0, 1, 2, 4, 8)) { "吃饭记录的餐次不合法" }
            require(record.rating in 0..3) { "吃饭记录的评价不合法" }
            require(record.eatenAt >= 0) { "吃饭记录的时间不合法" }
        }
        require(file.settings.maxSpicy in 0..3) { "备份里最大辣度不合法" }
        require(file.settings.maxPrice in 1..3) { "备份里最大价格档不合法" }
        require(file.settings.avoidRepeatDays in 0..365) { "备份里防重复天数不合法" }

        file.kitchenDishes.forEach { dish ->
            require(dish.name.isNotBlank()) { "备份里有名字为空的小厨房菜" }
            require(dish.difficulty in 1..3) { "备份里小厨房菜的难度不合法" }
            require(dish.minutes in 0..1440) { "备份里小厨房菜的耗时不合法" }
        }
        val kitchenDishes = file.kitchenDishes.map {
            KitchenDish(
                name = it.name,
                chef = KitchenChef.normalize(it.chef),
                difficulty = it.difficulty,
                minutes = it.minutes,
                ingredients = it.ingredients,
                steps = it.steps,
                createdAt = if (it.createdAt > 0) it.createdAt else importedAt,
            )
        }
        val foods = file.foods.map { it.toEntity(importedAt) }
        val rewritten = file.foods.count { food ->
            food.kind != "brand" && food.kind != "dish"
        } + file.foods.count { it.category !in CATEGORIES }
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
            dietTaboo = file.settings.dietTaboo,
            partnerDietTaboo = file.settings.partnerDietTaboo,
            maxSpicy = file.settings.maxSpicy,
            maxPrice = file.settings.maxPrice,
            avoidRepeatDays = file.settings.avoidRepeatDays,
            seedVersion = file.seedVersion,
            removedSeedKeys = file.settings.removedSeedKeys.toSet(),
            themeColor = file.settings.themeColor,
            themeMode = file.settings.themeMode,
            theme = file.settings.theme,
            rememberCrossDay = file.settings.rememberCrossDay,
        )

        return RemapPlan(foods = foods, records = records, settings = settings, skippedRecords = skipped, kitchenDishes = kitchenDishes, rewrittenCount = rewritten)
    }

    private fun BackupFood.toEntity(createdAtFallback: Long): Food = Food(
        id = 0,
        name = name,
        mealTypes = mealTypes,
        tags = tags,
        // kind 只认 dish/brand，非法值归一化为 dish，不静默入库一个 UI 不认识的类型。
        kind = if (kind == "brand") "brand" else "dish",
        // 分类只认 8 个固定分类：外来备份里写了体系外的分类，分类筛里永远选不到它，
        // 不如直接归到“其他”，至少找得到。
        category = if (category in CATEGORIES) category else "其他",
        priceLevel = priceLevel,
        spicy = spicy,
        seedKey = seedKey,
        isCustom = isCustom,
        isFavorite = isFavorite,
        isBlocked = isBlocked,
        lastEatenAt = null,
        eatenCount = 0,
        createdAt = if (createdAt > 0) createdAt else createdAtFallback,
        coverUri = coverUri,
    )
}
