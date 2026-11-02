package com.meayu.fanfan.data.room

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 食物。字段与含义见 docs/02-技术设计.md §3.1。
 */
@Entity(
    tableName = "foods",
    indices = [Index("seedKey"), Index("category")],
)
data class Food(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    /** 位标志：早餐1|午餐2|晚餐4|夜宵8（0=不限） */
    val mealTypes: Int,
    /** CSV：清淡,辣,外卖 */
    val tags: String,
    /** dish=菜品 / brand=店 */
    val kind: String = "dish",
    /** 1=便宜 2=适中 3=贵 */
    val priceLevel: Int,
    /** 0-3 */
    val spicy: Int,
    /** 种子条目的稳定标识，自定义为 null */
    val seedKey: String? = null,
    val isCustom: Boolean = false,
    val isFavorite: Boolean = false,
    /** 永久封印 */
    val isBlocked: Boolean = false,
    /** 冗余自 eat_records，加速查询 */
    val lastEatenAt: Long? = null,
    val eatenCount: Int = 0,
    val createdAt: Long,
)

/**
 * 吃饭记录。唯一事实源；Food 上的 lastEatenAt/eatenCount 由它派生。
 */
@Entity(
    tableName = "eat_records",
    foreignKeys = [
        ForeignKey(
            entity = Food::class,
            parentColumns = ["id"],
            childColumns = ["foodId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("foodId"), Index("eatenAt")],
)
data class EatRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val foodId: Long,
    /** 单选位值 1/2/4/8 */
    val mealType: Int,
    val eatenAt: Long,
    /** 0=未评 1=好吃 2=一般 3=不想再吃 */
    val rating: Int,
    /** 最后一次评价/改评时间，软排除从它起算 */
    val ratedAt: Long? = null,
)

/** 查询投影：每道菜最近一条评价及其评价时刻（软排除的锚点）。 */
data class FoodRating(
    val foodId: Long,
    val rating: Int,
    /** COALESCE(ratedAt, eatenAt)：老数据没有 ratedAt 时退回吃饭时间 */
    val ratedAt: Long?,
)
