package com.meayu.fanfan.domain

import com.meayu.fanfan.data.room.EatRecord
import com.meayu.fanfan.data.room.Food

/**
 * P1-plus: 从 HomeViewModel 拆出的推荐用例，可独立单测。
 * 只吃纯数据，不碰 DB/Context/时钟，随机外部注入保持纯函数约束。
 */
class RecommendUseCase(private val engine: RecommendEngine = RecommendEngine()) {

    fun decide(
        pool: List<Food>,
        records: List<EatRecord>,
        mealBit: Int,
        filters: FilterSelection,
        prefs: RecommendPrefs,
        shown: Set<Long>,
        now: Long,
        latestRating: Map<Long, Int>,
        latestRatingAt: Map<Long, Long>,
    ): RecommendOutcome {
        val categoryLastEaten = computeCategoryLastEaten(records, pool.associateBy { it.id })
        val posteriors = computeRatingPosteriors(records, now)
        return engine.recommend(
            pool = pool,
            latestRating = latestRating,
            latestRatingAt = latestRatingAt,
            mealBit = mealBit,
            filters = filters,
            prefs = prefs,
            shown = shown,
            now = now,
            categoryLastEaten = categoryLastEaten,
            posteriors = posteriors,
        )
    }
}
