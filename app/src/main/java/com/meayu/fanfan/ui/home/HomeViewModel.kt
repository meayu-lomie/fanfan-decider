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
import com.meayu.fanfan.domain.RecommendOutcome
import com.meayu.fanfan.domain.RecommendPrefs
import com.meayu.fanfan.domain.RecommendResult
import com.meayu.fanfan.domain.daysSince
import java.time.LocalDate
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
    val nickname: String = "宝",
    val dailyCopy: String = "",
    val mealBit: Int = MealBits.LUNCH,
    val filters: FilterSelection = FilterSelection(),
    val phase: HomePhase = HomePhase.IDLE,
    val card: RecommendResult? = null,
    val reasonText: String = "",
    val shownCount: Int = 0,
    val swapCount: Int = 0,
    val teazeText: String? = null,
    val confirmedFood: Food? = null,
    val confirmedRecordId: Long? = null,
    val sealAskFood: Food? = null,
    val message: String? = null,
    val hasFoods: Boolean = false,
)

class HomeViewModel(app: Application) : AndroidViewModel(app) {

    private val fanApp = app as FanApp
    private val foodDao = fanApp.database.foodDao()
    private val recordDao = fanApp.database.eatRecordDao()
    private val settingsStore = fanApp.settings
    private val engine = RecommendEngine()
    private val random = Random(System.currentTimeMillis())

    private var pool: List<Food> = emptyList()
    private var latestRating: Map<Long, Int> = emptyMap()
    private var latestRatingAt: Map<Long, Long> = emptyMap()
    private var prefs = RecommendPrefs()
    private var settings: Settings = Settings()

    private val shown = mutableSetOf<Long>()
    private var swapCount = 0

    /** 防止连点/换一个时，旧的 0.6s 动画回调把新卡片覆盖掉 */
    private var drawToken = 0

    private val _state = MutableStateFlow(
        HomeUiState(
            mealBit = Copy.mealForHour(LocalTime.now().hour),
            dailyCopy = Copy.daily(LocalDate.now()),
        ),
    )
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                foodDao.observeAll(),
                recordDao.observeLatestRatings(),
                settingsStore.flow,
            ) { foods, ratings, s -> Triple(foods, ratings, s) }
                .collect { (foods, ratings, s) ->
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
                    _state.update {
                        it.copy(
                            nickname = s.nickname,
                            dailyCopy = Copy.daily(LocalDate.now()),
                            hasFoods = foods.any { f -> !f.isBlocked },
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
        viewModelScope.launch {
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
                        teazeText = null,
                    )
                }
            }.onFailure {
                _state.update { it.copy(message = "写入失败，再试一次？") }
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
                    resetToIdle()
                }
            }.onFailure {
                _state.update { it.copy(message = "评价没存上，再试一次？") }
            }
        }
    }

    fun later() = resetToIdle()

    fun answerSeal(seal: Boolean) {
        val food = _state.value.sealAskFood
        viewModelScope.launch {
            if (seal && food != null) {
                runCatching { foodDao.setBlocked(food.id, true) }
            }
            resetToIdle()
        }
    }

    fun toggleFavorite(food: Food) {
        viewModelScope.launch {
            runCatching { foodDao.setFavorite(food.id, !food.isFavorite) }
                .onSuccess {
                    _state.update { st ->
                        val updated = st.card?.let { current ->
                            if (current.food.id == food.id) {
                                current.copy(food = current.food.copy(isFavorite = !food.isFavorite))
                            } else {
                                current
                            }
                        }
                        st.copy(card = updated)
                    }
                }
        }
    }

    fun sealFromCard(food: Food) {
        viewModelScope.launch {
            runCatching { foodDao.setBlocked(food.id, true) }
                .onSuccess {
                    shown.remove(food.id)
                    _state.update {
                        it.copy(
                            phase = HomePhase.IDLE,
                            card = null,
                            message = "已封印：${food.name}",
                        )
                    }
                }
        }
    }

    fun selectMeal(bit: Int) {
        if (bit == _state.value.mealBit) return
        shown.clear()
        swapCount = 0
        _state.update {
            it.copy(mealBit = bit, phase = HomePhase.IDLE, card = null, teazeText = null)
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
        shown.clear()
        swapCount = 0
        _state.update {
            it.copy(filters = next, phase = HomePhase.IDLE, card = null, teazeText = null)
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }

    // ---------------- 内部 ----------------

    private fun draw() {
        val token = ++drawToken
        val now = System.currentTimeMillis()
        val outcome = engine.recommend(
            pool = pool,
            latestRating = latestRating,
            latestRatingAt = latestRatingAt,
            mealBit = _state.value.mealBit,
            filters = _state.value.filters,
            prefs = prefs,
            shown = shown,
            now = now,
        )

        when (outcome) {
            is RecommendOutcome.Hit -> {
                val result = outcome.result
                shown.add(result.food.id)
                val reason = Copy.reason(
                    id = result.reason,
                    daysSince = daysSince(result.food.lastEatenAt, now),
                    random = random,
                )
                val text = if (result.fallbackRepeat) {
                    Copy.FALLBACK_REPEAT_PREFIX + reason
                } else {
                    reason
                }
                val teaze = if (swapCount > com.meayu.fanfan.domain.EngineConstants.TEAZE_AFTER_SWAPS) {
                    Copy.teaze(random)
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
                        teazeText = teaze,
                    )
                }
                viewModelScope.launch {
                    delay(REVEAL_DURATION_MS)
                    if (token == drawToken) {
                        _state.update { it.copy(phase = HomePhase.REVEALED) }
                    }
                }
            }

            RecommendOutcome.EmptyPool -> {
                val filters = _state.value.filters
                val message = when {
                    pool.none { !it.isBlocked } -> Copy.EMPTY_LIBRARY
                    !filters.isEmpty -> Copy.EMPTY_FILTER
                    _state.value.mealBit != MealBits.NONE -> Copy.EMPTY_MEAL
                    else -> Copy.EMPTY_LIBRARY
                }
                _state.update { it.copy(message = message) }
            }

            RecommendOutcome.AllSoftExcluded ->
                _state.update { it.copy(message = Copy.EMPTY_SOFT) }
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
                teazeText = null,
                shownCount = 0,
                swapCount = 0,
            )
        }
    }

    private companion object {
        const val REVEAL_DURATION_MS = 600L
    }
}
