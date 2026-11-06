package com.meayu.fanfan.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

private fun fanfanColorScheme(palette: AppColors, dark: Boolean) =
    if (dark) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.primaryContainer,
            onPrimaryContainer = palette.onPrimaryContainer,
            secondary = palette.secondary,
            onSecondary = palette.onSecondary,
            secondaryContainer = palette.secondaryContainer,
            onSecondaryContainer = palette.onSecondaryContainer,
            tertiary = palette.tertiary,
            onTertiary = palette.onTertiary,
            tertiaryContainer = palette.tertiaryContainer,
            onTertiaryContainer = palette.onTertiaryContainer,
            inverseSurface = palette.inverseSurface,
            inverseOnSurface = palette.inverseOnSurface,
            inversePrimary = palette.inversePrimary,
            surfaceDim = palette.surfaceDim,
            surfaceBright = palette.surfaceBright,
            background = palette.background,
            onBackground = palette.onBackground,
            surface = palette.surface,
            onSurface = palette.onSurface,
            surfaceVariant = palette.surfaceVariant,
            onSurfaceVariant = palette.onSurfaceVariant,
            // Material3 的 NavigationBar / BottomSheet 等默认取 surfaceContainer 系列，
            // 不显式指定就会漏出默认的淡紫，和主题打架。
            surfaceContainerLowest = palette.containerLowest,
            surfaceContainerLow = palette.containerLow,
            surfaceContainer = palette.container,
            surfaceContainerHigh = palette.containerHigh,
            surfaceContainerHighest = palette.containerHighest,
            outline = palette.outline,
            outlineVariant = palette.outlineVariant,
            error = palette.error,
            onError = palette.onError,
            errorContainer = palette.errorContainer,
            onErrorContainer = palette.onErrorContainer,
            surfaceTint = Color.Transparent,
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.primaryContainer,
            onPrimaryContainer = palette.onPrimaryContainer,
            secondary = palette.secondary,
            onSecondary = palette.onSecondary,
            secondaryContainer = palette.secondaryContainer,
            onSecondaryContainer = palette.onSecondaryContainer,
            tertiary = palette.tertiary,
            onTertiary = palette.onTertiary,
            tertiaryContainer = palette.tertiaryContainer,
            onTertiaryContainer = palette.onTertiaryContainer,
            inverseSurface = palette.inverseSurface,
            inverseOnSurface = palette.inverseOnSurface,
            inversePrimary = palette.inversePrimary,
            surfaceDim = palette.surfaceDim,
            surfaceBright = palette.surfaceBright,
            background = palette.background,
            onBackground = palette.onBackground,
            surface = palette.surface,
            onSurface = palette.onSurface,
            surfaceVariant = palette.surfaceVariant,
            onSurfaceVariant = palette.onSurfaceVariant,
            surfaceContainerLowest = palette.containerLowest,
            surfaceContainerLow = palette.containerLow,
            surfaceContainer = palette.container,
            surfaceContainerHigh = palette.containerHigh,
            surfaceContainerHighest = palette.containerHighest,
            outline = palette.outline,
            outlineVariant = palette.outlineVariant,
            error = palette.error,
            onError = palette.onError,
            errorContainer = palette.errorContainer,
            onErrorContainer = palette.onErrorContainer,
            surfaceTint = Color.Transparent,
        )
    }

/**
 * 字体：默认走系统无衬线，字重只用 400 / 600 两档（ + 展示字 300），
 * 照抄 dsh-go 的 typography.dart。标题大而轻，不靠粗。
 */
private val baseTypography = Typography(
    displayLarge = TextStyle(fontSize = 36.sp, fontWeight = FontWeight.Light, lineHeight = 43.sp),
    displayMedium = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.Light, lineHeight = 38.sp),
    displaySmall = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Light, lineHeight = 35.sp),
    headlineLarge = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.SemiBold, lineHeight = 34.sp),
    headlineMedium = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold, lineHeight = 29.sp),
    headlineSmall = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, lineHeight = 27.sp),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold, lineHeight = 25.sp),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 23.sp),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Normal, lineHeight = 26.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 22.sp),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal, lineHeight = 18.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.1.sp),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp, letterSpacing = 0.2.sp),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Normal, lineHeight = 15.sp, letterSpacing = 0.2.sp),
)

/**
 * 把整套排版换成选定字体：15 个 M3 角色逐个 copy，漏一个就会在那处回退成系统字体，
 * 屏幕上同时出现两种字形。默认字体是系统无衬线。
 */
fun fanfanTypography(fontFamily: FontFamily): Typography = with(baseTypography) {
    Typography(
        displayLarge = displayLarge.copy(fontFamily = fontFamily),
        displayMedium = displayMedium.copy(fontFamily = fontFamily),
        displaySmall = displaySmall.copy(fontFamily = fontFamily),
        headlineLarge = headlineLarge.copy(fontFamily = fontFamily),
        headlineMedium = headlineMedium.copy(fontFamily = fontFamily),
        headlineSmall = headlineSmall.copy(fontFamily = fontFamily),
        titleLarge = titleLarge.copy(fontFamily = fontFamily),
        titleMedium = titleMedium.copy(fontFamily = fontFamily),
        titleSmall = titleSmall.copy(fontFamily = fontFamily),
        bodyLarge = bodyLarge.copy(fontFamily = fontFamily),
        bodyMedium = bodyMedium.copy(fontFamily = fontFamily),
        bodySmall = bodySmall.copy(fontFamily = fontFamily),
        labelLarge = labelLarge.copy(fontFamily = fontFamily),
        labelMedium = labelMedium.copy(fontFamily = fontFamily),
        labelSmall = labelSmall.copy(fontFamily = fontFamily),
    )
}

/**
 * 圆角五档（照抄 dsh-go AppShape）：xs 6 / sm 10 / md 14 / lg 20 / xl 28。
 * API 37 / Compose BOM 2026.09 不提供连续曲率 API，RoundedCornerShape 足够接近。
 */
object AppShape {
    val XS = 6.dp
    val SM = 10.dp
    val MD = 14.dp
    val LG = 20.dp
    val XL = 28.dp
}

/**
 * 输入框统一圆角。M3 的 OutlinedTextField 默认只有 4dp（容器 token 写死，不吃 MaterialTheme.shapes），
 * 和卡片/按钮的 14dp 摆在一起像上个时代的控件，所以每个输入框都得显式带上这个 shape。
 */
val AppFieldShape = RoundedCornerShape(AppShape.MD)

/**
 * 动效时长（照抄 dsh-go AppMotion）：按压 90 / 淡入 160 / 转场 300。
 * 弹簧沿用 Compose 的 DampingRatioNoBouncy（零回弹），与 Apple 0 回弹同档。
 */
object AppMotion {
    const val PRESS_MS = 90
    const val QUICK_MS = 160
    const val PUSH_MS = 300
    const val STAGGER_MS = 30
    const val STAGGER_LIMIT = 8
    const val RISE_DP = 8f
}

/** 分区眉题（dsh-go AppType.eyebrow）：12sp + 600 + 字距 0.8。字体跟随当前排版。 */
@Composable
fun eyebrowStyle() = TextStyle(
    fontSize = 12.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 0.8.sp,
    lineHeight = 17.sp,
    fontFamily = MaterialTheme.typography.labelSmall.fontFamily,
)

/**
 * 明暗由 ThemeMode 决定（跟随系统/浅色/深色），配色由 ThemeColor 决定
 * （浅粉/雾蓝/黛青/暮紫/松石/琥珀/石墨/跟随壁纸）。默认跟随系统、浅粉。
 * 跟随壁纸走系统动态取色（Android 12+），低版本回退雾蓝。
 *
 * 页面背景是竖向渐变（mistTop → mistBottom / nightTop → nightBottom），
 * 切 tab 时背景不动，只有前景内容在变 —— dsh-go 的 AppBackdrop 同款。
 */
@Composable
fun FanfanTheme(
    themeColor: ThemeColor = ThemeColor.PINK,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    font: AppFont = AppFont.DEFAULT,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val useDynamic = themeColor == ThemeColor.WALLPAPER && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val palette = fanfanPalette(themeColor, dark)
    val colorScheme = if (useDynamic) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        fanfanColorScheme(palette, dark)
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = fanfanTypography(appFontFamily(font)),
    ) {
        val backdropBrush = if (useDynamic) {
            Brush.verticalGradient(
                listOf(colorScheme.background, colorScheme.background),
            )
        } else {
            Brush.verticalGradient(
                listOf(palette.backdropTop, palette.backdropBottom),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(brush = backdropBrush),
        ) {
            // 状态栏/导航栏图标跟着「App 选的明暗」走，而不是系统：
            // enableEdgeToEdge() 只按系统深浅决定图标黑白，用户在设置里锁定与系统相反的
            // 明暗时，状态栏就会黑字压深底、白字压浅底——这是「某些时候看不清字」的来源之一。
            val view = LocalView.current
            if (!view.isInEditMode) {
                SideEffect {
                    val window = (view.context as? Activity)?.window ?: return@SideEffect
                    WindowCompat.getInsetsController(window, view).apply {
                        isAppearanceLightStatusBars = !dark
                        isAppearanceLightNavigationBars = !dark
                    }
                }
            }
            // 单光晕（0.9.13 收敛）：以前右上 + 左下两道 560dp 径向渐变叠在页面上，
            // 深色下等于给背景加了两块色斑，压得正文对比度不稳；现在只留右上角一道、
            // 半径缩到 420dp、alpha 压到 0.10/0.08，够透出玻璃层次，不抢字。
            val glow = palette.primary.copy(alpha = if (dark) 0.08f else 0.10f)
            Box(
                modifier = Modifier
                    .size(420.dp)
                    .align(Alignment.TopEnd)
                    .background(brush = Brush.radialGradient(colors = listOf(glow, Color.Transparent))),
            )
            content()
        }
    }
}
