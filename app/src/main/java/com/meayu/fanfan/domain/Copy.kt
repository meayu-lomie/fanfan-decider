package com.meayu.fanfan.domain

import kotlin.random.Random

/**
 * 文案库。第一人称口吻：说话的人是我（使用者本人）。
 * ID 与句子见 docs/04 §5，改文案只改这里，不动逻辑。
 * 每日彩蛋已于 2026-11-03 移除：这里不再保留每日一句，首页也不再展示它。
 */
object Copy {

    // ---- 推荐理由 R1–R8 ----
    // Copy 只留句子常量；随机变体与回退前缀在 ReasonProvider（策略层）。
    fun reasonText(id: ReasonId, daysSince: Int?): String = when (id) {
        ReasonId.FAVORITE -> "这是我收藏的爱吃"
        ReasonId.LAST_GOOD -> "上次我说好吃，再来一次？"
        ReasonId.NEVER_EATEN -> "我还没试过，赌一把"
        ReasonId.LONG_UNSEEN -> "已经 ${daysSince ?: EngineConstants.LONG_UNSEEN_DAYS} 天没吃它了"
        ReasonId.FILTER_HIT -> ""
        ReasonId.FALLBACK_REPEAT -> "我最近吃的都在这了，轮换一下"
        ReasonId.EXHAUSTED_ROUND -> "这一轮我都看过了，重新洗一遍"
        ReasonId.RANDOM -> "随机命中，我不纠结了"
    }

    const val FILTER_HIT_LIGHT = "今天我想吃清淡一点"
    const val FILTER_HIT_SPICY = "这个够辣，正合我意"
    const val FILTER_HIT_CHEAP = "预算友好，稳"
    const val FALLBACK_REPEAT_PREFIX = "我最近吃的都在这了，轮换一下："
    const val FALLBACK_REPEAT_TEXT = "我最近吃的都在这了，轮换一下"
    const val EXHAUSTED_ROUND_TEXT = "这一轮我都看过了，重新洗一遍"
    const val EXHAUSTED_ROUND_PREFIX = "这一轮我都看过了，重新洗一遍："
    // 兼容旧调用方（带 Random 的入口由 ReasonProvider 转发；子类本身不带逻辑）
    fun reason(id: ReasonId, daysSince: Int?, random: Random, filters: FilterSelection? = null): String =
        ReasonProvider.select(id, daysSince, random, filters)
    // 旧名保留：防历史引用断
    fun displayReasons(result: RecommendResult, daysSince: Int?, random: Random, filters: FilterSelection? = null): String =
        ReasonProvider.display(result, daysSince, random, filters)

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
    const val EMPTY_TABOO_FULL = "我的忌口在全库命中了，换个忌口或加道菜吧"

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
    const val RATED_NEVER = "已记下：不想再吃"
    const val WIDGET_FOOD_GONE = "这道菜已经不在我的菜单里了，再抽一张吧"
    fun reminderText(mealLabel: String) = "${mealLabel}时间到了，我今天这顿还没决定"
    const val NOTIFICATION_TEXT = "点一下，抽一张定这顿吃什么"
    const val TAKEOUT_SHANGOU_COPIED = "我把菜名复制好了，打开淘宝粘贴搜一下就行"
    const val TAKEOUT_MEITUAN_MISSING = "没找到美团，菜名已复制，去美团里粘贴搜一下就行"
    const val TAKEOUT_JD_MISSING = "没找到京东，菜名已复制，去京东里粘贴搜一下就行"
    const val TAKEOUT_SHANGOU_MISSING = "没找到淘宝，菜名已复制，去淘宝里粘贴搜一下就行"
    const val TAKEOUT_PLATFORM_COPY_FAILED = "这个平台没打开，菜名也没复制成功，手动输入菜名搜一下吧"
    const val TAKEOUT_SHANGOU_NOT_COPIED = "淘宝打开了，但菜名没复制成功，进去手动搜一下吧"
    fun backupOverdueText(days: Long) = "我已经 $days 天没备份了，万一换手机，菜和历史就没了"
    const val BACKUP_SHARE_FAILED = "分享备份失败，再试一次？"
    const val BACKUP_NEVER_TEXT = "我从来没备份过，万一换手机，菜和历史就没了"

    // ---- UI 文案集中表（打磨批统一收敛，原散落各界面的硬编码逐步移到这里） ----

    // 底栏
    const val TAB_HOME = "首页"
    const val TAB_FOODS = "食物库"
    const val TAB_KITCHEN = "小厨房"
    const val TAB_HISTORY = "历史"
    const val TAB_SETTINGS = "设置"

    // 通用操作
    const val BACK = "返回"
    const val SAVE = "保存"
    const val DELETE = "删除"
    const val ADD = "添加"
    const val ADD_ONE = "加一个"
    const val CLEAR_SEARCH = "清除搜索"
    const val UNDO = "撤销"
    const val GOT_IT = "知道了"
    const val GO_SYSTEM_SETTINGS = "去系统设置"
    const val PICK_FILE = "选择文件"

    // 餐次名（与下方 mealLabel 共用一处，避免两份「早餐」）
    const val MEAL_BREAKFAST = "早餐"
    const val MEAL_LUNCH = "午餐"
    const val MEAL_DINNER = "晚餐"
    const val MEAL_LATE_NIGHT = "夜宵"
    const val MEAL_ANY = "不限"

    // 筛选
    const val FILTER_LIGHT = "清淡"
    const val FILTER_SPICY = "能吃辣"
    const val FILTER_CHEAP = "便宜点"
    const val FILTER_ANY = "随便"

    // 外卖
    const val TAKEOUT_TITLE = "外卖搜一下"
    const val TAKEOUT_MEITUAN = "美团"
    const val TAKEOUT_JD = "京东"
    const val TAKEOUT_SHANGOU = "淘宝"
    const val CLIP_LABEL_DISH = "菜名"

    // 评价三态
    const val RATING_GOOD = "好吃"
    const val RATING_SOSO = "一般"
    const val RATING_NEVER = "不想再吃"

    // 收藏/封印（首页卡片与食物库共用）
    const val FAVORITE = "收藏"
    const val FAVORITE_DONE = "已收藏"
    const val SEAL = "封印"

    // 首页
    const val HOME_GREETING_EMPTY = "味签"
    // 1.3.1「邮票文具手账」页眉/票根装饰编号：只含编号与日期，不引英文句子
    fun homeJournalNo(month: Int, day: Int) = "No.%02d-%02d".format(month, day)
    fun resultTicketNo(month: Int, day: Int) = "No.%02d-%02d".format(month, day)
    fun resultDateMeal(month: Int, day: Int, mealText: String) = "${month}月${day}日 · ${mealText}签"
    fun homeGreeting(nickname: String) = "味签，$nickname"
    const val HOME_MEAL_TITLE = "餐次"
    const val HOME_FILTER_TITLE = "口味筛选"
    fun homeSubtitleLine(dateText: String, mealText: String) = "$dateText · 这一顿是$mealText"
    const val BROWSE_MENU = "看看菜单"
    const val SHARE_LATEST_BACKUP = "分享最新备份"
    const val SHARE_BACKUP_CHOOSER = "分享我的备份"
    const val DECIDE_FOR_ME = "抽一张"
    fun reminderDecideText(mealLabel: String) = "就抽$mealLabel"
    const val HOME_EMPTY_DECIDE = "抽一张，定这一味"
    const val HOME_EMPTY_ADD = "我的菜单还是空的\n先去食物库加几个爱吃的"
    const val GO_ADD = "去添加"
    const val BRAND_LABEL = "店"
    fun shownCount(shown: Int, swaps: Int) = "已展示 $shown 个 · 本轮已换 $swaps 次"
    const val DECIDE_THIS = "就它了"
    const val SHUFFLE_HINT = "摇签中…"
    const val SHUFFLE_SKIP = "点一下跳过"
    const val SWAP_ONE = "再抽一张"
    const val RESULT_TASTE_LABEL = "这一味"
    const val CONFIRMED_TEXT = "就吃这个！"
    const val RATE_PROMPT = "吃完了，我来评一下"

    // 食物编辑
    const val FOOD_ADD_TITLE = "添加食物"
    const val FOOD_EDIT_TITLE = "编辑食物"
    const val FOOD_NAME_LABEL = "食物名称"
    const val COVER_TITLE = "封面"
    const val SELECT_COVER = "选择封面"
    const val CHANGE_COVER = "更换封面"
    const val REMOVE_COVER = "移除封面"
    const val COVER_HINT = "仅存本机，随备份一起导出"
    const val CATEGORY_TITLE = "分类"
    const val MEAL_TYPES_TITLE = "适合餐次"
    const val FOOD_KIND_TITLE = "类型"
    const val FOOD_KIND_DISH = "菜品"
    const val TAG_TITLE = "标签"
    const val TAGS_AND_TASTE_TITLE = "标签与口味"
    const val TAG_ADD_LABEL = "添加标签"
    const val SPICY_TITLE = "辣度"
    const val PRICE_TITLE = "价格"
    const val SEAL_SWITCH_LABEL = "永久封印"
    const val SEAL_SWITCH_DESC = "永不推荐，保留历史"
    const val DELETE_FOOD_TEXT_KEEP = "只是从我的菜单里移除，它的吃饭记录也会一起删除。以后不想再看到它，建议用永久封印。"
    const val DELETE_FOOD_TEXT_GONE = "删了就找不回来了，它的吃饭记录也会一起删除。"

    // 食物编辑失败提示（ViewModel 用）
    const val COVER_SAVE_FAILED = "封面保存失败，再试一次？"
    const val FOOD_NAME_EMPTY = "先给它起个名字吧"
    const val FOOD_NAME_DUPLICATE = "已经有一道同名的菜了，换个名字吧？"
    const val SAVE_FAILED = "保存失败，再试一次？"
    const val DELETE_FAILED = "删除失败，再试一次？"
    const val WRITE_FAILED = "写入失败，再试一次？"
    const val RATE_SAVE_FAILED = "评价没存上，再试一次？"
    const val UNDO_FAILED = "撤销没成功，再试一次？"
    const val SEAL_FAILED = "封印失败，再试一次？"
    const val UNSEAL_FAILED = "解封失败，再试一次？"
    fun sealedText(name: String) = "已封印：$name"
    const val FAVORITE_UPDATE_FAILED = "收藏没改上，再试一次？"
    const val RECORD_DELETED = "已删除这条记录"
    const val CLOSE_FAILED = "没关上，再试一次？"

    // 可选示例包（新装空菜单 10 条，可跳过；只放一次）
    const val STARTER_TITLE = "先放 10 道示例菜，我自己删"
    const val STARTER_DESC = "只帮你起步，删了不会回来"
    const val STARTER_SKIP = "不用，我自己加"
    const val STARTER_ADDED = "示例菜放好了，删掉就当没来过"

    // 食物库
    const val SEARCH_HINT = "搜名字、标签或分类"
    fun allCategoriesText(total: Int) = "全部分类 · $total 道"
    fun categoryText(label: String, count: Int) = "$label · $count 道"
    const val TAB_ALL = "全部"
    const val TAB_FAVORITE = "我的爱吃清单"
    const val EMPTY_FOODS = "我的菜单还是空的，点右下角加一个"
    fun emptySearchText(query: String) = "没有搜到“$query”，换个词试试？"
    fun emptyFavoriteCategoryText(category: String) = "“$category”里还没有收藏的爱吃，换个分类看看？"
    fun emptySealedCategoryText(category: String) = "“$category”里还没有封印的食物，换个分类看看？"
    const val EMPTY_FAVORITE_TAB = "我还没有收藏的爱吃，去首页点一下爱心吧"
    const val EMPTY_SEALED_TAB = "我还没有封印任何食物"
    const val EMPTY_ONLY_SEALED = "我的菜单里只剩下被封印的食物了，去“永久封印”里看看？"
    const val EMPTY_CATEGORY = "这个分类下还没有东西，换个分类看看？"

    /** 列表/卡片上用的小标签，不带分隔符。 */
    const val BRAND_TAG = "店"
    const val ADD_TO_KITCHEN = "进小厨房"
    fun alreadyInKitchenText(name: String) = "小厨房里已经有${name}了"
    const val ADDED_TO_KITCHEN = "已加入小厨房，去小厨房里补做法吧"
    const val ADD_TO_KITCHEN_FAILED = "加入小厨房失败，再试一次？"

    // 食物库：模板菜与批量添加（1.3.4）
    const val FOODS_MORE = "更多"
    const val VIEW_SWITCH_TO_GRID = "切换为网格视图"
    const val VIEW_SWITCH_TO_LIST = "切换为列表视图"
    const val TEMPLATE_ADD_TITLE = "导入模板菜"
    const val TEMPLATE_ADD_DESC = "按组挑，导入后都是你自己的菜，随时能删"
    const val TEMPLATE_LOAD_FAILED = "模板没读出来，再试一次？"
    const val TEMPLATE_IMPORT_EMPTY = "勾的组里都是已有的菜了"
    const val TEMPLATE_IMPORT_FAILED = "模板菜没放进去，再试一次？"
    const val TEMPLATE_UNDONE = "模板菜已撤销"
    const val TEMPLATE_CLEAN_TITLE = "清掉模板菜"
    const val TEMPLATE_CLEAN_CONFIRM = "清掉"
    const val TEMPLATE_CLEAN_NONE = "没有能清的模板菜"
    const val TEMPLATE_CLEAN_FAILED = "没清掉，再试一次？"
    fun templateImportText(count: Int) = "导入 $count 道"
    fun templateAddedText(count: Int) = "放了 $count 道模板菜，不合适的在库里删"
    fun templateCleanText(count: Int) = "清掉模板里还没吃过、没收藏的 $count 道菜？"
    fun templateCleanDoneText(count: Int) = "清掉 $count 道模板菜"
    const val BATCH_ADD_TITLE = "批量添加"
    const val BATCH_ADD_HINT = "一行一道菜，可写 菜名,分类,辣度\n例：黄焖鸡米饭,米饭,微辣"
    const val BATCH_ADD_CONFIRM = "添加"
    const val BATCH_ADD_EMPTY = "没认出菜名，一行写一道试试"
    const val BATCH_ADD_FAILED = "没加进去，再试一次？"
    fun batchAddResult(added: Int, skipped: Int): String = when {
        added <= 0 -> "全是已有的菜，跳过 $skipped 道重复"
        skipped > 0 -> "加了 $added 道，跳过 $skipped 道重复"
        else -> "加了 $added 道"
    }

    // 历史
    const val HEATMAP_TITLE = "最近 84 天热力"
    const val CLEAR_HEAT_FILTER = "清除日期筛选"
    const val HEAT_SELECTED_SUFFIX = "，已选中"
    fun heatCellDesc(month: Int, day: Int, count: Int) = "$month 月 $day 日，记了 $count 顿"
    const val HISTORY_EMPTY = "我还没有记录，去首页决定一顿吧"
    const val HISTORY_HEAT_DAY_EMPTY = "这一天还没有记录"
    fun historyTotalText(total: Int) = "共记录 $total 顿"
    const val RECENT_7_DAYS = "最近 7 天"
    const val RECENT_30_DAYS = "最近 30 天"
    fun historyWindowEmptyText(days: Int) = "最近 $days 天我还没有记录"
    fun historyWindowText(days: Int) = "最近 $days 天"
    fun historySummaryText(count: Int, streak: Int) = "我吃了 $count 顿 · 连续记录 $streak 天"
    const val TOP_CATEGORY_PREFIX = "最常吃分类："
    fun topCategoryText(name: String, count: Int) = "$name $count 次"
    const val TOP_FOOD_TITLE = "最常吃"
    fun topFoodTimesText(count: Int) = "$count 次"
    const val DELETED_FOOD_NAME = "（已删除）"
    const val DELETE_RECORD_TITLE = "删除这条记录？"
    const val DELETE_RECORD_TEXT = "只删这一顿的记录，不会删掉这道菜，以后还能再推它。"
    const val DELETE_RECORD_DESC = "删除这条记录"
    val WEEKDAY_LABELS = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")
    fun dateLabelText(year: Int, month: Int, day: Int, week: String) = "${year}年${month}月${day}日 · $week"

    // 小厨房
    const val KITCHEN_ADD_TITLE = "加一道会做的菜"
    const val KITCHEN_EDIT_TITLE = "改这道菜"
    const val DIFFICULTY_TITLE = "难度"
    // 难度三档文案（0.9.7 起）：与价格档的「适中」同字不同义，各自具名，别互相引用。
    const val DIFFICULTY_EASY = "简单"
    const val DIFFICULTY_MEDIUM = "适中"
    const val DIFFICULTY_HARD = "有点难"
    const val TIME_LABEL = "耗时（分钟，空着就是未填）"
    const val INGREDIENTS_TITLE = "食材（一行一种）"
    const val STEPS_TITLE = "做法（一行一步）"
    const val DELETE_DISH_TITLE = "删除这道菜？"
    const val DELETE_DISH_TEXT = "从小厨房里移除，删了就找不回来了。"
    const val DISH_NAME_EMPTY = "先给这道菜起个名字吧"
    const val KITCHEN_TITLE = "小厨房"
    const val KITCHEN_SUBTITLE = "只存我会做的菜，不含外卖和店"
    fun kitchenConclusionText(dishes: Int, cookedTotal: Int) = if (cookedTotal == 0) "小厨房有 $dishes 道菜，还没开过火" else "小厨房有 $dishes 道菜，已做过 $cookedTotal 次"
    fun topDishText(name: String, cookedCount: Int) = "拿手菜：$name（已做 $cookedCount 次）"
    const val COOK_TONIGHT = "今晚自己做"
    fun dishMinutesText(minutes: Int) = " · 约${minutes}分钟"
    fun dishCookedText(count: Int) = " · 已做${count}次"
    fun ingredientsText(text: String) = "食材：$text"
    const val COOK_THIS = "就做这个"
    const val SEARCH_DISH_HINT = "搜菜名或食材"
    const val KITCHEN_EMPTY = "小厨房还是空的，加一道会做的菜吧"
    const val KITCHEN_EMPTY_HINT = "小厨房还是空的，先加一道会做的菜"
    const val KITCHEN_EMPTY_ADD = "添加第一道"
    const val KITCHEN_SUGGEST_TITLE = "今晚抽一道"
    const val KITCHEN_SUGGEST_DESC = "菜还不多，让签筒帮你定一道会做的"
    const val KITCHEN_SUGGEST_ACTION = "抽一道"
    const val KITCHEN_TABOO_HINT = "小厨房里的菜都撞上我的忌口了，换个忌口或加道菜吧"
    fun cookedTonightText(name: String) = "记下了，今晚就做$name"

    // 饭点推送（通知渠道与横幅）
    const val NOTIFICATION_CHANNEL_NAME = "饭点提醒"
    const val NOTIFICATION_CHANNEL_DESC = "到饭点了，提醒我决定这顿吃什么"

    // 设置
    const val APPEARANCE_TITLE = "外观"
    const val THEME_LABEL = "主题"
    const val THEME_LIGHT = "浅色"
    const val THEME_DARK = "暗色"
    const val NICKNAME_TITLE = "我的称呼"
    const val NICKNAME_LABEL = "称呼"
    const val TASTE_TITLE = "口味偏好"
    const val SPICY_MAX_LABEL = "辣度上限"
    const val BUDGET_MAX_LABEL = "预算上限"
    const val TABOO_TITLE = "忌口"
    const val RECOMMEND_TITLE = "推荐"
    const val AVOID_REPEAT_LABEL = "避免重复"
    fun avoidRepeatText(days: Int) = if (days == 0) "不排除" else "$days 天"
    const val REMEMBER_ACROSS_LABEL = "跨天也记住上次的选择"
    const val PUSH_TITLE = "饭点推送"
    const val PUSH_SWITCH_LABEL = "到饭点提醒我"
    const val NOTIFICATION_OFF_HINT = "通知权限已关，去系统设置打开"
    const val NOTIFICATION_DENIED_HINT = "通知权限被拒绝，去系统设置打开后再启用"
    const val DATA_TITLE = "数据"
    const val EXPORT_BACKUP = "导出备份"
    const val IMPORT_BACKUP = "导入备份"
    const val LAST_BACKUP_NEVER = "上次备份：从来没备过"
    fun lastBackupText(dateText: String) = "上次备份：$dateText"
    const val ABOUT_TITLE = "关于"
    fun versionText(name: String) = "版本 $name"
    // 自动更新：默认全程离线，仅用户在设置里主动点「检查更新」才联网。
    const val UPDATE_TITLE = "检查更新"
    const val UPDATE_CHECKING = "正在检查…"
    const val UPDATE_UP_TO_DATE = "已经是最新版本"
    const val UPDATE_DOWNLOADING = "正在下载新版本…"
    const val UPDATE_INSTALL = "安装新版本"
    const val UPDATE_ADDITIONAL_NOTE = "装完新版本后，可再点一次「安装新版本」"
    fun updateFoundText(version: String) = "发现新版本 $version，要现在更新吗？"
    fun updateDownloadText(downloaded: Long, total: Long) = if (total > 0) {
        "正在下载新版本… ${downloaded * 100 / total}%"
    } else {
        "正在下载新版本… $downloaded 字节"
    }
    const val UPDATE_OPEN_UNKNOWN_SOURCES = "先去允许安装未知应用"
    const val UPDATE_FAILED = "检查更新失败，请稍后重试"
    const val UPDATE_DOWNLOAD_FAILED = "下载失败，请稍后重试"
    const val UPDATE_APK_MISSING = "安装包已丢失，请重新检查更新"
    const val BACKUP_NOTE = "明文 zip（含封面图），请妥善保存"
    const val IMPORT_TITLE = "导入备份？"
    const val IMPORT_TEXT = "会覆盖当前全部数据（含吃饭历史），这一步不可撤销。"
    const val PUSH_SCHEDULE_FAILED = "推送排班失败，开关已恢复原状态"
    const val PUSH_MEAL_FAILED = "推送排班失败，餐次选择已恢复原状态"

    fun exportDoneText(foods: Int, records: Int, covers: Int) = "已导出 $foods 条食物、$records 条记录、$covers 张封面"
    const val UNKNOWN_ERROR = "未知错误"
    fun exportFailedText(detail: String) = "导出失败：$detail"
    fun importDoneText(foods: Int, records: Int, covers: Int, skipped: Int, missing: Int, rewritten: Int = 0): String {
        val skippedPart = if (skipped > 0) "，跳过 $skipped 条" else ""
        val coversPart = if (covers > 0) "、$covers 张封面" else ""
        val missingPart = if (missing > 0) "，$missing 张封面缺图变占位" else ""
        val rewrittenPart = if (rewritten > 0) "，$rewritten 条被改写" else ""
        return "导入 $foods 条食物、$records 条记录$coversPart$skippedPart$missingPart$rewrittenPart"
    }
    fun importFailedText(detail: String) = "导入失败，原数据没动：$detail"

    // 价格 / 辣度标签（PriceLevel / SpicyLevel 委托到这里，docs/04 §1.4/§1.5）
    const val PRICE_CHEAP = "便宜"
    const val PRICE_MEDIUM = "适中"
    const val PRICE_EXPENSIVE = "贵"
    const val PRICE_UNKNOWN = "未知"
    const val SPICY_NONE = "不辣"
    const val SPICY_MILD = "微辣"
    const val SPICY_MEDIUM = "中辣"
    const val SPICY_HOT = "特辣"
    const val SPICY_UNKNOWN = "未知"

    // 历史统计单位（History 直接用，别手写“顿”）
    const val HISTORY_MEAL_UNIT = "顿"
    const val HEAT_LEGEND_LOW = "少"
    const val HEAT_LEGEND_HIGH = "多"
    const val HISTORY_STREAK_UNIT = "连续天数"
    fun historyConclusionText(days: Int, total: Int, topName: String?) =
        if (topName == null) "最近 $days 天吃了 $total 顿" else "最近 $days 天吃了 $total 顿 · 最常吃：$topName"

    // 主题跟随系统（1.3.0 起主题即明暗）
    const val THEME_SYSTEM = "跟随系统"

    // 小组件与封面
    const val WIDGET_DECIDE = "抽一张，定这一味"
    const val WIDGET_RATED = "已记录，去 App 里评价"
    const val WIDGET_PICK = "我来帮你挑，不纠结"
    const val PLACEHOLDER_FIRST_CHAR = "饭"
    fun coverDescText(name: String) = "$name 的封面"

    fun mealLabel(bit: Int): String {
        if (bit == MealBits.NONE) return MEAL_ANY
        val labels = MealBits.ALL.filter { bit and it != 0 }.map {
            when (it) {
                MealBits.BREAKFAST -> MEAL_BREAKFAST
                MealBits.LUNCH -> MEAL_LUNCH
                MealBits.DINNER -> MEAL_DINNER
                else -> MEAL_LATE_NIGHT
            }
        }
        return if (labels.isEmpty()) MEAL_ANY else labels.joinToString("、")
    }

    /** 按系统时间预选餐次，区间互斥（docs/03 §2）。 */
    fun mealForHour(hour: Int): Int = when (hour) {
        in 5..9 -> MealBits.BREAKFAST
        in 10..13 -> MealBits.LUNCH
        in 14..20 -> MealBits.DINNER
        else -> MealBits.LATE_NIGHT
    }

    private fun pick(random: Random, vararg options: String): String = options[random.nextInt(options.size)]

    // 旧拼装历史：见 ReasonProvider.display
    fun displayReason(result: RecommendResult, daysSince: Int?, random: Random, filters: FilterSelection? = null): String =
        ReasonProvider.display(result, daysSince, random, filters)
}

/** 理由策略层：Copy 只留句子，此层全权负责变体随机与回退前缀拼装。 */
object ReasonProvider {
    private fun pick(random: Random, vararg options: String): String = options[random.nextInt(options.size)]

    fun select(id: ReasonId, daysSince: Int?, random: Random, filters: FilterSelection? = null): String = when (id) {
        ReasonId.FAVORITE -> pick(random, "这是我收藏的爱吃", "我之前说过这个好吃")
        ReasonId.LAST_GOOD -> Copy.reasonText(id, daysSince)
        ReasonId.NEVER_EATEN -> Copy.reasonText(id, daysSince)
        ReasonId.LONG_UNSEEN -> {
            val days = daysSince ?: EngineConstants.LONG_UNSEEN_DAYS
            pick(random, "已经 $days 天没吃它了", "$days 天没见了，有点想它")
        }
        ReasonId.FILTER_HIT -> filterReason(filters, random)
        ReasonId.FALLBACK_REPEAT -> Copy.FALLBACK_REPEAT_TEXT
        ReasonId.EXHAUSTED_ROUND -> Copy.EXHAUSTED_ROUND_TEXT
        ReasonId.RANDOM -> pick(random, "随机命中，我不纠结了", "就是它了，我不纠结了")
    }

    private fun filterReason(filters: FilterSelection?, random: Random): String {
        val f = filters?.normalized()
        return when {
            f?.light == true -> Copy.FILTER_HIT_LIGHT
            f?.spicy == true -> Copy.FILTER_HIT_SPICY
            f?.cheap == true -> Copy.FILTER_HIT_CHEAP
            else -> pick(random, Copy.FILTER_HIT_LIGHT, Copy.FILTER_HIT_CHEAP, Copy.FILTER_HIT_SPICY)
        }
    }

    fun display(result: RecommendResult, daysSince: Int?, random: Random, filters: FilterSelection? = null): String {
        val text = select(result.reason, daysSince, random, filters)
        val prefixes = mutableListOf<String>()
        if (result.fallbackRepeat && result.reason != ReasonId.FALLBACK_REPEAT) prefixes += Copy.FALLBACK_REPEAT_PREFIX.removeSuffix("：")
        if (result.exhaustedRound && result.reason != ReasonId.EXHAUSTED_ROUND) prefixes += Copy.EXHAUSTED_ROUND_PREFIX.removeSuffix("：")
        if (prefixes.isEmpty()) return text
        return prefixes.joinToString("；") + "：" + text
    }

    fun reasonText(id: ReasonId, daysSince: Int?, random: Random, filters: FilterSelection? = null): String =
        select(id, daysSince, random, filters)
}
