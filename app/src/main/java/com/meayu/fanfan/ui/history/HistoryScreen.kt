package com.meayu.fanfan.ui.history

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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.meayu.fanfan.domain.RatingValue

@Composable
fun HistoryScreen(vm: HistoryViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()

    if (state.groups.isEmpty()) {
        Box(
            Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "还没有记录，去首页决定一顿吧",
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
        item {
            Text(
                text = buildString {
                    append("共记录 ${state.total} 顿")
                    state.topFood?.let { append(" · 最常吃：$it（${state.topCount} 次）") }
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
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
                HistoryItem(row = row, onRate = { rating -> vm.rate(row.recordId, rating) })
            }
        }
    }
}

@Composable
private fun HistoryItem(row: HistoryRow, onRate: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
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
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RatingChip("好吃", row.rating == RatingValue.GOOD) { onRate(RatingValue.GOOD) }
            RatingChip("一般", row.rating == RatingValue.SOSO) { onRate(RatingValue.SOSO) }
            RatingChip("不想再吃", row.rating == RatingValue.NEVER) { onRate(RatingValue.NEVER) }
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
