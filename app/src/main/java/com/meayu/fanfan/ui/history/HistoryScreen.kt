package com.meayu.fanfan.ui.history

import com.meayu.fanfan.domain.Copy
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.meayu.fanfan.domain.RatingValue
import com.meayu.fanfan.ui.common.FoodCoverImage

@Composable
fun HistoryScreen(vm: HistoryViewModel = viewModel(), onFoodClick: (Long) -> Unit = {}) {
    val state by vm.state.collectAsStateWithLifecycle()
    var deleteTarget by remember { mutableStateOf<Long?>(null) }

    if (state.groups.isEmpty()) {
        Box(
            Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = Copy.HISTORY_EMPTY,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
    ) {
        // 评分、删记录失败时要有提示通道：以前失败只吞掉，用户只能凭“行还在”推断失败。
        // state 是 by 委托的属性，不能对 state.message 做智能转换：先取到局部变量再判空。
        val errorMessage = state.message
        if (errorMessage != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(12.dp),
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
            Text(
                text = Copy.historyTotalText(state.total),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            // 统计以前只有最近 7 天：现在给 7 天、30 天两个档，切换只重算统计不重读库。
            // 窗口内没记录时不摆空卡，改成一句话，免得看着像出 bug 了。
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.statsWindowDays == 7,
                    onClick = { vm.setStatsWindow(7) },
                    label = { Text(Copy.RECENT_7_DAYS) },
                )
                FilterChip(
                    selected = state.statsWindowDays == 30,
                    onClick = { vm.setStatsWindow(30) },
                    label = { Text(Copy.RECENT_30_DAYS) },
                )
            }
            Spacer(Modifier.height(12.dp))
            val stats = state.stats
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
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                    ),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            text = Copy.historyWindowText(stats.windowDays),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = Copy.historySummaryText(stats.totalInWindow, stats.streakDays),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        if (stats.topCategories.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = Copy.TOP_CATEGORY_PREFIX + stats.topCategories.joinToString(" · ") { Copy.topCategoryText(it.name, it.count) },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        if (stats.topFoods.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = Copy.TOP_FOOD_TITLE,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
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
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = Copy.topFoodTimesText(top.count),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }

        state.groups.forEach { group ->
            item(key = group.dateLabel) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = group.dateLabel,
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(Modifier.height(4.dp))
                HorizontalDivider()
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
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(Copy.DELETE_RECORD_TITLE) },
            text = { Text(Copy.DELETE_RECORD_TEXT) },
            confirmButton = {
                TextButton(onClick = {
                    deleteTarget?.let(vm::deleteRecord)
                    deleteTarget = null
                }) { Text(Copy.DELETE) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text(Copy.CANCEL) }
            },
        )
    }
}

@Composable
private fun HistoryItem(row: HistoryRow, onRate: (Int) -> Unit, onDelete: () -> Unit, onFoodClick: (() -> Unit)?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onFoodClick != null) Modifier.clickable { onFoodClick() } else Modifier)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FoodCoverImage(
            coverUri = row.coverUri,
            name = row.foodName,
            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)),
            category = row.category,
            sampleTargetDp = 48.dp,
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = row.mealLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.padding(horizontal = 6.dp))
                Text(text = row.foodName, style = MaterialTheme.typography.bodyLarge)
            }
            Spacer(Modifier.height(6.dp))
            // 原来三个评分块加一个文字删除挤在同一行：窄屏上总宽超了，
            // 删除按钮先被压扁、字显示不全。现在评分块自己横向滚动，
            // 删除改成固定 48dp 的图标按钮，永远有完整位置，不再被挤。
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
                    RatingChip(Copy.RATING_GOOD, row.rating == RatingValue.GOOD) { onRate(RatingValue.GOOD) }
                    RatingChip(Copy.RATING_SOSO, row.rating == RatingValue.SOSO) { onRate(RatingValue.SOSO) }
                    RatingChip(Copy.RATING_NEVER, row.rating == RatingValue.NEVER) { onRate(RatingValue.NEVER) }
                }
                IconButton(onClick = onDelete) {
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

@Composable
private fun RatingChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
    )
}
