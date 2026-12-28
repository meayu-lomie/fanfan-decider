package com.meayu.fanfan.ui.common

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 纸面贴纸材质的数值 token（1.3.0「奶油手账」起取代玻璃数值；docs/04 §7.3 是唯一事实源）。
 *
 * 文件名与 `GlassTokens` 类名保留，避免各 Screen 的 import 跟着改；
 * 数值含义全部换成纸面：描边宽、轻阴影、贴纸白边、遮罩。
 * 模糊（L1_BLUR/L2_BLUR/饱和度）、缘光、sheen、L3 折射与低版本模糊回退档全部退役删除。
 */
object GlassTokens {
    // 描边：内侧 1dp 柔棕细线，选中态 1.5dp 主色线
    val BORDER_WIDTH: Dp = 1.dp
    val SELECTED_BORDER_WIDTH: Dp = 1.5.dp
    // 贴纸白边：贴在柔棕细线内侧的一圈实色边（宽 2.5dp），手账贴纸的「切边」
    val STICKER_BORDER_WIDTH: Dp = 2.5.dp
    // 轻阴影（柔棕 spot/ambient，不用冷黑）
    val CARD_SHADOW: Dp = 2.dp
    val BUTTON_SHADOW: Dp = 2.dp
    val FLOAT_SHADOW: Dp = 6.dp
    val DOCK_SHADOW: Dp = 6.dp
    val DIALOG_SHADOW: Dp = 10.dp
    // 弹层遮罩：暖可可色压暗，不用纯黑
    const val SCRIM_ALPHA_LIGHT = 0.32f
    const val SCRIM_ALPHA_DARK = 0.56f
    // 动效与几何（沿用原有节奏）
    const val MOTION_MS = 240
    val TOP_BAR_HEIGHT = 64.dp
    val DOCK_HEIGHT = 64.dp
    val DOCK_VERTICAL_PADDING = 10.dp
    val SCROLL_EDGE_FADE = 26.dp
}

/**
 * 兼容签名保留的层级枚举：L1 用于控件/卡片/导航，L2 用于对话框/弹层。
 * L3（折射）已随玻璃退役删除；两档现在只差阴影厚度与弹层语义，不再有任何模糊。
 */
enum class GlassTier { L1, L2 }

/** 描边范围：FULL 四边纸面描边 + 贴纸边；BOTTOM 只在底边压一条柔棕细线（通栏顶栏）。 */
enum class GlassRim { FULL, BOTTOM }

/** 纸面填充色：始终不透明（alpha 恒为 1），tintOverride 只改色不改不透明度。 */
internal fun paperFillColor(
    card: Boolean,
    cardTint: Color,
    floatTint: Color,
    tintOverride: Color? = null,
): Color {
    val base = tintOverride ?: if (card) cardTint else floatTint
    return base.copy(alpha = 1f)
}

/** 贴纸切边色：亮色用奶白，暗色用浅可可棕（避免暗底上突兀纯白粗框）。 */
internal fun stickerRimColor(dark: Boolean, lightRim: Color = Color.White, darkRim: Color): Color =
    if (dark) darkRim else lightRim

/** 弹层遮罩色：暖可可色，浅色 32%、深色 56%。 */
internal fun scrimColor(dark: Boolean): Color =
    Color(0xFF2A1B12).copy(alpha = if (dark) GlassTokens.SCRIM_ALPHA_DARK else GlassTokens.SCRIM_ALPHA_LIGHT)
