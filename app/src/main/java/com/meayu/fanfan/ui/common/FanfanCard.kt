package com.meayu.fanfan.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.meayu.fanfan.ui.theme.AppShape

/**
 * 内容卡片（实色，内容层不做玻璃——文字不能压在会糊的底上）。
 *
 * 1.0.3 起按 Liquid Glass 的几何规则：卡片 16dp 大圆角 + 1dp 描边，内部封面/缩略图/标签
 * 用 concentric 圆角（卡片圆角 − 内边距），不再用 14dp 这种"方"角。
 */
@Composable
fun FanfanCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(AppShape.MD),
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        content = content,
    )
}
