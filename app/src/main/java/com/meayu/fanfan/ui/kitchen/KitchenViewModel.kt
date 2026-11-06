package com.meayu.fanfan.ui.kitchen

import com.meayu.fanfan.domain.Copy
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.meayu.fanfan.FanApp
import com.meayu.fanfan.data.repo.KitchenRepository
import com.meayu.fanfan.data.room.KitchenDish
import com.meayu.fanfan.domain.KitchenChef
import com.meayu.fanfan.domain.KitchenStats
import com.meayu.fanfan.domain.computeKitchenStats
import com.meayu.fanfan.domain.KitchenRecommend
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class KitchenChefFilter { ALL, ME, PARTNER, BOTH }

data class KitchenUiState(
    val query: String = "",
    val chefFilter: KitchenChefFilter = KitchenChefFilter.ALL,
    val items: List<KitchenDish> = emptyList(),
    val picked: KitchenDish? = null,
    val message: String? = null,
    val stats: KitchenStats = KitchenStats(0, emptyMap(), 0, emptyMap(), null),
)

class KitchenViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = KitchenRepository((app as FanApp).database)
    private val settingsStore = (app as FanApp).settings

    private val query = MutableStateFlow("")
    private val chefFilter = MutableStateFlow(KitchenChefFilter.ALL)
    private val picked = MutableStateFlow<KitchenDish?>(null)
    private val message = MutableStateFlow<String?>(null)
    private val shown = mutableSetOf<Long>()
    private val random = Random(System.currentTimeMillis())

    private val _state = MutableStateFlow(KitchenUiState())
    val state: StateFlow<KitchenUiState> = _state.asStateFlow()

    init {
        // 注意：kotlinx-coroutines 的 combine 只给 5 个流以内提供带类型的重载，
        // 6 个流会退化成 Array<Any?>，上一版就是这么炸的（0.9.9 构建失败）。
        // 所以设置流单独收，只更新 tabooWords，不进 combine。
        viewModelScope.launch {
            settingsStore.flow.collect { s ->
                tabooWords = (s.dietTaboo.split(',', '，', '、') + s.partnerDietTaboo.split(',', '，', '、'))
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
            }
        }
        viewModelScope.launch {
            combine(repo.observeAll(), query, chefFilter, picked, message) { dishes, q, f, p, m ->
                allDishes = dishes
                KitchenUiState(
                    query = q,
                    chefFilter = f,
                    items = filterKitchenDishes(dishes, q, f),
                    picked = p,
                    message = m,
                    stats = computeKitchenStats(dishes),
                )
            }.collect { _state.value = it }
        }
    }

    private var tabooWords: List<String> = emptyList()
    private var allDishes: List<KitchenDish> = emptyList()

    fun setQuery(value: String) { query.value = value }

    fun setChefFilter(value: KitchenChefFilter) {
        chefFilter.value = value
        shown.clear()
        picked.value = null
    }

    fun clearMessage() { message.value = null }

    /** 今晚自己做：只在当前筛选后的清单里推，不碰食物库推荐。 */
    fun pickTonight() {
        val dishes = _state.value.items
        if (dishes.isEmpty()) {
            message.value = Copy.KITCHEN_EMPTY_HINT
            return
        }
        // 轮换看上次做饭那道菜的主厨：两个都会的菜做完不知道是谁做的，不算轮换依据。
        val lastChef = allDishes.filter { it.lastCookedAt != null }
            .maxByOrNull { it.lastCookedAt ?: 0L }
            ?.chef?.takeIf { it == KitchenChef.ME || it == KitchenChef.PARTNER }
        val dish = KitchenRecommend.pickDish(dishes, shown, System.currentTimeMillis(), random, tabooWords, lastChef)
        if (dish == null) {
            message.value = Copy.KITCHEN_TABOO_HINT
            return
        }
        shown.add(dish.id)
        picked.value = dish
    }

    fun clearPicked() {
        picked.value = null
        shown.clear()
    }

    /** 就做这个：记一次做饭（上次时间 + 次数），下一轮轮换就有依据了。 */
    fun cookPicked() {
        val dish = picked.value ?: return
        viewModelScope.launch {
            repo.markCooked(dish.id)
            shown.clear()
            picked.value = null
            message.value = Copy.cookedTonightText(dish.name)
        }
    }
}

/** 小厨房过滤：纯函数，方便单测。主厨筛选是精确档位，不是子串。 */
fun filterKitchenDishes(
    dishes: List<KitchenDish>,
    query: String,
    chefFilter: KitchenChefFilter,
): List<KitchenDish> {
    val q = query.trim()
    return dishes.asSequence()
        .filter { dish ->
            when (chefFilter) {
                KitchenChefFilter.ALL -> true
                KitchenChefFilter.ME -> dish.chef == KitchenChef.ME
                KitchenChefFilter.PARTNER -> dish.chef == KitchenChef.PARTNER
                KitchenChefFilter.BOTH -> dish.chef == KitchenChef.BOTH
            }
        }
        .filter { dish ->
            q.isBlank() ||
                dish.name.contains(q, ignoreCase = true) ||
                dish.ingredients.contains(q, ignoreCase = true)
        }
        .toList()
}
