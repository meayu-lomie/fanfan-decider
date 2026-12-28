package com.meayu.fanfan.ui.theme

import androidx.compose.ui.graphics.Color
import com.meayu.fanfan.ui.common.GlassTokens
import com.meayu.fanfan.ui.common.paperFillColor
import com.meayu.fanfan.ui.common.scrimColor
import com.meayu.fanfan.ui.common.stickerRimColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 奶油手账纸面材质 token 契约（1.3.0 起取代玻璃契约，docs/04 §7.3）：
 * - 纸面填充恒为不透明实色（alpha == 1f），tintOverride 也不允许把底色调透明；
 * - 描边、贴纸白边、阴影、遮罩数值钉住；
 * - 浅色贴纸白边用奶白，深色用浅可可棕，不出现暗底突兀纯白粗框；
 * - 不再有模糊/折射/回退档（编译期即保证 refraction 等函数已删除）。
 */
class GlassTokensTest {

    private val concreteThemes = listOf(ThemeColor.CREAM, ThemeColor.CREAM_DARK)

    @Test
    fun paper_tokens_match_spec_values() {
        assertEquals(1f, GlassTokens.BORDER_WIDTH.value, 0.001f)
        assertEquals(1.5f, GlassTokens.SELECTED_BORDER_WIDTH.value, 0.001f)
        assertEquals(2.5f, GlassTokens.STICKER_BORDER_WIDTH.value, 0.001f)
        assertEquals(2f, GlassTokens.CARD_SHADOW.value, 0.001f)
        assertEquals(2f, GlassTokens.BUTTON_SHADOW.value, 0.001f)
        assertEquals(6f, GlassTokens.DOCK_SHADOW.value, 0.001f)
        assertTrue(GlassTokens.DIALOG_SHADOW > GlassTokens.DOCK_SHADOW)
        assertEquals(64f, GlassTokens.DOCK_HEIGHT.value, 0.001f)
        assertEquals(10f, GlassTokens.DOCK_VERTICAL_PADDING.value, 0.001f)
        assertEquals(64f, GlassTokens.TOP_BAR_HEIGHT.value, 0.001f)
    }

    @Test
    fun paper_fill_is_always_opaque_for_card_float_and_override() {
        concreteThemes.forEach { t ->
            val p = fanfanPalette(t)
            assertEquals(p.cardTint, paperFillColor(card = true, cardTint = p.cardTint, floatTint = p.floatTint))
            assertEquals(p.floatTint, paperFillColor(card = false, cardTint = p.cardTint, floatTint = p.floatTint))
            // 即使调用方传了半透明 override，纸面材质也要压成实色（不让背景文字透上来）
            val override = paperFillColor(card = false, cardTint = p.cardTint, floatTint = p.floatTint, tintOverride = Color.Red.copy(alpha = 0.2f))
            assertEquals(1f, override.alpha, 0.0001f)
            assertEquals(Color.Red, override)
        }
    }

    @Test
    fun sticker_rim_is_cream_in_light_and_cocoa_in_dark() {
        val darkRim = Color(0xFF5A4234)
        assertEquals(Color.White, stickerRimColor(dark = false, lightRim = Color.White, darkRim = darkRim))
        assertEquals(darkRim, stickerRimColor(dark = true, lightRim = Color.White, darkRim = darkRim))
    }

    @Test
    fun scrim_dims_more_in_dark_mode_and_uses_warm_cocoa() {
        val light = scrimColor(dark = false)
        val dark = scrimColor(dark = true)
        assertTrue(dark.alpha > light.alpha)
        assertTrue(light.alpha in 0.28f..0.36f)
        assertTrue(dark.alpha in 0.50f..0.62f)
        // 暖可可遮罩 R > B（不是纯黑灰）
        assertTrue(light.red > light.blue)
        assertTrue(dark.red > dark.blue)
    }

    @Test
    fun motion_budget_is_unchanged() {
        assertEquals(240, GlassTokens.MOTION_MS)
        assertTrue(GlassTokens.MOTION_MS in 180..320)
        assertFalse(scrimColor(dark = false).alpha == scrimColor(dark = true).alpha)
    }
}
