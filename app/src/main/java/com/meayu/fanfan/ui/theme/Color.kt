package com.meayu.fanfan.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * 主题配色「与她的一天」（1.2.0 起复用岁岁念的四套）：朝露 / 天青（亮）· 晚霞 / 星夜（暗）。
 * 色值一比一取自岁岁念 `src/index.css` 的 `[data-theme]` 块，权威表见 docs/04 §7。
 *
 * 主题即明暗：选哪套就定哪套明暗，没有独立的「明暗」开关。`AUTO` 不是一套颜色，
 * 是「跟随系统」这个选项：系统浅色用朝露、深色用晚霞。
 *
 * 历史兼容：存量设置与备份里可能是 pink / mist / daiqing / dusk / turquoise / amber / graphite /
 * wallpaper / warm / blue / green / purple / dynamic —— 这些都是浅色主题时代的 id，
 * `fromId` 一律映射到 AUTO（跟随系统），不报错、不迁移写回。
 *
 * 不走 M3 fromSeed（避免高彩度现代色阶）；中性色以各主题 CSS 的 text-primary 为锚点手调。
 * 大面积不用纯白/纯黑。
 */
enum class ThemeColor(val id: String) {
    AUTO("auto"),
    ZHAOLU("zhaolu"),
    TIANQING("tianqing"),
    WANXIA("wanxia"),
    XINGYE("xingye");

    companion object {
        /** 任何未知 / 历史 id 都落到 AUTO：跟随系统是最不出错的默认。 */
        fun fromId(id: String?): ThemeColor = entries.firstOrNull { it.id == id } ?: AUTO
    }
}

/** 主题的展示元数据（设置页主题卡用）。顺序即设置页排列：上排 2 亮，下排 2 暗。 */
data class ThemeMeta(
    val color: ThemeColor,
    val label: String,
    val desc: String,
    val dark: Boolean,
)

val THEME_ORDER: List<ThemeMeta> = listOf(
    ThemeMeta(ThemeColor.ZHAOLU, "朝露", "玫瑰粉", dark = false),
    ThemeMeta(ThemeColor.TIANQING, "天青", "青花蓝", dark = false),
    ThemeMeta(ThemeColor.WANXIA, "晚霞", "暮紫粉", dark = true),
    ThemeMeta(ThemeColor.XINGYE, "星夜", "夜雾蓝", dark = true),
)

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
    // 页面底：基底色 + 竖向渐变两端
    val backdropTop: Color,
    val backdropBottom: Color,
    // 氛围光斑（三团径向渐变，位置固定在 drawPageBackdrop）：玻璃要有东西可透才成立
    val blobA: Color,
    val blobB: Color,
    val blobC: Color,
    val blobAAlpha: Float,
    val blobCAlpha: Float,
    // 玻璃材质：卡片 / 控件 / 弹层 的半透明 tint（实际渲染用）；alpha 见 GlassSpec
    val cardTint: Color,
    val floatTint: Color,
    // 四档容器阶梯：Lowest/Low/Container/High/Highest（实色，供非玻璃组件与对比度测试）
    val containerLowest: Color,
    val containerLow: Color,
    val container: Color,
    val containerHigh: Color,
    val containerHighest: Color,
)

/** 把半透明 fg 叠在 bg 上得到实色（CSS rgba → M3 实色角色的换算）。 */
internal fun over(fg: Color, alpha: Float, bg: Color): Color = Color(
    red = fg.red * alpha + bg.red * (1f - alpha),
    green = fg.green * alpha + bg.green * (1f - alpha),
    blue = fg.blue * alpha + bg.blue * (1f - alpha),
    alpha = 1f,
)

// ─── 朝露（sakura · 亮 · 暖 · 奶咖玫瑰）────────────────────────────────────────
private val ZHAOLU_BASE = Color(0xFFF6EFEA)
private val ZHAOLU_CARD = Color(0xFFFFFBF8)   // --bg-card rgb(255,251,248)
private val ZHAOLU_CARD_A = 0.68f
private val ZHAOLU_FLOAT = Color(0xFFFFFCF9)  // --bg-card-float rgb(255,252,249)
private val ZHAOLU_FLOAT_A = 0.80f
private val ZHAOLU_INK = Color(0xFF3D292D)    // --text-primary

private val ZHAOLU = AppColors(
    primary = Color(0xFFC9909A),              // --accent
    onPrimary = Color(0xFF3A1D26),            // --btn-text
    primaryContainer = over(Color(0xFFC9909A), 0.18f, ZHAOLU_BASE),  // --accent-bg
    onPrimaryContainer = Color(0xFF9E4F5C),   // --accent-text
    secondary = Color(0xFF7A6266),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = over(Color(0xFF3D292D), 0.06f, ZHAOLU_BASE),
    onSecondaryContainer = Color(0xFF3D292D),
    tertiary = Color(0xFFC9909A),
    onTertiary = Color(0xFF3A1D26),
    tertiaryContainer = over(Color(0xFFC9909A), 0.18f, ZHAOLU_BASE),
    onTertiaryContainer = Color(0xFF9E4F5C),
    inverseSurface = Color(0xFF3D292D),
    inverseOnSurface = Color(0xFFF6EFEA),
    inversePrimary = Color(0xFFC9909A),
    surfaceDim = over(Color(0xFF3D292D), 0.08f, ZHAOLU_BASE),
    surfaceBright = Color(0xFFFFFCF9),
    background = ZHAOLU_BASE,
    onBackground = ZHAOLU_INK,
    surface = over(ZHAOLU_CARD, ZHAOLU_CARD_A, ZHAOLU_BASE),
    onSurface = ZHAOLU_INK,
    surfaceVariant = over(Color(0xFF3D292D), 0.05f, ZHAOLU_BASE),
    onSurfaceVariant = over(Color(0xFF3D292D), 0.72f, ZHAOLU_BASE),
    outline = over(Color(0xFF82505C), 0.34f, ZHAOLU_BASE),
    outlineVariant = over(Color(0xFF82505C), 0.12f, ZHAOLU_BASE),
    error = Color(0xFFB23644),
    onError = Color(0xFFFFFFFF),
    errorContainer = over(Color(0xFFB23644), 0.10f, ZHAOLU_BASE),
    onErrorContainer = Color(0xFF7D2430),
    backdropTop = Color(0xFFF6EFEA),
    backdropBottom = Color(0xFFFAF6F2),
    blobA = Color(0xFFC9909A),                // --glow-1 / app-bg 第一团
    blobB = Color(0xFF8E9AAF),                // --glow-2
    blobC = Color(0xFFC9909A),
    blobAAlpha = 0.16f,
    blobCAlpha = 0.12f,
    cardTint = ZHAOLU_CARD,
    floatTint = ZHAOLU_FLOAT,
    containerLowest = Color(0xFFFFFFFF),
    containerLow = Color(0xFFFDFAF7),
    container = over(ZHAOLU_CARD, ZHAOLU_CARD_A, ZHAOLU_BASE),
    containerHigh = Color(0xFFF9F1EC),
    containerHighest = Color(0xFFF3E9E3),
)

// ─── 天青（moon · 亮 · 冷 · 雨过天青）─────────────────────────────────────────
private val TIANQING_BASE = Color(0xFFF0F4F5)
private val TIANQING_CARD = Color(0xFFFFFFFF)   // --bg-card rgb(255,255,255)
private val TIANQING_CARD_A = 0.76f
private val TIANQING_FLOAT = Color(0xFFFFFFFF)  // --bg-card-float rgb(255,255,255)
private val TIANQING_FLOAT_A = 0.88f
private val TIANQING_INK = Color(0xFF1E2C38)    // --text-primary

private val TIANQING = AppColors(
    primary = Color(0xFF436B93),              // --accent
    onPrimary = Color(0xFFFFFFFF),            // --btn-text
    primaryContainer = over(Color(0xFF436B93), 0.14f, TIANQING_BASE),
    onPrimaryContainer = Color(0xFF2F5278),   // --accent-text
    secondary = Color(0xFF5A7286),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = over(Color(0xFF1E2C38), 0.06f, TIANQING_BASE),
    onSecondaryContainer = Color(0xFF1E2C38),
    tertiary = Color(0xFF436B93),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = over(Color(0xFF436B93), 0.14f, TIANQING_BASE),
    onTertiaryContainer = Color(0xFF2F5278),
    inverseSurface = Color(0xFF1E2C38),
    inverseOnSurface = Color(0xFFF0F4F5),
    inversePrimary = Color(0xFF7D9EBB),
    surfaceDim = over(Color(0xFF1E2C38), 0.08f, TIANQING_BASE),
    surfaceBright = Color(0xFFFFFFFF),
    background = TIANQING_BASE,
    onBackground = TIANQING_INK,
    surface = over(TIANQING_CARD, TIANQING_CARD_A, TIANQING_BASE),
    onSurface = TIANQING_INK,
    surfaceVariant = over(Color(0xFF1E2C38), 0.05f, TIANQING_BASE),
    onSurfaceVariant = over(Color(0xFF1E2C38), 0.70f, TIANQING_BASE),
    outline = over(Color(0xFF3E607A), 0.34f, TIANQING_BASE),
    outlineVariant = over(Color(0xFF3E607A), 0.13f, TIANQING_BASE),
    error = Color(0xFFB03A34),
    onError = Color(0xFFFFFFFF),
    errorContainer = over(Color(0xFFB03A34), 0.09f, TIANQING_BASE),
    onErrorContainer = Color(0xFF7A2723),
    backdropTop = Color(0xFFF0F4F5),
    backdropBottom = Color(0xFFF5F8F9),
    blobA = Color(0xFFA4C8E0),                // --glow-1
    blobB = Color(0xFFD2E2EE),                // --glow-2
    blobC = Color(0xFF9CC0D6),
    blobAAlpha = 0.22f,
    blobCAlpha = 0.16f,
    cardTint = TIANQING_CARD,
    floatTint = TIANQING_FLOAT,
    containerLowest = Color(0xFFFFFFFF),
    containerLow = Color(0xFFFCFDFD),
    container = over(TIANQING_CARD, TIANQING_CARD_A, TIANQING_BASE),
    containerHigh = Color(0xFFEAEFF2),
    containerHighest = Color(0xFFE2E9ED),
)

// ─── 晚霞（romantic · 暗 · 暖 · 暮紫玫瑰）────────────────────────────────────
private val WANXIA_BASE = Color(0xFF17121D)
private val WANXIA_CARD = Color(0xFF2C2438)   // --bg-card rgb(44,36,56)
private val WANXIA_CARD_A = 0.42f
private val WANXIA_FLOAT = Color(0xFF342B42)  // --bg-card-float rgb(52,43,66)
private val WANXIA_FLOAT_A = 0.38f
private val WANXIA_INK = Color(0xFFEFE8EC)    // --text-primary

private val WANXIA = AppColors(
    primary = Color(0xFFC4A0A0),              // --accent
    onPrimary = Color(0xFF17121D),            // --btn-text
    primaryContainer = over(Color(0xFFC4A0A0), 0.13f, WANXIA_BASE),
    onPrimaryContainer = Color(0xFFD6B4B4),   // --accent-text
    secondary = Color(0xFFB8A3AE),
    onSecondary = Color(0xFF221A28),
    secondaryContainer = over(Color(0xFFEFE8EC), 0.07f, WANXIA_BASE),
    onSecondaryContainer = Color(0xFFE9DFE5),
    tertiary = Color(0xFFC4A0A0),
    onTertiary = Color(0xFF17121D),
    tertiaryContainer = over(Color(0xFFC4A0A0), 0.13f, WANXIA_BASE),
    onTertiaryContainer = Color(0xFFD6B4B4),
    inverseSurface = Color(0xFFEFE8EC),
    inverseOnSurface = Color(0xFF17121D),
    inversePrimary = Color(0xFFC4A0A0),
    surfaceDim = Color(0xFF0E0A12),
    surfaceBright = Color(0xFF3D3248),
    background = WANXIA_BASE,
    onBackground = WANXIA_INK,
    surface = over(WANXIA_CARD, WANXIA_CARD_A, WANXIA_BASE),
    onSurface = WANXIA_INK,
    surfaceVariant = over(Color(0xFFFFFFFF), 0.05f, WANXIA_BASE),
    onSurfaceVariant = over(Color(0xFFEEE6EB), 0.72f, WANXIA_BASE),
    outline = over(Color(0xFFBEA8B4), 0.22f, WANXIA_BASE),
    outlineVariant = over(Color(0xFFBEA8B4), 0.12f, WANXIA_BASE),
    error = Color(0xFFE07070),
    onError = Color(0xFF2A0E0E),
    errorContainer = over(Color(0xFFE07070), 0.12f, WANXIA_BASE),
    onErrorContainer = Color(0xFFF5BDBD),
    backdropTop = Color(0xFF17121D),
    backdropBottom = Color(0xFF1A1420),
    blobA = Color(0xFFC4A0A0),                // --glow-1
    blobB = Color(0xFF8E9AAF),                // --glow-2
    blobC = Color(0xFFC4A0A0),
    blobAAlpha = 0.24f,
    blobCAlpha = 0.18f,
    cardTint = WANXIA_CARD,
    floatTint = WANXIA_FLOAT,
    containerLowest = Color(0xFF100C16),
    containerLow = Color(0xFF1C1622),
    container = over(WANXIA_CARD, WANXIA_CARD_A, WANXIA_BASE),
    containerHigh = Color(0xFF2E2539),
    containerHighest = Color(0xFF362C41),
)

// ─── 星夜（xuan · 暗 · 冷 · 藏蓝雾蓝）────────────────────────────────────────
private val XINGYE_BASE = Color(0xFF111723)
private val XINGYE_CARD = Color(0xFF222C3E)   // --bg-card rgb(34,44,62)
private val XINGYE_CARD_A = 0.44f
private val XINGYE_FLOAT = Color(0xFF2A364A)  // --bg-card-float rgb(42,54,74)
private val XINGYE_FLOAT_A = 0.40f
private val XINGYE_INK = Color(0xFFEBF0F7)    // --text-primary

private val XINGYE = AppColors(
    primary = Color(0xFF8EAAD4),              // --accent
    onPrimary = Color(0xFF111723),            // --btn-text
    primaryContainer = over(Color(0xFF8EAAD4), 0.14f, XINGYE_BASE),
    onPrimaryContainer = Color(0xFFA7C0E8),   // --accent-text
    secondary = Color(0xFF9FB0C6),
    onSecondary = Color(0xFF161C28),
    secondaryContainer = over(Color(0xFFEBF0F7), 0.07f, XINGYE_BASE),
    onSecondaryContainer = Color(0xFFDCE4EE),
    tertiary = Color(0xFF8EAAD4),
    onTertiary = Color(0xFF111723),
    tertiaryContainer = over(Color(0xFF8EAAD4), 0.14f, XINGYE_BASE),
    onTertiaryContainer = Color(0xFFA7C0E8),
    inverseSurface = Color(0xFFEBF0F7),
    inverseOnSurface = Color(0xFF111723),
    inversePrimary = Color(0xFF8EAAD4),
    surfaceDim = Color(0xFF0A0E16),
    surfaceBright = Color(0xFF35415A),
    background = XINGYE_BASE,
    onBackground = XINGYE_INK,
    surface = over(XINGYE_CARD, XINGYE_CARD_A, XINGYE_BASE),
    onSurface = XINGYE_INK,
    surfaceVariant = over(Color(0xFFD2E4FF), 0.05f, XINGYE_BASE),
    onSurfaceVariant = over(Color(0xFFEBF0F7), 0.70f, XINGYE_BASE),
    outline = over(Color(0xFF9CB8DC), 0.30f, XINGYE_BASE),
    outlineVariant = over(Color(0xFF9CB8DC), 0.12f, XINGYE_BASE),
    error = Color(0xFFE07070),
    onError = Color(0xFF2A0E0E),
    errorContainer = over(Color(0xFFE07070), 0.12f, XINGYE_BASE),
    onErrorContainer = Color(0xFFF5BDBD),
    backdropTop = Color(0xFF111723),
    backdropBottom = Color(0xFF141A27),
    blobA = Color(0xFF8EAAD4),                // --glow-1
    blobB = Color(0xFF9684C4),                // --glow-2
    blobC = Color(0xFF6E96C8),
    blobAAlpha = 0.22f,
    blobCAlpha = 0.16f,
    cardTint = XINGYE_CARD,
    floatTint = XINGYE_FLOAT,
    containerLowest = Color(0xFF0C1018),
    containerLow = Color(0xFF151C29),
    container = over(XINGYE_CARD, XINGYE_CARD_A, XINGYE_BASE),
    containerHigh = Color(0xFF242F42),
    containerHighest = Color(0xFF2D3950),
)

/** 四套 palette；AUTO 在调用方先解析成具体主题再进来。 */
private val PALETTES: Map<ThemeColor, AppColors> = mapOf(
    ThemeColor.ZHAOLU to ZHAOLU,
    ThemeColor.TIANQING to TIANQING,
    ThemeColor.WANXIA to WANXIA,
    ThemeColor.XINGYE to XINGYE,
)

/** 跟随系统：浅色 → 朝露，深色 → 晚霞（同为暖玫瑰系，亮暗一对）。 */
fun ThemeColor.resolve(systemDark: Boolean): ThemeColor =
    if (this == ThemeColor.AUTO) (if (systemDark) ThemeColor.WANXIA else ThemeColor.ZHAOLU) else this

/** 主题是否为暗色（AUTO 由调用方先 resolve）。 */
fun ThemeColor.isDark(): Boolean = this == ThemeColor.WANXIA || this == ThemeColor.XINGYE

fun fanfanPalette(color: ThemeColor): AppColors =
    PALETTES[color] ?: ZHAOLU

/** 评价三态语义色（1.1.0 起与主色粉拉开）：好吃=青绿 / 一般=琥珀 / 不想再吃=砖红。
 *  fg 压 container ≥ 5.4（浅）/ ≥ 7.2（深）；fg 压 surface 也 ≥ 6.4，深浅成对。 */
data class RatingTone(val fg: Color, val container: Color, val border: Color)

data class RatingTones(val good: RatingTone, val soso: RatingTone, val never: RatingTone)

fun ratingTones(dark: Boolean): RatingTones = if (dark) {
    RatingTones(
        good = RatingTone(Color(0xFF86D9B1), Color(0xFF1E3A2E), Color(0xFF4FAF86)),
        soso = RatingTone(Color(0xFFEFC56A), Color(0xFF3A2D14), Color(0xFFC99A3C)),
        never = RatingTone(Color(0xFFF2A398), Color(0xFF3E211D), Color(0xFFC96A5C)),
    )
} else {
    RatingTones(
        good = RatingTone(Color(0xFF1E6B47), Color(0xFFDDF1E7), Color(0xFF3E8F68)),
        soso = RatingTone(Color(0xFF7A5200), Color(0xFFFAEBCB), Color(0xFFB37E20)),
        never = RatingTone(Color(0xFF8C2F27), Color(0xFFF7E0DC), Color(0xFFB5483C)),
    )
}
