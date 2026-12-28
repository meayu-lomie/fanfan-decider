package com.meayu.fanfan.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.meayu.fanfan.ui.theme.LocalAppColors

/**
 * 手账票纸卡（1.3.1 邮票文具手账）：实色纸底 + 1dp 柔棕描边 + 2dp 轻投影，圆角默认 8dp。
 * 参数签名保持不变（backdrop 仅为兼容旧调用方保留）。
 */
@Composable
fun FanfanCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp),
    backdrop: GlassBackdrop? = LocalGlassBackdrop.current,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dark = journalDark()
    val shadowCol = LocalAppColors.current.shadowTint
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(2.dp, shape, clip = false, ambientColor = shadowCol, spotColor = shadowCol)
            .clip(shape)
            .background(journalPaper(dark))
            .border(1.dp, journalEdge(dark), shape),
        content = content,
    )
}

val LocalGlassBackdrop = staticCompositionLocalOf<GlassBackdrop?> { null }
