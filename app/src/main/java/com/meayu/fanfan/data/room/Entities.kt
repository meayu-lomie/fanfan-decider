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
    /** 本地封面图片的绝对路径，存放在应用内部 covers/ 目录；为空时 UI 显示分类占位。 */
    val coverUri: String? = null,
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
    indices = [Index("foodId"), Index("eatenAt"), Index(value = ["foodId", "eatenAt", "id"], unique = false)],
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

/** 查询投影：每道菜最近一条已评价（rating != 0）记录及其评价时刻 COALESCE(ratedAt, eatenAt)，作软排除与理由锚点。 */
data class FoodRating(
    val foodId: Long,
    val rating: Int,
    /** COALESCE(ratedAt, eatenAt)：老数据没有 ratedAt 时退回吃饭时间 */
    val ratedAt: Long?,
)

/**
 * 小厨房的会做菜（0.9.7 起，单机双人档案的第一批）：
 * 与 foods 分开建表——食物库是“想吃啥”的候选池（含外卖/食堂/店），
 * 小厨房是“我们会做”的手艺清单，食材和做法是它存在的理由。
 * chef 只认 me/partner/both，非法值由调用方归一化为 both（见 domain/Kitchen.kt）。
 * ingredients / steps 按行存（\n 分隔），UI 按行展示和编辑，不另建子表。
 * lastCookedAt / cookedCount 由“就做这个”维护，第一批不另建做饭记录表。
 */
@Entity(
    tableName = "kitchen_dishes",
    indices = [Index("name"), Index("chef")],
)
data class KitchenDish(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** me=我会 / partner=对象会 / both=两个都会 */
    val chef: String = "both",
    /** 1=简单 2=适中 3=有点难 */
    val difficulty: Int = 1,
    /** 分钟，0=未填 */
    val minutes: Int = 0,
    /** 按行：每行一种食材 */
    val ingredients: String = "",
    /** 按行：每行一步 */
    val steps: String = "",
    /** 从食物库一键加入时留的食物 id，食物删了也不影响这道菜（不设外键、不级联） */
    val sourceFoodId: Long? = null,
    val lastCookedAt: Long? = null,
    val cookedCount: Int = 0,
    val createdAt: Long,
)
