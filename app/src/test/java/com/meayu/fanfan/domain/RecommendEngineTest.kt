package com.meayu.fanfan.domain

import com.meayu.fanfan.data.room.Food
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RecommendEngineTest {

    private val now = 1_760_000_000_000L
    private val day = EngineConstants.DAY_MILLIS

    private fun food(
        id: Long,
        name: String = "食物$id",
        category: String = "米饭",
        mealTypes: Int = MealBits.NONE,
        spicy: Int = 0,
        priceLevel: Int = 1,
        tags: String = "",
        favorite: Boolean = false,
        blocked: Boolean = false,
        lastEatenAt: Long? = null,
    ) = Food(
        id = id,
        name = name,
        category = category,
        mealTypes = mealTypes,
        tags = tags,
        kind = FoodKind.DISH,
        priceLevel = priceLevel,
        spicy = spicy,
        seedKey = null,
        isCustom = true,
        isFavorite = favorite,
        isBlocked = blocked,
        lastEatenAt = lastEatenAt,
        eatenCount = 0,
        createdAt = 0L,
    )

    private fun engine(seed: Int = 42) = RecommendEngine(Random(seed))

    private fun hit(outcome: RecommendOutcome): RecommendResult {
        assertTrue("期望命中，实际 $outcome", outcome is RecommendOutcome.Hit)
        return (outcome as RecommendOutcome.Hit).result
    }

    @Test
    fun `餐次不匹配被过滤掉`() {
        val pool = listOf(food(1, mealTypes = MealBits.BREAKFAST))
        val outcome = engine().recommend(
            pool = pool, latestRating = emptyMap(), latestRatingAt = emptyMap(),
            mealBit = MealBits.DINNER, filters = FilterSelection(), prefs = RecommendPrefs(),
            shown = emptySet(), now = now,
        )
        assertTrue(outcome is RecommendOutcome.EmptyPool)
    }

    @Test
    fun `不限餐次的条目在任何餐次都能出`() {
        val pool = listOf(food(1, mealTypes = MealBits.NONE))
        val result = hit(
            engine().recommend(
                pool, emptyMap(), emptyMap(), MealBits.LATE_NIGHT,
                FilterSelection(), RecommendPrefs(), emptySet(), now,
            ),
        )
        assertEquals(1L, result.food.id)
    }

    @Test
    fun `辣度与预算上限生效`() {
        val pool = listOf(food(1, spicy = 3, priceLevel = 3))
        val outcome = engine().recommend(
            pool, emptyMap(), emptyMap(), MealBits.LUNCH, FilterSelection(),
            RecommendPrefs(maxSpicy = 1, maxPrice = 2), emptySet(), now,
        )
        assertTrue(outcome is RecommendOutcome.EmptyPool)
    }

    @Test
    fun `忌口命中名称或标签都排除`() {
        val pool = listOf(
            food(1, name = "香菜牛肉面", tags = "辣"),
            food(2, name = "番茄鸡蛋面", tags = "香菜"),
            food(3, name = "番茄牛腩饭", tags = "清淡"),
        )
        val result = hit(
            engine().recommend(
                pool, emptyMap(), emptyMap(), MealBits.LUNCH, FilterSelection(),
                RecommendPrefs(tabooWords = listOf("香菜")), emptySet(), now,
            ),
        )
        assertEquals(3L, result.food.id)
    }

    @Test
    fun `忌口做全角与空格归一化`() {
        val pool = listOf(
            food(1, name = "香 菜 面"),
            food(2, name = "番茄面"),
        )
        val result = hit(
            engine().recommend(
                pool, emptyMap(), emptyMap(), MealBits.LUNCH, FilterSelection(),
                RecommendPrefs(tabooWords = listOf("香菜")), emptySet(), now,
            ),
        )
        assertEquals(2L, result.food.id)
    }

    @Test
    fun `不想再吃在 30 天内被软排除`() {
        val pool = listOf(food(1, lastEatenAt = now - 10 * day), food(2, lastEatenAt = now - 40 * day))
        val ratings = mapOf(1L to RatingValue.NEVER, 2L to RatingValue.SOSO)
        val ratedAt = mapOf(1L to now - 10 * day, 2L to now - 40 * day)
        val result = hit(
            engine().recommend(
                pool, ratings, ratedAt, MealBits.LUNCH, FilterSelection(),
                RecommendPrefs(avoidRepeatDays = 0), emptySet(), now,
            ),
        )
        assertEquals(2L, result.food.id)
    }

    @Test
    fun `软排除过期后重新可推`() {
        val pool = listOf(food(1, lastEatenAt = now - 40 * day))
        val ratings = mapOf(1L to RatingValue.NEVER)
        val ratedAt = mapOf(1L to now - 40 * day)
        val result = hit(
            engine().recommend(
                pool, ratings, ratedAt, MealBits.LUNCH, FilterSelection(),
                RecommendPrefs(avoidRepeatDays = 0), emptySet(), now,
            ),
        )
        assertEquals(1L, result.food.id)
    }

    @Test
    fun `软排除把池子清空时返回 AllSoftExcluded`() {
        val pool = listOf(food(1, lastEatenAt = now - day))
        val outcome = engine().recommend(
            pool, mapOf(1L to RatingValue.NEVER), mapOf(1L to now - day),
            MealBits.LUNCH, FilterSelection(), RecommendPrefs(avoidRepeatDays = 0), emptySet(), now,
        )
        assertEquals(RecommendOutcome.AllSoftExcluded, outcome)
    }

    @Test
    fun `防重复生效且池子枯竭时回退并标记`() {
        val pool = listOf(food(1, lastEatenAt = now - 2 * day))
        val fresh = engine().recommend(
            pool, emptyMap(), emptyMap(), MealBits.LUNCH, FilterSelection(),
            RecommendPrefs(avoidRepeatDays = 3), emptySet(), now,
        )
        val fallback = hit(fresh)
        assertEquals(1L, fallback.food.id)
        assertTrue("池子枯竭应标记 fallbackRepeat", fallback.fallbackRepeat)
        assertEquals(ReasonId.FALLBACK_REPEAT, fallback.reason)
    }

    @Test
    fun `N 天之外不算重复`() {
        val pool = listOf(food(1, lastEatenAt = now - 10 * day))
        val result = hit(
            engine().recommend(
                pool, emptyMap(), emptyMap(), MealBits.LUNCH, FilterSelection(),
                RecommendPrefs(avoidRepeatDays = 3), emptySet(), now,
            ),
        )
        assertEquals(false, result.fallbackRepeat)
    }

    @Test
    fun `本轮展示过的不会再出现`() {
        val pool = listOf(food(1), food(2))
        val result = hit(
            engine().recommend(
                pool, emptyMap(), emptyMap(), MealBits.LUNCH, FilterSelection(),
                RecommendPrefs(avoidRepeatDays = 0), shown = setOf(1L), now = now,
            ),
        )
        assertEquals(2L, result.food.id)
    }

    @Test
    fun `本轮全展示过则回退并标记 exhaustedRound`() {
        val pool = listOf(food(1), food(2))
        val result = hit(
            engine().recommend(
                pool, emptyMap(), emptyMap(), MealBits.LUNCH, FilterSelection(),
                RecommendPrefs(avoidRepeatDays = 0), shown = setOf(1L, 2L), now = now,
            ),
        )
        assertTrue(result.exhaustedRound)
        assertTrue(result.food.id in setOf(1L, 2L))
    }

    @Test
    fun `收藏后验先验更高且保留随机探索不全中`() {
        val pool = listOf(food(1, favorite = true), food(2), food(3), food(4))
        val engine = RecommendEngine(Random(7))
        val counts = mutableMapOf<Long, Int>()
        repeat(2000) {
            val result = hit(
                engine.recommend(
                    pool, emptyMap(), emptyMap(), MealBits.LUNCH, FilterSelection(),
                    RecommendPrefs(avoidRepeatDays = 0), emptySet(), now,
                ),
            )
            counts.merge(result.food.id, 1, Int::plus)
        }
        val favoriteHits = counts[1L] ?: 0
        // Thompson Sampling：收藏 α 先验更高，采样分与轮盘赌让它比单道普通菜更常中，但不是 100% 独占。
        assertTrue("收藏命中 $favoriteHits / 2000，应显著多于任一普通菜", favoriteHits > (counts[2L] ?: 0) * 1.2)
        assertTrue("轮盘赌抽样必须保留探索，收藏不能独吞全部抽取", favoriteHits < 1500)
        assertTrue("普通菜仍应有机会被探索抽中", (counts[2L] ?: 0) > 100)
    }

    @Test
    fun `同轮连续抽取不重复`() {
        val pool = (1L..5L).map { food(it) }
        val engine = engine()
        val shown = mutableSetOf<Long>()
        repeat(5) {
            val result = hit(
                engine.recommend(
                    pool, emptyMap(), emptyMap(), MealBits.LUNCH, FilterSelection(),
                    RecommendPrefs(avoidRepeatDays = 0), shown, now,
                ),
            )
            assertTrue("重复抽到 ${result.food.id}", shown.add(result.food.id))
        }
    }

    @Test
    fun `理由优先级 收藏高于久未吃`() {
        val pool = listOf(food(1, favorite = true, lastEatenAt = now - 60 * day))
        val result = hit(
            engine().recommend(
                pool, emptyMap(), emptyMap(), MealBits.LUNCH, FilterSelection(),
                RecommendPrefs(avoidRepeatDays = 0), emptySet(), now,
            ),
        )
        assertEquals(ReasonId.FAVORITE, result.reason)
    }

    @Test
    fun `从没吃过给 NEVER_EATEN 而不是 LONG_UNSEEN`() {
        val pool = listOf(food(1, lastEatenAt = null))
        val result = hit(
            engine().recommend(
                pool, emptyMap(), emptyMap(), MealBits.LUNCH, FilterSelection(),
                RecommendPrefs(avoidRepeatDays = 0), emptySet(), now,
            ),
        )
        assertEquals(ReasonId.NEVER_EATEN, result.reason)
    }

    @Test
    fun `清淡筛选把辣度上限压到 0`() {
        val pool = listOf(food(1, spicy = 2), food(2, spicy = 0, tags = "清淡"))
        val result = hit(
            engine().recommend(
                pool, emptyMap(), emptyMap(), MealBits.LUNCH,
                FilterSelection(light = true), RecommendPrefs(maxSpicy = 3), emptySet(), now,
            ),
        )
        assertEquals(2L, result.food.id)
    }

    @Test
    fun `便宜点筛选只留便宜档`() {
        val pool = listOf(food(1, priceLevel = 2), food(2, priceLevel = 1))
        val result = hit(
            engine().recommend(
                pool, emptyMap(), emptyMap(), MealBits.LUNCH,
                FilterSelection(cheap = true), RecommendPrefs(maxPrice = 3), emptySet(), now,
            ),
        )
        assertEquals(2L, result.food.id)
    }

    @Test
    fun `筛选命中因子为1点5未命中为1`() {
        val f = food(1, category = "米饭", tags = "清淡")
        val e = engine()
        val hitFactor = e.scoreFactorOf(f, FilterSelection(light = true), emptySet(), emptyMap(), now)
        val missFactor = e.scoreFactorOf(f, FilterSelection(), emptySet(), emptyMap(), now)
        assertEquals(EngineConstants.TS_FILTER_SCORE_FACTOR, hitFactor, 0.001)
        assertEquals(1.0, missFactor, 0.001)
    }

    @Test
    fun `本轮已出过的分类因子为0点5`() {
        val f = food(1, category = "米饭")
        val e = engine()
        val wPlain = e.scoreFactorOf(f, FilterSelection(), emptySet(), emptyMap(), now)
        val wShown = e.scoreFactorOf(f, FilterSelection(), setOf("米饭"), emptyMap(), now)
        assertEquals(wPlain * 0.5, wShown, 0.001)
    }

    @Test
    fun `最近2天吃过的分类因子为0点7超过2天为1且不叠乘`() {
        val f = food(1, category = "米饭", tags = "清淡")
        val e = engine()
        val wRecent = e.scoreFactorOf(f, FilterSelection(), emptySet(), mapOf("米饭" to now - 1 * day), now)
        val wOld = e.scoreFactorOf(f, FilterSelection(), emptySet(), mapOf("米饭" to now - 3 * day), now)
        assertEquals(0.7, wRecent, 0.001)
        assertEquals(1.0, wOld, 0.001)
        // 本轮出过 + 近 2 天吃过只取更狠的 0.5，不再乘 0.7；筛选因子 1.5 与分类因子正常相乘
        val wBoth = e.scoreFactorOf(
            f, FilterSelection(light = true), setOf("米饭"), mapOf("米饭" to now - 1 * day), now,
        )
        assertEquals(EngineConstants.TS_FILTER_SCORE_FACTOR * 0.5, wBoth, 0.001)
    }

    @Test
    fun `忌口写分类名也能挡住该分类`() {
        val pool = listOf(food(1, category = "面食"), food(2, category = "米饭"))
        val result = hit(
            engine().recommend(
                pool, emptyMap(), emptyMap(), MealBits.LUNCH, FilterSelection(),
                RecommendPrefs(tabooWords = listOf("面食")), emptySet(), now,
            ),
        )
        assertEquals(2L, result.food.id)
    }

    @Test
    fun `分类多样性不把小池子砍光`() {
        // 池子里只有米饭：本轮已出过米饭，权重减半但仍能出，不会空池。
        val pool = listOf(food(1, category = "米饭", lastEatenAt = now))
        val result = hit(
            engine().recommend(
                pool, emptyMap(), emptyMap(), MealBits.LUNCH, FilterSelection(),
                RecommendPrefs(), setOf(1L), now, categoryLastEaten = mapOf("米饭" to now),
            ),
        )
        assertEquals(1L, result.food.id)
    }

    @Test
    fun `能吃辣是硬过滤不再只加权`() {
        // 理由优先级里“从没吃过”排在“筛选命中”前面，所以这里的食物必须已吃过，
        // 否则理由会是 NEVER_EATEN 而不是 FILTER_HIT——上一版测试就是这么错的。
        val pool = listOf(food(1, spicy = 0, lastEatenAt = now), food(2, spicy = 2, lastEatenAt = now))
        val result = hit(
            engine().recommend(
                pool, emptyMap(), emptyMap(), MealBits.LUNCH,
                FilterSelection(spicy = true), RecommendPrefs(maxSpicy = 3), emptySet(), now,
            ),
        )
        assertEquals(2L, result.food.id)
        assertEquals(ReasonId.FILTER_HIT, result.reason)
    }

    @Test
    fun `设置辣度上限是不辣时能吃辣仍能放宽到中辣`() {
        val pool = listOf(food(1, spicy = 2))
        val result = hit(
            engine().recommend(
                pool, emptyMap(), emptyMap(), MealBits.LUNCH,
                FilterSelection(spicy = true), RecommendPrefs(maxSpicy = 0), emptySet(), now,
            ),
        )
        assertEquals(1L, result.food.id)
    }

    @Test
    fun `便宜点筛选命中时理由是筛选原因`() {
        val pool = listOf(food(1, priceLevel = 1, lastEatenAt = now))
        val result = hit(
            engine().recommend(
                pool, emptyMap(), emptyMap(), MealBits.LUNCH,
                FilterSelection(cheap = true), RecommendPrefs(maxPrice = 3), emptySet(), now,
            ),
        )
        assertEquals(ReasonId.FILTER_HIT, result.reason)
    }

    @Test
    fun `随便清空其它筛选`() {
        val normalized = FilterSelection(light = true, spicy = true, cheap = true, any = true).normalized()
        assertEquals(FilterSelection(any = true), normalized)
    }

    @Test
    fun `清淡与能吃辣同时传入时清淡优先`() {
        val normalized = FilterSelection(light = true, spicy = true).normalized()
        assertTrue(normalized.light)
        assertEquals(false, normalized.spicy)
    }

    @Test
    fun `能吃辣是硬过滤时不辣的菜完全不出`() {
        // 0.9.5 起能吃辣是硬过滤，旧的“加权但不排除”测试已失效，改成硬过滤断言。
        val pool = listOf(food(1, spicy = 3), food(2, spicy = 0), food(3, spicy = 0))
        val engine = RecommendEngine(Random(11))
        val counts = mutableMapOf<Long, Int>()
        repeat(900) {
            val result = hit(
                engine.recommend(
                    pool, emptyMap(), emptyMap(), MealBits.LUNCH,
                    FilterSelection(spicy = true), RecommendPrefs(), emptySet(), now,
                ),
            )
            counts.merge(result.food.id, 1, Int::plus)
        }
        assertEquals(900, counts[1L])
        assertEquals(0, counts[2L] ?: 0)
        assertEquals(0, counts[3L] ?: 0)
    }

    @Test
    fun `封印的食物永远不出`() {
        val pool = listOf(food(1, blocked = true))
        val outcome = engine().recommend(
            pool, emptyMap(), emptyMap(), MealBits.LUNCH, FilterSelection(),
            RecommendPrefs(), emptySet(), now,
        )
        assertTrue(outcome is RecommendOutcome.EmptyPool)
    }

    @Test
    fun `空池直接返回 EmptyPool`() {
        val outcome = engine().recommend(
            emptyList(), emptyMap(), emptyMap(), MealBits.LUNCH, FilterSelection(),
            RecommendPrefs(), emptySet(), now,
        )
        assertTrue(outcome is RecommendOutcome.EmptyPool)
    }
}

class ReviewFixEngineTest {

    private val now = 1_760_000_000_000L

    private fun food(id: Long, mealTypes: Int = MealBits.NONE, tags: String = "") = Food(
        id = id, name = "食物$id", category = "米饭", mealTypes = mealTypes, tags = tags,
        kind = FoodKind.DISH, priceLevel = 1, spicy = 0, seedKey = null, isCustom = true,
        isFavorite = false, isBlocked = false, lastEatenAt = null, eatenCount = 0, createdAt = 0L,
    )

    @Test
    fun `选不限时带餐次的食物也能出而不是只留不限`() {
        val pool = listOf(food(1, mealTypes = MealBits.LUNCH))
        val outcome = RecommendEngine(Random(1)).recommend(
            pool, emptyMap(), emptyMap(), MealBits.NONE,
            FilterSelection(), RecommendPrefs(), emptySet(), now,
        )
        assertTrue(outcome is RecommendOutcome.Hit)
    }

    @Test
    fun `随便算无筛选`() {
        assertTrue(FilterSelection(any = true).isEmpty)
        assertTrue(FilterSelection(light = true, any = true).isEmpty)
    }

    @Test
    fun `忌口词是单个竖线时不排除全库`() {
        val pool = listOf(food(1, mealTypes = MealBits.LUNCH))
        val outcome = RecommendEngine(Random(1)).recommend(
            pool, emptyMap(), emptyMap(), MealBits.LUNCH,
            FilterSelection(), RecommendPrefs(tabooWords = listOf("|")), emptySet(), now,
        )
        assertTrue(outcome is RecommendOutcome.Hit)
    }

    @Test
    fun `筛选命中理由按实际筛选出文案`() {
        val random = Random(1)
        assertEquals("这个够辣，正合我意", Copy.reason(ReasonId.FILTER_HIT, null, random, FilterSelection(spicy = true)))
        assertEquals("今天我想吃清淡一点", Copy.reason(ReasonId.FILTER_HIT, null, random, FilterSelection(light = true)))
        assertEquals("预算友好，稳", Copy.reason(ReasonId.FILTER_HIT, null, random, FilterSelection(cheap = true)))
    }

    @Test
    fun `防重复回退理由不重复两遍`() {
        val result = RecommendResult(food = food(1), reason = ReasonId.FALLBACK_REPEAT, fallbackRepeat = true)
        assertEquals("我最近吃的都在这了，轮换一下", Copy.displayReason(result, null, Random(1)))
        val fav = RecommendResult(food = food(1), reason = ReasonId.FAVORITE, fallbackRepeat = true)
        val favText = Copy.displayReason(fav, null, Random(1))
        assertTrue(favText.startsWith("我最近吃的都在这了，轮换一下："))
        assertEquals(1, favText.split("我最近吃的都在这了").size - 1)
    }

    @Test
    fun `久未吃理由用实际天数而不是写死30天`() {
        val text = Copy.reason(ReasonId.LONG_UNSEEN, 90, Random(1))
        assertTrue(text.contains("90"))
        assertTrue(!text.contains("30 天没吃它了"))
    }
}
