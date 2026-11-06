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
 * 统一的「玻璃卡片」。
 *
 * 以前四个页面各抄了一份：`Color.White.copy(alpha = 0.62f)` 叠在浅色底上、
 * `0.05f` 叠在深色底上，再靠 `surface.luminance() < 0.5f` 分叉。问题有两个：
 * 1. 浅色下白 62% 盖在近白页面上，卡片和页面几乎同色，层次全靠 0.5dp 半透明描边，
 *    实际是「看不出卡片、字像散在背景上」；
 * 2. 分叉判断用的是 `surface`（等于页面底色）当明暗探针，语义错了，换主题就容易走错分支。
 *
 * 现在只认主题角色：容器面用 `surfaceContainer`（比页面深/浅一档），描边换成 1dp 实色
 * `outlineVariant`，深色浅色都由配色表决定，页面里不再出现白 alpha 常量。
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
