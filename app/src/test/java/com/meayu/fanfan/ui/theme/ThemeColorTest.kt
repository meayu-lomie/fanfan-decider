package com.meayu.fanfan.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 奶油手账主题契约（1.3.0 起两套主题 + 跟随系统）：
 * - 只保留 CREAM（奶油手账，亮）与 CREAM_DARK（可可夜，暗）两套具体主题，外加 AUTO；
 * - 存量 id：zhaolu / tianqing → CREAM，wanxia / xingye → CREAM_DARK，更早 id / 未知 / null → AUTO；
 * - 备份恢复原字符串不改写存储，读取时走同一 fromId 映射；
 * - 阈值不放宽：按钮字压主色 ≥ 4.5，正文/提示字压卡片与页面微渐变两端 ≥ 4.5，评价三态过 AA。
 */
class ThemeColorTest {

    private val concrete = listOf(ThemeColor.CREAM, ThemeColor.CREAM_DARK)

    @Test
    fun only_two_concrete_themes_plus_auto_exist() {
        assertEquals(listOf("auto", "cream", "cream_dark"), ThemeColor.entries.map { it.id })
        assertEquals(2, THEME_ORDER.size)
        assertEquals(listOf(ThemeColor.CREAM, ThemeColor.CREAM_DARK), THEME_ORDER.map { it.color })
        assertEquals(listOf(false, true), THEME_ORDER.map { it.dark })
    }

    @Test
    fun legacy_zhaolu_tianqing_map_to_cream_and_wanxia_xingye_to_cream_dark() {
        assertEquals(ThemeColor.CREAM, ThemeColor.fromId("zhaolu"))
        assertEquals(ThemeColor.CREAM, ThemeColor.fromId("tianqing"))
        assertEquals(ThemeColor.CREAM_DARK, ThemeColor.fromId("wanxia"))
        assertEquals(ThemeColor.CREAM_DARK, ThemeColor.fromId("xingye"))
    }

    @Test
    fun unknown_and_older_legacy_ids_fall_back_to_auto() {
        listOf("pink", "mist", "daiqing", "dusk", "turquoise", "amber", "graphite",
            "wallpaper", "warm", "blue", "green", "purple", "dynamic", null, "", "nonsense")
            .forEach { assertEquals("id=$it", ThemeColor.AUTO, ThemeColor.fromId(it)) }
    }

    @Test
    fun known_ids_round_trip() {
        ThemeColor.entries.forEach { assertEquals(it, ThemeColor.fromId(it.id)) }
    }

    @Test
    fun auto_resolves_to_cream_in_light_and_cream_dark_in_dark() {
        assertEquals(ThemeColor.CREAM, ThemeColor.AUTO.resolve(systemDark = false))
        assertEquals(ThemeColor.CREAM_DARK, ThemeColor.AUTO.resolve(systemDark = true))
        concrete.forEach { t ->
            assertEquals(t, t.resolve(systemDark = false))
            assertEquals(t, t.resolve(systemDark = true))
        }
    }

    @Test
    fun dark_flags_match_background_luminance() {
        concrete.forEach { t ->
            val p = fanfanPalette(t)
            assertEquals("$t", t.isDark(), luminance(p.background) < 0.5)
        }
        assertEquals(false, ThemeColor.CREAM.isDark())
        assertEquals(true, ThemeColor.CREAM_DARK.isDark())
        assertEquals(false, THEME_ORDER[0].dark)
        assertEquals(true, THEME_ORDER[1].dark)
    }

    @Test
    fun button_text_on_primary_passes_aa_in_both_themes() {
        concrete.forEach { t ->
            val p = fanfanPalette(t)
            val r = contrastRatio(p.onPrimary, p.primary)
            assertTrue("$t 主色按钮字对比度 ${"%.2f".format(r)}", r >= 4.5)
        }
    }

    @Test
    fun primary_text_and_chip_roles_pass_aa_in_both_themes() {
        concrete.forEach { t ->
            val p = fanfanPalette(t)
            assertTrue("$t primary 压 surface", contrastRatio(p.primary, p.surface) >= 4.5)
            assertTrue("$t primary 压 background", contrastRatio(p.primary, p.background) >= 4.5)
            assertTrue("$t onPrimaryContainer 压 primaryContainer", contrastRatio(p.onPrimaryContainer, p.primaryContainer) >= 4.5)
            assertTrue("$t onSecondaryContainer 压 secondaryContainer", contrastRatio(p.onSecondaryContainer, p.secondaryContainer) >= 4.5)
            assertTrue("$t onError 压 error", contrastRatio(p.onError, p.error) >= 4.5)
            assertTrue("$t onErrorContainer 压 errorContainer", contrastRatio(p.onErrorContainer, p.errorContainer) >= 4.5)
        }
    }

    @Test
    fun no_purple_material_baseline_leaks_in_both_themes() {
        concrete.forEach { t ->
            val p = fanfanPalette(t)
            assertEquals("$t tertiary", p.primary, p.tertiary)
            assertEquals("$t tertiaryContainer", p.primaryContainer, p.tertiaryContainer)
            assertEquals("$t inverseSurface", p.onBackground, p.inverseSurface)
            assertEquals("$t inverseOnSurface", p.background, p.inverseOnSurface)
            assertTrue("$t cardTint 是不透明纸色", p.cardTint.alpha == 1f)
            assertTrue("$t floatTint 是不透明纸色", p.floatTint.alpha == 1f)
        }
    }

    @Test
    fun text_on_cards_and_paper_gradient_passes_aa_in_both_themes() {
        concrete.forEach { t ->
            val p = fanfanPalette(t)
            assertTrue("$t 正文/surface", contrastRatio(p.onSurface, p.surface) >= 4.5)
            assertTrue("$t 提示字/surface", contrastRatio(p.onSurfaceVariant, p.surface) >= 4.5)
            assertTrue("$t 提示字/cardTint", contrastRatio(p.onSurfaceVariant, p.cardTint) >= 4.5)
            assertTrue("$t 正文/floatTint", contrastRatio(p.onSurface, p.floatTint) >= 4.5)
            assertTrue("$t 正文/backdropTop", contrastRatio(p.onBackground, p.backdropTop) >= 4.5)
            assertTrue("$t 正文/backdropBottom", contrastRatio(p.onBackground, p.backdropBottom) >= 4.5)
            assertTrue("$t 提示字/backdropTop", contrastRatio(p.onSurfaceVariant, p.backdropTop) >= 4.5)
            assertTrue("$t 提示字/backdropBottom", contrastRatio(p.onSurfaceVariant, p.backdropBottom) >= 4.5)
            assertTrue("$t 正文/container", contrastRatio(p.onSurface, p.container) >= 4.5)
        }
    }

    @Test
    fun rating_tones_keep_semantic_hues_and_pass_aa_on_cream_surfaces() {
        listOf(false, true).forEach { dark ->
            val tones = ratingTones(dark)
            val card = fanfanPalette(if (dark) ThemeColor.CREAM_DARK else ThemeColor.CREAM).cardTint
            listOf(tones.good, tones.soso, tones.never).forEach { tone ->
                assertTrue("fg/container >= 5.2", contrastRatio(tone.fg, tone.container) >= 5.2)
                assertTrue("fg/surface(card) >= 6.0", contrastRatio(tone.fg, card) >= 6.0)
            }
            // 语义色相保留：青绿 G 最高、琥珀 R/G 高 B 低、砖红 R 最高
            assertTrue(tones.good.fg.green > tones.good.fg.red)
            assertTrue(tones.soso.fg.red > tones.soso.fg.blue && tones.soso.fg.green > tones.soso.fg.blue)
            assertTrue(tones.never.fg.red > tones.never.fg.green)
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
