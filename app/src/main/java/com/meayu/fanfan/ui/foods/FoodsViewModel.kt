package com.meayu.fanfan.ui.foods

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.meayu.fanfan.FanApp
import com.meayu.fanfan.data.repo.FoodRepository
import com.meayu.fanfan.data.room.Food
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
    val message: String? = null,
)

class FoodsViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = FoodRepository((app as FanApp).database, app.settings)

    private val query = MutableStateFlow("")
    private val category = MutableStateFlow<String?>(null)
    private val tab = MutableStateFlow(FoodsTab.ALL)

    private val _state = MutableStateFlow(FoodsUiState())
    val state: StateFlow<FoodsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(repo.observeAll(), query, category, tab) { foods, q, c, t ->
                Quad(foods, q, c, t)
            }.collect { (foods, q, c, t) ->
                val filtered = foods.asSequence()
                    .filter { food ->
                        when (t) {
                            FoodsTab.ALL -> !food.isBlocked
                            FoodsTab.FAVORITE -> food.isFavorite
                            FoodsTab.BLOCKED -> food.isBlocked
                        }
                    }
                    .filter { food -> c == null || food.category == c }
                    .filter { food ->
                        q.isBlank() ||
                            food.name.contains(q, ignoreCase = true) ||
                            food.tags.contains(q, ignoreCase = true)
                    }
                    .toList()

                _state.update {
                    it.copy(
                        items = filtered,
                        total = foods.size,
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

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }

    private data class Quad(
        val foods: List<Food>,
        val query: String,
        val category: String?,
        val tab: FoodsTab,
    )
}
