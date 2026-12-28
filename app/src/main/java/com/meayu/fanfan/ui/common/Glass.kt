package com.meayu.fanfan.ui.common

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.meayu.fanfan.domain.Copy
import com.meayu.fanfan.ui.theme.AppMotion
import com.meayu.fanfan.ui.theme.AppShape
import com.meayu.fanfan.ui.theme.LocalAppColors
import com.meayu.fanfan.ui.theme.LocalPageBackdrop

/**
 * 奶油纸贴纸材质（1.3.0 起取代液态玻璃；数值见 docs/04 §7.3 与 GlassTokens.kt）。
 *
 * 公开组件签名保持不动（Screen 调用方零改动或极少改动），内部渲染从
 * 「模糊 + 缘光 + 对角光泽 + L3 折射」换成「实色纸面 + 柔棕细描边 + 贴纸白边 + 柔棕轻投影」。
 * 不再做任何 RenderEffect 模糊、AGSL 折射、窗口级背景模糊或低版本回退分支。
 */
val LocalDockInset = compositionLocalOf { 0.dp }

/** 系统「移除动画」（Animator duration scale = 0）：动效直接落位。 */
val LocalReduceMotion = compositionLocalOf { false }

private val PaperEase = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

/**
 * 保留类型的兼容占位（纸面材质不再需要背景采样层）。调用方签名不变，内部为空实现。
 */
class GlassBackdrop

@Composable
fun rememberGlassBackdrop(): GlassBackdrop = remember { GlassBackdrop() }

@Composable
fun Modifier.glassBackdropSource(state: GlassBackdrop): Modifier = this

/**
 * 纸面贴纸 Modifier（签名与 1.2.0 一致）：
 * - 底：不透明实色纸面（card → palette.cardTint，其余 → palette.floatTint；tintOverride 也只取色，alpha 固定为 1）；
 * - 边：外圈 1dp 柔棕细线 + 内侧 2.5dp 贴纸白边（rim = BOTTOM 时只画底边 1dp 柔棕线，不画四边白框）；
 * - 影：shadowElevation > 0 或 card == true 时，用主题柔棕 shadowTint 画轻投影。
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
    val fill = paperFillColor(card = card, cardTint = palette.cardTint, floatTint = palette.floatTint, tintOverride = tintOverride)
    val borderColor = palette.outline.copy(alpha = if (dark) 0.70f else 0.55f)
    val stickerColor = stickerRimColor(dark = dark, darkRim = palette.stickerBorder)
    val effectiveShadow = when {
        shadowElevation > 0.dp -> shadowElevation
        card -> GlassTokens.CARD_SHADOW
        else -> 0.dp
    }
    val density = LocalDensity.current
    val borderPx = with(density) { GlassTokens.BORDER_WIDTH.toPx() }
    val stickerPx = with(density) { GlassTokens.STICKER_BORDER_WIDTH.toPx() }

    var m = this
    if (effectiveShadow > 0.dp) {
        m = m.shadow(
            elevation = effectiveShadow,
            shape = shape,
            clip = false,
            ambientColor = palette.shadowTint,
            spotColor = palette.shadowTint,
        )
    }
    return m
        .clip(shape)
        .drawWithContent {
            drawRect(color = fill)
            drawContent()
            when (rim) {
                GlassRim.FULL -> {
                    // 外圈 1dp 柔棕细线画在原轮廓上；内圈贴纸白边在 inset 后的轮廓上按真实 Shape 描边
                    drawBorderShape(shape.createOutline(size, layoutDirection, this), borderColor, borderPx)
                    if (size.width > (borderPx + stickerPx) * 6 && size.height > (borderPx + stickerPx) * 6) {
                        val innerInset = borderPx + stickerPx / 2f
                        inset(
                            left = innerInset, top = innerInset, right = innerInset, bottom = innerInset,
                        ) {
                            drawBorderShape(shape.createOutline(size, layoutDirection, this), stickerColor, stickerPx)
                        }
                    }
                }
                GlassRim.BOTTOM -> {
                    drawRect(
                        color = borderColor,
                        topLeft = Offset(0f, size.height - borderPx),
                        size = Size(size.width, borderPx),
                    )
                }
            }
        }
}

/** 按 Shape 画一圈指定宽度与颜色的描边（支持胶囊与圆角矩形）。 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBorderShape(
    outline: androidx.compose.ui.graphics.Outline,
    color: Color,
    widthPx: Float,
) {
    when (outline) {
        is androidx.compose.ui.graphics.Outline.Rectangle -> drawRect(
            color = color,
            topLeft = outline.rect.topLeft,
            size = outline.rect.size,
            style = Stroke(width = widthPx),
        )
        is androidx.compose.ui.graphics.Outline.Rounded -> drawRoundRect(
            color = color,
            topLeft = Offset(outline.roundRect.left, outline.roundRect.top),
            size = Size(outline.roundRect.width, outline.roundRect.height),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(outline.roundRect.topLeftCornerRadius.x, outline.roundRect.topLeftCornerRadius.y),
            style = Stroke(width = widthPx),
        )
        is androidx.compose.ui.graphics.Outline.Generic -> drawPath(outline.path, color = color, style = Stroke(width = widthPx))
    }
}

/** 下拉菜单/弹出层底色：实色纸面浮层色。 */
@Composable
fun glassPopupTint(): Color = LocalAppColors.current.floatTint

@Composable
fun glassPopupRim(): Color {
    val palette = LocalAppColors.current
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return palette.outline.copy(alpha = if (dark) 0.70f else 0.55f)
}

/** 轻反馈提示条：奶油纸实底胶囊 + 柔棕描边 + 柔棕轻投影，主色撤销。 */
@Composable
fun GlassSnackbar(snackbarData: SnackbarData) {
    val scheme = MaterialTheme.colorScheme
    Snackbar(
        snackbarData = snackbarData,
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .glass(shape = AppShape.Capsule, tier = GlassTier.L1, shadowElevation = GlassTokens.FLOAT_SHADOW),
        shape = AppShape.Capsule,
        containerColor = Color.Transparent,
        contentColor = scheme.onSurface,
        actionColor = scheme.primary,
    )
}

/** 主操作按钮：实心主色胶囊 + 柔棕轻投影。 */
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
    val shadowTint = LocalAppColors.current.shadowTint
    Row(
        modifier = modifier
            .height(50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(3.dp, shape, clip = false, ambientColor = shadowTint, spotColor = shadowTint)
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

enum class GlassButtonStyle { Primary, Neutral }

/**
 * 纸面贴纸按钮：
 * - Primary：实心草莓粉（暗色为软粉提亮）+ onPrimary 字 + 2dp 柔棕轻投影；
 * - Neutral：实色奶油纸底 + 柔棕细描边 + 贴纸白边 + onSurface 字。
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
    val shadowTint = LocalAppColors.current.shadowTint
    val shape = AppShape.Capsule
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction, pressedScale = 0.97f)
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
        modifier = (if (style == GlassButtonStyle.Neutral) {
            base.glass(
                backdrop = backdrop,
                shape = shape,
                tier = GlassTier.L1,
                shadowElevation = GlassTokens.BUTTON_SHADOW,
            )
        } else {
            base.shadow(GlassTokens.BUTTON_SHADOW, shape, clip = false, ambientColor = shadowTint, spotColor = shadowTint)
                .clip(shape)
                .background(container)
        })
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

/** 滑块统一配色（保留签名，当前项目自绘 FanfanSlider 不调用）。 */
@Composable
fun glassSliderColors() = androidx.compose.material3.SliderDefaults.colors(
    activeTrackColor = MaterialTheme.colorScheme.primary,
    inactiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
    thumbColor = MaterialTheme.colorScheme.primary,
    activeTickColor = MaterialTheme.colorScheme.primary,
    inactiveTickColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
)

/** 纸面输入框：实色纸面底 + 柔棕未聚焦描边 / 主色聚焦描边。 */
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
    val paperFill = LocalAppColors.current.floatTint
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
            focusedContainerColor = paperFill,
            unfocusedContainerColor = paperFill,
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

/** 奶油实色悬浮底栏（纸面条，不再模糊或折射）。 */
@Composable
fun GlassDock(
    backdrop: GlassBackdrop,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val shape = AppShape.Capsule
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
                    tier = GlassTier.L1,
                    shadowElevation = GlassTokens.DOCK_SHADOW,
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/** 底部导航项：选中给图标套 primary 实色小胶囊（icon onPrimary）+ 文字 onSurface 加重。 */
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

/** 通栏纸面顶栏：实色纸面 + 底部 1dp 柔棕细线。 */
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

/** 圆形纸面贴纸图标按钮：默认 40dp，外层 48dp 触控靶心。 */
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

/** 弹层遮罩：暖可可压暗 + 淡入（系统移除动画时直接落位），无窗口模糊。 */
@Composable
private fun GlassScrim(visible: Boolean, onDismiss: () -> Unit) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val reduceMotion = LocalReduceMotion.current
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else GlassTokens.MOTION_MS, easing = PaperEase),
        label = "paperScrim",
    )
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(scrimColor(dark).copy(alpha = scrimColor(dark).alpha * alpha))
            .clickable(interactionSource = interaction, indication = null, onClick = onDismiss),
    )
}

/** 纸面贴纸对话框（签名与 GlassDialog 一致，内部实色纸面，不做窗口模糊）。 */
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
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else GlassTokens.MOTION_MS, easing = PaperEase),
        label = "paperDialogIn",
    )
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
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
                                shadowElevation = GlassTokens.DIALOG_SHADOW,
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

/** 纸面底部弹层（签名不变，实色纸面 + 柔棕描边 + 暖可可遮罩）。 */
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
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else GlassTokens.MOTION_MS, easing = PaperEase),
        label = "paperSheetIn",
    )
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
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
                                shadowElevation = GlassTokens.DIALOG_SHADOW,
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

/** 滚动边缘渐隐：从纸面顶端色渐隐到透明，不用模糊。 */
@Composable
fun Modifier.scrollEdgeFade(enabled: Boolean, height: Dp = GlassTokens.SCROLL_EDGE_FADE): Modifier {
    val backdrop = LocalPageBackdrop.current
    if (!enabled || backdrop == null) return this
    val top = backdrop.top
    return this.drawWithContent {
        drawContent()
        val h = height.toPx()
        drawRect(
            brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                0f to top.copy(alpha = 0.96f),
                1f to top.copy(alpha = 0f),
                startY = 0f,
                endY = h,
            ),
            topLeft = Offset.Zero,
            size = Size(size.width, h),
        )
    }
}
