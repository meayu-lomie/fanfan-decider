package com.meayu.fanfan.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.meayu.fanfan.ui.theme.AppShape

/**
 * 胶囊选择芯片（实色体系，1.1.0 重做）：
 * - 未选中：白底 + 1dp 可见描边（outline，不是浅到看不见的 outlineVariant）；
 * - 选中：primaryContainer 底 + 1.5dp primary 描边 + 勾子 + onPrimaryContainer 字（对比 7.5+）；
 * - 触控高度 ≥ 44dp。
 */
@Composable
fun SelectedChip(selected: Boolean, onClick: () -> Unit, label: String) {
    val scheme = MaterialTheme.colorScheme
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = Modifier.heightIn(min = 44.dp),
        shape = AppShape.Capsule,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = scheme.primaryContainer,
            selectedLabelColor = scheme.onPrimaryContainer,
            containerColor = scheme.surface,
            labelColor = scheme.onSurface,
        ),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) scheme.primary else scheme.outline,
        ),
        leadingIcon = if (selected) {
            {
                Icon(
                    imageVector = Icons.Filled.Done,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        } else {
            null
        },
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
    )
}
