package com.meayu.fanfan.domain

import kotlin.random.Random

/**
 * 文案库。第一人称口吻：说话的人是我（使用者本人），不再是送礼方对“TA”说话。
 * ID 与句子见 docs/04 §5，改文案只改这里，不动逻辑。
 * 每日彩蛋已于 2026-11-03 移除：这里不再保留每日一句，首页也不再展示它。
 */
object Copy {

    // ---- 推荐理由 R1–R8 ----
    // filters 只在 FILTER_HIT 时用：理由必须和实际触发的筛选对上，不能随机错配
    //（只勾能吃辣时不能说“今天我想吃清淡一点”）。
    fun reason(id: ReasonId, daysSince: Int?, random: Random, filters: FilterSelection? = null): String = when (id) {
        ReasonId.FAVORITE -> pick(random, "这是我收藏的爱吃", "我之前说过这个好吃")
        ReasonId.LAST_GOOD -> "上次我说好吃，再来一次？"
        ReasonId.NEVER_EATEN -> "我还没试过，赌一把"
        ReasonId.LONG_UNSEEN -> {
            val days = daysSince ?: EngineConstants.LONG_UNSEEN_DAYS
            pick(random, "已经 $days 天没吃它了", "$days 天没见了，有点想它")
        }
        ReasonId.FILTER_HIT -> filterReason(filters, random)
        ReasonId.FALLBACK_REPEAT -> "我最近吃的都在这了，轮换一下"
        ReasonId.EXHAUSTED_ROUND -> "这一轮我都看过了，重新洗一遍"
        ReasonId.RANDOM -> pick(random, "随机命中，我不纠结了", "就是它了，我不纠结了")
    }

    /**
     * 防重复回退的最终展示文案：理由本身已经是“我最近吃的都在这了，轮换一下”时，
     * 不再拼一遍前缀，否则同一句会出现两次；只有理由是其他句时，才加前缀说明放宽了。
     * 首页和小组件共用这一处，不各写一份前缀拼接。
     */
    fun displayReason(result: RecommendResult, daysSince: Int?, random: Random, filters: FilterSelection? = null): String {
        val reasonText = reason(result.reason, daysSince, random, filters)
        return if (result.fallbackRepeat && result.reason != ReasonId.FALLBACK_REPEAT) {
            "我最近吃的都在这了，轮换一下：" + reasonText
        } else {
            reasonText
        }
    }

    private fun filterReason(filters: FilterSelection?, random: Random): String {
        val f = filters?.normalized()
        return when {
            f?.light == true -> "今天我想吃清淡一点"
            f?.spicy == true -> "这个够辣，正合我意"
            f?.cheap == true -> "预算友好，稳"
            else -> pick(random, "今天我想吃清淡一点", "预算友好，稳", "这个够辣，正合我意")
        }
    }

    // ---- 吐槽条 T1–T3 ----
    private val teaseCopy = listOf(
        "别换啦，再换我自己都纠结了",
        "第 6 次了，我其实有答案了吧",
        "再换下去，我都要跟自己较劲了",
    )

    fun tease(random: Random): String = teaseCopy[random.nextInt(teaseCopy.size)]

    // ---- 空状态 E1–E4 ----
    // 注意：防重复回退和本轮抽完在代码里不是空状态，而是 Hit + 理由，
    // 所以这里不再保留 EMPTY_ALL_SHOWN 这类空状态常量，避免文案和状态对不上。
    const val EMPTY_LIBRARY = "我还没存爱吃的呢，先去食物库加几个吧"
    const val EMPTY_MEAL = "这个餐次我还没存吃的，要不要放宽到不限餐次？"
    const val EMPTY_FILTER = "我的条件太苛刻啦，放宽一点？"
    const val EMPTY_SOFT = "能推的都被我排除得差不多了，去食物库添几个？"

    // ---- 提示 ----
    const val SEAL_CONFIRM_TITLE = "永久封印"
    const val SEAL_CONFIRM_TEXT = "以后都不推荐它了，确定吗？"
    const val SEAL_CONFIRM_OK = "封印"
    const val SEAL_AFTER_NEVER_TITLE = "要顺便永久封印吗？"
    const val SEAL_AFTER_NEVER_TEXT = "不封印也没关系，它 30 天内不会再出现。"
    const val CANCEL = "算了"
    const val LATER = "稍后再说"
    const val RATED_GOOD = "已记下：好吃"
    const val RATED_SOSO = "已记下：一般"
    const val WIDGET_FOOD_GONE = "这道菜已经不在我的菜单里了，再帮我决定一次吧"
    fun reminderText(mealLabel: String) = "${mealLabel}时间到了，我今天这顿还没决定"
    const val NOTIFICATION_TEXT = "点一下，帮我决定这顿吃什么"
    const val TAKEOUT_SHANGOU_COPIED = "我把菜名复制好了，打开淘宝粘贴搜一下就行"
    const val TAKEOUT_MEITUAN_MISSING = "没找到美团，菜名已复制，去美团里粘贴搜一下就行"
    const val TAKEOUT_JD_MISSING = "没找到京东，菜名已复制，去京东里粘贴搜一下就行"
    const val TAKEOUT_SHANGOU_MISSING = "没找到淘宝，菜名已复制，去淘宝里粘贴搜一下就行"
    const val TAKEOUT_PLATFORM_COPY_FAILED = "这个平台没打开，菜名也没复制成功，手动输入菜名搜一下吧"
    const val TAKEOUT_SHANGOU_NOT_COPIED = "淘宝打开了，但菜名没复制成功，进去手动搜一下吧"
    fun backupOverdueText(days: Long) = "我已经 $days 天没备份了，万一换手机，菜和历史就没了"
    const val BACKUP_SHARE_FAILED = "分享备份失败，再试一次？"
    const val BACKUP_NEVER_TEXT = "我从来没备份过，万一换手机，菜和历史就没了"

    fun mealLabel(bit: Int): String {
        if (bit == MealBits.NONE) return "不限"
        val labels = MealBits.ALL.filter { bit and it != 0 }.map {
            when (it) {
                MealBits.BREAKFAST -> "早餐"
                MealBits.LUNCH -> "午餐"
                MealBits.DINNER -> "晚餐"
                else -> "夜宵"
            }
        }
        return if (labels.isEmpty()) "不限" else labels.joinToString("、")
    }

    /** 按系统时间预选餐次，区间互斥（docs/03 §2）。 */
    fun mealForHour(hour: Int): Int = when (hour) {
        in 5..9 -> MealBits.BREAKFAST
        in 10..13 -> MealBits.LUNCH
        in 14..20 -> MealBits.DINNER
        else -> MealBits.LATE_NIGHT
    }

    private fun pick(random: Random, vararg options: String): String = options[random.nextInt(options.size)]
}
