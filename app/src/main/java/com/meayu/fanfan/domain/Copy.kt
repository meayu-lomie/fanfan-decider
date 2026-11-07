package com.meayu.fanfan.domain

import kotlin.random.Random

/**
 * 文案库。第一人称口吻：说话的人是我（使用者本人），不再是送礼方对“TA”说话。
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
    const val EDIT = "编辑"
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
    const val HOME_GREETING_EMPTY = "吃啥呢"
    fun homeGreeting(nickname: String) = "吃啥呢，$nickname"
    const val HOME_MEAL_TITLE = "餐次"
    const val HOME_FILTER_TITLE = "筛选（清淡与能吃辣只能二选一）"
    fun homeSubtitleLine(dateText: String, mealText: String) = "$dateText · 这一顿是$mealText"
    const val QUICK_DECIDE = "随便吃一个"
    const val BROWSE_MENU = "看看菜单"
    const val SHARE_LATEST_BACKUP = "分享最新备份"
    const val SHARE_BACKUP_CHOOSER = "分享我的备份"
    const val DECIDE_FOR_ME = "帮我决定"
    const val REMINDER_DECIDE = "先切餐次帮我决定"
    const val HOME_EMPTY_DECIDE = "还没想好？点下面的「帮我决定」"
    const val HOME_EMPTY_ADD = "我的菜单还是空的\n先去食物库加几个爱吃的"
    const val GO_ADD = "去添加"
    const val BRAND_LABEL = "店"
    fun shownCount(shown: Int, swaps: Int) = "已展示 $shown 个 · 本轮已换 $swaps 次"
    const val DECIDE_THIS = "就这个"
    const val SWAP_ONE = "换一个"
    const val CONFIRMED_TEXT = "就吃这个！"
    const val RATE_PROMPT = "吃完了，我来评一下"

    // 食物编辑
    const val FOOD_ADD_TITLE = "添加食物"
    const val FOOD_EDIT_TITLE = "编辑食物"
    const val FOOD_NAME_LABEL = "名字（必填）"
    const val COVER_TITLE = "封面"
    const val SELECT_COVER = "选择封面"
    const val CHANGE_COVER = "更换封面"
    const val REMOVE_COVER = "移除封面"
    const val COVER_HINT = "图片只存在这台手机，不会联网上传；备份是带封面的 zip 包，换设备导入后封面会一起回来，不用重新选图。"
    const val CATEGORY_TITLE = "分类"
    const val MEAL_TYPES_TITLE = "适合餐次（不选=不限）"
    const val FOOD_KIND_TITLE = "类型"
    const val FOOD_KIND_DISH = "菜品"
    const val FOOD_KIND_BRAND = "店"
    const val TAG_TITLE = "标签"
    const val TAG_HINT = "只用于搜索，辣不辣、贵不贵看下面两档"
    const val TAG_ADD_LABEL = "回车添加"
    fun spicyTitle(label: String) = "辣度：$label"
    fun priceTitle(label: String) = "价格：$label"
    const val SEAL_SWITCH_LABEL = "永久封印"
    const val SEAL_SWITCH_DESC = "永不推荐，但保留历史"
    const val DELETE_FOOD_TITLE = "删除这道菜？"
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
    const val SEAL_FAILED = "封印失败，再试一次？"
    const val UNSEAL_FAILED = "解封失败，再试一次？"
    fun sealedText(name: String) = "已封印：$name"
    const val FAVORITE_UPDATE_FAILED = "收藏没改上，再试一次？"
    const val CLOSE_FAILED = "没关上，再试一次？"

    // 可选示例包（新装空菜单 10 条，可跳过；只放一次）
    const val STARTER_TITLE = "先放 10 道示例菜，我自己删"
    const val STARTER_DESC = "只帮你起步，删了不会回来"
    const val STARTER_SKIP = "不用，我自己加"
    const val STARTER_ADDED = "示例菜放好了，删掉就当没来过"

    // 食物库
    const val SEARCH_HINT = "搜名字、标签或分类"
    fun allCategoriesText(total: Int) = "全部分类 $total"
    fun categoryText(label: String) = "分类：$label"
    const val TAB_ALL = "全部"
    const val TAB_FAVORITE = "我的爱吃清单"
    const val TAB_SEALED = "永久封印"
    const val EMPTY_FOODS = "我的菜单还是空的，点右下角加一个"
    fun emptySearchText(query: String) = "没有搜到“$query”，换个词试试？"
    fun emptyFavoriteCategoryText(category: String) = "“$category”里还没有收藏的爱吃，换个分类看看？"
    fun emptySealedCategoryText(category: String) = "“$category”里还没有封印的食物，换个分类看看？"
    const val EMPTY_FAVORITE_TAB = "我还没有收藏的爱吃，去首页点一下爱心吧"
    const val EMPTY_SEALED_TAB = "我还没有封印任何食物"
    const val EMPTY_ONLY_SEALED = "我的菜单里只剩下被封印的食物了，去“永久封印”里看看？"
    const val EMPTY_CATEGORY = "这个分类下还没有东西，换个分类看看？"
    const val BRAND_SUFFIX = " · 店"

    /** 列表/卡片上用的小标签，不带分隔符。 */
    const val BRAND_TAG = "店"
    const val ADD_TO_KITCHEN = "进小厨房"
    fun alreadyInKitchenText(name: String) = "小厨房里已经有${name}了"
    const val ADDED_TO_KITCHEN = "已加入小厨房，去小厨房里补做法吧"
    const val ADD_TO_KITCHEN_FAILED = "加入小厨房失败，再试一次？"

    // 历史
    const val HEATMAP_TITLE = "最近 84 天热力"
    const val CLEAR_HEAT_FILTER = "清除日期筛选"
    const val HEAT_SELECTED_SUFFIX = "，已选中"
    fun heatCellDesc(month: Int, day: Int, count: Int) = "$month 月 $day 日，记了 $count 顿"
    const val HISTORY_EMPTY = "我还没有记录，去首页决定一顿吧"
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
    const val DISH_NAME_LABEL = "菜名"
    const val WHO_COOKS = "谁会做"
    const val CHEF_ME = "我会"
    const val CHEF_PARTNER = "对象会"
    const val CHEF_BOTH = "两个都会"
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
    const val KITCHEN_TITLE = "我们的小厨房"
    const val KITCHEN_SUBTITLE = "只存我们会做的菜，不含外卖和店"
    fun kitchenSummaryText(dishes: Int, cookedTotal: Int) = "我家小厨房：$dishes 道菜，共做过 $cookedTotal 次"
    fun chefCountsText(me: Int, partner: Int, both: Int) = "我会 $me 道 · 对象会 $partner 道 · 两个都会 $both 道"
    fun topDishText(name: String, cookedCount: Int) = "拿手菜：$name（已做 $cookedCount 次）"
    const val COOK_TONIGHT = "今晚自己做"
    fun dishMinutesText(minutes: Int) = " · 约${minutes}分钟"
    fun dishCookedText(count: Int) = " · 已做${count}次"
    fun ingredientsText(text: String) = "食材：$text"
    const val COOK_THIS = "就做这个"
    const val SEARCH_DISH_HINT = "搜菜名或食材"
    const val KITCHEN_EMPTY = "小厨房还是空的，点右下角加一道会做的菜"
    const val KITCHEN_EMPTY_HINT = "小厨房还是空的，先加一道会做的菜"
    const val KITCHEN_TABOO_HINT = "小厨房里的菜都撞上我俩的忌口了，换个忌口或加道菜吧"
    fun cookedTonightText(name: String) = "记下了，今晚就做$name"

    // 饭点推送（通知渠道与横幅）
    const val NOTIFICATION_CHANNEL_NAME = "饭点提醒"
    const val NOTIFICATION_CHANNEL_DESC = "到饭点了，提醒我决定这顿吃什么"

    // 设置
    const val APPEARANCE_TITLE = "外观"
    const val COLOR_SCHEME_LABEL = "配色"
    // 字体（1.0.0）：三款都打包在 res/font，不联网下载。
    const val FONT_TITLE = "字体"
    const val FONT_DESC = "字体都打包在 App 里，不联网下载；生僻字会自动回退到系统字体"
    const val FONT_SYSTEM = "系统默认"
    const val FONT_KUAILE = "快乐体"
    const val FONT_PREVIEW = "吃啥呢 番茄鸡蛋面"
    const val FONT_SELECTED = "已选中"
    const val DARK_MODE_LABEL = "明暗"
    const val NICKNAME_TITLE = "我的称呼"
    const val NICKNAME_LABEL = "称呼"
    const val TASTE_TITLE = "口味偏好"
    const val SPICY_MAX_LABEL = "辣度上限"
    const val BUDGET_MAX_LABEL = "预算上限"
    const val TABOO_TITLE = "忌口（比如香菜、葱）"
    const val PARTNER_TABOO_TITLE = "对象的忌口（小厨房做出来是两个人一起吃的，两边都要避）"
    const val RECOMMEND_TITLE = "推荐"
    const val AVOID_REPEAT_LABEL = "避免重复"
    fun avoidRepeatText(days: Int) = if (days == 0) "不排除" else "$days 天"
    const val REMEMBER_ACROSS_LABEL = "跨天也记住上次的选择"
    const val PUSH_TITLE = "饭点推送"
    const val PUSH_SWITCH_LABEL = "饭点推送提醒"
    const val NOTIFICATION_OFF_HINT = "通知权限已关，推送不会弹出；去系统设置打开通知后，推送开关不用重开，下次到点就会提醒。"
    const val NOTIFICATION_DENIED_HINT = "通知权限被拒绝了，推送保持关闭；想用推送，去系统设置里打开通知，再回来打开这个开关。"
    const val DATA_TITLE = "数据"
    const val EXPORT_BACKUP = "导出备份"
    const val IMPORT_BACKUP = "导入备份"
    const val LAST_BACKUP_NEVER = "上次备份：从来没备过"
    fun lastBackupText(dateText: String) = "上次备份：$dateText"
    const val ABOUT_TITLE = "关于"
    fun versionText(name: String) = "版本 $name"
    const val BACKUP_NOTE = "备份是明文 zip（里面是 JSON 和封面图），存到我自己的网盘或电脑就好，别随手发群"
    const val IMPORT_TITLE = "导入备份？"
    const val IMPORT_TEXT = "会覆盖当前全部数据（含吃饭历史），这一步不可撤销。"
    const val PUSH_SCHEDULE_FAILED = "推送排班失败，开关已恢复原状态"
    const val PUSH_MEAL_FAILED = "推送排班失败，餐次选择已恢复原状态"

    // 拍照同步（R2 上传，0.9.13）：第一人称；纯英文/技术内容（Account ID 等）保留原文。
    const val PHOTO_SYNC_TITLE = "拍照同步"
    const val PHOTO_SYNC_DESC = "把照片传到 R2，岁岁念会拉走并删掉远端；只在你点上传时联网，配置只存在这台手机上。"
    const val R2_ACCOUNT_ID_LABEL = "Account ID"
    const val R2_ACCOUNT_ID_HINT = "32 位十六进制"
    const val R2_KEY_ID_LABEL = "Access Key ID"
    const val R2_SECRET_LABEL = "Secret Access Key"
    const val R2_SECRET_HINT = "只存在这台手机，不会进备份，也不会同步"
    const val R2_BUCKET_LABEL = "Bucket"
    const val R2_PREFIX_LABEL = "前缀（以 / 结尾）"
    const val R2_PREFIX_HINT = "fanfan/"
    const val R2_PICK_PHOTO = "选择照片上传"
    const val R2_EXPAND = "高级设置"
    const val R2_COLLAPSE = "收起高级设置"
    const val R2_UPLOADING = "正在上传…"
    const val R2_UPLOADED = "传好了，岁岁念那边拉走后会删掉远端"
    const val R2_ALREADY_UPLOADED = "这张已经传过了"
    const val R2_PENDING_TEXT_ONE = "还有 1 张待重传"
    fun r2PendingText(count: Int) = if (count <= 1) R2_PENDING_TEXT_ONE else "还有 $count 张待重传"
    const val R2_RETRY = "立即重传"
    const val R2_CANCEL_PENDING = "放弃这张"
    const val R2_FAILED = "传失败了，照片留着，下次打开 App 会再试"
    const val R2_NOT_CONFIGURED = "先把上面的 R2 配置填完"
    const val R2_FILE_UNSUPPORTED = "这个格式传不过去（只支持 jpg、png、webp、gif、heic）"
    const val R2_FILE_TOO_BIG = "这张超过 256MB，传不了"
    const val R2_READ_FAILED = "这张图读不了，换一张试试？"
    const val R2_LARGE_TITLE = "这张比较大"
    fun r2LargeText(sizeText: String) = "这张约 $sizeText，手机流量上传会比较慢，确定传吗？"
    const val R2_LARGE_OK = "继续传"
    const val R2_LARGE_CANCEL = "算了"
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
    const val HISTORY_STREAK_UNIT = "连续天"

    // 主题（移动端设置页显示用；枚举 label 仅作内部标识，不再是显示文案的事实源）
    const val THEME_MIST = "雾蓝"
    const val THEME_DAIQING = "黛青"
    const val THEME_DUSK = "暮紫"
    const val THEME_TURQUOISE = "松石"
    const val THEME_AMBER = "琥珀"
    const val THEME_GRAPHITE = "石墨"
    const val THEME_PINK = "浅粉"
    const val THEME_WALLPAPER = "跟随壁纸"
    const val THEME_WALLPAPER_HINT = "仅安卓 12 及以上跟随壁纸，低版本回退雾蓝"
    const val THEME_SYSTEM = "跟随系统"
    const val THEME_LIGHT = "浅色"
    const val THEME_DARK = "深色"

    // 小组件与封面
    const val WIDGET_CONFIRMED = "就吃这个！"
    const val WIDGET_GREETING = "今天吃什么呀"
    const val WIDGET_DECIDE = "点一下，帮我决定"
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
