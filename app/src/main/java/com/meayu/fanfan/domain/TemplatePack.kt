package com.meayu.fanfan.domain

import com.meayu.fanfan.data.room.Food
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * 可选模板菜库（1.3.4）：assets/template_foods.json，五组常见菜，用户在食物库手动勾选导入。
 *
 * 它不是 0.9.12 删掉的内置种子库，也不参与「恢复菜单」：
 * - 不自动进库：新装仍是空菜单，只有用户点「导入模板菜」才写进 foods 表；
 * - 导入出来的是普通自定义菜（seedKey = null、isCustom = true），跟手动加的菜完全一样，
 *   会跟着备份走，删了不会复活；
 * - 同一次导入共用 createdAt = 批次时间，撤销/清理只认这个批次里没吃过、没收藏、没封印、
 *   没封面的行（cleanCandidates），用户动过的不会被清掉。
 */
@Serializable
data class TemplateFoodItem(
    val name: String,
    val category: String,
    /** 餐次位值（MealBits），0 = 不限 */
    val meal: Int = MealBits.NONE,
    val tags: String = "",
    val kind: String = FoodKind.DISH,
    val price: Int = PriceLevel.MEDIUM,
    val spicy: Int = SpicyLevel.NONE,
)

@Serializable
data class TemplateGroup(
    val id: String,
    val label: String,
    val items: List<TemplateFoodItem>,
)

@Serializable
data class TemplatePackFile(
    val version: Int = 1,
    val groups: List<TemplateGroup> = emptyList(),
)

object TemplatePack {

    const val ASSET_NAME = "template_foods.json"

    private val json = Json { ignoreUnknownKeys = true }

    fun parse(text: String): TemplatePackFile = json.decodeFromString(text)

    /**
     * 把勾选组里的菜转成待插入的 Food：按已有名字过滤（同名跳过）、组内同名只留第一条。
     * 全部字段做一次夹取，坏数据不会写进库。
     */
    fun toFoods(
        groups: List<TemplateGroup>,
        selectedIds: Set<String>,
        existingNames: Set<String>,
        now: Long,
    ): List<Food> = groups.asSequence()
        .filter { it.id in selectedIds }
        .flatMap { it.items.asSequence() }
        .filter { it.name.isNotBlank() && it.name !in existingNames }
        .distinctBy { it.name }
        .map { it.toFood(now) }
        .toList()

    /** 撤销/清理候选：同一导入批次（createdAt == batchAt）且没吃过、没收藏、没封印、没封面的行。 */
    fun cleanCandidates(foods: List<Food>, batchAt: Long): List<Food> {
        if (batchAt <= 0L) return emptyList()
        return foods.filter {
            it.createdAt == batchAt &&
                it.eatenCount == 0 &&
                !it.isFavorite &&
                !it.isBlocked &&
                it.coverUri == null
        }
    }

    private fun TemplateFoodItem.toFood(now: Long) = Food(
        id = 0,
        name = name.trim(),
        category = category.takeIf { it in CATEGORIES } ?: "其他",
        mealTypes = meal,
        tags = tags,
        kind = kind.takeIf { it == FoodKind.BRAND } ?: FoodKind.DISH,
        priceLevel = price.coerceIn(PriceLevel.CHEAP, PriceLevel.EXPENSIVE),
        spicy = spicy.coerceIn(SpicyLevel.NONE, SpicyLevel.HOT),
        seedKey = null,
        isCustom = true,
        isFavorite = false,
        isBlocked = false,
        lastEatenAt = null,
        eatenCount = 0,
        createdAt = now,
    )
}
