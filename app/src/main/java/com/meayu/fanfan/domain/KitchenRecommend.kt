package com.meayu.fanfan.domain

import com.meayu.fanfan.data.room.KitchenDish

/**
 * 小厨房「今晚自己做」的统一入口。
 *
 * 规则都在 [pickKitchenDish] 里：忌口词硬过滤（撞忌口不回退）、主厨轮换用乘子而非硬排除、
 * 久没做加权 + 轮盘赌、本轮 shown 去重。这里只做一层转发，让 UI 有稳定入口，
 * 不再各自直接调自由函数；不要在桥里另写一套抽取规则。
 */
object KitchenRecommend {

    fun pickDish(
        dishes: List<KitchenDish>,
        shown: Set<Long>,
        now: Long,
        random: kotlin.random.Random,
        tabooWords: List<String> = emptyList(),
        lastChef: String? = null,
    ): KitchenDish? = pickKitchenDish(dishes, shown, now, random, tabooWords, lastChef)
}
