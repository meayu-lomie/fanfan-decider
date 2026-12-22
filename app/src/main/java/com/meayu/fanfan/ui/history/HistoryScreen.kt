package com.meayu.fanfan.ui.history

import com.meayu.fanfan.domain.Copy
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.material.icons.filled.Done
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.meayu.fanfan.domain.RatingValue
import com.meayu.fanfan.ui.common.FoodCoverImage
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.meayu.fanfan.ui.theme.AppShape
import com.meayu.fanfan.ui.common.scrollEdgeFade
import com.meayu.fanfan.ui.common.showUndoSnackbar

@Composable
fun HistoryScreen(
    vm: HistoryViewModel = viewModel(),
    onFoodClick: (Long) -> Unit = {},
    onGoHome: () -> Unit = {},
) {
    val state by vm.state.collectAsStateWithLifecycle()
    var deleteTarget by remember { mutableStateOf<Long?>(null) }
    var heatExpanded by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val snackbar = com.meayu.fanfan.ui.LocalSnackbarHostState.current

    // 删除记录后的撤销：Snackbar 固定 5 秒（其他错误提示仍走列表顶部错误卡）
    LaunchedEffect(state.message, state.canUndoDelete) {
        val msg = state.message ?: return@LaunchedEffect
        if (!state.canUndoDelete) return@LaunchedEffect
        val result = snackbar.showUndoSnackbar(msg, Copy.UNDO, timeoutMs = 5000L)
        if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) vm.undoDeleteRecord()
        vm.consumeMessage()
    }

    if (state.groups.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = Copy.TAB_HISTORY,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(16.dp))
            Icon(
                imageVector = Icons.Filled.DateRange,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(40.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = Copy.HISTORY_EMPTY,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            com.meayu.fanfan.ui.common.GlassButton(text = Copy.DECIDE_FOR_ME, onClick = onGoHome, height = 44.dp)
        }
        return
    }

    val historyLazyState = androidx.compose.foundation.lazy.rememberLazyListState()
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .scrollEdgeFade(enabled = historyLazyState.firstVisibleItemIndex > 0 || historyLazyState.firstVisibleItemScrollOffset > 40),
        state = historyLazyState,
        // 底部避让悬浮玻璃底栏
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = 16.dp + com.meayu.fanfan.ui.common.LocalDockInset.current,
        ),
    ) {
        // 评分、删记录失败时要有提示通道：以前失败只吞掉，用户只能凭“行还在”推断失败。
        // state 是 by 委托的属性，不能对 state.message 做智能转换：先取到局部变量再判空。
        val errorMessage = state.message?.takeIf { !state.canUndoDelete }
        if (errorMessage != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(AppShape.MD),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = vm::consumeMessage) { Text(Copy.GOT_IT) }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
        item {
            com.meayu.fanfan.ui.common.PageHeader(
                title = Copy.TAB_HISTORY,
                subtitle = Copy.historyTotalText(state.total),
            )
            Spacer(Modifier.height(12.dp))
            // 统计以前只有最近 7 天：现在给 7 天、30 天两个档，切换只重算统计不重读库。
            // 窗口内没记录时不摆空卡，改成一句话，免得看着像出 bug 了。
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                com.meayu.fanfan.ui.common.SelectedChip(
                    selected = state.statsWindowDays == 7,
                    onClick = { vm.setStatsWindow(7) },
                    label = Copy.RECENT_7_DAYS,
                )
                com.meayu.fanfan.ui.common.SelectedChip(
                    selected = state.statsWindowDays == 30,
                    onClick = { vm.setStatsWindow(30) },
                    label = Copy.RECENT_30_DAYS,
                )
            }
            Spacer(Modifier.height(12.dp))
            val stats = state.stats
            if (stats != null) {
                Text(
                    text = Copy.historyConclusionText(
                        state.statsWindowDays,
                        stats.totalInWindow,
                        stats.topFoods.firstOrNull()?.name,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(10.dp))
            }
            if (stats == null) {
                Text(
                    text = Copy.historyWindowEmptyText(state.statsWindowDays),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
            }
            stats?.let { stats ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outline,
                    ),
                    shape = RoundedCornerShape(AppShape.MD),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        // 大数字：顿数与连续天数并列展示，方便扫一眼
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Column {
                                Text(
                                    text = "${stats.totalInWindow}",
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontSize = 32.sp,
                                        letterSpacing = (-0.5).sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = Copy.HISTORY_MEAL_UNIT,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Column {
                                Text(
                                    text = "${stats.streakDays}",
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontSize = 32.sp,
                                        letterSpacing = (-0.5).sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = Copy.HISTORY_STREAK_UNIT,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        if (stats.topFoods.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = Copy.TOP_FOOD_TITLE,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            stats.topFoods.forEachIndexed { index, top ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onFoodClick(top.foodId) }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${index + 1}. ${top.name}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = Copy.topFoodTimesText(top.count),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }

        // 84 天热力：GitHub 式布局——横轴是周，纵轴是周一到周日，格子按可用宽度均分。
        // 以前是固定 12dp × 7 列的网格，只占屏幕左边一小块，右边空着，看着"没铺开"。
        if (state.heatCells.isNotEmpty()) {
            item(key = "heatmap") {
                val allCells = state.heatCells
                // 默认只露最近 4 周（28 天），点「展开 84 天」再看全量；数据少时不再占近半屏
                val cells = if (heatExpanded) allCells else allCells.takeLast(28)
                val leadingBlanks = cells.first().date.dayOfWeek.value - 1
                val weekCount = (leadingBlanks + cells.size + 6) / 7
                Column(Modifier.fillMaxWidth()) {
                    Text(
                        text = if (heatExpanded) Copy.HEATMAP_TITLE else Copy.HEATMAP_TITLE_4W,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    for (row in 0 until 7) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            repeat(weekCount) { col ->
                                val index = col * 7 + row - leadingBlanks
                                val cell = cells.getOrNull(index)
                                if (cell == null) {
                                    // 首列前面的空位用透明占位，保持方格对齐。
                                    Spacer(Modifier.size(24.dp))
                                } else {
                                    val selected = state.heatDay == cell.date
                                    val color = when (cell.level) {
                                        3 -> MaterialTheme.colorScheme.primary
                                        2 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.62f)
                                        1 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
                                        else -> MaterialTheme.colorScheme.surface
                                    }
                                    val desc = Copy.heatCellDesc(cell.date.monthValue, cell.date.dayOfMonth, cell.count) +
                                        if (selected) Copy.HEAT_SELECTED_SUFFIX else ""
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(color)
                                            .border(
                                                width = if (selected) 2.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
                                                shape = RoundedCornerShape(6.dp),
                                            )
                                            .clickable { vm.toggleHeatDay(cell.date) }
                                            .semantics { contentDescription = desc },
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                    Spacer(Modifier.height(6.dp))
                    // 图例：少 ▢▢▢▢ 多（空格=白底描边，1/2/3 顿=玫瑰深浅）
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = Copy.HEAT_LEGEND_LOW,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(6.dp))
                        listOf(0, 1, 2, 3).forEach { level ->
                            val legendColor = when (level) {
                                3 -> MaterialTheme.colorScheme.primary
                                2 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.62f)
                                1 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
                                else -> MaterialTheme.colorScheme.surface
                            }
                            Box(
                                Modifier
                                    .padding(horizontal = 2.dp)
                                    .size(12.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(legendColor)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(3.dp)),
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = Copy.HEAT_LEGEND_HIGH,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (state.heatDay != null) {
                            Spacer(Modifier.width(4.dp))
                            TextButton(onClick = { vm.toggleHeatDay(null) }) { Text(Copy.CLEAR_HEAT_FILTER) }
                        }
                        if (allCells.size > 28) {
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { heatExpanded = !heatExpanded }) {
                                Text(if (heatExpanded) Copy.HEAT_COLLAPSE else Copy.HEAT_EXPAND)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }

        state.groups.forEach { group ->
            item(key = group.dateLabel) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = group.dateLabel,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(4.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            items(group.rows, key = { it.recordId }) { row ->
                HistoryItem(
                    row = row,
                    onRate = { rating -> vm.rate(row.recordId, rating) },
                    onDelete = { deleteTarget = row.recordId },
                    // 已删除的菜点进去是空白新增页，误导，所以只给还在菜单里的菜开入口。
                    onFoodClick = if (row.foodName == Copy.DELETED_FOOD_NAME) null else ({ onFoodClick(row.foodId) }),
                )
            }
        }
    }

    if (deleteTarget != null) {
        com.meayu.fanfan.ui.common.GlassSheet(
            onDismissRequest = { deleteTarget = null },
            title = { Text(Copy.DELETE_RECORD_TITLE) },
            text = { Text(Copy.DELETE_RECORD_TEXT) },
            confirmLabel = Copy.DELETE,
            onConfirm = {
                deleteTarget?.let(vm::deleteRecord)
                deleteTarget = null
            },
            destructive = true,
        )
    }
}

@Composable
private fun HistoryItem(row: HistoryRow, onRate: (Int) -> Unit, onDelete: () -> Unit, onFoodClick: (() -> Unit)?) {
    // 整行 clickable 包住评价 chip 会误触跳编辑页：点按限到封面+菜名区。
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FoodCoverImage(
            coverUri = row.coverUri,
            name = row.foodName,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(AppShape.SM))
                .then(if (onFoodClick != null) Modifier.clickable { onFoodClick() } else Modifier),
            category = row.category,
            sampleTargetDp = 48.dp,
        )
        Spacer(Modifier.width(10.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .then(if (onFoodClick != null) Modifier.clickable { onFoodClick() } else Modifier),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = row.mealLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.padding(horizontal = 6.dp))
                Text(text = row.foodName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val tones = com.meayu.fanfan.ui.theme.ratingTones(
                        MaterialTheme.colorScheme.background.luminance() < 0.5f,
                    )
                    RatingChip(Copy.RATING_GOOD, row.rating == RatingValue.GOOD, tones.good) { onRate(RatingValue.GOOD) }
                    RatingChip(Copy.RATING_SOSO, row.rating == RatingValue.SOSO, tones.soso) { onRate(RatingValue.SOSO) }
                    RatingChip(Copy.RATING_NEVER, row.rating == RatingValue.NEVER, tones.never) { onRate(RatingValue.NEVER) }
                }
                com.meayu.fanfan.ui.common.GlassIconButton(
                    onClick = onDelete,
                    size = 36.dp,
                    tint = MaterialTheme.colorScheme.error,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = Copy.DELETE_RECORD_DESC,
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

/** 评价三态 chip：选中态用语义色（青绿/琥珀/砖红）+ 勾，未选白底描边；高 48dp。 */
@Composable
private fun RatingChip(
    label: String,
    selected: Boolean,
    tone: com.meayu.fanfan.ui.theme.RatingTone,
    onClick: () -> Unit,
) {
    val shape = AppShape.Capsule
    val bg = if (selected) tone.container else MaterialTheme.colorScheme.surface
    val borderColor = if (selected) tone.border else MaterialTheme.colorScheme.outline
    val fg = if (selected) tone.fg else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(shape)
            .background(bg)
            .border(if (selected) 1.5.dp else 1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Done,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = fg, maxLines = 1)
    }
}
