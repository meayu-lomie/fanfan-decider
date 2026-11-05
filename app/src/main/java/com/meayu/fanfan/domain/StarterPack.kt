package com.meayu.fanfan.domain

import com.meayu.fanfan.data.room.Food

/**
 * P2-1 可选示例包（新装空菜单时的可跳过引导）。
 * 不走种子库、不进备份：用户一键导入后可随时删除，不会像旧种子那样恢复时复活。
 * 示例包按 seedKey 去重，导入前先过滤已存在。
 */
object StarterPack {

    val STARTER_KEY_PREFIX = "starter_"

    private fun food(name: String, category: String, meal: Int, tags: String, kind: String, price: Int, spicy: Int, key: String) = Food(
        id = 0, name = name, category = category, mealTypes = meal, tags = tags, kind = kind,
        priceLevel = price, spicy = spicy, seedKey = STARTER_KEY_PREFIX + key, isCustom = true,
        isFavorite = false, isBlocked = false, lastEatenAt = null, eatenCount = 0, createdAt = 0L,
    )

    private val STARTER: List<Food> = listOf(
        food("番茄鸡蛋面", "面食", 6, "清淡", "dish", 2, 0, "tomato_egg_noodle"),
        food("兰州拉面", "面食", 6, "外卖", "brand", 2, 2, "lanzhou"),
        food("麻辣香锅", "火锅烧烤", 4, "辣,外卖", "dish", 3, 3, "mala"),
        food("沙县小吃", "快餐便当", 7, "外卖", "brand", 1, 0, "shaxian"),
        food("桂林米粉", "粉类", 6, "清淡,快餐", "dish", 1, 1, "guilin"),
        food("黄焖鸡米饭", "米饭", 6, "外卖", "brand", 2, 2, "huangmen"),
        food("轻食沙拉", "轻食沙拉", 3, "减脂", "dish", 2, 0, "salad"),
        food("奶茶", "甜品饮品", 14, "甜品", "dish", 1, 0, "milktea"),
        food("煎饼果子", "快餐便当", 1, "快餐", "brand", 1, 0, "jianbing"),
        food("饺子", "米饭", 6, "外卖", "dish", 2, 0, "dumpling"),
    )

    fun starters(): List<Food> = STARTER

    /** 导入前按 seedKey 过滤已存在，幂等 */
    fun filterNew(existingSeedKeys: Set<String>): List<Food> =
        STARTER.filter { it.seedKey !in existingSeedKeys }
}
