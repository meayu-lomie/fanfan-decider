package com.meayu.fanfan.ui.foods

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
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
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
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
import com.meayu.fanfan.ui.common.GlassDialog
import com.meayu.fanfan.ui.common.GlassField
import com.meayu.fanfan.ui.common.GlassIconButton
import com.meayu.fanfan.ui.common.JournalColors
import com.meayu.fanfan.ui.common.PaperTapeStrip
import com.meayu.fanfan.ui.common.SelectedChip
import com.meayu.fanfan.ui.common.StampActionButton
import com.meayu.fanfan.ui.common.TicketActionButton
import com.meayu.fanfan.ui.common.journalDark
import com.meayu.fanfan.ui.common.journalEdge
import com.meayu.fanfan.ui.common.journalKraft
import com.meayu.fanfan.ui.common.journalPaper
import com.meayu.fanfan.ui.common.pressScale
import com.meayu.fanfan.ui.common.scrollEdgeFade
import com.meayu.fanfan.ui.common.showFeedbackSnackbar
import com.meayu.fanfan.ui.common.showUndoSnackbar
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

    LaunchedEffect(state.message, state.canUndoTemplate) {
        val msg = state.message ?: return@LaunchedEffect
        if (state.canUndoTemplate) {
            // 刚导入完模板菜：3.5 秒内可撤销，只删这一批里没动过的行
            val result = snackbarHostState.showUndoSnackbar(msg, Copy.UNDO)
            if (result == SnackbarResult.ActionPerformed) vm.undoTemplateImport() else vm.clearMessage()
        } else {
            snackbarHostState.showFeedbackSnackbar(msg)
            vm.clearMessage()
        }
    }

    val foodsLazyState = rememberLazyListState()
    val foodsGridState = rememberLazyGridState()
    var moreMenuExpanded by remember { mutableStateOf(false) }
    var searchFocused by remember { mutableStateOf(false) }
    // 顶部区滚动收起状态（纯状态机见 FoodsHeaderAutoHide）
    var headerState by remember { mutableStateOf(FoodsHeaderAutoHide.State()) }
    val density = LocalDensity.current
    val collapseThreshold = remember(density) { with(density) { 48.dp.toPx() } }
    val appContext = LocalContext.current
    val systemAnimScale = remember(appContext) {
        android.provider.Settings.Global.getFloat(appContext.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }
    val headerEnterMs = if (systemAnimScale == 0f) 0 else AppMotion.HEADER_ENTER_MS
    val headerExitMs = if (systemAnimScale == 0f) 0 else AppMotion.HEADER_EXIT_MS
    val scrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput) {
                    headerState = FoodsHeaderAutoHide.onScroll(
                        state = headerState,
                        deltaY = available.y,
                        threshold = collapseThreshold,
                        // 搜索框聚焦（正在输入）时别收：收起会把输入框移出组合，焦点和键盘一起掉
                        canCollapse = !searchFocused,
                    )
                }
                return Offset.Zero
            }
        }
    }

    // 切视图 / 切页签 / 换分类 / 改搜索：列表回顶并展开顶部区
    LaunchedEffect(state.viewMode, state.tab, state.category, state.query) {
        headerState = FoodsHeaderAutoHide.expanded()
        if (state.items.isNotEmpty()) {
            if (state.viewMode == FoodsViewMode.GRID) foodsGridState.scrollToItem(0) else foodsLazyState.scrollToItem(0)
        }
    }
    LaunchedEffect(searchFocused) {
        if (searchFocused) headerState = FoodsHeaderAutoHide.expanded()
    }

    Scaffold(
        containerColor = Color.Transparent,
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(horizontal = 16.dp),
        ) {
            // 顶部区（页头 + 搜索 + 分类牌 + 页签）整块随滚动收起/展开（1.3.4）
            AnimatedVisibility(
                visible = !headerState.collapsed,
                enter = expandVertically(
                    animationSpec = tween(headerEnterMs, easing = AppMotion.EmphasizedDecelerate),
                    expandFrom = Alignment.Top,
                ) + fadeIn(tween(headerEnterMs)),
                exit = shrinkVertically(
                    animationSpec = tween(headerExitMs, easing = AppMotion.EmphasizedAccelerate),
                    shrinkTowards = Alignment.Top,
                ) + fadeOut(tween(headerExitMs)),
            ) {
                Column {
                    Spacer(Modifier.height(12.dp))
                    com.meayu.fanfan.ui.common.JournalPageHeader(
                        title = Copy.TAB_FOODS,
                        subtitle = "${state.total} 道",
                        modifier = Modifier,
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                // 列表 / 网格切换：图标显示的是「点了会切到什么」
                                GlassIconButton(onClick = { vm.toggleViewMode() }, size = 42.dp) {
                                    Icon(
                                        painter = painterResource(
                                            if (state.viewMode == FoodsViewMode.GRID) R.drawable.ic_view_list else R.drawable.ic_view_grid,
                                        ),
                                        contentDescription = if (state.viewMode == FoodsViewMode.GRID) Copy.VIEW_SWITCH_TO_LIST else Copy.VIEW_SWITCH_TO_GRID,
                                    )
                                }
                                // 「更多」菜单：模板菜 / 批量添加 / 清掉模板菜，都收在这里，不给页面再塞一排按钮
                                Box {
                                    GlassIconButton(onClick = { moreMenuExpanded = true }, size = 42.dp) {
                                        Icon(Icons.Filled.MoreVert, contentDescription = Copy.FOODS_MORE)
                                    }
                                    DropdownMenu(
                                        expanded = moreMenuExpanded,
                                        onDismissRequest = { moreMenuExpanded = false },
                                        shape = RoundedCornerShape(2.dp),
                                        containerColor = com.meayu.fanfan.ui.common.glassPopupTint(),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, com.meayu.fanfan.ui.common.glassPopupRim()),
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(Copy.TEMPLATE_ADD_TITLE) },
                                            onClick = {
                                                moreMenuExpanded = false
                                                vm.openTemplateDialog()
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(Copy.BATCH_ADD_TITLE) },
                                            onClick = {
                                                moreMenuExpanded = false
                                                vm.openBatchDialog()
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(Copy.TEMPLATE_CLEAN_TITLE) },
                                            onClick = {
                                                moreMenuExpanded = false
                                                vm.openCleanDialog()
                                            },
                                        )
                                    }
                                }
                                StampActionButton(
                                    text = Copy.ADD,
                                    onClick = onAdd,
                                    height = 42.dp,
                                    icon = { Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                )
                            }
                        },
                    )
                    Spacer(Modifier.height(12.dp))
                    GlassField(
                        value = state.query,
                        onValueChange = vm::setQuery,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().onFocusChanged { searchFocused = it.isFocused },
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
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(journalKraft(journalDark()))
                                    .border(1.dp, journalEdge(journalDark()), RoundedCornerShape(2.dp))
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
                                shape = RoundedCornerShape(2.dp),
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
                }
            }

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
                                Spacer(Modifier.height(10.dp))
                                // 空菜单时最省事的两条路：整组导入模板菜 / 整段粘贴菜名
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    TicketActionButton(
                                        text = Copy.TEMPLATE_ADD_TITLE,
                                        onClick = { vm.openTemplateDialog() },
                                        height = 44.dp,
                                    )
                                    TicketActionButton(
                                        text = Copy.BATCH_ADD_TITLE,
                                        onClick = { vm.openBatchDialog() },
                                        height = 44.dp,
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (state.viewMode == FoodsViewMode.GRID) {
                // 网格视图（1.3.4）：两列封面卡，宽屏自适应多列；顶部区收起后网格占满整屏
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 150.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollConnection)
                        .scrollEdgeFade(enabled = foodsGridState.firstVisibleItemIndex > 0 || foodsGridState.firstVisibleItemScrollOffset > 40),
                    state = foodsGridState,
                    contentPadding = PaddingValues(bottom = 24.dp + com.meayu.fanfan.ui.common.LocalDockInset.current),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(state.items, key = { it.id }) { food ->
                        FoodGridCard(
                            food = food,
                            inKitchen = food.name in state.kitchenNames,
                            onEdit = { onEdit(food.id) },
                            onAddToKitchen = { vm.addToKitchen(food) },
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollConnection)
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

    // ---- 模板菜导入弹窗（1.3.4）：按组勾选，组名后的数字是库里还没有、这次能加进来的道数 ----
    if (state.templateDialogOpen) {
        GlassDialog(
            onDismissRequest = { vm.closeTemplateDialog() },
            title = { Text(Copy.TEMPLATE_ADD_TITLE) },
            text = {
                Column {
                    Text(
                        text = Copy.TEMPLATE_ADD_DESC,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        state.templateGroups.forEach { group ->
                            SelectedChip(
                                selected = group.id in state.templateSelected,
                                onClick = { vm.toggleTemplateGroup(group.id) },
                                label = "${group.label} ${group.fresh}",
                            )
                        }
                    }
                }
            },
            confirmButton = {
                StampActionButton(
                    text = Copy.templateImportText(state.templateImportCount),
                    onClick = { vm.importTemplate() },
                    enabled = state.templateImportCount > 0,
                    height = 44.dp,
                )
            },
            dismissButton = {
                TicketActionButton(text = Copy.CANCEL, onClick = { vm.closeTemplateDialog() }, height = 44.dp)
            },
        )
    }

    // ---- 批量粘贴弹窗（1.3.4）----
    if (state.batchDialogOpen) {
        GlassDialog(
            onDismissRequest = { vm.closeBatchDialog() },
            title = { Text(Copy.BATCH_ADD_TITLE) },
            text = {
                Column {
                    Text(
                        text = Copy.BATCH_ADD_HINT,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    GlassField(
                        value = state.batchInput,
                        onValueChange = vm::setBatchInput,
                        singleLine = false,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                    )
                }
            },
            confirmButton = {
                StampActionButton(
                    text = Copy.BATCH_ADD_CONFIRM,
                    onClick = { vm.batchAdd() },
                    enabled = state.batchInput.isNotBlank(),
                    height = 44.dp,
                )
            },
            dismissButton = {
                TicketActionButton(text = Copy.CANCEL, onClick = { vm.closeBatchDialog() }, height = 44.dp)
            },
        )
    }

    // ---- 清掉模板菜确认弹窗（1.3.4）----
    if (state.cleanDialogOpen) {
        GlassDialog(
            onDismissRequest = { vm.closeCleanDialog() },
            title = { Text(Copy.TEMPLATE_CLEAN_TITLE) },
            text = { Text(Copy.templateCleanText(state.cleanCandidateCount)) },
            confirmButton = {
                StampActionButton(
                    text = Copy.TEMPLATE_CLEAN_CONFIRM,
                    onClick = { vm.confirmCleanTemplate() },
                    height = 44.dp,
                    danger = true,
                )
            },
            dismissButton = {
                TicketActionButton(text = Copy.CANCEL, onClick = { vm.closeCleanDialog() }, height = 44.dp)
            },
        )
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
            .clip(RoundedCornerShape(2.dp))
            .background(if (selected) journalPaper(dark) else journalKraft(dark))
            .border(if (selected) 1.5.dp else 1.dp, if (selected) scheme.primary else journalEdge(dark), RoundedCornerShape(2.dp))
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
                .shadow(2.dp, RoundedCornerShape(2.dp), clip = false, ambientColor = LocalAppColors.current.shadowTint, spotColor = LocalAppColors.current.shadowTint)
                .clip(RoundedCornerShape(2.dp))
                .background(journalPaper(dark))
                .border(1.dp, journalEdge(dark), RoundedCornerShape(2.dp))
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
                        .clip(RoundedCornerShape(2.dp))
                        .background(journalKraft(dark))
                        .border(1.dp, journalEdge(dark), RoundedCornerShape(2.dp))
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
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(2.dp)).border(1.dp, journalEdge(dark), RoundedCornerShape(2.dp)),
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

/**
 * 网格视图的菜卡（1.3.4）：邮票纸卡 + 1:1 封面（无封面走分类占位）+ 文楷菜名（最多两行）+
 * 牛皮纸分类标签 + 价格/辣度小字 + 收藏心；封面右下角保留进小厨房的小圆钮，点卡片进编辑页。
 */
@Composable
private fun FoodGridCard(
    food: Food,
    inKitchen: Boolean,
    onEdit: () -> Unit,
    onAddToKitchen: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = journalDark()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(2.dp), clip = false, ambientColor = LocalAppColors.current.shadowTint, spotColor = LocalAppColors.current.shadowTint)
            .clip(RoundedCornerShape(2.dp))
            .background(journalPaper(dark))
            .border(1.dp, journalEdge(dark), RoundedCornerShape(2.dp))
            .clickable { onEdit() },
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
            FoodCoverImage(
                coverUri = food.coverUri,
                name = food.name,
                modifier = Modifier.fillMaxSize(),
                category = food.category,
                sampleTargetDp = 120.dp,
            )
            GlassIconButton(
                onClick = onAddToKitchen,
                size = 32.dp,
                modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp),
            ) {
                Icon(
                    imageVector = if (inKitchen) Icons.Filled.Check else Icons.Filled.Add,
                    contentDescription = if (inKitchen) Copy.alreadyInKitchenText(food.name) else Copy.ADD_TO_KITCHEN,
                    tint = if (inKitchen) scheme.secondary else scheme.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = food.name,
                fontFamily = FanfanFonts.Display,
                fontSize = 19.sp,
                lineHeight = 24.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = scheme.onSurface,
                // 固定两行高度：单行菜名和两行菜名的卡片上下对齐
                modifier = Modifier.heightIn(min = 44.dp),
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MetaKraftTag(text = food.category)
                if (food.kind == FoodKind.BRAND) {
                    Spacer(Modifier.width(4.dp))
                    MetaKraftTag(text = Copy.BRAND_TAG, secondary = true)
                }
                Spacer(Modifier.weight(1f))
                if (food.isFavorite) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = Copy.FAVORITE_DONE,
                        tint = scheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = "${PriceLevel.label(food.priceLevel)}·${SpicyLevel.label(food.spicy)}",
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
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
            .clip(RoundedCornerShape(2.dp))
            .background(if (secondary) scheme.secondaryContainer else journalKraft(journalDark()))
            .padding(horizontal = 5.dp, vertical = 2.dp),
    )
}
