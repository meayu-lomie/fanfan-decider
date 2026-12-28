package com.meayu.fanfan.ui.theme

import androidx.compose.ui.graphics.Color
import com.meayu.fanfan.ui.common.GlassTier
import com.meayu.fanfan.ui.common.GlassTokens
import com.meayu.fanfan.ui.common.blendOver
import com.meayu.fanfan.ui.common.cardTintAlpha
import com.meayu.fanfan.ui.common.glassTintAlpha
import com.meayu.fanfan.ui.common.refractionRimPx
import com.meayu.fanfan.ui.common.scrimColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 液态玻璃契约（docs/04 §7.3）：
 * - 三档模糊/饱和度、玻璃底色 alpha、回退档单调关系；
 * - 玻璃上的文字在最坏底色（白/黑）上仍过 AA（玻璃底半透明，必须按混合色算）；
 * - 1.2.0 起按四套主题各算一遍：tint 取主题 cardTint / floatTint，ink 取 onSurface。
 */
class GlassTokensTest {

    private val concreteThemes = listOf(ThemeColor.ZHAOLU, ThemeColor.TIANQING, ThemeColor.WANXIA, ThemeColor.XINGYE)

    @Test
    fun tiers_grow_with_layer_depth() {
        assertTrue(GlassTokens.L2_BLUR > GlassTokens.L1_BLUR)
        assertTrue(GlassTokens.L2_SATURATION > GlassTokens.L1_SATURATION)
        assertTrue(GlassTokens.FLOAT_ALPHA_LIGHT > GlassTokens.CARD_ALPHA_DARK)
    }

    @Test
    fun alpha_stays_in_ported_range() {
        // 浮层 alpha 取岁岁念 --bg-card-float 的浅深两档；卡片取 --bg-card
        // 暗色档因要压白盘底抬到 .80/.72（见 GlassTokens 注释），高于岁岁念原值
        assertTrue(GlassTokens.FLOAT_ALPHA_LIGHT in 0.70f..0.95f)
        assertTrue(GlassTokens.FLOAT_ALPHA_DARK in 0.70f..0.90f)
        assertTrue(GlassTokens.CARD_ALPHA_LIGHT in 0.60f..0.85f)
        assertTrue(GlassTokens.CARD_ALPHA_DARK in 0.65f..0.85f)
    }

    @Test
    fun blur_supported_uses_glass_alpha_and_fallback_is_more_opaque() {
        listOf(GlassTier.L1, GlassTier.L2, GlassTier.L3).forEach { tier ->
            listOf(true, false).forEach { dark ->
                val glass = glassTintAlpha(tier, dark, blurSupported = true)
                val fallback = glassTintAlpha(tier, dark, blurSupported = false)
                assertTrue("fallback 必须更实：$tier dark=$dark", fallback > glass)
            }
        }
        listOf(true, false).forEach { dark ->
            assertTrue(cardTintAlpha(dark, blurSupported = false) > cardTintAlpha(dark, blurSupported = true))
        }
    }

    @Test
    fun glass_ink_passes_aa_over_white_and_black_backdrops_in_all_themes() {
        // 玻璃会压在封面照片上（可能是纯白盘底或纯黑桌面），两种最坏底色都要过 AA。
        // tint 用主题的 floatTint（控件/底栏）与 cardTint（卡片），ink 用主题 onSurface。
        concreteThemes.forEach { theme ->
            val p = fanfanPalette(theme)
            val dark = theme.isDark()
            val alpha = glassTintAlpha(GlassTier.L1, dark, blurSupported = true)
            val cardAlpha = cardTintAlpha(dark, blurSupported = true)
            listOf(Color.White, Color.Black).forEach { base ->
                listOf(p.floatTint to alpha, p.cardTint to cardAlpha).forEach { (tint, a) ->
                    val blended = blendOver(tint, a, base)
                    val ratio = contrastRatio(p.onSurface, blended)
                    assertTrue(
                        "$theme 底=$base tint=${tint} 对比度 ${"%.2f".format(ratio)}",
                        ratio >= 4.5,
                    )
                }
            }
        }
    }

    @Test
    fun rim_light_comes_from_top_left() {
        assertTrue(GlassTokens.RIM_TOP_LIGHT > GlassTokens.RIM_LEFT_LIGHT)
        assertTrue(GlassTokens.RIM_LEFT_LIGHT > GlassTokens.RIM_BOTTOM_LIGHT)
        assertTrue(GlassTokens.RIM_TOP_DARK > GlassTokens.RIM_LEFT_DARK)
        assertEquals(0.26f, GlassTokens.RIM_BOTTOM_DARK, 0.0001f)
    }

    @Test
    fun scrim_dims_more_in_dark_mode() {
        assertTrue(scrimColor(dark = true).alpha > scrimColor(dark = false).alpha)
        assertTrue(scrimColor(dark = false).alpha in 0.20f..0.35f)
        assertTrue(scrimColor(dark = true).alpha in 0.45f..0.60f)
    }

    @Test
    fun refraction_rim_clamps_to_short_side() {
        assertEquals(44f, refractionRimPx(rimPx = 44f, shortSidePx = 400f), 0.001f)
        assertEquals(44f, refractionRimPx(rimPx = 44f, shortSidePx = 200f), 0.001f)
        assertEquals(100f / 3.5f, refractionRimPx(rimPx = 44f, shortSidePx = 100f), 0.001f)
        assertEquals(0f, refractionRimPx(rimPx = 44f, shortSidePx = 0f), 0.001f)
    }

    @Test
    fun motion_budget_is_in_glass_range() {
        assertTrue(GlassTokens.MOTION_MS in 180..320)
    }

    private fun contrastRatio(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun luminance(c: Color): Double {
        fun channel(v: Float): Double {
            val s = v.toDouble()
            return if (s <= 0.03928) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)
    }
}
