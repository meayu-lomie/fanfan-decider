package com.meayu.fanfan.domain

import com.meayu.fanfan.data.room.KitchenDish
import kotlin.random.Random

/** 小厨房主厨：第一批只有三档，不搞自由文本，筛选和统计才算得清。 */
object KitchenChef {
    const val ME = "me"
    const val PARTNER = "partner"
    const val BOTH = "both"

    fun label(chef: String): String = when (chef) {
        ME -> Copy.CHEF_ME
        PARTNER -> Copy.CHEF_PARTNER
        else -> Copy.CHEF_BOTH
    }

    /** 非法值归一化为 both，不静默入库一个 UI 不认识的主厨。 */
    fun normalize(chef: String): String = when (chef) {
        ME, PARTNER -> chef
        else -> BOTH
    }
}

/** 小厨房难度 1-3，与辣度/价格档一样的档位思路。 */
object KitchenDifficulty {
    fun label(difficulty: Int): String = when (difficulty) {
        1 -> Copy.DIFFICULTY_EASY
        2 -> Copy.DIFFICULTY_MEDIUM
        else -> Copy.DIFFICULTY_HARD
    }
}

/**
 * 小厨房统计（0.9.8 起，第二批）：纯函数，算菜数、做过几次、拿手菜。
 * 两个都会的菜在“做了几次”里单独算一档，不拆给两个人，避免一道菜被算两次。
 */
data class KitchenStats(
    val totalDishes: Int,
    val dishesByChef: Map<String, Int>,
    val cookedTotal: Int,
    val cookedByChef: Map<String, Int>,
    val topDish: KitchenDish?,
)

fun computeKitchenStats(dishes: List<KitchenDish>): KitchenStats {
    val byChef = dishes.groupingBy { it.chef }.eachCount()
    val cookedByChef = dishes.groupingBy { it.chef }.fold(0) { acc, dish -> acc + dish.cookedCount }
    val top = dishes.filter { it.cookedCount > 0 }
        .maxWithOrNull(compareBy<KitchenDish> { it.cookedCount }.thenBy { it.lastCookedAt ?: 0L })
    return KitchenStats(
        totalDishes = dishes.size,
        dishesByChef = byChef,
        cookedTotal = dishes.sumOf { it.cookedCount },
        cookedByChef = cookedByChef,
        topDish = top,
    )
}

/**
 * 今晚自己做：纯函数，只推小厨房里的菜，不碰食物库和推荐引擎。
 * 权重只看“多久没做”：从没做过最重，久没做次之，刚做过最轻；
 * 再加轮盘赌，所以不是每次都推同一道最久没做的，仍有随机感。
 * shown 是本轮已展示过的 id，换一个时不重复，轮完一圈才重新洗牌。
 * 0.9.8 起加两条第二批规则：
 * - 两人忌口是硬过滤：菜名或食材里撞上我或对象的忌口词就出局，不回退——
 *   小厨房做出来是两个人一起吃的，忌口不能靠运气躲。
 * - 主厨轮换是乘子不是硬排除：上次做饭那道菜的主厨（只看我会/对象会，
 *   两个都会的菜做完不知道是谁做的，轮换不算它）这次 x0.5，对面那档 x1.5，
 *   两个都会的菜 x1.0 不变。池子小的时候轮换不会把菜砍光。
 */
fun pickKitchenDish(
    dishes: List<KitchenDish>,
    shown: Set<Long>,
    now: Long,
    random: Random = Random.Default,
    tabooWords: List<String> = emptyList(),
    lastChef: String? = null,
): KitchenDish? {
    if (dishes.isEmpty()) return null
    val taboo = tabooWords.map { it.trim() }.filter { it.isNotEmpty() }
    val allowed = if (taboo.isEmpty()) {
        dishes
    } else {
        dishes.filter { dish ->
            val text = dish.name + dish.ingredients
            taboo.none { word ->
                val hay = com.meayu.fanfan.domain.normalizeTaboo(text)
                val norm = com.meayu.fanfan.domain.normalizeTaboo(word)
                com.meayu.fanfan.domain.tabooHits(norm, hay)
            }
        }
    }
    // 忌口滤空时返回 null，不回退到撞忌口的菜：调用方据此提示，而不是悄悄推一道不能吃的。
    if (allowed.isEmpty()) return null
    val pool = allowed.filter { it.id !in shown }.ifEmpty { allowed }
    val weights = pool.map { kitchenWeight(it, now, lastChef) }
    val total = weights.sum()
    var roll = random.nextDouble() * total
    for (i in pool.indices) {
        roll -= weights[i]
        if (roll <= 0.0) return pool[i]
    }
    return pool.last()
}

/** 小厨房权重（internal 供单测直验，不靠抽奖统计断言轮换方向）。 */
internal fun kitchenWeight(dish: KitchenDish, now: Long, lastChef: String?): Double {
    val last = dish.lastCookedAt
    val base = if (last == null) {
        3.0
    } else {
        val days = (now - last).toDouble() / EngineConstants.DAY_MILLIS
        when {
            days >= 30 -> 2.0
            days >= 7 -> 1.5
            else -> 1.0
        }
    }
    val rotation = when {
        lastChef == null -> 1.0
        dish.chef == lastChef -> 0.5
        dish.chef == KitchenChef.BOTH -> 1.0
        else -> 1.5
    }
    return base * rotation
}
