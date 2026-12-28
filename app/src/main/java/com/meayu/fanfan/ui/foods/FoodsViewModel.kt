package com.meayu.fanfan.ui.foods

import com.meayu.fanfan.domain.Copy
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.meayu.fanfan.FanApp
import com.meayu.fanfan.data.repo.FoodRepository
import com.meayu.fanfan.data.repo.KitchenRepository
import com.meayu.fanfan.data.room.Food
import com.meayu.fanfan.ui.common.Quad
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class FoodsTab { ALL, FAVORITE, BLOCKED }

data class FoodsUiState(
    val query: String = "",
    val category: String? = null,
    val tab: FoodsTab = FoodsTab.ALL,
    val items: List<Food> = emptyList(),
    val total: Int = 0,
    val categoryCounts: Map<String, Int> = emptyMap(),
    val kitchenNames: Set<String> = emptySet(),
    val message: String? = null,
)

class FoodsViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = FoodRepository((app as FanApp).database, app.settings)
    private val kitchenRepo = KitchenRepository((app as FanApp).database)

    private val query = MutableStateFlow("")
    private val category = MutableStateFlow<String?>(null)
    private val tab = MutableStateFlow(FoodsTab.ALL)

    private val _state = MutableStateFlow(FoodsUiState())
    val state: StateFlow<FoodsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            // 先合并两张表，再复用四路 Quad combine（combine 五路重载在类型推断上不稳定）
            combine(
                combine(repo.observeAll(), kitchenRepo.observeAll()) { foods, dishes ->
                    Pair(foods, dishes.map { it.name }.toSet())
                },
                query,
                category,
                tab,
            ) { pair, q, c, t -> Quad(pair, q, c, t) }.collect { (pair, q, c, t) ->
                val (foods, kitchenNames) = pair
                val filtered = filterFoods(foods, q, c, t)

                _state.update {
                    it.copy(
                        items = filtered,
                        total = foods.size,
                        categoryCounts = foods.groupingBy { it.category }.eachCount(),
                        kitchenNames = kitchenNames,
                        query = q,
                        category = c,
                        tab = t,
                    )
                }
            }
        }
    }

    fun setQuery(value: String) {
        query.value = value
    }

    fun setCategory(value: String?) {
        category.value = value
    }

    fun setTab(value: FoodsTab) {
        tab.value = value
    }

    /** 食物库一键加入小厨房：同名已在小厨房就只提示，不重复建。 */
    fun addToKitchen(food: Food) {
        viewModelScope.launch {
            runCatching { kitchenRepo.addFromFood(food) }
                .onSuccess { id ->
                    _state.update {
                        it.copy(message = if (id == null) Copy.alreadyInKitchenText(food.name) else Copy.ADDED_TO_KITCHEN)
                    }
                }
                .onFailure { _state.update { it.copy(message = Copy.ADD_TO_KITCHEN_FAILED) } }
        }
    }

    fun clearMessage() {
        _state.update { it.copy(message = null) }
    }

}

/**
 * 食物库过滤：纯函数，方便单测，不碰数据库与界面。
 * 收藏 tab 不含已封印的：封印的食物永不推荐，出现在收藏里会误导。
 * 搜索先去前后空格，且名字、标签、分类都算命中。
 */
fun filterFoods(
    foods: List<Food>,
    query: String,
    category: String?,
    tab: FoodsTab,
): List<Food> {
    val q = query.trim()
    return foods.asSequence()
        .filter { food ->
            when (tab) {
                FoodsTab.ALL -> !food.isBlocked
                FoodsTab.FAVORITE -> food.isFavorite && !food.isBlocked
                FoodsTab.BLOCKED -> food.isBlocked
            }
        }
        .filter { food -> category == null || food.category == category }
        .filter { food ->
            q.isBlank() ||
                food.name.contains(q, ignoreCase = true) ||
                food.tags.contains(q, ignoreCase = true) ||
                food.category.contains(q, ignoreCase = true)
        }
        .toList()
}
