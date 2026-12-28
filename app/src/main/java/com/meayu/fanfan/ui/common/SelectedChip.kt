package com.meayu.fanfan.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.meayu.fanfan.ui.theme.AppShape

/**
 * 胶囊选择芯片（实色体系）：
 * - 未选中：surface + 1dp outline（可见）+ onSurface；
 * - 选中：primaryContainer + 1.5dp primary + onPrimaryContainer（与底栏选中块同一套语法）；
 * - 选中态不插 ✓：以前 ✓ 占布局宽度，点击会让 FlowRow 里的整行 chip 重排跳动；
 * - [neutral] 给「随便」这类重置项用中性 secondaryContainer，与具体口味选项在视觉上分组。
 * 触控高度 ≥ 44dp。
 */
@Composable
fun SelectedChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    neutral: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction, pressedScale = 0.96f)
    val container = if (!selected) scheme.surface else if (neutral) scheme.secondaryContainer else scheme.primaryContainer
    val ink = if (!selected) scheme.onSurface else if (neutral) scheme.onSecondaryContainer else scheme.onPrimaryContainer
    val border = if (!selected) scheme.outline else if (neutral) scheme.secondary else scheme.primary
    val backdrop = LocalGlassBackdrop.current
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = Modifier
            .heightIn(min = 44.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            // 未选中：玻璃材质（缘光即描边）；选中：实色 primaryContainer（要一眼看出选中）
            .then(if (!selected) Modifier.glass(backdrop = backdrop, shape = AppShape.Capsule, tier = GlassTier.L1) else Modifier),
        interactionSource = interaction,
        shape = AppShape.Capsule,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = container,
            selectedLabelColor = ink,
            containerColor = if (selected) scheme.surface else Color.Transparent,
            labelColor = scheme.onSurface,
        ),
        border = if (selected) BorderStroke(1.5.dp, border) else null,
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
    )
}
