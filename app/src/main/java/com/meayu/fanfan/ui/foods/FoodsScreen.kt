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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.meayu.fanfan.data.room.Food
import com.meayu.fanfan.domain.CATEGORIES
import com.meayu.fanfan.domain.FoodKind
import com.meayu.fanfan.domain.PriceLevel
import com.meayu.fanfan.ui.common.FoodCoverImage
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
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAdd,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(Copy.ADD) },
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
                value = state.query,
                onValueChange = vm::setQuery,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(Copy.SEARCH_HINT) },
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
                FilterChip(
                    selected = state.tab == FoodsTab.ALL,
                    onClick = { vm.setTab(FoodsTab.ALL) },
                    label = { Text(Copy.TAB_ALL) },
                )
                FilterChip(
                    selected = state.tab == FoodsTab.FAVORITE,
                    onClick = { vm.setTab(FoodsTab.FAVORITE) },
                    label = { Text(Copy.TAB_FAVORITE) },
                )
                FilterChip(
                    selected = state.tab == FoodsTab.BLOCKED,
                    onClick = { vm.setTab(FoodsTab.BLOCKED) },
                    label = { Text(Copy.SEAL_SWITCH_LABEL) },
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
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = emptyText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 88.dp),
                ) {
                    items(state.items, key = { it.id }) { food ->
                        FoodRow(food = food, onEdit = { onEdit(food.id) }, onAddToKitchen = { vm.addToKitchen(food) })
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun FoodRow(food: Food, onEdit: () -> Unit, onAddToKitchen: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit() }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FoodCoverImage(
            coverUri = food.coverUri,
            name = food.name,
            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)),
            category = food.category,
            sampleTargetDp = 56.dp,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = food.name, style = MaterialTheme.typography.bodyLarge)
                if (food.isFavorite) {
                    Text(
                        text = " ❤",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Text(
                text = buildString {
                    append(food.category)
                    append(" · ")
                    append(PriceLevel.label(food.priceLevel))
                    append(" · ")
                    append(SpicyLevel.label(food.spicy))
                    if (food.kind == FoodKind.BRAND) append(Copy.BRAND_SUFFIX)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(onClick = onAddToKitchen) { Text(Copy.ADD_TO_KITCHEN, maxLines = 1) }
        IconButton(onClick = onEdit) {
            Icon(Icons.Filled.Create, contentDescription = Copy.EDIT)
        }
    }
}
