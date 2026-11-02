package com.meayu.fanfan.domain

import com.meayu.fanfan.data.room.Food
import java.text.Normalizer
import kotlin.random.Random

/** 快捷筛选 chips，见 docs/04 §3。 */
data class FilterSelection(
    val light: Boolean = false,
    val spicy: Boolean = false,
    val cheap: Boolean = false,
    val any: Boolean = false,
) {
    /**
     * 归一化：随便清空其余；清淡与能吃辣互斥（清淡优先）。
     * UI 层也应该拦住，这里再兜一层，避免调用方传进来矛盾组合。
     */
    fun normalized(): FilterSelection = when {
        any -> FilterSelection(any = true)
        light && spicy -> copy(spicy = false)
        else -> this
    }

    val isEmpty: Boolean get() = !light && !spicy && !cheap && !any
}

/** 推荐需要的偏好快照，来自 DataStore。 */
data class RecommendPrefs(
    val maxSpicy: Int = 3,
    val maxPrice: Int = 3,
    val avoidRepeatDays: Int = 3,
    val tabooWords: List<String> = emptyList(),
)

/** 理由因子，文案见 docs/04 §5.2。 */
enum class ReasonId {
    FAVORITE,
    LAST_GOOD,
    NEVER_EATEN,
    LONG_UNSEEN,
    FILTER_HIT,
    FALLBACK_REPEAT,
    EXHAUSTED_ROUND,
    RANDOM,
}

data class RecommendResult(
    val food: Food,
    val reason: ReasonId,
    /** 防重复池枯竭，放宽了 N 天限制 */
    val fallbackRepeat: Boolean = false,
    /** 本轮都展示过了，放宽了去重 */
    val exhaustedRound: Boolean = false,
)

/** 引擎的三态输出：命中 / 硬过滤为空 / 软排除后为空（三者对应不同空状态文案）。 */
sealed interface RecommendOutcome {
    data class Hit(val result: RecommendResult) : RecommendOutcome
    data object EmptyPool : RecommendOutcome
    data object AllSoftExcluded : RecommendOutcome
}

/**
 * 推荐引擎：纯函数，随机源外部注入，不碰 DB / Context / 系统时钟。
 * 算法与常量见 docs/02 §5、docs/04 §2。
 */
class RecommendEngine(private val random: Random = Random.Default) {

    fun recommend(
        pool: List<Food>,
        latestRating: Map<Long, Int>,
        latestRatingAt: Map<Long, Long>,
        mealBit: Int,
        filters: FilterSelection,
        prefs: RecommendPrefs,
        shown: Set<Long>,
        now: Long,
    ): RecommendOutcome {
        val f = filters.normalized()
        val effectiveSpicy = if (f.light) SpicyLevel.NONE else prefs.maxSpicy
        val effectivePrice = if (f.cheap) PriceLevel.CHEAP else prefs.maxPrice
        val repeatSince = now - prefs.avoidRepeatDays.toLong() * EngineConstants.DAY_MILLIS
        val softSince = now - EngineConstants.SOFT_EXCLUDE_DAYS.toLong() * EngineConstants.DAY_MILLIS
        val taboo = prefs.tabooWords.map(::normalize).filter { it.isNotEmpty() }

        // 1. 硬过滤
        val hard = pool.filter { food ->
            !food.isBlocked &&
                (food.mealTypes == MealBits.NONE || (food.mealTypes and mealBit) != 0) &&
                food.spicy <= effectiveSpicy &&
                food.priceLevel <= effectivePrice &&
                !hitsTaboo(food, taboo)
        }
        if (hard.isEmpty()) return RecommendOutcome.EmptyPool

        // 2. 软排除：最近一条评价=不想再吃，且评价时刻在 30 天内
        val soft = hard.filter { food ->
            val rating = latestRating[food.id]
            if (rating != RatingValue.NEVER) {
                true
            } else {
                val ratedAt = latestRatingAt[food.id] ?: 0L
                ratedAt <= softSince
            }
        }
        if (soft.isEmpty()) return RecommendOutcome.AllSoftExcluded

        // 3. 防重复，池子枯竭则回退
        val fresh = if (prefs.avoidRepeatDays <= 0) {
            soft
        } else {
            soft.filter { it.lastEatenAt == null || it.lastEatenAt < repeatSince }
        }
        val fallbackRepeat = fresh.isEmpty()
        val repeatPool = if (fallbackRepeat) soft else fresh

        // 4. 本轮去重，全展示过则回退
        val unseen = repeatPool.filter { it.id !in shown }
        val exhaustedRound = unseen.isEmpty()
        val finalPool = if (exhaustedRound) repeatPool else unseen

        // 5. 权重 + 轮盘赌
        val weights = finalPool.map { weightOf(it, latestRating, f, now) }
        val total = weights.sum()
        if (total <= 0.0) return RecommendOutcome.EmptyPool

        var roll = random.nextDouble() * total
        var picked = finalPool.last()
        for (i in weights.indices) {
            roll -= weights[i]
            if (roll <= 0.0) {
                picked = finalPool[i]
                break
            }
        }

        return RecommendOutcome.Hit(
            RecommendResult(
                food = picked,
                reason = reasonOf(picked, latestRating, f, fallbackRepeat, exhaustedRound, now),
                fallbackRepeat = fallbackRepeat,
                exhaustedRound = exhaustedRound,
            ),
        )
    }

    private fun weightOf(
        food: Food,
        latestRating: Map<Long, Int>,
        filters: FilterSelection,
        now: Long,
    ): Double {
        var w = EngineConstants.BASE_WEIGHT
        if (food.isFavorite) w += EngineConstants.W_FAVORITE
        if (latestRating[food.id] == RatingValue.GOOD) w += EngineConstants.W_LAST_RATING_GOOD
        if (isLongUnseen(food, now)) w += EngineConstants.W_LONG_UNSEEN
        if (hitsFilterBonus(food, filters)) w += EngineConstants.W_FILTER_BONUS
        return w
    }

    private fun reasonOf(
        food: Food,
        latestRating: Map<Long, Int>,
        filters: FilterSelection,
        fallbackRepeat: Boolean,
        exhaustedRound: Boolean,
        now: Long,
    ): ReasonId = when {
        food.isFavorite -> ReasonId.FAVORITE
        latestRating[food.id] == RatingValue.GOOD -> ReasonId.LAST_GOOD
        // 从没吃过必须先判：lastEatenAt 为空同时也满足"久未吃"
        food.lastEatenAt == null -> ReasonId.NEVER_EATEN
        isLongUnseen(food, now) -> ReasonId.LONG_UNSEEN
        hitsFilterBonus(food, filters) -> ReasonId.FILTER_HIT
        fallbackRepeat -> ReasonId.FALLBACK_REPEAT
        exhaustedRound -> ReasonId.EXHAUSTED_ROUND
        else -> ReasonId.RANDOM
    }

    private fun isLongUnseen(food: Food, now: Long): Boolean {
        val last = food.lastEatenAt ?: return true
        return now - last >= EngineConstants.LONG_UNSEEN_DAYS.toLong() * EngineConstants.DAY_MILLIS
    }

    private fun hitsFilterBonus(food: Food, filters: FilterSelection): Boolean =
        (filters.light && food.tags.split(',').any { it.trim() == "清淡" }) ||
            (filters.spicy && food.spicy >= SpicyLevel.MEDIUM)

    private fun hitsTaboo(food: Food, taboo: List<String>): Boolean {
        if (taboo.isEmpty()) return false
        val haystack = normalize(food.name) + "|" + normalize(food.tags)
        return taboo.any { haystack.contains(it) }
    }

    private fun normalize(raw: String): String =
        Normalizer.normalize(raw, Normalizer.Form.NFKC)
            .replace(WHITESPACE, "")
            .lowercase()

    private companion object {
        val WHITESPACE = Regex("\\s+")
    }
}

/** 距离上次吃过了多少天，用于理由文案里的 {N}。 */
fun daysSince(lastEatenAt: Long?, now: Long): Int? {
    if (lastEatenAt == null) return null
    val diff = now - lastEatenAt
    if (diff <= 0) return 0
    return (diff / EngineConstants.DAY_MILLIS).toInt().coerceAtLeast(1)
}
