package com.meayu.fanfan.domain

import com.meayu.fanfan.data.room.Food
import com.meayu.fanfan.data.room.KitchenDish

/**
 * P2-2: 小厨房接入推荐（今晚自己做）。
 * 逻辑：食物库候选与小厨房候选各挑一道后，按权重轮盘赌二选一。
 * 小厨房菜无辣度/价格，默认按可推不拦；忌口由 pickKitchenDish 硬过滤。
 */
data class KitchenPickResult(
    val dish: KitchenDish,
    val isKitchen: Boolean = true,
)

object KitchenRecommend {

    fun pickCombinedKitchenDish(
        dishes: List<KitchenDish>,
        shown: Set<Long>,
        now: Long,
        random: kotlin.random.Random,
        tabooWords: List<String>,
        lastChef: String? = null,
    ): KitchenDish? {
        return pickKitchenDish(dishes, shown, now, random, tabooWords, lastChef)
    }
}
