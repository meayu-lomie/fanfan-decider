package com.meayu.fanfan.ui.common

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import com.meayu.fanfan.ui.theme.AppShape

/**
 * 内容卡片（1.2.0 起改玻璃卡，照岁岁念的半透明卡面 + 缘光 + 对角光泽）。
 *
 * 之前 1.1.0 让内容层保持实色，是怕文字压在会糊的底上；岁岁念整页都是玻璃卡且可读，
 * 关键在 tint alpha 够厚（朝露 .68 / 天青 .76）+ 页面底是柔和光斑而非高对比照片。
 * 味签的封面图在卡内而非卡底，不会透到文字下面。
 *
 * 卡片 16dp 大圆角（Liquid Glass 几何），内部封面/缩略图用 concentric 圆角。
 * 在编辑页等无 [GlassBackdrop] 的场景传 null，走材质回退档（高 alpha 实色）。
 */
@Composable
fun FanfanCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(AppShape.MD),
    backdrop: GlassBackdrop? = LocalGlassBackdrop.current,
    content: @Composable ColumnScope.() -> Unit,
) {
    androidx.compose.foundation.layout.Column(
        modifier = modifier
            .glass(
                backdrop = backdrop,
                shape = shape,
                tier = GlassTier.L1,
                card = true,
            ),
        content = content,
    )
}

/** 让深层卡片不必逐层传 [GlassBackdrop]；顶层（列表页根）提供。 */
val LocalGlassBackdrop = staticCompositionLocalOf<GlassBackdrop?> { null }
