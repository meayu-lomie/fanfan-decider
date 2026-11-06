package com.meayu.fanfan.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 主题契约：默认 pink 必须真的落在粉，不许再被老 id 迁移规则拽去暮紫。
 *
 * 0.9.13 修的 bug：`Settings.themeColor` 默认就是 "pink"，而 `fromId("pink")` 当时映射到 DUSK，
 * 于是「默认浅粉」实际一直是紫色；旧 PINK 色值 `#B07A9E` 本身也是藕紫，白字对比度只有 3.43。
 * 这两条现在钉死在这里，改回去必须让测试变红。
 */
class ThemeColorTest {

    @Test
    fun legacy_pink_maps_to_pink_not_dusk() {
        assertEquals(ThemeColor.PINK, ThemeColor.fromId("pink"))
    }

    @Test
    fun legacy_ids_keep_their_targets() {
        assertEquals(ThemeColor.AMBER, ThemeColor.fromId("warm"))
        assertEquals(ThemeColor.DAIQING, ThemeColor.fromId("blue"))
        assertEquals(ThemeColor.TURQUOISE, ThemeColor.fromId("green"))
        assertEquals(ThemeColor.DUSK, ThemeColor.fromId("purple"))
        assertEquals(ThemeColor.WALLPAPER, ThemeColor.fromId("dynamic"))
        assertEquals(ThemeColor.MIST, ThemeColor.fromId(null))
        assertEquals(ThemeColor.MIST, ThemeColor.fromId("nonsense"))
    }

    @Test
    fun pink_light_palette_is_rose_with_pink_neutrals() {
        val p = fanfanPalette(ThemeColor.PINK, dark = false)
        assertEquals(Color(0xFFB25070), p.primary)
        // 中性面也换成暖粉：继续用雾蓝底，整页会读成灰紫
        assertEquals(Color(0xFFFFF6FA), p.background)
        assertEquals(Color(0xFFFDEEF5), p.backdropTop)
        assertEquals(Color(0xFFFCE3EC), p.primaryContainer)
    }

    @Test
    fun white_text_on_pink_primary_passes_aa() {
        val primary = fanfanPalette(ThemeColor.PINK, dark = false).primary
        assertTrue(
            "白字对比度只有 ${"%.2f".format(contrastRatio(primary, Color.White))}",
            contrastRatio(primary, Color.White) >= 4.5,
        )
    }

    @Test
    fun other_colors_keep_mist_neutrals() {
        val mist = fanfanPalette(ThemeColor.MIST, dark = false)
        val dusk = fanfanPalette(ThemeColor.DUSK, dark = false)
        assertEquals(Color(0xFFF0F4FD), mist.background)
        assertEquals(mist.background, dusk.background)
        assertEquals(mist.surfaceVariant, dusk.surfaceVariant)
    }

    @Test
    fun dark_pink_uses_warm_slate() {
        val p = fanfanPalette(ThemeColor.PINK, dark = true)
        assertEquals(Color(0xFF221B1F), p.background)
        assertEquals(Color(0xFFE8A4BE), p.primary)
    }

    @Test
    fun no_purple_material_baseline_leaks() {
        // M3 默认的 tertiary / inverseSurface 都是紫调，不覆盖就会从 Snackbar、Tooltip、
        // 少数组件里漏出来。这里钉住：tertiary 跟主色一致，反色跟正文/底色互换。
        listOf(true, false).forEach { dark ->
            val p = fanfanPalette(ThemeColor.PINK, dark)
            assertEquals(p.primary, p.tertiary)
            assertEquals(p.primaryContainer, p.tertiaryContainer)
            assertEquals(p.onBackground, p.inverseSurface)
            assertEquals(p.background, p.inverseOnSurface)
        }
    }

    @Test
    fun text_on_cards_passes_aa_in_both_modes() {
        // 卡片容器面是 surfaceContainer：正文与提示字压在上面都得过 AA（4.5:1）
        listOf(true, false).forEach { dark ->
            val p = fanfanPalette(ThemeColor.PINK, dark)
            assertTrue(
                "正文/surfaceContainer dark=$dark",
                contrastRatio(p.onSurface, p.container) >= 4.5,
            )
            assertTrue(
                "提示字/surfaceContainer dark=$dark",
                contrastRatio(p.onSurfaceVariant, p.container) >= 4.5,
            )
        }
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
