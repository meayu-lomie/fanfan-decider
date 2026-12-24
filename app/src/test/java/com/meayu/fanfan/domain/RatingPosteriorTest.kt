package com.meayu.fanfan.domain

import com.meayu.fanfan.data.room.EatRecord
import com.meayu.fanfan.data.room.Food
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** 时间折扣 Beta 后验与 Thompson Sampling 抽样的契约测试（对应 A 反馈修复 + 路线 D）。 */
class RatingPosteriorTest {

    private val now = 1_760_000_000_000L
    private val day = EngineConstants.DAY_MILLIS

    private fun record(
        foodId: Long,
        rating: Int,
        eatenAt: Long = now,
        ratedAt: Long? = eatenAt,
    ) = EatRecord(
        id = 0,
        foodId = foodId,
        mealType = MealBits.LUNCH,
        eatenAt = eatenAt,
        rating = rating,
        ratedAt = ratedAt,
    )

    private fun food(
        id: Long,
        lastEatenAt: Long? = null,
        favorite: Boolean = false,
    ) = Food(
        id = id, name = "食物$id", category = "米饭", mealTypes = MealBits.NONE, tags = "",
        kind = FoodKind.DISH, priceLevel = 1, spicy = 0, seedKey = null, isCustom = true,
        isFavorite = favorite, isBlocked = false, lastEatenAt = lastEatenAt,
        eatenCount = 0, createdAt = 0L,
    )

    private fun hit(outcome: RecommendOutcome): RecommendResult {
        assertTrue("期望命中，实际 $outcome", outcome is RecommendOutcome.Hit)
        return (outcome as RecommendOutcome.Hit).result
    }

    @Test
    fun `三种评价映射到对应的 alpha 与 beta 增量`() {
        val p = computeRatingPosteriors(
            listOf(
                record(1L, RatingValue.GOOD),
                record(2L, RatingValue.SOSO),
                record(3L, RatingValue.NEVER),
            ),
            now,
        )
        assertEquals(2.0, p.getValue(1L).alpha, 1e-9)
        assertEquals(1.0, p.getValue(1L).beta, 1e-9)
        assertEquals(2.0 / 3.0, p.getValue(1L).mean, 1e-9)

        assertEquals(1.3, p.getValue(2L).alpha, 1e-9)
        assertEquals(1.7, p.getValue(2L).beta, 1e-9)
        assertEquals(1.3 / 3.0, p.getValue(2L).mean, 1e-9)

        assertEquals(1.0, p.getValue(3L).alpha, 1e-9)
        assertEquals(3.0, p.getValue(3L).beta, 1e-9)
        assertEquals(0.25, p.getValue(3L).mean, 1e-9)
        // 中性先验（0.5）定位：好吃在上、一般在略偏下、不想再吃明显低
        assertTrue(p.getValue(1L).mean > 0.5)
        assertTrue(p.getValue(2L).mean < 0.5)
        assertTrue(p.getValue(3L).mean < p.getValue(2L).mean)
    }

    @Test
    fun `未评记录不进入后验也不稀释已有口碑`() {
        val base = computeRatingPosteriors(listOf(record(1L, RatingValue.GOOD, now - 5 * day)), now)
        val withUnrated = computeRatingPosteriors(
            listOf(
                record(1L, RatingValue.GOOD, now - 5 * day),
                record(1L, RatingValue.NONE, now, ratedAt = null),
                record(2L, RatingValue.NONE, now, ratedAt = null),
            ),
            now,
        )
        assertEquals(base.getValue(1L).alpha, withUnrated.getValue(1L).alpha, 1e-9)
        assertEquals(base.getValue(1L).beta, withUnrated.getValue(1L).beta, 1e-9)
        assertFalse("只有未评记录的菜应走默认先验", 2L in withUnrated)
    }

    @Test
    fun `伪计数按30天半衰期折扣且ratedAt缺失回退eatenAt`() {
        val p = computeRatingPosteriors(
            listOf(
                record(1L, RatingValue.GOOD, eatenAt = now, ratedAt = now - 30 * day),
                record(2L, RatingValue.GOOD, eatenAt = now - 60 * day, ratedAt = null),
                record(3L, RatingValue.NEVER, eatenAt = now - 40 * day, ratedAt = now - 30 * day),
            ),
            now,
        )
        assertEquals(1.5, p.getValue(1L).alpha, 1e-9)
        assertEquals(1.25, p.getValue(2L).alpha, 1e-9)
        assertEquals(1.0 + 2.0 * 0.5, p.getValue(3L).beta, 1e-9)
    }

    @Test
    fun `未来时间戳按0天钳制不放大权重`() {
        val p = computeRatingPosteriors(listOf(record(1L, RatingValue.GOOD, now + 10 * day, now + 10 * day)), now)
        assertEquals(2.0, p.getValue(1L).alpha, 1e-9)
    }

    @Test
    fun `久未评价的后验伪计数衰减回先验方差变大从而自然再探索`() {
        val recent = computeRatingPosteriors(listOf(record(1L, RatingValue.GOOD, now, now)), now).getValue(1L)
        val old = computeRatingPosteriors(listOf(record(1L, RatingValue.GOOD, now - 90 * day, now - 90 * day)), now).getValue(1L)
        // 伪计数总量 alpha+beta 越接近先验 2，后验越宽越不确定
        assertTrue(recent.alpha + recent.beta > old.alpha + old.beta)
        assertTrue(old.alpha + old.beta < 2.25)
    }

    @Test
    fun `9次好吃1次一般不被最后一条评价推翻`() {
        val longTermRecords = (0 until 9).map { record(1L, RatingValue.GOOD, now - (it + 1) * day, now - (it + 1) * day) } +
            record(1L, RatingValue.SOSO, now, now)
        val goodPosterior = computeRatingPosteriors(longTermRecords, now).getValue(1L)
        val singleSoso = computeRatingPosteriors(listOf(record(2L, RatingValue.SOSO, now, now)), now).getValue(2L)
        assertTrue("9 次好评后口碑均值应 > 0.8，实际 ${goodPosterior.mean}", goodPosterior.mean > 0.8)
        assertTrue(goodPosterior.mean > singleSoso.mean + 0.3)
    }

    @Test
    fun `sampleBeta 输出严格在01内且固定种子完全可复现`() {
        val r1 = Random(123)
        val r2 = Random(123)
        val seq1 = (0 until 500).map { sampleBeta(0.2, 0.5, r1) }
        val seq2 = (0 until 500).map { sampleBeta(0.2, 0.5, r2) }
        assertEquals(seq1, seq2)
        assertTrue(seq1.all { it > 0.0 && it < 1.0 })
        repeat(500) {
            val v = sampleBeta(30.0, 40.0, r1)
            assertTrue(v > 0.0 && v < 1.0)
        }
    }

    @Test
    fun `sampleBeta 经验均值贴近理论均值`() {
        val r = Random(99)
        val n = 20_000
        val meanA = (0 until n).map { sampleBeta(2.0, 3.0, r) }.average()
        val meanB = (0 until n).map { sampleBeta(9.0, 1.0, r) }.average()
        assertEquals(0.4, meanA, 0.015)
        assertEquals(0.9, meanB, 0.015)
    }

    @Test
    fun `A1 不想再吃冷却31天后权重与后验不反弹到探索高位`() {
        val neverFood = food(1, lastEatenAt = now - 40 * day)
        val plainFood = food(2, lastEatenAt = now - 40 * day)
        val records = listOf(record(1L, RatingValue.NEVER, eatenAt = now - 40 * day, ratedAt = now - 31 * day))
        val posteriors = computeRatingPosteriors(records, now)
        // 后验均值 ≈ 0.336，明显低于普通菜先验 0.5
        assertTrue("冷却 31 天后 NEVER 后验均值仍应低于 0.5，实际 ${posteriors.getValue(1L).mean}", posteriors.getValue(1L).mean < 0.45)

        val engine = RecommendEngine(Random(2024))
        val pool = listOf(neverFood, plainFood)
        var neverHits = 0
        var plainHits = 0
        repeat(4_000) {
            val id = hit(
                engine.recommend(
                    pool = pool,
                    latestRating = mapOf(1L to RatingValue.NEVER),
                    latestRatingAt = mapOf(1L to now - 31 * day),
                    mealBit = MealBits.LUNCH,
                    filters = FilterSelection(),
                    prefs = RecommendPrefs(avoidRepeatDays = 0),
                    shown = emptySet(),
                    now = now,
                    posteriors = posteriors,
                ),
            ).food.id
            if (id == 1L) neverHits++ else plainHits++
        }
        assertTrue("冷却结束的 NEVER 菜不应比未评价普通菜更常抽中：never=$neverHits plain=$plainHits", neverHits < plainHits * 0.85)
        assertTrue("冷却结束后仍允许少量出现，不永久隐形", neverHits > 0)
    }

    @Test
    fun `A1 不想再吃冷却结束后理由不显示久未吃`() {
        val neverFood = food(1, lastEatenAt = now - 40 * day)
        val neverResult = hit(
            RecommendEngine(Random(1)).recommend(
                pool = listOf(neverFood),
                latestRating = mapOf(1L to RatingValue.NEVER),
                latestRatingAt = mapOf(1L to now - 31 * day),
                mealBit = MealBits.LUNCH,
                filters = FilterSelection(),
                prefs = RecommendPrefs(avoidRepeatDays = 0),
                shown = emptySet(),
                now = now,
            ),
        )
        assertFalse(neverResult.reason == ReasonId.LONG_UNSEEN)

        // 对照：普通久未吃菜仍然显示久未吃理由
        val plainResult = hit(
            RecommendEngine(Random(1)).recommend(
                pool = listOf(food(2, lastEatenAt = now - 40 * day)),
                latestRating = emptyMap(),
                latestRatingAt = emptyMap(),
                mealBit = MealBits.LUNCH,
                filters = FilterSelection(),
                prefs = RecommendPrefs(avoidRepeatDays = 0),
                shown = emptySet(),
                now = now,
            ),
        )
        assertEquals(ReasonId.LONG_UNSEEN, plainResult.reason)
    }

    @Test
    fun `D 累计好评口碑在抽卡中显著压过单次一般`() {
        val goodRecords = (0 until 9).map { record(1L, RatingValue.GOOD, now - (it + 1) * day, now - (it + 1) * day) } +
            record(1L, RatingValue.SOSO, now, now)
        val records = goodRecords + record(2L, RatingValue.SOSO, now - 5 * day, now - 5 * day)
        val posteriors = computeRatingPosteriors(records, now)
        val pool = listOf(food(1, lastEatenAt = now - 1 * day), food(2, lastEatenAt = now - 5 * day))
        val engine = RecommendEngine(Random(77))
        var goodHits = 0
        repeat(3_000) {
            val id = hit(
                engine.recommend(
                    pool = pool,
                    latestRating = mapOf(1L to RatingValue.SOSO, 2L to RatingValue.SOSO),
                    latestRatingAt = mapOf(1L to now, 2L to now - 5 * day),
                    mealBit = MealBits.LUNCH,
                    filters = FilterSelection(),
                    prefs = RecommendPrefs(avoidRepeatDays = 0),
                    shown = emptySet(),
                    now = now,
                    posteriors = posteriors,
                ),
            ).food.id
            if (id == 1L) goodHits++
        }
        assertTrue("多次好评的菜命中 $goodHits / 3000，应显著多于只评过一次的普通菜", goodHits > 1800)
    }
}
