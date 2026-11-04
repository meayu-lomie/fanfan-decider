package com.meayu.fanfan.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * 主题配色：色值权威表见 docs/04-常量与文案ID.md §7，改这里要同步改文档。
 * 两维：配色（番茄/草莓/蓝莓/抹茶/葡萄）× 明暗（跟随系统/浅色/深色）。
 * 每套配色各有一套浅色和一套深色，避免深色下直接复用浅色底刺眼、
 * 或浅色主色在深底上对比度不够。深色主色取亮版、按钮字取深版，
 * 保证主按钮在深色下仍是“亮底深字”、对比度够用。
 * 舒适化（0.9.2）：id 不变，老用户已选的配色不会被重置；主色不动，
 * 保证白字对比度仍在 4.5:1 以上；浅色容器改浅改淡、深色主色降饱和，
 * 亮黄/亮粉那类跳色的辅助色改成同色系柔和色，不再抢眼。
 */
enum class ThemeColor(val id: String, val label: String) {
    WARM("warm", "番茄"),
    PINK("pink", "草莓"),
    BLUE("blue", "蓝莓"),
    GREEN("green", "抹茶"),
    PURPLE("purple", "葡萄");

    companion object {
        fun fromId(id: String?): ThemeColor = entries.firstOrNull { it.id == id } ?: WARM
    }
}

enum class ThemeMode(val id: String, val label: String) {
    SYSTEM("system", "跟随系统"),
    LIGHT("light", "浅色"),
    DARK("dark", "深色");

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
)

/** 浅色：主色配白字（番茄 5.18:1，其余深版主色均在 6:1 以上），浅底配深字。 */
private fun lightPalette(
    primary: Color,
    soft: Color,
    accent: Color,
    background: Color,
    text: Color,
    textSecondary: Color,
    outline: Color,
    outlineSoft: Color,
): AppColors = AppColors(
    primary = primary,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = soft,
    onPrimaryContainer = primary,
    secondary = accent,
    onSecondary = text,
    secondaryContainer = soft,
    onSecondaryContainer = primary,
    background = background,
    onBackground = text,
    surface = Color(0xFFFFFFFF),
    onSurface = text,
    surfaceVariant = background,
    onSurfaceVariant = textSecondary,
    outline = outline,
    outlineVariant = outlineSoft,
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
)

/** 深色：主色取亮版配深字，容器取深版配浅字，背景取暖调深色而非纯黑。 */
private fun darkPalette(
    primary: Color,
    onPrimary: Color,
    container: Color,
    containerText: Color,
    accent: Color,
    background: Color,
    surface: Color,
    text: Color,
    textSecondary: Color,
    outline: Color,
    outlineVariant: Color,
): AppColors = AppColors(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = container,
    onPrimaryContainer = containerText,
    secondary = accent,
    onSecondary = onPrimary,
    secondaryContainer = container,
    onSecondaryContainer = containerText,
    background = background,
    onBackground = text,
    surface = surface,
    onSurface = text,
    surfaceVariant = background,
    onSurfaceVariant = textSecondary,
    outline = outline,
    outlineVariant = outlineVariant,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
)

fun fanfanPalette(color: ThemeColor, dark: Boolean): AppColors = when (color) {
    ThemeColor.WARM -> if (dark) {
        darkPalette(
            primary = Color(0xFFF59A65), onPrimary = Color(0xFF431407),
            container = Color(0xFF7C2D12), containerText = Color(0xFFFFEDD5),
            accent = Color(0xFFFFB27A), background = Color(0xFF1C1917), surface = Color(0xFF292524),
            text = Color(0xFFFAFAF9), textSecondary = Color(0xFFA8A29E),
            outline = Color(0xFF57534E), outlineVariant = Color(0xFF44403C),
        )
    } else {
        lightPalette(
            primary = Color(0xFFC2410C), soft = Color(0xFFFFEBE0), accent = Color(0xFFFFB27A),
            background = Color(0xFFFFF8F2), text = Color(0xFF1F1B18), textSecondary = Color(0xFF6B5F58),
            outline = Color(0xFFD9C7BC), outlineSoft = Color(0xFFEDE1D9),
        )
    }
    ThemeColor.PINK -> if (dark) {
        darkPalette(
            primary = Color(0xFFEE9CC2), onPrimary = Color(0xFF500724),
            container = Color(0xFF831843), containerText = Color(0xFFFCE7F3),
            accent = Color(0xFFF4A9C8), background = Color(0xFF1F1419), surface = Color(0xFF2A1E24),
            text = Color(0xFFFAFAF9), textSecondary = Color(0xFFD6C2C8),
            outline = Color(0xFF5B4A52), outlineVariant = Color(0xFF46343C),
        )
    } else {
        lightPalette(
            primary = Color(0xFFBE185D), soft = Color(0xFFFCEEF5), accent = Color(0xFFF4A9C8),
            background = Color(0xFFFFF7FA), text = Color(0xFF221A1E), textSecondary = Color(0xFF6B5A63),
            outline = Color(0xFFE8C9D6), outlineSoft = Color(0xFFF3E2EA),
        )
    }
    ThemeColor.BLUE -> if (dark) {
        darkPalette(
            primary = Color(0xFF7FB3F5), onPrimary = Color(0xFF172554),
            container = Color(0xFF1E3A8A), containerText = Color(0xFFDBEAFE),
            accent = Color(0xFF8AB4F8), background = Color(0xFF121826), surface = Color(0xFF1E293B),
            text = Color(0xFFF8FAFC), textSecondary = Color(0xFF94A3B8),
            outline = Color(0xFF334155), outlineVariant = Color(0xFF1E293B),
        )
    } else {
        lightPalette(
            primary = Color(0xFF1D4ED8), soft = Color(0xFFE3EBFA), accent = Color(0xFF8AB4F8),
            background = Color(0xFFF5F8FF), text = Color(0xFF1E293B), textSecondary = Color(0xFF475569),
            outline = Color(0xFFCBD5E1), outlineSoft = Color(0xFFE2E8F0),
        )
    }
    ThemeColor.GREEN -> if (dark) {
        darkPalette(
            primary = Color(0xFF7ED99A), onPrimary = Color(0xFF052E16),
            container = Color(0xFF14532D), containerText = Color(0xFFDCFCE7),
            accent = Color(0xFF8FD6A4), background = Color(0xFF141D15), surface = Color(0xFF1E2A20),
            text = Color(0xFFFAFAF9), textSecondary = Color(0xFF9AB09A),
            outline = Color(0xFF3A4A3A), outlineVariant = Color(0xFF2A382A),
        )
    } else {
        lightPalette(
            primary = Color(0xFF166534), soft = Color(0xFFE4F3E6), accent = Color(0xFF8FD6A4),
            background = Color(0xFFF6FBF6), text = Color(0xFF17251A), textSecondary = Color(0xFF4B5A4B),
            outline = Color(0xFFC8D8C8), outlineSoft = Color(0xFFE2EDE2),
        )
    }
    ThemeColor.PURPLE -> if (dark) {
        darkPalette(
            primary = Color(0xFFB3A6F5), onPrimary = Color(0xFF2E1065),
            container = Color(0xFF4C1D95), containerText = Color(0xFFEDE9FE),
            accent = Color(0xFFB9A5F0), background = Color(0xFF171422), surface = Color(0xFF241E33),
            text = Color(0xFFFAFAF9), textSecondary = Color(0xFFB0A8C8),
            outline = Color(0xFF4A445E), outlineVariant = Color(0xFF332E44),
        )
    } else {
        lightPalette(
            primary = Color(0xFF6D28D9), soft = Color(0xFFEEEAFB), accent = Color(0xFFB9A5F0),
            background = Color(0xFFFAF8FF), text = Color(0xFF221A2E), textSecondary = Color(0xFF5B5470),
            outline = Color(0xFFD8D0E8), outlineSoft = Color(0xFFEAE6F4),
        )
    }
}
