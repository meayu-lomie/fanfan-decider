package com.meayu.fanfan.domain

import com.meayu.fanfan.data.room.EatRecord
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * 一道菜口味的 Beta-Bernoulli 后验（alpha = 满意伪计数 + 先验，beta = 不满意伪计数 + 先验）。
 * 打分时不直接取均值，而是每次抽取从 Beta(alpha, beta) 采样（Thompson Sampling）：
 * - 后验均值 alpha/(alpha+beta) 高（常吃常好评）的菜采样分整体偏高 → 利用；
 * - 没评过/久未评价的菜，α、β 随时间折扣回落到先验后，α+β 变小、方差变大 → 自动获得探索机会；
 * - 「不想再吃」累计在 beta 上，30 天硬软排除结束后仍压低后验均值，不会像旧版久未吃 +2 那样在第 31 天反弹。
 */
data class RatingPosterior(val alpha: Double, val beta: Double) {
    val mean: Double get() = alpha / (alpha + beta)
}

/**
 * 从全部吃饭记录纯函数计算每道菜的后验。
 * - 只看已评价记录（rating ∈ {GOOD, SOSO, NEVER}），未评（rating=0）不参与：
 *   点「就它了」新写一条未评记录不会稀释或顶掉已有口碑。
 * - 每条评价的时间锚点是 `ratedAt ?: eatenAt`（与 DAO 的 latestRatings 口径一致），
 *   距今按 TS_DECAY_HALF_LIFE_DAYS（30 天）半衰期指数折扣；未来时钟偏移按 0 天钳制，不放大权重。
 */
fun computeRatingPosteriors(records: List<EatRecord>, now: Long): Map<Long, RatingPosterior> {
    val acc = mutableMapOf<Long, Pair<Double, Double>>()
    for (r in records) {
        val dAlpha: Double
        val dBeta: Double
        when (r.rating) {
            RatingValue.GOOD -> {
                dAlpha = EngineConstants.TS_GOOD_ALPHA
                dBeta = 0.0
            }
            RatingValue.SOSO -> {
                dAlpha = EngineConstants.TS_SOSO_ALPHA
                dBeta = EngineConstants.TS_SOSO_BETA
            }
            RatingValue.NEVER -> {
                dAlpha = 0.0
                dBeta = EngineConstants.TS_NEVER_BETA
            }
            else -> continue
        }
        val t = r.ratedAt ?: r.eatenAt
        val ageDays = if (t <= 0L) 0.0 else maxOf(0.0, (now - t).toDouble() / EngineConstants.DAY_MILLIS)
        val decay = 0.5.pow(ageDays / EngineConstants.TS_DECAY_HALF_LIFE_DAYS)
        val prev = acc[r.foodId] ?: (0.0 to 0.0)
        acc[r.foodId] = (prev.first + dAlpha * decay) to (prev.second + dBeta * decay)
    }
    return acc.mapValues { (_, pair) ->
        RatingPosterior(
            alpha = EngineConstants.TS_PRIOR_ALPHA + pair.first,
            beta = EngineConstants.TS_PRIOR_BETA + pair.second,
        )
    }
}

/**
 * 从 Beta(alpha, beta) 精确采样（alpha, beta > 0）。
 * 只用外部注入的 Random.nextDouble()，不依赖平台 nextGaussian 实现，保证固定 seed 在各端可复现。
 */
internal fun sampleBeta(alpha: Double, beta: Double, random: Random): Double {
    val safeA = alpha.coerceAtLeast(1e-6)
    val safeB = beta.coerceAtLeast(1e-6)
    val ga = sampleGamma(safeA, random)
    val gb = sampleGamma(safeB, random)
    val sum = ga + gb
    if (sum <= 0.0 || !sum.isFinite()) return safeA / (safeA + safeB)
    return (ga / sum).coerceIn(1e-6, 1.0 - 1e-6)
}

/** Marsaglia–Tsang Gamma(shape, 1) 采样；shape < 1 时通过 shape+1 变换。 */
private fun sampleGamma(shape: Double, random: Random): Double {
    if (shape < 1.0) {
        val u = random.nextDouble().coerceIn(1e-12, 1.0 - 1e-12)
        return sampleGamma(shape + 1.0, random) * u.pow(1.0 / shape)
    }
    val d = shape - 1.0 / 3.0
    val c = 1.0 / sqrt(9.0 * d)
    while (true) {
        val x = nextStandardNormal(random)
        val base = 1.0 + c * x
        if (base <= 0.0) continue
        val v = base * base * base
        val u = random.nextDouble().coerceAtLeast(1e-12)
        // 先走无 log 的快接受分支，不命中再算精确对数条件
        if (u < 1.0 - 0.0331 * x * x * x * x) return d * v
        if (ln(u) < 0.5 * x * x + d * (1.0 - v + ln(v))) return d * v
    }
}

/** Box–Muller 标准正态，避免各平台 Random.nextGaussian 序列不一致。 */
private fun nextStandardNormal(random: Random): Double {
    val u1 = random.nextDouble().coerceIn(1e-12, 1.0 - 1e-12)
    val u2 = random.nextDouble()
    return sqrt(-2.0 * ln(u1)) * cos(2.0 * PI * u2)
}
