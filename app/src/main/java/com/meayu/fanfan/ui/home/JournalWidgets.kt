package com.meayu.fanfan.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import com.meayu.fanfan.R
import com.meayu.fanfan.domain.Copy
import com.meayu.fanfan.domain.MealBits
import com.meayu.fanfan.domain.PriceLevel
import com.meayu.fanfan.domain.SpicyLevel
import com.meayu.fanfan.ui.common.LocalReduceMotion
import com.meayu.fanfan.ui.common.SpicyFlames
import com.meayu.fanfan.ui.common.pressScale
import com.meayu.fanfan.ui.theme.AppShape
import com.meayu.fanfan.ui.theme.FanfanFonts
import com.meayu.fanfan.ui.theme.LocalAppColors
import com.meayu.fanfan.ui.theme.RatingTone

/**
 * 「日系邮票文具手账」专用纸面组件。
 *
 * 文字颜色一律取自 MaterialTheme.colorScheme 的 onSurface / onSurfaceVariant /
 * onPrimaryContainer / onPrimary（亮暗各自已过 AA ≥4.5），纸张色只作底与描边，不拿低对比浅棕当字色。
 */
internal object JournalPaper {
    val ticketLight = Color(0xFFFFFBF1)
    val ticketInnerLight = Color(0xFFFFF8EC)
    val kraftLight = Color(0xFFEFE0C6)
    val kraftLineLight = Color(0xFFCBB08A)

    val ticketDark = Color(0xFF3A2A21)
    val ticketInnerDark = Color(0xFF35261E)
    val kraftDark = Color(0xFF432F24)
    val kraftLineDark = Color(0xFF644A3A)

    val ruleLight = Color(0xFFEBDCC4)
    val ruleDark = Color(0xFF513C2F)
    val gridLight = Color(0xFFEADAC0)
    val gridDark = Color(0xFF3B2A20)
}

private fun paperTicketColor(dark: Boolean) = if (dark) JournalPaper.ticketDark else JournalPaper.ticketLight

@Composable
private fun isJournalDark(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

/**
 * 邮票外轮廓（四边等距外凸小圆齿 Path，可 clip / border / drawPath 填充）。
 * 齿凸出外扩约 [toothDp] 并在画布内留白，这里 clip 的外框按含齿尺寸给 [padding] 空间。
 */
internal class StampShape(
    private val pitchDp: Float = 10.5f,
    private val toothDp: Float = 3.2f,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: androidx.compose.ui.unit.Density): Outline {
        val pitch = with(density) { pitchDp.dp.toPx() }
        val tooth = with(density) { toothDp.dp.toPx() }
        val pad = tooth
        val w = size.width - pad * 2
        val h = size.height - pad * 2
        val path = Path()
        path.moveTo(pad, pad)
        // 顶边（左→右，凸向 -y）
        val nTop = max(1, (w / pitch).roundToInt())
        val dx = pad + (w - nTop * pitch) / 2f
        for (i in 0 until nTop) {
            val x0 = dx + i * pitch
            for (k in 1..6) {
                val t = k / 6f
                path.lineTo(x0 + pitch * t, pad - sin(PI * t).toFloat() * tooth)
            }
        }
        path.lineTo(pad + w, pad)
        // 右边（上→下，凸向 +x）
        val nR = max(1, (h / pitch).roundToInt())
        val dy = pad + (h - nR * pitch) / 2f
        for (i in 0 until nR) {
            val y0 = dy + i * pitch
            for (k in 1..6) {
                val t = k / 6f
                path.lineTo(pad + w + sin(PI * t).toFloat() * tooth, y0 + pitch * t)
            }
        }
        path.lineTo(pad + w, pad + h)
        // 底边（右→左，凸向 +y）
        for (i in nTop - 1 downTo 0) {
            val x0 = dx + i * pitch
            for (k in 1..6) {
                val t = k / 6f
                path.lineTo(x0 + pitch * (1 - t), pad + h + sin(PI * t).toFloat() * tooth)
            }
        }
        path.lineTo(pad, pad + h)
        // 左边（下→上，凸向 -x）
        for (i in nR - 1 downTo 0) {
            val y0 = dy + i * pitch
            for (k in 1..6) {
                val t = k / 6f
                path.lineTo(pad - sin(PI * t).toFloat() * tooth, y0 + pitch * (1 - t))
            }
        }
        path.close()
        return Outline.Generic(path)
    }
}

/** 邮票组件：齿形轮廓纸底 + 内框细线（内框缩进 8dp，不贴锯齿）+ 内容。 */
@Composable
fun StampPaper(
    modifier: Modifier = Modifier,
    tint: Color? = null,
    innerBorderColor: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val dark = isJournalDark()
    val bg = tint ?: paperTicketColor(dark)
    val borderCol = if (dark) JournalPaper.kraftLineDark else JournalPaper.kraftLineLight
    val shape = remember { StampShape() }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(3.5.dp)
                .shadow(2.dp, shape, clip = false)
                .clip(shape)
                .background(bg),
        )
        innerBorderColor?.let { ib ->
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(10.dp)
                    .border(1.5.dp, ib, RoundedCornerShape(2.dp)),
            )
        }
        Box(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
            content()
        }
    }
}

/** 手账和纸胶带：手撕边多边形 Path + 细斜纹/点纹（纯矢量绘制，画在指定尺寸内）。 */
@Composable
fun JournalTape(
    modifier: Modifier = Modifier,
    color: Color? = null,
    angle: Float = -8f,
    style: Int = 0,
) {
    val dark = isJournalDark()
    val defaultColor = when (style) {
        1 -> if (dark) Color(0xFF7A5A42).copy(alpha = 0.68f) else Color(0xFFE6CE9E).copy(alpha = 0.86f)
        2 -> if (dark) Color(0xFFB98590).copy(alpha = 0.5f) else Color(0xFFF2C4CF).copy(alpha = 0.86f)
        else -> if (dark) Color(0xFFB56E7C).copy(alpha = 0.45f) else Color(0xFFF5B7C6).copy(alpha = 0.82f)
    }
    val c = color ?: defaultColor
    Canvas(modifier = modifier.width(72.dp).height(20.dp).rotate(angle)) {
        val w = size.width
        val h = size.height
        val p = Path()
        val steps = 12
        p.moveTo(0f, 0f)
        for (i in 0..steps) {
            val y = h * i / steps
            val x = if (i % 2 == 0) 0f else 4.5f
            p.lineTo(x, y)
        }
        p.lineTo(w, h)
        for (i in steps downTo 0) {
            val y = h * i / steps
            val x = if (i % 2 == 0) w else w - 4.5f
            p.lineTo(x, y)
        }
        p.close()
        drawPath(p, color = c)
        val stripe = Color(0xFFFFF7EC).copy(alpha = if (dark) 0.14f else 0.42f)
        var x = 8.dp.toPx()
        while (x < w - 6.dp.toPx()) {
            drawLine(color = stripe, start = Offset(x, 1.dp.toPx()), end = Offset(x - 5.dp.toPx(), h - 1.dp.toPx()), strokeWidth = 1.4.dp.toPx())
            x += 8.dp.toPx()
        }
    }
}

/** 邮票齿形小图标（餐次票用），手绘线条几何，不拉新图标库。 */
@Composable
private fun MealGlyph(mealBit: Int, color: Color) {
    Canvas(modifier = Modifier.size(17.dp)) {
        val w = size.width
        val h = size.height
        val st = Stroke(width = 1.9.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        when (mealBit) {
            MealBits.BREAKFAST -> {
                // 日出处 / 小碗
                drawArc(color = color, startAngle = 180f, sweepAngle = 180f, useCenter = false, topLeft = Offset(w * 0.16f, h * 0.36f), size = Size(w * 0.68f, h * 0.64f), style = st)
                drawLine(color = color, start = Offset(w * 0.1f, h * 0.38f), end = Offset(w * 0.9f, h * 0.38f), strokeWidth = st.width, cap = st.cap)
            }
            MealBits.LUNCH -> {
                drawRoundRect(color = color, topLeft = Offset(w * 0.12f, h * 0.38f), size = Size(w * 0.76f, h * 0.56f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx(), 5.dp.toPx()), style = st)
                drawLine(color = color, start = Offset(w * 0.34f, h * 0.12f), end = Offset(w * 0.34f, h * 0.28f), strokeWidth = st.width, cap = st.cap)
                drawLine(color = color, start = Offset(w * 0.66f, h * 0.12f), end = Offset(w * 0.66f, h * 0.28f), strokeWidth = st.width, cap = st.cap)
            }
            MealBits.DINNER -> {
                // 月亮：两条圆弧围成的月牙轮廓
                val m = Path()
                m.moveTo(w * 0.70f, h * 0.16f)
                m.cubicTo(w * 0.12f, h * 0.12f, w * 0.12f, h * 0.88f, w * 0.76f, h * 0.86f)
                m.cubicTo(w * 0.38f, h * 0.70f, w * 0.40f, h * 0.34f, w * 0.70f, h * 0.16f)
                drawPath(m, color = color, style = st)
            }
            MealBits.LATE_NIGHT -> {
                drawLine(color = color, start = Offset(w * 0.12f, h * 0.62f), end = Offset(w * 0.88f, h * 0.62f), strokeWidth = st.width, cap = st.cap)
                drawArc(color = color, startAngle = 0f, sweepAngle = 180f, useCenter = false, topLeft = Offset(w * 0.16f, h * 0.48f), size = Size(w * 0.68f, h * 0.44f), style = st)
                drawLine(color = color, start = Offset(w * 0.5f, h * 0.16f), end = Offset(w * 0.5f, h * 0.38f), strokeWidth = st.width, cap = st.cap)
            }
            else -> {
                drawCircle(color = color, radius = w * 0.38f, center = Offset(w * 0.5f, h * 0.5f), style = st)
                drawLine(color = color, start = Offset(w * 0.5f, h * 0.3f), end = Offset(w * 0.5f, h * 0.5f), strokeWidth = st.width, cap = st.cap)
                drawLine(color = color, start = Offset(w * 0.5f, h * 0.5f), end = Offset(w * 0.66f, h * 0.58f), strokeWidth = st.width, cap = st.cap)
            }
        }
    }
}

/** 邮票餐次选择：五张等宽外齿邮票（一屏放下不横向滚动），选中粉底红框，触控高 54dp。 */
@Composable
fun StampMealSelector(selected: Int, onSelect: (Int) -> Unit) {
    val meals = listOf(
        MealBits.BREAKFAST to Copy.MEAL_BREAKFAST,
        MealBits.LUNCH to Copy.MEAL_LUNCH,
        MealBits.DINNER to Copy.MEAL_DINNER,
        MealBits.LATE_NIGHT to Copy.MEAL_LATE_NIGHT,
        MealBits.NONE to Copy.MEAL_ANY,
    )
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        meals.forEach { (bit, label) ->
            val on = selected == bit
            val interaction = remember { MutableInteractionSource() }
            val scale = pressScale(interaction, pressedScale = 0.94f)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .graphicsLayerPress(scale)
                    .clickable(interactionSource = interaction, indication = null, role = Role.RadioButton) { onSelect(bit) },
            ) {
                StampPaper(
                    modifier = Modifier.fillMaxSize(),
                    tint = if (on) scheme.primaryContainer else paperTicketColor(isJournalDark()),
                    innerBorderColor = if (on) scheme.primary else null,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        val glyphColor = if (on) scheme.onPrimaryContainer else scheme.onSurfaceVariant
                        MealGlyph(bit, glyphColor)
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (on) scheme.onPrimaryContainer else scheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

private fun Modifier.graphicsLayerPress(scale: Float): Modifier =
    this.then(Modifier.graphicsLayer { scaleX = scale; scaleY = scale })

/** 牛皮纸口味标签条：纸张色与字色全过 AA。 */
@Composable
fun KraftFilterStrip(filters: com.meayu.fanfan.domain.FilterSelection, onToggle: (FilterChipType) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val dark = isJournalDark()
    val kraftBg = if (dark) JournalPaper.kraftDark else JournalPaper.kraftLight
    val kraftLine = if (dark) JournalPaper.kraftLineDark else JournalPaper.kraftLineLight
    Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(2.dp, RoundedCornerShape(4.dp), clip = false, ambientColor = shadowTint(), spotColor = shadowTint())
                .clip(RoundedCornerShape(4.dp))
                .background(kraftBg)
                .border(1.dp, kraftLine, RoundedCornerShape(4.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Text(
                text = Copy.HOME_FILTER_TITLE,
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(7.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                KraftFilterChip(selected = filters.light, onClick = { onToggle(FilterChipType.LIGHT) }, label = Copy.FILTER_LIGHT, modifier = Modifier.weight(1f))
                KraftFilterChip(selected = filters.spicy, onClick = { onToggle(FilterChipType.SPICY) }, label = Copy.FILTER_SPICY, modifier = Modifier.weight(1.15f))
                KraftFilterChip(selected = filters.cheap, onClick = { onToggle(FilterChipType.CHEAP) }, label = Copy.FILTER_CHEAP, modifier = Modifier.weight(1.15f))
                Box(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { onToggle(FilterChipType.ANY) }
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = Copy.FILTER_ANY,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (filters.any) scheme.primary else scheme.onSurfaceVariant,
                        fontWeight = if (filters.any) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }
        }
        // 左上角一小段和纸胶带（不占点击高度，不压文字）
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 18.dp, y = (-10).dp),
        ) {
            JournalTape(angle = -9f, style = 1)
        }
    }
}

@Composable
private fun KraftFilterChip(selected: Boolean, onClick: () -> Unit, label: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val chipBg = if (selected) paperTicketColor(isJournalDark()) else MaterialTheme.colorScheme.surface
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clickable(interactionSource = interaction, indication = null, role = Role.Checkbox, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .background(chipBg)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) scheme.primary else (if (isJournalDark()) JournalPaper.kraftLineDark else JournalPaper.kraftLineLight),
                    shape = RoundedCornerShape(4.dp),
                )
                .padding(horizontal = 5.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 打孔小圆环：选中填主色，未选纸孔色，位置固定不随选中重排
            val holeBorder = if (isJournalDark()) JournalPaper.kraftLineDark else JournalPaper.kraftLineLight
            Canvas(Modifier.size(9.dp)) {
                drawCircle(color = if (selected) scheme.primary else chipBg, radius = size.minDimension / 2f)
                drawCircle(
                    color = if (selected) scheme.primary else holeBorder,
                    radius = size.minDimension / 2f,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontSize = 13.sp,
                maxLines = 1,
                color = if (selected) scheme.primary else scheme.onSurface,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun shadowTint(): Color = LocalAppColors.current.shadowTint

/** 页面方格手账纸底纹（画在透明底 Scaffold 底下，只画一次网格线，开销极低）。 */
@Composable
fun Modifier.journalGridBackground(): Modifier {
    val bg = MaterialTheme.colorScheme.background
    val lineColor = if (bg.luminance() < 0.5f) JournalPaper.gridDark else JournalPaper.gridLight
    return drawBehind {
    drawRect(color = bg)
    val step = 24.dp.toPx()
    var x = step
    while (x < size.width) {
        drawLine(color = lineColor, start = Offset(x, 0f), end = Offset(x, size.height), strokeWidth = 1.dp.toPx() * 0.8f)
        x += step
    }
    var y = step
    while (y < size.height) {
        drawLine(color = lineColor, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = 1.dp.toPx() * 0.8f)
        y += step
    }
    }
}

/** 邮票拼贴主视觉：虚线裁剪边框纸 + 签筒贴纸 + 两张斜贴邮票（拉面/饭团）+ 纸胶带。 */
@Composable
fun StampCollageHero(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val paper = paperTicketColor(isJournalDark())
    val dashColor = if (isJournalDark()) JournalPaper.kraftLineDark else JournalPaper.kraftLineLight
    Box(modifier = modifier.fillMaxWidth().height(256.dp)) {
        // 左侧主票纸（微斜）
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = 4.dp, y = (-2).dp)
                .rotate(-2.5f)
                .width(204.dp)
                .height(236.dp)
                .shadow(3.dp, RoundedCornerShape(2.dp), clip = false, ambientColor = shadowTint(), spotColor = shadowTint())
                .clip(RoundedCornerShape(2.dp))
                .background(paper)
                .border(1.dp, dashColor, RoundedCornerShape(2.dp)),
        ) {
            Box(
                modifier = Modifier
                    .padding(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 0.dp)
                    .fillMaxWidth()
                    .height(172.dp)
                    .border(1.dp, dashColor.copy(alpha = 0.7f), RoundedCornerShape(1.dp))
                    .drawBehind {
                        val p = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        drawRect(color = dashColor, style = Stroke(width = 2.2f, pathEffect = p))
                    },
                contentAlignment = Alignment.Center,
            ) {
                // 浅色票纸内放主贴纸（贴纸自带白边，暗色下也清晰）
                ImageSticker(R.drawable.sticker_cup, height = 160.dp)
            }
            Text(
                text = Copy.HOME_EMPTY_DECIDE,
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FanfanFonts.Display, fontSize = 19.sp),
                color = scheme.onSurface,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                textAlign = TextAlign.Center,
            )
        }
        Box(modifier = Modifier.align(Alignment.TopStart).offset(x = 24.dp, y = 4.dp)) {
            JournalTape(angle = -11f, style = 1)
        }

        // 右上：拉面邮票
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-8).dp, y = 16.dp)
                .rotate(9f),
        ) {
            StampPaper(modifier = Modifier.width(92.dp).height(112.dp), innerBorderColor = scheme.primary.copy(alpha = 0.55f)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ImageSticker(R.drawable.sticker_ramen, height = 78.dp)
                }
            }
        }
        // 右下：饭团邮票
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-28).dp, y = (-2).dp)
                .rotate(-11f),
        ) {
            StampPaper(modifier = Modifier.width(80.dp).height(96.dp), innerBorderColor = dashColor) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ImageSticker(R.drawable.sticker_onigiri, height = 64.dp)
                }
            }
        }
        // 右侧胶带斜拉
        Box(modifier = Modifier.align(Alignment.BottomEnd).offset(x = 4.dp, y = (-44).dp)) {
            JournalTape(angle = -28f, style = 0)
        }
    }
}

@Composable
fun ImageSticker(resId: Int, height: Dp, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Image(
        painter = painterResource(resId),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier.height(height),
    )
}

/** 邮票文具手账主按钮（朱红印章牌，内框细双线，白字 ≥4.5）。 */
@Composable
fun StampPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 54.dp,
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction, pressedScale = 0.97f)
    Box(
        modifier = modifier
            .height(height)
            .shadow(3.dp, RoundedCornerShape(6.dp), clip = false, ambientColor = shadowTint(), spotColor = shadowTint())
            .clip(RoundedCornerShape(6.dp))
            .background(if (enabled) scheme.primary else scheme.outline)
            .border(1.5.dp, scheme.primary, RoundedCornerShape(6.dp))
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .drawBehind {
                val inset = 5.dp.toPx()
                val len = 9.dp.toPx()
                val w = size.width
                val h = size.height
                val col = scheme.onPrimary.copy(alpha = 0.65f)
                val sw = 1.3.dp.toPx()
                drawLine(col, Offset(inset, inset + len), Offset(inset, inset), strokeWidth = sw)
                drawLine(col, Offset(inset, inset), Offset(inset + len, inset), strokeWidth = sw)
                drawLine(col, Offset(w - inset - len, inset), Offset(w - inset, inset), strokeWidth = sw)
                drawLine(col, Offset(w - inset, inset), Offset(w - inset, inset + len), strokeWidth = sw)
                drawLine(col, Offset(inset, h - inset - len), Offset(inset, h - inset), strokeWidth = sw)
                drawLine(col, Offset(inset, h - inset), Offset(inset + len, h - inset), strokeWidth = sw)
                drawLine(col, Offset(w - inset - len, h - inset), Offset(w - inset, h - inset), strokeWidth = sw)
                drawLine(col, Offset(w - inset, h - inset), Offset(w - inset, h - inset - len), strokeWidth = sw)
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = FanfanFonts.Display, fontWeight = FontWeight.Normal, fontSize = 22.sp, letterSpacing = 3.sp),
            color = scheme.onPrimary,
        )
    }
}

/** 票根虚线次按钮（打孔票样式）。 */
@Composable
fun TicketOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp,
) {
    val scheme = MaterialTheme.colorScheme
    val lineCol = if (isJournalDark()) JournalPaper.kraftLineDark else JournalPaper.kraftLineLight
    Box(
        modifier = modifier
            .heightIn(min = height, max = height)
            .clip(RoundedCornerShape(4.dp))
            .background(paperTicketColor(isJournalDark()))
            .drawBehind {
                val p = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                val inset = 1.5.dp.toPx()
                drawRoundRect(
                    color = lineCol,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2, size.height - inset * 2),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = Stroke(width = 1.6.dp.toPx(), pathEffect = p),
                )
            }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge, fontSize = 15.sp, maxLines = 1, softWrap = false, color = scheme.onSurface)
    }
}

/** 标签纸小标签（票根结果页元信息用，牛皮纸底 + onSurface 字保证 AA）。 */
@Composable
private fun KraftTag(text: String, pink: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    val dark = isJournalDark()
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (pink) scheme.primaryContainer else (if (dark) JournalPaper.kraftDark else JournalPaper.kraftLight))
            .border(1.dp, if (pink) scheme.primary else (if (dark) JournalPaper.kraftLineDark else JournalPaper.kraftLineLight), RoundedCornerShape(4.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontSize = 13.sp,
            color = if (pink) scheme.onPrimaryContainer else scheme.onSurface,
        )
    }
}

/** 「这一味」邮戳圆章：双圈红印 + 日期小注，纯 Canvas 文字用 Compose 叠加。 */
@Composable
fun PostmarkSeal(month: Int, day: Int, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Box(modifier = modifier.size(86.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f - 4.dp.toPx()
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(color = scheme.primary.copy(alpha = 0.10f), radius = r, center = c)
            drawCircle(color = scheme.primary.copy(alpha = 0.85f), radius = r, center = c, style = Stroke(width = 2.4.dp.toPx()))
            drawCircle(color = scheme.primary.copy(alpha = 0.7f), radius = r - 5.dp.toPx(), center = c, style = Stroke(width = 1.4.dp.toPx()))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = Copy.RESULT_TASTE_LABEL, fontFamily = FanfanFonts.Display, fontSize = 20.sp, color = scheme.primary, lineHeight = 22.sp)
            Text(text = "%d.%02d".format(month, day), fontFamily = FanfanFonts.Numeric, fontSize = 16.sp, color = scheme.primary, lineHeight = 16.sp)
        }
    }
}
