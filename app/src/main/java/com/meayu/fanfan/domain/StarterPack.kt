package com.meayu.fanfan.domain

import com.meayu.fanfan.data.room.Food

/**
 * P2-1 可选示例包（新装空菜单时的可跳过引导）。
 * 不走种子库：导入后就是普通的自定义菜，会跟着备份一起导出/导入（与所有用户自建菜一致），
 * 但不会出现「恢复菜单时复活被删条目」的问题——它没有 seedKey，不参与种子去重。
 * 「删了不会回来」靠 SettingsStore.starterPackOffered 一次性标记兑现，不是靠数据格式。
 *
 * seedKey 必须是 null：FoodDao.deleteUntouchedSeeds() 每次启动都会删掉
 * 「seedKey 非空、未收藏、未封印、无封面、没吃过」的行。示例菜刚导入时正好全中，
 * 用 starter_ 前缀会被启动清理直接删光（2026-11-06 修）。示例菜是用户主动放的
 * 自定义菜，本来就不该算预置种子。
 * 去重改按名字：导入前用已有菜单的名字集合过滤，避免重复点按钮插两遍。
 */
object StarterPack {

    private fun food(name: String, category: String, meal: Int, tags: String, kind: String, price: Int, spicy: Int) = Food(
        id = 0, name = name, category = category, mealTypes = meal, tags = tags, kind = kind,
        priceLevel = price, spicy = spicy, seedKey = null, isCustom = true,
        isFavorite = false, isBlocked = false, lastEatenAt = null, eatenCount = 0, createdAt = 0L,
    )

    private val STARTER: List<Food> = listOf(
        food("番茄鸡蛋面", "面食", 6, "清淡", "dish", 2, 0),
        food("兰州拉面", "面食", 6, "外卖", "brand", 2, 2),
        food("麻辣香锅", "火锅烧烤", 4, "辣,外卖", "dish", 3, 3),
        food("沙县小吃", "快餐便当", 7, "外卖", "brand", 1, 0),
        food("桂林米粉", "粉类", 6, "清淡,快餐", "dish", 1, 1),
        food("黄焖鸡米饭", "米饭", 6, "外卖", "brand", 2, 2),
        food("轻食沙拉", "轻食沙拉", 3, "减脂", "dish", 2, 0),
        food("奶茶", "甜品饮品", 14, "甜品", "dish", 1, 0),
        food("煎饼果子", "快餐便当", 1, "快餐", "brand", 1, 0),
        food("饺子", "米饭", 6, "外卖", "dish", 2, 0),
    )

    val names: Set<String> = STARTER.map { it.name }.toSet()

    fun starters(): List<Food> = STARTER

    /** 导入前按名字过滤已存在，幂等 */
    fun filterNew(existingNames: Set<String>): List<Food> =
        STARTER.filter { it.name !in existingNames }
}
