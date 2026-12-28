package com.meayu.fanfan.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Canvas
import com.meayu.fanfan.ui.theme.AppMotion

private val BOOKMARK_ICONS = listOf("home", "foods", "kitchen", "history", "settings")

/**
 * 手账书签页签底栏：五张从底部凸出的纸页签，选中页更高、纸色更亮、顶面一道草莓红书签线。
 * 替代原 GlassDock 胶囊托盘，五个 tab 共用。
 */
@Composable
fun JournalBookmarkBar(
    currentRoute: String?,
    onSelect: (String) -> Unit,
    tabs: List<Pair<String, String>>, // route to label
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val unselBg = if (dark) Color(0xFF2E2119) else Color(0xFFF2E5D0)
    val selBg = if (dark) scheme.surface else Color(0xFFFFFBF1)
    val borderCol = if (dark) Color(0xFF5E4636) else Color(0xFFCBB08A)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(scheme.background.copy(alpha = 0.96f))
            .padding(horizontal = 8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = navBottom)
                .height(74.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            tabs.forEach { (route, label) ->
                val selected = currentRoute == route
                val interaction = remember { MutableInteractionSource() }
                val lift by animateFloatAsState(
                    targetValue = if (selected) 1f else 0f,
                    animationSpec = tween(if (LocalReduceMotion.current) 0 else AppMotion.QUICK_MS, easing = AppMotion.Standard),
                    label = "bookmarkLift",
                )
                val h = 64.dp + (10.dp * lift)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(h)
                        .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                        .background(if (selected) selBg else unselBg)
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) scheme.primary else borderCol,
                            shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
                        )
                        .clickable(interactionSource = interaction, indication = null, role = Role.Tab) { onSelect(route) }
                        .padding(bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .padding(top = 4.dp, bottom = 4.dp)
                                .height(3.dp)
                                .fillMaxWidth(0.56f)
                                .clip(RoundedCornerShape(2.dp))
                                .background(scheme.primary),
                        )
                    } else {
                        Box(modifier = Modifier.height(7.dp))
                    }
                    BookmarkGlyph(key = route, tint = if (selected) scheme.primary else scheme.onSurfaceVariant)
                    Box(modifier = Modifier.height(3.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) scheme.primary else scheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** 细线手绘感底栏图标（2dp 圆头线，和 B 概念稿一致）。 */
@Composable
private fun BookmarkGlyph(key: String, tint: Color) {
    Canvas(modifier = Modifier.size(21.dp)) {
        val w = size.width
        val h = size.height
        val st = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
        val p = Path()
        when (key) {
            "home" -> {
                p.moveTo(w * 0.12f, h * 0.48f); p.lineTo(w * 0.5f, h * 0.14f); p.lineTo(w * 0.88f, h * 0.48f)
                p.moveTo(w * 0.24f, h * 0.40f); p.lineTo(w * 0.24f, h * 0.86f); p.lineTo(w * 0.76f, h * 0.86f); p.lineTo(w * 0.76f, h * 0.40f)
                p.moveTo(w * 0.43f, h * 0.86f); p.lineTo(w * 0.43f, h * 0.62f); p.lineTo(w * 0.57f, h * 0.62f); p.lineTo(w * 0.57f, h * 0.86f)
                drawPath(p, color = tint, style = st)
            }
            "foods" -> {
                listOf(0.24f, 0.50f, 0.76f).forEach { y ->
                    drawLine(color = tint, start = androidx.compose.ui.geometry.Offset(w * 0.16f, h * y), end = androidx.compose.ui.geometry.Offset(w * (if (y == 0.76f) 0.60f else 0.84f), h * y), strokeWidth = st.width, cap = StrokeCap.Round)
                }
                drawCircle(color = tint, radius = w * 0.11f, center = androidx.compose.ui.geometry.Offset(w * 0.80f, h * 0.76f), style = st)
            }
            "kitchen" -> {
                p.moveTo(w * 0.14f, h * 0.46f); p.lineTo(w * 0.86f, h * 0.46f)
                p.moveTo(w * 0.20f, h * 0.46f); p.cubicTo(w * 0.20f, h * 0.92f, w * 0.80f, h * 0.92f, w * 0.80f, h * 0.46f)
                p.moveTo(w * 0.36f, h * 0.30f); p.cubicTo(w * 0.30f, h * 0.20f, w * 0.42f, h * 0.16f, w * 0.38f, h * 0.08f)
                p.moveTo(w * 0.62f, h * 0.30f); p.cubicTo(w * 0.56f, h * 0.20f, w * 0.68f, h * 0.16f, w * 0.64f, h * 0.08f)
                drawPath(p, color = tint, style = st)
            }
            "history" -> {
                p.moveTo(w * 0.20f, h * 0.24f); p.lineTo(w * 0.80f, h * 0.24f)
                drawRoundRect(
                    color = tint,
                    topLeft = androidx.compose.ui.geometry.Offset(w * 0.18f, h * 0.24f),
                    size = androidx.compose.ui.geometry.Size(w * 0.64f, h * 0.64f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    style = st,
                )
                drawLine(color = tint, start = androidx.compose.ui.geometry.Offset(w * 0.18f, h * 0.42f), end = androidx.compose.ui.geometry.Offset(w * 0.82f, h * 0.42f), strokeWidth = st.width)
                drawLine(color = tint, start = androidx.compose.ui.geometry.Offset(w * 0.34f, h * 0.14f), end = androidx.compose.ui.geometry.Offset(w * 0.34f, h * 0.30f), strokeWidth = st.width, cap = StrokeCap.Round)
                drawLine(color = tint, start = androidx.compose.ui.geometry.Offset(w * 0.66f, h * 0.14f), end = androidx.compose.ui.geometry.Offset(w * 0.66f, h * 0.30f), strokeWidth = st.width, cap = StrokeCap.Round)
            }
            else -> {
                drawCircle(color = tint, radius = w * 0.15f, center = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.5f), style = st)
                drawCircle(color = tint, radius = w * 0.34f, center = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.5f), style = st)
                for (i in 0 until 8) {
                    val ang = i * (Math.PI.toFloat() / 4f)
                    val sx = kotlin.math.cos(ang)
                    val sy = kotlin.math.sin(ang)
                    drawLine(
                        color = tint,
                        start = androidx.compose.ui.geometry.Offset(w * 0.5f + sx * w * 0.34f, h * 0.5f + sy * h * 0.34f),
                        end = androidx.compose.ui.geometry.Offset(w * 0.5f + sx * w * 0.44f, h * 0.5f + sy * h * 0.44f),
                        strokeWidth = st.width,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}
