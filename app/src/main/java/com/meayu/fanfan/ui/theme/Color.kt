package com.meayu.fanfan.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * 主题配色（1.0.2 收敛）：只保留浅粉一套 + 明暗两档，色值权威表见 docs/04 §7。
 *
 * 以前有 8 套（雾蓝/黛青/暮紫/松石/琥珀/石墨/浅粉/跟随壁纸），但只有 PINK 有专属中性面，
 * 其余共用雾蓝纸，色差只在按钮/药丸上，切换主题页面几乎不变；上了液态玻璃之后每套主题
 * 还要各配一套背景/缘光/对比度测试，成本翻倍收益很低。所以砍到一套。
 *
 * 兼容：存量设置与备份里可能还是 mist/daiqing/dusk/turquoise/amber/graphite/wallpaper
 * 或更老的 warm/blue/green/purple/dynamic —— fromId 一律回落到 PINK，不报错、不迁移写回。
 *
 * 中性色：低彩度樱粉（浅色暖粉纸 / 深色暖石板），不走 M3 fromSeed（避免高彩度现代色阶）；
 * 大面积不用纯白/纯黑，纯白只出现在主按钮字、玻璃高光上。
 */
enum class ThemeColor(val id: String) {
    PINK("pink");

    companion object {
        /** 任何未知 / 历史 id 都落到 PINK：现在只有这一套。 */
        fun fromId(id: String?): ThemeColor = PINK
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
    // 液态玻璃背景色斑（1.0.2）：页面底上叠三团可辨的色斑，玻璃才有东西可透（docs/04 §7.3）
    val blobA: Color,
    val blobB: Color,
    val blobC: Color,
    // 四档容器阶梯：Lowest/Low/Container/High/Highest
    val containerLowest: Color,
    val containerLow: Color,
    val container: Color,
    val containerHigh: Color,
    val containerHighest: Color,
)

// 樱粉主色两档（0.9.13 调过：原 #B07A9E 是藕紫，白字对比度 3.43 不达 AA；#B25070 白字 4.91）
private val ACCENT_PINK_LIGHT_SEED = Color(0xFFB25070)
private val ACCENT_PINK_LIGHT_CONTAINER = Color(0xFFFCE3EC)
private val ACCENT_PINK_LIGHT_ON_CONTAINER = Color(0xFF5D2035)
private val ACCENT_PINK_DARK_SEED = Color(0xFFE8A4BE)
private val ACCENT_PINK_DARK_ON_SEED = Color(0xFF33131F)
private val ACCENT_PINK_DARK_CONTAINER = Color(0xFF4E2735)
private val ACCENT_PINK_DARK_ON_CONTAINER = Color(0xFFF8D7E2)

// 浅色：暖白纸面 + 同色调容器阶梯 + 暖灰描边。雾蓝中性面会让粉主色整页发紫，所以单独一套。
private val PINK_LIGHT = AppColors(
    primary = Color(0xFFB25070),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFBE3EC),
    onPrimaryContainer = Color(0xFF7A2C49),
    secondary = Color(0xFF7A5A66),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF3E3EA),
    onSecondaryContainer = Color(0xFF3A2430),
    tertiary = Color(0xFFB25070),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFBE3EC),
    onTertiaryContainer = Color(0xFF7A2C49),
    inverseSurface = Color(0xFF241820),
    inverseOnSurface = Color(0xFFFFF6FA),
    inversePrimary = Color(0xFFB25070),
    surfaceDim = Color(0xFFF3E2EB),
    surfaceBright = Color(0xFFFFFCFD),
    background = Color(0xFFFFF6FA),
    onBackground = Color(0xFF241820),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF241820),
    surfaceVariant = Color(0xFFF8ECF2),
    onSurfaceVariant = Color(0xFF6E5C66),
    outline = Color(0xFFBFA3AE),
    outlineVariant = Color(0xFFE8D5DE),
    error = Color(0xFFA54743),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9E0DE),
    onErrorContainer = Color(0xFF6E2A27),
    backdropTop = Color(0xFFFFF3F8),
    backdropBottom = Color(0xFFFFFAFC),
    blobA = Color(0xFFF3B9CC),
    blobB = Color(0xFFFFD9C4),
    blobC = Color(0xFFEDB7CA),
    containerLowest = Color(0xFFFFFFFF),
    containerLow = Color(0xFFFFF9FC),
    container = Color(0xFFFFFFFF),
    containerHigh = Color(0xFFFBF0F5),
    containerHighest = Color(0xFFF5E7EE),
)

// 深色：暖石板，明度 0.23–0.25，不跟着走纯黑。
private val PINK_DARK = AppColors(
    primary = Color(0xFFE8A4BE),
    onPrimary = Color(0xFF2A121B),
    primaryContainer = Color(0xFF452B36),
    onPrimaryContainer = Color(0xFFF8D7E2),
    secondary = Color(0xFFC9A9B5),
    onSecondary = Color(0xFF2A141D),
    secondaryContainer = Color(0xFF33262C),
    onSecondaryContainer = Color(0xFFF0DDE4),
    tertiary = Color(0xFFE8A4BE),
    onTertiary = Color(0xFF2A121B),
    tertiaryContainer = Color(0xFF452B36),
    onTertiaryContainer = Color(0xFFF8D7E2),
    inverseSurface = Color(0xFFF4EAEE),
    inverseOnSurface = Color(0xFF171216),
    inversePrimary = Color(0xFFE8A4BE),
    surfaceDim = Color(0xFF120E11),
    surfaceBright = Color(0xFF332A30),
    background = Color(0xFF171216),
    onBackground = Color(0xFFF4EAEE),
    surface = Color(0xFF221B20),
    onSurface = Color(0xFFF4EAEE),
    surfaceVariant = Color(0xFF2B2329),
    onSurfaceVariant = Color(0xFFC6B4BC),
    outline = Color(0xFF6A5A62),
    outlineVariant = Color(0xFF443A41),
    error = Color(0xFFF0A29D),
    onError = Color(0xFF33110F),
    errorContainer = Color(0xFF5A2B28),
    onErrorContainer = Color(0xFFFFDAD6),
    backdropTop = Color(0xFF1B1519),
    backdropBottom = Color(0xFF130F12),
    blobA = Color(0xFF6B3A4A),
    blobB = Color(0xFF7A4A3A),
    blobC = Color(0xFF3A2430),
    containerLowest = Color(0xFF1A1519),
    containerLow = Color(0xFF1D171B),
    container = Color(0xFF221B20),
    containerHigh = Color(0xFF2A2227),
    containerHighest = Color(0xFF332A30),
)

/** 现在只有浅粉一套；color 参数保留给调用方（已全部落到 PINK）。 */
fun fanfanPalette(color: ThemeColor, dark: Boolean): AppColors =
    if (dark) PINK_DARK else PINK_LIGHT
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
