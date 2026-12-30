package com.meayu.fanfan.ui.foods

/**
 * 食物库展现形式（1.3.4）：索引卡列表 / 两列网格（宽屏自适应多列）。
 * 存本机偏好键 foodsViewMode，不进备份；读到不认识的值一律回落列表。
 */
enum class FoodsViewMode(val id: String) {
    LIST("list"),
    GRID("grid");

    fun toggled(): FoodsViewMode = if (this == LIST) GRID else LIST

    companion object {
        fun fromId(id: String?): FoodsViewMode = entries.firstOrNull { it.id == id } ?: LIST
    }
}
