package com.meayu.fanfan.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * 主题配色：照抄 dsh-go 的雾蓝玻璃 (Mist Glass) 体系，色值权威表见 docs/04 §7。
 * 兼容说明（P3-2）：老设置 id warm/pink/blue/green/purple/dynamic 映射只为存量迁移，
 * 新写入一律用 id="mist/daiqing/dusk/turquoise/amber/graphite/pink/wallpaper"。
 * **pink 不再映射到暮紫**：草莓粉本来就是粉，映射成 DUSK 会让默认主题（Settings.themeColor
 * 默认就是 "pink"）整体发紫，0.9.13 修；purple（葡萄）仍单独映射到 DUSK，老用户观感不变。
 * 设计来自 ccch1mneyyy/dsh-Go 的 lib/ui/theme/palette.dart + accent.dart。
 * 枚举只保留 id（存量设置用的稳定标识）；显示名在 domain/Copy.kt（THEME_*），
 * 这里不再存中文，避免文案两份事实源。
 *
 * 与原五色（番茄/草莓/蓝莓/抹茶/葡萄）的区别：
 * - 70% 中性面（竖向渐变 + 玻璃半透）、25% 文字与细线、≤5% 强调色，不大面积铺强调色；
 * - 手工构造低彩度雾蓝，不走 Material3 的 fromSeed 动态取色（避免高彩度现代 App 色阶）；
 * - 大面积不用纯白/纯黑，纯白只出现在主按钮字、玻璃高光上。
 *
 * 中性色说明：默认是雾蓝中性面（dsh-go 用 OKLCH 把中性色转到每套 accent 的色调，本工程
 * 简化为「只换强调色两档」）。唯一例外是 PINK：粉主色压在雾蓝白纸上会整片发紫，
 * 所以它单独带一套低彩度樱粉中性面（浅色暖粉纸 / 深色暖石板），其余配色仍共用雾蓝。
 */
enum class ThemeColor(val id: String) {
    // PINK 排第一：它是 0.9.13 起的默认配色，选择器按枚举顺序铺开，
    // 默认项排在最左边才不会一进设置就“没有任何一个被选中”。
    PINK("pink"),
    MIST("mist"),
    DAIQING("daiqing"),
    DUSK("dusk"),
    TURQUOISE("turquoise"),
    AMBER("amber"),
    GRAPHITE("graphite"),
    WALLPAPER("wallpaper");

    companion object {
        fun fromId(id: String?): ThemeColor = when (id) {
            // 老 id 迁移：warm=番茄→琥珀，blue=蓝莓→黛青，green=抹茶→松石，purple=葡萄→暮紫，
            // dynamic=跟随壁纸。pink（草莓粉）不再拦在这里，走枚举查表直接命中 PINK。
            "warm" -> AMBER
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
    // tertiary 跟主色走：M3 的默认 tertiary 是紫的，不覆盖就会从某些组件里漏出来
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    // 反色：Snackbar / Tooltip 用它，不覆盖就是 M3 基线的紫灰
    val inverseSurface: Color,
    val inverseOnSurface: Color,
    val inversePrimary: Color,
    val surfaceDim: Color,
    val surfaceBright: Color,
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

/**
 * 中性面：页面底、容器阶梯、描边，以及绑在它上面的文字色。
 * 只有 PINK 单独一套，其余配色共用雾蓝 —— 文字色必须跟着底走，所以一起定义。
 */
private data class DshNeutral(
    val background: Color,
    val onBackground: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val backdropTop: Color,
    val backdropBottom: Color,
    val containerLowest: Color,
    val containerLow: Color,
    val container: Color,
    val containerHigh: Color,
    val containerHighest: Color,
    val outline: Color,
    val outlineVariant: Color,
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
// 0.9.13 重调：原 #B07A9E 是藕紫，白字对比度只有 3.43（不达 AA），且和 DUSK 撞脸。
// 换成 #B25070 樱粉（白字 4.91），容器与深色档一起换，才真的是「浅粉」而不是「灰紫」。
private val ACCENT_PINK = DshAccent(
    Color(0xFFB25070), Color(0xFFFCE3EC), Color(0xFF5D2035),
    Color(0xFFE8A4BE), Color(0xFF33131F), Color(0xFF4E2735), Color(0xFFF8D7E2),
)

private val NEUTRAL_MIST_LIGHT = DshNeutral(
    background = Color(0xFFF0F4FD), onBackground = Color(0xFF1E232E),
    surfaceVariant = Color(0xFFEEF1F9), onSurfaceVariant = Color(0xFF4F5562),
    backdropTop = Color(0xFFEBF1FE), backdropBottom = Color(0xFFF6F7FC),
    containerLowest = Color(0xFFFBFCFF), containerLow = Color(0xFFF6F9FE),
    container = Color(0xFFEEF1F9), containerHigh = Color(0xFFE7EBF4), containerHighest = Color(0xFFDFE4EE),
    outline = Color(0xFF7E838D), outlineVariant = Color(0xFFDCE0E8),
)
private val NEUTRAL_MIST_DARK = DshNeutral(
    background = Color(0xFF1C1F28), onBackground = Color(0xFFE6E9F0),
    surfaceVariant = Color(0xFF272C36), onSurfaceVariant = Color(0xFFB6BBC5),
    backdropTop = Color(0xFF1D222C), backdropBottom = Color(0xFF1B1C23),
    containerLowest = Color(0xFF14171E), containerLow = Color(0xFF232730),
    container = Color(0xFF272C36), containerHigh = Color(0xFF2D323C), containerHighest = Color(0xFF343944),
    outline = Color(0xFF737781), outlineVariant = Color(0xFF343841),
)
// 浅粉：暖白纸面 + 同色调容器阶梯 + 暖灰描边。继续用雾蓝中性面时整页会读成灰紫。
private val NEUTRAL_PINK_LIGHT = DshNeutral(
    background = Color(0xFFFFF6FA), onBackground = Color(0xFF2A1F25),
    surfaceVariant = Color(0xFFFCEFF5), onSurfaceVariant = Color(0xFF645760),
    backdropTop = Color(0xFFFDEEF5), backdropBottom = Color(0xFFFFFAFC),
    containerLowest = Color(0xFFFFFCFD), containerLow = Color(0xFFFDF6F9),
    container = Color(0xFFFBEDF3), containerHigh = Color(0xFFF7E5EE), containerHighest = Color(0xFFF2DEE8),
    outline = Color(0xFF8A7880), outlineVariant = Color(0xFFEDDCE4),
)
// 深粉：暖石板，明度与雾蓝深色同一档，不跟着走纯黑。
private val NEUTRAL_PINK_DARK = DshNeutral(
    background = Color(0xFF221B1F), onBackground = Color(0xFFEFE6EA),
    surfaceVariant = Color(0xFF2C2429), onSurfaceVariant = Color(0xFFC0B3B9),
    backdropTop = Color(0xFF241D22), backdropBottom = Color(0xFF1F191D),
    containerLowest = Color(0xFF1A1518), containerLow = Color(0xFF2A2327),
    container = Color(0xFF2C2429), containerHigh = Color(0xFF332A2F), containerHighest = Color(0xFF3A3035),
    outline = Color(0xFF7D6F76), outlineVariant = Color(0xFF3D353A),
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

/** 浅色：中性纸面 + 主色白字。文字对比度：ink 对浅色面 ≥ 13。 */
private fun lightPalette(accent: DshAccent, neutral: DshNeutral): AppColors = AppColors(
    primary = accent.seed,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = accent.container,
    onPrimaryContainer = accent.onContainer,
    secondary = Color(0xFF545E6F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE2E6F0),
    onSecondaryContainer = Color(0xFF1E232E),
    tertiary = accent.seed,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = accent.container,
    onTertiaryContainer = accent.onContainer,
    inverseSurface = neutral.onBackground,
    inverseOnSurface = neutral.background,
    inversePrimary = accent.seed,
    surfaceDim = neutral.containerHigh,
    surfaceBright = neutral.containerLowest,
    background = neutral.background,
    onBackground = neutral.onBackground,
    surface = neutral.background,
    onSurface = neutral.onBackground,
    surfaceVariant = neutral.surfaceVariant,
    onSurfaceVariant = neutral.onSurfaceVariant,
    outline = neutral.outline,
    outlineVariant = neutral.outlineVariant,
    error = Color(0xFFA54743),
    onError = Color(0xFFFDF9F8),
    errorContainer = Color(0xFFFFE2E0),
    onErrorContainer = Color(0xFF642724),
    backdropTop = neutral.backdropTop,
    backdropBottom = neutral.backdropBottom,
    containerLowest = neutral.containerLowest,
    containerLow = neutral.containerLow,
    container = neutral.container,
    containerHigh = neutral.containerHigh,
    containerHighest = neutral.containerHighest,
)

/** 深色：暖/冷石板 + 提亮主色深墨字。明度 0.23–0.25，不是纯黑科技风。 */
private fun darkPalette(accent: DshAccent, neutral: DshNeutral): AppColors = AppColors(
    primary = accent.seedDark,
    onPrimary = accent.onSeedDark,
    primaryContainer = accent.containerDark,
    onPrimaryContainer = accent.onContainerDark,
    secondary = Color(0xFFB3BED2),
    onSecondary = Color(0xFF1A2230),
    secondaryContainer = Color(0x17FFFFFF),
    onSecondaryContainer = Color(0xFFE6E9F0),
    tertiary = accent.seedDark,
    onTertiary = accent.onSeedDark,
    tertiaryContainer = accent.containerDark,
    onTertiaryContainer = accent.onContainerDark,
    inverseSurface = neutral.onBackground,
    inverseOnSurface = neutral.background,
    inversePrimary = accent.seedDark,
    surfaceDim = neutral.containerLowest,
    surfaceBright = neutral.containerHighest,
    background = neutral.background,
    onBackground = neutral.onBackground,
    surface = neutral.background,
    onSurface = neutral.onBackground,
    surfaceVariant = neutral.surfaceVariant,
    onSurfaceVariant = neutral.onSurfaceVariant,
    outline = neutral.outline,
    outlineVariant = neutral.outlineVariant,
    error = Color(0xFFE69089),
    onError = Color(0xFF331513),
    errorContainer = Color(0xFF542C29),
    onErrorContainer = Color(0xFFF8D9D7),
    backdropTop = neutral.backdropTop,
    backdropBottom = neutral.backdropBottom,
    containerLowest = neutral.containerLowest,
    containerLow = neutral.containerLow,
    container = neutral.container,
    containerHigh = neutral.containerHigh,
    containerHighest = neutral.containerHighest,
)

private fun neutralFor(color: ThemeColor, dark: Boolean): DshNeutral = when {
    color == ThemeColor.PINK -> if (dark) NEUTRAL_PINK_DARK else NEUTRAL_PINK_LIGHT
    dark -> NEUTRAL_MIST_DARK
    else -> NEUTRAL_MIST_LIGHT
}

fun fanfanPalette(color: ThemeColor, dark: Boolean): AppColors {
    val accent = accentFor(color)
    val neutral = neutralFor(color, dark)
    return if (dark) darkPalette(accent, neutral) else lightPalette(accent, neutral)
}
