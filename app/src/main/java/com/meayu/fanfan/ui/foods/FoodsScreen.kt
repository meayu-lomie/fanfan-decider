package com.meayu.fanfan.ui.foods

import com.meayu.fanfan.ui.common.showFeedbackSnackbar

import com.meayu.fanfan.domain.Copy
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.meayu.fanfan.R
import com.meayu.fanfan.data.room.Food
import com.meayu.fanfan.domain.CATEGORIES
import com.meayu.fanfan.domain.FoodKind
import com.meayu.fanfan.domain.PriceLevel
import com.meayu.fanfan.ui.common.FanfanCard
import com.meayu.fanfan.ui.common.FoodCoverImage
import com.meayu.fanfan.domain.SpicyLevel
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.meayu.fanfan.ui.theme.AppShape
import com.meayu.fanfan.ui.common.GlassField
import com.meayu.fanfan.ui.common.scrollEdgeFade

@Composable
fun FoodsScreen(
    onEdit: (Long) -> Unit,
    onAdd: () -> Unit,
    vm: FoodsViewModel = viewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    // 提示条统一走根部玻璃宿主
    val snackbarHostState = com.meayu.fanfan.ui.LocalSnackbarHostState.current

    LaunchedEffect(state.message) {
        val msg = state.message ?: return@LaunchedEffect
        snackbarHostState.showFeedbackSnackbar(msg)
        vm.clearMessage()
    }

    val foodsLazyState = androidx.compose.foundation.lazy.rememberLazyListState()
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
                    title = Copy.TAB_FOODS,
                    subtitle = "${state.total} 道",
                    modifier = Modifier.weight(1f),
                )
                com.meayu.fanfan.ui.common.GlassButton(
                    text = Copy.ADD,
                    onClick = onAdd,
                    height = 42.dp,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
                )
            }
            Spacer(Modifier.height(10.dp))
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
                        com.meayu.fanfan.ui.common.GlassIconButton(onClick = { vm.setQuery("") }, size = 36.dp) {
                            Icon(Icons.Filled.Clear, contentDescription = Copy.CLEAR_SEARCH)
                        }
                    }
                },
            )

            Spacer(Modifier.height(8.dp))
            // 0.9.11 起分类改下拉：以前 8 个分类芯片横向排布，窄屏上要向右滑才能看完，
            // 还把列表顶占了一整行。现在一个下拉框就装下全部分类，菜数照样显示。
            var categoryMenuExpanded by remember { mutableStateOf(false) }
            val selectedCategory = state.category
            val categoryLabel = if (selectedCategory == null) {
                Copy.allCategoriesText(state.total)
            } else {
                Copy.categoryText(selectedCategory, state.categoryCounts[selectedCategory] ?: 0)
            }
            Box(modifier = Modifier.fillMaxWidth()) {
                com.meayu.fanfan.ui.common.GlassButton(
                    text = categoryLabel,
                    onClick = { categoryMenuExpanded = true },
                    style = com.meayu.fanfan.ui.common.GlassButtonStyle.Neutral,
                    height = 44.dp,
                    icon = { Icon(imageVector = Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp)) },
                )
                // 下拉浮在独立窗口里拿不到页面背景，按玻璃弹层（L2 的实色回退档 + 缘光）上色
                DropdownMenu(
                    expanded = categoryMenuExpanded,
                    onDismissRequest = { categoryMenuExpanded = false },
                    shape = RoundedCornerShape(AppShape.LG),
                    containerColor = com.meayu.fanfan.ui.common.glassPopupTint(),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        com.meayu.fanfan.ui.common.glassPopupRim(),
                    ),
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

            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                com.meayu.fanfan.ui.common.SelectedChip(
                    selected = state.tab == FoodsTab.ALL,
                    onClick = { vm.setTab(FoodsTab.ALL) },
                    label = Copy.TAB_ALL,
                )
                com.meayu.fanfan.ui.common.SelectedChip(
                    selected = state.tab == FoodsTab.FAVORITE,
                    onClick = { vm.setTab(FoodsTab.FAVORITE) },
                    label = Copy.TAB_FAVORITE,
                )
                com.meayu.fanfan.ui.common.SelectedChip(
                    selected = state.tab == FoodsTab.BLOCKED,
                    onClick = { vm.setTab(FoodsTab.BLOCKED) },
                    label = Copy.SEAL_SWITCH_LABEL,
                )
            }

            Spacer(Modifier.height(8.dp))

            if (state.items.isEmpty()) {
                // 空原因要分得清：搜不到、收藏为空、封印为空、只剩封印、分类为空不是一回事。
                val emptyText = when {
                    state.total == 0 -> Copy.EMPTY_FOODS
                    state.query.isNotBlank() -> Copy.emptySearchText(state.query.trim())
                    // 叠加条件先于单条件：以前分类筛把收藏/封印筛空时，文案还说“还没有收藏/封印”，
                    // 明明是被分类挡住了，不是真的没有。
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
                    if (state.total == 0) {
                        com.meayu.fanfan.ui.common.SignBarsHero(compact = true)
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    if (state.total == 0) {
                        Spacer(Modifier.height(16.dp))
                        com.meayu.fanfan.ui.common.GlassButton(text = Copy.GO_ADD, onClick = onAdd, height = 44.dp)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .scrollEdgeFade(enabled = foodsLazyState.firstVisibleItemIndex > 0 || foodsLazyState.firstVisibleItemScrollOffset > 40),
                    state = foodsLazyState,
                    // 底部留出玻璃悬浮条 + 添加按钮的位置，最后一行不被压住
                    contentPadding = PaddingValues(
                        bottom = 24.dp + com.meayu.fanfan.ui.common.LocalDockInset.current,
                    ),
                ) {
                    itemsIndexed(state.items, key = { _, it -> it.id }) { index, food ->
                        // 列表错峰（dsh-go stagger 30ms / 上升 8dp，前 8 项）：只做装饰，不阻塞点击。
                        // 减少动效时跳过，不重播（滚动回滚不再重放）。
                        val context = androidx.compose.ui.platform.LocalContext.current
                        val animatorScale = remember { android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) }
                        val anim = remember(food.id) { androidx.compose.animation.core.Animatable(1f) }
                        androidx.compose.runtime.LaunchedEffect(food.id) {
                            if (animatorScale == 0f) {
                                anim.snapTo(1f)
                            } else {
                                anim.snapTo(0f)
                                anim.animateTo(
                                    1f,
                                    androidx.compose.animation.core.tween(
                                        durationMillis = com.meayu.fanfan.ui.theme.AppMotion.QUICK_MS,
                                        delayMillis = minOf(index, com.meayu.fanfan.ui.theme.AppMotion.STAGGER_LIMIT) * com.meayu.fanfan.ui.theme.AppMotion.STAGGER_MS,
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
                            FoodRow(
                                food = food,
                                inKitchen = food.name in state.kitchenNames,
                                onEdit = { onEdit(food.id) },
                                onAddToKitchen = { vm.addToKitchen(food) },
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }

    }
}

@Composable
private fun FoodRow(
    food: Food,
    inKitchen: Boolean,
    onEdit: () -> Unit,
    onAddToKitchen: () -> Unit,
) {
    FanfanCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit() },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FoodCoverImage(
                coverUri = food.coverUri,
                name = food.name,
                modifier = Modifier.size(52.dp).clip(RoundedCornerShape(AppShape.SM)),
                category = food.category,
                sampleTargetDp = 52.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = food.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (food.isFavorite) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = Copy.FAVORITE_DONE,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                // 标签用极轻的小胶囊，价格/辣度仍是纯文字：一行里只留一处强调，
                // 免得 64dp 封面 + 两个按钮 + 火焰图标把名字挤到只剩半截。
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MetaTag(text = food.category)
                    if (food.kind == FoodKind.BRAND) {
                        Spacer(Modifier.width(4.dp))
                        // 「店」是类型标记，不是分类：用次要容器色拉开，避免和分类胶囊同权。
                        MetaTag(text = Copy.BRAND_TAG, secondary = true)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${PriceLevel.label(food.priceLevel)} · ${SpicyLevel.label(food.spicy)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            // 行尾「加进小厨房」：未加入 = +，已加入 = ✓，不再和底栏「小厨房」撞图标。
            com.meayu.fanfan.ui.common.GlassIconButton(
                onClick = onAddToKitchen,
                size = 38.dp,
            ) {
                Icon(
                    imageVector = if (inKitchen) Icons.Filled.Check else Icons.Filled.Add,
                    contentDescription = if (inKitchen) Copy.alreadyInKitchenText(food.name) else Copy.ADD_TO_KITCHEN,
                    tint = if (inKitchen) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun MetaTag(text: String, secondary: Boolean = false) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = if (secondary) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        modifier = Modifier
            .clip(AppShape.Capsule)
            .background(
                if (secondary) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.surfaceContainerLow,
            )
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}
