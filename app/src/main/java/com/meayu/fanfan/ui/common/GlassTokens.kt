package com.meayu.fanfan.ui.common

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * 玻璃材质的数值与纯函数（docs/04 §7.3 是唯一事实源）。
 *
 * 单独成文件是为了让 JVM 单测直接钉住档位与对比度（不依赖 Compose 运行时）。
 * 1.2.0 起材质参数照岁岁念：缘光/sheen/遮罩直接取 CSS 的 --rim-* / --glass-sheen / --overlay，
 * tint 色与 alpha 由主题的 AppColors 给出（cardTint / floatTint + 本文件的 alpha 档）。
 * 真模糊仅 Android 12+，低版本走回退档。
 */
object GlassTokens {
    val L1_BLUR = 20.dp
    val L2_BLUR = 28.dp
    const val L1_SATURATION = 1.5f
    const val L2_SATURATION = 1.6f
    // 卡片 / 浮层 tint 不透明度。岁岁念原值：--bg-card 朝露 .68 / 天青 .76 / 晚霞 .42 / 星夜 .44，
    // --bg-card-float 朝露 .80 / 天青 .88 / 晚霞 .38 / 星夜 .40。味签的玻璃会压在封面照片上
    //（可能是纯白盘底），暗色档按原值压白底只有 1.9，所以暗色抬到 .80 / .72（GlassTokensTest 钉住）；
    // 浅色档保持原值附近。这是味签自己的约束，不是岁岁念的问题。
    const val CARD_ALPHA_LIGHT = 0.72f
    const val CARD_ALPHA_DARK = 0.72f
    const val FLOAT_ALPHA_LIGHT = 0.84f
    const val FLOAT_ALPHA_DARK = 0.80f
    // 无模糊回退：底色几乎铺实，保证字仍然读得清
    const val FALLBACK_ALPHA_LIGHT = 0.90f
    const val FALLBACK_ALPHA_DARK = 0.86f
    // 缘光：单一光源在左上，顶亮、底暗（浅色亮白 + 淡暗底边；深色压低亮度）。
    // 数值即岁岁念 --rim-top / --rim-left / --rim-bottom。
    const val RIM_TOP_LIGHT = 0.85f
    const val RIM_LEFT_LIGHT = 0.45f
    const val RIM_BOTTOM_LIGHT = 0.07f
    const val RIM_TOP_DARK = 0.20f
    const val RIM_LEFT_DARK = 0.10f
    const val RIM_BOTTOM_DARK = 0.26f
    // 对角光泽（左上 → 右下 42% 处归零）；浅色 0.4 / 深色 0.1 即岁岁念 --glass-sheen
    const val SHEEN_LIGHT = 0.40f
    const val SHEEN_DARK = 0.10f
    // 弹层遮罩：岁岁念 --overlay（朝露 .28 / 天青 .26 / 晚霞 .55 / 星夜 .56）
    const val SCRIM_ALPHA_LIGHT = 0.27f
    const val SCRIM_ALPHA_DARK = 0.55f
    // L3 折射：只弯边缘带（技能规定 ~44dp 带、中央平直），短边至少 3.5 倍带宽
    val REFRACTION_RIM = 44.dp
    const val REFRACTION_RIM_MAX_RATIO = 1f / 3.5f
    // 玻璃动效：技能曲线 cubic-bezier(0.32, 0.72, 0, 1)，180–320ms
    const val MOTION_MS = 240
    // 顶栏高度（M3 TopAppBar 默认 64dp），编辑页内容要让出这一截
    val TOP_BAR_HEIGHT = 64.dp
    val DOCK_HEIGHT = 64.dp
    val DOCK_VERTICAL_PADDING = 10.dp
    // 滚动边缘渐隐高度（iOS 26 用渐隐替代硬分割线）
    val SCROLL_EDGE_FADE = 26.dp
}

enum class GlassTier { L1, L2, L3 }

/** 玻璃面描边：FULL 四边缘光（浮起的药丸/弹层）；BOTTOM 只在底边压一条发丝线（通栏顶栏）。 */
enum class GlassRim { FULL, BOTTOM }

/**
 * 色调底不透明度：有模糊走玻璃档，没模糊抬到回退档（浅/深各一档）。
 * L1（控件）/ L3（底栏）用浮层档，L2（弹层）同浮层档；卡片用 [cardTintAlpha]。
 */
internal fun glassTintAlpha(tier: GlassTier, dark: Boolean, blurSupported: Boolean): Float = when {
    blurSupported -> if (dark) GlassTokens.FLOAT_ALPHA_DARK else GlassTokens.FLOAT_ALPHA_LIGHT
    dark -> GlassTokens.FALLBACK_ALPHA_DARK
    else -> GlassTokens.FALLBACK_ALPHA_LIGHT
}

/** 内容卡片（L1 但 tint 更厚）：有模糊用主题的卡片档，无模糊铺实。 */
internal fun cardTintAlpha(dark: Boolean, blurSupported: Boolean): Float = when {
    blurSupported -> if (dark) GlassTokens.CARD_ALPHA_DARK else GlassTokens.CARD_ALPHA_LIGHT
    dark -> GlassTokens.FALLBACK_ALPHA_DARK
    else -> GlassTokens.FALLBACK_ALPHA_LIGHT
}

/** 单向缘光：顶亮、左次之、底暗（光源在左上）。 */
internal fun glassRimBrush(dark: Boolean): Brush {
    val top = Color.White.copy(alpha = if (dark) GlassTokens.RIM_TOP_DARK else GlassTokens.RIM_TOP_LIGHT)
    val left = Color.White.copy(alpha = if (dark) GlassTokens.RIM_LEFT_DARK else GlassTokens.RIM_LEFT_LIGHT)
    val bottom = Color.Black.copy(alpha = if (dark) GlassTokens.RIM_BOTTOM_DARK else GlassTokens.RIM_BOTTOM_LIGHT)
    return Brush.verticalGradient(
        0f to top,
        0.4f to left.copy(alpha = left.alpha * 0.35f),
        1f to bottom,
    )
}

internal fun rimTopHairline(dark: Boolean): Color =
    Color.White.copy(alpha = if (dark) GlassTokens.RIM_TOP_DARK else GlassTokens.RIM_TOP_LIGHT)

/** 弹层遮罩色：浅色黑 27%、深色黑 55%（深浅各一档）。 */
internal fun scrimColor(dark: Boolean): Color =
    Color.Black.copy(alpha = if (dark) GlassTokens.SCRIM_ALPHA_DARK else GlassTokens.SCRIM_ALPHA_LIGHT)

/** 折射带宽：取 44dp 与短边 1/3.5 的较小值（小尺寸控件不会让带宽溢出）。 */
internal fun refractionRimPx(rimPx: Float, shortSidePx: Float): Float =
    minOf(rimPx, shortSidePx * GlassTokens.REFRACTION_RIM_MAX_RATIO)

/** 玻璃色调底叠在最坏底色（白/黑/最亮帧）上的混合色，用于算玻璃上文字的对比度。 */
internal fun blendOver(tint: Color, alpha: Float, base: Color): Color = Color(
    red = tint.red * alpha + base.red * (1f - alpha),
    green = tint.green * alpha + base.green * (1f - alpha),
    blue = tint.blue * alpha + base.blue * (1f - alpha),
    alpha = 1f,
)
