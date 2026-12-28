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
 * 手账纸面胶囊芯片：
 * - 未选中：奶油纸实底 + 柔棕细描边 + 贴纸白边（纸面 sticker）+ onSurface；
 * - 选中：浅草莓粉 primaryContainer 实底 + 1.5dp primary 边 + onPrimaryContainer；
 * - 选中态不插 ✓（避免 FlowRow 重排）；「随便」用中性奶咖 secondaryContainer。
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
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = Modifier
            .heightIn(min = 44.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .then(
                if (!selected) {
                    Modifier.glass(
                        shape = AppShape.Capsule,
                        tier = GlassTier.L1,
                        tintOverride = container,
                    )
                } else Modifier,
            ),
        interactionSource = interaction,
        shape = AppShape.Capsule,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = container,
            selectedLabelColor = ink,
            containerColor = Color.Transparent,
            labelColor = ink,
        ),
        border = if (selected) BorderStroke(GlassTokens.SELECTED_BORDER_WIDTH, border) else null,
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
    )
}
