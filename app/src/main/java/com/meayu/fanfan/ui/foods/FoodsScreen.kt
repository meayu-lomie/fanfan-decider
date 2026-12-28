package com.meayu.fanfan.ui.foods

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.meayu.fanfan.R
import com.meayu.fanfan.data.room.Food
import com.meayu.fanfan.domain.CATEGORIES
import com.meayu.fanfan.domain.Copy
import com.meayu.fanfan.domain.FoodKind
import com.meayu.fanfan.domain.PriceLevel
import com.meayu.fanfan.domain.SpicyLevel
import com.meayu.fanfan.ui.common.FoodCoverImage
import com.meayu.fanfan.ui.common.GlassField
import com.meayu.fanfan.ui.common.GlassIconButton
import com.meayu.fanfan.ui.common.JournalColors
import com.meayu.fanfan.ui.common.PaperTapeStrip
import com.meayu.fanfan.ui.common.SelectedChip
import com.meayu.fanfan.ui.common.StampActionButton
import com.meayu.fanfan.ui.common.journalDark
import com.meayu.fanfan.ui.common.journalEdge
import com.meayu.fanfan.ui.common.journalKraft
import com.meayu.fanfan.ui.common.journalPaper
import com.meayu.fanfan.ui.common.pressScale
import com.meayu.fanfan.ui.common.scrollEdgeFade
import com.meayu.fanfan.ui.common.showFeedbackSnackbar
import com.meayu.fanfan.ui.theme.AppMotion
import com.meayu.fanfan.ui.theme.FanfanFonts
import com.meayu.fanfan.ui.theme.LocalAppColors

/**
 * 食物库（1.3.1 邮票文具手账：菜谱索引册）：
 * 方格纸页 + 菜谱索引编号 + 文楷菜名 + 牛皮纸小标签 + 邮票式页签；全部业务回调与空态口径不变。
 */
@Composable
fun FoodsScreen(
    onEdit: (Long) -> Unit,
    onAdd: () -> Unit,
    vm: FoodsViewModel = viewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbarHostState = com.meayu.fanfan.ui.LocalSnackbarHostState.current

    LaunchedEffect(state.message) {
        val msg = state.message ?: return@LaunchedEffect
        snackbarHostState.showFeedbackSnackbar(msg)
        vm.clearMessage()
    }

    val foodsLazyState = rememberLazyListState()
    Scaffold(
        containerColor = Color.Transparent,
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(12.dp))
            com.meayu.fanfan.ui.common.JournalPageHeader(
                title = Copy.TAB_FOODS,
                subtitle = "${state.total} 道",
                modifier = Modifier,
                trailing = {
                    StampActionButton(
                        text = Copy.ADD,
                        onClick = onAdd,
                        height = 42.dp,
                        icon = { Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    )
                },
            )
            Spacer(Modifier.height(12.dp))
            GlassField(
                value = state.query,
                onValueChange = vm::setQuery,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(Copy.SEARCH_HINT) },
                label = { Text(Copy.SEARCH_HINT) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.query.isNotBlank()) {
                        GlassIconButton(onClick = { vm.setQuery("") }, size = 36.dp) {
                            Icon(Icons.Filled.Clear, contentDescription = Copy.CLEAR_SEARCH)
                        }
                    }
                },
            )

            Spacer(Modifier.height(10.dp))

            // 牛皮纸分类标签牌（下拉，8 分类 + 全部）+ 三枚邮票页签
            var categoryMenuExpanded by remember { mutableStateOf(false) }
            val selectedCategory = state.category
            val categoryLabel = if (selectedCategory == null) {
                Copy.allCategoriesText(state.total)
            } else {
                Copy.categoryText(selectedCategory, state.categoryCounts[selectedCategory] ?: 0)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(journalKraft(journalDark()))
                            .border(1.dp, journalEdge(journalDark()), RoundedCornerShape(4.dp))
                            .clickable { categoryMenuExpanded = true }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        // 标签牌圆孔
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(journalPaper(journalDark()))
                                .border(1.2.dp, MaterialTheme.colorScheme.outline, CircleShape),
                        )
                        Text(
                            text = categoryLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    }
                    DropdownMenu(
                        expanded = categoryMenuExpanded,
                        onDismissRequest = { categoryMenuExpanded = false },
                        shape = RoundedCornerShape(8.dp),
                        containerColor = com.meayu.fanfan.ui.common.glassPopupTint(),
                        border = androidx.compose.foundation.BorderStroke(1.dp, com.meayu.fanfan.ui.common.glassPopupRim()),
                    ) {
                        DropdownMenuItem(
                            text = { Text(Copy.allCategoriesText(state.total)) },
                            onClick = { vm.setCategory(null); categoryMenuExpanded = false },
                        )
                        CATEGORIES.forEach { category ->
                            DropdownMenuItem(
                                text = { Text(Copy.categoryText(category, state.categoryCounts[category] ?: 0)) },
                                onClick = { vm.setCategory(category); categoryMenuExpanded = false },
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IndexBookmarkTab(selected = state.tab == FoodsTab.ALL, onClick = { vm.setTab(FoodsTab.ALL) }, label = Copy.TAB_ALL)
                IndexBookmarkTab(selected = state.tab == FoodsTab.FAVORITE, onClick = { vm.setTab(FoodsTab.FAVORITE) }, label = Copy.TAB_FAVORITE)
                IndexBookmarkTab(selected = state.tab == FoodsTab.BLOCKED, onClick = { vm.setTab(FoodsTab.BLOCKED) }, label = Copy.SEAL_SWITCH_LABEL)
            }

            Spacer(Modifier.height(12.dp))

            if (state.items.isEmpty()) {
                val emptyText = when {
                    state.total == 0 -> Copy.EMPTY_FOODS
                    state.query.isNotBlank() -> Copy.emptySearchText(state.query.trim())
                    state.category != null && state.tab == FoodsTab.FAVORITE ->
                        Copy.emptyFavoriteCategoryText(state.category as String)
                    state.category != null && state.tab == FoodsTab.BLOCKED ->
                        Copy.emptySealedCategoryText(state.category as String)
                    state.tab == FoodsTab.FAVORITE -> Copy.EMPTY_FAVORITE_TAB
                    state.tab == FoodsTab.BLOCKED -> Copy.EMPTY_SEALED_TAB
                    state.tab == FoodsTab.ALL && state.category == null -> Copy.EMPTY_ONLY_SEALED
                    else -> Copy.EMPTY_CATEGORY
                }
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    com.meayu.fanfan.ui.common.FanfanCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            if (state.total == 0) {
                                com.meayu.fanfan.ui.home.ImageSticker(R.drawable.sticker_ramen, height = 104.dp)
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(36.dp),
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = emptyText,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            if (state.total == 0) {
                                Spacer(Modifier.height(16.dp))
                                StampActionButton(text = Copy.GO_ADD, onClick = onAdd, height = 48.dp)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .scrollEdgeFade(enabled = foodsLazyState.firstVisibleItemIndex > 0 || foodsLazyState.firstVisibleItemScrollOffset > 40),
                    state = foodsLazyState,
                    contentPadding = PaddingValues(bottom = 24.dp + com.meayu.fanfan.ui.common.LocalDockInset.current),
                ) {
                    itemsIndexed(state.items, key = { _, it -> it.id }) { index, food ->
                        val context = androidx.compose.ui.platform.LocalContext.current
                        val animatorScale = remember { android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) }
                        val anim = remember(food.id) { Animatable(1f) }
                        LaunchedEffect(food.id) {
                            if (animatorScale == 0f) {
                                anim.snapTo(1f)
                            } else {
                                anim.snapTo(0f)
                                anim.animateTo(
                                    1f,
                                    tween(
                                        durationMillis = AppMotion.QUICK_MS,
                                        delayMillis = minOf(index, AppMotion.STAGGER_LIMIT) * AppMotion.STAGGER_MS,
                                    ),
                                )
                            }
                        }
                        Box(
                            modifier = Modifier.graphicsLayer {
                                val p = anim.value
                                scaleX = 0.97f + 0.03f * p
                                scaleY = 0.97f + 0.03f * p
                                alpha = p
                                translationY = (1f - p) * 8f
                            },
                        ) {
                            FoodIndexCard(
                                food = food,
                                indexNo = food.id % 100,
                                inKitchen = food.name in state.kitchenNames,
                                onEdit = { onEdit(food.id) },
                                onAddToKitchen = { vm.addToKitchen(food) },
                            )
                        }
                        Spacer(Modifier.height(9.dp))
                    }
                }
            }
        }
    }
}

/** 邮票式书签页签（高 44dp，顶边微上凸页签感）。 */
@Composable
private fun IndexBookmarkTab(selected: Boolean, onClick: () -> Unit, label: String) {
    val scheme = MaterialTheme.colorScheme
    val dark = journalDark()
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val scale = pressScale(interaction)
    Box(
        modifier = Modifier
            .height(44.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
            .background(if (selected) journalPaper(dark) else journalKraft(dark))
            .border(if (selected) 1.5.dp else 1.dp, if (selected) scheme.primary else journalEdge(dark), RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
            .clickable(interactionSource = interaction, indication = null) { onClick() }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            if (selected) {
                Box(modifier = Modifier.size(width = 18.dp, height = 2.5.dp).background(scheme.primary))
                Spacer(Modifier.height(3.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) scheme.primary else scheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

/** 菜谱索引卡：左侧小编号邮票 + 封面/占位 + 文楷菜名 + 牛皮纸小标签 + 右侧加进小厨房钮。 */
@Composable
private fun FoodIndexCard(
    food: Food,
    indexNo: Long,
    inKitchen: Boolean,
    onEdit: () -> Unit,
    onAddToKitchen: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = journalDark()
    Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(2.dp, RoundedCornerShape(6.dp), clip = false, ambientColor = LocalAppColors.current.shadowTint, spotColor = LocalAppColors.current.shadowTint)
                .clip(RoundedCornerShape(6.dp))
                .background(journalPaper(dark))
                .border(1.dp, journalEdge(dark), RoundedCornerShape(6.dp))
                .clickable { onEdit() },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 8.dp, top = 11.dp, bottom = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 左侧索引号小纸条
                Column(
                    modifier = Modifier
                        .width(34.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(journalKraft(dark))
                        .border(1.dp, journalEdge(dark), RoundedCornerShape(3.dp))
                        .padding(vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "%02d".format(indexNo),
                        fontFamily = FanfanFonts.Numeric,
                        fontSize = 20.sp,
                        color = scheme.primary,
                        lineHeight = 20.sp,
                    )
                }
                Spacer(Modifier.width(10.dp))
                FoodCoverImage(
                    coverUri = food.coverUri,
                    name = food.name,
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(5.dp)).border(1.dp, journalEdge(dark), RoundedCornerShape(5.dp)),
                    category = food.category,
                    sampleTargetDp = 48.dp,
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = food.name,
                            fontFamily = FanfanFonts.Display,
                            fontSize = 21.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = scheme.onSurface,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (food.isFavorite) {
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = Copy.FAVORITE_DONE,
                                tint = scheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MetaKraftTag(text = food.category)
                        if (food.kind == FoodKind.BRAND) {
                            Spacer(Modifier.width(4.dp))
                            MetaKraftTag(text = Copy.BRAND_TAG, secondary = true)
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${PriceLevel.label(food.priceLevel)}·${SpicyLevel.label(food.spicy)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                GlassIconButton(onClick = onAddToKitchen, size = 38.dp) {
                    Icon(
                        imageVector = if (inKitchen) Icons.Filled.Check else Icons.Filled.Add,
                        contentDescription = if (inKitchen) Copy.alreadyInKitchenText(food.name) else Copy.ADD_TO_KITCHEN,
                        tint = if (inKitchen) scheme.secondary else scheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MetaKraftTag(text: String, secondary: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = if (secondary) scheme.onSecondaryContainer else scheme.onSurface,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(if (secondary) scheme.secondaryContainer else journalKraft(journalDark()))
            .padding(horizontal = 5.dp, vertical = 2.dp),
    )
}
