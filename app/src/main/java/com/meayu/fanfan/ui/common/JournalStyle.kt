package com.meayu.fanfan.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import com.meayu.fanfan.ui.theme.AppMotion
import com.meayu.fanfan.ui.theme.FanfanFonts

/**
 * 邮票文具手账（方案 B）全站公共纸张色与组件。
 * 颜色常量只用于纸底/描边/装饰；文字色一律取 MaterialTheme.colorScheme（保证 AA ≥4.5）。
 */
object JournalColors {
    val paperLight = Color(0xFFFFFBF1)
    val paperDimLight = Color(0xFFFFF7EA)
    val kraftLight = Color(0xFFF3E5CF)
    val kraftDeepLight = Color(0xFFEBD8B9)
    val edgeLight = Color(0xFFD5BC96)

    val paperDark = Color(0xFF3B2A21)
    val paperDimDark = Color(0xFF35261D)
    val kraftDark = Color(0xFF433024)
    val kraftDeepDark = Color(0xFF4D382B)
    val edgeDark = Color(0xFF6A503E)

    val gridLight = Color(0xFFEEDFC6)
    val gridDark = Color(0xFF33231B)
}

@Composable
fun journalDark(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

fun journalPaper(dark: Boolean) = if (dark) JournalColors.paperDark else JournalColors.paperLight
fun journalDimPaper(dark: Boolean) = if (dark) JournalColors.paperDimDark else JournalColors.paperDimLight
fun journalKraft(dark: Boolean) = if (dark) JournalColors.kraftDark else JournalColors.kraftLight
fun journalEdge(dark: Boolean) = if (dark) JournalColors.edgeDark else JournalColors.edgeLight

/** 在 Compose Modifier 上画四边虚线矩形框。 */
fun Modifier.dashedBorderJournal(color: Color, radius: Dp = 5.dp, width: Dp = 1.3.dp): Modifier = drawBehind {
    val p = PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f)
    val inset = width.toPx() / 2f + 0.5f
    drawRoundRect(
        color = color,
        topLeft = Offset(inset, inset),
        size = Size((size.width - inset * 2).coerceAtLeast(1f), (size.height - inset * 2).coerceAtLeast(1f)),
        cornerRadius = CornerRadius(radius.toPx(), radius.toPx()),
        style = Stroke(width = width.toPx(), pathEffect = p),
    )
}

/** 手撕边纸胶带：贴在卡片左上角装饰（width/height 外置容器内绘制，不抢布局）。 */
@Composable
fun PaperTapeStrip(
    modifier: Modifier = Modifier,
    width: Dp = 66.dp,
    angle: Float = -12f,
    tint: Color? = null,
) {
    val dark = journalDark()
    val c = tint ?: when ((angle.toInt() % 3 + 3) % 3) {
        0 -> if (dark) Color(0xFFC98B96).copy(alpha = 0.46f) else Color(0xFFF4B9C7).copy(alpha = 0.85f)
        1 -> if (dark) Color(0xFFA8865A).copy(alpha = 0.55f) else Color(0xFFE8D09E).copy(alpha = 0.88f)
        else -> if (dark) Color(0xFF8AA68F).copy(alpha = 0.45f) else Color(0xFFCFE4CE).copy(alpha = 0.86f)
    }
    Canvas(modifier = modifier.size(width = width, height = 18.dp).rotate(angle)) {
        val w = size.width
        val h = size.height
        val p = Path()
        val steps = 10
        p.moveTo(0f, 0f)
        for (i in 0..steps) p.lineTo(if (i % 2 == 0) 0f else 3.6.dp.toPx(), h * i / steps)
        p.lineTo(w, h)
        for (i in steps downTo 0) p.lineTo(if (i % 2 == 0) w else w - 3.6.dp.toPx(), h * i / steps)
        p.close()
        drawPath(p, color = c)
        val stripe = Color(0xFFFFF8EE).copy(alpha = if (dark) 0.15f else 0.40f)
        var x = 8.dp.toPx()
        while (x < w - 5.dp.toPx()) {
            drawLine(stripe, Offset(x, 1.dp.toPx()), Offset(x - 4.dp.toPx(), h - 1.dp.toPx()), strokeWidth = 1.3.dp.toPx())
            x += 7.5.dp.toPx()
        }
    }
}

/**
 * 手账页眉（全站 PageHeader 统一升级）：
 * 文楷展示字大标题 + 右侧 Caveat 编号 + 副标 + 底部细尺线；compact=true 时不画编号用于嵌套小标题。
 */
@Composable
fun JournalPageHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = journalDark()
    val today = LocalDate.now()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                drawLine(
                    color = journalEdge(dark).copy(alpha = 0.85f),
                    start = Offset(0f, size.height),
                    end = Offset(size.width, size.height),
                    strokeWidth = 1.6.dp.toPx(),
                )
            }
            .padding(bottom = 8.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                fontFamily = FanfanFonts.Display,
                fontSize = 32.sp,
                lineHeight = 38.sp,
                color = scheme.onBackground,
                maxLines = 1,
            )
            Spacer(Modifier.weight(1f))
            if (trailing != null) {
                trailing()
            } else {
                Text(
                    text = "No.%02d-%02d".format(today.monthValue, today.dayOfMonth),
                    fontFamily = FanfanFonts.Numeric,
                    fontSize = 22.sp,
                    color = scheme.primary,
                )
            }
        }
        if (subtitle != null) {
            Spacer(Modifier.height(2.dp))
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        }
    }
}

/** 纸面分区小标签（牛皮纸小签 + 左侧色条），替代原 SectionLabel。 */
@Composable
fun JournalSectionTag(text: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val dark = journalDark()
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(2.dp))
            .background(journalKraft(dark))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(width = 3.dp, height = 13.dp).clip(RoundedCornerShape(2.dp)).background(scheme.primary))
        Spacer(Modifier.size(6.dp))
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = scheme.onSurface, fontWeight = FontWeight.SemiBold)
    }
}

/** 主按钮（朱红印章牌）：6dp 圆角 + 内框细线 + 3dp 实色底厚度，按下平移回弹（减少动态时无位移）。 */
@Composable
fun StampActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 50.dp,
    icon: (@Composable () -> Unit)? = null,
    danger: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction, pressedScale = 0.97f)
    val bg = if (enabled) (if (danger) scheme.error else scheme.primary) else scheme.outline
    val ink = if (danger) scheme.onError else scheme.onPrimary
    Box(
        modifier = modifier
            .widthIn(min = 76.dp)
            .heightIn(min = height)
            .graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (enabled) 1f else 0.55f }
            .shadow(2.dp, RoundedCornerShape(2.dp), clip = false, ambientColor = com.meayu.fanfan.ui.theme.LocalAppColors.current.shadowTint, spotColor = com.meayu.fanfan.ui.theme.LocalAppColors.current.shadowTint)
            .clip(RoundedCornerShape(2.dp))
            .background(bg)
            .border(1.4.dp, if (danger) scheme.error else scheme.primary, RoundedCornerShape(2.dp))
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        // 印章四角角花（四个小 L 角线，不横穿图标或文字）
        Canvas(Modifier.matchParentSize()) {
            val inset = 4.dp.toPx()
            val len = 7.dp.toPx()
            val w = size.width
            val h = size.height
            val col = ink.copy(alpha = 0.62f)
            val sw = 1.3.dp.toPx()
            // 左上
            drawLine(col, Offset(inset, inset + len), Offset(inset, inset), strokeWidth = sw)
            drawLine(col, Offset(inset, inset), Offset(inset + len, inset), strokeWidth = sw)
            // 右上
            drawLine(col, Offset(w - inset - len, inset), Offset(w - inset, inset), strokeWidth = sw)
            drawLine(col, Offset(w - inset, inset), Offset(w - inset, inset + len), strokeWidth = sw)
            // 左下
            drawLine(col, Offset(inset, h - inset - len), Offset(inset, h - inset), strokeWidth = sw)
            drawLine(col, Offset(inset, h - inset), Offset(inset + len, h - inset), strokeWidth = sw)
            // 右下
            drawLine(col, Offset(w - inset - len, h - inset), Offset(w - inset, h - inset), strokeWidth = sw)
            drawLine(col, Offset(w - inset, h - inset), Offset(w - inset, h - inset - len), strokeWidth = sw)
        }
        Row(modifier = Modifier.padding(horizontal = 20.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            if (icon != null) {
                androidx.compose.material3.LocalContentColor.let {
                    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides ink) { icon() }
                }
            }
            Text(
                text = text,
                fontFamily = FanfanFonts.Display,
                fontWeight = FontWeight.Normal,
                fontSize = if (height < 46.dp) 16.sp else 20.sp,
                letterSpacing = 0.sp,
                maxLines = 1,
                softWrap = false,
                color = ink,
            )
        }
    }
}

/** 次按钮（打孔票根）：纸底 + 四边虚线框。 */
@Composable
fun TicketActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 44.dp,
    icon: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = journalDark()
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction, pressedScale = 0.97f)
    Box(
        modifier = modifier
            .widthIn(min = 76.dp)
            .heightIn(min = height)
            .graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (enabled) 1f else 0.5f }
            .clip(RoundedCornerShape(2.dp))
            .background(journalPaper(dark))
            .dashedBorderJournal(journalEdge(dark), radius = 5.dp)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (icon != null) {
                androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides scheme.onSurface) { icon() }
            }
            Text(text = text, style = MaterialTheme.typography.labelLarge, color = scheme.onSurface, maxLines = 1, softWrap = false)
        }
    }
}
