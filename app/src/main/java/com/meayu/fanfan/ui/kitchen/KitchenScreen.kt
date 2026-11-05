package com.meayu.fanfan.ui.kitchen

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.meayu.fanfan.data.room.KitchenDish
import com.meayu.fanfan.domain.KitchenChef
import com.meayu.fanfan.domain.KitchenDifficulty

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
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        val msg = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearMessage()
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAdd,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(Copy.ADD) },
                shape = RoundedCornerShape(20.dp),
            )
        },
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(horizontal = 16.dp),
        ) {
            Text(
                text = Copy.KITCHEN_TITLE,
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = Copy.KITCHEN_SUBTITLE,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(12.dp))
            // 第二批统计卡：菜数、做过几次、拿手菜，只算小厨房自己的数，不跟首页历史统计混。
            if (state.stats.totalDishes > 0) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text(
                            text = Copy.kitchenSummaryText(state.stats.totalDishes, state.stats.cookedTotal),
                            style = MaterialTheme.typography.bodyMedium,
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

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = vm::pickTonight,
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) { Text(Copy.COOK_TONIGHT) }

            state.picked?.let { dish ->
                Spacer(Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(14.dp),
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
                            Button(onClick = vm::cookPicked) { Text(Copy.COOK_THIS) }
                            Spacer(Modifier.padding(horizontal = 4.dp))
                            OutlinedButton(onClick = vm::pickTonight) { Text(Copy.SWAP_ONE) }
                            TextButton(onClick = vm::clearPicked) { Text(Copy.CANCEL) }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = state.query,
                onValueChange = vm::setQuery,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(Copy.SEARCH_DISH_HINT) },
                label = { Text(Copy.SEARCH_DISH_HINT) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.query.isNotBlank()) {
                        IconButton(onClick = { vm.setQuery("") }) {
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
                    FilterChip(
                        selected = state.chefFilter == filter,
                        onClick = { vm.setChefFilter(filter) },
                        label = { Text(label) },
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            if (state.items.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                        )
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
                            Button(onClick = onAdd) { Text(Copy.GO_ADD) }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 88.dp),
                ) {
                    items(state.items, key = { it.id }) { dish ->
                        KitchenRow(dish = dish, onEdit = { onEdit(dish.id) })
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun KitchenRow(dish: KitchenDish, onEdit: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit() },
        colors = CardDefaults.cardColors(
            containerColor = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) {
                androidx.compose.ui.graphics.Color.White.copy(alpha = 0.05f)
            } else {
                androidx.compose.ui.graphics.Color.White.copy(alpha = 0.62f)
            },
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = androidx.compose.foundation.BorderStroke(
            0.5.dp,
            if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) {
                androidx.compose.ui.graphics.Color.White.copy(alpha = 0.07f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            },
        ),
        shape = RoundedCornerShape(14.dp),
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
