package com.meayu.fanfan.ui.foods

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
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.meayu.fanfan.data.room.Food
import com.meayu.fanfan.domain.CATEGORIES
import com.meayu.fanfan.domain.FoodKind
import com.meayu.fanfan.domain.PriceLevel
import com.meayu.fanfan.ui.common.FanfanCard
import com.meayu.fanfan.ui.common.FoodCoverImage
import com.meayu.fanfan.ui.theme.AppFieldShape
import com.meayu.fanfan.ui.common.SpicyFlames
import com.meayu.fanfan.domain.SpicyLevel

@Composable
fun FoodsScreen(
    onEdit: (Long) -> Unit,
    onAdd: () -> Unit,
    vm: FoodsViewModel = viewModel(),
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
            OutlinedTextField(
                shape = AppFieldShape,
                value = state.query,
                onValueChange = vm::setQuery,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(Copy.SEARCH_HINT) },
                label = { Text(Copy.SEARCH_HINT) },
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
            // 0.9.11 起分类改下拉：以前 8 个分类芯片横向排布，窄屏上要向右滑才能看完，
            // 还把列表顶占了一整行。现在一个下拉框就装下全部分类，菜数照样显示。
            var categoryMenuExpanded by remember { mutableStateOf(false) }
            val categoryLabel = if (state.category == null) {
                Copy.allCategoriesText(state.total)
            } else {
                "${state.category} ${state.categoryCounts[state.category] ?: 0}"
            }
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { categoryMenuExpanded = true }) {
                    Text(Copy.categoryText(categoryLabel), maxLines = 1)
                    Spacer(Modifier.width(4.dp))
                    Icon(imageVector = Icons.Filled.ArrowDropDown, contentDescription = null)
                }
                DropdownMenu(
                    expanded = categoryMenuExpanded,
                    onDismissRequest = { categoryMenuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(Copy.allCategoriesText(state.total)) },
                        onClick = { vm.setCategory(null); categoryMenuExpanded = false },
                    )
                    CATEGORIES.forEach { category ->
                        DropdownMenuItem(
                            text = { Text("$category ${state.categoryCounts[category] ?: 0}") },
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
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(40.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = emptyText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    if (state.total == 0) {
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = onAdd) { Text(Copy.GO_ADD) }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 88.dp),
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
                            FoodRow(food = food, onEdit = { onEdit(food.id) }, onAddToKitchen = { vm.addToKitchen(food) })
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun FoodRow(food: Food, onEdit: () -> Unit, onAddToKitchen: () -> Unit) {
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
                modifier = Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)),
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
                        MetaTag(text = Copy.BRAND_TAG)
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
            TextButton(
                onClick = onAddToKitchen,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = Copy.ADD_TO_KITCHEN,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun MetaTag(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}
