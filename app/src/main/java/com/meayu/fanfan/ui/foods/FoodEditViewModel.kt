package com.meayu.fanfan.ui.foods

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.meayu.fanfan.FanApp
import com.meayu.fanfan.data.repo.FoodRepository
import com.meayu.fanfan.data.room.Food
import com.meayu.fanfan.domain.FoodKind
import com.meayu.fanfan.domain.MealBits
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class FoodDraft(
    val id: Long = 0,
    val name: String = "",
    val category: String = "米饭",
    val mealTypes: Int = MealBits.NONE,
    val kind: String = FoodKind.DISH,
    val tags: List<String> = emptyList(),
    val priceLevel: Int = 2,
    val spicy: Int = 0,
    val isFavorite: Boolean = false,
    val isBlocked: Boolean = false,
    val seedKey: String? = null,
    val isCustom: Boolean = true,
    val createdAt: Long = 0,
    val loaded: Boolean = false,
)

class FoodEditViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = FoodRepository((app as FanApp).database, app.settings)

    private val _draft = MutableStateFlow(FoodDraft())
    val draft: StateFlow<FoodDraft> = _draft.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _done = MutableStateFlow(false)
    val done: StateFlow<Boolean> = _done.asStateFlow()

    fun load(foodId: Long) {
        if (_draft.value.loaded) return
        if (foodId <= 0L) {
            _draft.value = FoodDraft(loaded = true)
            return
        }
        viewModelScope.launch {
            val food = repo.get(foodId)
            _draft.value = food?.toDraft() ?: FoodDraft(loaded = true)
        }
    }

    fun setName(value: String) = update { it.copy(name = value) }

    fun setCategory(value: String) = update { it.copy(category = value) }

    fun toggleMeal(bit: Int) = update { draft ->
        val next = if ((draft.mealTypes and bit) != 0) {
            draft.mealTypes and bit.inv()
        } else {
            draft.mealTypes or bit
        }
        draft.copy(mealTypes = next)
    }

    fun setKind(value: String) = update { it.copy(kind = value) }

    fun addTag(raw: String) = update { draft ->
        val tag = raw.trim().replace(",", "").replace("，", "")
        if (tag.isEmpty() || draft.tags.contains(tag)) draft else draft.copy(tags = draft.tags + tag)
    }

    fun removeTag(tag: String) = update { it.copy(tags = it.tags - tag) }

    fun setPrice(value: Int) = update { it.copy(priceLevel = value.coerceIn(1, 3)) }

    fun setSpicy(value: Int) = update { it.copy(spicy = value.coerceIn(0, 3)) }

    fun toggleFavorite() = update { it.copy(isFavorite = !it.isFavorite) }

    fun toggleBlocked() = update { it.copy(isBlocked = !it.isBlocked) }

    fun save() {
        val draft = _draft.value
        if (draft.name.isBlank()) {
            _message.value = "先给它起个名字吧"
            return
        }
        viewModelScope.launch {
            runCatching { repo.save(draft.toFood()) }
                .onSuccess { _done.value = true }
                .onFailure { _message.value = "保存失败，再试一次？" }
        }
    }

    fun delete() {
        val draft = _draft.value
        if (draft.id <= 0L) {
            _done.value = true
            return
        }
        viewModelScope.launch {
            runCatching { repo.delete(draft.toFood()) }
                .onSuccess { _done.value = true }
                .onFailure { _message.value = "删除失败，再试一次？" }
        }
    }

    fun consumeMessage() {
        _message.value = null
    }

    private fun update(block: (FoodDraft) -> FoodDraft) {
        _draft.value = block(_draft.value)
    }

    private fun Food.toDraft() = FoodDraft(
        id = id,
        name = name,
        category = category,
        mealTypes = mealTypes,
        kind = kind,
        tags = tags.split(',').map { it.trim() }.filter { it.isNotEmpty() },
        priceLevel = priceLevel,
        spicy = spicy,
        isFavorite = isFavorite,
        isBlocked = isBlocked,
        seedKey = seedKey,
        isCustom = isCustom,
        createdAt = createdAt,
        loaded = true,
    )

    private fun FoodDraft.toFood() = Food(
        id = id,
        name = name.trim(),
        category = category,
        mealTypes = mealTypes,
        tags = tags.joinToString(","),
        kind = kind,
        priceLevel = priceLevel,
        spicy = spicy,
        seedKey = seedKey,
        isCustom = if (id == 0L) true else isCustom,
        isFavorite = isFavorite,
        isBlocked = isBlocked,
        lastEatenAt = null,
        eatenCount = 0,
        createdAt = createdAt,
    )
}
