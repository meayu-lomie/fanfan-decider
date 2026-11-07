package com.meayu.fanfan.domain

import com.meayu.fanfan.data.room.EatRecord
import com.meayu.fanfan.data.room.Food
import kotlin.math.pow
import java.text.Normalizer
import kotlin.random.Random

// ---------- 忌口归一共用（引擎与小厨房同口径） ----------

/** 归一化一个忌口词：NFKC + 去全部空白 + 小写，与 haystack 归一致。调用方须先 split 分隔符并去空白。 */
fun normalizeTaboo(raw: String): String =
    Normalizer.normalize(raw, Normalizer.Form.NFKC)
        .replace(TABOO_WHITESPACE, "")
        .lowercase()

private val TABOO_WHITESPACE = Regex("\\s+")

/** 忌口是否命中 haystack：长度（归一后）≥3 子串，≤2 词界（段首/段尾/分隔符边界）。 */
fun tabooHits(taboo: String, haystack: String): Boolean {
    if (taboo.isEmpty()) return false
    return if (taboo.length >= 3) {
        haystack.contains(taboo)
    } else if (taboo.length == 1) {
        // 单字：仅当单字本身是某个段（分隔符切分后整词）时命中，不在长词内部子串命中。
        val parts = haystack.split(*TABOO_DELIMITERS.toCharArray())
        parts.any { it == taboo }
    } else {
        // 双字：判 taboo 作为某段的前缀或整段（"葱花"命中"葱花饼"但不命中"香葱花"? 语义按段首）。
        val parts = haystack.split(*TABOO_DELIMITERS.toCharArray())
        parts.any { it.startsWith(taboo) || it == taboo || it.endsWith(taboo) }
    }
}

    private val TABOO_DELIMITERS = listOf(',', '，', '、', ' ', '|')

/** 把原始忌口字符串拆成归一化词（含去空白、去空词、过滤非法 |%）。 */
fun parseTabooWords(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    return raw.split(',', '，', '、')
        .map { normalizeTaboo(it) }
        .filter { it.isNotEmpty() && !it.contains('|') && !it.contains('%') }
}

/** tags 规范化工具：统一英文逗号、去空白、去空段。 */
fun normalizeTags(raw: String): List<String> =
    raw.split(',', '，', '、').map { it.trim() }.filter { it.isNotEmpty() }.distinct()

fun joinTags(tags: List<String>): String = tags.joinToString(",")

/** tags 是否命中「清淡」：子串命中（与忌口同口径，不再要求整段相等）。 */
fun tagsHitsLight(tagsRaw: String): Boolean =
    normalizeTags(tagsRaw).any { normalizeTaboo(it).contains(normalizeTaboo("清淡")) }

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

    /** “随便”等于无筛选：它在 normalized() 里会清空其余项，所以这里只看归一化后的结果。 */
    val isEmpty: Boolean get() = normalized().let { !it.light && !it.spicy && !it.cheap }
}

/** 推荐需要的偏好快照，来自 DataStore。 */
data class RecommendPrefs(
    val maxSpicy: Int = 3,
    val maxPrice: Int = 3,
    val avoidRepeatDays: Int = EngineConstants.DEFAULT_AVOID_REPEAT_DAYS,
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

/** 空池细分：具体哪个硬条件把库清空了。 */
enum class EmptyCause {
    NO_FOOD,
    ALL_BLOCKED,
    TABOO_FULL_HIT,
    TABOO_OR_OTHER,
    SOFT_FULL_EXCLUDE,
    FILTER_FULL_EXCLUDE,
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
    data class EmptyPool(val cause: EmptyCause) : RecommendOutcome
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
        // 分类最近吃过的时间（分类 -> 最近一次 eatenAt），由调用方从历史记录算好；
        // 不传时只做本轮去重多样性，跨餐分类轮换不生效。小组件和首页都传。
        categoryLastEaten: Map<String, Long> = emptyMap(),
    ): RecommendOutcome {
        val f = filters.normalized()
        // 辣度上限的三档语义（0.9.5 起对齐）：
        // 清淡 = 压到不辣；能吃辣 = 至少放宽到中辣（设置里设了不辣也不再把这颗按钮钳死），
        // 且本身是硬过滤（见下面硬过滤的 spicy 条件），不再只是给辣菜加权；
        // 都不选 = 按设置里的上限来。
        val effectiveSpicy = when {
            f.light -> SpicyLevel.NONE
            f.spicy -> maxOf(prefs.maxSpicy, SpicyLevel.MEDIUM)
            else -> prefs.maxSpicy
        }
        val effectivePrice = if (f.cheap) PriceLevel.CHEAP else prefs.maxPrice
        // 备份导入可写到 365 天（UI 上限 14），引擎入口钳 0..365，防 repeatSince 溢出。
        val avoidDays = prefs.avoidRepeatDays.coerceIn(0, 365)
        val repeatSince = now - avoidDays.toLong() * EngineConstants.DAY_MILLIS
        val softSince = now - EngineConstants.SOFT_EXCLUDE_DAYS.toLong() * EngineConstants.DAY_MILLIS
        // 忌口含 | 会撞上 name|tags 拼接符，导致全库被误排除，所以过滤非法词。
        val taboo = prefs.tabooWords.map(::normalizeTaboo)
            .filter { it.isNotEmpty() && !it.contains("|") && !it.contains('%') }

        // 1. 硬过滤。mealBit == NONE（不限）时不按餐次过滤：不限是放宽，不是只留不限餐次的食物。
        val hard = pool.filter { food ->
            !food.isBlocked &&
                (mealBit == MealBits.NONE || food.mealTypes == MealBits.NONE || (food.mealTypes and mealBit) != 0) &&
                food.spicy <= effectiveSpicy &&
                (!f.spicy || food.spicy >= SpicyLevel.MEDIUM) &&
                food.priceLevel <= effectivePrice &&
                !hitsTaboo(food, taboo)
        }
        if (hard.isEmpty()) {
            return RecommendOutcome.EmptyPool(emptyCause(pool, prefs, taboo, f, mealBit, effectiveSpicy, effectivePrice))
        }

        // 2. 软排除：最近一条评价=不想再吃，且评价时刻在 30 天内（含恰好 30 天整，按文档 ≥ 口径排除）。
        // latestRatingAt 缺键时按 0L 处理：DAO 层已用 COALESCE(ratedAt, eatenAt) 兜底，正常链路不会缺键；
        // 直接调引擎且缺键时，0L 意味着“无法证明在 30 天内”，所以保留，不误杀。
        val soft = hard.filter { food ->
            val rating = latestRating[food.id]
            if (rating != RatingValue.NEVER) {
                true
            } else {
                val ratedAt = latestRatingAt[food.id] ?: 0L
                ratedAt < softSince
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

        // 5. 权重 + 轮盘赌。权重下限是 BASE_WEIGHT 1.0 且 finalPool 非空，所以 total 恒大于 0；
        // 下面这支是纯防御分支：万一将来权重规则改坏了，宁可明确报空池，也不要在空权重上轮盘赌。
        val shownCategories = pool.filter { it.id in shown }.map { it.category }.toSet()
        val weights = finalPool.map { weightOf(it, latestRating, latestRatingAt, f, now, shownCategories, categoryLastEaten) }
        val total = weights.sum()
        if (total <= 0.0) return RecommendOutcome.EmptyPool(EmptyCause.NO_FOOD)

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

    /**
     * 0.9.6 的打分（主流推荐的三段式：召回在上面硬过滤里，打分在这里，重排在多样性乘子时）：
     * - 好评加分随时间指数衰减，半衰期 30 天：刚说好吃是 +2，30 天后 +1，60 天后 +0.5，
     *   90 天后 +0.25，不再像以前那样三年前的好吃和上周的好吃一样重。
     *   评价时间缺失（0L）时按满分算：无法证明它旧，不误杀。
     * - 一般是小幅降权 -0.5：以前一般等于没评，用户点了等于白点。
     * - 多样性是乘子不是硬排除：本轮已经出过的分类 x0.5，最近 2 天内吃过的分类 x0.7，
     *   两者不同时叠乘，取更狠的本轮那档。被多样性压下去的菜仍有机会中，只是概率低了，
     *   池子小的时候不会因为分类把可选的菜全砍光。
     * - 下限 0.5：一般降权和多样性乘子叠加也不会把权重压到 0，轮盘赌总有解。
     * internal 而非 private：单测直接验权重，不用靠 100 次抽奖的统计断言。
     */
    internal fun weightOf(
        food: Food,
        latestRating: Map<Long, Int>,
        latestRatingAt: Map<Long, Long>,
        filters: FilterSelection,
        now: Long,
        shownCategories: Set<String> = emptySet(),
        categoryLastEaten: Map<String, Long> = emptyMap(),
    ): Double {
        var w = EngineConstants.BASE_WEIGHT
        if (food.isFavorite) w += EngineConstants.W_FAVORITE
        if (latestRating[food.id] == RatingValue.GOOD) {
            val ratedAt = latestRatingAt[food.id] ?: 0L
            val days = if (ratedAt <= 0L) 0.0 else (now - ratedAt).toDouble() / EngineConstants.DAY_MILLIS
            val decay = minOf(1.0, 0.5.pow(days / EngineConstants.GOOD_DECAY_HALF_LIFE_DAYS))
            w += EngineConstants.W_LAST_RATING_GOOD * decay
        }
        if (latestRating[food.id] == RatingValue.SOSO) w += EngineConstants.W_SOSO
        // 权重口径对齐（P1-3）：never-eaten 与久未吃共走一档探索加成，只加一次，不叠计。
        // 理由仍走 NEVER_EATEN 优先展示，权重与理由同源。
        if (food.lastEatenAt == null || isLongUnseen(food, now)) w += EngineConstants.W_LONG_UNSEEN
        if (hitsFilterBonus(food, filters)) w += EngineConstants.W_FILTER_BONUS
        w = maxOf(w, EngineConstants.MIN_WEIGHT)
        val recentAt = categoryLastEaten[food.category]
        val recent = recentAt != null && now - recentAt < EngineConstants.CATEGORY_RECENT_DAYS * EngineConstants.DAY_MILLIS
        w *= when {
            food.category in shownCategories -> EngineConstants.CATEGORY_SHOWN_FACTOR
            recent -> EngineConstants.CATEGORY_RECENT_FACTOR
            else -> 1.0
        }
        return maxOf(w, EngineConstants.MIN_WEIGHT * EngineConstants.CATEGORY_SHOWN_FACTOR)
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
        // 空值视为从未吃过，不再误判为久未吃（权重已单独处理 never-eaten）
        val last = food.lastEatenAt ?: return false
        return now - last >= EngineConstants.LONG_UNSEEN_DAYS.toLong() * EngineConstants.DAY_MILLIS
    }

    private fun hitsFilterBonus(food: Food, filters: FilterSelection): Boolean =
        (filters.light && tagsHitsLight(food.tags)) ||
            (filters.spicy && food.spicy >= SpicyLevel.MEDIUM) ||
            (filters.cheap && food.priceLevel <= PriceLevel.CHEAP)
    private fun hitsTaboo(food: Food, taboo: List<String>): Boolean {
        if (taboo.isEmpty()) return false
        val haystack = normalizeTaboo(food.name) + "|" + normalizeTaboo(food.tags) + "|" + normalizeTaboo(food.category)
        return taboo.any { tabooHits(it, haystack) }
    }
    private fun emptyCause(
        pool: List<Food>,
        prefs: RecommendPrefs,
        taboo: List<String>,
        f: FilterSelection,
        mealBit: Int,
        effectiveSpicy: Int,
        effectivePrice: Int,
    ): EmptyCause {
        val nonBlocked = pool.filter { !it.isBlocked }
        if (nonBlocked.isEmpty()) return if (pool.isEmpty()) EmptyCause.NO_FOOD else EmptyCause.ALL_BLOCKED
        // 忌口单独撞全库时，明确提示，而不是笼统「条件太苛刻」
        val withoutTaboo = nonBlocked.filter { food ->
            (mealBit == MealBits.NONE || food.mealTypes == MealBits.NONE || (food.mealTypes and mealBit) != 0) &&
                food.spicy <= effectiveSpicy &&
                (!f.spicy || food.spicy >= SpicyLevel.MEDIUM) &&
                food.priceLevel <= effectivePrice
        }
        if (taboo.isNotEmpty() && withoutTaboo.isNotEmpty() && withoutTaboo.all { hitsTaboo(it, taboo) }) {
            return EmptyCause.TABOO_FULL_HIT
        }
        return EmptyCause.TABOO_OR_OTHER
    }
}

//** 从历史记录算每个分类最近一次吃过的时间，供引擎做分类轮换；调用方（首页、小组件）共用。 */
fun computeCategoryLastEaten(records: List<EatRecord>, foodsById: Map<Long, Food>): Map<String, Long> {
    val out = mutableMapOf<String, Long>()
    for (record in records) {
        val category = foodsById[record.foodId]?.category ?: continue
        val prev = out[category]
        if (prev == null || record.eatenAt > prev) out[category] = record.eatenAt
    }
    return out
}

/** 距离上次吃过了多少天，用于理由文案里的 {N}。 */
fun daysSince(lastEatenAt: Long?, now: Long): Int? {
    if (lastEatenAt == null) return null
    val diff = now - lastEatenAt
    if (diff <= 0) return 0
    return (diff / EngineConstants.DAY_MILLIS).toInt().coerceAtLeast(1)
}
