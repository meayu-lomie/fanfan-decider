package com.meayu.fanfan.ui.kitchen

import com.meayu.fanfan.domain.Copy
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.meayu.fanfan.FanApp
import com.meayu.fanfan.data.repo.KitchenRepository
import com.meayu.fanfan.data.room.KitchenDish
import com.meayu.fanfan.domain.KitchenChef
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class KitchenDraft(
    val id: Long = 0,
    val name: String = "",
    val chef: String = KitchenChef.BOTH,
    val difficulty: Int = 1,
    /** 分钟，0=未填；UI 里用空字符串表示未填，保存时转回 0。 */
    val minutesText: String = "",
    /** 每行一种食材，UI 里就是多行文本框，不另做增删行控件。 */
    val ingredientsText: String = "",
    /** 每行一步，同上。 */
    val stepsText: String = "",
    val loaded: Boolean = false,
)

class KitchenEditViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = KitchenRepository((app as FanApp).database)

    private val _draft = MutableStateFlow(KitchenDraft())
    val draft: StateFlow<KitchenDraft> = _draft.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _done = MutableStateFlow(false)
    val done: StateFlow<Boolean> = _done.asStateFlow()

    fun load(dishId: Long) {
        if (_draft.value.loaded) return
        if (dishId <= 0L) {
            _draft.value = KitchenDraft(loaded = true)
            return
        }
        viewModelScope.launch {
            val dish = repo.get(dishId)
            _draft.value = if (dish != null) {
                KitchenDraft(
                    id = dish.id,
                    name = dish.name,
                    chef = dish.chef,
                    difficulty = dish.difficulty,
                    minutesText = if (dish.minutes > 0) dish.minutes.toString() else "",
                    ingredientsText = dish.ingredients,
                    stepsText = dish.steps,
                    loaded = true,
                )
            } else {
                KitchenDraft(loaded = true)
            }
        }
    }

    fun setName(value: String) = update { it.copy(name = value) }
    fun setChef(value: String) = update { it.copy(chef = KitchenChef.normalize(value)) }
    fun setDifficulty(value: Int) = update { it.copy(difficulty = value.coerceIn(1, 3)) }
    fun setMinutesText(value: String) = update { it.copy(minutesText = value.filter { ch -> ch.isDigit() }) }
    fun setIngredientsText(value: String) = update { it.copy(ingredientsText = value) }
    fun setStepsText(value: String) = update { it.copy(stepsText = value) }

    private fun update(transform: (KitchenDraft) -> KitchenDraft) {
        _draft.update(transform)
    }

    fun save() {
        val d = _draft.value
        if (d.name.isBlank()) {
            _message.value = Copy.DISH_NAME_EMPTY
            return
        }
        viewModelScope.launch {
            runCatching {
                repo.save(
                    KitchenDish(
                        id = d.id,
                        name = d.name.trim(),
                        chef = KitchenChef.normalize(d.chef),
                        difficulty = d.difficulty.coerceIn(1, 3),
                        minutes = d.minutesText.toIntOrNull()?.coerceIn(0, 1440) ?: 0,
                        ingredients = d.ingredientsText.lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n"),
                        steps = d.stepsText.lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n"),
                        createdAt = 0L,
                    ),
                )
            }.onSuccess { _done.value = true }
                .onFailure { _message.value = Copy.SAVE_FAILED }
        }
    }

    fun delete() {
        val d = _draft.value
        if (d.id <= 0L) {
            _done.value = true
            return
        }
        viewModelScope.launch {
            runCatching { repo.get(d.id)?.let { repo.delete(it) } }
                .onSuccess { _done.value = true }
                .onFailure { _message.value = Copy.DELETE_FAILED }
        }
    }
}
