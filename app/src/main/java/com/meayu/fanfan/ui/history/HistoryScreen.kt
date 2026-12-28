package com.meayu.fanfan.ui.history

import com.meayu.fanfan.domain.Copy
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.meayu.fanfan.domain.RatingValue
import com.meayu.fanfan.ui.common.FoodCoverImage
import com.meayu.fanfan.ui.common.FanfanCard
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.meayu.fanfan.ui.theme.AppShape
import com.meayu.fanfan.ui.theme.FanfanFonts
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
    val snackbar = com.meayu.fanfan.ui.LocalSnackbarHostState.current

    // 删除记录 / 改评价后的撤销：Snackbar 3.5 秒（其他错误提示仍走列表顶部错误卡）
    LaunchedEffect(state.message, state.canUndoDelete, state.canUndoRating) {
        val msg = state.message ?: return@LaunchedEffect
        when {
            state.canUndoDelete -> {
                val result = snackbar.showUndoSnackbar(msg, Copy.UNDO)
                if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) vm.undoDeleteRecord()
                vm.consumeMessage()
            }
            state.canUndoRating -> {
                val result = snackbar.showUndoSnackbar(msg, Copy.UNDO)
                if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) vm.undoRating() else vm.consumeMessage()
            }
        }
    }

    // 整页空态只在真的没有任何吃饭记录时出现；点热力图筛到 0 顿的日期不能把热力图本身也藏起来（否则没法取消筛选）。
    if (state.total == 0) {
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
            com.meayu.fanfan.ui.home.ImageSticker(com.meayu.fanfan.R.drawable.sticker_ramen, height = 110.dp)
            Spacer(Modifier.height(12.dp))
            Text(
                text = Copy.HISTORY_EMPTY,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            com.meayu.fanfan.ui.common.StampActionButton(text = Copy.DECIDE_FOR_ME, onClick = onGoHome, height = 48.dp)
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
        val errorMessage = state.message?.takeIf { !state.canUndoDelete && !state.canUndoRating }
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
                com.meayu.fanfan.ui.common.FanfanCard(
                    modifier = Modifier.fillMaxWidth(),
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
                                        fontFamily = FanfanFonts.Numeric,
                                        fontSize = 40.sp,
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
                                        fontFamily = FanfanFonts.Numeric,
                                        fontSize = 40.sp,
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
                        // 结论句已经点了第一名；只有出现多个候选时才在卡里列排行，避免同一句话写两遍。
                        if (stats.topFoods.size > 1) {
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

        // 84 天热力：GitHub 式——横轴是周（周一到周日一列），格子按可用宽度均分铺满整行。
        // 不再默认截成 28 天配固定 24dp 方格（那样只占左边五列、右边空一大片，展开才铺满）。
        if (state.heatCells.isNotEmpty()) {
            item(key = "heatmap") {
                val allCells = state.heatCells
                val leadingBlanks = allCells.first().date.dayOfWeek.value - 1
                val weekCount = (leadingBlanks + allCells.size + 6) / 7
                com.meayu.fanfan.ui.common.FanfanCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(6.dp)) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = Copy.HEATMAP_TITLE,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.weight(1f))
                            if (state.heatDay != null) {
                                Text(
                                    text = Copy.CLEAR_HEAT_FILTER,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clip(AppShape.Capsule)
                                        .clickable { vm.toggleHeatDay(null) }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            for (row in 0 until 7) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    repeat(weekCount) { col ->
                                        val index = col * 7 + row - leadingBlanks
                                        val cell = allCells.getOrNull(index)
                                        if (cell == null) {
                                            // 首列周前空位与末列今天之后的日期：等宽透明占位，保证每行严格铺满、列对齐。
                                            Spacer(Modifier.weight(1f).aspectRatio(1f))
                                        } else {
                                            val selected = state.heatDay == cell.date
                                            val color = when (cell.level) {
                                                3 -> MaterialTheme.colorScheme.primary
                                                2 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.62f)
                                                1 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
                                                else -> MaterialTheme.colorScheme.surfaceVariant
                                            }
                                            val desc = Copy.heatCellDesc(cell.date.monthValue, cell.date.dayOfMonth, cell.count) +
                                                if (selected) Copy.HEAT_SELECTED_SUFFIX else ""
                                            val cellShape = androidx.compose.foundation.shape.CircleShape
                                            val stampColor = when (cell.level) {
                                                3 -> MaterialTheme.colorScheme.primary
                                                2 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.62f)
                                                1 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
                                                else -> MaterialTheme.colorScheme.surface
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .padding(1.dp)
                                                    .clip(cellShape)
                                                    .background(stampColor)
                                                    .border(
                                                        width = if (selected) 2.dp else if (cell.level == 0) 1.dp else 1.2.dp,
                                                        color = if (selected) MaterialTheme.colorScheme.onSurface else if (cell.level == 0) MaterialTheme.colorScheme.outline.copy(alpha = 0.45f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                                        shape = cellShape,
                                                    )
                                                    .clickable { vm.toggleHeatDay(cell.date) }
                                                    .semantics { contentDescription = desc },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        // 图例：少 ▢▢▢▢ 多（空格=浅粉灰底描边，1/2/3 顿=玫瑰深浅）
                        Row(verticalAlignment = Alignment.CenterVertically) {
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
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }
                                Box(
                                    Modifier
                                        .padding(horizontal = 2.dp)
                                        .size(12.dp)
                                        .clip(androidx.compose.foundation.shape.CircleShape)
                                        .background(if (level == 0) MaterialTheme.colorScheme.surface else legendColor)
                                        .border(1.dp, if (level == 0) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary, androidx.compose.foundation.shape.CircleShape),
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = Copy.HEAT_LEGEND_HIGH,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        if (state.groups.isEmpty()) {
            item(key = "heat_day_empty") {
                Spacer(Modifier.height(20.dp))
                Text(
                    text = Copy.HISTORY_HEAT_DAY_EMPTY,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = Copy.CLEAR_HEAT_FILTER,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(AppShape.Capsule)
                        .clickable { vm.toggleHeatDay(null) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
        state.groups.forEach { group ->
            item(key = "header_${group.dateLabel}") {
                Spacer(Modifier.height(16.dp))
                com.meayu.fanfan.ui.common.JournalSectionTag(text = group.dateLabel)
                Spacer(Modifier.height(8.dp))
            }
            itemsIndexed(group.rows, key = { _, row -> row.recordId }) { index, row ->
                HistoryItem(
                    row = row,
                    onRate = { rating -> vm.rate(row.recordId, rating) },
                    onDelete = { deleteTarget = row.recordId },
                    // 已删除的菜点进去是空白新增页，误导，所以只给还在菜单里的菜开入口。
                    onFoodClick = if (row.foodName == Copy.DELETED_FOOD_NAME) null else ({ onFoodClick(row.foodId) }),
                )
                if (index < group.rows.lastIndex) Spacer(Modifier.height(8.dp))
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
    // 统一用 FanfanCard 容器：与统计卡/热力卡/食物库行左右边缘完全对齐；
    // 删除按钮固定在第一行最右，评价胶囊三等分整行——每行长度一致，不再随菜名或选中勾号长短漂移。
    com.meayu.fanfan.ui.common.FanfanCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(6.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FoodCoverImage(
                    coverUri = row.coverUri,
                    name = row.foodName,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(AppShape.SM))
                        .then(if (onFoodClick != null) Modifier.clickable { onFoodClick() } else Modifier),
                    category = row.category,
                    sampleTargetDp = 44.dp,
                )
                Spacer(Modifier.width(10.dp))
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .then(if (onFoodClick != null) Modifier.clickable { onFoodClick() } else Modifier),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = row.mealLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = row.foodName,
                        fontFamily = com.meayu.fanfan.ui.theme.FanfanFonts.Display,
                        fontSize = 22.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
                com.meayu.fanfan.ui.common.GlassIconButton(
                    onClick = onDelete,
                    size = 34.dp,
                    tint = MaterialTheme.colorScheme.error,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = Copy.DELETE_RECORD_DESC,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val tones = com.meayu.fanfan.ui.theme.ratingTones(
                    MaterialTheme.colorScheme.background.luminance() < 0.5f,
                )
                RatingChip(Copy.RATING_GOOD, row.rating == RatingValue.GOOD, tones.good, Modifier.weight(1f)) { onRate(RatingValue.GOOD) }
                RatingChip(Copy.RATING_SOSO, row.rating == RatingValue.SOSO, tones.soso, Modifier.weight(1f)) { onRate(RatingValue.SOSO) }
                RatingChip(Copy.RATING_NEVER, row.rating == RatingValue.NEVER, tones.never, Modifier.weight(1f)) { onRate(RatingValue.NEVER) }
            }
        }
    }
}

/** 评价三态 chip：等宽平分父行宽度；选中态用语义色（青绿/琥珀/砖红）+ 勾，未选白底描边。 */
@Composable
private fun RatingChip(
    label: String,
    selected: Boolean,
    tone: com.meayu.fanfan.ui.theme.RatingTone,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(4.dp)
    val bg = if (selected) tone.container else MaterialTheme.colorScheme.surface
    val borderColor = if (selected) tone.border else MaterialTheme.colorScheme.outline
    val fg = if (selected) tone.fg else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .background(bg)
            .border(if (selected) 2.dp else 1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.Center,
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
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
    }
}
