package com.meayu.fanfan.domain

import com.meayu.fanfan.data.room.Food

/** 批量粘贴解析出来的一道菜（还没落库）。 */
data class BatchFoodDraft(
    val name: String,
    val category: String = "其他",
    val spicy: Int = SpicyLevel.NONE,
)

/**
 * 批量粘贴的纯函数解析（1.3.4）：
 * 一行一道菜，支持 `菜名`、`菜名,分类`、`菜名,分类,辣度` 三列（半角逗号、全角逗号、制表符都算分隔）；
 * 分类不在 8 类里按「其他」，辣度认 0–3 或 不辣/微辣/中辣/特辣，认不出按 0。
 * 空行跳过；行内同名只留第一条；名字过长截断到 MAX_NAME_LENGTH，避免整句粘贴进库。
 */
object BatchFoodInput {

    const val MAX_NAME_LENGTH = 24

    private val SEPARATORS = charArrayOf(',', '，', '\t')

    fun parse(text: String): List<BatchFoodDraft> {
        val seen = mutableSetOf<String>()
        val out = mutableListOf<BatchFoodDraft>()
        text.lines().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@forEach
            val cols = line.split(*SEPARATORS).map { it.trim() }
            val name = cols.firstOrNull().orEmpty().take(MAX_NAME_LENGTH).trim()
            if (name.isEmpty() || !seen.add(name)) return@forEach
            val category = cols.getOrNull(1)?.takeIf { it in CATEGORIES } ?: "其他"
            out += BatchFoodDraft(name = name, category = category, spicy = parseSpicy(cols.getOrNull(2)))
        }
        return out
    }

    private fun parseSpicy(raw: String?): Int = when (raw?.trim()) {
        "0", "不辣" -> SpicyLevel.NONE
        "1", "微辣" -> SpicyLevel.MILD
        "2", "中辣" -> SpicyLevel.MEDIUM
        "3", "特辣" -> SpicyLevel.HOT
        else -> SpicyLevel.NONE
    }

    fun BatchFoodDraft.toFood(now: Long): Food = Food(
        id = 0,
        name = name,
        category = category,
        mealTypes = MealBits.NONE,
        tags = "",
        kind = FoodKind.DISH,
        priceLevel = PriceLevel.MEDIUM,
        spicy = spicy,
        seedKey = null,
        isCustom = true,
        isFavorite = false,
        isBlocked = false,
        lastEatenAt = null,
        eatenCount = 0,
        createdAt = now,
    )
}
