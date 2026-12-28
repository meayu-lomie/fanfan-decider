package com.meayu.fanfan.ui.kitchen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.meayu.fanfan.data.room.KitchenDish
import com.meayu.fanfan.domain.Copy
import com.meayu.fanfan.domain.KitchenChef
import com.meayu.fanfan.domain.KitchenDifficulty
import com.meayu.fanfan.ui.common.FanfanCard
import com.meayu.fanfan.ui.common.GlassField
import com.meayu.fanfan.ui.common.GlassIconButton
import com.meayu.fanfan.ui.common.LocalDockInset
import com.meayu.fanfan.ui.common.PaperTapeStrip
import com.meayu.fanfan.ui.common.SelectedChip
import com.meayu.fanfan.ui.common.StampActionButton
import com.meayu.fanfan.ui.common.TicketActionButton
import com.meayu.fanfan.ui.common.journalDark
import com.meayu.fanfan.ui.common.journalEdge
import com.meayu.fanfan.ui.common.journalKraft
import com.meayu.fanfan.ui.common.journalPaper
import com.meayu.fanfan.ui.common.scrollEdgeFade
import com.meayu.fanfan.ui.common.showFeedbackSnackbar
import com.meayu.fanfan.ui.common.showUndoSnackbar
import com.meayu.fanfan.ui.home.ImageSticker
import com.meayu.fanfan.ui.theme.FanfanFonts
import com.meayu.fanfan.ui.theme.LocalAppColors
import com.meayu.fanfan.R

/**
 * 小厨房（1.3.1 邮票文具手账：食谱卡盒）：
 * 牛皮纸统计纸条 + 朱红印章「今晚自己做」+ 带胶带的食谱票卡 + 左侧书脊色条食谱卡行。
 * 抽签、厨师筛选、搜索、撤销做饭逻辑全部沿用原 ViewModel。
 */
@Composable
fun KitchenScreen(
    onEdit: (Long) -> Unit,
    onAdd: () -> Unit,
    vm: KitchenViewModel = viewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbarHostState = com.meayu.fanfan.ui.LocalSnackbarHostState.current

    LaunchedEffect(state.message, state.canUndoCook) {
        val msg = state.message ?: return@LaunchedEffect
        if (state.canUndoCook) {
            val result = snackbarHostState.showUndoSnackbar(msg, Copy.UNDO)
            if (result == SnackbarResult.ActionPerformed) vm.undoCook() else vm.clearMessage()
        } else {
            snackbarHostState.showFeedbackSnackbar(msg)
            vm.clearMessage()
        }
    }

    val kitchenLazyState = rememberLazyListState()
    Scaffold(containerColor = Color.Transparent) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(12.dp))
            val showHeaderAdd = state.stats.totalDishes > 0 || state.query.isNotBlank() || state.chefFilter != KitchenChefFilter.ALL
            com.meayu.fanfan.ui.common.JournalPageHeader(
                title = Copy.KITCHEN_TITLE,
                subtitle = Copy.KITCHEN_SUBTITLE,
                trailing = if (showHeaderAdd) {
                    {
                        StampActionButton(
                            text = Copy.ADD,
                            onClick = onAdd,
                            height = 42.dp,
                            icon = { Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        )
                    }
                } else null,
            )
            Spacer(Modifier.height(12.dp))

            // 统计牛皮纸条（结论句 + Caveat 大数字）
            if (state.stats.totalDishes > 0) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(5.dp))
                            .background(journalKraft(journalDark()))
                            .border(1.dp, journalEdge(journalDark()), RoundedCornerShape(5.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Text(
                            text = Copy.kitchenConclusionText(state.stats.totalDishes, state.stats.cookedTotal),
                            fontFamily = FanfanFonts.Display,
                            fontSize = 20.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = Copy.chefCountsText(
                                state.stats.dishesByChef[KitchenChef.ME] ?: 0,
                                state.stats.dishesByChef[KitchenChef.PARTNER] ?: 0,
                                state.stats.dishesByChef[KitchenChef.BOTH] ?: 0,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        state.stats.topDish?.let { top ->
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = Copy.topDishText(top.name, top.cookedCount),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    PaperTapeStrip(modifier = Modifier.align(Alignment.TopStart).offsetTopSmall(), width = 56.dp, angle = -10f)
                }
                Spacer(Modifier.height(12.dp))
                StampActionButton(
                    text = Copy.COOK_TONIGHT,
                    onClick = vm::pickTonight,
                    modifier = Modifier.fillMaxWidth(),
                    height = 52.dp,
                )
            }

            state.picked?.let { dish ->
                Spacer(Modifier.height(12.dp))
                PickedRecipeCard(
                    dish = dish,
                    onCookThis = vm::cookPicked,
                    onSwap = vm::pickTonight,
                    onCancel = vm::clearPicked,
                )
            }

            if (state.stats.totalDishes > 0) {
                Spacer(Modifier.height(14.dp))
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
                            GlassIconButton(onClick = { vm.setQuery("") }, size = 36.dp) {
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

            Spacer(Modifier.height(10.dp))
            if (state.items.isEmpty()) {
                Box(
                    Modifier.fillMaxSize().padding(bottom = LocalDockInset.current),
                    contentAlignment = Alignment.Center,
                ) {
                    FanfanCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            if (state.query.isBlank() && state.chefFilter == KitchenChefFilter.ALL) {
                                ImageSticker(R.drawable.sticker_ramen, height = 104.dp)
                                Spacer(Modifier.height(8.dp))
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 12.dp),
                                )
                            }
                            Text(
                                text = if (state.query.isNotBlank()) Copy.emptySearchText(state.query.trim()) else Copy.KITCHEN_EMPTY,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            if (state.query.isBlank() && state.chefFilter == KitchenChefFilter.ALL) {
                                Spacer(Modifier.height(14.dp))
                                StampActionButton(text = Copy.KITCHEN_EMPTY_ADD, onClick = onAdd, height = 48.dp)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .scrollEdgeFade(enabled = kitchenLazyState.firstVisibleItemIndex > 0 || kitchenLazyState.firstVisibleItemScrollOffset > 40),
                    state = kitchenLazyState,
                    contentPadding = PaddingValues(bottom = 24.dp + LocalDockInset.current),
                ) {
                    items(state.items, key = { it.id }) { dish ->
                        RecipeBoxRow(dish = dish, onEdit = { onEdit(dish.id) })
                        Spacer(Modifier.height(8.dp))
                    }
                    if (state.stats.totalDishes in 2..3 && state.query.isBlank() && state.chefFilter == KitchenChefFilter.ALL) {
                        item(key = "kitchen-suggest") {
                            Spacer(Modifier.height(6.dp))
                            KitchenSuggestCard(onPick = vm::pickTonight)
                        }
                    }
                }
            }
        }
    }
}

private fun Modifier.offsetTopSmall(): Modifier = this.then(Modifier.padding(0.dp))

/** 抽中的食谱票卡：顶角两段胶带 + 标题 + 食材/步骤纸条 + 印章与虚线次按钮。 */
@Composable
private fun PickedRecipeCard(
    dish: KitchenDish,
    onCookThis: () -> Unit,
    onSwap: () -> Unit,
    onCancel: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = journalDark()
    Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(4.dp, RoundedCornerShape(4.dp), clip = false, ambientColor = LocalAppColors.current.shadowTint, spotColor = LocalAppColors.current.shadowTint)
                .clip(RoundedCornerShape(4.dp))
                .background(journalPaper(dark))
                .border(1.2.dp, journalEdge(dark), RoundedCornerShape(4.dp))
                .padding(horizontal = 16.dp, vertical = 16.dp),
        ) {
            Text(
                text = dish.name,
                fontFamily = FanfanFonts.Display,
                fontSize = 30.sp,
                color = scheme.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = buildString {
                    append(KitchenChef.label(dish.chef))
                    append(" · ")
                    append(KitchenDifficulty.label(dish.difficulty))
                    if (dish.minutes > 0) append(Copy.dishMinutesText(dish.minutes))
                    if (dish.cookedCount > 0) append(Copy.dishCookedText(dish.cookedCount))
                },
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
            )
            if (dish.ingredients.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(3.dp))
                        .background(journalKraft(dark))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = Copy.ingredientsText(dish.ingredients.replace("\n", "、")),
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurface,
                    )
                }
            }
            if (dish.steps.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(text = dish.steps, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface)
            }
            Spacer(Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StampActionButton(text = Copy.COOK_THIS, onClick = onCookThis, height = 46.dp, modifier = Modifier.weight(1f))
                TicketActionButton(text = Copy.SWAP_ONE, onClick = onSwap, height = 46.dp)
                TextButton(onClick = onCancel) { Text(Copy.CANCEL) }
            }
        }
        PaperTapeStrip(modifier = Modifier.align(Alignment.TopStart), width = 64.dp, angle = -16f)
        PaperTapeStrip(modifier = Modifier.align(Alignment.TopEnd), width = 54.dp, angle = 14f, tint = scheme.primary.copy(alpha = if (dark) 0.45f else 0.30f))
    }
}

/** 食谱卡盒行：左侧牛皮纸书脊色条 + 文楷菜名 + 小标签。 */
@Composable
private fun RecipeBoxRow(dish: KitchenDish, onEdit: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val dark = journalDark()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.5.dp, RoundedCornerShape(5.dp), clip = false)
            .clip(RoundedCornerShape(5.dp))
            .background(journalPaper(dark))
            .border(1.dp, journalEdge(dark), RoundedCornerShape(5.dp))
            .clickable { onEdit() }
            .height(76.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 左侧书脊色带
        Box(
            modifier = Modifier
                .width(7.dp)
                .height(76.dp)
                .background(if (dish.chef == KitchenChef.PARTNER) scheme.primary.copy(alpha = 0.7f) else scheme.primary),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(text = dish.name, fontFamily = FanfanFonts.Display, fontSize = 22.sp, color = scheme.onSurface, maxLines = 1)
            Spacer(Modifier.height(3.dp))
            Text(
                text = buildString {
                    append(KitchenChef.label(dish.chef))
                    append(" · ")
                    append(KitchenDifficulty.label(dish.difficulty))
                    if (dish.minutes > 0) append(Copy.dishMinutesText(dish.minutes))
                    if (dish.cookedCount > 0) append(Copy.dishCookedText(dish.cookedCount))
                },
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

/** 菜少时的推荐位：小贴纸 + 印章小按钮。 */
@Composable
private fun KitchenSuggestCard(onPick: () -> Unit) {
    FanfanCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ImageSticker(R.drawable.sticker_onigiri, height = 72.dp)
            Spacer(Modifier.height(8.dp))
            Text(text = Copy.KITCHEN_SUGGEST_TITLE, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(2.dp))
            Text(
                text = Copy.KITCHEN_SUGGEST_DESC,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            TicketActionButton(text = Copy.KITCHEN_SUGGEST_ACTION, onClick = onPick, height = 44.dp)
        }
    }
}
