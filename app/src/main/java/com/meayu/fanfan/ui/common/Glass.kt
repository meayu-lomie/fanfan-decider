package com.meayu.fanfan.ui.common

import android.graphics.RuntimeShader
import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ColorMatrixColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.meayu.fanfan.domain.Copy
import com.meayu.fanfan.ui.theme.AppMotion
import com.meayu.fanfan.ui.theme.AppShape
import com.meayu.fanfan.ui.theme.LocalAppColors
import com.meayu.fanfan.ui.theme.LocalPageBackdrop
import com.meayu.fanfan.ui.theme.drawPageBackdrop

/**
 * 液态玻璃材质（docs/04 §7.3 是数值的唯一事实源）。
 *
 * 规则来自 liquid_glass_ui：玻璃只上功能层（底部导航、顶栏、对话框、菜单、提示条、控件），
 * 内容层卡片（FanfanCard）保持实色，文字不压在会动/会糊的背景上。
 *
 * 真模糊（RenderEffect）只有 Android 12+ 有，低版本走回退档：不模糊、底色不透明度抬高。
 * 页面背景是一整条竖向渐变 + 三团色斑，玻璃必须有东西可透才有意义 —— 所以底部导航与顶栏
 * 的源内容（[glassBackdropSource]）都铺到它们底下，滚动的卡片会从玻璃下透出来。
 *
 * 三档：L1 磨砂（导航/顶栏/按钮/图标钮）· L2 深玻璃（对话框/弹层/Sheet）· L3 折射
 * （每页 ≤2 个主角，Android 13+ 走 AGSL 位移着色器，仅弯边缘带、中央平直）。
 */
/** 当前页面底部被玻璃导航条占掉的高度；编辑页不显示导航条时为 0。 */
val LocalDockInset = compositionLocalOf { 0.dp }

/** 系统「移除动画」（Animator duration scale = 0）：玻璃动效直接落位。 */
val LocalReduceMotion = compositionLocalOf { false }

/** 系统「高对比度文字」/ 降低透明度：玻璃不再模糊，改用偏实回退档。 */
val LocalReduceTransparency = compositionLocalOf { false }

/** 玻璃动效曲线：cubic-bezier(0.32, 0.72, 0, 1)（skill 指定的默认玻璃曲线）。 */
private val GlassEase = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

/**
 * 背景源状态：源内容（[glassBackdropSource]）把自己的绘制录进 GraphicsLayer，
 * 玻璃面（[glass]）按两者的根坐标差平移后裁剪绘制。
 */
class GlassBackdrop {
    internal var sourceLayer: GraphicsLayer? = null
    internal var sourcePosition: Offset = Offset.Zero
    internal var effectPosition: Offset = Offset.Zero
}

@Composable
fun rememberGlassBackdrop(): GlassBackdrop = remember { GlassBackdrop() }

/**
 * 标记「这块内容要被后面的玻璃面透出来」。铺满内容区，不裁剪。
 * 录进层里的除了内容还有整页底色（[LocalPageBackdrop]）：玻璃要透出的是色斑+卡片，
 * 只录内容的话空白处磨砂不到色斑，玻璃会退化成一块纯色板。
 */
@Composable
fun Modifier.glassBackdropSource(state: GlassBackdrop): Modifier = this

/**
 * 玻璃面：模糊底 + 饱和增益 + 色调底 + 对角光泽 + 单向缘光，可选投影。
 * [backdrop] 为 null 时只画材质不模糊（对话框靠窗口级背景模糊，见 [GlassDialog]）；
 * [tintOverride] 用于带状态色的玻璃（选中、主操作）；[card] 为 true 时用卡片的 tint 与 alpha 档。
 * 1.2.0 起 tint 色取自主题（AppColors.floatTint / cardTint，即岁岁念 --bg-card-float / --bg-card）。
 */
@Composable
fun Modifier.glass(
    backdrop: GlassBackdrop? = null,
    shape: Shape = RectangleShape,
    tier: GlassTier = GlassTier.L1,
    shadowElevation: Dp = 0.dp,
    rim: GlassRim = GlassRim.FULL,
    tintOverride: Color? = null,
    card: Boolean = false,
): Modifier {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    val palette = LocalAppColors.current
    val reduceTransparency = LocalReduceTransparency.current
    val blurSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !reduceTransparency
    val blurRadius = when (tier) {
        GlassTier.L1 -> GlassTokens.L1_BLUR
        GlassTier.L2, GlassTier.L3 -> GlassTokens.L2_BLUR
    }
    val saturation = when (tier) {
        GlassTier.L1 -> GlassTokens.L1_SATURATION
        GlassTier.L2, GlassTier.L3 -> GlassTokens.L2_SATURATION
    }
    // 没有模糊源（弹层/菜单/回退）时必须走不透明回退档，否则底层文字会直接透出来
    val tintAlpha = if (card) cardTintAlpha(dark, backdrop != null && blurSupported)
    else glassTintAlpha(tier, dark, backdrop != null && blurSupported)
    val tint = (tintOverride ?: (if (card) palette.cardTint else palette.floatTint)).copy(alpha = tintAlpha)
    val rimBrush = glassRimBrush(dark)
    val sheenAlpha = if (dark) GlassTokens.SHEEN_DARK else GlassTokens.SHEEN_LIGHT
    val hairline = rimTopHairline(dark)

    var m = this
    if (shadowElevation > 0.dp) {
        m = m.shadow(elevation = shadowElevation, shape = shape, clip = false)
    }
    if (backdrop != null && blurSupported) {
        m = m.glassBackdrop(backdrop, shape, blurRadius, saturation, tier)
    }
    m = m
        .clip(shape)
        .drawWithContent {
            drawRect(color = tint)
            drawRect(
                brush = Brush.linearGradient(
                    0f to Color.White.copy(alpha = sheenAlpha),
                    0.42f to Color.Transparent,
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                ),
            )
            if (rim == GlassRim.BOTTOM) {
                val hairPx = 1.dp.toPx()
                drawRect(
                    brush = Brush.verticalGradient(listOf(hairline, Color.White.copy(alpha = hairline.alpha * 0.4f))),
                    topLeft = Offset(0f, size.height - hairPx),
                    size = Size(size.width, hairPx),
                )
            }
            drawContent()
        }
    return when (rim) {
        GlassRim.FULL -> m.border(BorderStroke(1.dp, rimBrush), shape)
        GlassRim.BOTTOM -> m
    }
}

@Composable
private fun Modifier.glassBackdrop(
    state: GlassBackdrop,
    shape: Shape,
    blurRadius: Dp,
    saturation: Float,
    tier: GlassTier,
): Modifier {
    val effectLayer = rememberGraphicsLayer()
    // RenderEffect 的模糊半径上限 150px（部分设备更低），超了会抛异常
    val blurPx = with(LocalDensity.current) { blurRadius.toPx() }.coerceIn(0.1f, 150f)
    val rimPx = with(LocalDensity.current) { GlassTokens.REFRACTION_RIM.toPx() }
    val colorFilter = remember(saturation) {
        ColorMatrixColorFilter(ColorMatrix().apply { setToSaturation(saturation) })
    }
    return this
        .onGloballyPositioned { state.effectPosition = it.positionInRoot() }
        .drawWithContent {
            val source = state.sourceLayer
            if (source != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val dx = state.sourcePosition.x - state.effectPosition.x
                val dy = state.sourcePosition.y - state.effectPosition.y
                effectLayer.colorFilter = colorFilter
                effectLayer.record {
                    translate(left = dx, top = dy) { drawLayer(source) }
                }
                val w = size.width
                val h = size.height
                // L3 折射：只在 Android 13+（RuntimeShader）启用，短边不够 3.5 倍带宽时带宽按短边缩放
                val refraction = if (tier == GlassTier.L3 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    buildRefractionEffect(w, h, rimPx, blurPx)
                } else {
                    null
                }
                effectLayer.renderEffect = refraction ?: BlurEffect(blurPx, blurPx, TileMode.Clamp)
                val outline = shape.createOutline(size, layoutDirection, this)
                val path = Path().apply { addOutline(outline) }
                clipPath(path) { drawLayer(effectLayer) }
            }
            drawContent()
        }
}

/**
 * L3 折射的 RenderEffect 链：内层模糊 → 外层 AGSL 位移着色器。
 * 着色器只弯边缘带（rim 宽、中央平直），按圆角矩形的 SDF 计算到边缘的距离；
 * 位移方向指向元素中心、越靠边越强、在 rim 内边界归零。
 * 不支持或构建失败返回 null，调用方退回 BlurEffect（不丢玻璃，只丢折射）。
 */
private var lastRefractionKey: String = ""
private var lastRefractionEffect: RenderEffect? = null

private fun buildRefractionEffect(width: Float, height: Float, rimPx: Float, blurPx: Float): RenderEffect? {
    if (width <= 0f || height <= 0f) return null
    // 同一尺寸只建一次：AGSL 编译和 RenderEffect 链构建都不便宜，每帧重建会拖垮滚动
    val key = "$width:$height:$rimPx:$blurPx"
    if (key == lastRefractionKey) return lastRefractionEffect
    return try {
        val shader = RuntimeShader(REFRACTION_AGSL)
        val shortSide = minOf(width, height)
        val rim = refractionRimPx(rimPx, shortSide).coerceAtLeast(1f)
        val radius = minOf(shortSide / 2f, rim * 1.6f)
        shader.setFloatUniform("size", width, height)
        shader.setFloatUniform("radius", radius)
        shader.setFloatUniform("rim", rim)
        val refract = android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "content")
        val blur = android.graphics.RenderEffect.createBlurEffect(blurPx, blurPx, android.graphics.Shader.TileMode.CLAMP)
        val effect = android.graphics.RenderEffect.createChainEffect(refract, blur).asComposeRenderEffect()
        lastRefractionKey = key
        lastRefractionEffect = effect
        effect
    } catch (_: Throwable) {
        // 个别设备 AGSL 编译失败：退回纯模糊，玻璃仍在，只是没有边缘弯折
        null
    }
}

private const val REFRACTION_AGSL = """
uniform shader content;
uniform float2 size;
uniform float radius;
uniform float rim;

half4 main(float2 coord) {
    float2 halfSize = size * 0.5;
    float2 p = coord - halfSize;
    float2 q = abs(p) - (halfSize - float2(radius));
    float d = length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - radius;
    float t = clamp(1.0 - (-d) / rim, 0.0, 1.0);
    float2 dir = p / max(length(p), 0.001);
    float2 samplePos = coord - dir * (t * t * rim * 0.35);
    return content.eval(samplePos);
}
"""

/** 菜单/下拉这类浮在独立窗口里、拿不到背景源的浮层：按回退档给偏实的不透明底。 */
@Composable
fun glassPopupTint(): Color = MaterialTheme.colorScheme.surfaceContainerHigh

@Composable
fun glassPopupRim(): Color {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return Color.White.copy(alpha = if (dark) 0.18f else 0.35f)
}

/** 统一轻反馈胶囊：跟随主题的浅色实底 + 1dp 描边 + 轻投影，主色撤销；不再是黑底。 */
@Composable
fun GlassSnackbar(snackbarData: SnackbarData) {
    val scheme = MaterialTheme.colorScheme
    Snackbar(
        snackbarData = snackbarData,
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .glass(shape = AppShape.Capsule, tier = GlassTier.L1, shadowElevation = 6.dp),
        shape = AppShape.Capsule,
        // 底由 glass 画（半透明 tint + 缘光），M3 容器色透明避免叠两层
        containerColor = Color.Transparent,
        contentColor = scheme.onSurface,
        actionColor = scheme.primary,
    )
}

/** 主操作玻璃按钮（悬浮）：主色容器调玻璃底，按压轻微缩小。 */
@Composable
fun GlassFab(
    text: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = AppShape.Capsule
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction)
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .height(50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(4.dp, shape, clip = false)
            .clip(shape)
            .background(scheme.primary)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        CompositionLocalProvider(LocalContentColor provides scheme.onPrimary) { icon() }
        Text(text, style = MaterialTheme.typography.labelLarge, color = scheme.onPrimary)
    }
}

/** 玻璃按钮色调：Primary 用主色容器（粉色玻璃 + 深色字）；Neutral 用中性玻璃底。 */
enum class GlassButtonStyle { Primary, Neutral }

/**
 * 玻璃胶囊按钮（替代 M3 Button / OutlinedButton 的玻璃版）。
 * - Primary：主色容器调玻璃底 + onPrimaryContainer 字（对比度 10.4），用于每屏唯一的主操作；
 * - Neutral：中性玻璃底 + onSurface 字，用于次要操作。
 * 支持 [backdrop] 做真模糊（按钮压在可滚内容上时传入）；不传则只画材质。
 */
@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: GlassButtonStyle = GlassButtonStyle.Primary,
    enabled: Boolean = true,
    backdrop: GlassBackdrop? = null,
    height: Dp = 50.dp,
    icon: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = AppShape.Capsule
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction, pressedScale = 0.97f)
    // 实色层级：Primary = 实心主色白字（唯一主 CTA）；Neutral = 白底 + 1dp 描边（次操作）。
    // 不再用 primaryContainer 当按钮底——浅粉底 + 投影在浅色页面上像禁用态。
    val container = when (style) {
        GlassButtonStyle.Primary -> scheme.primary
        GlassButtonStyle.Neutral -> Color.Transparent
    }
    val contentColor = when (style) {
        GlassButtonStyle.Primary -> scheme.onPrimary
        GlassButtonStyle.Neutral -> scheme.onSurface
    }
    val base = modifier
        .height(height)
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            alpha = if (enabled) 1f else 0.45f
        }
    Row(
        modifier = (if (style == GlassButtonStyle.Neutral) base.glass(
            backdrop = backdrop,
            shape = shape,
            tier = GlassTier.L1,
        ) else base.clip(shape).background(container))
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            if (icon != null) {
                icon()
                Spacer(Modifier.size(6.dp))
            }
            Text(text, style = MaterialTheme.typography.labelLarge, color = contentColor)
        }
    }
}

/** 滑块统一配色（主色轨道 + 16% 未激活轨 + 主色拇指），食物编辑与设置页共用。 */
@Composable
fun glassSliderColors() = androidx.compose.material3.SliderDefaults.colors(
    activeTrackColor = MaterialTheme.colorScheme.primary,
    inactiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
    thumbColor = MaterialTheme.colorScheme.primary,
    activeTickColor = MaterialTheme.colorScheme.primary,
    inactiveTickColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
)

/**
 * 玻璃输入框：M3 OutlinedTextField 的玻璃版封装。
 * 形状固定胶囊（AppFieldShape），容器透明、聚焦描边主色、未聚焦描边 outlineVariant，
 * 文字用 onSurface（对比度在页底色斑上 ≥ 10）。
 */
@Composable
fun GlassField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    val scheme = MaterialTheme.colorScheme
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        shape = if (singleLine) AppShape.Capsule else RoundedCornerShape(14.dp),
        label = label,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        singleLine = singleLine,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = scheme.primary,
            unfocusedBorderColor = scheme.outline,
            focusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
            unfocusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
            focusedTextColor = scheme.onSurface,
            unfocusedTextColor = scheme.onSurface,
            focusedLabelColor = scheme.primary,
            unfocusedLabelColor = scheme.onSurfaceVariant,
            focusedPlaceholderColor = scheme.onSurfaceVariant,
            unfocusedPlaceholderColor = scheme.onSurfaceVariant,
            focusedLeadingIconColor = scheme.onSurfaceVariant,
            unfocusedLeadingIconColor = scheme.onSurfaceVariant,
            focusedTrailingIconColor = scheme.onSurfaceVariant,
            unfocusedTrailingIconColor = scheme.onSurfaceVariant,
            cursorColor = scheme.primary,
        ),
    )
}

/**
 * L1 悬浮底部导航玻璃条：每项是图标 + 文字，选中态是实心主色药丸（图标反白）。
 * 玻璃条浮在内容上方，调用方负责让内容滚到它底下（[LocalDockInset] 给列表留避让）。
 */
@Composable
fun GlassDock(
    backdrop: GlassBackdrop,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val shape = AppShape.Capsule
    val scheme = MaterialTheme.colorScheme
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = GlassTokens.DOCK_VERTICAL_PADDING, bottom = GlassTokens.DOCK_VERTICAL_PADDING + navBottom),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(GlassTokens.DOCK_HEIGHT)
                .glass(
                    backdrop = backdrop,
                    shape = shape,
                    tier = GlassTier.L3,
                    shadowElevation = 8.dp,
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/**
 * 底部导航的一项（1.2.0 重做选中态，iOS 26 tab bar 语法）：
 * - 选中：图标套一个小主色胶囊（min 44dp 宽 × 28dp 高，icon 用 onPrimary），文字用 onSurface 并加重；
 * - 未选：无胶囊，图标与文字 onSurfaceVariant。
 * 之前是整块「图标 + 文字」都进主色胶囊，形状粗重、边界又和底栏容器同色，看起来像块砖。
 */
@Composable
fun RowScope.GlassDockItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    label: String,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction, pressedScale = 0.96f)
    val pillColor by animateColorAsState(
        targetValue = if (selected) scheme.primary else Color.Transparent,
        animationSpec = tween(if (LocalReduceMotion.current) 0 else AppMotion.QUICK_MS, easing = AppMotion.Standard),
        label = "dockPill",
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
        animationSpec = tween(if (LocalReduceMotion.current) 0 else AppMotion.QUICK_MS, easing = AppMotion.Standard),
        label = "dockIcon",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
        animationSpec = tween(if (LocalReduceMotion.current) 0 else AppMotion.QUICK_MS, easing = AppMotion.Standard),
        label = "dockInk",
    )
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .height(28.dp)
                .widthIn(min = 44.dp)
                .clip(AppShape.Capsule)
                .background(pillColor),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides iconTint) {
                Box(modifier = Modifier.size(20.dp), contentAlignment = Alignment.Center) { icon() }
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
        )
    }
}

/**
 * L1 通栏顶栏：玻璃底 + 透明 TopAppBar。调用方需要把内容铺到顶栏底下
 * （用 [glassBackdropSource] 录进同一个 [backdrop]），否则背后只有页面渐变。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassTopBar(
    title: String,
    onBack: () -> Unit,
    backdrop: GlassBackdrop,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .glass(backdrop = backdrop, tier = GlassTier.L1, rim = GlassRim.BOTTOM),
    ) {
        TopAppBar(
            title = { Text(title, style = MaterialTheme.typography.titleLarge) },
            navigationIcon = {
                GlassIconButton(onClick = onBack) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = Copy.BACK)
                }
            },
            actions = actions,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                scrolledContainerColor = Color.Transparent,
            ),
        )
    }
}

/**
 * 导航栏/行内的圆形玻璃图标按钮（iOS 26：返回/保存/删除各自一块圆形玻璃）。
 * 默认 40dp；行内小图标可传 [size] = 36dp。按压缩到 0.92。
 */
@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    tint: Color? = null,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction, pressedScale = 0.92f)
    // 外层留足 48dp 可点区域（无障碍最小触控靶心），内层圆形视觉尺寸仍由 size 控制。
    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .glass(backdrop = LocalGlassBackdrop.current, shape = AppShape.Capsule, tier = GlassTier.L1),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides (tint ?: MaterialTheme.colorScheme.onSurface)) { content() }
        }
    }
}

/** 弹层遮罩：压暗 + 淡入（系统移除动画时直接落位）。 */
@Composable
private fun GlassScrim(visible: Boolean, onDismiss: () -> Unit) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val reduceMotion = LocalReduceMotion.current
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else GlassTokens.MOTION_MS, easing = GlassEase),
        label = "glassScrim",
    )
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(scrimColor(dark).copy(alpha = scrimColor(dark).alpha * alpha))
            .clickable(interactionSource = interaction, indication = null, onClick = onDismiss),
    )
}

/**
 * L2 深玻璃对话框（替代 AlertDialog，参数形状保持一致）。
 * 背景模糊走窗口级 [android.view.Window.setBackgroundBlurRadius]（Android 12+ 且系统开启跨窗口模糊），
 * 不支持时退回 [glass] 的不透明底档，文字仍然可读。遮罩压暗 + 卡片淡入/放大 240ms。
 */
@Composable
fun GlassDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
) {
    val reduceMotion = LocalReduceMotion.current
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val progress by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else GlassTokens.MOTION_MS, easing = GlassEase),
        label = "glassDialogIn",
    )
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        DialogBackgroundBlur(GlassTokens.L2_BLUR)
        Box(Modifier.fillMaxSize()) {
            GlassScrim(visible = shown, onDismiss = onDismissRequest)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                val dlgScheme = MaterialTheme.colorScheme
                CompositionLocalProvider(LocalContentColor provides dlgScheme.onSurface) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = progress
                                val s = 0.94f + 0.06f * progress
                                scaleX = s
                                scaleY = s
                            }
                            .glass(
                                shape = RoundedCornerShape(AppShape.XL),
                                tier = GlassTier.L2,
                                shadowElevation = 16.dp,
                            )
                            .padding(horizontal = 24.dp, vertical = 24.dp),
                    ) {
                        ProvideTextStyle(MaterialTheme.typography.titleLarge) { title() }
                        Spacer(Modifier.height(12.dp))
                        ProvideTextStyle(MaterialTheme.typography.bodyMedium) { text() }
                        Spacer(Modifier.height(20.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (dismissButton != null) dismissButton()
                            confirmButton()
                        }
                    }
                }
            }
        }
    }
}

/**
 * L2 底部动作表（iOS 26 的 sheet/action sheet 从底部升起）：遮罩 + 底部玻璃面板。
 * 用于从行/卡片发起的确认（如删除一条历史记录）；[destructive] 为 true 时主操作按钮用错误色。
 */
@Composable
fun GlassSheet(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmLabel: String,
    onConfirm: () -> Unit,
    cancelLabel: String = Copy.CANCEL,
    destructive: Boolean = false,
) {
    val reduceMotion = LocalReduceMotion.current
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val progress by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else GlassTokens.MOTION_MS, easing = GlassEase),
        label = "glassSheetIn",
    )
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        DialogBackgroundBlur(GlassTokens.L2_BLUR)
        Box(Modifier.fillMaxSize()) {
            GlassScrim(visible = shown, onDismiss = onDismissRequest)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()),
                contentAlignment = Alignment.BottomCenter,
            ) {
                CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = progress
                                translationY = (1f - progress) * 40.dp.toPx()
                            }
                            .glass(
                                shape = RoundedCornerShape(AppShape.XL),
                                tier = GlassTier.L2,
                                shadowElevation = 16.dp,
                            )
                            .padding(horizontal = 22.dp, vertical = 22.dp),
                    ) {
                        ProvideTextStyle(MaterialTheme.typography.titleLarge) { title() }
                        Spacer(Modifier.height(10.dp))
                        ProvideTextStyle(MaterialTheme.typography.bodyMedium) { text() }
                        Spacer(Modifier.height(18.dp))
                        val scheme = MaterialTheme.colorScheme
                        val confirmTint = if (destructive) scheme.error else scheme.primary
                        val confirmInk = if (destructive) scheme.onError else scheme.onPrimary
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SheetAction(
                                label = confirmLabel,
                                tint = confirmTint,
                                ink = confirmInk,
                                onClick = onConfirm,
                            )
                            SheetAction(
                                label = cancelLabel,
                                tint = scheme.surfaceContainerHigh,
                                ink = scheme.onSurface,
                                outline = scheme.outlineVariant,
                                onClick = onDismissRequest,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetAction(
    label: String,
    tint: Color,
    ink: Color,
    onClick: () -> Unit,
    outline: Color = Color.Transparent,
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(AppShape.Capsule)
            .background(tint)
            .border(1.dp, outline, AppShape.Capsule)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = ink)
    }
}

/**
 * 滚动边缘渐隐（iOS 26 用渐隐替代硬分割线）：在可滚容器顶部叠一条从页底色到透明的渐变。
 * 只在内容可滚时可见（调用方传 enabled = 列表已滚过一段），避免顶部空着也糊一层。
 */
@Composable
fun Modifier.scrollEdgeFade(enabled: Boolean, height: Dp = GlassTokens.SCROLL_EDGE_FADE): Modifier {
    val backdrop = LocalPageBackdrop.current
    if (!enabled || backdrop == null) return this
    val top = backdrop.top
    return this.drawWithContent {
        drawContent()
        val h = height.toPx()
        drawRect(
            brush = Brush.verticalGradient(
                0f to top.copy(alpha = 0.92f),
                1f to top.copy(alpha = 0f),
                startY = 0f,
                endY = h,
            ),
            topLeft = Offset.Zero,
            size = Size(size.width, h),
        )
    }
}

@Composable
private fun DialogBackgroundBlur(radius: Dp) {
    val view = LocalView.current
    val reduceTransparency = LocalReduceTransparency.current
    val px = with(LocalDensity.current) { radius.roundToPx() }.coerceIn(1, 150)
    SideEffect {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || reduceTransparency) return@SideEffect
        val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
        val wm = view.context.getSystemService(WindowManager::class.java) ?: return@SideEffect
        if (wm.isCrossWindowBlurEnabled) {
            window.setBackgroundBlurRadius(px)
        }
    }
}
