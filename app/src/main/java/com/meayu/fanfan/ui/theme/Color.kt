package com.meayu.fanfan.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * 主题配色：照抄 dsh-go 的雾蓝玻璃 (Mist Glass) 体系，色值权威表见 docs/04 §7。
 * 兼容说明（P3-2）：老设置 id warm/pink/blue/green/purple/dynamic 映射只为存量迁移，
 * 新写入一律用 id="mist/daiqing/dusk/turquoise/amber/graphite/pink/wallpaper"。pink 老值歧义
 * （曾被误映射到 DUSK），新 pink 枚举自带 PINK，迁移时 pink→DUSK 保留历史用户观感，
 * 新用户默认 mist，不主动选 pink。
 * 设计来自 ccch1mneyyy/dsh-Go 的 lib/ui/theme/palette.dart + accent.dart。
 * 枚举只保留 id（存量设置用的稳定标识）；显示名在 domain/Copy.kt（THEME_*），
 * 这里不再存中文，避免文案两份事实源。
 *
 * 与原五色（番茄/草莓/蓝莓/抹茶/葡萄）的区别：
 * - 70% 中性面（竖向渐变 + 玻璃半透）、25% 文字与细线、≤5% 强调色，不大面积铺强调色；
 * - 手工构造低彩度雾蓝，不走 Material3 的 fromSeed 动态取色（避免高彩度现代 App 色阶）；
 * - 大面积不用纯白/纯黑，纯白只出现在主按钮字、玻璃高光上。
 *
 * 中性色简化说明：dsh-go 用 OKLCH 把雾蓝中性色转到每套 accent 的色调（明度不动），
 * 本工程用雾蓝中性色通吃，只换强调色的 seed/container 两档，文字对比度与玻璃层次不变。
 */
enum class ThemeColor(val id: String) {
    MIST("mist"),
    DAIQING("daiqing"),
    DUSK("dusk"),
    TURQUOISE("turquoise"),
    AMBER("amber"),
    GRAPHITE("graphite"),
    PINK("pink"),
    WALLPAPER("wallpaper");

    companion object {
        fun fromId(id: String?): ThemeColor = when (id) {
            "warm" -> AMBER
            "pink" -> DUSK
            "blue" -> DAIQING
            "green" -> TURQUOISE
            "purple" -> DUSK
            "dynamic" -> WALLPAPER
            else -> entries.firstOrNull { it.id == id } ?: MIST
        }
    }
}

enum class ThemeMode(val id: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromId(id: String?): ThemeMode = entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

data class AppColors(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val background: Color,
    val onBackground: Color,
    val surface: Color,
    val onSurface: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val outlineVariant: Color,
    val error: Color,
    val onError: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    // 页面背景渐变两端（浅色晨雾 / 深色石板）
    val backdropTop: Color,
    val backdropBottom: Color,
    // 四档容器阶梯：Lowest/Low/Container/High/Highest
    val containerLowest: Color,
    val containerLow: Color,
    val container: Color,
    val containerHigh: Color,
    val containerHighest: Color,
)

/** accent 一套的强调色两档（照抄 dsh-go accent.dart）。 */
private data class DshAccent(
    val seed: Color,
    val container: Color,
    val onContainer: Color,
    val seedDark: Color,
    val onSeedDark: Color,
    val containerDark: Color,
    val onContainerDark: Color,
)

private val ACCENT_MIST = DshAccent(
    Color(0xFF4B67B4), Color(0xFFDEE8FF), Color(0xFF213262),
    Color(0xFF97B1F0), Color(0xFF121C34), Color(0xFF2E3C5F), Color(0xFFD8E1F6),
)
private val ACCENT_DAIQING = DshAccent(
    Color(0xFF236185), Color(0xFFDBEAF5), Color(0xFF123950),
    Color(0xFF8CB9D7), Color(0xFF0D1F2B), Color(0xFF274152), Color(0xFFD5E3ED),
)
private val ACCENT_DUSK = DshAccent(
    Color(0xFF726291), Color(0xFFEAE5F4), Color(0xFF392F4C),
    Color(0xFFB8ABD2), Color(0xFF1F1A29), Color(0xFF40394F), Color(0xFFE2DEEC),
)
private val ACCENT_TURQUOISE = DshAccent(
    Color(0xFF34766F), Color(0xFFDBECE9), Color(0xFF123D39),
    Color(0xFF8DBEB7), Color(0xFF0D211F), Color(0xFF274340), Color(0xFFD6E5E2),
)
private val ACCENT_AMBER = DshAccent(
    Color(0xFF8D6636), Color(0xFFF2E6D9), Color(0xFF483011),
    Color(0xFFCCAC87), Color(0xFF271A0C), Color(0xFF4C3A25), Color(0xFFEADFD3),
)
private val ACCENT_GRAPHITE = DshAccent(
    Color(0xFF2C2E32), Color(0xFFE3E6EC), Color(0xFF2C2E32),
    Color(0xFFE5E8ED), Color(0xFF191B1E), Color(0xFF3B3D41), Color(0xFFDEE1E7),
)
private val ACCENT_PINK = DshAccent(
    Color(0xFFB07A9E), Color(0xFFF9E3EF), Color(0xFF5A2E4A),
    Color(0xFFD6A8C4), Color(0xFF33202E), Color(0xFF593A4D), Color(0xFFF3D5E5),
)

private fun accentFor(color: ThemeColor): DshAccent = when (color) {
    ThemeColor.MIST -> ACCENT_MIST
    ThemeColor.DAIQING -> ACCENT_DAIQING
    ThemeColor.DUSK -> ACCENT_DUSK
    ThemeColor.TURQUOISE -> ACCENT_TURQUOISE
    ThemeColor.AMBER -> ACCENT_AMBER
    ThemeColor.GRAPHITE -> ACCENT_GRAPHITE
    ThemeColor.PINK -> ACCENT_PINK
    ThemeColor.WALLPAPER -> ACCENT_MIST
}

/** 浅色：晨雾蓝纸面 + 雾蓝主色白字。文字对比度：ink 对浅色面 ≥ 13。 */
private fun lightPalette(accent: DshAccent): AppColors = AppColors(
    primary = accent.seed,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = accent.container,
    onPrimaryContainer = accent.onContainer,
    secondary = Color(0xFF545E6F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE2E6F0),
    onSecondaryContainer = Color(0xFF1E232E),
    background = Color(0xFFF0F4FD),
    onBackground = Color(0xFF1E232E),
    surface = Color(0xFFF0F4FD),
    onSurface = Color(0xFF1E232E),
    surfaceVariant = Color(0xFFEEF1F9),
    onSurfaceVariant = Color(0xFF4F5562),
    outline = Color(0xFF7E838D),
    outlineVariant = Color(0xFFDCE0E8),
    error = Color(0xFFA54743),
    onError = Color(0xFFFDF9F8),
    errorContainer = Color(0xFFFFE2E0),
    onErrorContainer = Color(0xFF642724),
    backdropTop = Color(0xFFEBF1FE),
    backdropBottom = Color(0xFFF6F7FC),
    containerLowest = Color(0xFFFBFCFF),
    containerLow = Color(0xFFF6F9FE),
    container = Color(0xFFEEF1F9),
    containerHigh = Color(0xFFE7EBF4),
    containerHighest = Color(0xFFDFE4EE),
)

/** 深色：深海石板 + 提亮主色深墨字。明度 0.23–0.25，不是纯黑科技风。 */
private fun darkPalette(accent: DshAccent): AppColors = AppColors(
    primary = accent.seedDark,
    onPrimary = accent.onSeedDark,
    primaryContainer = accent.containerDark,
    onPrimaryContainer = accent.onContainerDark,
    secondary = Color(0xFFB3BED2),
    onSecondary = Color(0xFF1A2230),
    secondaryContainer = Color(0x17FFFFFF),
    onSecondaryContainer = Color(0xFFE6E9F0),
    background = Color(0xFF1C1F28),
    onBackground = Color(0xFFE6E9F0),
    surface = Color(0xFF1C1F28),
    onSurface = Color(0xFFE6E9F0),
    surfaceVariant = Color(0xFF272C36),
    onSurfaceVariant = Color(0xFFB6BBC5),
    outline = Color(0xFF737781),
    outlineVariant = Color(0xFF343841),
    error = Color(0xFFE69089),
    onError = Color(0xFF331513),
    errorContainer = Color(0xFF542C29),
    onErrorContainer = Color(0xFFF8D9D7),
    backdropTop = Color(0xFF1D222C),
    backdropBottom = Color(0xFF1B1C23),
    containerLowest = Color(0xFF14171E),
    containerLow = Color(0xFF232730),
    container = Color(0xFF272C36),
    containerHigh = Color(0xFF2D323C),
    containerHighest = Color(0xFF343944),
)

fun fanfanPalette(color: ThemeColor, dark: Boolean): AppColors {
    val accent = accentFor(color)
    return if (dark) darkPalette(accent) else lightPalette(accent)
}
