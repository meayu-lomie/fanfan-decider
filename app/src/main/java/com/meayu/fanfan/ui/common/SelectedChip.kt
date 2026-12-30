package com.meayu.fanfan.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * 打孔纸标签芯片（方案 B）：
 * 左侧固定尺寸小圆孔（选中填主色，未选为纸孔色，宽度不变不跳动）+ 纸标签圆角矩形。
 * 触控高 ≥44dp。
 */
@Composable
fun SelectedChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    neutral: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = journalDark()
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction, pressedScale = 0.96f)
    val bg = if (selected) {
        if (neutral) scheme.secondaryContainer else scheme.primaryContainer
    } else journalPaper(dark)
    val borderCol = when {
        selected && neutral -> scheme.secondary
        selected -> scheme.primary
        else -> journalEdge(dark)
    }
    val ink = if (selected) {
        if (neutral) scheme.onSecondaryContainer else scheme.onPrimaryContainer
    } else scheme.onSurface

    Row(
        modifier = modifier
            .heightIn(min = 44.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(2.dp))
            .background(bg)
            .border(if (selected) 1.5.dp else 1.dp, borderCol, RoundedCornerShape(2.dp))
            .clickable(interactionSource = interaction, indication = null, role = Role.Checkbox, onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        androidx.compose.foundation.Canvas(Modifier.size(8.dp)) {
            drawCircle(color = if (selected) borderCol else bg, radius = size.minDimension / 2f)
            drawCircle(color = borderCol, radius = size.minDimension / 2f, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = ink,
            maxLines = 1,
        )
    }
}
