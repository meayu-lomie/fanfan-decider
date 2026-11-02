package com.meayu.fanfan.domain

/**
 * 餐次位标志。权威定义见 docs/04-常量与文案ID.md §1.1。
 */
object MealBits {
    const val NONE = 0        // 不限
    const val BREAKFAST = 1   // 早
    const val LUNCH = 2       // 午
    const val DINNER = 4      // 晚
    const val LATE_NIGHT = 8  // 夜

    val ALL = listOf(BREAKFAST, LUNCH, DINNER, LATE_NIGHT)

    /** 种子 JSON 里的中文餐次 → 位值。 */
    fun fromLabel(label: String): Int = when (label) {
        "早" -> BREAKFAST
        "午" -> LUNCH
        "晚" -> DINNER
        "夜" -> LATE_NIGHT
        else -> NONE
    }

    fun ofLabels(labels: List<String>): Int = labels.fold(NONE) { acc, l -> acc or fromLabel(l) }
}

/**
 * 推荐引擎与全局阈值。权威值见 docs/04-常量与文案ID.md §2，改这里要同步文档。
 */
object EngineConstants {
    const val BASE_WEIGHT = 1.0
    const val W_FAVORITE = 3.0
    const val W_LAST_RATING_GOOD = 2.0
    const val W_LONG_UNSEEN = 2.0
    const val W_FILTER_BONUS = 1.0

    const val LONG_UNSEEN_DAYS = 30
    const val SOFT_EXCLUDE_DAYS = 30
    const val DEFAULT_AVOID_REPEAT_DAYS = 3
    const val TEAZE_AFTER_SWAPS = 5

    const val DAY_MILLIS = 86_400_000L
}

/** 评价取值，见 docs/04 §1.2。 */
object RatingValue {
    const val NONE = 0
    const val GOOD = 1
    const val SOSO = 2
    const val NEVER = 3
}

/** 价格档文案，见 docs/04 §1.4。 */
object PriceLevel {
    const val CHEAP = 1
    const val MEDIUM = 2
    const val EXPENSIVE = 3

    fun label(level: Int): String = when (level) {
        CHEAP -> "便宜"
        MEDIUM -> "适中"
        EXPENSIVE -> "贵"
        else -> "未知"
    }
}

/** 辣度文案，见 docs/04 §1.5。 */
object SpicyLevel {
    const val NONE = 0
    const val MILD = 1
    const val MEDIUM = 2
    const val HOT = 3

    fun label(level: Int): String = when (level) {
        NONE -> "不辣"
        MILD -> "微辣"
        MEDIUM -> "中辣"
        HOT -> "特辣"
        else -> "未知"
    }
}

/** 固定 8 类，见 docs/04 §1.3。 */
val CATEGORIES = listOf("米饭", "面食", "粉类", "火锅烧烤", "快餐便当", "轻食沙拉", "甜品饮品", "其他")

/** 受控标签词表（16 个），见 docs/04 §6 第 3 条。 */
val TAG_VOCABULARY = listOf(
    "清淡", "辣", "重口", "便宜", "外卖", "食堂", "早餐", "减脂",
    "汤", "面食", "粉", "快餐", "下饭", "甜品", "约会", "一人食",
)

/** 编辑页给的 8 个常用建议。 */
val TAG_SUGGESTIONS = listOf("清淡", "辣", "重口", "便宜", "外卖", "食堂", "早餐", "减脂")

/** 食物类型，见 docs/04 §1.6。 */
object FoodKind {
    const val DISH = "dish"
    const val BRAND = "brand"
}
