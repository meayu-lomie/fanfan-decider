package com.meayu.fanfan.ui.theme

import android.app.Activity
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.meayu.fanfan.ui.common.LocalReduceMotion
import com.meayu.fanfan.ui.common.LocalReduceTransparency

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
 * 字体（1.2.0 改）：展示字（display* / headline*）用霞鹜文楷屏幕版（手写楷），
 * 数字展示用 Caveat（见 Fonts.kt 的 FanfanFonts.Numeric，在调用点套用），
 * 正文与标签（title* / body* / label*）走系统无衬线。
 *
 * 为什么只给展示层：小字号中文在展示字体里笔画细、可读性差；
 * 展示字统一用 400（文楷该子集只有一档），正文用系统字体的 400/600 真字重。
 * 中文展示字不再用负字距（会挤），字距交给字体自己。
 */
private val baseTypography = Typography(
    displayLarge = TextStyle(fontSize = 36.sp, fontWeight = FontWeight.Normal, lineHeight = 43.sp),
    displayMedium = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.Normal, lineHeight = 38.sp),
    displaySmall = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Normal, lineHeight = 35.sp),
    headlineLarge = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Normal, lineHeight = 34.sp),
    headlineMedium = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Normal, lineHeight = 29.sp),
    headlineSmall = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Normal, lineHeight = 27.sp),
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
 * 展示字体只套到 display* / headline* 六个角色；其余角色保持系统字体。
 * 传入 FontFamily.Default 时（选了「系统字体」）全部回到系统字重。
 */
fun fanfanTypography(displayFontFamily: FontFamily): Typography = with(baseTypography) {
    Typography(
        displayLarge = displayLarge.copy(fontFamily = displayFontFamily),
        displayMedium = displayMedium.copy(fontFamily = displayFontFamily),
        displaySmall = displaySmall.copy(fontFamily = displayFontFamily),
        headlineLarge = headlineLarge.copy(fontFamily = displayFontFamily),
        headlineMedium = headlineMedium.copy(fontFamily = displayFontFamily),
        headlineSmall = headlineSmall.copy(fontFamily = displayFontFamily),
        titleLarge = titleLarge,
        titleMedium = titleMedium,
        titleSmall = titleSmall,
        bodyLarge = bodyLarge,
        bodyMedium = bodyMedium,
        bodySmall = bodySmall,
        labelLarge = labelLarge,
        labelMedium = labelMedium,
        labelSmall = labelSmall,
    )
}

/**
 * 圆角体系（1.0.3 按 iOS 26 Liquid Glass 的几何规则重排）：
 * - 控件（按钮、芯片、输入框、药丸）一律 capsule：圆角 = 高度一半，随高度自适应；
 * - 卡片/容器用固定大圆角，嵌套元素 concentric（内圆角 = 外圆角 − 内边距）；
 * - 五档只保留给卡片层级：sm 12 / md 16 / lg 22 / xl 28。
 */
object AppShape {
    /** 胶囊：按钮、芯片、搜索框、导航选中态。 */
    val Capsule = CircleShape
    /** 小圆角：封面缩略图、小标签、菜单项（嵌套在卡片内时 = 卡片圆角 − 内边距）。 */
    val SM = 10.dp
    /** 卡片默认圆角。 */
    val MD = 16.dp
    /** 大容器/结果卡。 */
    val LG = 20.dp
    /** 对话框、底部弹层。 */
    val XL = 26.dp
}

/**
 * M3 Shapes：把默认的 4/8/12/16/28 换成我们的体系，组件不吃显式 shape 参数时也会拿到对的圆角
 * （例如 FilledTonalButton、Card、OutlinedTextField 的容器）。
 */
val FanfanShapes = Shapes(
    extraSmall = RoundedCornerShape(AppShape.SM),
    small = RoundedCornerShape(AppShape.SM),
    medium = RoundedCornerShape(AppShape.MD),
    large = RoundedCornerShape(AppShape.LG),
    extraLarge = RoundedCornerShape(AppShape.XL),
)

/**
 * 输入框统一圆角：胶囊（1.0.3 起按 Liquid Glass 控件规则）。M3 的 OutlinedTextField 默认只有 4dp
 * （容器 token 写死，不吃 MaterialTheme.shapes），所以每个输入框都得显式带上这个 shape。
 */
val AppFieldShape = RoundedCornerShape(14.dp)

/**
 * 动效时长与曲线（M3 Motion tokens）：
 * - 底栏同级页 = Fade Through：退出 100ms Standard，进入 250ms EmphasizedDecelerate 延迟 90ms + 0.96→1 缩放；
 * - 编辑页压栈 = Shared Axis X：进入 320ms 减速 / 退出 180ms 加速，进出时长不对称，去掉生硬感；
 * - 提示条 = 轻反馈 2.2s / 带撤销 3.5s（长于读+点的时间，又不至于挂着不走）。
 * 系统动画比例为 0 时全部落位（见 FanfanRoot）。
 */
object AppMotion {
    const val PRESS_MS = 90
    const val QUICK_MS = 180
    const val PUSH_MS = 240
    const val TAB_OUT_MS = 100
    const val TAB_IN_MS = 250
    const val TAB_IN_DELAY_MS = 90
    const val TAB_IN_SCALE = 0.96f
    const val PUSH_ENTER_MS = 320
    const val PUSH_EXIT_MS = 180
    const val STAGGER_MS = 30
    const val STAGGER_LIMIT = 8
    const val RISE_DP = 8f
    const val FEEDBACK_MS = 2200L
    const val UNDO_MS = 3500L

    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
    val Standard = CubicBezierEasing(0.2f, 0f, 0f, 1f)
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
 * 页面底色（竖向渐变 + 三团光斑）。单独抽出来是为了让玻璃的模糊源也能画同一份底：
 * 底部导航/顶栏的玻璃要透出的是「色斑 + 卡片」，只录内容不录底色的话，空白处的玻璃
 * 磨砂不到色斑，就退化成一块纯色板。
 */
data class PageBackdrop(
    val top: Color,
    val bottom: Color,
    val blobA: Color,
    val blobB: Color,
    val blobC: Color,
    val blobAAlpha: Float,
    val blobCAlpha: Float,
)

val LocalPageBackdrop = staticCompositionLocalOf<PageBackdrop?> { null }

/** 当前主题的完整 palette：玻璃材质要拿 cardTint / floatTint（colorScheme 里没有这两个角色）。 */
val LocalAppColors = staticCompositionLocalOf<AppColors> { fanfanPalette(ThemeColor.ZHAOLU) }

/** 当前解析后的主题（AUTO 已按系统明暗解析成朝露 / 晚霞）：插画按它选图。 */
val LocalResolvedTheme = staticCompositionLocalOf<ThemeColor> { ThemeColor.ZHAOLU }

/**
 * 画整页底色：竖向渐变 + 三团错开的径向色斑（左上 / 右上 / 底部偏左）。
 * [area] 默认取当前绘制区域；玻璃录背景源时要按整屏尺寸重画，才能和页面上的底对齐。
 */
fun DrawScope.drawPageBackdrop(b: PageBackdrop, area: Size = size) {
    drawRect(brush = Brush.verticalGradient(listOf(b.top, b.bottom)), size = area)
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(b.blobA.copy(alpha = b.blobAAlpha), Color.Transparent),
            center = Offset(area.width * 0.12f, area.height * 0.06f),
            radius = area.width * 0.85f,
        ),
        size = area,
    )
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(b.blobB.copy(alpha = b.blobAAlpha), Color.Transparent),
            center = Offset(area.width * 0.98f, area.height * 0.18f),
            radius = area.width * 0.8f,
        ),
        size = area,
    )
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(b.blobC.copy(alpha = b.blobCAlpha), Color.Transparent),
            center = Offset(area.width * 0.38f, area.height * 1.02f),
            radius = area.width * 0.9f,
        ),
        size = area,
    )
}

/**
 * 主题即明暗（1.2.0 起）：四套「与她的一天」主题各自定明暗，不再有独立明暗开关。
 * AUTO = 跟随系统：浅色用朝露、深色用晚霞。
 *
 * 页面背景 = 竖向渐变 + 三团光斑（每套主题自己的色与强度）。光斑不是装饰：
 * 玻璃要透出有层次的底才成立，纯色渐变磨砂后看不出变化（docs/04 §7.3）。
 * 光斑是整页最底层，切 tab 时不动，只有前景在变。
 */
@Composable
fun FanfanTheme(
    theme: ThemeColor = ThemeColor.AUTO,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val resolved = theme.resolve(systemDark)
    val dark = resolved.isDark()
    val palette = fanfanPalette(resolved)
    val colorScheme = fanfanColorScheme(palette, dark)
    val pageBackdrop = PageBackdrop(
        top = palette.backdropTop,
        bottom = palette.backdropBottom,
        blobA = palette.blobA,
        blobB = palette.blobB,
        blobC = palette.blobC,
        blobAAlpha = palette.blobAAlpha,
        blobCAlpha = palette.blobCAlpha,
    )
    val context = LocalContext.current
    val reduceMotion = remember(context) {
        android.provider.Settings.Global.getFloat(
            context.contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }
    val reduceTransparency = remember(context) {
        // 高对比度文字：读 Secure 设置（部分 ROM 的 AccessibilityManager 没有这个方法，不能直接调 API）
        val highContrast = runCatching {
            android.provider.Settings.Secure.getInt(context.contentResolver, "high_text_contrast_enabled", 0) == 1
        }.getOrDefault(false)
        highContrast || reduceMotion
    }
    CompositionLocalProvider(
        LocalPageBackdrop provides pageBackdrop,
        LocalAppColors provides palette,
        LocalResolvedTheme provides resolved,
        LocalReduceMotion provides reduceMotion,
        LocalReduceTransparency provides reduceTransparency,
    ) {
    MaterialTheme(
        colorScheme = colorScheme,
        typography = fanfanTypography(FanfanFonts.Display),
        shapes = FanfanShapes,
    ) {
        // 关键修复：页面根没有 Surface 时 LocalContentColor 默认 Color.Black，
        // 深色模式下不写 color 的 Text 会变纯黑压在深底上；这里统一给 onBackground。
        CompositionLocalProvider(LocalContentColor provides colorScheme.onBackground) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind { drawPageBackdrop(pageBackdrop) },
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
            content()
        }
        }
    }
    }
}
