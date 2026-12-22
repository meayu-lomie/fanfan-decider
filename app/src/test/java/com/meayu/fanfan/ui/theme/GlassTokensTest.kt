package com.meayu.fanfan.ui.theme

import androidx.compose.ui.graphics.Color
import com.meayu.fanfan.ui.common.GlassTier
import com.meayu.fanfan.ui.common.GlassTokens
import com.meayu.fanfan.ui.common.blendOver
import com.meayu.fanfan.ui.common.glassTintAlpha
import com.meayu.fanfan.ui.common.refractionRimPx
import com.meayu.fanfan.ui.common.scrimColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 液态玻璃契约（docs/04 §7.3）：
 * - 三档模糊/饱和度、玻璃底色 alpha、回退档单调关系；
 * - 玻璃上的文字在最坏底色（白/黑）上仍过 AA（玻璃底半透明，必须按混合色算）。
 */
class GlassTokensTest {

    @Test
    fun tiers_grow_with_layer_depth() {
        assertTrue(GlassTokens.L2_BLUR > GlassTokens.L1_BLUR)
        assertTrue(GlassTokens.L2_SATURATION > GlassTokens.L1_SATURATION)
        assertTrue(GlassTokens.L2_ALPHA_LIGHT > GlassTokens.L1_ALPHA_LIGHT)
        assertTrue(GlassTokens.L2_ALPHA_DARK > GlassTokens.L1_ALPHA_DARK)
    }

    @Test
    fun alpha_stays_in_skill_range() {
        // 浅色走技能默认档 0.55–0.7；深色因要压在亮封面上，高于默认 0.35–0.5（见上方注释）
        assertTrue(GlassTokens.L1_ALPHA_LIGHT in 0.55f..0.70f)
        assertTrue(GlassTokens.L2_ALPHA_LIGHT in 0.70f..0.90f)
        assertTrue(GlassTokens.L1_ALPHA_DARK in 0.70f..0.80f)
        assertTrue(GlassTokens.L2_ALPHA_DARK in 0.70f..0.90f)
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
    }

    @Test
    fun glass_ink_passes_aa_over_white_and_black_backdrops() {
        // 玻璃会压在封面照片上（可能是纯白盘底或纯黑桌面），两种最坏底色都要过 AA。
        // 浅色取浅粉中性面（surfaceContainer #FBEDF3）+ 主文字 #2A1F25；
        // 深色取暖石板（#2C2429）+ 主文字 #EFE6EA。玻璃上的字只用主文字色（见 GlassDockItem）。
        listOf(
            Triple(Color(0xFFFFFFFF), Color(0xFF241820), false),
            Triple(Color(0xFF221B20), Color(0xFFF4EAEE), true),
        ).forEach { (tint, ink, dark) ->
            listOf(GlassTier.L1, GlassTier.L2, GlassTier.L3).forEach { tier ->
                listOf(Color.White, Color.Black).forEach { base ->
                    val alpha = glassTintAlpha(tier, dark, blurSupported = true)
                    val blended = blendOver(tint, alpha, base)
                    val ratio = contrastRatio(ink, blended)
                    assertTrue(
                        "$tier dark=$dark 底=$base 对比度 ${"%.2f".format(ratio)}",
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
        assertEquals(0.30f, GlassTokens.RIM_BOTTOM_DARK, 0.0001f)
    }

    @Test
    fun scrim_dims_more_in_dark_mode() {
        assertTrue(scrimColor(dark = true).alpha > scrimColor(dark = false).alpha)
        assertTrue(scrimColor(dark = false).alpha in 0.20f..0.35f)
        assertTrue(scrimColor(dark = true).alpha in 0.35f..0.50f)
    }

    @Test
    fun refraction_rim_clamps_to_short_side() {
        // 大元素：带宽就是 44dp
        assertEquals(44f, refractionRimPx(rimPx = 44f, shortSidePx = 400f), 0.001f)
        // 短边 200：1/3.5 = 57 > 44，仍取 44
        assertEquals(44f, refractionRimPx(rimPx = 44f, shortSidePx = 200f), 0.001f)
        // 小元素：带宽缩到短边 1/3.5，不溢出
        assertEquals(100f / 3.5f, refractionRimPx(rimPx = 44f, shortSidePx = 100f), 0.001f)
        // 短边为 0 时不崩
        assertEquals(0f, refractionRimPx(rimPx = 44f, shortSidePx = 0f), 0.001f)
    }

    @Test
    fun motion_budget_is_in_glass_range() {
        // 技能要求玻璃动效 180–320ms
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
