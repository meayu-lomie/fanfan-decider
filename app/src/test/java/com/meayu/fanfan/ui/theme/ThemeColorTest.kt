package com.meayu.fanfan.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 主题契约（1.2.0 起四套「与她的一天」+ 跟随系统）：
 * - 任何历史 id（pink/mist/dusk/warm/blue/dynamic…）都落到 AUTO，不报错；
 * - AUTO 按系统明暗解析：浅→朝露、深→晚霞；固定主题不受系统影响；
 * - 每套主题主色上的按钮字 ≥ 4.5，背景/卡片上正文与提示字 ≥ 4.5，光斑叠完后仍 ≥ 4.5；
 * - 配色内部角色（tertiary / inverse*）不泄漏 M3 基线紫；
 * - 朝露/天青是亮色、晚霞/星夜是暗色，isDark 与 background 亮度一致。
 */
class ThemeColorTest {

    private val concrete = listOf(ThemeColor.ZHAOLU, ThemeColor.TIANQING, ThemeColor.WANXIA, ThemeColor.XINGYE)

    @Test
    fun every_legacy_id_falls_back_to_auto() {
        listOf("pink", "mist", "daiqing", "dusk", "turquoise", "amber", "graphite",
            "wallpaper", "warm", "blue", "green", "purple", "dynamic", null, "nonsense")
            .forEach { assertEquals("id=$it", ThemeColor.AUTO, ThemeColor.fromId(it)) }
    }

    @Test
    fun known_ids_round_trip() {
        ThemeColor.entries.forEach { assertEquals(it, ThemeColor.fromId(it.id)) }
    }

    @Test
    fun auto_resolves_to_zhaolu_in_light_and_wanxia_in_dark() {
        assertEquals(ThemeColor.ZHAOLU, ThemeColor.AUTO.resolve(systemDark = false))
        assertEquals(ThemeColor.WANXIA, ThemeColor.AUTO.resolve(systemDark = true))
        concrete.forEach { assertEquals(it, it.resolve(systemDark = false)); assertEquals(it, it.resolve(systemDark = true)) }
    }

    @Test
    fun dark_flags_match_background_luminance() {
        concrete.forEach { t ->
            val p = fanfanPalette(t)
            assertEquals("$t", t.isDark(), luminance(p.background) < 0.5)
        }
        assertEquals(false, ThemeColor.ZHAOLU.isDark())
        assertEquals(false, ThemeColor.TIANQING.isDark())
        assertEquals(true, ThemeColor.WANXIA.isDark())
        assertEquals(true, ThemeColor.XINGYE.isDark())
    }

    @Test
    fun ported_accent_colors_match_suisui_nian() {
        // 一比一搬运的锚点：--accent
        assertEquals(Color(0xFFC9909A), fanfanPalette(ThemeColor.ZHAOLU).primary)
        assertEquals(Color(0xFF436B93), fanfanPalette(ThemeColor.TIANQING).primary)
        assertEquals(Color(0xFFC4A0A0), fanfanPalette(ThemeColor.WANXIA).primary)
        assertEquals(Color(0xFF8EAAD4), fanfanPalette(ThemeColor.XINGYE).primary)
    }

    @Test
    fun button_text_on_primary_passes_aa_in_all_themes() {
        concrete.forEach { t ->
            val p = fanfanPalette(t)
            val r = contrastRatio(p.onPrimary, p.primary)
            assertTrue("$t 主色按钮字对比度 ${"%.2f".format(r)}", r >= 4.5)
        }
    }

    @Test
    fun no_purple_material_baseline_leaks_in_all_themes() {
        concrete.forEach { t ->
            val p = fanfanPalette(t)
            assertEquals("$t tertiary", p.primary, p.tertiary)
            assertEquals("$t tertiaryContainer", p.primaryContainer, p.tertiaryContainer)
            assertEquals("$t inverseSurface", p.onBackground, p.inverseSurface)
            assertEquals("$t inverseOnSurface", p.background, p.inverseOnSurface)
        }
    }

    @Test
    fun text_on_cards_passes_aa_in_all_themes() {
        concrete.forEach { t ->
            val p = fanfanPalette(t)
            assertTrue("$t 正文/surface", contrastRatio(p.onSurface, p.surface) >= 4.5)
            assertTrue("$t 提示字/surface", contrastRatio(p.onSurfaceVariant, p.surface) >= 4.5)
            assertTrue("$t 正文/container", contrastRatio(p.onSurface, p.container) >= 4.5)
        }
    }

    @Test
    fun text_on_backdrop_blobs_passes_aa_in_all_themes() {
        // 光斑是整页最亮/最彩的地方，正文与提示字压在上面必须仍然过 AA
        concrete.forEach { t ->
            val p = fanfanPalette(t)
            val blobs = listOf(
                p.blobA to p.blobAAlpha,
                p.blobB to p.blobAAlpha,
                p.blobC to p.blobCAlpha,
            )
            blobs.forEachIndexed { i, (blob, alpha) ->
                val bg = blend(blob, p.backdropTop, alpha)
                assertTrue("$t 正文/光斑$i", contrastRatio(p.onBackground, bg) >= 4.5)
                assertTrue("$t 提示字/光斑$i", contrastRatio(p.onSurfaceVariant, bg) >= 4.5)
            }
        }
    }

    @Test
    fun theme_cards_follow_light_light_dark_dark_order() {
        assertEquals(listOf(false, false, true, true), THEME_ORDER.map { it.dark })
        assertEquals(4, THEME_ORDER.map { it.color }.toSet().size)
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
