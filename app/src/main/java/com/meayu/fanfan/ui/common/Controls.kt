package com.meayu.fanfan.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.meayu.fanfan.domain.Copy
import com.meayu.fanfan.ui.theme.AppMotion
import com.meayu.fanfan.ui.theme.AppShape
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.draw.shadow
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import com.meayu.fanfan.ui.theme.ThemeColor
import com.meayu.fanfan.ui.theme.LocalResolvedTheme
import com.meayu.fanfan.R
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.annotation.DrawableRes
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 自绘滑块（1.1.0 替换 M3 Slider）：
 * M3 默认拇指是一根贴边细竖线，满值时看起来像坏掉的进度条，刻度点也像断点。
 * 这里：8dp 圆角轨道 + 22dp 圆形拇指（白心 + 2dp 主色环）+ 可选刻度点，点击/横向拖动都能改值。
 */
@Composable
fun FanfanSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
    var widthPx by remember { mutableStateOf(1) }
    var dragging by remember { mutableStateOf(false) }
    val thumbInsetPx = with(androidx.compose.ui.platform.LocalDensity.current) { 12.dp.toPx() }
    val reduced = LocalReduceMotion.current

    fun snap(raw: Float): Float {
        val f = raw.coerceIn(0f, 1f)
        val segments = steps + 1
        val snapped = if (steps > 0) kotlin.math.round(f * segments) / segments else f
        return valueRange.start + snapped * span
    }

    fun xToValue(x: Float): Float {
        val usable = (widthPx - thumbInsetPx * 2).coerceAtLeast(1f)
        return snap((x - thumbInsetPx) / usable)
    }

    val targetFraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    // 点按跳转时轨道与拇指平滑滑到新档，不瞬移；拖动时直接跟手（tween 120ms 足够短）。
    val fraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = if (reduced) 0 else 120, easing = AppMotion.Standard),
        label = "sliderFraction",
    )
    val thumbScale by animateFloatAsState(
        targetValue = if (dragging && !reduced) 1.18f else 1f,
        animationSpec = tween(durationMillis = if (reduced) 0 else 120, easing = AppMotion.Standard),
        label = "sliderThumb",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .onSizeChanged { widthPx = it.width }
            .pointerInput(valueRange, steps, enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset -> onValueChange(xToValue(offset.x)) }
            }
            .pointerInput(valueRange, steps, enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                ) { change, _ ->
                    change.consume()
                    onValueChange(xToValue(change.position.x))
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val thumbR = 11.dp.toPx() * thumbScale
            val start = 11.dp.toPx()
            val end = size.width - 11.dp.toPx()
            val usable = (end - start).coerceAtLeast(1f)
            val cy = size.height / 2f
            val trackH = 8.dp.toPx()
            val thumbX = start + usable * fraction

            drawRoundRect(
                color = scheme.outlineVariant,
                topLeft = Offset(start, cy - trackH / 2f),
                size = Size(usable, trackH),
                cornerRadius = CornerRadius(trackH / 2f),
            )
            drawRoundRect(
                color = if (enabled) scheme.primary else scheme.outline,
                topLeft = Offset(start, cy - trackH / 2f),
                size = Size(usable * fraction, trackH),
                cornerRadius = CornerRadius(trackH / 2f),
            )
            if (steps > 0) {
                val segments = steps + 1
                for (i in 1..steps) {
                    val x = start + usable * (i.toFloat() / segments)
                    drawCircle(
                        color = if (x <= thumbX) scheme.onPrimary else scheme.outline,
                        radius = 1.6.dp.toPx(),
                        center = Offset(x, cy),
                    )
                }
            }
            drawCircle(color = scheme.surface, radius = thumbR, center = Offset(thumbX, cy))
            drawCircle(
                color = if (enabled) scheme.primary else scheme.outline,
                radius = thumbR - 1.dp.toPx(),
                center = Offset(thumbX, cy),
                style = Stroke(width = 2.dp.toPx()),
            )
        }
    }
}

/** 开关统一配色：开 = 主色轨 + 白点；关 = 浅底轨 + 可见描边（不再像禁用）。
 *  滑块固定白色：朝露/晚霞的 onPrimary 是深字（岁岁念 --btn-text 口径），拿它当滑块会在主色轨上看不见。 */
@Composable
fun fanfanSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = Color.White,
    checkedTrackColor = MaterialTheme.colorScheme.primary,
    checkedBorderColor = MaterialTheme.colorScheme.primary,
    uncheckedThumbColor = MaterialTheme.colorScheme.surface,
    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
    uncheckedBorderColor = MaterialTheme.colorScheme.outline,
)

/** 页面标题：主标题（展示字）+ 可选副标题，各页顶部统一入口。 */
@Composable
fun PageHeader(title: String, subtitle: String? = null, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (subtitle != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** 分区小标题（替代 12sp 带字距的 eyebrow，更紧凑清晰）。 */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}
/**
 * 漩涡纹小徽记（味签品牌元素）：两圈旋涡 + 底部印点。图标 v2 与首页插画共用这一个形状。
 */
@Composable
fun SwirlMark(modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.primary) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h * 0.44f
        val stroke = Stroke(width = (w * 0.085f).coerceAtLeast(1.5f), cap = StrokeCap.Round)
        drawArc(
            color = tint, startAngle = -90f, sweepAngle = 270f, useCenter = false,
            topLeft = Offset(cx - w * 0.34f, cy - w * 0.34f),
            size = Size(w * 0.68f, w * 0.68f), style = stroke,
        )
        drawArc(
            color = tint, startAngle = 180f, sweepAngle = 250f, useCenter = false,
            topLeft = Offset(cx - w * 0.18f, cy - w * 0.18f),
            size = Size(w * 0.36f, w * 0.36f), style = stroke,
        )
        drawCircle(color = tint, radius = w * 0.065f, center = Offset(cx, cy))
        drawCircle(color = tint, radius = w * 0.07f, center = Offset(cx, h * 0.9f))
    }
}

/** 按当前主题选主视觉插画（四套主题各一张，res/drawable-nodpi/hero_cup_*）。 */
@DrawableRes
private fun cupHeroRes(theme: ThemeColor): Int = when (theme) {
    ThemeColor.TIANQING -> R.drawable.hero_cup_tianqing
    ThemeColor.WANXIA -> R.drawable.hero_cup_wanxia
    ThemeColor.XINGYE -> R.drawable.hero_cup_xingye
    else -> R.drawable.hero_cup_zhaolu
}

/** 按当前主题选空态插画（四套主题各一张，res/drawable-nodpi/hero_stick_*）。 */
@DrawableRes
private fun stickHeroRes(theme: ThemeColor): Int = when (theme) {
    ThemeColor.TIANQING -> R.drawable.hero_stick_tianqing
    ThemeColor.WANXIA -> R.drawable.hero_stick_wanxia
    ThemeColor.XINGYE -> R.drawable.hero_stick_xingye
    else -> R.drawable.hero_stick_zhaolu
}

/**
 * 味签主视觉 C1「签筒抽起」：梯形签筒 + 五支签，中间一支抽起发光。
 * 2026-12-28 定稿：改用生图位图（drawable-nodpi/hero_cup_*），按当前主题选图
 *（AUTO 已在 FanfanTheme 里解析成具体主题，所以这里拿到的都是四套之一）。
 * 用在首页未抽时的空白区；compact 时缩小到约 60%。
 */
@Composable
fun SignBarsHero(modifier: Modifier = Modifier, compact: Boolean = false) {
    val theme = LocalResolvedTheme.current
    val size = if (compact) 112.dp else 196.dp
    Image(
        painter = painterResource(id = cupHeroRes(theme)),
        contentDescription = null,
        modifier = modifier.size(size),
    )
}

/**
 * 味签小尺寸主视觉 C2「单支斜签绕光带」：一支斜签 + 一圈香气光带。
 * 2026-12-28 定稿：生图位图（drawable-nodpi/hero_stick_*），按当前主题选图。
 * 用在空态与小尺寸位置（食物库 / 历史 / 小厨房空态、首页空菜单卡、评价卡收尾）。
 */
@Composable
fun SingleStickHero(modifier: Modifier = Modifier, compact: Boolean = false) {
    val theme = LocalResolvedTheme.current
    val size = if (compact) 84.dp else 118.dp
    Image(
        painter = painterResource(id = stickHeroRes(theme)),
        contentDescription = null,
        modifier = modifier.size(size),
    )
}

/**
 * 小厨房空态插画：餐盖 + 蒸汽 + 底盘，纯代码绘制，颜色取自 colorScheme 自适应明暗。
 * 与首页的「三支签」区分开，让空态一眼能读出「厨房」而不是复用抽签符号。
 */
@Composable
fun KitchenEmptyHero(modifier: Modifier = Modifier, compact: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    val fill = if (dark) lerp(scheme.primary, scheme.background, 0.55f) else scheme.primaryContainer
    val steam = scheme.secondary
    val w = if (compact) 104.dp else 132.dp
    val h = if (compact) 96.dp else 120.dp
    Canvas(modifier.size(w, h)) {
        val cx = size.width / 2f
        val r = size.width * 0.34f
        val domeBaseY = size.height * 0.72f
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        // 三道蒸汽
        listOf(-0.34f, 0f, 0.34f).forEachIndexed { i, dx ->
            val x = cx + r * dx
            val topY = size.height * (0.10f + (i % 2) * 0.05f)
            drawLine(
                color = steam,
                start = Offset(x, topY),
                end = Offset(x + 3.dp.toPx(), domeBaseY - r - 10.dp.toPx()),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
        // 半圆餐盖
        val domeTopLeft = Offset(cx - r, domeBaseY - r)
        val domeSize = Size(r * 2f, r * 2f)
        drawArc(fill, 180f, 180f, useCenter = true, topLeft = domeTopLeft, size = domeSize)
        drawArc(scheme.primary, 180f, 180f, useCenter = false, topLeft = domeTopLeft, size = domeSize, style = stroke)
        // 顶钮
        val knob = Offset(cx, domeBaseY - r - 4.dp.toPx())
        drawCircle(fill, 5.dp.toPx(), knob)
        drawCircle(scheme.primary, 5.dp.toPx(), knob, style = stroke)
        // 底盘
        val plateW = size.width * 0.84f
        val plateH = 8.dp.toPx()
        val plateTopLeft = Offset(cx - plateW / 2f, domeBaseY)
        drawRoundRect(fill, plateTopLeft, Size(plateW, plateH), CornerRadius(plateH / 2f))
        drawRoundRect(scheme.primary, plateTopLeft, Size(plateW, plateH), CornerRadius(plateH / 2f), style = stroke)
    }
}

/** 抽签等待动效：签条轻晃 + 原地漩涡转动（~600ms，可跳过；减少动态时静止）。 */
@Composable
fun SignShuffleHero(modifier: Modifier = Modifier) {
    val reduce = LocalReduceMotion.current
    val scheme = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "shuffle")
    val wobble by transition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 170, easing = LinearEasing), RepeatMode.Reverse),
        label = "wobble",
    )
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 700, easing = LinearEasing)),
        label = "spin",
    )
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
            SignBarsHero(
                compact = true,
                modifier = Modifier.graphicsLayer { rotationZ = if (reduce) 0f else wobble },
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(Copy.SHUFFLE_HINT, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        Text(Copy.SHUFFLE_SKIP, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** 滑块数值徽标：跟在标题右侧，手指滑动时数值不遮挡。 */
@Composable
fun SliderValueBadge(text: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = AppShape.Capsule,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

/** 按压轻微缩放：所有胶囊控件共用，减少动态时直接落位。 */
@Composable
fun pressScale(interaction: androidx.compose.foundation.interaction.MutableInteractionSource, pressedScale: Float = 0.96f): Float {
    val pressed by interaction.collectIsPressedAsState()
    val reduceMotion = LocalReduceMotion.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) pressedScale else 1f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else AppMotion.PRESS_MS, easing = AppMotion.Standard),
        label = "pressScale",
    )
    return scale
}

/** 带撤销的提示条：固定 3.5 秒（原来 5 秒太黏），返回 ActionPerformed 表示用户点了撤销。 */
suspend fun SnackbarHostState.showUndoSnackbar(
    message: String,
    actionLabel: String,
    timeoutMs: Long = AppMotion.UNDO_MS,
): SnackbarResult? = showFeedbackSnackbar(message, actionLabel, timeoutMs)

/**
 * 轻反馈胶囊：不带操作时 2.2 秒自动消失、带撤销时 3.5 秒。
 * ShowSnackbar 默认 Short 是 4 秒、带 action 还会变成 Indefinite，对「已记下」这类轻反馈都太长。
 */
suspend fun SnackbarHostState.showFeedbackSnackbar(
    message: String,
    actionLabel: String? = null,
    timeoutMs: Long = if (actionLabel == null) AppMotion.FEEDBACK_MS else AppMotion.UNDO_MS,
): SnackbarResult? {
    val result = withTimeoutOrNull(timeoutMs) {
        showSnackbar(message = message, actionLabel = actionLabel, duration = SnackbarDuration.Indefinite)
    }
    if (result == null && currentSnackbarData?.visuals?.message == message) {
        currentSnackbarData?.dismiss()
    }
    return result ?: SnackbarResult.Dismissed
}
