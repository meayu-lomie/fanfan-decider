package com.meayu.fanfan.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.meayu.fanfan.R

/**
 * 辣度火焰：1 微辣 / 2 中辣 / 3 特辣各 1-3 个火焰，0 不辣不显示。
 * 图标是自绘矢量 [R.drawable.ic_fire]，没有拉图标库；颜色跟主题 primary，
 * 深色下也自动变亮，不写死浅色橙。
 */
@Composable
fun SpicyFlames(level: Int, modifier: Modifier = Modifier) {
    if (level <= 0) return
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(level) {
            Icon(
                painter = painterResource(R.drawable.ic_fire),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/** 供卡片/列表复用的默认火焰色兜底（动态取色下仍跟 primary）。 */
val SpicyFlameTint: Color = Color.Unspecified
