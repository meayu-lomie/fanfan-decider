package com.meayu.fanfan.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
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
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.draw.shadow
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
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
    val thumbInsetPx = with(androidx.compose.ui.platform.LocalDensity.current) { 12.dp.toPx() }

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

    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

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
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onValueChange(xToValue(change.position.x))
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val thumbR = 11.dp.toPx()
            val start = thumbR
            val end = size.width - thumbR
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

/** 开关统一配色：开 = 主色轨 + 白点；关 = 浅底轨 + 可见描边（不再像禁用）。 */
@Composable
fun fanfanSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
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
            style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = (-0.3).sp),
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
/** 漩涡纹小徽记（味签品牌元素）：两圈旋涡 + 底部印点。 */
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

/** 单支签条（玻璃质感：渐变底 + 描边 + 顶部高光）。1.1.1：加深描边与填充，深浅成对。 */
@Composable
private fun SignBar(
    modifier: Modifier = Modifier,
    raised: Boolean = false,
    filled: Boolean = true,
    swirl: Boolean = false,
    swirlSize: Dp = 34.dp,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    val shape = RoundedCornerShape(percent = 50)
    val top = when {
        raised && dark -> Color(0xFF5C3542)
        raised -> Color(0xFFFFFCFA)
        dark -> Color(0xFF4B2C37)
        else -> Color(0xFFFCE0E9)
    }
    val bottom = when {
        raised && dark -> Color(0xFF422632)
        raised -> Color(0xFFF2BDCF)
        dark -> Color(0xFF3B222D)
        else -> Color(0xFFEBAFC3)
    }
    val borderColor = when {
        raised -> scheme.primary
        dark -> Color(0xFF9A6473)
        else -> Color(0xFFC37F96)
    }
    Box(
        modifier = modifier
            .then(if (raised) Modifier.shadow(6.dp, shape, clip = false) else Modifier)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(top, bottom)))
            .border(if (raised) 2.dp else 1.5.dp, borderColor, shape),
        contentAlignment = Alignment.Center,
    ) {
        // 顶部一道玻璃高光
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = 6.dp)
                .fillMaxWidth(0.45f)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color.White.copy(alpha = if (dark) 0.24f else 0.8f)),
        )
        if (swirl && filled) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(14.dp))
                SwirlMark(Modifier.size(swirlSize), tint = if (dark) scheme.primary else Color(0xFF8E3A55))
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (dark) scheme.primary else Color(0xFF8E3A55)),
                )
            }
        }
    }
}

/**
 * 味签主视觉：三支玻璃签条（中间一支抽起，带漩涡纹 + 印点）。
 * 用在首页未抽时的空白区、以及空状态插画；纯代码绘制，不走图片资源。
 */
@Composable
fun SignBarsHero(modifier: Modifier = Modifier, compact: Boolean = false) {
    val barW = if (compact) 46.dp else 62.dp
    val barH = if (compact) 112.dp else 156.dp
    Box(
        modifier = modifier.size(width = barW * 2.5f, height = barH * 1.22f),
        contentAlignment = Alignment.Center,
    ) {
        SignBar(
            modifier = Modifier
                .size(width = barW * 0.82f, height = barH * 0.78f)
                .align(Alignment.BottomCenter)
                .offset(x = -barW * 0.82f, y = (-2).dp)
                .graphicsLayer {
                    rotationZ = -13f
                    alpha = 0.92f
                },
            filled = false,
        )
        SignBar(
            modifier = Modifier
                .size(width = barW * 0.82f, height = barH * 0.78f)
                .align(Alignment.BottomCenter)
                .offset(x = barW * 0.82f, y = (-2).dp)
                .graphicsLayer {
                    rotationZ = 13f
                    alpha = 0.92f
                },
            filled = false,
        )
        SignBar(
            modifier = Modifier
                .size(width = barW, height = barH)
                .align(Alignment.Center)
                .offset(y = (-barH * 0.08f)),
            raised = true,
            swirl = true,
            swirlSize = if (compact) 26.dp else 36.dp,
        )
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
            SwirlMark(
                modifier = Modifier
                    .size(28.dp)
                    .offset(y = (-8).dp)
                    .graphicsLayer { rotationZ = if (reduce) 0f else spin },
                tint = if (scheme.background.luminance() < 0.5f) scheme.primary else Color(0xFF8E3A55),
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(Copy.SHUFFLE_HINT, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        Text(Copy.SHUFFLE_SKIP, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** 带撤销的提示条：固定 5 秒（Indefinite + 超时 dismiss），返回 ActionPerformed 表示用户点了撤销。 */
suspend fun SnackbarHostState.showUndoSnackbar(
    message: String,
    actionLabel: String,
    timeoutMs: Long = 5000L,
): SnackbarResult? {
    val result = withTimeoutOrNull(timeoutMs) {
        showSnackbar(message = message, actionLabel = actionLabel, duration = SnackbarDuration.Indefinite)
    }
    if (result == null) currentSnackbarData?.dismiss()
    return result
}
