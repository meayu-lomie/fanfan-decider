package com.meayu.fanfan.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.Role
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
import androidx.compose.ui.graphics.drawscope.rotate
import com.meayu.fanfan.ui.theme.LocalAppColors
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 票根刻度尺（1.3.3 替换原细长滑杆）：牛皮纸条底 + 朱红已选段 + 每 3 格撕票竖刻度 +
 * 主色邮戳拇指（纸色小点），点击/横向拖动都能改值，落在邮票文具手账的语汇里。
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
    val paper = journalPaper(journalDark())
    val edge = journalEdge(journalDark())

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
            val thumbR = 12.dp.toPx() * thumbScale
            val start = 12.dp.toPx()
            val end = size.width - 12.dp.toPx()
            val usable = (end - start).coerceAtLeast(1f)
            val cy = size.height / 2f
            val trackH = 6.dp.toPx()
            val thumbX = start + usable * fraction
            // 票根刻度尺：牛皮纸条底 + 柔棕描边 + 朱红已选段
            drawRect(
                color = paper,
                topLeft = Offset(start, cy - trackH / 2f - 1.dp.toPx()),
                size = Size(usable, trackH + 2.dp.toPx()),
            )
            drawRect(
                color = edge,
                topLeft = Offset(start, cy - trackH / 2f - 1.dp.toPx()),
                size = Size(usable, 1.dp.toPx()),
            )
            drawRect(
                color = edge,
                topLeft = Offset(start, cy + trackH / 2f),
                size = Size(usable, 1.dp.toPx()),
            )
            drawRect(
                color = if (enabled) scheme.primary else scheme.outline,
                topLeft = Offset(start, cy - trackH / 2f),
                size = Size(usable * fraction, trackH),
            )
            // 每 3 天一道撕票竖刻度（steps=13 即 0..14 天）
            if (steps > 0) {
                val segments = steps + 1
                for (i in 1..steps) {
                    if (i % 3 != 0) continue
                    val x = start + usable * (i.toFloat() / segments)
                    drawLine(
                        color = if (x <= thumbX) scheme.onPrimary.copy(alpha = 0.75f) else edge,
                        start = Offset(x, cy - 5.dp.toPx()),
                        end = Offset(x, cy + 5.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
            }
            // 邮戳拇指：朱红实心圆 + 纸色小点 + 柔棕外圈
            drawCircle(color = edge, radius = thumbR + 1.dp.toPx(), center = Offset(thumbX, cy))
            drawCircle(color = if (enabled) scheme.primary else scheme.outline, radius = thumbR, center = Offset(thumbX, cy))
            drawCircle(color = paper, radius = 3.dp.toPx(), center = Offset(thumbX, cy))
        }
    }
}

/**
 * 邮票文具手账开关（1.3.3 替换 M3 胶囊 Switch）：
 * 2dp 纸角方票轨 + 2dp 方形纸票拇指；开 = 朱红票底 + 纸色小戳，关 = 纸底 + 柔棕描边。
 * 触控靶心 ≥44dp，右侧文字用「开 / 关」直接可读，不靠颜色猜状态。
 */
@Composable
fun FanfanSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = journalDark()
    val paper = journalPaper(dark)
    val edge = journalEdge(dark)
    val shape = RoundedCornerShape(2.dp)
    val trackW = 52.dp
    val trackH = 30.dp
    val thumbSize = 22.dp
    val pad = 4.dp
    Box(
        modifier = modifier
            .size(width = trackW, height = 44.dp)
            .clickable(enabled = enabled, role = Role.Switch, onClick = { onCheckedChange(!checked) }),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = trackW, height = trackH)
                .clip(shape)
                .background(if (checked) scheme.primary else paper)
                .border(1.2.dp, if (checked) scheme.primary else edge, shape),
        ) {
            val offsetX = if (checked) trackW - thumbSize - pad else pad
            Box(
                modifier = Modifier
                    .offset(x = offsetX, y = pad)
                    .size(thumbSize)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (checked) paper else scheme.surface)
                    .border(1.dp, edge, RoundedCornerShape(2.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (checked) {
                    Box(Modifier.size(6.dp).background(scheme.primary, RoundedCornerShape(2.dp)))
                }
            }
        }
    }
}

/** 页面标题：主标题（展示字）+ 可选副标题，各页顶部统一入口。 */
@Composable
fun PageHeader(title: String, subtitle: String? = null, modifier: Modifier = Modifier) {
    JournalPageHeader(title = title, subtitle = subtitle, modifier = modifier)
}

/** 分区小标签：牛皮纸色条小签。 */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    JournalSectionTag(text = text, modifier = modifier)
}
/**
 * 抽签等待动效（1.3.0）：三支竹签手绘风扇形轻摇（中签抽出），
 * 摇签时长（首页 ViewModel 计时）、点击跳过与减少动态逻辑全部不变。
 */
@Composable
fun SignShuffleHero(modifier: Modifier = Modifier) {
    val reduce = LocalReduceMotion.current
    val scheme = MaterialTheme.colorScheme
    val palette = LocalAppColors.current
    val transition = rememberInfiniteTransition(label = "shuffle")
    val wobble by transition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 170, easing = LinearEasing), RepeatMode.Reverse),
        label = "wobble",
    )
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
            BambooShakeHero(
                wobbleDeg = if (reduce) 0f else wobble,
                bambooColor = if (scheme.background.luminance() < 0.5f) Color(0xFFE0B884) else Color(0xFFF4D6A6),
                inkColor = if (scheme.background.luminance() < 0.5f) Color(0xFF3A2418) else Color(0xFF5A3B2B),
                sealColor = scheme.primary,
                stickerColor = palette.stickerBorder,
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(Copy.SHUFFLE_HINT, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        Text(Copy.SHUFFLE_SKIP, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** 三支手绘竹签：左 -18°、右 +18°、中支高出一截并随 wobble 摆动。 */
@Composable
private fun BambooShakeHero(
    wobbleDeg: Float,
    bambooColor: Color,
    inkColor: Color,
    sealColor: Color,
    stickerColor: Color,
) {
    Canvas(modifier = Modifier.size(width = 150.dp, height = 138.dp)) {
        val cx = size.width / 2f
        val baseY = size.height * 0.90f
        fun drawStick(angle: Float, len: Float, topLift: Float, isCenter: Boolean) {
            rotate(degrees = angle, pivot = Offset(cx, baseY)) {
                val sw = 22.dp.toPx()
                val topLeft = Offset(cx - sw / 2f, baseY - len - topLift)
                val s = Size(sw, len + topLift)
                val cr = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                // 贴纸白边
                drawRoundRect(stickerColor, Offset(topLeft.x - 4.dp.toPx(), topLeft.y - 4.dp.toPx()), Size(s.width + 8.dp.toPx(), s.height + 8.dp.toPx()), CornerRadius(9.dp.toPx(), 9.dp.toPx()))
                // 竹身 + 深棕墨线
                drawRoundRect(bambooColor, topLeft, s, cr)
                drawRoundRect(inkColor, topLeft, s, cr, style = Stroke(width = 2.4.dp.toPx()))
                // 竹节一道浅线
                val nodeY = topLeft.y + s.height * 0.68f
                drawLine(inkColor.copy(alpha = 0.35f), Offset(topLeft.x + 3.dp.toPx(), nodeY), Offset(topLeft.x + s.width - 3.dp.toPx(), nodeY), strokeWidth = 1.4.dp.toPx())
                // 粉印圆点（无字）
                drawCircle(sealColor, 4.6.dp.toPx(), Offset(cx, topLeft.y + 26.dp.toPx()))
                if (isCenter) {
                    // 中签顶端小光点
                    drawCircle(sealColor, 2.2.dp.toPx(), Offset(cx - sw * 0.8f, topLeft.y + 8.dp.toPx()))
                    drawCircle(sealColor, 1.8.dp.toPx(), Offset(cx + sw * 0.8f, topLeft.y + 2.dp.toPx()))
                }
            }
        }
        drawStick(-19f, size.height * 0.58f, 0f, false)
        drawStick(19f, size.height * 0.58f, 0f, false)
        drawStick(wobbleDeg, size.height * 0.72f, 12.dp.toPx(), true)
    }
}

/** 滑块数值徽标：跟在标题右侧，手指滑动时数值不遮挡。 */
@Composable
fun SliderValueBadge(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(2.dp))
            .background(journalKraft(journalDark()))
            .border(1.dp, journalEdge(journalDark()), RoundedCornerShape(2.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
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
