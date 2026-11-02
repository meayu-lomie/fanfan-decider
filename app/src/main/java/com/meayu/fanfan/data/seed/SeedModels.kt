package com.meayu.fanfan.data.seed

import com.meayu.fanfan.data.room.Food
import com.meayu.fanfan.domain.FoodKind
import com.meayu.fanfan.domain.MealBits
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** 种子文件结构，契约见 docs/04-常量与文案ID.md §6。 */
@Serializable
data class SeedFile(
    val meta: SeedMeta = SeedMeta(),
    val foods: List<SeedFood> = emptyList(),
)

@Serializable
data class SeedMeta(
    val seedVersion: Int = 1,
    val updatedAt: String = "",
    val note: String = "",
)

@Serializable
data class SeedFood(
    val seedKey: String,
    val name: String,
    val category: String,
    val kind: String = FoodKind.DISH,
    val mealTypes: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val priceLevel: Int,
    val spicy: Int,
)

val seedJson: Json = Json {
    ignoreUnknownKeys = true
    isLenient = false
}

/**
 * 种子条目 → 实体。缺省字段在这里补齐（docs/04 §6 第 4 条）。
 */
fun SeedFood.toEntity(createdAt: Long): Food = Food(
    name = name,
    category = category,
    mealTypes = MealBits.ofLabels(mealTypes),
    tags = tags.joinToString(","),
    kind = kind,
    priceLevel = priceLevel,
    spicy = spicy,
    seedKey = seedKey,
    isCustom = false,
    isFavorite = false,
    isBlocked = false,
    lastEatenAt = null,
    eatenCount = 0,
    createdAt = createdAt,
)
