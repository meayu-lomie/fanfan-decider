package com.meayu.fanfan.ui.kitchen

import com.meayu.fanfan.ui.common.showFeedbackSnackbar

import com.meayu.fanfan.domain.Copy
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.meayu.fanfan.data.room.KitchenDish
import com.meayu.fanfan.domain.KitchenChef
import com.meayu.fanfan.domain.KitchenDifficulty
import com.meayu.fanfan.ui.common.FanfanCard
import androidx.compose.runtime.getValue
import com.meayu.fanfan.ui.theme.AppShape
import com.meayu.fanfan.ui.common.SelectedChip
import com.meayu.fanfan.ui.common.GlassField
import com.meayu.fanfan.ui.common.scrollEdgeFade
import com.meayu.fanfan.ui.common.showUndoSnackbar

/**
 * 小厨房首页（0.9.7 起，单机第一批）：
 * 顶部是“今晚自己做”——只在小厨房里推，不碰食物库推荐；
 * 下面是会做菜清单，按主厨筛、按名字或食材搜，点一行进编辑。
 */
@Composable
fun KitchenScreen(
    onEdit: (Long) -> Unit,
    onAdd: () -> Unit,
    vm: KitchenViewModel = viewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    // 提示条统一走根部玻璃宿主
    val snackbarHostState = com.meayu.fanfan.ui.LocalSnackbarHostState.current

    LaunchedEffect(state.message, state.canUndoCook) {
        val msg = state.message ?: return@LaunchedEffect
        if (state.canUndoCook) {
            val result = snackbarHostState.showUndoSnackbar(msg, Copy.UNDO)
            if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) vm.undoCook() else vm.clearMessage()
        } else {
            snackbarHostState.showFeedbackSnackbar(msg)
            vm.clearMessage()
        }
    }

    val kitchenLazyState = androidx.compose.foundation.lazy.rememberLazyListState()
    Box(Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                com.meayu.fanfan.ui.common.PageHeader(
                    title = Copy.KITCHEN_TITLE,
                    subtitle = Copy.KITCHEN_SUBTITLE,
                    modifier = Modifier.weight(1f),
                )
                // 空态已有「添加第一道」主按钮，此时再放一个「+ 添加」会分散注意力
                val showHeaderAdd = state.stats.totalDishes > 0 ||
                    state.query.isNotBlank() ||
                    state.chefFilter != KitchenChefFilter.ALL
                if (showHeaderAdd) {
                    com.meayu.fanfan.ui.common.GlassButton(
                        text = Copy.ADD,
                        onClick = onAdd,
                        height = 42.dp,
                        icon = { Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            // 第二批统计卡：菜数、做过几次、拿手菜，只算小厨房自己的数，不跟首页历史统计混。
            if (state.stats.totalDishes > 0) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(AppShape.MD),
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        // 先给结论句，再给明细
                        Text(
                            text = Copy.kitchenConclusionText(state.stats.totalDishes, state.stats.cookedTotal),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = Copy.chefCountsText(
                                state.stats.dishesByChef[KitchenChef.ME] ?: 0,
                                state.stats.dishesByChef[KitchenChef.PARTNER] ?: 0,
                                state.stats.dishesByChef[KitchenChef.BOTH] ?: 0,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        state.stats.topDish?.let { top ->
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = Copy.topDishText(top.name, top.cookedCount),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (state.stats.totalDishes > 0) {
                Spacer(Modifier.height(16.dp))
                com.meayu.fanfan.ui.common.GlassButton(
                    text = Copy.COOK_TONIGHT,
                    onClick = vm::pickTonight,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            state.picked?.let { dish ->
                Spacer(Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(AppShape.MD),
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text(text = dish.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = buildString {
                                append(KitchenChef.label(dish.chef))
                                append(" · ")
                                append(KitchenDifficulty.label(dish.difficulty))
                                if (dish.minutes > 0) append(Copy.dishMinutesText(dish.minutes))
                                if (dish.cookedCount > 0) append(Copy.dishCookedText(dish.cookedCount))
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (dish.ingredients.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(text = Copy.ingredientsText(dish.ingredients.replace("\n", "、")), style = MaterialTheme.typography.bodyMedium)
                        }
                        if (dish.steps.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(text = dish.steps, style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row {
                            com.meayu.fanfan.ui.common.GlassButton(
                                text = Copy.COOK_THIS,
                                onClick = vm::cookPicked,
                                height = 40.dp,
                            )
                            Spacer(Modifier.padding(horizontal = 4.dp))
                            com.meayu.fanfan.ui.common.GlassButton(
                                text = Copy.SWAP_ONE,
                                onClick = vm::pickTonight,
                                style = com.meayu.fanfan.ui.common.GlassButtonStyle.Neutral,
                                height = 40.dp,
                            )
                            TextButton(onClick = vm::clearPicked) { Text(Copy.CANCEL) }
                        }
                    }
                }
            }

            if (state.stats.totalDishes > 0) {
                Spacer(Modifier.height(16.dp))
                GlassField(
                    value = state.query,
                    onValueChange = vm::setQuery,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(Copy.SEARCH_DISH_HINT) },
                    label = { Text(Copy.SEARCH_DISH_HINT) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.query.isNotBlank()) {
                            com.meayu.fanfan.ui.common.GlassIconButton(onClick = { vm.setQuery("") }, size = 36.dp) {
                                Icon(Icons.Filled.Clear, contentDescription = Copy.CLEAR_SEARCH)
                            }
                        }
                    },
                )

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        KitchenChefFilter.ALL to Copy.TAB_ALL,
                        KitchenChefFilter.ME to Copy.CHEF_ME,
                        KitchenChefFilter.PARTNER to Copy.CHEF_PARTNER,
                        KitchenChefFilter.BOTH to Copy.CHEF_BOTH,
                    ).forEach { (filter, label) ->
                        SelectedChip(
                            selected = state.chefFilter == filter,
                            onClick = { vm.setChefFilter(filter) },
                            label = label,
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            if (state.items.isEmpty()) {
                // 居中范围扣掉悬浮底栏，空态重心才落在可见区域正中
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(bottom = com.meayu.fanfan.ui.common.LocalDockInset.current),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (state.query.isBlank() && state.chefFilter == KitchenChefFilter.ALL) {
                            com.meayu.fanfan.ui.common.KitchenEmptyHero(modifier = Modifier.padding(bottom = 8.dp))
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                            )
                        }
                        Text(
                            text = if (state.query.isNotBlank()) {
                                Copy.emptySearchText(state.query.trim())
                            } else if (state.chefFilter != KitchenChefFilter.ALL) {
                                Copy.KITCHEN_EMPTY
                            } else {
                                Copy.KITCHEN_EMPTY
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        if (state.query.isBlank() && state.chefFilter == KitchenChefFilter.ALL) {
                            Spacer(Modifier.height(16.dp))
                            com.meayu.fanfan.ui.common.GlassButton(text = Copy.KITCHEN_EMPTY_ADD, onClick = onAdd, height = 48.dp)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .scrollEdgeFade(enabled = kitchenLazyState.firstVisibleItemIndex > 0 || kitchenLazyState.firstVisibleItemScrollOffset > 40),
                    state = kitchenLazyState,
                    // 底部留出玻璃悬浮条 + 添加按钮的位置，最后一行不被压住
                    contentPadding = PaddingValues(
                        bottom = 24.dp + com.meayu.fanfan.ui.common.LocalDockInset.current,
                    ),
                ) {
                    items(state.items, key = { it.id }) { dish ->
                        KitchenRow(dish = dish, onEdit = { onEdit(dish.id) })
                        Spacer(Modifier.height(8.dp))
                    }
                    // 2~3 道菜时补一张「今晚抽一道」推荐位；只有 1 道时抽签结果必然相同，
                    // 不再摆一张会让人误以为有得选的卡片（顶部「今晚自己做」已能直接定它）。
                    if (state.stats.totalDishes in 2..3 &&
                        state.query.isBlank() &&
                        state.chefFilter == KitchenChefFilter.ALL
                    ) {
                        item(key = "kitchen-suggest") {
                            Spacer(Modifier.height(4.dp))
                            KitchenSuggestCard(onPick = vm::pickTonight)
                        }
                    }
                }
            }
        }
    }

    }
}

@Composable
private fun KitchenRow(dish: KitchenDish, onEdit: () -> Unit) {
    FanfanCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit() },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(text = dish.name, style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = buildString {
                        append(KitchenChef.label(dish.chef))
                        append(" · ")
                        append(KitchenDifficulty.label(dish.difficulty))
                        if (dish.minutes > 0) append(Copy.dishMinutesText(dish.minutes))
                        if (dish.cookedCount > 0) append(Copy.dishCookedText(dish.cookedCount))
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** 菜少时的推荐位：签条 + 「今晚抽一道」按钮，填掉下半屏留白。 */
@Composable
private fun KitchenSuggestCard(onPick: () -> Unit) {
    FanfanCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            com.meayu.fanfan.ui.common.SignBarsHero(compact = true)
            Spacer(Modifier.height(10.dp))
            Text(text = Copy.KITCHEN_SUGGEST_TITLE, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(2.dp))
            Text(
                text = Copy.KITCHEN_SUGGEST_DESC,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            com.meayu.fanfan.ui.common.GlassButton(
                text = Copy.KITCHEN_SUGGEST_ACTION,
                onClick = onPick,
                height = 44.dp,
            )
        }
    }
}
