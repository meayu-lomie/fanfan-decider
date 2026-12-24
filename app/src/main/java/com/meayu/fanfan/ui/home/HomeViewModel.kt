package com.meayu.fanfan.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.meayu.fanfan.FanApp
import com.meayu.fanfan.data.prefs.Settings
import com.meayu.fanfan.data.room.EatRecord
import com.meayu.fanfan.data.room.Food
import com.meayu.fanfan.domain.Copy
import com.meayu.fanfan.domain.FilterSelection
import com.meayu.fanfan.domain.MealBits
import com.meayu.fanfan.domain.RatingValue
import com.meayu.fanfan.domain.ReasonId
import com.meayu.fanfan.domain.RecommendEngine
import com.meayu.fanfan.domain.RecommendUseCase
import com.meayu.fanfan.domain.computeCategoryLastEaten
import com.meayu.fanfan.domain.RecommendOutcome
import com.meayu.fanfan.domain.EmptyCause
import com.meayu.fanfan.domain.RecommendPrefs
import com.meayu.fanfan.domain.RecommendResult
import com.meayu.fanfan.domain.ReminderBannerHolder
import com.meayu.fanfan.domain.reminderMealAt
import com.meayu.fanfan.domain.resolveInitialSelection
import com.meayu.fanfan.domain.shouldShowReminder
import com.meayu.fanfan.ui.common.Quad
import com.meayu.fanfan.domain.TakeoutResult
import com.meayu.fanfan.ui.common.TakeoutLauncher
import com.meayu.fanfan.domain.TakeoutPlatform
import com.meayu.fanfan.domain.daysSince
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.LocalTime
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class HomePhase { IDLE, REVEALING, REVEALED, CONFIRMED }

enum class FilterChipType { LIGHT, SPICY, CHEAP, ANY }

data class HomeUiState(
    val nickname: String = "",
    val mealBit: Int = MealBits.LUNCH,
    val filters: FilterSelection = FilterSelection(),
    val phase: HomePhase = HomePhase.IDLE,
    val card: RecommendResult? = null,
    val reasonText: String = "",
    val shownCount: Int = 0,
    val swapCount: Int = 0,
    val teaseText: String? = null,
    val confirmedFood: Food? = null,
    val confirmedRecordId: Long? = null,
    val sealAskFood: Food? = null,
    val undoSealFood: Food? = null,
    /** 刚在确认页做过评价的记录 id：Snackbar 的 5 秒撤销靠它。 */
    val undoRatingRecordId: Long? = null,
    val message: String? = null,
    val hasFoods: Boolean = false,
    /** 饭点提醒要显示的餐次，null 表示现在不在提醒窗口、或今天这顿已记、或今天这顿已关闭。 */
    val reminderMeal: Int? = null,
    /** 备份横幅：true 表示超过 7 天没备份且今天没被关闭过；天数供文案用。 */
    val showBackupBanner: Boolean = false,
    val backupOverdueDays: Long = 0L,
    /** 空菜单且用户没点过「放示例菜 / 跳过」时才显示一次性引导。 */
    val showStarter: Boolean = false,
)

class HomeViewModel(app: Application) : AndroidViewModel(app) {

    private val fanApp = app as FanApp
    private val foodDao = fanApp.database.foodDao()
    private val recordDao = fanApp.database.eatRecordDao()
    private val settingsStore = fanApp.settings
    private val engine = RecommendEngine()
    private val useCase = RecommendUseCase(engine)
    private val random = Random(System.currentTimeMillis())

    private var pool: List<Food> = emptyList()
    private var latestRating: Map<Long, Int> = emptyMap()
    private var latestRatingAt: Map<Long, Long> = emptyMap()
    private var prefs = RecommendPrefs()
    private var settings: Settings = Settings()
    private var lastRecords: List<EatRecord> = emptyList()
    private var lastHasFoods: Boolean = false

    private val shown = mutableSetOf<Long>()
    private var swapCount = 0
    /** 记忆只在第一次拿到偏好时应用一次，之后用户手动改的不再被回写覆盖。 */
    private var memoryApplied = false

    /** 防止连点/换一个时，旧的 0.6s 动画回调把新卡片覆盖掉 */
    private var drawToken = 0

    private val _state = MutableStateFlow(
        HomeUiState(
            mealBit = Copy.mealForHour(LocalTime.now().hour),
        ),
    )
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init {
        // 推送点开带餐次：消费后立即清掉，避免下次打开首页又被旧餐次带跑。
        viewModelScope.launch {
            fanApp.pushMeal.collect { meal ->
                if (meal != null && meal in MealBits.ALL) {
                    fanApp.pushMeal.value = null
                    shown.clear()
                    swapCount = 0
                    _state.update {
                        it.copy(mealBit = meal, phase = HomePhase.IDLE, card = null, teaseText = null)
                    }
                    saveSelection(meal, _state.value.filters)
                }
            }
        }
        viewModelScope.launch {
            combine(
                foodDao.observeAll(),
                recordDao.observeLatestRatings(),
                settingsStore.flow,
                recordDao.observeAll(),
            ) { foods, ratings, s, records -> Quad(foods, ratings, s, records) }
                .collect { (foods, ratings, s, records) ->
                    pool = foods
                    latestRating = ratings.associate { it.foodId to it.rating }
                    latestRatingAt = ratings.associate { it.foodId to (it.ratedAt ?: 0L) }
                    settings = s
                    prefs = RecommendPrefs(
                        maxSpicy = s.maxSpicy,
                        maxPrice = s.maxPrice,
                        avoidRepeatDays = s.avoidRepeatDays,
                        tabooWords = s.dietTaboo.split(',', '，', '、')
                            .map { it.trim() }
                            .filter { it.isNotEmpty() },
                    )
                    if (!memoryApplied) {
                        memoryApplied = true
                        val remembered = resolveInitialSelection(
                            lastMealBit = s.lastMealBit,
                            lastDate = s.lastMealDate,
                            today = LocalDate.now().toString(),
                            rememberCrossDay = s.rememberCrossDay,
                            lastLight = s.lastFilterLight,
                            lastSpicy = s.lastFilterSpicy,
                            lastCheap = s.lastFilterCheap,
                            lastAny = s.lastFilterAny,
                        )
                        if (remembered != null) {
                            _state.update {
                                it.copy(
                                    mealBit = remembered.mealBit,
                                    filters = remembered.filters,
                                )
                            }
                        }
                    }
                    val hasFoods = foods.any { f -> !f.isBlocked }
                    lastRecords = records
                    lastHasFoods = hasFoods
                    val reminderMeal = computeReminderMeal(s, records, hasFoods)
                    // 横幅只在有值得保的数据时才出：从未备份但已有吃饭记录，或上次备份超过 7 天；
                    // 刚装好只有种子菜、还没吃过一顿的，不催。计算口径和分钟刷新共用一个函数，不各写一份。
                    val (showBackupBanner, backupOverdueDays) = computeBackupBanner(s, records)
                    _state.update {
                        it.copy(
                            nickname = s.nickname,
                            hasFoods = hasFoods,
                            reminderMeal = reminderMeal,
                            showBackupBanner = showBackupBanner,
                            backupOverdueDays = backupOverdueDays,
                            showStarter = !hasFoods && !s.starterPackOffered,
                        )
                    }
                }
        }
    }

    // ---------------- 用户动作 ----------------

    fun decide() {
        if (!_state.value.hasFoods) {
            _state.update { it.copy(message = Copy.EMPTY_LIBRARY) }
            return
        }
        shown.clear()
        swapCount = 0
        draw()
    }

    fun swap() {
        swapCount += 1
        draw()
    }

    fun confirm() {
        val card = _state.value.card ?: return
        // 先作废可能还在路上的延迟揭示回调，再复核卡片：用户可能在结果卡阶段切到食物库，
        // 把这道菜删掉或封印了，直接按陈旧卡片写库会产生悬空记录或“永不推荐却被记录”的记录。
        drawToken += 1
        viewModelScope.launch {
            val fresh = foodDao.getById(card.food.id)
            if (fresh == null || fresh.isBlocked) {
                _state.update {
                    it.copy(
                        phase = HomePhase.IDLE,
                        card = null,
                        message = Copy.WIDGET_FOOD_GONE,
                    )
                }
                return@launch
            }
            val now = System.currentTimeMillis()
            val meal = _state.value.mealBit.takeIf { it != MealBits.NONE }
                ?: Copy.mealForHour(LocalTime.now().hour)
            runCatching {
                fanApp.database.withTransaction {
                    val recordId = recordDao.insert(
                        EatRecord(
                            foodId = card.food.id,
                            mealType = meal,
                            eatenAt = now,
                            rating = RatingValue.NONE,
                            ratedAt = null,
                        ),
                    )
                    foodDao.markEaten(card.food.id, now)
                    recordId
                }
            }.onSuccess { recordId ->
                _state.update {
                    it.copy(
                        phase = HomePhase.CONFIRMED,
                        confirmedFood = card.food,
                        confirmedRecordId = recordId,
                        undoRatingRecordId = null,
                        teaseText = null,
                    )
                }
            }.onFailure {
                _state.update { it.copy(message = Copy.WRITE_FAILED) }
            }
        }
    }

    fun rate(rating: Int) {
        val recordId = _state.value.confirmedRecordId ?: return
        val food = _state.value.confirmedFood ?: return
        viewModelScope.launch {
            runCatching {
                recordDao.updateRating(recordId, rating, System.currentTimeMillis())
            }.onSuccess {
                if (rating == RatingValue.NEVER) {
                    _state.update { it.copy(sealAskFood = food) }
                } else {
                    // 好吃/一般以前直接回首页，没有任何“已记录”反馈，用户会怀疑到底存没存上。
                    // resetToIdle 不清 message，所以先写提示再回首页，Snackbar 能正常弹出来。
                    val feedback = if (rating == RatingValue.GOOD) Copy.RATED_GOOD else Copy.RATED_SOSO
                    _state.update { it.copy(message = feedback, undoRatingRecordId = recordId) }
                    resetToIdle()
                }
            }.onFailure {
                _state.update { it.copy(message = Copy.RATE_SAVE_FAILED) }
            }
        }
    }

    fun later() = resetToIdle()

    fun answerSeal(seal: Boolean) {
        val food = _state.value.sealAskFood
        val recordId = _state.value.confirmedRecordId
        viewModelScope.launch {
            if (seal && food != null) {
                runCatching { foodDao.setBlocked(food.id, true) }
                    .onSuccess {
                        // 评价后封印也给撤销入口：resetToIdle 不清 message 与 undo 字段。
                        _state.update {
                            it.copy(
                                undoSealFood = food,
                                undoRatingRecordId = null,
                                message = Copy.sealedText(food.name),
                            )
                        }
                        resetToIdle()
                    }
                    .onFailure {
                        // 封印失败时不要关对话框、不要假装已封印，让用户能再点一次。
                        _state.update { it.copy(message = Copy.SEAL_FAILED) }
                    }
            } else {
                // 只评价不封印：同样给 5 秒撤销入口，误触“不想再吃”还能改回未评。
                _state.update {
                    it.copy(
                        message = if (recordId != null) Copy.RATED_NEVER else null,
                        undoRatingRecordId = recordId,
                    )
                }
                resetToIdle()
            }
        }
    }

    /** 撤销刚才在确认页给出的评价（好吃/一般/不想再吃），记录保留并回到未评。 */
    fun undoRating() {
        val recordId = _state.value.undoRatingRecordId ?: return
        viewModelScope.launch {
            runCatching { recordDao.clearRating(recordId) }
                .onSuccess { _state.update { it.copy(undoRatingRecordId = null, message = null) } }
                .onFailure { _state.update { it.copy(message = Copy.RATE_SAVE_FAILED) } }
        }
    }

    fun clearUndoRating() {
        _state.update { it.copy(undoRatingRecordId = null) }
    }

    /** 撤销最近一次封印：只解封，不恢复已消失的卡片，用户可重新点“抽一张”。 */
    fun undoSeal() {
        val food = _state.value.undoSealFood ?: return
        viewModelScope.launch {
            runCatching { foodDao.setBlocked(food.id, false) }
                .onSuccess { _state.update { it.copy(undoSealFood = null, message = null) } }
                .onFailure {
                    // 解封失败时撤销入口必须留着，否则用户连重试的入口都没了。
                    _state.update { it.copy(message = Copy.UNSEAL_FAILED) }
                }
        }
    }

    fun toggleFavorite(food: Food) {
        viewModelScope.launch {
            // 不要直接用传进来的陈旧对象取反：中途在别处改过收藏态时，取反结果会和库里最新值相反。
            val fresh = foodDao.getById(food.id) ?: return@launch
            runCatching { foodDao.setFavorite(food.id, !fresh.isFavorite) }
                .onSuccess {
                    _state.update { st ->
                        val updated = st.card?.let { current ->
                            if (current.food.id == food.id) {
                                current.copy(food = current.food.copy(isFavorite = !fresh.isFavorite))
                            } else {
                                current
                            }
                        }
                        st.copy(card = updated)
                    }
                }
                .onFailure { _state.update { it.copy(message = Copy.FAVORITE_UPDATE_FAILED) } }
        }
    }

    fun sealFromCard(food: Food) {
        drawToken += 1
        viewModelScope.launch {
            runCatching { foodDao.setBlocked(food.id, true) }
                .onSuccess {
                    shown.remove(food.id)
                    _state.update {
                        it.copy(
                            phase = HomePhase.IDLE,
                            card = null,
                            undoSealFood = food,
                            message = Copy.sealedText(food.name),
                            reasonText = "",
                            shownCount = 0,
                            teaseText = null,
                        )
                    }
                }
                .onFailure { _state.update { it.copy(message = Copy.SEAL_FAILED) } }
        }
    }

    fun selectMeal(bit: Int) {
        if (bit == _state.value.mealBit) return
        drawToken += 1
        shown.clear()
        swapCount = 0
        _state.update {
            it.copy(mealBit = bit, phase = HomePhase.IDLE, card = null, teaseText = null)
        }
        saveSelection(bit, _state.value.filters)
    }

    private fun saveSelection(mealBit: Int, filters: FilterSelection) {
        viewModelScope.launch {
            runCatching {
                settingsStore.saveLastSelection(
                    mealBit = mealBit,
                    light = filters.light,
                    spicy = filters.spicy,
                    cheap = filters.cheap,
                    any = filters.any,
                    date = LocalDate.now().toString(),
                )
            }
        }
    }

    fun toggleFilter(type: FilterChipType) {
        val current = _state.value.filters
        val next = when (type) {
            FilterChipType.ANY -> if (current.any) FilterSelection() else FilterSelection(any = true)
            FilterChipType.LIGHT -> if (current.light) {
                current.copy(light = false)
            } else {
                current.copy(light = true, spicy = false, any = false)
            }
            FilterChipType.SPICY -> if (current.spicy) {
                current.copy(spicy = false)
            } else {
                current.copy(spicy = true, light = false, any = false)
            }
            FilterChipType.CHEAP -> if (current.cheap) {
                current.copy(cheap = false)
            } else {
                current.copy(cheap = true, any = false)
            }
        }
        drawToken += 1
        shown.clear()
        swapCount = 0
        _state.update {
            it.copy(filters = next, phase = HomePhase.IDLE, card = null, teaseText = null, reasonText = "")
        }
        saveSelection(_state.value.mealBit, next)
    }

    /**
     * 一次性示例包：导入 10 条自定义菜（seedKey=null，不会被启动清理误删），
     * 按已有名字去重。放完就落 starterPackOffered 标记，按钮不再出现——兑现「删了不会回来」。
     */
    fun importStarter() {
        viewModelScope.launch {
            var inserted = 0
            var marked = false
            runCatching {
                val now = System.currentTimeMillis()
                fanApp.database.withTransaction {
                    val existingNames = fanApp.database.foodDao().allOnce().map { it.name }.toSet()
                    val fresh = com.meayu.fanfan.domain.StarterPack.filterNew(existingNames)
                        .map { it.copy(createdAt = now) }
                    if (fresh.isNotEmpty()) {
                        fanApp.database.foodDao().insertAll(fresh)
                        inserted = fresh.size
                    }
                    settingsStore.setStarterPackOffered(true)
                    marked = true
                }
            }.onSuccess {
                _state.update { it.copy(showStarter = false, message = Copy.STARTER_ADDED) }
            }.onFailure {
                _state.update { it.copy(message = Copy.SAVE_FAILED) }
            }
            if (!marked) { /* 事务内失败时不留下半标记，按钮继续在 */ }
            if (inserted > 0 && !marked) { /* 同事务已保证一致，此处仅作冗余提示留存 */ }
        }
    }

    /** 跳过示例包引导：同样落标记，不再重复弹。 */
    fun dismissStarter() {
        viewModelScope.launch {
            runCatching { settingsStore.setStarterPackOffered(true) }
                .onSuccess { _state.update { it.copy(showStarter = false) } }
                .onFailure { _state.update { it.copy(message = Copy.CLOSE_FAILED) } }
        }
    }

    /** 提醒横幅上的“就抽{餐次}”：先切到提醒的那顿，再走正常抽签流程。 */
    fun decideReminder() {
        val meal = _state.value.reminderMeal ?: return
        shown.clear()
        swapCount = 0
        _state.update {
            it.copy(mealBit = meal, phase = HomePhase.IDLE, card = null, teaseText = null)
        }
        // 提醒切餐次和手动切餐次一样写记忆，否则下次打开首页不会停在提醒的那顿。
        saveSelection(meal, _state.value.filters)
        decide()
    }

    /** 提醒横幅上的“稍后再说”：只关今天这顿，晚饭窗口到了还会再提醒。 */
    /** 结果卡上的外卖入口（0.9.4 起三个独立按钮）：只搜菜名，不下单；
     * 点哪个平台就只试哪个平台，打不开不跳去别的平台，只复制菜名并提示。 */
    fun openTakeout(platform: TakeoutPlatform) {
        val food = _state.value.card?.food ?: return
        val result = TakeoutLauncher.openPlatform(fanApp, platform, food.name)
        val message = when (result) {
            TakeoutResult.OPENED_SHANGOU_COPIED -> Copy.TAKEOUT_SHANGOU_COPIED
            TakeoutResult.OPENED_SHANGOU -> Copy.TAKEOUT_SHANGOU_NOT_COPIED
            TakeoutResult.COPIED_ONLY -> when (platform) {
                TakeoutPlatform.MEITUAN -> Copy.TAKEOUT_MEITUAN_MISSING
                TakeoutPlatform.JD -> Copy.TAKEOUT_JD_MISSING
                TakeoutPlatform.SHANGOU -> Copy.TAKEOUT_SHANGOU_MISSING
            }
            TakeoutResult.COPY_FAILED -> Copy.TAKEOUT_PLATFORM_COPY_FAILED
            else -> null
        }
        if (message != null) _state.update { it.copy(message = message) }
    }

    /** 备份横幅“分享最新备份”：没有内部备份就先现做一份，再走系统分享；失败给一条提示。 */
    private var sharingBackup = false

    fun shareLatestBackup() {
        // 连续点按会连续弹出多个分享选择器，先挡住第二次。
        if (sharingBackup) return
        sharingBackup = true
        viewModelScope.launch {
            try {
                val result = com.meayu.fanfan.data.backup.BackupRepository(fanApp, fanApp.database, fanApp.settings)
                    .shareLatestBackup()
                if (result.isFailure) {
                    _state.update { it.copy(message = Copy.BACKUP_SHARE_FAILED) }
                }
            } finally {
                sharingBackup = false
            }
        }
    }

    /** 备份横幅“稍后再说”：只关今天，明天还会再提醒，直到真的备了一份。 */
    fun dismissBackupBanner() {
        viewModelScope.launch {
            runCatching {
                settingsStore.setBackupBannerDismissedDate(LocalDate.now().toString())
            }.onFailure { _state.update { it.copy(message = Copy.CLOSE_FAILED) } }
        }
    }

    fun dismissReminder() {
        val meal = _state.value.reminderMeal ?: return
        viewModelScope.launch {
            runCatching {
                settingsStore.saveDismissedReminder(meal, LocalDate.now().toString())
            }.onFailure { _state.update { it.copy(message = Copy.CLOSE_FAILED) } }
        }
    }

    /** 首页开着跨过饭点窗口时，1 分钟的定时刷新靠它重新算横幅，不用等数据库变化。 */
    fun refreshReminder() {
        // 分钟刷新不只算饭点横幅：跨午夜后备份横幅的“今天已关闭”也该重新算，
        // 跨过 7 天后也该新出现，不能等下一次数据库变化才刷新。
        val (showBackup, overdue) = computeBackupBanner(settings, lastRecords)
        _state.update {
            it.copy(
                reminderMeal = computeReminderMeal(settings, lastRecords, lastHasFoods),
                showBackupBanner = showBackup,
                backupOverdueDays = overdue,
            )
        }
    }

    private fun computeBackupBanner(s: Settings, records: List<EatRecord>) =
        ReminderBannerHolder.computeBackupBanner(s, records)

    private fun computeReminderMeal(s: Settings, records: List<EatRecord>, hasFoods: Boolean) =
        ReminderBannerHolder.computeReminderMeal(s, records, hasFoods)

    fun consumeMessage() {
        // 只清消息本身：上一条封印提示的撤销入口不能因为新消息到来就提前过期，
        // 否则用户还没点撤销，入口就被另一条提示吃掉了。
        _state.update { it.copy(message = null) }
    }

    /** 撤销入口明确过期时调用（例如用户重新开始一轮决定后）。 */
    fun clearUndoSeal() {
        _state.update { it.copy(undoSealFood = null) }
    }

    // ---------------- 内部 ----------------

    private fun draw() {
        val token = ++drawToken
        val now = System.currentTimeMillis()
        val outcome = useCase.decide(
            pool = pool,
            records = lastRecords,
            mealBit = _state.value.mealBit,
            filters = _state.value.filters,
            prefs = prefs,
            shown = shown,
            now = now,
            latestRating = latestRating,
            latestRatingAt = latestRatingAt,
        )

        when (outcome) {
            is RecommendOutcome.Hit -> {
                val result = outcome.result
                shown.add(result.food.id)
                val text = Copy.displayReason(
                    result = result,
                    daysSince = daysSince(result.food.lastEatenAt, now),
                    random = random,
                    filters = _state.value.filters,
                )
                val tease = if (swapCount > com.meayu.fanfan.domain.EngineConstants.TEASE_AFTER_SWAPS) {
                    Copy.tease(random)
                } else {
                    null
                }
                _state.update {
                    it.copy(
                        phase = HomePhase.REVEALING,
                        card = result,
                        reasonText = text,
                        shownCount = shown.size,
                        swapCount = swapCount,
                        teaseText = tease,
                    )
                }
                viewModelScope.launch {
                    delay(REVEAL_DURATION_MS)
                    // 双重校验：令牌对上，且阶段仍是 REVEALING，才揭示。
                    // 只靠令牌不够：confirm/selectMeal 等动作若忘了递增令牌，旧回调仍会覆盖新状态。
                    if (token == drawToken && _state.value.phase == HomePhase.REVEALING) {
                        _state.update { it.copy(phase = HomePhase.REVEALED) }
                    }
                }
            }

            is RecommendOutcome.EmptyPool -> {
                val cause = outcome.cause
                val filters = _state.value.filters
                val message = when (cause) {
                    EmptyCause.NO_FOOD -> Copy.EMPTY_LIBRARY
                    EmptyCause.ALL_BLOCKED -> Copy.EMPTY_LIBRARY
                    EmptyCause.TABOO_FULL_HIT -> Copy.EMPTY_TABOO_FULL
                    EmptyCause.TABOO_OR_OTHER -> if (!filters.isEmpty) Copy.EMPTY_FILTER else Copy.EMPTY_MEAL
                    EmptyCause.SOFT_FULL_EXCLUDE -> Copy.EMPTY_SOFT
                    EmptyCause.FILTER_FULL_EXCLUDE -> Copy.EMPTY_FILTER
                }
                // 失败分支必须清卡片、回 IDLE：否则界面还留着上一张卡且“就这个”可用，
                // Snackbar 却说没有可选的，提示和界面直接矛盾。
                _state.update {
                    it.copy(
                        message = message,
                        phase = HomePhase.IDLE,
                        card = null,
                        reasonText = "",
                        teaseText = null,
                    )
                }
            }

            RecommendOutcome.AllSoftExcluded ->
                _state.update {
                    it.copy(
                        message = Copy.EMPTY_SOFT,
                        phase = HomePhase.IDLE,
                        card = null,
                        reasonText = "",
                        teaseText = null,
                    )
                }
        }
    }

    /** 抽签动效期间点一下跳过：直接把阶段推到 REVEALED；旧的延时回调看到阶段不是 REVEALING 会自动放弃。 */
    fun skipReveal() {
        if (_state.value.phase == HomePhase.REVEALING) {
            _state.update { it.copy(phase = HomePhase.REVEALED) }
        }
    }

    private fun resetToIdle() {
        drawToken += 1
        shown.clear()
        swapCount = 0
        _state.update {
            it.copy(
                phase = HomePhase.IDLE,
                card = null,
                confirmedFood = null,
                confirmedRecordId = null,
                sealAskFood = null,
                teaseText = null,
                reasonText = "",
                shownCount = 0,
                swapCount = 0,
            )
        }
    }

    private companion object {
        const val REVEAL_DURATION_MS = 600L
    }
}
