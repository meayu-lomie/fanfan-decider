package com.meayu.fanfan.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val FanfanColors = lightColorScheme(
    primary = Primary,
    onPrimary = SurfaceCard,
    primaryContainer = PrimarySoft,
    onPrimaryContainer = Primary,
    secondary = Accent,
    onSecondary = TextPrimary,
    secondaryContainer = PrimarySoft,
    onSecondaryContainer = Primary,
    background = WarmBackground,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = WarmBackground,
    onSurfaceVariant = TextSecondary,
    // Material3 的 NavigationBar / BottomSheet 等默认取 surfaceContainer 系列，
    // 不显式指定就会漏出默认的淡紫，和暖色主题打架。
    surfaceContainerLowest = SurfaceCard,
    surfaceContainerLow = SurfaceCard,
    surfaceContainer = WarmBackground,
    surfaceContainerHigh = WarmBackground,
    surfaceContainerHighest = SurfaceCard,
    outline = OutlineWarm,
    outlineVariant = OutlineSoft,
    error = Danger,
    onError = SurfaceCard,
)

private val FanfanTypography = Typography(
    displaySmall = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Bold, lineHeight = 42.sp),
    titleLarge = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold, lineHeight = 30.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
    labelLarge = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
)

/**
 * v1 强制浅色：不跟随系统深色，避免半套配色（见 docs/03 §7）。
 */
@Composable
fun FanfanTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FanfanColors,
        typography = FanfanTypography,
        content = content,
    )
}
