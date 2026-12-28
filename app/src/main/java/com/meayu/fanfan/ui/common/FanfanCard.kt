package com.meayu.fanfan.ui.common

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import com.meayu.fanfan.ui.theme.AppShape

/**
 * 奶油手账内容卡：实色奶油纸底 + 柔棕细描边 + 贴纸白边 + 柔棕轻投影。
 * [backdrop] 参数保留仅为兼容旧调用方签名，纸面实色不再读取背景采样层。
 */
@Composable
fun FanfanCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(AppShape.MD),
    backdrop: GlassBackdrop? = LocalGlassBackdrop.current,
    content: @Composable ColumnScope.() -> Unit,
) {
    androidx.compose.foundation.layout.Column(
        modifier = modifier.glass(
            backdrop = backdrop,
            shape = shape,
            tier = GlassTier.L1,
            card = true,
        ),
        content = content,
    )
}

/** 兼容占位：保留原 CompositionLocal 签名，纸面材质下内部为 null。 */
val LocalGlassBackdrop = staticCompositionLocalOf<GlassBackdrop?> { null }
