package com.meayu.fanfan.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * 主题配色「奶油手账」（1.3.0 起取代 1.2.0「与她的一天」四套）：
 * 只保留两套具体主题——奶油（亮，`CREAM`）与可可夜（暗，`CREAM_DARK`）。
 * 主题即明暗：`AUTO` 是「跟随系统」，浅→奶油、深→可可夜。
 *
 * 历史 id 兼容（不报错、不迁移写回）：
 * - zhaolu / tianqing（亮色系）→ CREAM
 * - wanxia / xingye（暗色系）→ CREAM_DARK
 * - pink / mist / dusk 等更早 id、未知 id、null → AUTO
 * 备份恢复写入的仍是原字符串，读取时经 [ThemeColor.fromId] 走同一口径。
 *
 * 色值唯一事实源：docs/04 §7。大面积不用纯白/纯黑，卡片为实色纸面。
 */
enum class ThemeColor(val id: String) {
    AUTO("auto"),
    CREAM("cream"),
    CREAM_DARK("cream_dark");

    companion object {
        fun fromId(id: String?): ThemeColor = when (id) {
            CREAM.id, "zhaolu", "tianqing" -> CREAM
            CREAM_DARK.id, "wanxia", "xingye" -> CREAM_DARK
            else -> AUTO
        }
    }
}

/** 主题的展示元数据（设置页主题卡用）。顺序：奶油（亮）在前，可可夜（暗）在后。 */
data class ThemeMeta(
    val color: ThemeColor,
    val label: String,
    val desc: String,
    val dark: Boolean,
)

val THEME_ORDER: List<ThemeMeta> = listOf(
    ThemeMeta(ThemeColor.CREAM, "奶油手账", "暖奶油纸 · 软粉", dark = false),
    ThemeMeta(ThemeColor.CREAM_DARK, "可可夜", "深可可纸 · 奶油字", dark = true),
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
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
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
    // 页面底：奶油纸色竖向微渐变的两端
    val backdropTop: Color,
    val backdropBottom: Color,
    // 纸面材质：卡片 / 浮层实色纸面（1.3.0 起不再半透明）
    val cardTint: Color,
    val floatTint: Color,
    // 贴纸白边与柔棕阴影色（材质层画贴纸边用）
    val stickerBorder: Color,
    val shadowTint: Color,
    // 四档容器阶梯：Lowest/Low/Container/High/Highest（实色）
    val containerLowest: Color,
    val containerLow: Color,
    val container: Color,
    val containerHigh: Color,
    val containerHighest: Color,
)

/** 把半透明 fg 叠在 bg 上得到实色（保留给色板预混与测试换算）。 */
internal fun over(fg: Color, alpha: Float, bg: Color): Color = Color(
    red = fg.red * alpha + bg.red * (1f - alpha),
    green = fg.green * alpha + bg.green * (1f - alpha),
    blue = fg.blue * alpha + bg.blue * (1f - alpha),
    alpha = 1f,
)

// ─── 奶油手账（cream · 亮 · 奶油纸 + 草莓软粉 + 可可墨）─────────────────────────
private val CREAM_BASE = Color(0xFFFAF1E2)
private val CREAM_CARD = Color(0xFFFFFBF4)
private val CREAM_FLOAT = Color(0xFFFFF9F0)
private val CREAM_INK = Color(0xFF4A3226)

private val CREAM = AppColors(
    primary = Color(0xFFBE4159),              // 草莓酱粉：白字 ≥5.1，压卡片 ≥4.98
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF9DCE2),     // 浅草莓粉 chip/容器
    onPrimaryContainer = Color(0xFF8A2540),
    secondary = Color(0xFF7A5B4A),            // 柔棕
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF2E5D2),   // 奶咖纸
    onSecondaryContainer = Color(0xFF5A3E30),
    tertiary = Color(0xFFBE4159),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF9DCE2),
    onTertiaryContainer = Color(0xFF8A2540),
    inverseSurface = Color(0xFF4A3226),
    inverseOnSurface = Color(0xFFFAF1E2),
    inversePrimary = Color(0xFFF3A6B3),
    surfaceDim = Color(0xFFEFE2CC),
    surfaceBright = Color(0xFFFFFBF4),
    background = CREAM_BASE,
    onBackground = CREAM_INK,
    surface = CREAM_CARD,
    onSurface = CREAM_INK,
    surfaceVariant = Color(0xFFF3E7D3),
    onSurfaceVariant = Color(0xFF755543),
    outline = Color(0xFFB58E77),              // 柔棕描边
    outlineVariant = Color(0xFFE4D3BC),       // 淡柔棕细线
    error = Color(0xFFB23644),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF7DFDC),
    onErrorContainer = Color(0xFF7D2430),
    backdropTop = Color(0xFFFBF3E5),
    backdropBottom = Color(0xFFF6EBD8),
    cardTint = CREAM_CARD,
    floatTint = CREAM_FLOAT,
    stickerBorder = Color(0xFFFFFFFF),
    shadowTint = Color(0xFF7B523A),
    containerLowest = Color(0xFFFFFDF9),
    containerLow = Color(0xFFFFF8EE),
    container = CREAM_CARD,
    containerHigh = Color(0xFFF5EAD8),
    containerHighest = Color(0xFFEFE1CC),
)

// ─── 可可夜（cream_dark · 暗 · 深可可纸底 + 奶油字 + 软粉提亮）──────────────────
private val DARK_BASE = Color(0xFF261A14)
private val DARK_CARD = Color(0xFF33241C)
private val DARK_FLOAT = Color(0xFF3A2920)
private val DARK_INK = Color(0xFFF7EADC)

private val CREAM_DARK = AppColors(
    primary = Color(0xFFF3A6B3),              // 软粉提亮
    onPrimary = Color(0xFF2B1A14),
    primaryContainer = Color(0xFF542B35),
    onPrimaryContainer = Color(0xFFFAD4DC),
    secondary = Color(0xFFD7BFA9),
    onSecondary = Color(0xFF2B1D15),
    secondaryContainer = Color(0xFF433126),
    onSecondaryContainer = Color(0xFFF0E1D1),
    tertiary = Color(0xFFF3A6B3),
    onTertiary = Color(0xFF2B1A14),
    tertiaryContainer = Color(0xFF542B35),
    onTertiaryContainer = Color(0xFFFAD4DC),
    inverseSurface = Color(0xFFF7EADC),
    inverseOnSurface = Color(0xFF261A14),
    inversePrimary = Color(0xFFBE4159),
    surfaceDim = Color(0xFF1D130E),
    surfaceBright = Color(0xFF4A352A),
    background = DARK_BASE,
    onBackground = DARK_INK,
    surface = DARK_CARD,
    onSurface = DARK_INK,
    surfaceVariant = Color(0xFF3F2D23),
    onSurfaceVariant = Color(0xFFDCC3AE),
    outline = Color(0xFF7E624F),              // 暗底柔棕描边
    outlineVariant = Color(0xFF4D392D),
    error = Color(0xFFF0A399),
    onError = Color(0xFF3A1412),
    errorContainer = Color(0xFF522724),
    onErrorContainer = Color(0xFFF8CFC8),
    backdropTop = Color(0xFF261A14),
    backdropBottom = Color(0xFF2E2018),
    cardTint = DARK_CARD,
    floatTint = DARK_FLOAT,
    stickerBorder = Color(0xFF5A4234),
    shadowTint = Color(0xFF120B07),
    containerLowest = Color(0xFF1F1510),
    containerLow = Color(0xFF2C1F18),
    container = DARK_CARD,
    containerHigh = Color(0xFF3D2C22),
    containerHighest = Color(0xFF483429),
)

/** 两套 palette；AUTO 在调用方先 resolve 成具体主题再进来。 */
private val PALETTES: Map<ThemeColor, AppColors> = mapOf(
    ThemeColor.CREAM to CREAM,
    ThemeColor.CREAM_DARK to CREAM_DARK,
)

/** 跟随系统：浅色 → 奶油，深色 → 可可夜。 */
fun ThemeColor.resolve(systemDark: Boolean): ThemeColor =
    if (this == ThemeColor.AUTO) (if (systemDark) ThemeColor.CREAM_DARK else ThemeColor.CREAM) else this

/** 主题是否为暗色（AUTO 由调用方先 resolve）。 */
fun ThemeColor.isDark(): Boolean = this == ThemeColor.CREAM_DARK

fun fanfanPalette(color: ThemeColor): AppColors =
    PALETTES[color.resolve(systemDark = false)] ?: CREAM

/** 评价三态语义色保留（青绿/琥珀/砖红）：
 *  fg 压 container ≥ 5.4（浅）/ ≥ 7.2（深）；fg 压 surface ≥ 6.2（浅）/ ≥ 7.4（深）。 */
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
