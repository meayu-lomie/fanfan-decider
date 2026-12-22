package com.meayu.fanfan.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 主题契约（1.0.2 起只剩浅粉一套）：
 * - 任何历史 id（mist/dusk/warm/blue/dynamic…）都落到 PINK，不报错；
 * - 浅粉主色白字 ≥ 4.5，浅色/深色背景上正文与提示字 ≥ 4.5；
 * - 背景色斑叠完后，正文与提示字仍过 AA（液态玻璃的底）；
 * - 配色内部角色（tertiary / inverse*）不泄漏 M3 基线紫。
 */
class ThemeColorTest {

    @Test
    fun every_legacy_id_falls_back_to_pink() {
        listOf("pink", "mist", "daiqing", "dusk", "turquoise", "amber", "graphite",
            "wallpaper", "warm", "blue", "green", "purple", "dynamic", null, "nonsense")
            .forEach { assertEquals("id=$it", ThemeColor.PINK, ThemeColor.fromId(it)) }
    }

    @Test
    fun pink_light_palette_is_rose_with_pink_neutrals() {
        val p = fanfanPalette(ThemeColor.PINK, dark = false)
        assertEquals(Color(0xFFB25070), p.primary)
        assertEquals(Color(0xFFFFF6FA), p.background)
        assertEquals(Color(0xFFFFF3F8), p.backdropTop)
        assertEquals(Color(0xFFFBE3EC), p.primaryContainer)
        // 1.0.2：secondary 从冷蓝灰换成暖灰玫，和暖粉页不打架
        assertEquals(Color(0xFF7A5A66), p.secondary)
        assertEquals(Color(0xFFF3E3EA), p.secondaryContainer)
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
    fun dark_pink_uses_warm_slate() {
        val p = fanfanPalette(ThemeColor.PINK, dark = true)
        assertEquals(Color(0xFF171216), p.background)
        assertEquals(Color(0xFFE8A4BE), p.primary)
    }

    @Test
    fun no_purple_material_baseline_leaks() {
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
        listOf(true, false).forEach { dark ->
            val p = fanfanPalette(ThemeColor.PINK, dark)
            assertTrue("正文/surfaceContainer dark=$dark", contrastRatio(p.onSurface, p.container) >= 4.5)
            assertTrue("提示字/surfaceContainer dark=$dark", contrastRatio(p.onSurfaceVariant, p.container) >= 4.5)
        }
    }

    @Test
    fun text_on_backdrop_blobs_passes_aa_in_both_modes() {
        // 背景色斑是整页最亮/最彩的地方，正文与提示字压在上面必须仍然过 AA
        // 浅色三团 alpha 0.55 / 0.55 / 0.40，深色 0.55 / 0.55 / 0.45（见 Theme.kt）
        listOf(true, false).forEach { dark ->
            val p = fanfanPalette(ThemeColor.PINK, dark)
            val blobs = listOf(
                p.blobA to (if (dark) 0.30f else 0.34f),
                p.blobB to (if (dark) 0.30f else 0.34f),
                p.blobC to (if (dark) 0.24f else 0.26f),
            )
            blobs.forEachIndexed { i, (blob, alpha) ->
                val bg = blend(blob, p.backdropTop, alpha)
                assertTrue("正文/色斑$i dark=$dark", contrastRatio(p.onBackground, bg) >= 4.5)
                assertTrue("提示字/色斑$i dark=$dark", contrastRatio(p.onSurfaceVariant, bg) >= 4.5)
            }
        }
    }

    private fun blend(fg: Color, bg: Color, alpha: Float): Color = Color(
        red = fg.red * alpha + bg.red * (1f - alpha),
        green = fg.green * alpha + bg.green * (1f - alpha),
        blue = fg.blue * alpha + bg.blue * (1f - alpha),
        alpha = 1f,
    )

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
